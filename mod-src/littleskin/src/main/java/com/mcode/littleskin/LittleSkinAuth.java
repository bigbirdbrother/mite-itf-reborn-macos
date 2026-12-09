package com.mcode.littleskin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * LittleSkin 的 Yggdrasil 外置登录客户端（就是 XMCL / HMCL 里"设置为 LittleSkin"走的那套）。
 *
 * <p>接口地址：{@code https://littleskin.cn/api/yggdrasil}
 * <ul>
 *   <li>{@code POST /authserver/authenticate} —— 用账号密码换 accessToken + 角色列表</li>
 *   <li>{@code POST /authserver/validate} —— 检查 token 是否还有效</li>
 *   <li>{@code POST /authserver/refresh} —— 用旧 token 换新 token（不需要密码）</li>
 *   <li>{@code GET  /sessionserver/session/minecraft/profile/<uuid>} —— 取档案，
 *       里面的 {@code textures} 属性解 base64 后就是当前衣橱装扮的贴图地址</li>
 * </ul>
 *
 * <p>Minecraft 1.6.4 的客户端自身没有这一套代码（jar 里搜不到任何 Yggdrasil 字样），
 * 所以这个类在 mod 里补上了它，等价于启动器替游戏做的登录。
 */
public final class LittleSkinAuth {

    /** 登录结果。 */
    public static final class Session {
        /** 是否登录成功（拿到了 accessToken 并解析出了档案）。 */
        public boolean loggedIn;
        /**
         * 是否真的做了账号认证（用过 accessToken / 账号密码）。
         * false 表示只是靠"角色 id 直取档案"拿到的 —— LittleSkin 的 profile 接口不校验令牌，
         * 这条路也能拿到衣橱贴图，但它并不代表账号通过了认证。
         */
        public boolean authenticated;
        /** LittleSkin 账号。 */
        public String account = "";
        /** 选中的角色 id。 */
        public String profileId = "";
        /** 选中的角色名。 */
        public String profileName = "";
        /** 角色当前皮肤贴图地址（衣橱里启用的那张）。 */
        public String skinUrl = "";
        /** 角色当前披风贴图地址，没有则为空。 */
        public String capeUrl = "";
        /** 可选角色列表（登录返回的 availableProfiles）。 */
        public final java.util.List<String> availableProfiles = new java.util.ArrayList<String>();
        /** 失败原因 / 提示。 */
        public String message = "";
        /** textures 里声明的模型类型（slim / default），有些服务端会给，没有就靠像素判断。 */
        public String modelType = "";

        public boolean hasCape() {
            return capeUrl != null && !capeUrl.isEmpty();
        }
    }

    private static volatile Session current;

    private LittleSkinAuth() {
    }

    public static Session current() {
        return current;
    }

    /** 记录当前登录结果，mixin 取皮肤地址时要用。 */
    public static void setCurrent(Session session) {
        current = session;
    }

    /** 完整的登录 + 取档案流程。失败时返回带 message 的 Session，不抛异常。 */
    public static Session login(LittleSkinConfig cfg) {
        Session session = new Session();
        session.account = cfg.account;

        String server = trimSlash(cfg.server);
        if (server.isEmpty()) {
            session.message = "未配置 Yggdrasil 服务器地址";
            return session;
        }

        String accessToken = cfg.accessToken == null ? "" : cfg.accessToken.trim();
        String clientToken = cfg.clientToken == null ? "" : cfg.clientToken.trim();
        if (clientToken.isEmpty()) clientToken = "mite-littleskin-loader";

        JsonObject auth = null;
        JsonObject profile = null;
        boolean authenticated = false;

        // 1) 已有 token：先 validate，失效就 refresh
        if (!accessToken.isEmpty()) {
            boolean valid = validate(server, accessToken, clientToken);
            if (!valid) {
                System.out.println("[LittleSkin] 访问令牌已过期，尝试续期...");
                JsonObject refreshed = refresh(server, accessToken, clientToken);
                if (refreshed != null) {
                    accessToken = str(refreshed, "accessToken");
                    String newClient = str(refreshed, "clientToken");
                    if (newClient != null && !newClient.isEmpty()) clientToken = newClient;
                    System.out.println("[LittleSkin] 续期成功");
                    valid = true;
                } else {
                    System.out.println("[LittleSkin] 续期失败");
                }
            }
            if (valid && !cfg.profileId.isEmpty()) {
                // 已经记住了用哪个角色，不需要再列一次角色
                profile = new JsonObject();
                profile.addProperty("id", cfg.profileId);
                profile.addProperty("name", cfg.profile);
                authenticated = true;
            }
        }

        // 2) 没有 token，但配置里直接写了角色 id：
        //    LittleSkin 的 profile 接口不校验令牌，可以直接拉档案（连密码都不用）
        if (profile == null && accessToken.isEmpty() && !cfg.profileId.isEmpty()) {
            profile = new JsonObject();
            profile.addProperty("id", cfg.profileId);
            profile.addProperty("name", cfg.profile);
            System.out.println("[LittleSkin] 使用配置里的角色 id " + cfg.profileId + " 直接拉取档案");
        }

        // 3) 还是不知道用哪个角色：用账号密码登录
        if (profile == null) {
            if (cfg.account.isEmpty() || cfg.password.isEmpty()) {
                session.message = accessToken.isEmpty()
                        ? "未配置 LittleSkin 账号，将只使用公开接口按角色名取皮肤"
                        : "只有访问令牌但没记住角色 id，请在配置里补上 account/password 或 profileId";
                return session;
            }
            auth = authenticate(server, cfg.account, cfg.password, clientToken);
            if (auth == null) {
                session.message = "登录失败";
                return session;
            }
            accessToken = str(auth, "accessToken");
            String newClient = str(auth, "clientToken");
            if (newClient != null && !newClient.isEmpty()) clientToken = newClient;
            authenticated = true;
            collectProfiles(session, auth);
            profile = pickProfile(auth, cfg);
        }

        // 注意：LittleSkin 的 profile 接口不校验令牌，
        // 所以"只配置了角色 id、没有令牌"也能拉到档案，这里不能因为没令牌就退出。

        // 4) 选角色
        if (profile == null) {
            session.message = "没能确定使用哪个角色";
            if (!session.availableProfiles.isEmpty()) {
                session.message = "账号下有多个角色，请在配置里用 profile=角色名 指定其中一个: "
                        + String.join(", ", session.availableProfiles);
            }
            return session;
        }
        session.profileId = str(profile, "id");
        session.profileName = str(profile, "name");

        // 4) 取档案（textures 属性）
        JsonObject full = fetchProfile(server, session.profileId, accessToken);
        if (full == null) {
            session.message = "获取角色档案失败";
            return session;
        }
        String profileName = str(full, "name");
        if (profileName != null && !profileName.isEmpty()) session.profileName = profileName;

        String texturesValue = findTextures(full);
        if (texturesValue == null) {
            session.message = "角色档案里没有 textures 属性";
            return session;
        }
        JsonObject textures = decodeTextures(texturesValue);
        if (textures == null) {
            session.message = "textures 属性解码失败";
            return session;
        }
        JsonObject tex = textures.getAsJsonObject("textures");
        if (tex != null) {
            JsonObject skin = tex.getAsJsonObject("SKIN");
            if (skin != null) session.skinUrl = str(skin, "url");
            JsonObject cape = tex.getAsJsonObject("CAPE");
            if (cape != null) session.capeUrl = str(cape, "url");
        }
        // 顺带记下 textures 里的模型类型（有的话）
        JsonObject meta = textures.getAsJsonObject("metadata");
        if (meta != null) {
            String model = str(meta, "model");
            if (model != null) session.modelType = model;
        }

        if (session.skinUrl.isEmpty()) {
            session.message = "角色档案里没有皮肤贴图地址";
            return session;
        }

        session.loggedIn = true;
        session.authenticated = authenticated;

        // 5) 把 token 存下来（之后可以删掉密码，只靠 refresh 续期）
        if (!accessToken.equals(cfg.accessToken) || !clientToken.equals(cfg.clientToken)) {
            cfg.accessToken = accessToken;
            cfg.clientToken = clientToken;
            cfg.save();
        }
        if (!session.profileId.equals(cfg.profileId)) {
            cfg.profileId = session.profileId;
            cfg.save();
        }
        return session;
    }

    /** POST /authserver/authenticate */
    private static JsonObject authenticate(String server, String user, String password, String clientToken) {
        JsonObject body = new JsonObject();
        body.addProperty("username", user);
        body.addProperty("password", password);
        body.addProperty("clientToken", clientToken);
        body.addProperty("requestUser", true);
        JsonObject agent = new JsonObject();
        agent.addProperty("name", "Minecraft");
        agent.addProperty("version", 1);
        body.add("agent", agent);

        JsonObject res = post(server + "/authserver/authenticate", body, null);
        if (res == null) {
            System.out.println("[LittleSkin] 登录请求失败");
            return null;
        }
        if (res.has("error")) {
            System.out.println("[LittleSkin] 登录失败: " + errorText(res));
            return null;
        }
        return res;
    }

    /** POST /authserver/validate */
    private static boolean validate(String server, String accessToken, String clientToken) {
        JsonObject body = new JsonObject();
        body.addProperty("accessToken", accessToken);
        body.addProperty("clientToken", clientToken);
        HttpURLConnection conn = open(server + "/authserver/validate", "POST", body, accessToken);
        if (conn == null) return false;
        try {
            int code = conn.getResponseCode();
            drain(conn);
            return code == 204 || code == 200;
        } catch (Exception e) {
            return false;
        } finally {
            conn.disconnect();
        }
    }

    /** POST /authserver/refresh */
    private static JsonObject refresh(String server, String accessToken, String clientToken) {
        JsonObject body = new JsonObject();
        body.addProperty("accessToken", accessToken);
        body.addProperty("clientToken", clientToken);
        JsonObject res = post(server + "/authserver/refresh", body, accessToken);
        if (res == null || res.has("error")) {
            if (res != null) System.out.println("[LittleSkin] 续期被拒: " + errorText(res));
            return null;
        }
        return res;
    }

    /** 收集账号下的角色列表，方便在日志里提示用户。 */
    private static void collectProfiles(Session session, JsonObject auth) {
        JsonArray available = auth.getAsJsonArray("availableProfiles");
        if (available == null) return;
        for (JsonElement e : available) {
            JsonObject p = e.getAsJsonObject();
            String name = str(p, "name");
            if (name != null && !session.availableProfiles.contains(name)) {
                session.availableProfiles.add(name);
            }
        }
    }

    /**
     * 决定用哪个角色：
     * <ol>
     *   <li>配置里指定了 profile（角色名或 id）→ 优先用它</li>
     *   <li>否则用服务器返回的 selectedProfile</li>
     *   <li>再否则，如果只有一个角色就用它</li>
     * </ol>
     */
    private static JsonObject pickProfile(JsonObject auth, LittleSkinConfig cfg) {
        JsonArray available = auth.getAsJsonArray("availableProfiles");
        JsonObject selected = auth.getAsJsonObject("selectedProfile");

        String want = cfg.profile == null ? "" : cfg.profile.trim();
        if (!want.isEmpty()) {
            if (selected != null && want.equals(str(selected, "name"))) return selected;
            if (available != null) {
                for (JsonElement e : available) {
                    JsonObject p = e.getAsJsonObject();
                    String name = str(p, "name");
                    String id = str(p, "id");
                    if (want.equals(name) || want.equalsIgnoreCase(name) || want.equals(id)) return p;
                }
            }
            System.out.println("[LittleSkin] 指定的角色 \"" + want + "\" 不在账号的角色列表里");
        }
        if (selected != null) return selected;
        if (available != null && available.size() == 1) return available.get(0).getAsJsonObject();
        return null;
    }

    /** GET /sessionserver/session/minecraft/profile/<uuid> */
    private static JsonObject fetchProfile(String server, String profileId, String accessToken) {
        HttpURLConnection conn = open(server + "/sessionserver/session/minecraft/profile/" + profileId, "GET", null, accessToken);
        if (conn == null) return null;
        try {
            int code = conn.getResponseCode();
            String text = read(conn, code);
            if (code != 200 || text == null || text.isEmpty()) {
                System.out.println("[LittleSkin] 获取角色档案失败, HTTP " + code);
                return null;
            }
            return new JsonParser().parse(text).getAsJsonObject();
        } catch (Exception e) {
            System.out.println("[LittleSkin] 获取角色档案异常: " + e);
            return null;
        } finally {
            conn.disconnect();
        }
    }

    /** 从 properties 里找到 textures 的值。 */
    private static String findTextures(JsonObject profile) {
        JsonArray props = profile.getAsJsonArray("properties");
        if (props == null) return null;
        for (JsonElement e : props) {
            JsonObject p = e.getAsJsonObject();
            if ("textures".equals(str(p, "name"))) return str(p, "value");
        }
        return null;
    }

    /** textures 是 base64 的 JSON。 */
    private static JsonObject decodeTextures(String value) {
        try {
            byte[] raw = Base64.getDecoder().decode(value);
            String json = new String(raw, StandardCharsets.UTF_8);
            return new JsonParser().parse(json).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------- HTTP 小工具 ----------------

    private static JsonObject post(String url, JsonObject body, String accessToken) {
        HttpURLConnection conn = open(url, "POST", body, accessToken);
        if (conn == null) return null;
        try {
            int code = conn.getResponseCode();
            String text = read(conn, code);
            if (text == null || text.isEmpty()) return null;
            return new JsonParser().parse(text).getAsJsonObject();
        } catch (Exception e) {
            System.out.println("[LittleSkin] 请求 " + url + " 失败: " + e);
            return null;
        } finally {
            conn.disconnect();
        }
    }

    private static HttpURLConnection open(String url, String method, JsonObject body, String accessToken) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod(method);
            conn.setRequestProperty("User-Agent", "Minecraft/1.6.4");
            conn.setRequestProperty("Accept", "application/json");
            if (accessToken != null && !accessToken.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            }
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                OutputStream out = conn.getOutputStream();
                try {
                    out.write(body.toString().getBytes(StandardCharsets.UTF_8));
                } finally {
                    out.close();
                }
            }
            return conn;
        } catch (Exception e) {
            System.out.println("[LittleSkin] 连接 " + url + " 失败: " + e);
            return null;
        }
    }

    private static String read(HttpURLConnection conn, int code) {
        try {
            InputStream in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (in == null) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static void drain(HttpURLConnection conn) {
        try {
            read(conn, conn.getResponseCode());
        } catch (Exception ignored) {
            // 只是为了把响应体读掉，不关心内容
        }
    }

    private static String errorText(JsonObject res) {
        String msg = str(res, "errorMessage");
        String err = str(res, "error");
        if (msg != null) return msg;
        if (err != null) return err;
        return res.toString();
    }

    private static String str(JsonObject o, String key) {
        if (o == null) return null;
        JsonElement e = o.get(key);
        if (e == null || e.isJsonNull()) return null;
        try {
            return e.getAsString();
        } catch (Exception ex) {
            return null;
        }
    }

    private static String trimSlash(String s) {
        if (s == null) return "";
        s = s.trim();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }
}

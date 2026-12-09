package com.mcode.littleskin;

import net.minecraft.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * LittleSkin 加载器配置。
 *
 * <p>配置文件位置：<b>游戏目录</b>下的 {@code config/littleskin.properties}。
 * 游戏目录的确定方式：
 * <ol>
 *   <li>登录阶段（Minecraft 实例已存在）→ {@code Minecraft.mcDataDir}，最准；</li>
 *   <li>其它阶段 → 从当前工作目录往上找同时含 {@code versions/} 和 {@code mods/} 的目录；</li>
 *   <li>都找不到 → 用当前工作目录。</li>
 * </ol>
 * 启动日志里会打印最终用的**绝对路径**，照那个路径改就对了。
 */
public final class LittleSkinConfig {

    private static volatile LittleSkinConfig instance;

    /** 实际使用的配置文件。 */
    private File configFile;

    // ---------- Yggdrasil 外置登录（XMCL/HMCL 里"设置为 LittleSkin"用的就是这套） ----------

    /** Yggdrasil 服务地址。 */
    public String server = "https://littleskin.cn/api/yggdrasil";
    /** LittleSkin 账号（邮箱或用户名）。 */
    public String account = "";
    /** LittleSkin 密码。登录成功一次后可以删掉，之后靠 accessToken 自动续期。 */
    public String password = "";
    /** 访问令牌，登录成功后自动写入。 */
    public String accessToken = "";
    /** 客户端令牌，登录成功后自动写入。 */
    public String clientToken = "mite-littleskin-loader";
    /** 用哪个角色（LittleSkin 角色名）。空 = 用登录时服务器选中的那个。 */
    public String profile = "";
    /** 角色 id，登录成功后自动记住。 */
    public String profileId = "";

    // ---------- 皮肤来源 ----------

    /** 总开关。false 时完全不接管皮肤 URL。 */
    public boolean enabled = true;

    /** 是否接管披风。 */
    public boolean capeEnabled = false;

    /** 皮肤 URL 模板，%s 会被替换成 LittleSkin 角色名。 */
    public String skinUrlTemplate = "https://littleskin.cn/skin/%s.png";

    /** 披风 URL 模板。 */
    public String capeUrlTemplate = "https://littleskin.cn/cape/%s.png";

    /** 生效范围：self（只有自己）/ all（所有玩家）/ whitelist（白名单）。 */
    public String scope = "self";

    /** 白名单，逗号分隔（scope=whitelist 时生效）。 */
    public String whitelist = "";

    /** 名字映射：游戏内 ID=LittleSkin 角色名，逗号分隔。 */
    public String nameMap = "";

    /** slim（3 像素手臂）处理：auto 自动判断 / wide 强制按宽手臂处理 / slim 强制转宽。 */
    public String modelType = "auto";

    /** 是否把 64x64 皮肤第二层的覆盖层（夹克/袖子/裤子/帽子）烘焙进第一层。 */
    public boolean flatten = true;

    /**
     * 是否把帽子也烘焙进去。
     *
     * <p>已废弃：MITE 的 {@code ModelBiped} 自带 {@code bipedHeadwear}，贴图偏移就是
     * (32,0)，正好是现代 64x64 皮肤的帽子层，原生就能渲染；烘焙反而会把帽子画重。
     * 这个键保留只是为了兼容旧配置文件。
     */
    public boolean flattenHat = true;

    /** LittleSkin 角色名 -> 映射后的角色名。 */
    private final Map<String, String> nameMapTable = new HashMap<String, String>();

    /** 白名单集合（原始大小写）。 */
    private final Set<String> whitelistSet = new HashSet<String>();

    /** 我自己管的键（保存时会覆盖，其它键原样保留）。 */
    private static final String[] MANAGED_KEYS = {
            "server", "account", "password", "accessToken", "clientToken",
            "profile", "profileId", "skinUrl", "capeUrl", "capeEnabled",
            "scope", "whitelist", "nameMap", "modelType", "flatten", "flattenHat", "enabled"
    };

    public static LittleSkinConfig get() {
        LittleSkinConfig cfg = instance;
        if (cfg == null) {
            synchronized (LittleSkinConfig.class) {
                cfg = instance;
                if (cfg == null) {
                    cfg = new LittleSkinConfig();
                    cfg.load();
                    instance = cfg;
                }
            }
        }
        return cfg;
    }

    public static void reload() {
        synchronized (LittleSkinConfig.class) {
            LittleSkinConfig cfg = new LittleSkinConfig();
            cfg.load();
            instance = cfg;
        }
    }

    /** 配置文件绝对路径。 */
    public File getConfigFile() {
        return configFile;
    }

    /** 找到游戏目录。 */
    public static File findGameDir() {
        // 1) Minecraft 实例在的时候最准
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.mcDataDir != null && mc.mcDataDir.isDirectory()) {
                return mc.mcDataDir;
            }
        } catch (Throwable ignored) {
            // 早期初始化阶段拿不到，走下面的兜底
        }
        // 2) 从当前工作目录往上找游戏目录
        String cwd = System.getProperty("user.dir");
        File dir = new File(cwd).getAbsoluteFile();
        File candidate = dir;
        while (candidate != null) {
            if (new File(candidate, "versions").isDirectory() && new File(candidate, "mods").isDirectory()) {
                return candidate;
            }
            candidate = candidate.getParentFile();
        }
        // 3) 兜底
        return dir;
    }

    /**
     * 重新按游戏目录定位配置文件并加载。
     * mod 初始化时 Minecraft 实例还没建好，那时用的是工作目录推断的结果；
     * 等实例建好后这里再校正一次。
     */
    public void reloadFromGameDir() {
        File file = new File(findGameDir(), "config/littleskin.properties");
        if (file.equals(configFile)) return;
        LittleSkinConfig cfg = new LittleSkinConfig();
        cfg.loadFrom(file);
        synchronized (LittleSkinConfig.class) {
            instance = cfg;
        }
    }

    private void load() {
        loadFrom(resolveConfigFile());
    }

    private void loadFrom(File file) {
        this.configFile = file;
        if (!file.exists()) {
            save();
            return;
        }
        Properties props = new Properties();
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            System.err.println("[LittleSkin] 读取配置失败，使用内置默认值: " + e);
            return;
        }
        enabled = bool(props, "enabled", enabled);
        server = props.getProperty("server", server).trim();
        account = props.getProperty("account", account).trim();
        password = props.getProperty("password", password);
        accessToken = props.getProperty("accessToken", accessToken).trim();
        clientToken = props.getProperty("clientToken", clientToken).trim();
        profile = props.getProperty("profile", profile).trim();
        profileId = props.getProperty("profileId", profileId).trim();
        capeEnabled = bool(props, "capeEnabled", capeEnabled);
        skinUrlTemplate = props.getProperty("skinUrl", skinUrlTemplate).trim();
        capeUrlTemplate = props.getProperty("capeUrl", capeUrlTemplate).trim();
        scope = props.getProperty("scope", scope).trim().toLowerCase(Locale.ROOT);
        whitelist = props.getProperty("whitelist", whitelist).trim();
        nameMap = props.getProperty("nameMap", nameMap).trim();
        modelType = props.getProperty("modelType", modelType).trim().toLowerCase(Locale.ROOT);
        flatten = bool(props, "flatten", flatten);
        flattenHat = bool(props, "flattenHat", flattenHat);

        nameMapTable.clear();
        for (String pair : split(nameMap)) {
            int idx = pair.indexOf('=');
            if (idx <= 0 || idx >= pair.length() - 1) continue;
            nameMapTable.put(pair.substring(0, idx).trim(), pair.substring(idx + 1).trim());
        }
        whitelistSet.clear();
        whitelistSet.addAll(split(whitelist));
    }

    /** 配置文件位置：优先游戏目录，其次当前工作目录下的 config/。 */
    private static File resolveConfigFile() {
        File gameDir = findGameDir();
        File inGame = new File(gameDir, "config/littleskin.properties");
        if (inGame.exists()) return inGame;
        File inCwd = new File(System.getProperty("user.dir"), "config/littleskin.properties");
        if (inCwd.exists()) return inCwd;
        return inGame;
    }

    /**
     * 把配置写回磁盘（登录拿到 token 后会自动调用）。
     * 只会覆盖自己管理的键，文件里的其它内容原样保留。
     */
    public synchronized void save() {
        if (configFile == null) configFile = resolveConfigFile();
        File file = configFile;
        File dir = file.getParentFile();
        if (dir != null && !dir.exists() && !dir.mkdirs()) {
            System.err.println("[LittleSkin] 无法创建目录 " + dir);
            return;
        }
        // 先把文件里已有的、我不管理的键读出来，最后原样写回
        Properties extras = new Properties();
        if (file.exists()) {
            try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                Properties old = new Properties();
                old.load(reader);
                for (String key : old.stringPropertyNames()) {
                    if (!isManaged(key)) extras.setProperty(key, old.getProperty(key));
                }
            } catch (IOException e) {
                System.err.println("[LittleSkin] 读取旧配置失败: " + e);
            }
        }

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write("# LittleSkin Loader for MITE 1.6.4 + FishModLoader\n");
            writer.write("# 本文件路径: " + file.getAbsolutePath() + "\n");
            writer.write("#\n");
            writer.write("# ---- Yggdrasil 外置登录(和 XMCL/HMCL 的\"设置为 LittleSkin\"是同一套) ----\n");
            writer.write("# 首次填 account + password，登录成功后 accessToken/profileId 会自动写入，\n");
            writer.write("# 之后可以把 password 清空，靠 refresh 自动续期。\n");
            writer.write("server=" + server + "\n");
            writer.write("account=" + account + "\n");
            writer.write("password=" + password + "\n");
            writer.write("accessToken=" + accessToken + "\n");
            writer.write("clientToken=" + clientToken + "\n");
            writer.write("# profile 填 LittleSkin 角色名; 留空 = 用登录时选中的角色\n");
            writer.write("profile=" + profile + "\n");
            writer.write("profileId=" + profileId + "\n");
            writer.write("\n");
            writer.write("# ---- 皮肤来源 ----\n");
            writer.write("# skinUrl/capeUrl 里的 %s 会被替换成 LittleSkin 角色名\n");
            writer.write("skinUrl=" + skinUrlTemplate + "\n");
            writer.write("capeUrl=" + capeUrlTemplate + "\n");
            writer.write("capeEnabled=" + capeEnabled + "\n");
            writer.write("# scope: self=只有自己 / all=所有玩家 / whitelist=白名单\n");
            writer.write("scope=" + scope + "\n");
            writer.write("whitelist=" + whitelist + "\n");
            writer.write("# nameMap: 游戏内ID=LittleSkin角色名，多个用逗号分隔\n");
            writer.write("nameMap=" + nameMap + "\n");
            writer.write("# modelType: auto=自动判断 slim / wide=强制宽手臂 / slim=强制转宽\n");
            writer.write("modelType=" + modelType + "\n");
            writer.write("# flatten: 把 64x64 皮肤第二层的夹克/袖子/裤子烘焙进第一层(1.6.4 只有单层模型)\n");
            writer.write("flatten=" + flatten + "\n");
            writer.write("# flattenHat: 已废弃。MITE 原生就能渲染现代皮肤的帽子层(贴图 32,0)，不用烘焙\n");
            writer.write("flattenHat=" + flattenHat + "\n");
            writer.write("enabled=" + enabled + "\n");
            if (!extras.isEmpty()) {
                writer.write("\n# ---- 其它自定义项(本 mod 不认识，原样保留) ----\n");
                for (String key : extras.stringPropertyNames()) {
                    writer.write(key + "=" + extras.getProperty(key) + "\n");
                }
            }
        } catch (IOException e) {
            System.err.println("[LittleSkin] 写入配置失败: " + e);
            return;
        }
        restrictPermissions(file);
    }

    private static boolean isManaged(String key) {
        for (String k : MANAGED_KEYS) {
            if (k.equals(key)) return true;
        }
        return false;
    }

    /** 配置文件里有密码，只让本人读写。 */
    private void restrictPermissions(File file) {
        if (password.isEmpty() && accessToken.isEmpty()) return;
        try {
            Set<PosixFilePermission> perms = new HashSet<PosixFilePermission>();
            perms.add(PosixFilePermission.OWNER_READ);
            perms.add(PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(file.toPath(), perms);
        } catch (Exception e) {
            // Windows / 不支持 POSIX 的文件系统上忽略
        }
    }

    private static boolean bool(Properties props, String key, boolean def) {
        String v = props.getProperty(key);
        if (v == null) return def;
        v = v.trim();
        return "true".equalsIgnoreCase(v) || "1".equals(v) || "yes".equalsIgnoreCase(v);
    }

    private static List<String> split(String raw) {
        List<String> out = new ArrayList<String>();
        if (raw == null) return out;
        for (String part : raw.split(",")) {
            String t = part.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    /** 把游戏内 ID 映射成 LittleSkin 角色名；没有配置映射就原样返回。 */
    public String mapName(String playerName) {
        String mapped = nameMapTable.get(playerName);
        if (mapped != null) return mapped;
        for (Map.Entry<String, String> e : nameMapTable.entrySet()) {
            if (e.getKey().equalsIgnoreCase(playerName)) return e.getValue();
        }
        return playerName;
    }

    /** 白名单判断（忽略大小写）。 */
    public boolean inWhitelist(String playerName) {
        for (String s : whitelistSet) {
            if (s.equalsIgnoreCase(playerName)) return true;
        }
        return false;
    }

    public String describe() {
        return "enabled=" + enabled
                + ", scope=" + scope
                + ", server=" + server
                + ", account=" + (account.isEmpty() ? "(未配置)" : account)
                + ", profile=" + (profile.isEmpty() ? "(未指定)" : profile)
                + ", skinUrl=" + skinUrlTemplate
                + ", capeEnabled=" + capeEnabled
                + ", modelType=" + modelType
                + ", flatten=" + flatten;
    }
}

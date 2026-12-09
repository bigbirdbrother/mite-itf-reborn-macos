package com.mcode.littleskin;

import net.minecraft.Minecraft;
import net.minecraft.StringUtils;

/**
 * 决定某个玩家该用哪个 URL 取皮肤。
 *
 * <p>关键点：MITE 1.6.4 客户端的皮肤管线是
 * {@code AbstractClientPlayer.getDownloadImageSkin()} -> {@code getSkinUrl(name)}
 * -> {@code new ThreadDownloadImageData(url, ...)}，而 FishModLoader 又把这个下载线程
 * 换成了 {@code SkinDownloadThread}（会先过一遍 {@code MojangAPI.fixImageUrl}）。
 * {@code fixImageUrl} 只对 {@code skins.minecraft.net} 前缀做处理，其余 URL 原样返回，
 * 所以只要把 {@code getSkinUrl} 的返回值换掉，整条链路就自动切到 LittleSkin。
 *
 * <p>两条取皮肤的路：
 * <ol>
 *   <li><b>Yggdrasil 外置登录</b>（登录成功时）：用档案里 textures 属性给出的贴图地址，
 *       这就是 LittleSkin 衣橱里当前启用的那张，也是 XMCL/HMCL 登录后走的那条路。</li>
 *   <li><b>公开接口</b>：{@code https://littleskin.cn/skin/<角色名>.png}。
 *       实测与档案里的贴图地址返回的是同一张图（md5 相同），所以不登录也能用，
 *       适合给别的玩家取皮肤。</li>
 * </ol>
 */
public final class LittleSkinResolver {

    /** 已经打过日志的玩家，避免刷屏。 */
    private static final java.util.Set<String> logged = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    private LittleSkinResolver() {
    }

    /** 返回替换后的皮肤 URL；返回 null 表示不接管，走原来的 Mojang 逻辑。 */
    public static String skinUrl(String rawPlayerName) {
        LittleSkinConfig cfg = LittleSkinConfig.get();
        if (!cfg.enabled) return null;
        String name = clean(rawPlayerName);
        if (name == null) return null;

        // 1) 已登录：本机玩家直接用 LittleSkin 档案里的贴图地址
        LittleSkinAuth.Session session = LittleSkinAuth.current();
        if (session != null && session.loggedIn && !session.skinUrl.isEmpty() && isLocalPlayer(name)) {
            logOnce("skin", name, session.skinUrl);
            return session.skinUrl;
        }

        // 2) 公开接口按角色名取
        if (!appliesTo(cfg, name)) return null;
        String target = cfg.mapName(name);
        if (target == null || target.isEmpty()) return null;
        String url = format(cfg.skinUrlTemplate, target);
        logOnce("skin", name, url);
        return url;
    }

    /** 返回替换后的披风 URL；返回 null 表示不接管。 */
    public static String capeUrl(String rawPlayerName) {
        LittleSkinConfig cfg = LittleSkinConfig.get();
        if (!cfg.enabled || !cfg.capeEnabled) return null;
        String name = clean(rawPlayerName);
        if (name == null) return null;

        LittleSkinAuth.Session session = LittleSkinAuth.current();
        if (session != null && session.loggedIn && session.hasCape() && isLocalPlayer(name)) {
            logOnce("cape", name, session.capeUrl);
            return session.capeUrl;
        }

        if (!appliesTo(cfg, name)) return null;
        String target = cfg.mapName(name);
        if (target == null || target.isEmpty()) return null;
        String url = format(cfg.capeUrlTemplate, target);
        logOnce("cape", name, url);
        return url;
    }

    private static String clean(String rawPlayerName) {
        if (rawPlayerName == null) return null;
        // MITE 原版 getSkinUrl 会先 stripControlCodes，这里保持一致
        String name = StringUtils.stripControlCodes(rawPlayerName);
        if (name == null) return null;
        name = name.trim();
        return name.isEmpty() ? null : name;
    }

    /** 是不是本机玩家（游戏内 ID == --username）。 */
    private static boolean isLocalPlayer(String name) {
        String self = localPlayerName();
        return self != null && self.equalsIgnoreCase(name);
    }

    private static boolean appliesTo(LittleSkinConfig cfg, String name) {
        String scope = cfg.scope;
        if ("all".equals(scope)) return true;
        if ("whitelist".equals(scope)) return cfg.inWhitelist(name);
        // 默认 self：只有本机玩家的皮肤从 LittleSkin 取
        String self = localPlayerName();
        if (self == null) {
            // 拿不到本机用户名（极早期初始化）时退化成 all，避免自己的皮肤不生效
            return true;
        }
        return self.equalsIgnoreCase(name);
    }

    /** 本机玩家的游戏 ID（来自 --username）。取不到返回 null。 */
    public static String localPlayerName() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null) return null;
            if (mc.getSession() == null) return null;
            String name = mc.getSession().getUsername();
            return (name == null || name.isEmpty()) ? null : name;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void logOnce(String kind, String name, String url) {
        if (url == null) return;
        String key = kind + ':' + name;
        if (!logged.add(key)) return;
        System.out.println("[LittleSkin] " + kind + " -> " + url);
    }

    private static String format(String template, String target) {
        try {
            return String.format(template, target);
        } catch (Throwable t) {
            System.err.println("[LittleSkin] URL 模板格式错误: " + template);
            return null;
        }
    }
}

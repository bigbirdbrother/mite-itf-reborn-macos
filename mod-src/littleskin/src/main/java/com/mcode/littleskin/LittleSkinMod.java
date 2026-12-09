package com.mcode.littleskin;

import net.fabricmc.api.ModInitializer;

/**
 * LittleSkin Loader —— 让 MITE 1.6.4 的角色皮肤/披风从 LittleSkin 拉取。
 *
 * <p>原理：MITE 客户端没有 Yggdrasil 皮肤流程，1.6.4 的皮肤地址是硬编码的 Mojang 地址。
 * 这里用 mixin 把 {@code AbstractClientPlayer.getSkinUrl()} 的返回值换成 LittleSkin 的地址，
 * 后面的下载管线会照常工作。
 *
 * <p>皮肤来源有两条：
 * <ol>
 *   <li>Yggdrasil 外置登录（和 XMCL/HMCL 的"设置为 LittleSkin"同一套）：登录后用档案里的
 *       textures 贴图地址，也就是衣橱里当前启用的那张；</li>
 *   <li>公开接口 {@code https://littleskin.cn/skin/<角色名>.png}（实测与上面返回同一张图）。</li>
 * </ol>
 */
public class LittleSkinMod implements ModInitializer {

    @Override
    public void onInitialize() {
        LittleSkinConfig cfg = LittleSkinConfig.get();
        System.out.println("[LittleSkin] LittleSkin Loader 已加载 | " + cfg.describe());
        System.out.println("[LittleSkin] 配置文件: " + cfg.getConfigFile().getAbsolutePath());

        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                login();
            }
        }, "LittleSkin-Login");
        worker.setDaemon(true);
        worker.start();
    }

    /** 后台登录 + 拉取档案。失败不阻塞游戏，只打日志。 */
    private static void login() {
        // 等 Minecraft 实例建好：这时能拿到准确的游戏目录，重新定位配置文件
        waitForMinecraft();
        LittleSkinConfig cfg = LittleSkinConfig.get();
        cfg.reloadFromGameDir();
        System.out.println("[LittleSkin] 配置文件: " + cfg.getConfigFile().getAbsolutePath());

        LittleSkinAuth.Session session;
        try {
            session = LittleSkinAuth.login(cfg);
        } catch (Throwable t) {
            System.out.println("[LittleSkin] 登录流程异常: " + t);
            return;
        }
        if (session == null) return;
        LittleSkinAuth.setCurrent(session);

        if (!session.loggedIn) {
            System.out.println("[LittleSkin] " + (session.message.isEmpty() ? "未登录" : session.message));
            System.out.println("[LittleSkin] 仍会尝试用公开接口 https://littleskin.cn/skin/<角色名>.png 取皮肤");
            return;
        }

        System.out.println("[LittleSkin] 已获取角色档案: 账号 " + session.account
                + ", 角色 " + session.profileName + " (" + session.profileId + ")");
        if (session.authenticated) {
            System.out.println("[LittleSkin] 账号已通过 Yggdrasil 认证（accessToken 有效）");
        } else {
            System.out.println("[LittleSkin] 注意：这次没有做账号认证。"
                    + "LittleSkin 的 profile 接口不校验令牌，只凭角色 id 就能拉到衣橱贴图，"
                    + "所以皮肤能正常用；但要换角色/走完整登录流程，请在配置里补上 account + password。");
        }
        System.out.println("[LittleSkin] 皮肤贴图: " + session.skinUrl);
        if (session.hasCape()) {
            System.out.println("[LittleSkin] 披风贴图: " + session.capeUrl);
        }
        if (!session.availableProfiles.isEmpty()) {
            System.out.println("[LittleSkin] 账号下的角色: " + String.join(", ", session.availableProfiles));
        }

        // 提示：游戏内 ID 和 LittleSkin 角色名不一致时，别人（装了本 mod 的客户端）按名字取皮肤会取不到
        String self = waitForLocalPlayerName();
        if (self != null && !self.equalsIgnoreCase(session.profileName)) {
            System.out.println("[LittleSkin] 注意: 你当前的游戏 ID 是 \"" + self
                    + "\"，而 LittleSkin 角色名是 \"" + session.profileName + "\"。");
            System.out.println("[LittleSkin]       想让别的玩家(装了本 mod 的客户端)也能看到你的皮肤，"
                    + "请用 ./launch-mite.sh \"" + session.profileName + "\" 启动。");
        }
    }

    /** 等 Minecraft 实例建好之后拿本机玩家 ID。 */
    private static String waitForLocalPlayerName() {
        for (int i = 0; i < 120; i++) {
            String name = LittleSkinResolver.localPlayerName();
            if (name != null) return name;
            try {
                Thread.sleep(1000L);
            } catch (InterruptedException e) {
                return null;
            }
        }
        return null;
    }

    /** 等 Minecraft 实例建好（mod 初始化时还没有）。 */
    private static void waitForMinecraft() {
        for (int i = 0; i < 120; i++) {
            try {
                if (net.minecraft.Minecraft.getMinecraft() != null) return;
            } catch (Throwable ignored) {
                // 还没准备好
            }
            try {
                Thread.sleep(500L);
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}

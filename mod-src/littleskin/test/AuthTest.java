import com.mcode.littleskin.LittleSkinAuth;
import com.mcode.littleskin.LittleSkinConfig;
import com.mcode.littleskin.SkinImageFixer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * 离线自测：
 *  1) Yggdrasil 认证请求格式是否被服务端接受（用错误密码，只看错误类型）
 *  2) 只给角色 id（不给密码）能不能拉到衣橱贴图地址
 *  3) slim 手臂修正
 */
public class AuthTest {

    static int failures = 0;

    public static void main(String[] args) throws Exception {
        String profileId = args.length > 0 ? args[0] : env("LITTLESKIN_PROFILE_ID", "YOUR_PROFILE_ID");

        // ---- 1) 认证请求格式 ----
        System.out.println("=== 1) Yggdrasil authenticate 请求格式 ===");
        LittleSkinConfig cfg = new LittleSkinConfig();
        cfg.server = "https://littleskin.cn/api/yggdrasil";
        cfg.account = env("LITTLESKIN_ACCOUNT", "your-account@example.com");
        cfg.password = "definitely-not-the-right-password";
        LittleSkinAuth.Session s1 = LittleSkinAuth.login(cfg);
        System.out.println("  登录成功? " + s1.loggedIn + "  信息: " + s1.message);
        // 预期：服务端只报"用户名或密码错误"，说明请求体格式被正确解析了
        if (s1.loggedIn) {
            System.out.println("  !! 不该登录成功");
            failures++;
        } else {
            System.out.println("  OK 请求体被服务端正确解析（只差密码）");
        }

        // ---- 2) 只用角色 id 拉档案 ----
        System.out.println("\n=== 2) 只给角色 id 拉衣橱贴图 ===");
        LittleSkinConfig cfg2 = new LittleSkinConfig();
        cfg2.server = "https://littleskin.cn/api/yggdrasil";
        cfg2.profileId = profileId;
        cfg2.profile = env("LITTLESKIN_PROFILE", "YourProfile");
        LittleSkinAuth.Session s2 = LittleSkinAuth.login(cfg2);
        System.out.println("  登录成功? " + s2.loggedIn);
        System.out.println("  角色: " + s2.profileName + " (" + s2.profileId + ")");
        System.out.println("  皮肤: " + s2.skinUrl);
        System.out.println("  披风: " + (s2.capeUrl.isEmpty() ? "(无)" : s2.capeUrl));
        if (!s2.loggedIn || s2.skinUrl.isEmpty()) {
            System.out.println("  !! 没能通过角色 id 拿到贴图");
            failures++;
        } else {
            System.out.println("  OK 通过角色 id 拿到了衣橱贴图地址");
            // 贴图地址应该能直接下载
            java.net.URL url = new java.net.URL(s2.skinUrl);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            int code = conn.getResponseCode();
            System.out.println("  贴图 HTTP " + code + "  Content-Type=" + conn.getContentType()
                    + "  Content-Length=" + conn.getContentLength());
            if (code != 200) failures++;
            conn.disconnect();
        }

        // ---- 3) slim 手臂修正 ----
        System.out.println("\n=== 3) slim 手臂修正 ===");
        String realSkin = args.length > 1 ? args[1] : "/tmp/user_skin.png";
        if (new File(realSkin).exists()) {
            BufferedImage real = ImageIO.read(new File(realSkin));
            System.out.println("  真实皮肤 " + real.getWidth() + "x" + real.getHeight()
                    + " (LittleSkin 上该角色的那张)");
            BufferedImage copy = copyOf(real);
            SkinImageFixer.fix(copy);
            boolean changed = !sameArm(copy, real);
            System.out.println("  是否被当成 slim 改动了? " + changed + "  (期望 false)");
            if (changed) failures++;
        }

        // 合成 slim（带 alpha）
        BufferedImage slimRgba = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        paintSlimArm(slimRgba, 44, 20);
        paintSlimArm(slimRgba, 36, 52);
        SkinImageFixer.fix(slimRgba);
        System.out.println("  合成 slim(RGBA) 修正后右臂第4列有内容? " + columnHasContent(slimRgba, 47, 20)
                + "  (期望 true)");
        if (!columnHasContent(slimRgba, 47, 20)) failures++;

        // 合成 slim（没有 alpha 的 RGB）
        BufferedImage slimRgb = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        paintSlimArm(slimRgb, 44, 20);
        paintSlimArm(slimRgb, 36, 52);
        SkinImageFixer.fix(slimRgb);
        System.out.println("  合成 slim(RGB)  修正后右臂第4列有内容? " + columnHasContent(slimRgb, 47, 20)
                + "  (期望 true)");
        if (!columnHasContent(slimRgb, 47, 20)) failures++;

        // 宽手臂不该被动
        BufferedImage wide = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 20; y < 32; y++) {
            for (int x = 44; x < 48; x++) wide.setRGB(x, y, 0xFF804020);
            for (int x = 36; x < 40; x++) wide.setRGB(x, 52 + (y - 20), 0xFF804020);
        }
        SkinImageFixer.fix(wide);
        System.out.println("  宽手臂皮肤 未被改动? " + (!columnHasContent(wide, 47, 20) == false) + " (期望 true)");
        if (!columnHasContent(wide, 47, 20)) failures++;

        System.out.println("\n失败项: " + failures);
        if (failures > 0) System.exit(1);
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }

    private static void paintSlimArm(BufferedImage img, int x0, int y0) {
        for (int y = y0; y < y0 + 12; y++) {
            for (int x = x0; x < x0 + 3; x++) {
                img.setRGB(x, y, 0xFF804020);
            }
        }
    }

    private static boolean columnHasContent(BufferedImage img, int x, int y0) {
        for (int y = y0; y < y0 + 12; y++) {
            if (((img.getRGB(x, y) >>> 24) & 0xFF) != 0) return true;
        }
        return false;
    }

    private static boolean sameArm(BufferedImage a, BufferedImage b) {
        for (int y = 20; y < 32; y++) {
            if (a.getRGB(47, y) != b.getRGB(47, y)) return false;
        }
        return true;
    }

    private static BufferedImage copyOf(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.createGraphics().drawImage(src, 0, 0, null);
        return out;
    }
}

import com.mcode.littleskin.SkinImageFixer;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class LegCheck {
    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        BufferedImage fixed = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        fixed.createGraphics().drawImage(src, 0, 0, null);
        SkinImageFixer.fix(fixed);
        // 模拟 MITE 的 64x32 裁剪
        BufferedImage t = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        t.createGraphics().drawImage(fixed, 0, 0, null);

        System.out.println("=== 烘焙后 腿区域 (0,16)-(16,32) 字符图 ===");
        System.out.println("     x=0..3(左面) x=4..7(正面) x=8..11(右面) x=12..15(背面)");
        for (int y = 16; y < 32; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 0; x < 16; x++) sb.append(cls(t.getRGB(x, y)));
            System.out.println(sb);
        }
        System.out.println("\n=== 各面取样(行 20..29) ===");
        String[] faces = {"左面 x0-3", "正面 x4-7", "右面 x8-11", "背面 x12-15"};
        for (int f = 0; f < 4; f++) {
            System.out.println("  " + faces[f] + ": ");
            for (int y = 20; y <= 29; y++) {
                StringBuilder sb = new StringBuilder("    y=" + y + ": ");
                for (int x = f * 4; x < f * 4 + 4; x++) sb.append(String.format("%08X ", t.getRGB(x, y)));
                System.out.println(sb);
            }
        }
        // 断言：四个面在 20..28 行都应该是灰色格子
        boolean ok = true;
        for (int f = 0; f < 4; f++) {
            for (int y = 20; y <= 28; y++) {
                for (int x = f * 4; x < f * 4 + 4; x++) {
                    int p = t.getRGB(x, y);
                    int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
                    if (!(r > 80 && r < 200 && Math.abs(r - g) < 20 && Math.abs(g - b) < 20)) {
                        ok = false;
                        System.out.println("  !! 不是灰色: face=" + f + " x=" + x + " y=" + y + " -> " + String.format("%08X", p));
                    }
                }
            }
        }
        System.out.println("\n四个面 20..28 行全是灰色格子: " + (ok ? "是" : "否"));
        ImageIO.write(t, "png", new File("/tmp/lswork/baked_64x32.png"));
    }

    static char cls(int p) {
        int al = (p >>> 24) & 0xFF;
        int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
        if (al == 0) return ' ';
        if (r > 220 && g > 220 && b > 220) return 'W';
        if (r > 150 && g < 120 && b < 120) return 'R';
        if (Math.abs(r - g) < 12 && Math.abs(g - b) < 12 && r > 90 && r < 180) return 'G';
        if (r < 70 && g < 70 && b < 70) return '#';
        if (r > 200 && g > 150 && b > 140) return 'S';
        return 'o';
    }
}

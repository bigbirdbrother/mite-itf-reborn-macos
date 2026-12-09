import com.mcode.littleskin.SkinImageFixer;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class RgbTest {
    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        // 去掉 alpha 通道（模拟 LittleSkin 上的 RGB PNG）
        BufferedImage rgb = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_3BYTE_BGR);
        rgb.createGraphics().drawImage(src, 0, 0, null);
        ImageIO.write(rgb, "png", new File("/tmp/lswork/skin_noalpha.png"));

        BufferedImage fixed = new BufferedImage(rgb.getWidth(), rgb.getHeight(), BufferedImage.TYPE_INT_ARGB);
        fixed.createGraphics().drawImage(rgb, 0, 0, null);
        SkinImageFixer.fix(fixed);
        BufferedImage t = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        t.createGraphics().drawImage(fixed, 0, 0, null);

        System.out.println("=== 无 alpha 皮肤 烘焙后 腿四�� (x=0..15, y=20..29) ===");
        for (int y = 20; y <= 29; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 0; x < 16; x++) sb.append(String.format("%08X ", t.getRGB(x, y)));
            System.out.println(sb);
        }
        boolean ok = true;
        for (int f = 0; f < 4; f++) {
            for (int y = 20; y <= 28; y++) {
                for (int x = f * 4; x < f * 4 + 4; x++) {
                    int p = t.getRGB(x, y);
                    int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
                    if (!(r > 80 && r < 200 && Math.abs(r - g) < 20 && Math.abs(g - b) < 20)) {
                        ok = false;
                        System.out.println("  !! 不是灰色 x=" + x + " y=" + y + " -> " + String.format("%08X", p));
                    }
                }
            }
        }
        System.out.println("\n无 alpha 皮肤：四个面 20..28 行仍是灰格子裤: " + (ok ? "是" : "否"));
    }
}

import com.mcode.littleskin.SkinImageFixer;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** 验证"烘焙第二层覆盖层"的效果：修正前 vs 修正后（都按 MITE 的方式裁成 64x32）。 */
public class FlattenTest {
    public static void main(String[] args) throws Exception {
        BufferedImage src = ImageIO.read(new File(args[0]));
        System.out.println("原图 " + src.getWidth() + "x" + src.getHeight());

        BufferedImage before = crop64x32(src);
        // 注意：先修正原图(64x64)，再按 MITE 的方式裁剪 —— 和游戏里的顺序一致
        BufferedImage fixed = copy(src);
        SkinImageFixer.fix(fixed);
        BufferedImage after = crop64x32(fixed);

        write(before, "/tmp/flat_before.png", 8);
        write(after, "/tmp/flat_after.png", 8);

        System.out.println("\n=== 修正后 腿区域 (x=4..7, y=20..31) ===");
        for (int y = 20; y < 32; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 4; x <= 7; x++) sb.append(String.format("%08X ", after.getRGB(x, y)));
            System.out.println(sb);
        }

        // 前后差异统计
        int diff = 0;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                if (before.getRGB(x, y) != after.getRGB(x, y)) diff++;
            }
        }
        System.out.println("\n与修正前不同的像素数: " + diff);
    }

    static BufferedImage copy(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(s, 0, 0, null);
        return o;
    }

    /** MITE 的裁剪方式：新建 64x32，把原图画进去。 */
    static BufferedImage crop64x32(BufferedImage src) {
        BufferedImage o = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(src, 0, 0, null);
        return o;
    }

    static void write(BufferedImage img, String path, int scale) throws Exception {
        BufferedImage out = new BufferedImage(img.getWidth() * scale, img.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(60, 60, 60));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, 0, 0, out.getWidth(), out.getHeight(), null);
        g.dispose();
        ImageIO.write(out, "png", new File(path));
        System.out.println("已写出 " + path);
    }
}

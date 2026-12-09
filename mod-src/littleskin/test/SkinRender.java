import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** 把皮肤贴图放大画出来，并模拟 MITE 的 64x32 裁剪，方便肉眼对比。 */
public class SkinRender {
    public static void main(String[] args) throws Exception {
        BufferedImage src = ImageIO.read(new File(args[0]));
        System.out.println("原图 " + src.getWidth() + "x" + src.getHeight());

        // MITE 的裁剪：新建 64x32 ARGB，把原图画进去（超出部分被裁掉）
        BufferedImage cropped = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        cropped.createGraphics().drawImage(src, 0, 0, null);

        // 模拟 MITE 的 setAreaOpaque / setAreaTransparent（作用在原图上）
        // 这里先只画出来对比
        BufferedImage after = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        after.createGraphics().drawImage(src, 0, 0, null);

        write(src, "/tmp/skin_src_big.png", 6);
        write(cropped, "/tmp/skin_cropped_big.png", 10);

        // 关键区域取色
        System.out.println("\n=== 第一层 腿区域 (x=4..7, y=20..31) ===");
        for (int y = 20; y < 32; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 4; x <= 7; x++) sb.append(String.format("%08X ", src.getRGB(x, y)));
            System.out.println(sb);
        }
        System.out.println("\n=== 第一层 身体 (x=20..27, y=20..31) ===");
        for (int y = 20; y < 32; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 20; x <= 27; x++) sb.append(String.format("%08X ", src.getRGB(x, y)));
            System.out.println(sb);
        }
        System.out.println("\n=== 第二层 左腿 (x=20..23, y=52..63) ===");
        for (int y = 52; y < 64; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 20; x <= 23; x++) sb.append(String.format("%08X ", src.getRGB(x, y)));
            System.out.println(sb);
        }
    }

    static void write(BufferedImage img, String path, int scale) throws Exception {
        BufferedImage out = new BufferedImage(img.getWidth() * scale, img.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(40, 40, 40));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, 0, 0, out.getWidth(), out.getHeight(), null);
        g.dispose();
        ImageIO.write(out, "png", new File(path));
        System.out.println("已写出 " + path);
    }
}

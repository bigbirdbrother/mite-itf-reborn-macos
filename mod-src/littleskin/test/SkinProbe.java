import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** 分析 LittleSkin 上真实皮肤的像素结构(arm 区域)，用于确定 slim 判定规则。 */
public class SkinProbe {
    public static void main(String[] args) throws Exception {
        BufferedImage img = ImageIO.read(new File(args[0]));
        System.out.println("尺寸: " + img.getWidth() + "x" + img.getHeight()
                + "  colorModel=" + img.getColorModel().hasAlpha()
                + "  type=" + img.getType());

        System.out.println("\n手臂区域 (x=42..48, y=20..31) 每列的像素:");
        for (int x = 42; x <= 48; x++) {
            StringBuilder sb = new StringBuilder();
            for (int y = 20; y < 32; y++) {
                int p = img.getRGB(x, y);
                sb.append(String.format("%08X ", p));
            }
            System.out.println("  x=" + x + ": " + sb);
        }

        System.out.println("\n各列 alpha 统计 (x, 非透明像素数/12, 唯一颜色):");
        for (int x = 40; x <= 50; x++) {
            int opaque = 0;
            java.util.LinkedHashSet<Integer> colors = new java.util.LinkedHashSet<>();
            for (int y = 20; y < 32; y++) {
                int p = img.getRGB(x, y);
                if (((p >>> 24) & 0xFF) != 0) opaque++;
                colors.add(p & 0x00FFFFFF);
            }
            System.out.println("  x=" + x + ": alpha非0=" + opaque + "/12  颜色集合=" + colors);
        }
    }
}

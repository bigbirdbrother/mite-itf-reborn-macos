import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** 打印 64x64 皮肤第二层(左臂/左腿)区域，确认现代 64x64 布局。 */
public class SkinProbe2 {
    public static void main(String[] args) throws Exception {
        BufferedImage img = ImageIO.read(new File(args[0]));
        System.out.println("尺寸 " + img.getWidth() + "x" + img.getHeight());
        System.out.println("\n第二层 左臂区 (x=34..41, y=50..56):");
        for (int y = 50; y <= 56; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 34; x <= 41; x++) sb.append(String.format("%08X ", img.getRGB(x, y)));
            System.out.println(sb);
        }
        System.out.println("\n第二层 左腿区 (x=18..25, y=50..56):");
        for (int y = 50; y <= 56; y++) {
            StringBuilder sb = new StringBuilder("  y=" + y + ": ");
            for (int x = 18; x <= 25; x++) sb.append(String.format("%08X ", img.getRGB(x, y)));
            System.out.println(sb);
        }
        System.out.println("\n各列是否\"全透明或全黑\"(判定为空的列):");
        for (int x = 36; x <= 40; x++) {
            System.out.println("  第二层 x=" + x + " 空=" + columnEmpty(img, x, 52, 12));
        }
        for (int x = 43; x <= 48; x++) {
            System.out.println("  第一层 x=" + x + " 空=" + columnEmpty(img, x, 20, 12));
        }
    }

    static boolean columnEmpty(BufferedImage img, int x, int y0, int h) {
        boolean allTransparent = true;
        boolean allBlack = true;
        for (int y = y0; y < y0 + h && y < img.getHeight(); y++) {
            int p = img.getRGB(x, y);
            if (((p >>> 24) & 0xFF) != 0) allTransparent = false;
            if ((p & 0x00FFFFFF) != 0) allBlack = false;
        }
        return allTransparent || allBlack;
    }
}

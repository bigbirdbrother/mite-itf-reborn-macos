import com.mcode.littleskin.SkinImageFixer;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * HD 皮肤（128x128）的 slim 判定回归测试。
 *
 * <p>把 64x64 皮肤放大成 128x128（模拟 HD 皮肤），再清空右臂四个面的"第 4 列"
 * 模拟 slim，然后检查：归一化之后加宽逻辑是否生效、第 4 列是否等于第 3 列。
 *
 * <p>这条测试专门盯"背景色取值"：HD 皮肤缩放后原图右侧还留着缩放前的像素，
 * 如果背景色按 img.getWidth()-1 取就会读到残留像素，判定就会跑偏。
 */
public class HdSlimTest {
    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        int[] rightArmCols = {43, 47, 51, 55};
        int[] leftArmCols = {35, 39, 43, 47};

        // 64x64 -> 128x128
        BufferedImage hd = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = hd.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, 128, 128, 0, 0, 64, 64, null);
        g.dispose();

        // 在 128 空间里清空"第 4 列"（2 倍坐标，要把整个 2x2 块都清掉）
        for (int x : rightArmCols) for (int y = 20; y < 32; y++) clearBlock(hd, x * 2, y * 2);
        for (int x : leftArmCols) for (int y = 52; y < 64; y++) clearBlock(hd, x * 2, y * 2);

        BufferedImage fixed = copy(hd);
        SkinImageFixer.fix(fixed);

        boolean ok = true;
        // 加宽后右臂第 4 列应该等于第 3 列（逻辑 64 空间）
        for (int x : rightArmCols) {
            for (int y = 20; y < 32; y++) {
                if (fixed.getRGB(x, y) != fixed.getRGB(x - 1, y)) {
                    ok = false;
                    System.out.println("  !! x=" + x + " y=" + y + " 第4列 != 第3列");
                }
            }
        }
        System.out.println("HD 皮肤：归一化后加宽生效且第4列==第3列: " + (ok ? "是" : "否"));
        System.out.println(ok ? "PASS" : "FAIL");
    }

    static void clearBlock(BufferedImage img, int x, int y) {
        for (int dy = 0; dy < 2; dy++)
            for (int dx = 0; dx < 2; dx++)
                if (x + dx < img.getWidth() && y + dy < img.getHeight()) img.setRGB(x + dx, y + dy, 0);
    }

    static BufferedImage copy(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(s, 0, 0, null);
        return o;
    }
}

import com.mcode.littleskin.SkinImageFixer;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * slim（Alex，3 像素手臂）判定 + 加宽修正的回归测试。
 *
 * <p>做法：拿一张宽手臂皮肤，把右臂四个面的"第 4 列"和第二层左臂的第 4 列清空，
 * 模拟一张 slim 皮肤，然后检查：
 * <ul>
 *   <li>加宽修正把第 4 列补了回来（和原图一致）；</li>
 *   <li>宽手臂皮肤不会被误判成 slim（不被改动）。</li>
 * </ul>
 */
public class SlimTest {
    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        int[] rightArmCols = {43, 47, 51, 55};
        int[] leftArmCols = {39};

        // 1) 宽手臂原图：只烘焙覆盖层，不应被"加宽"逻辑动过
        BufferedImage wide = copy(src);
        SkinImageFixer.fix(wide);
        BufferedImage bakeOnly = copy(src);
        SkinImageFixer.bakeOverlays(bakeOnly);
        int diffWide = diffCols(bakeOnly, wide, rightArmCols);
        System.out.println("宽手臂皮肤的手臂列被加宽逻辑改动的像素数: " + diffWide + " (应为 0)");

        // 2) 造一张 slim 皮肤：清空那些"第 4 列"
        BufferedImage slim = copy(src);
        for (int x : rightArmCols) clearColumn(slim, x, 20, 12);
        for (int x : leftArmCols) clearColumn(slim, x, 52, 12);
        BufferedImage slimFixed = copy(slim);
        SkinImageFixer.fix(slimFixed);
        int diffSlim = diff(slim, slimFixed);
        System.out.println("slim 皮肤加宽后恢复的像素数: " + diffSlim + " (应 > 0)");
        // 加宽后第 4 列应该和第 3 列一致
        boolean same = true;
        for (int x : rightArmCols) {
            for (int y = 20; y < 32; y++) {
                if (slimFixed.getRGB(x, y) != slimFixed.getRGB(x - 1, y)) { same = false; }
            }
        }
        System.out.println("加宽后右臂第 4 列 == 第 3 列: " + (same ? "是" : "否"));
        System.out.println(diffWide == 0 && diffSlim > 0 && same ? "PASS" : "FAIL");
    }

    static void clearColumn(BufferedImage img, int x, int y0, int rows) {
        for (int y = y0; y < y0 + rows; y++) {
            if (x < img.getWidth() && y < img.getHeight()) img.setRGB(x, y, 0);
        }
    }

    /** 只比较指定列的差异（覆盖层烘焙会改别处，这里只关心手臂）。 */
    static int diffCols(BufferedImage a, BufferedImage b, int[] cols) {
        int n = 0;
        for (int x : cols)
            for (int y = 0; y < a.getHeight(); y++)
                if (a.getRGB(x, y) != b.getRGB(x, y)) n++;
        return n;
    }

    static int diff(BufferedImage a, BufferedImage b) {
        int n = 0;
        for (int y = 0; y < Math.min(a.getHeight(), b.getHeight()); y++)
            for (int x = 0; x < Math.min(a.getWidth(), b.getWidth()); x++)
                if (a.getRGB(x, y) != b.getRGB(x, y)) n++;
        return n;
    }

    static BufferedImage copy(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(s, 0, 0, null);
        return o;
    }
}

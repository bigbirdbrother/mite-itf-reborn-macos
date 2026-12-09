import com.mcode.littleskin.SkinImageFixer;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** HD 宽手臂皮肤：加宽逻辑不应动手（只允许覆盖层烘焙的影响）。 */
public class HdWideCheck {
    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        BufferedImage fixed = copy(src);
        SkinImageFixer.fix(fixed);
        // 参考实现：先归一化，再只烘焙（不碰 slim 加宽）
        BufferedImage bakeOnly = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = bakeOnly.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, 64, 64, 0, 0, src.getWidth(), src.getHeight(), null);
        g.dispose();
        SkinImageFixer.bakeOverlays(bakeOnly);
        int n = 0;
        int[] cols = {43, 47, 51, 55};
        for (int x : cols)
            for (int y = 0; y < 64; y++)
                if (fixed.getRGB(x, y) != bakeOnly.getRGB(x, y)) n++;
        System.out.println("HD 宽手臂皮肤：加宽逻辑改动的手臂像素数 = " + n + " (应为 0)");
        System.out.println(n == 0 ? "PASS" : "FAIL");
    }
    static BufferedImage copy(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(s, 0, 0, null);
        return o;
    }
}

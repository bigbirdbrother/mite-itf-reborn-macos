import com.mcode.littleskin.SkinImageFixer;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** 把腿的四个面(左/正/右/背)在烘焙前后各取一遍并排展示。 */
public class FaceStrip {
    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        BufferedImage fixed = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        fixed.createGraphics().drawImage(src, 0, 0, null);
        SkinImageFixer.fix(fixed);
        BufferedImage before = crop(src), after = crop(fixed);

        int[] fx = {0, 4, 8, 12};   // 左/正/右/背 四个面在贴图里的 x
        String[] label = {"左面", "正面", "右面", "背面"};
        int scale = 10, fw = 4, fh = 12, pad = 10, labelW = 110;
        int W = labelW + 4 * (fw * scale + pad), H = 2 * (fh * scale + 40);
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(245, 245, 245)); g.fillRect(0, 0, W, H);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));

        for (int row = 0; row < 2; row++) {
            BufferedImage t = row == 0 ? before : after;
            int y0 = row * (fh * scale + 46) + 34;
            g.setColor(new Color(60, 60, 60));
            g.drawString(row == 0 ? "v1.1.0 烘焙前" : "v1.2.0 烘焙后", 8, row * (fh * scale + 46) + 20);
            for (int i = 0; i < 4; i++) {
                int x0 = labelW + i * (fw * scale + pad);
                g.drawImage(t.getSubimage(fx[i], 20, fw, fh), x0, y0, fw * scale, fh * scale, null);
                g.setColor(new Color(120, 120, 120));
                g.drawRect(x0, y0, fw * scale, fh * scale);
                g.setColor(new Color(60, 60, 60));
                g.drawString(label[i], x0, y0 - 4);
            }
        }
        g.setColor(new Color(60, 60, 60));
        g.drawString("红白条纹=内裤，灰格子=裤子。上=1.1.0，下=1.2.0", 8, H - 10);
        g.dispose();
        ImageIO.write(out, "png", new File(a[1]));
        System.out.println("写出 " + a[1]);
    }

    static BufferedImage crop(BufferedImage src) {
        BufferedImage o = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(src, 0, 0, null);
        return o;
    }
}

import com.mcode.littleskin.SkinImageFixer;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * 精确模拟 MITE 1.6.4 的皮肤管线，验证各种分辨率下的表现。
 *
 * <p>MITE 的 {@code ImageBufferDownload.parseUserSkin} 做的事（字节码逐条还原）：
 * <ol>
 *   <li>新建 64x32 的 ARGB，把源图 drawImage 到 (0,0)（<b>不缩放</b>，超出部分被裁掉）；</li>
 *   <li>setAreaOpaque(0,0,32,16)：把左上 32x16 的 alpha 强制设为 255；</li>
 *   <li>setAreaTransparent(0,0,64,32)：如果整张图没有任何 alpha&lt;128 的像素，就把 alpha 全部清零；</li>
 *   <li>setAreaOpaque(0,16,64,32)：把下半张的 alpha 强制设为 255。</li>
 * </ol>
 */
public class SimMite {

    public static void main(String[] args) throws Exception {
        BufferedImage src = ImageIO.read(new File(args[0]));
        System.out.println("原图 " + src.getWidth() + "x" + src.getHeight());

        // A) 什么都不做（纯 MITE）
        BufferedImage raw = mitePipeline(src, null);
        // B) 旧实现（v1.2.0：不做归一化，直接按 64 坐标烘焙）
        BufferedImage cur = mitePipeline(src, "old");
        // C) 新实现（v1.3.0：先按标准布局归一化到 64 宽，再烘焙第二层）
        BufferedImage neu = mitePipeline(src, "new");

        String base = args[0].replaceAll("\\.png$", "");
        ImageIO.write(raw, "png", new File(base + "_raw_64x32.png"));
        ImageIO.write(cur, "png", new File(base + "_cur_64x32.png"));
        ImageIO.write(neu, "png", new File(base + "_new_64x32.png"));
        System.out.println("已写出 raw/cur/new 三个 64x32 贴图");
    }

    /** 跑一遍 MITE 的完整管线；mode=null 表示不做任何修正，cur=当前实现，new=新方案。 */
    static BufferedImage mitePipeline(BufferedImage src, String mode) {
        BufferedImage work = copy(src);
        if ("old".equals(mode)) {
            oldBake(work);
        } else if ("new".equals(mode)) {
            SkinImageFixer.fix(work);
        }
        // 1) 裁成 64x32
        BufferedImage tex = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tex.createGraphics();
        g.drawImage(work, 0, 0, null);
        g.dispose();
        // 2) setAreaOpaque(0,0,32,16)
        setAreaOpaque(tex, 0, 0, 32, 16);
        // 3) setAreaTransparent(0,0,64,32)
        if (!hasTransparency(tex, 0, 0, 64, 32)) {
            for (int y = 0; y < 32; y++)
                for (int x = 0; x < 64; x++)
                    tex.setRGB(x, y, tex.getRGB(x, y) & 0x00FFFFFF);
        }
        // 4) setAreaOpaque(0,16,64,32)
        setAreaOpaque(tex, 0, 16, 64, 32);
        return tex;
    }

    /** 旧实现：不做分辨率归一化，直接按 64 坐标把第二层盖到第一层上（= v1.2.0 的行为）。 */
    static void oldBake(BufferedImage img) {
        int[][] regions = {
                {16, 32, 24, 16, 16, 16},
                {40, 32, 16, 16, 40, 16},
                {0, 32, 16, 16, 0, 16},
        };
        for (int[] r : regions) {
            for (int y = 0; y < r[3]; y++) {
                for (int x = 0; x < r[2]; x++) {
                    int px = r[0] + x, py = r[1] + y;
                    int tx = r[4] + x, ty = r[5] + y;
                    if (px >= img.getWidth() || py >= img.getHeight()
                            || tx >= img.getWidth() || ty >= img.getHeight()) continue;
                    int src = img.getRGB(px, py);
                    if (((src >>> 24) & 0xFF) == 0) continue;
                    img.setRGB(tx, ty, src);
                }
            }
        }
    }

    static void setAreaOpaque(BufferedImage img, int x1, int y1, int x2, int y2) {
        for (int y = y1; y < y2; y++)
            for (int x = x1; x < x2; x++)
                img.setRGB(x, y, img.getRGB(x, y) | 0xFF000000);
    }

    static boolean hasTransparency(BufferedImage img, int x1, int y1, int x2, int y2) {
        for (int y = y1; y < y2; y++)
            for (int x = x1; x < x2; x++)
                if (((img.getRGB(x, y) >>> 24) & 0xFF) < 128) return true;
        return false;
    }

    static BufferedImage copy(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(s, 0, 0, null);
        return o;
    }
}

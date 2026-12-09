package com.mcode.littleskin;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * 皮肤贴图修正。
 *
 * <p><b>参考实现</b>：本类的算法参照 <a href="https://github.com/xfl03/MCCustomSkinLoader">
 * MCCustomSkinLoader</a> 的 {@code FakeSkinBuffer.parseUserSkin0} 与 {@code judgeType0}
 * （GPL-3.0）。该 mod 本身只支持 MC 1.8+（Forge/Fabric），要打补丁
 * {@code HttpTexture} / {@code SkinManager}，1.6.4 里没有这些类，所以只能用不了它的 jar；
 * 但它的贴图解析规则是现成的、经过大量皮肤验证的，这里按同样的规则适配 MITE。
 *
 * <p>做三件事：
 * <ol>
 *   <li><b>分辨率归一化</b>：标准布局是 64x64，但 LittleSkin 上还有 128x128 / 256x256 的
 *       HD 皮肤（同一套布局放大 2 倍 / 4 倍，对应 MCCustomSkinLoader 的
 *       {@code ratio = width / 64}）。MITE 的 {@code ImageBufferDownload.parseUserSkin}
 *       只会把原图 drawImage 进一张 64x32 的图里（<b>不缩放</b>），
 *       所以 HD 皮肤会被裁成左上角一块，画面全乱。这里先把 HD 皮肤按比例缩回 64 宽。</li>
 *   <li><b>烘焙第二层覆盖层</b>：1.8 之后的皮肤前 32 行是"基础层"，后 32 行是"覆盖层"
 *       （夹克/袖子/裤子/帽子）。1.6.4 的玩家模型只有一层，MITE 自己会把 64x64 裁成 64x32，
 *       覆盖层整个丢掉 —— 表现就是"角色没穿裤子"。这里把覆盖层合成回基础层。</li>
 *   <li><b>slim 手臂修正</b>：1.6.4 只有宽手臂模型，slim（Alex，3 像素手臂）会错位。</li>
 * </ol>
 *
 * <p><b>为什么必须"整块区域"平移，而不能只贴正面那一小块</b>：
 * MC 的 {@code ModelBox} 把一个盒子按固定规则展开到贴图上。设部件区域左上角为 (u,v)，
 * 盒子宽/高/深为 w/h/d，则六个面各自取贴图里的矩形是：
 * <pre>
 *   -X(左)面: (u,      v+d)  d x h      +X(右)面: (u+d+w,  v+d)  d x h
 *   底 面    : (u+d,    v  )  w x d      顶 面    : (u+d+w,  v  )  w x d
 *   正 面    : (u+d,    v+d)  w x h      背 面    : (u+2d+w, v+d)  w x h
 * </pre>
 * 所以一个 4x12x4 的腿盒子，占的是 16x16 的一整块贴图（左右两面 + 正面 + 背面 + 顶底各 4 列），
 * 而不是大家以为的"正面 4x12"。
 *
 * <p>现代 64x64 皮肤里，覆盖层每个部件的展开方式跟基础层同名部件<b>完全一样</b>，
 * 只是整块往下挪了 16 行：
 * <pre>
 *   头   (0,0)32x16    身体 (16,16)24x16   右臂 (40,16)16x16   右腿 (0,16)16x16
 *   帽子 (32,0)32x16   夹克 (16,32)24x16   右袖 (40,32)16x16   右裤 (0,32)16x16
 * </pre>
 * 因此把覆盖层<b>整块</b>平移回基础层，就等价于 MC 1.8 的渲染结果：正面、左右两侧、
 * 背面、顶面、底面全都正确。只贴正面 4x12 的话，两侧和背面就会保留基础层的"裸腿/内裤"。
 *
 * <p>左右肢体不用单独处理：MC 里两条腿都用右腿那块贴图、两条胳膊都用右臂那块贴图，
 * 所以覆盖层里的"左裤/左袖"区块本来就不参与渲染（和原版行为一致）。
 *
 * <p>帽子也不用烘焙：MITE 的 {@code ModelBiped} 里有专门的 {@code bipedHeadwear}，
 * 贴图偏移就是 (32,0)，正好是现代皮肤的帽子层，1.6.4 原生就能渲染出来；
 * 再烘焙一遍反而会把帽子画重。
 *
 * <p>注意 LittleSkin 上不少皮肤存的是没有 alpha 通道的 RGB PNG，
 * 那种情况下"空"不是透明而是"和背景色一样"，所以判定空像素时要比对背景色
 * （和 MCCustomSkinLoader 的 {@code EQU_BG} 一个思路）。
 */
public final class SkinImageFixer {

    /** 标准布局的宽度（现代皮肤 64x64，HD 皮肤是它的 2 倍 / 4 倍）。 */
    private static final int BASE_WIDTH = 64;
    /** 手臂高度。 */
    private static final int ARM_H = 12;
    /** 经典模型手臂宽度。 */
    private static final int WIDE_W = 4;
    /** 右臂区域的左上角。 */
    private static final int ARM_X = 44;
    private static final int ARM_Y = 20;
    /** 第二层左臂区域的左上角。 */
    private static final int LEFT_ARM_X = 36;
    private static final int LEFT_ARM_Y = 52;

    /**
     * 覆盖层 -&gt; 基础层 的区域对照表：{源x, 源y, 宽, 高, 目标x, 目标y}。
     * 宽度必须等于 ModelBox 展开后的整块宽度（腿/臂 16，身体 24），
     * 不然侧面和背面就不会被覆盖。
     */
    private static final int[][] OVERLAY_REGIONS = {
            {16, 32, 24, 16, 16, 16},   // 夹克层 -> 身体
            {40, 32, 16, 16, 40, 16},   // 右袖层 -> 右臂
            {0, 32, 16, 16, 0, 16},     // 右裤层 -> 右腿
    };

    private SkinImageFixer() {
    }

    /**
     * 就地修正皮肤图片。非皮肤图片会被自动跳过。
     *
     * <p>HD 皮肤（128x128 之类）会被<b>就地缩回 64 宽</b>：内容写在原图的左上角，
     * 正好是 MITE 之后要裁的区域。
     */
    public static void fix(BufferedImage src) {
        if (src == null) return;
        int w = src.getWidth();
        int h = src.getHeight();
        if (w < BASE_WIDTH) return;

        // 1) 分辨率归一化：128x128 -> 64x64，256x256 -> 64x64，以此类推
        int ratio = w / BASE_WIDTH;
        if (ratio > 1) {
            if (h % ratio != 0) return;      // 怪尺寸，不碰
            int logicalH = h / ratio;
            if (logicalH < 32) return;       // 不是标准布局，不碰
            downscaleInPlace(src, logicalH);
            h = logicalH;
        }

        LittleSkinConfig cfg = LittleSkinConfig.get();

        // 2) slim 手臂修正（要先做，因为覆盖层的对齐依赖它）
        if (!"wide".equals(cfg.modelType)) {
            boolean slim;
            if ("slim".equals(cfg.modelType)) {
                slim = true;
            } else {
                String declared = null;
                LittleSkinAuth.Session session = LittleSkinAuth.current();
                if (session != null && session.modelType != null) declared = session.modelType;
                if ("slim".equals(declared)) {
                    slim = true;
                } else if ("default".equals(declared)) {
                    slim = false;
                } else {
                    slim = detectSlim(src, h);
                }
            }
            if (slim) {
                widenArm(src, 40, 16);   // 右臂（基础层）
                if (h >= 64) {
                    widenArm(src, 40, 32);   // 右袖（覆盖层）
                    widenArm(src, 32, 48);   // 左臂（基础层，在现代布局的下半部分）
                    widenArm(src, 48, 48);   // 左袖（覆盖层）
                }
            }
        }

        // 3) 烘焙第二层覆盖层（夹克/袖子/裤子）
        if (cfg.flatten && h >= 64) {
            bakeOverlays(src);
        }
    }

    /**
     * 把第二层的覆盖层整块合成到第一层（图片必须是标准 64 宽的布局）。
     *
     * <p>用 source-over 合成（半透明像素按比例混合），和 MC 渲染第二层的方式一致。
     */
    public static void bakeOverlays(BufferedImage img) {
        if (img == null || img.getWidth() < BASE_WIDTH) return;
        // 逻辑高度：HD 皮肤缩放后原图下半部分还留着缩放前的像素，不能一起算
        int logicalH = Math.min(img.getHeight(), BASE_WIDTH);
        // 没有 alpha 通道的皮肤（RGB PNG），"透明"在文件里是纯黑，按纯黑当透明处理
        boolean blackIsTransparent = !hasAlpha(img, 0, 0, BASE_WIDTH, logicalH);
        for (int[] region : OVERLAY_REGIONS) {
            bake(img, region[0], region[1], region[2], region[3],
                    region[4], region[5], blackIsTransparent);
        }
    }

    /**
     * 把 HD 皮肤按比例缩回标准 64 宽，内容就地写在原图的左上角。
     *
     * <p>原图整体（{@code ratio} 倍的布局）缩到 64 x logicalH，正好落在原图左上角，
     * 而 MITE 之后裁的就是这块。
     */
    private static void downscaleInPlace(BufferedImage src, int logicalH) {
        BufferedImage tmp = new BufferedImage(BASE_WIDTH, logicalH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tmp.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, BASE_WIDTH, logicalH, 0, 0, src.getWidth(), src.getHeight(), null);
        g.dispose();
        for (int y = 0; y < logicalH; y++) {
            for (int x = 0; x < BASE_WIDTH; x++) {
                src.setRGB(x, y, tmp.getRGB(x, y));
            }
        }
    }

    /**
     * 把一块矩形按 source-over 合成到另一块矩形上。
     *
     * @param sx,sy,sw,sh 源矩形（覆盖层）
     * @param dx,dy       目标矩形左上角（基础层）
     */
    private static void bake(BufferedImage img, int sx, int sy, int sw, int sh,
                             int dx, int dy, boolean blackIsTransparent) {
        int iw = img.getWidth();
        int ih = img.getHeight();
        for (int y = 0; y < sh; y++) {
            int py = sy + y;
            int ty = dy + y;
            if (py < 0 || py >= ih || ty < 0 || ty >= ih) continue;
            for (int x = 0; x < sw; x++) {
                int px = sx + x;
                int tx = dx + x;
                if (px < 0 || px >= iw || tx < 0 || tx >= iw) continue;
                int src = img.getRGB(px, py);
                int sa = (src >>> 24) & 0xFF;
                if (sa == 0) continue;
                if (blackIsTransparent && sa == 255 && (src & 0x00FFFFFF) == 0) continue;
                int dst = img.getRGB(tx, ty);
                int da = (dst >>> 24) & 0xFF;
                img.setRGB(tx, ty, composite(src, sa, dst, da));
            }
        }
    }

    /** source-over 合成。 */
    private static int composite(int src, int sa, int dst, int da) {
        int outA = sa + da * (255 - sa) / 255;
        if (outA <= 0) return 0;
        int sr = (src >> 16) & 0xFF;
        int sg = (src >> 8) & 0xFF;
        int sb = src & 0xFF;
        int dr = (dst >> 16) & 0xFF;
        int dg = (dst >> 8) & 0xFF;
        int db = dst & 0xFF;
        int r = (sr * sa + dr * da * (255 - sa) / 255) / outA;
        int g = (sg * sa + dg * da * (255 - sa) / 255) / outA;
        int b = (sb * sa + db * da * (255 - sa) / 255) / outA;
        return (outA << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * 指定区域里有没有半透明/全透明像素。
     * 整个区域都是不透明的话，说明这张图没有 alpha 通道（RGB PNG）。
     */
    private static boolean hasAlpha(BufferedImage img, int x0, int y0, int w, int h) {
        int iw = img.getWidth();
        int ih = img.getHeight();
        for (int y = y0; y < Math.min(y0 + h, ih); y++) {
            for (int x = x0; x < Math.min(x0 + w, iw); x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) != 255) return true;
            }
        }
        return false;
    }

    /**
     * slim（Alex，3 像素手臂）判定。
     *
     * <p>思路和 MCCustomSkinLoader 的 {@code judgeType0} 一致：看右臂四个面里
     * "第 4 列"（x=43/47/51/55）是不是空的 —— slim 的手臂只有 3 像素宽，
     * 所以这四列在贴图里都是空的（透明，或者在没有 alpha 通道的贴图里等于背景色）。
     *
     * <p>另外加一个信号：第二层左臂的正面第 4 列（x=39）。第二层没画左臂的皮肤就跳过这个信号。
     */
    private static boolean detectSlim(BufferedImage img, int height) {
        // 背景色要按"逻辑坐标"取（HD 皮肤归一化后，原图右侧还留着缩放前的像素）
        int bg = backgroundColor(img, height);

        // 右臂区域本身得有内容，否则根本不是皮肤（比如披风）
        if (columnEmpty(img, ARM_X, ARM_Y, ARM_H, bg)) return false;

        // 右臂四个面的第 4 列
        int[] fourthColumns = {ARM_X - 1, ARM_X + 3, ARM_X + 7, ARM_X + 11};
        for (int x : fourthColumns) {
            if (!columnEmpty(img, x, ARM_Y, ARM_H, bg)) return false;
        }

        if (height < 64) return true;   // 旧格式，没有第二层，只能靠右臂

        // 第二层的左臂：有内容才拿它当第二个信号
        boolean leftArmUsed = !columnEmpty(img, LEFT_ARM_X, LEFT_ARM_Y, ARM_H, bg);
        if (!leftArmUsed) return true;
        return columnEmpty(img, LEFT_ARM_X + WIDE_W - 1, LEFT_ARM_Y, ARM_H, bg);
    }

    /**
     * 某一列是不是"空"的：整列全透明（RGBA 皮肤），或者整列都是背景色
     * （没有 alpha 通道的 RGB PNG）。背景色取贴图右下角那块没人用的区域。
     */
    private static boolean columnEmpty(BufferedImage img, int x, int y0, int rows, int bg) {
        if (x < 0 || x >= img.getWidth()) return true;
        int limit = Math.min(y0 + rows, img.getHeight());
        boolean allTransparent = true;
        boolean allSameAsBg = true;
        for (int y = y0; y < limit; y++) {
            int p = img.getRGB(x, y);
            if (((p >>> 24) & 0xFF) != 0) allTransparent = false;
            if ((p & 0x00FFFFFF) != (bg & 0x00FFFFFF)) allSameAsBg = false;
        }
        return allTransparent || allSameAsBg;
    }

    /**
     * 背景色：贴图右下角那块没人用的区域（现代布局是 x=56..63, y=16..31）。
     *
     * <p>注意必须用逻辑坐标：HD 皮肤缩放后原图右侧还留着缩放前的像素，
     * 按 {@code img.getWidth()-1} 取会拿到那些残留像素。
     */
    private static int backgroundColor(BufferedImage img, int logicalH) {
        int x = Math.min(BASE_WIDTH - 1, img.getWidth() - 1);
        int y = Math.min(20, logicalH - 1);
        if (x < 0 || y < 0) return 0;
        return img.getRGB(x, y);
    }

    /**
     * 把一个手臂区域里 3 像素宽的手臂补成 4 像素。
     *
     * <p>手臂盒子的四个面在贴图里是分开的（-X 面 / 正面 / +X 面 / 背面各占一列组），
     * slim 的手臂在<b>每个面</b>都只有 3 像素宽，所以要逐面把第 3 列复制到第 4 列。
     *
     * @param u,v 手臂区域的左上角；w,h,d 盒子宽/高/深
     */
    private static void widenArm(BufferedImage img, int u, int v) {
        int w = WIDE_W, h = ARM_H, d = WIDE_W;
        // 四个面的起始 x 和宽度：-X(d 宽) / 正面(w 宽) / +X(d 宽) / 背面(w 宽)
        int[] faceStart = {u, u + d, u + d + w, u + 2 * d + w};
        int[] faceWidth = {d, w, d, w};
        int y0 = v + d;               // 四个面占据的行区间
        for (int i = 0; i < faceStart.length; i++) {
            int target = faceStart[i] + faceWidth[i] - 1;   // 该面的第 4 列
            int source = target - 1;                        // 第 3 列
            if (target >= img.getWidth() || source < 0) continue;
            for (int y = y0; y < y0 + h && y < img.getHeight(); y++) {
                img.setRGB(target, y, img.getRGB(source, y));
            }
        }
    }
}

import com.mcode.littleskin.SkinImageFixer;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * 按 MITE/MC 真实的 ModelBox UV 展开规则，把皮肤渲染成正/侧/背三视图，
 * 用来验证"覆盖层烘焙"之后正面、左右侧面、背面是不是都对。
 *
 * <p>UV 规则（来自 ModelBox 构造函数的字节码）：
 * <pre>
 *   -X(左)面: (u,      v+d)  d x h      +X(右)面: (u+d+w,  v+d)  d x h
 *   底 面    : (u+d,    v  )  w x d      顶 面    : (u+d+w,  v  )  w x d
 *   正 面    : (u+d,    v+d)  w x h      背 面    : (u+2d+w, v+d)  w x h
 * </pre>
 */
public class BoxPreview {

    /** 一个部件：贴图偏移、盒子尺寸、3D 位置（单位=模型像素，y 向上）。 */
    static class Part {
        String name;
        int u, v, w, h, d;
        double x0, y0, z0;
        double expand = 0;   // 额外膨胀（MITE 的帽子层是放大 1 单位的盒子）

        Part(String name, int u, int v, int w, int h, int d, double x0, double y0, double z0) {
            this.name = name; this.u = u; this.v = v; this.w = w; this.h = h; this.d = d;
            this.x0 = x0; this.y0 = y0; this.z0 = z0;
        }
    }

    /** 贴图相对标准布局的倍数：1 = 64x64，2 = 128x128 的 HD 皮肤。 */
    static int TEX_SCALE = 1;

    public static void main(String[] args) throws Exception {
        if (args.length > 3) TEX_SCALE = Integer.parseInt(args[3]);
        BufferedImage src = ImageIO.read(new File(args[0]));
        System.out.println("原图 " + src.getWidth() + "x" + src.getHeight());

        boolean prepared = (src.getWidth() == 64 && src.getHeight() == 32);
        boolean hd = TEX_SCALE > 1;
        BufferedImage fixed = copy(src);
        if (!prepared && !hd) {
            SkinImageFixer.fix(fixed);
        }
        BufferedImage tex = (prepared || hd) ? fixed : crop64x32(fixed);

        Part hat = new Part("hat", 32, 0, 8, 8, 8, -4, 24, -4);
        hat.expand = 0.35;   // 帽子比头稍微大一点点，和 MITE 一样
        Part[] parts = {
                new Part("rightLeg", 0, 16, 4, 12, 4, -4, 0, -2),
                new Part("leftLeg", 0, 16, 4, 12, 4, 0, 0, -2),
                new Part("body", 16, 16, 8, 12, 4, -4, 12, -2),
                new Part("rightArm", 40, 16, 4, 12, 4, 4, 12, -2),
                new Part("leftArm", 40, 16, 4, 12, 4, -8, 12, -2),
                new Part("head", 0, 0, 8, 8, 8, -4, 24, -4),
                // MITE 的 bipedHeadwear：贴图偏移 (32,0)，就是现代皮肤的帽子层，原生渲染
        };
        if (!prepared) parts[parts.length - 1] = hat;

        int[] angles = {0, 90, 180, 270};
        String[] names = {"front", "right", "back", "left"};
        int cell = 160;
        BufferedImage out = new BufferedImage(cell * angles.length, cell * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(235, 235, 235));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        for (int i = 0; i < angles.length; i++) {
            BufferedImage view = render(tex, parts, angles[i]);
            g.drawImage(view, i * cell, 0, null);
        }
        // 第二行：烘焙前后对比（正面）
        BufferedImage before = crop64x32(src);
        g.drawImage(render(before, parts, 0), 0, cell, null);
        g.drawImage(render(tex, parts, 90), cell, cell, null);
        g.drawImage(render(tex, parts, 180), cell * 2, cell, null);
        g.drawImage(render(tex, parts, 270), cell * 3, cell, null);
        g.dispose();
        ImageIO.write(out, "png", new File(args.length > 1 ? args[1] : "/tmp/box_preview.png"));
        System.out.println("已写出 " + (args.length > 1 ? args[1] : "/tmp/box_preview.png"));
        System.out.println("第一行：烘焙后 正/右/背/左；第二行左：烘焙前正面，其余：烘焙后");

        // 单独放大腿部：上排=烘焙前，下排=烘焙后，每排 正/右/背/左
        Part[] legs = {
                new Part("rightLeg", 0, 16, 4, 12, 4, -4, 0, -2),
                new Part("leftLeg", 0, 16, 4, 12, 4, 0, 0, -2),
        };
        int lc = 150;
        BufferedImage legOut = new BufferedImage(lc * 4, lc * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D lg = legOut.createGraphics();
        lg.setColor(new Color(235, 235, 235));
        lg.fillRect(0, 0, legOut.getWidth(), legOut.getHeight());
        lg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int i = 0; i < 4; i++) {
            lg.drawImage(render(before, legs, angles[i], 7.0, 25, lc), i * lc, 0, null);
            lg.drawImage(render(tex, legs, angles[i], 7.0, 25, lc), i * lc, lc, null);
        }
        lg.dispose();
        String legPath = args.length > 2 ? args[2] : "/tmp/box_legs.png";
        ImageIO.write(legOut, "png", new File(legPath));
        System.out.println("已写出 " + legPath + "（上排烘焙前，下排烘焙后）");
    }

    // ---------------- 渲染 ----------------

    static BufferedImage render(BufferedImage tex, Part[] parts, double yawDeg) {
        return render(tex, parts, yawDeg, 3.4, 20, 160);
    }

    static BufferedImage render(BufferedImage tex, Part[] parts, double yawDeg, double scale,
                                double tiltDeg, int size) {
        int W = size, H = size;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(235, 235, 235));
        g.fillRect(0, 0, W, H);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        double yaw = Math.toRadians(yawDeg);
        double tilt = Math.toRadians(tiltDeg);
        double cx = W / 2.0, cy = H - 22;

        // 收集所有面
        java.util.List<Face> faces = new java.util.ArrayList<Face>();
        for (Part p : parts) {
            collectFaces(tex, p, faces);
        }
        // 按深度从远到近画
        faces.sort((a, b) -> Double.compare(b.depth, a.depth));
        for (Face f : faces) {
            drawFace(g, tex, f, yaw, tilt, scale, cx, cy);
        }
        g.dispose();
        return img;
    }

    static class Face {
        double[][] p = new double[4][3];  // 每个角: x,y,z
        double[][] uv = new double[4][2]; // 每个角: a,b
        int rx, ry, rw, rh;
        double depth;
    }

    static void collectFaces(BufferedImage tex, Part pt, java.util.List<Face> faces) {
        int k = TEX_SCALE;
        int u = pt.u * k, v = pt.v * k, w = pt.w * k, h = pt.h * k, d = pt.d * k;
        double X0 = (pt.x0 - pt.expand) * k, Y0 = (pt.y0 - pt.expand) * k, Z0 = (pt.z0 - pt.expand) * k;
        double X1 = (pt.x0 + pt.w + pt.expand) * k, Y1 = (pt.y0 + pt.h + pt.expand) * k, Z1 = (pt.z0 + pt.d + pt.expand) * k;

        // 角点顺序统一为：p0=(a0,b0) p1=(a1,b0) p2=(a1,b1) p3=(a0,b1)
        // a=贴图矩形的横坐标(0左1右)，b=纵坐标(0上1下)

        // 正面 (+Z)
        Face f = new Face();
        f.p[0] = new double[]{X0, Y1, Z1};
        f.p[1] = new double[]{X1, Y1, Z1};
        f.p[2] = new double[]{X1, Y0, Z1};
        f.p[3] = new double[]{X0, Y0, Z1};
        f.rx = u + d; f.ry = v + d; f.rw = w; f.rh = h;
        faces.add(f);

        // 背面 (-Z)：从后面看，x 方向反过来
        f = new Face();
        f.p[0] = new double[]{X1, Y1, Z0};
        f.p[1] = new double[]{X0, Y1, Z0};
        f.p[2] = new double[]{X0, Y0, Z0};
        f.p[3] = new double[]{X1, Y0, Z0};
        f.rx = u + 2 * d + w; f.ry = v + d; f.rw = w; f.rh = h;
        faces.add(f);

        // 右面 (+X)：a 沿 -z，b 沿 +y
        f = new Face();
        f.p[0] = new double[]{X1, Y1, Z1};
        f.p[1] = new double[]{X1, Y1, Z0};
        f.p[2] = new double[]{X1, Y0, Z0};
        f.p[3] = new double[]{X1, Y0, Z1};
        f.rx = u + d + w; f.ry = v + d; f.rw = d; f.rh = h;
        faces.add(f);

        // 左面 (-X)：a 沿 +z，b 沿 +y
        f = new Face();
        f.p[0] = new double[]{X0, Y1, Z0};
        f.p[1] = new double[]{X0, Y1, Z1};
        f.p[2] = new double[]{X0, Y0, Z1};
        f.p[3] = new double[]{X0, Y0, Z0};
        f.rx = u; f.ry = v + d; f.rw = d; f.rh = h;
        faces.add(f);

        // 顶面 (+Y)：a 沿 -x，b 沿 +z
        f = new Face();
        f.p[0] = new double[]{X1, Y1, Z0};
        f.p[1] = new double[]{X0, Y1, Z0};
        f.p[2] = new double[]{X0, Y1, Z1};
        f.p[3] = new double[]{X1, Y1, Z1};
        f.rx = u + d + w; f.ry = v; f.rw = w; f.rh = d;
        faces.add(f);

        // 底面 (-Y)：a 沿 -x，b 沿 -z
        f = new Face();
        f.p[0] = new double[]{X1, Y0, Z1};
        f.p[1] = new double[]{X0, Y0, Z1};
        f.p[2] = new double[]{X0, Y0, Z0};
        f.p[3] = new double[]{X1, Y0, Z0};
        f.rx = u + d; f.ry = v; f.rw = w; f.rh = d;
        faces.add(f);
    }

    static void drawFace(Graphics2D g, BufferedImage tex, Face f, double yaw, double tilt,
                         double scale, double cx, double cy) {
        double[][] sp = new double[4][2];
        double depth = 0;
        for (int i = 0; i < 4; i++) {
            double x = f.p[i][0], y = f.p[i][1], z = f.p[i][2];
            double xr = x * Math.cos(yaw) + z * Math.sin(yaw);
            double zr = -x * Math.sin(yaw) + z * Math.cos(yaw);
            double yr = y * Math.cos(tilt) - zr * Math.sin(tilt);
            double zr2 = y * Math.sin(tilt) + zr * Math.cos(tilt);
            sp[i][0] = cx + xr * scale;
            sp[i][1] = cy - yr * scale;
            depth += zr2;
        }
        f.depth = depth / 4.0;

        // 仿射映射：单位正方形 -> 平行四边形
        double ax = sp[1][0] - sp[0][0], ay = sp[1][1] - sp[0][1];
        double bx = sp[3][0] - sp[0][0], by = sp[3][1] - sp[0][1];
        // drawImage(Image, AffineTransform, ...) 走的是"图像像素坐标"，
        // 所以要先按贴图块的像素尺寸缩小，再映射到平行四边形
        AffineTransform at = new AffineTransform(ax, ay, bx, by, sp[0][0], sp[0][1]);
        at.concatenate(new AffineTransform(1.0 / f.rw, 0, 0, 1.0 / f.rh, 0, 0));

        Path2D poly = new Path2D.Double();
        poly.moveTo(sp[0][0], sp[0][1]);
        for (int i = 1; i < 4; i++) poly.lineTo(sp[i][0], sp[i][1]);
        poly.closePath();

        BufferedImage sub;
        try {
            sub = tex.getSubimage(f.rx, f.ry, f.rw, f.rh);
        } catch (Exception e) {
            return;
        }
        Graphics2D gg = (Graphics2D) g.create();
        gg.clip(poly);
        gg.drawImage(sub, at, null);
        gg.dispose();
    }

    static BufferedImage copy(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(s, 0, 0, null);
        return o;
    }

    static BufferedImage crop64x32(BufferedImage src) {
        BufferedImage o = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        o.createGraphics().drawImage(src, 0, 0, null);
        return o;
    }
}

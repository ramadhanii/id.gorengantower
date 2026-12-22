import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Draws the Play Store icon (512x512) and feature graphic (1024x500). Run: java tools/StoreGraphics.java store/graphics */
public class StoreGraphics {
    static final Color BODY = new Color(0xE9C46A), CRUST = new Color(0xB5822E), DOT = new Color(0xF6E7B8);
    static final Color PLATE = new Color(0xFBF7F0), RIM = new Color(0xD9CFC0);

    static Graphics2D g(BufferedImage im) {
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    static void piece(Graphics2D g, double x, double y, double w, double h, int seed) {
        double r = h * 0.9;
        g.setColor(CRUST); g.fill(new RoundRectangle2D.Double(x, y, w, h, r, r));
        g.setColor(BODY); g.fill(new RoundRectangle2D.Double(x, y, w, h * 0.82, r, r));
        g.setColor(new Color(255, 255, 255, 64));
        g.fill(new RoundRectangle2D.Double(x + h * 0.3, y + h * 0.14, w - h * 0.6, h * 0.16, h * 0.2, h * 0.2));
        g.setColor(DOT);
        int i = seed;
        for (double px = x + h * 0.25 + (seed * 7 % 5) * h * 0.12; px < x + w - h * 0.25; px += h * 0.55, i++) {
            double py = y + h * (0.38 + ((i * 37) % 3) * 0.12);
            g.fill(new Ellipse2D.Double(px, py, h * 0.22, h * 0.16));
        }
    }

    static void plate(Graphics2D g, double cx, double y, double w, double h) {
        g.setColor(RIM); g.fill(new RoundRectangle2D.Double(cx - w / 2, y, w, h, h * 2, h * 2));
        g.setColor(PLATE); g.fill(new RoundRectangle2D.Double(cx - w * 0.46, y - h * 0.15, w * 0.92, h * 0.6, h * 2, h * 2));
    }

    static void stack(Graphics2D g, double cx, double baseY, double w, double h, double[] offsets, double[] widths) {
        plate(g, cx, baseY, w * 1.35, h * 0.95);
        for (int i = 0; i < offsets.length; i++) {
            double pw = w * widths[i];
            piece(g, cx - pw / 2 + offsets[i] * w, baseY - h * 0.12 - (i + 1) * h, pw, h, i);
        }
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : ".");
        out.mkdirs();

        // Icon 512x512 (Play applies its own rounding mask).
        BufferedImage icon = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = g(icon);
        g.setPaint(new GradientPaint(0, 0, new Color(0xF7B955), 0, 512, new Color(0xF2A23A)));
        g.fillRect(0, 0, 512, 512);
        g.setColor(new Color(255, 255, 255, 50)); g.fill(new Ellipse2D.Double(300, 40, 190, 190));
        stack(g, 256, 380, 250, 58, new double[]{0, 0.06, -0.03, 0.02}, new double[]{1, 0.92, 0.88, 0.84});
        g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 255, 255, 200));
        for (int k = 0; k < 3; k++) {
            int x = 206 + k * 50;
            Path2D s = new Path2D.Double(); s.moveTo(x, 118); s.quadTo(x - 16, 96, x, 72);
            g.draw(s);
        }
        g.dispose();
        ImageIO.write(icon, "png", new File(out, "icon-512.png"));

        // Feature graphic 1024x500.
        BufferedImage fg = new BufferedImage(1024, 500, BufferedImage.TYPE_INT_RGB);
        g = g(fg);
        g.setPaint(new GradientPaint(0, 0, new Color(0xFFE8C7), 0, 500, new Color(0xFFC98B)));
        g.fillRect(0, 0, 1024, 500);
        g.setColor(new Color(0x8B5A3C)); g.fillRect(0, 430, 1024, 70);
        g.setColor(new Color(0, 0, 0, 34)); g.fillRect(0, 430, 1024, 12);
        g.setColor(new Color(255, 255, 255, 70)); g.fill(new Ellipse2D.Double(820, -60, 240, 240));
        stack(g, 760, 410, 250, 52, new double[]{0, 0.05, -0.04, 0.03, -0.02, 0.01}, new double[]{1, 0.94, 0.9, 0.86, 0.84, 0.8});
        g.setColor(new Color(0xA5321C));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 92));
        g.drawString("Gorengan", 60, 210);
        g.drawString("Tower", 60, 305);
        g.setColor(new Color(0x6E4A33));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        g.drawString("Tap. Drop. Stack!", 64, 370);
        g.dispose();
        ImageIO.write(fg, "png", new File(out, "feature-1024x500.png"));
        System.out.println("wrote " + out.getAbsolutePath());
    }
}

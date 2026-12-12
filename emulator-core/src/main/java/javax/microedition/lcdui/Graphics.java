package javax.microedition.lcdui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public class Graphics {
    private Graphics2D g2d;
    private int translateX = 0;
    private int translateY = 0;
    private int clipX, clipY, clipW, clipH; // lưu clip hiện tại
    private java.awt.Font currentFont = new java.awt.Font("Arial", java.awt.Font.PLAIN, 12);
    public static final int HCENTER  = 1;
    public static final int VCENTER  = 2;
    public static final int LEFT     = 4;
    public static final int RIGHT    = 8;
    public static final int TOP      = 16;
    public static final int BOTTOM   = 32;
    public static final int BASELINE = 64;

    public static final int TRANS_NONE = 0;
    public static final int TRANS_MIRROR_ROT180 = 1;
    public static final int TRANS_MIRROR = 2;
    public static final int TRANS_ROT180 = 3;
    public static final int TRANS_MIRROR_ROT270 = 4;
    public static final int TRANS_ROT90 = 5;
    public static final int TRANS_ROT270 = 6;
    public static final int TRANS_MIRROR_ROT90 = 7;
    // Constructor: nhận Graphics2D từ bên ngoài
    public Graphics(Graphics2D g2d) {
        this.g2d = g2d;
        this.g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        // Khởi tạo clip toàn bộ
        java.awt.Rectangle clip = g2d.getClipBounds();
        if (clip != null) {
            clipX = clip.x; clipY = clip.y; clipW = clip.width; clipH = clip.height;
        } else {
            clipW = Integer.MAX_VALUE; clipH = Integer.MAX_VALUE;
        }
    }

    // ==== Các phương thức MIDP ====

    public void setColor(int RGB) {
        int r = (RGB >> 16) & 0xFF;
        int g = (RGB >> 8) & 0xFF;
        int b = RGB & 0xFF;
        g2d.setColor(new Color(r, g, b));
    }

    public void setColor(int r, int g, int b) {
        g2d.setColor(new Color(r, g, b));
    }

    public void fillRect(int x, int y, int width, int height) {
        g2d.fillRect(x + translateX, y + translateY, width, height);
    }

    public void drawRect(int x, int y, int width, int height) {
        g2d.drawRect(x + translateX, y + translateY, width, height);
    }

    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        g2d.drawRoundRect(x + translateX, y + translateY, width, height, arcWidth, arcHeight);
    }

    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        g2d.fillRoundRect(x + translateX, y + translateY, width, height, arcWidth, arcHeight);
    }

    public void drawLine(int x1, int y1, int x2, int y2) {
        g2d.drawLine(x1 + translateX, y1 + translateY, x2 + translateX, y2 + translateY);
    }

    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        g2d.drawArc(x + translateX, y + translateY, width, height, startAngle, arcAngle);
    }

    public void translate(int x, int y) {
        translateX += x;
        translateY += y;
    }

    public int getTranslateX() {
        return translateX;
    }

    public int getTranslateY() {
        return translateY;
    }

    public void setClip(int x, int y, int width, int height) {
        clipX = x + translateX;
        clipY = y + translateY;
        clipW = width;
        clipH = height;
        g2d.setClip(clipX, clipY, clipW, clipH);
    }

    public void clipRect(int x, int y, int width, int height) {
        int newX = Math.max(clipX, x + translateX);
        int newY = Math.max(clipY, y + translateY);
        int newW = Math.min(clipX + clipW, x + translateX + width) - newX;
        int newH = Math.min(clipY + clipH, y + translateY + height) - newY;
        setClip(newX - translateX, newY - translateY, newW, newH);
    }

    // ==== Vẽ ảnh ====

    public void drawImage(Image img, int x, int y, int anchor) {
        int[] pos = resolveAnchor(x, y, img.getWidth(), img.getHeight(), anchor);
        g2d.drawImage(img.getBufferedImage(), pos[0] + translateX, pos[1] + translateY, null);
    }

    // ★ Cache transformed BufferedImage
    private static final java.util.Map<Long, BufferedImage> TRANSFORM_CACHE
            = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int MAX_TRANSFORM_CACHE = 1024;
    /** Gọi khi đổi bộ đồ họa: cache khóa theo identityHashCode của ảnh cũ nên phải xóa. */
    static void clearTransformCache() { TRANSFORM_CACHE.clear(); }
    public void drawRegion(Image src, int x_src, int y_src, int width, int height,
                           int transform, int x_dest, int y_dest, int anchor) {
        BufferedImage transformed;
        int newW = width, newH = height;

        // ★ Fast path: transform=0 → vẽ trực tiếp, không tạo buffer
        if (transform == 0) {
            BufferedImage srcBi = src.getBufferedImage();
            int[] pos = resolveAnchor(x_dest, y_dest, width, height, anchor);
            g2d.drawImage(srcBi,
                    pos[0] + translateX, pos[1] + translateY,
                    pos[0] + translateX + width, pos[1] + translateY + height,
                    x_src, y_src, x_src + width, y_src + height,
                    null);
            return;
        }

        // ★ Cache key: src + region + transform
        BufferedImage srcBi = src.getBufferedImage();
        // Ảnh biến thể có thể nhỏ hơn vùng game yêu cầu (vd ảnh 1x1 "tắt") → bỏ qua thay vì ném exception
        if (x_src < 0 || y_src < 0 || x_src + width > srcBi.getWidth() || y_src + height > srcBi.getHeight()) return;
        long cacheKey = ((long) System.identityHashCode(srcBi) << 40)
                | ((long) (x_src & 0x3FF) << 30)
                | ((long) (y_src & 0x3FF) << 20)
                | ((long) (width & 0x3FF) << 10)
                | (height & 0x3FF);
        cacheKey = cacheKey * 31 + transform;

        transformed = TRANSFORM_CACHE.get(cacheKey);
        if (transformed == null) {
            // Tạo mới
            BufferedImage sub = srcBi.getSubimage(x_src, y_src, width, height);
            AffineTransform at = new AffineTransform();

            switch (transform) {
                case 1: at.scale(1, -1); at.translate(0, -height); break;
                case 2: at.scale(-1, 1); at.translate(-width, 0); break;
                case 3: at.rotate(Math.PI); at.translate(-width, -height); break;
                case 4: at.rotate(-Math.PI / 2); at.scale(-1, 1); at.translate(0, -width); newW = height; newH = width; break;
                case 5: at.rotate(Math.PI / 2); at.translate(0, -width); newW = height; newH = width; break;
                case 6: at.rotate(-Math.PI / 2); at.translate(-height, 0); newW = height; newH = width; break;
                case 7: at.rotate(Math.PI / 2); at.scale(-1, 1); at.translate(-width, -height); newW = height; newH = width; break;
            }

            transformed = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2dTemp = transformed.createGraphics();
            g2dTemp.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2dTemp.drawImage(sub, at, null);
            g2dTemp.dispose();

            // Cache nếu chưa đầy
            if (TRANSFORM_CACHE.size() < MAX_TRANSFORM_CACHE) {
                TRANSFORM_CACHE.put(cacheKey, transformed);
            }
        }

        int[] pos = resolveAnchor(x_dest, y_dest, newW, newH, anchor);
        g2d.drawImage(transformed, pos[0] + translateX, pos[1] + translateY, null);
    }

    // ==== Vẽ chuỗi ====

    public void setFont(Font font) {
        currentFont = font.getAwtFont();
        g2d.setFont(currentFont);
    }

    public Font getFont() {
        return new Font(currentFont);
    }

    public void drawString(String str, int x, int y, int anchor) {
        java.awt.FontMetrics fm = g2d.getFontMetrics();
        int strWidth = fm.stringWidth(str);
        int strHeight = fm.getHeight();
        int[] pos = resolveAnchor(x, y, strWidth, strHeight, anchor);
        g2d.drawString(str, pos[0] + translateX, pos[1] + translateY + fm.getAscent());
    }

    // ==== Helper ====

    private int[] resolveAnchor(int x, int y, int width, int height, int anchor) {
        int ax = x, ay = y;
        if ((anchor & HCENTER) != 0)      ax -= width / 2;
        else if ((anchor & RIGHT) != 0)   ax -= width;
        // else LEFT (default = 0)

        if ((anchor & VCENTER) != 0)      ay -= height / 2;
        else if ((anchor & BOTTOM) != 0)  ay -= height;
        // else TOP (default = 0)

        return new int[]{ax, ay};
    }
    /** Cho phép thay Graphics2D mà không tạo object Graphics mới. */
    public void setGraphics2D(Graphics2D g2d) {
        this.g2d = g2d;
    }
}
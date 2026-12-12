package javax.microedition.lcdui;

import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Image {

    /**
     * "Ruột" của ảnh. Mọi Image nạp từ cùng một đường dẫn logic dùng chung 1 Slot,
     * nên đổi slot.bi là mọi nơi đang giữ Image (static field trong game, mọi account
     * của team) đều thấy ảnh mới ở lần vẽ kế tiếp.
     */
    private static final class Slot {
        final String logicalPath;                 // null nếu không nạp theo đường dẫn
        final WeakReference<ClassLoader> loader;  // weak: không giữ classloader của account
        volatile BufferedImage bi;

        Slot(String logicalPath, ClassLoader cl, BufferedImage bi) {
            this.logicalPath = logicalPath;
            this.loader = new WeakReference<>(cl);
            this.bi = bi;
        }
    }

    private final Slot slot;

    private Image(BufferedImage bi) { this.slot = new Slot(null, null, bi); }
    private Image(Slot slot)        { this.slot = slot; }

    // Tier 1a: ảnh nạp theo đường dẫn logic (đổi được bộ đồ họa realtime)
    private static final Map<String, SoftReference<Slot>> PATH_CACHE = new ConcurrentHashMap<>();

    // Tier 1b: ảnh nạp từ byte[] (dữ liệu RMS/server) – không thuộc bộ đồ họa
    private static final Map<String, SoftReference<BufferedImage>> MEM_CACHE = new ConcurrentHashMap<>();

    // Tier 2: disk cache
    private static final File DISK_CACHE_DIR = new File(
            System.getProperty("user.home"), ".microemulator/cache/images");

    public static Image createImage(String path) throws IOException {
        // Zoom > 1: đường dẫn /x1/... viết cứng trong game cũng đi theo zoom (thiếu bản x2 thì lấy x1 phóng to)
        int zoom = GraphicsVariants.zoom();
        if (zoom > 1 && path.startsWith("/x1/")) path = "/x" + zoom + path.substring(3);
        SoftReference<Slot> ref = PATH_CACHE.get(path);
        Slot s = ref != null ? ref.get() : null;
        if (s != null) return new Image(s);

        final ClassLoader cl = Thread.currentThread().getContextClassLoader();
        final Slot[] holder = new Slot[1];
        final IOException[] err = new IOException[1];
        // compute: 2 thread cùng nạp 1 path vẫn chỉ ra 1 Slot (để đổi realtime không sót)
        PATH_CACHE.compute(path, (k, old) -> {
            Slot cur = old != null ? old.get() : null;
            if (cur == null) {
                try {
                    cur = new Slot(k, cl, loadLogical(k, cl));
                    old = new SoftReference<>(cur);
                } catch (IOException e) {
                    err[0] = e;
                    return old;
                }
            }
            holder[0] = cur;
            return old;
        });
        if (err[0] != null) throw err[0];
        return new Image(holder[0]);
    }

    public static Image createImage(byte[] data, int offset, int len) throws IOException {
        String key = md5(data, offset, len);
        SoftReference<BufferedImage> ref = MEM_CACHE.get(key);
        BufferedImage bi = ref != null ? ref.get() : null;
        if (bi != null) return new Image(bi);

        bi = loadFromDisk(key);
        if (bi == null) {
            bi = javax.imageio.ImageIO.read(new ByteArrayInputStream(data, offset, len));
            if (bi == null) throw new IOException("Decode failed");
            saveToDisk(key, bi);
        }
        MEM_CACHE.put(key, new SoftReference<>(bi));
        return new Image(bi);
    }

    public static Image createImage(InputStream stream) throws IOException {
        BufferedImage bi = javax.imageio.ImageIO.read(stream);
        if (bi == null) throw new IOException("Decode failed");
        return new Image(bi);
    }

    public static Image createImage(int width, int height) {
        return new Image(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB));
    }

    public static Image createRGBImage(int[] rgb, int width, int height, boolean processAlpha) {
        int type = processAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage bi = new BufferedImage(width, height, type);
        bi.setRGB(0, 0, width, height, rgb, 0, width);
        return new Image(bi);
    }

    public int getWidth() { return slot.bi.getWidth(); }
    public int getHeight() { return slot.bi.getHeight(); }
    public Graphics getGraphics() { return new Graphics(slot.bi.createGraphics()); }
    public BufferedImage getBufferedImage() { return slot.bi; }

    // ------------------------------------------------------------------
    //  Bộ đồ họa (biến thể): nạp theo đường dẫn logic + đổi realtime
    // ------------------------------------------------------------------

    /** Thử lần lượt: biến thể đang chọn → bản gốc → chính đường dẫn logic. */
    private static BufferedImage loadLogical(String logicalPath, ClassLoader cl) throws IOException {
        for (String physical : GraphicsVariants.candidates(logicalPath)) {
            BufferedImage bi = loadPhysical(physical, cl);
            if (bi != null) return bi;
        }
        // Thiếu bản /xN (N > 1): lấy bản /x1 rồi phóng N lần (nearest) để bố cục không lệch
        Matcher m = ZOOM_PREFIX.matcher(logicalPath);
        if (m.matches()) {
            int n = Integer.parseInt(m.group(1));
            if (n > 1) {
                for (String physical : GraphicsVariants.candidates("/x1" + m.group(2))) {
                    BufferedImage bi = loadScaled(physical, n, cl);
                    if (bi != null) {
                        GraphicsVariants.reportFallback("X1_SCALED", logicalPath);
                        return bi;
                    }
                }
            }
        }
        throw new IOException("Resource not found: " + logicalPath);
    }

    private static final Pattern ZOOM_PREFIX = Pattern.compile("^/x(\\d+)(/.*)$");

    /** Ảnh x1 phóng n lần, có disk cache riêng (khóa khác với ảnh x1 gốc). */
    private static BufferedImage loadScaled(String x1Physical, int n, ClassLoader cl) {
        String key = md5("scaled" + n + ":" + x1Physical);
        BufferedImage bi = loadFromDisk(key);
        if (bi != null) return bi;
        BufferedImage src = loadPhysical(x1Physical, cl);
        if (src == null) return null;
        int w = src.getWidth() * n, h = src.getHeight() * n;
        bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = bi.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        saveToDisk(key, bi);
        return bi;
    }

    /** Disk cache (.raw) → nếu chưa có thì decode PNG trong resource rồi ghi cache. */
    private static BufferedImage loadPhysical(String physicalPath, ClassLoader cl) {
        String key = md5(physicalPath);
        BufferedImage bi = loadFromDisk(key);
        if (bi != null) return bi;
        InputStream is = openResource(physicalPath, cl);
        if (is == null) return null;
        try {
            bi = javax.imageio.ImageIO.read(is);
        } catch (IOException e) {
            return null;
        } finally {
            try { is.close(); } catch (IOException ignored) {}
        }
        if (bi == null) return null;
        saveToDisk(key, bi);
        return bi;
    }

    /**
     * Thay ruột mọi ảnh ĐANG SỐNG thuộc nhóm {@code group} theo biến thể đang chọn.
     * Ảnh nào nạp lỗi thì giữ nguyên ảnh cũ. Gọi từ GraphicsVariants.select().
     * @return số ảnh đã thay
     */
    static int reloadGroup(String group) {
        final int[] n = {0};
        for (String key : new ArrayList<>(PATH_CACHE.keySet())) {
            if (!group.equals(GraphicsVariants.groupOf(key))) continue;
            PATH_CACHE.computeIfPresent(key, (k, ref) -> {
                Slot s = ref.get();
                if (s == null) return null;                    // đã bị GC → bỏ entry
                try {
                    s.bi = loadLogical(k, s.loader.get());     // gán reference: nguyên tử, không bị xé hình
                    n[0]++;
                } catch (IOException ignored) { /* giữ ảnh cũ */ }
                return ref;
            });
        }
        return n[0];
    }

    // ------------------------------------------------------------------

    private static InputStream openResource(String path, ClassLoader cl) {
        String clean = path.startsWith("/") ? path.substring(1) : path;
        ClassLoader c = (cl != null) ? cl : Thread.currentThread().getContextClassLoader();
        InputStream is = (c != null) ? c.getResourceAsStream(clean) : null;
        if (is == null) is = Image.class.getResourceAsStream(path);
        return is;
    }

    private static void saveToDisk(String key, BufferedImage bi) {
        try {
            DISK_CACHE_DIR.mkdirs();
            File f = new File(DISK_CACHE_DIR, key + ".raw");
            File tmp = new File(DISK_CACHE_DIR, key + ".tmp");
            try (DataOutputStream out = new DataOutputStream(
                    new BufferedOutputStream(new FileOutputStream(tmp)))) {
                out.writeInt(bi.getWidth());
                out.writeInt(bi.getHeight());
                int w = bi.getWidth(), h = bi.getHeight();
                int[] pixels = bi.getRGB(0, 0, w, h, null, 0, w);
                for (int p : pixels) out.writeInt(p);
            }
            tmp.renameTo(f);
        } catch (Exception ignored) {}
    }

    private static BufferedImage loadFromDisk(String key) {
        File f = new File(DISK_CACHE_DIR, key + ".raw");
        if (!f.exists()) return null;
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(f)))) {
            int w = in.readInt(), h = in.readInt();
            int[] pixels = new int[w * h];
            for (int i = 0; i < pixels.length; i++) pixels[i] = in.readInt();
            BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            bi.setRGB(0, 0, w, h, pixels, 0, w);
            return bi;
        } catch (Exception e) { return null; }
    }

    private static String md5(String s) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("MD5")
                    .digest(s.getBytes("UTF-8"));
            return toHex(d);
        } catch (Exception e) { return "s_" + s.hashCode(); }
    }

    private static String md5(byte[] data, int offset, int len) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            md.update(data, offset, len);
            return toHex(md.digest());
        } catch (Exception e) { return "b_" + (offset + len); }
    }

    private static String toHex(byte[] d) {
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}

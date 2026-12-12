package javax.microedition.lcdui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quản lý các BỘ ĐỒ HỌA (biến thể thư mục ảnh trong /x1) và đổi realtime.
 *
 * Quy ước thư mục:  x1/<nhóm>_<biến thể>/...   ví dụ  x1/bg_gdl/bg00.png
 * Game vẫn gọi đường dẫn logic  /x1/bg/bg00.png  → class này đổi sang thư mục biến thể đang chọn.
 * Thư mục KHÔNG khai báo ở đây (font, del, export, eff...) được nạp nguyên như cũ.
 *
 * ┌─ THÊM / SỬA / BỚT ─────────────────────────────────────────────────────────┐
 * │ • Thêm biến thể mới : thêm  v("tên", false)  vào đúng dòng group(...) của nhóm. │
 * │ • Thêm nhóm mới     : thêm 1 dòng group("tên_nhóm", v(...), v(...));            │
 * │ • Chọn bộ mặc định khi mở game: đặt true cho đúng 1 biến thể mỗi nhóm.         │
 * │ • Biến thể ĐẦU TIÊN của mỗi nhóm là "bản gốc" – dùng làm dự phòng khi thư mục  │
 * │   biến thể khác thiếu file.                                                    │
 * │ Panel "Cài đặt đồ họa" tự dựng radio từ bảng này, không cần sửa thêm gì.        │
 * └────────────────────────────────────────────────────────────────────────────────┘
 *
 * Trạng thái chỉ nằm trong RAM của process team: không lưu file, mở lại app là về mặc định.
 *
 * Hai chế độ (mỗi process team một chế độ, chọn theo nhóm trong LeftControlBar, mặc định x1):
 *   x1 = bản nhẹ: bộ mặc định là các biến thể đánh dấu true bên dưới.
 *   x2 = bản đẹp (PC): nạp FULL bản gốc = biến thể ĐẦU TIÊN của mỗi nhóm.
 * Panel "Cài đặt đồ họa" dùng chung cho cả hai chế độ.
 */
public final class GraphicsVariants {

    // ------------------------------------------------------------------
    //  Zoom của game: 1 = bản nhẹ (/x1, mặc định), 2 = bản đẹp "đồ họa PC" (/x2).
    //  Manager truyền -Dgame.zoom=1|2 khi mở team theo cài đặt của nhóm.
    //  PHẢI nằm TRÊN bảng khai báo bên dưới (thứ tự khởi tạo static).
    // ------------------------------------------------------------------
    public static final int DEFAULT_ZOOM = 1;
    private static final int ZOOM = Math.max(1, Integer.getInteger("game.zoom", DEFAULT_ZOOM));

    public static int zoom() { return ZOOM; }

    // =====================================================================
    //                     KHAI BÁO BỘ ĐỒ HỌA (chỉnh ở đây)
    // =====================================================================
    //  v(tên biến thể, nạp mặc định khi mở game?)
    private static final Map<String, Group> GROUPS = new LinkedHashMap<>();
    private static final Map<String, String> NOTES = new LinkedHashMap<>();   // phải khai báo TRƯỚC khối static
    static {
        group("bg",  v("goc", false), v("gdl", true),  v("darkmode", false));
        group("t",   v("goc", false), v("gdl", true),  v("darkmode", false));
        group("e",   v("goc", true),  v("gdl", false));
        group("hd",  v("goc", true),  v("darkmode", false));
        group("img", v("goc", true),  v("darkmode", false));
        group("u",   v("goc", true));
        // Nhóm không có thư mục ảnh: màu nền khi KHÔNG vẽ ảnh nền (x1, hoặc x2 khi bg tắt).
        //   den = nền đen (mặc định)   troi = màu trời theo từng map
        group("nen", v("den", true), v("troi", false));

        note("bg",  "Ảnh nền trời/đồi núi – chỉ có tác dụng ở chế độ đồ họa đẹp x2 (x1 không dùng ảnh nền)");
        note("nen", "Màu nền khi không có ảnh nền: den = đen, troi = màu trời theo map");
    }
    // =====================================================================

    /** Một biến thể: tên + có là mặc định không. */
    public static final class Variant {
        public final String name;
        final boolean def;
        Variant(String name, boolean def) { this.name = name; this.def = def; }
    }

    /** Một nhóm (cụm) ảnh, ví dụ "bg" gồm goc / gdl / darkmode. */
    public static final class Group {
        public final String name;
        private final List<String> variants = new ArrayList<>();
        private final String x1Default;          // biến thể đánh dấu true (bản nhẹ)
        private volatile String selected;
        volatile int version;                    // tăng mỗi lần đổi biến thể

        Group(String name, Variant... vs) {
            this.name = name;
            String firstTrue = null;
            for (Variant v : vs) {
                variants.add(v.name);
                if (v.def && firstTrue == null) firstTrue = v.name;
            }
            this.x1Default = firstTrue != null ? firstTrue : variants.get(0);
            this.selected = defaultVariant(ZOOM);
        }

        public List<String> variants()      { return Collections.unmodifiableList(variants); }
        /** Bộ mặc định của zoom đang chạy trong process này. */
        public String defaultVariant()      { return defaultVariant(ZOOM); }
        /** x1 (zoom 1): biến thể đánh dấu true. x2 trở lên: nạp FULL = biến thể đầu tiên (bản gốc). */
        public String defaultVariant(int zoom) { return zoom >= 2 ? variants.get(0) : x1Default; }
        public String selected()            { return selected; }
        String base()                       { return variants.get(0); }
    }

    private static Variant v(String name, boolean def) { return new Variant(name, def); }

    private static void note(String group, String text) { NOTES.put(group, text); }
    /** Ghi chú ngắn của nhóm cho panel (có thể null). */
    public static String note(String group) { return NOTES.get(group); }

    private static void group(String name, Variant... vs) {
        if (vs.length == 0) throw new IllegalArgumentException("group " + name + " không có biến thể");
        GROUPS.put(name, new Group(name, vs));
    }

    private GraphicsVariants() {}

    // ------------------------------------------------------------------
    //  Nhật ký ảnh còn dùng bản x1 (zoom > 1): ~/.microemulator/x2-fallback.txt
    //  Mỗi dòng:  loại <TAB> nội dung   (mỗi dòng ghi một lần cho mỗi process)
    //    X1_SCALED     /x2/... không có, game lấy /x1/... phóng lên
    //    SMALL_MISSING id ảnh Small không có bản x2 cục bộ (lấy từ RMS/server)
    // ------------------------------------------------------------------
    private static final java.util.Set<String> LOGGED =
            java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<String, Boolean>());
    private static final java.io.File FALLBACK_LOG =
            new java.io.File(System.getProperty("user.home"), ".microemulator/x2-fallback.txt");

    public static void reportFallback(String kind, String what) {
        if (ZOOM <= 1 || LOGGED.size() > 20000) return;
        String line = kind + "\t" + what;
        if (!LOGGED.add(line)) return;
        try {
            FALLBACK_LOG.getParentFile().mkdirs();
            try (java.io.FileWriter w = new java.io.FileWriter(FALLBACK_LOG, true)) {
                w.write(line + System.lineSeparator());
            }
        } catch (java.io.IOException ignored) { }
    }

    // ------------------------------------------------------------------
    //  Truy vấn (panel dùng)
    // ------------------------------------------------------------------

    /** Danh sách nhóm theo đúng thứ tự khai báo. */
    public static List<Group> groups() {
        return Collections.unmodifiableList(new ArrayList<>(GROUPS.values()));
    }

    /** Số lần nhóm đã đổi biến thể – game so sánh để biết cần tính lại bố cục (vd nền trời). */
    public static int version(String group) {
        Group g = GROUPS.get(group);
        return g == null ? 0 : g.version;
    }

    public static String selected(String group) {
        Group g = GROUPS.get(group);
        return g == null ? null : g.selected;
    }

    /** Dạng chuỗi gửi qua IPC:  bg:gdl,t:gdl,e:goc,... */
    public static String encodeState() {
        StringBuilder sb = new StringBuilder();
        for (Group g : GROUPS.values()) {
            if (sb.length() > 0) sb.append(',');
            sb.append(g.name).append(':').append(g.selected);
        }
        return sb.toString();
    }

    public static Map<String, String> decodeState(String s) {
        Map<String, String> m = new LinkedHashMap<>();
        if (s == null || s.isEmpty()) return m;
        for (String part : s.split(",")) {
            int i = part.indexOf(':');
            if (i > 0) m.put(part.substring(0, i), part.substring(i + 1));
        }
        return m;
    }

    // ------------------------------------------------------------------
    //  Đổi realtime
    // ------------------------------------------------------------------

    /**
     * Đổi 1 nhóm sang biến thể mới và thay ảnh đang chạy ngay lập tức.
     * @return false nếu nhóm/biến thể không tồn tại.
     */
    public static boolean select(String group, String variant) {
        Group g = GROUPS.get(group);
        if (g == null || variant == null || !g.variants.contains(variant)) return false;
        synchronized (g) {
            if (variant.equals(g.selected)) return true;
            g.selected = variant;                 // ảnh nạp MỚI sẽ theo biến thể này
            g.version++;
            Image.reloadGroup(group);             // ảnh ĐÃ nạp được thay ruột tại chỗ
            Graphics.clearTransformCache();       // cache ảnh xoay/lật còn trỏ ảnh cũ
        }
        return true;
    }

    /** Đưa mọi nhóm về bộ mặc định. */
    public static void resetToDefaults() {
        for (Group g : GROUPS.values()) select(g.name, g.defaultVariant());
    }

    // ------------------------------------------------------------------
    //  Phân giải đường dẫn (Image dùng)
    // ------------------------------------------------------------------

    private static final Pattern PATH = Pattern.compile("^(/x\\d+)/([^/]+)/(.+)$");

    /** Nhóm của đường dẫn logic (vd "/x1/bg/bg00.png" → "bg"), hoặc null nếu không thuộc nhóm nào. */
    static String groupOf(String logicalPath) {
        Matcher m = PATH.matcher(logicalPath);
        if (!m.matches()) return null;
        return GROUPS.containsKey(m.group(2)) ? m.group(2) : null;
    }

    /**
     * Danh sách đường dẫn thật cần thử theo thứ tự:
     *  1) thư mục biến thể đang chọn, 2) thư mục bản gốc (nếu khác), 3) chính đường dẫn logic
     *  (để vẫn chạy được nếu x1 chưa tách biến thể).
     */
    static List<String> candidates(String logicalPath) {
        List<String> out = new ArrayList<>(3);
        Matcher m = PATH.matcher(logicalPath);
        if (m.matches()) {
            Group g = GROUPS.get(m.group(2));
            if (g != null) {
                String prefix = m.group(1) + "/" + g.name + "_";
                String rest = "/" + m.group(3);
                out.add(prefix + g.selected + rest);
                if (!g.selected.equals(g.base())) out.add(prefix + g.base() + rest);
            }
        }
        out.add(logicalPath);
        return out;
    }
}

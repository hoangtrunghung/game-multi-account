package javax.microedition.rms;

import java.io.*;
import java.util.*;

public class RecordStore {
    private static Map<String, RecordStore> openStores = new HashMap<>();
    private static final Object GLOBAL_RMS_LOCK = new Object();   // ← THÊM
    private String name;
    private File storeFile;
    private List<byte[]> records = new ArrayList<>();
    private boolean open = true;
    private int nextRecordId = 1;
    private boolean useRSFormat = false;

    private RecordStore(String name, File file) {
        this.name = name;
        this.storeFile = file;
    }


    /** Thử resolve acc từ AccountContext qua reflection — trả null nếu không có context. */
    private static Character tryResolveAcc() {
        try {
            ClassLoader ctx = Thread.currentThread().getContextClassLoader();
            if (ctx == null) return null;
            Class<?> ctxClass = ctx.loadClass("com.yourorg.context.AccountContext");
            java.lang.reflect.Method m = ctxClass.getMethod("resolve");
            Object r = m.invoke(null);
            return (r instanceof Character) ? (Character) r : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Thử resolve suite name từ AccountContext qua reflection — trả null nếu không có. */
    private static String tryResolveSuite() {
        try {
            ClassLoader ctx = Thread.currentThread().getContextClassLoader();
            if (ctx == null) return null;
            Class<?> ctxClass = ctx.loadClass("com.yourorg.context.AccountContext");
            java.lang.reflect.Method m = ctxClass.getMethod("resolveSuite");
            Object r = m.invoke(null);
            return r != null ? r.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static RecordStore openRecordStore(String recordStoreName, boolean createIfNecessary)
            throws RecordStoreException, RecordStoreNotFoundException {

        // ★ Cố gắng resolve account + suite từ context
        Character acc = tryResolveAcc();
        String suiteName = tryResolveSuite();

        if (acc == null || suiteName == null) {
            // Không có context game → fallback legacy (rms_data/*.dat)
            File dir = new File("rms_data");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, recordStoreName + ".dat");
            return openRecordStoreAtFile(recordStoreName, file, createIfNecessary, false);
        }

        // ★ New behavior: ~/.microemulator/suite-<name>/<acc>vj<name>.rs
        String prefix = (acc == 0) ? "" : String.valueOf(acc);
        String fullName = prefix + "vj" + recordStoreName;

        File dir = new File(System.getProperty("user.home"),
                ".microemulator/suite-" + suiteName);
        if (!dir.exists()) dir.mkdirs();

        File rsFile = new File(dir, fullName + ".rs");
        return openRecordStoreAtFile(fullName, rsFile, createIfNecessary, true);
    }

    public static void deleteRecordStore(String recordStoreName) throws RecordStoreException {
        Character acc = tryResolveAcc();
        String suiteName = tryResolveSuite();

        if (acc == null || suiteName == null) {
            File file = new File("rms_data", recordStoreName + ".dat");
            synchronized (GLOBAL_RMS_LOCK) {
                openStores.remove(file.getAbsolutePath());
                if (file.exists()) file.delete();
            }
            return;
        }

        String prefix = (acc == 0) ? "" : String.valueOf(acc);
        String fullName = prefix + "vj" + recordStoreName;

        File dir = new File(System.getProperty("user.home"),
                ".microemulator/suite-" + suiteName);
        File rsFile = new File(dir, fullName + ".rs");

        synchronized (GLOBAL_RMS_LOCK) {
            openStores.remove(rsFile.getAbsolutePath());   // ★ xóa cache
            if (rsFile.exists()) rsFile.delete();
        }
    }

    /** Mở file cụ thể, hỗ trợ format MicroEmulator .rs. */
    public static RecordStore openRecordStoreAtFile(String recordStoreName, File file,
                                                    boolean createIfNecessary, boolean rsFormat)
            throws RecordStoreException, RecordStoreNotFoundException {

        synchronized (GLOBAL_RMS_LOCK) {
            String key = file.getAbsolutePath();
            RecordStore store = openStores.get(key);
            if (store != null && store.open) return store;

            boolean fileValid = file.exists() && file.length() > 30;
            if (!fileValid && !createIfNecessary) {
                throw new RecordStoreNotFoundException(
                        "RecordStore " + recordStoreName + " not found or empty: " + file);
            }
            if (!fileValid && file.exists()) {
                file.delete();
            }
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();

            store = new RecordStore(recordStoreName, file);
            store.useRSFormat = rsFormat;
            store.load();
            openStores.put(key, store);
            return store;
        }
    }

    public void closeRecordStore() throws RecordStoreNotOpenException {
        synchronized (GLOBAL_RMS_LOCK) {
            checkOpen();
            save();
            open = false;
            openStores.remove(storeFile.getAbsolutePath());
        }
    }

    public int getNumRecords() throws RecordStoreNotOpenException {
        checkOpen();
        int count = 0;
        for (byte[] r : records) if (r != null) count++;
        return count;
    }

    public int addRecord(byte[] data, int offset, int numBytes)
            throws RecordStoreNotOpenException, RecordStoreFullException {
        checkOpen();
        byte[] rec = new byte[numBytes];
        System.arraycopy(data, offset, rec, 0, numBytes);
        records.add(rec);
        save();
        return nextRecordId++;
    }

    public void setRecord(int recordId, byte[] newData, int offset, int numBytes)
            throws RecordStoreNotOpenException, InvalidRecordIDException {
        checkOpen();
        int idx = recordIdToIndex(recordId);
        if (idx < 0) throw new InvalidRecordIDException("Invalid id " + recordId);
        byte[] rec = new byte[numBytes];
        System.arraycopy(newData, offset, rec, 0, numBytes);
        records.set(idx, rec);
        save();
    }

    public byte[] getRecord(int recordId)
            throws RecordStoreNotOpenException, InvalidRecordIDException {
        checkOpen();
        int idx = recordIdToIndex(recordId);
        if (idx < 0) throw new InvalidRecordIDException("Invalid id " + recordId);
        byte[] r = records.get(idx);
        return r == null ? null : r.clone();
    }

    public int getRecord(int recordId, byte[] buffer, int offset)
            throws RecordStoreNotOpenException, InvalidRecordIDException {
        checkOpen();
        int idx = recordIdToIndex(recordId);
        if (idx < 0) throw new InvalidRecordIDException("Invalid id " + recordId);
        byte[] rec = records.get(idx);
        if (rec == null) return 0;
        System.arraycopy(rec, 0, buffer, offset, rec.length);
        return rec.length;
    }

    public int getRecordSize(int recordId)
            throws RecordStoreNotOpenException, InvalidRecordIDException {
        checkOpen();
        int idx = recordIdToIndex(recordId);
        if (idx < 0) throw new InvalidRecordIDException("Invalid id " + recordId);
        byte[] rec = records.get(idx);
        return rec == null ? 0 : rec.length;
    }

    public void deleteRecord(int recordId)
            throws RecordStoreNotOpenException, InvalidRecordIDException {
        checkOpen();
        int idx = recordIdToIndex(recordId);
        if (idx < 0) throw new InvalidRecordIDException("Invalid id " + recordId);
        records.set(idx, null);
        save();
    }

    public int getNextRecordID() throws RecordStoreNotOpenException {
        checkOpen();
        return nextRecordId;
    }

    public String getName() throws RecordStoreNotOpenException {
        checkOpen();
        return name;
    }

    public long getLastModified() throws RecordStoreNotOpenException {
        checkOpen();
        return storeFile.lastModified();
    }

    public int getSize() throws RecordStoreNotOpenException {
        checkOpen();
        int total = 0;
        for (byte[] r : records) if (r != null) total += r.length;
        return total;
    }

    public int getSizeAvailable() throws RecordStoreNotOpenException { return Integer.MAX_VALUE; }

    public void addRecordListener(RecordListener listener) {}
    public void removeRecordListener(RecordListener listener) {}
    public RecordEnumeration enumerateRecords(RecordFilter filter, RecordComparator comparator, boolean keepUpdated)
            throws RecordStoreNotOpenException {
        checkOpen();
        return new SimpleRecordEnumeration(records, filter, comparator);
    }

    // ==== Internal ====

    private void checkOpen() throws RecordStoreNotOpenException {
        if (!open) throw new RecordStoreNotOpenException("Store " + name + " is closed");
    }

    private int recordIdToIndex(int recordId) {
        int id = 1;
        for (int i = 0; i < records.size(); i++) {
            if (id == recordId) return i;
            id++;
        }
        return -1;
    }

    private void save() {
        try {
            if (useRSFormat) saveAsRS(); else saveAsDat();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void saveAsDat() throws IOException {
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(storeFile))) {
            out.writeInt(nextRecordId);
            out.writeInt(records.size());
            for (byte[] r : records) {
                out.writeInt(r == null ? -1 : r.length);
                if (r != null) out.write(r);
            }
        }
    }

    private void saveAsRS() throws IOException {
        File tmp = new File(storeFile.getAbsolutePath() + ".tmp");

        // Dọn tmp cũ (có thể do lần crash trước)
        if (tmp.exists()) {
            try { tmp.delete(); } catch (Exception ignored) {}
        }

        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(tmp))) {
            byte[] nameBytes = name.getBytes("UTF-8");
            out.writeShort(nameBytes.length);
            out.write(nameBytes);

            int totalData = 0;
            for (byte[] r : records) if (r != null) totalData += r.length;

            out.writeInt(totalData);
            out.writeInt(0x000001A0);
            out.writeInt((int) System.currentTimeMillis());
            out.writeInt(records.size() + 1);
            out.writeInt(records.size());

            for (byte[] r : records) {
                if (r == null) out.writeInt(-1);
                else { out.writeInt(r.length); out.write(r); }
            }
            out.flush();
        }

        // Atomic rename (Windows-safe)
        if (storeFile.exists()) {
            try { storeFile.delete(); } catch (Exception ignored) {}
        }
        if (!tmp.renameTo(storeFile)) {
            try (java.io.InputStream in = new FileInputStream(tmp);
                 java.io.OutputStream out = new FileOutputStream(storeFile)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            tmp.delete();
        }
    }    private void load() {
        if (!storeFile.exists()) return;
        try {
            if (useRSFormat) loadFromRS(); else loadFromDat();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadFromDat() throws IOException {
        try (DataInputStream in = new DataInputStream(new FileInputStream(storeFile))) {
            nextRecordId = in.readInt();
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                int len = in.readInt();
                if (len < 0) records.add(null);
                else { byte[] r = new byte[len]; in.readFully(r); records.add(r); }
            }
        }
    }

    private void loadFromRS() throws IOException {
        try (DataInputStream in = new DataInputStream(new FileInputStream(storeFile))) {
            try {
                int nameLen = in.readUnsignedShort();
                byte[] nameBytes = new byte[nameLen];
                in.readFully(nameBytes);

                in.readInt();                       // sizeUsed
                in.readInt();                       // version
                in.readInt();                       // lastModified
                nextRecordId = in.readInt();
                int numRecords = in.readInt();

                for (int i = 0; i < numRecords; i++) {
                    int recSize = in.readInt();
                    if (recSize < 0) {
                        records.add(null);
                    } else {
                        byte[] data = new byte[recSize];
                        in.readFully(data);
                        records.add(data);
                    }
                }
            } catch (java.io.EOFException eof) {
                System.out.println("RecordStore '" + name + "' file rỗng/hỏng, coi như empty");
                records.clear();
                nextRecordId = 1;
            }
        }
    }

    // ==== Simple enumeration ====
    private static class SimpleRecordEnumeration implements RecordEnumeration {
        private List<byte[]> records;
        private int[] order;
        private int cursor = 0;

        SimpleRecordEnumeration(List<byte[]> records, RecordFilter filter, RecordComparator comparator) {
            this.records = records;
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < records.size(); i++) {
                if (filter == null || filter.matches(records.get(i))) idx.add(i);
            }
            if (comparator != null) idx.sort((a, b) -> comparator.compare(records.get(a), records.get(b)));
            order = new int[idx.size()];
            for (int i = 0; i < idx.size(); i++) order[i] = idx.get(i);
        }

        public int numRecords() { return order.length; }
        public byte[] nextRecord() { return records.get(order[cursor++]).clone(); }
        public int nextRecordId() { return order[cursor] + 1; }
        public byte[] previousRecord() { return records.get(order[--cursor]).clone(); }
        public int previousRecordId() { return order[cursor] + 1; }
        public void reset() { cursor = 0; }
        public boolean hasNextElement() { return cursor < order.length; }
        public boolean hasPreviousElement() { return cursor > 0; }
        public void destroy() {}
        public void keepUpdated(boolean keepUpdated) {}
        public boolean isKeptUpdated() { return false; }
        public void rebuild() {}
    }
}
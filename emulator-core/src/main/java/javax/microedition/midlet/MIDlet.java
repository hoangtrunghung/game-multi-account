package javax.microedition.midlet;

public abstract class MIDlet {

    protected abstract void startApp();
    protected abstract void pauseApp();
    protected abstract void destroyApp(boolean unconditional);

    public final void notifyDestroyed() {
        // Tạm thời không làm gì
    }

    public final void notifyPaused() {
        // Tạm thời không làm gì
    }

    public final String getAppProperty(String key) {
        // Có thể đọc từ file cấu hình sau
        return "";
    }

    /**
     * Mở URL bằng trình duyệt hệ thống (desktop).
     * Trong MIDP gốc, phương thức này có thể ném ConnectionNotFoundException.
     * Trên desktop, ta dùng Desktop.browse() và trả về true/false.
     */
    public final boolean platformRequest(String url)
            throws ConnectionNotFoundException {
        try {
            java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ==== Bridge methods cho EmulatorInstance ====

    public final void callStartApp() {
        startApp();
    }

    public final void callPauseApp() {
        pauseApp();
    }

    public final void callDestroyApp(boolean unconditional) {
        destroyApp(unconditional);
    }
}
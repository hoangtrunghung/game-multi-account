package javax.microedition.lcdui;

public abstract class Canvas extends Displayable {
    // Các hằng phím nếu cần
    public static final int KEY_NUM0 = 48;
    // ...

    // ★★★ THÊM 2 DÒNG NÀY ★★★
    public static volatile int GLOBAL_WIDTH  = 0;
    public static volatile int GLOBAL_HEIGHT = 0;

    private boolean fullScreenMode = false;
    private int width = 240;
    private int height = 320;

    // ★ SỬA: đọc GLOBAL trước
    public int getWidth() {
        return GLOBAL_WIDTH > 0 ? GLOBAL_WIDTH : width;
    }

    // ★ SỬA: đọc GLOBAL trước
    public int getHeight() {
        return GLOBAL_HEIGHT > 0 ? GLOBAL_HEIGHT : height;
    }

    public void setSize(int w, int h) {
        if (w > 0) this.width = w;
        if (h > 0) this.height = h;
    }
    private Runnable repaintHandler;
    public void callKeyPressed(int keyCode) {
        keyPressed(keyCode);
    }

    public void callKeyReleased(int keyCode) {
        keyReleased(keyCode);
    }
    public void callPointerPressed(int x, int y) {
        pointerPressed(x, y);
    }
    public void callPointerReleased(int x, int y) {
        pointerReleased(x, y);
    }
    public void callPointerDragged(int x, int y) {
        pointerDragged(x, y);
    }
    public void callPointerWheel(int x, int y, int rotation) {
        pointerWheel(x, y, rotation);
    }
    protected void pointerWheel(int x, int y, int rotation) { }

    public void setFullScreenMode(boolean mode) {
        this.fullScreenMode = mode;
    }

    public boolean isFullScreenMode() {
        return fullScreenMode;
    }

    public void setRepaintHandler(Runnable handler) {
        this.repaintHandler = handler;
    }

    public void repaint() {
        // Game gọi rất nhiều lần trước serviceRepaints — bỏ qua
    }

    public void serviceRepaints() {
        if (repaintHandler != null) {
            repaintHandler.run();
        }
    }

    public boolean hasPointerEvents() {
        return true;
    }

    protected void keyPressed(int keyCode) { }
    protected void keyReleased(int keyCode) { }
    protected void pointerPressed(int x, int y) { }
    protected void pointerReleased(int x, int y) { }
    protected void pointerDragged(int x, int y) { }

    protected abstract void paint(Graphics g);

    public void callPaint(Graphics g) {
        paint(g);
    }
}
package javax.microedition.lcdui;

public class TextBox extends Screen {
    private String text;
    private int maxSize;
    private int constraints;
    private String title;

    public TextBox(String title, String text, int maxSize, int constraints) {
        this.title = title;
        this.text = text != null ? text : "";
        this.maxSize = maxSize;
        this.constraints = constraints;
        setTitle(title);
    }

    public String getString() {
        return text;
    }

    public void setString(String text) {
        this.text = text != null ? text : "";
    }

    public int getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(int maxSize) {
        this.maxSize = maxSize;
    }

    public int getConstraints() {
        return constraints;
    }

    public void setConstraints(int constraints) {
        this.constraints = constraints;
    }

    public int size() {
        return text.length();
    }

    public void insert(String src, int position) {
        text = text.substring(0, position) + src + text.substring(position);
    }

    public void delete(int offset, int length) {
        text = text.substring(0, offset) + text.substring(offset + length);
    }

    public int getChars(char[] data) {
        int n = Math.min(data.length, text.length());
        text.getChars(0, n, data, 0);
        return n;
    }

    public void setChars(char[] data, int offset, int length) {
        this.text = new String(data, offset, length);
    }
}
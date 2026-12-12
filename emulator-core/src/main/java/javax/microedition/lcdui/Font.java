package javax.microedition.lcdui;

public class Font {
    private java.awt.Font awtFont;

    public Font(java.awt.Font awtFont) {
        this.awtFont = awtFont;
    }

    public static Font getFont(int face, int style, int size) {
        int awtStyle = java.awt.Font.PLAIN;
        if ((style & STYLE_BOLD) != 0) awtStyle |= java.awt.Font.BOLD;
        if ((style & STYLE_ITALIC) != 0) awtStyle |= java.awt.Font.ITALIC;
        int awtSize;
        switch (size) {
            case SIZE_SMALL: awtSize = 10; break;
            case SIZE_MEDIUM: awtSize = 12; break;
            case SIZE_LARGE: default: awtSize = 14; break;
        }
        String name = "Arial";
        if (face == FACE_MONOSPACE) name = "Monospaced";
        else if (face == FACE_PROPORTIONAL) name = "SansSerif";
        return new Font(new java.awt.Font(name, awtStyle, awtSize));
    }

    public static Font getDefaultFont() {
        return getFont(FACE_SYSTEM, STYLE_PLAIN, SIZE_MEDIUM);
    }

    public int stringWidth(String str) {
        java.awt.FontMetrics fm = new java.awt.Canvas().getFontMetrics(awtFont);
        return fm.stringWidth(str);
    }

    public int getHeight() {
        java.awt.FontMetrics fm = new java.awt.Canvas().getFontMetrics(awtFont);
        return fm.getHeight();
    }

    public java.awt.Font getAwtFont() {
        return awtFont;
    }

    // Các hằng
    public static final int FACE_SYSTEM = 0;
    public static final int FACE_MONOSPACE = 1;
    public static final int FACE_PROPORTIONAL = 2;
    public static final int STYLE_PLAIN = 0;
    public static final int STYLE_BOLD = 1;
    public static final int STYLE_ITALIC = 2;
    public static final int STYLE_UNDERLINED = 4;
    public static final int SIZE_SMALL = 0;
    public static final int SIZE_MEDIUM = 1;
    public static final int SIZE_LARGE = 2;
}
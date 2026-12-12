package javax.microedition.lcdui;

public class Ticker {
    private String string;

    public Ticker(String str) { this.string = str; }
    public String getString() { return string; }
    public void setString(String str) { this.string = str; }
}
package javax.microedition.lcdui;

public abstract class Screen extends Displayable {
    private Ticker ticker;

    public void setTicker(Ticker ticker) { this.ticker = ticker; }
    public Ticker getTicker() { return ticker; }
}
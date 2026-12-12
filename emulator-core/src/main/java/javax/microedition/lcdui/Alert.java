package javax.microedition.lcdui;

public class Alert extends Screen {
    public static final int FOREVER = -2;

    private String alertText;
    private Image alertImage;
    private AlertType alertType;
    private int timeout = FOREVER;

    public Alert(String title) {
        setTitle(title);
    }

    public Alert(String title, String alertText, Image alertImage, AlertType alertType) {
        setTitle(title);
        this.alertText = alertText;
        this.alertImage = alertImage;
        this.alertType = alertType;
    }

    public void setString(String str) { this.alertText = str; }
    public String getString() { return alertText; }

    public void setImage(Image img) { this.alertImage = img; }
    public Image getImage() { return alertImage; }

    public void setType(AlertType type) { this.alertType = type; }
    public AlertType getType() { return alertType; }

    public void setTimeout(int time) { this.timeout = time; }
    public int getTimeout() { return timeout; }
}
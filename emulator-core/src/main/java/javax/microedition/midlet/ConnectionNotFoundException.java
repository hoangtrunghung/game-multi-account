package javax.microedition.midlet;

public class ConnectionNotFoundException extends Exception {
    public ConnectionNotFoundException() {
        super();
    }

    public ConnectionNotFoundException(String msg) {
        super(msg);
    }
}
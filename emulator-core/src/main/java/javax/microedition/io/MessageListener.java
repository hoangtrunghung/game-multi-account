package javax.microedition.io;

public interface MessageListener {
    void notifyIncomingMessage(MessageConnection conn);
}
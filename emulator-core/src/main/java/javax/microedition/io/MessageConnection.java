package javax.microedition.io;

import javax.wireless.messaging.Message;
import java.io.IOException;

public interface MessageConnection extends Connection {
    String TEXT_MESSAGE = "text";
    String BINARY_MESSAGE = "binary";
    String MULTIPART_MESSAGE = "multipart";

    Message newMessage(String type);
    Message newMessage(String type, String address);
    void send(Message msg) throws IOException;
    Message receive() throws IOException;
    void setMessageListener(MessageListener l) throws IOException;
    int numberOfSegments(Message msg);
}
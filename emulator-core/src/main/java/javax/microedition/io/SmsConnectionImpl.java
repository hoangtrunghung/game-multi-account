package javax.microedition.io;

import java.io.IOException;
import javax.wireless.messaging.Message;
import javax.wireless.messaging.TextMessage;

public class SmsConnectionImpl implements MessageConnection {
    private String url;

    public SmsConnectionImpl(String url) { this.url = url; }

    @Override
    public Message newMessage(String type) {
        if (TEXT_MESSAGE.equals(type)) return new TextMessageImpl();
        throw new IllegalArgumentException("Unsupported: " + type);
    }

    @Override
    public Message newMessage(String type, String address) {
        Message m = newMessage(type);
        m.setAddress(address);
        return m;
    }

    @Override
    public void send(Message msg) throws IOException {
        // Stub: giả lập gửi SMS thành công
        System.out.println("[SMS] to=" + msg.getAddress());
        if (msg instanceof TextMessage) {
            System.out.println("[SMS] body=" + ((TextMessage) msg).getPayloadText());
        }
    }

    @Override
    public Message receive() throws IOException { return null; }

    @Override
    public void setMessageListener(MessageListener l) throws IOException {}

    @Override
    public int numberOfSegments(Message msg) { return 1; }

    @Override
    public void close() throws IOException {}

    // ==== TextMessage impl ====
    private static class TextMessageImpl implements TextMessage {
        private String address;
        private String payload;

        public String getAddress() { return address; }
        public void setAddress(String addr) { this.address = addr; }
        public java.util.Date getTimestamp() { return new java.util.Date(); }
        public String getPayloadText() { return payload; }
        public void setPayloadText(String data) { this.payload = data; }
    }
}
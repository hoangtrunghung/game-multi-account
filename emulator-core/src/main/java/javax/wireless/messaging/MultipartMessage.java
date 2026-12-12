package javax.wireless.messaging;

public interface MultipartMessage extends Message {
    void addAddress(String address);
    String[] getAddresses();
    void addMessagePart(MessagePart part);
    MessagePart getMessagePart(String contentID);
    MessagePart[] getMessageParts();
    String getStartContentId();
    void setStartContentId(String contentId);
    String getSubject();
    void setSubject(String subject);
}
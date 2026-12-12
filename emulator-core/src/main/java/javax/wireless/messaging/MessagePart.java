package javax.wireless.messaging;

public class MessagePart {
    private byte[] content;
    private String mimeType;
    private String contentId;
    private String contentLocation;
    private String encoding;

    public MessagePart(byte[] contents, String mimeType, String contentId, String contentLocation, String encoding) {
        this.content = contents;
        this.mimeType = mimeType;
        this.contentId = contentId;
        this.contentLocation = contentLocation;
        this.encoding = encoding;
    }

    public byte[] getContent() { return content; }
    public String getMIMEType() { return mimeType; }
    public String getContentID() { return contentId; }
    public String getContentLocation() { return contentLocation; }
    public String getEncoding() { return encoding; }
}
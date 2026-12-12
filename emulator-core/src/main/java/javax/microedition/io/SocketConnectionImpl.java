package javax.microedition.io;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;

public class SocketConnectionImpl implements SocketConnection {
    private Socket socket;
    private String host;
    private int port;
    private DataInputStream in;
    private DataOutputStream out;

    public SocketConnectionImpl(String url) throws IOException {
        // url dạng: socket://host:port  hoặc  socket://host:port;param=value
        String cleaned = url;
        int semi = cleaned.indexOf(';');
        if (semi >= 0) cleaned = cleaned.substring(0, semi);

        try {
            URL u = new URL(cleaned);
            this.host = u.getHost();
            this.port = u.getPort();
            if (port <= 0) port = 80;
        } catch (Exception e) {
            // Fallback: parse thủ công "socket://host:port"
            String s = cleaned;
            int idx = s.indexOf("://");
            if (idx >= 0) s = s.substring(idx + 3);
            int colon = s.indexOf(':');
            if (colon < 0) throw new IOException("Invalid socket url: " + url);
            host = s.substring(0, colon);
            port = Integer.parseInt(s.substring(colon + 1));
        }

        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 10000);
        socket.setTcpNoDelay(true);
    }

    @Override public InputStream openInputStream() throws IOException {
        if (in == null) in = new DataInputStream(socket.getInputStream());
        return in;
    }

    @Override public DataInputStream openDataInputStream() throws IOException {
        if (in == null) in = new DataInputStream(socket.getInputStream());
        return in;
    }

    @Override public OutputStream openOutputStream() throws IOException {
        if (out == null) out = new DataOutputStream(socket.getOutputStream());
        return out;
    }

    @Override public DataOutputStream openDataOutputStream() throws IOException {
        if (out == null) out = new DataOutputStream(socket.getOutputStream());
        return out;
    }

    @Override public void setSocketOption(byte option, int value) throws IOException {
        switch (option) {
            case LINGER: socket.setSoLinger(value > 0, value); break;
            case KEEPALIVE: socket.setKeepAlive(value != 0); break;
            case RCVBUF: socket.setReceiveBufferSize(value); break;
            case SNDBUF: socket.setSendBufferSize(value); break;
            case DELAY: socket.setTcpNoDelay(value != 0); break;
        }
    }

    @Override public int getSocketOption(byte option) throws IOException {
        switch (option) {
            case LINGER: return (int) socket.getSoLinger();
            case KEEPALIVE: return socket.getKeepAlive() ? 1 : 0;
            case RCVBUF: return socket.getReceiveBufferSize();
            case SNDBUF: return socket.getSendBufferSize();
            case DELAY: return socket.getTcpNoDelay() ? 1 : 0;
        }
        return 0;
    }

    @Override public String getLocalAddress() throws IOException { return socket.getLocalAddress().getHostAddress(); }
    @Override public int getLocalPort() throws IOException { return socket.getLocalPort(); }
    @Override public String getAddress() throws IOException { return host; }
    @Override public int getPort() throws IOException { return port; }

    @Override public void close() throws IOException {
        if (in != null) try { in.close(); } catch (IOException ignored) {}
        if (out != null) try { out.close(); } catch (IOException ignored) {}
        socket.close();
    }
}
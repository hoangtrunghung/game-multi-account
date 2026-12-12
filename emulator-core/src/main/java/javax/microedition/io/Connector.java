package javax.microedition.io;

import java.io.IOException;

public class Connector {
    public static final int READ = 1;
    public static final int WRITE = 2;
    public static final int READ_WRITE = 3;

    public static Connection open(String name) throws IOException {
        return open(name, READ_WRITE, false);
    }

    public static Connection open(String name, int mode) throws IOException {
        return open(name, mode, false);
    }

    public static Connection open(String name, int mode, boolean timeouts) throws IOException {
        if (name == null) throw new IllegalArgumentException("URL null");

        String lower = name.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return new HttpConnectionImpl(name);
        }
        if (lower.startsWith("sms://")) {
            return new SmsConnectionImpl(name);
        }
        if (lower.startsWith("socket://")) {
            return new SocketConnectionImpl(name);
        }
        throw new IOException("Unsupported protocol: " + name);
    }

    public static java.io.DataInputStream openDataInputStream(String name) throws IOException {
        Connection c = open(name, READ);
        if (c instanceof InputConnection) {
            return ((InputConnection) c).openDataInputStream();
        }
        if (c instanceof StreamConnection) {
            return ((StreamConnection) c).openDataInputStream();
        }
        throw new IOException("Not an InputConnection: " + name);
    }

    public static java.io.DataOutputStream openDataOutputStream(String name) throws IOException {
        Connection c = open(name, WRITE);
        if (c instanceof OutputConnection) {
            return ((OutputConnection) c).openDataOutputStream();
        }
        if (c instanceof StreamConnection) {
            return ((StreamConnection) c).openDataOutputStream();
        }
        throw new IOException("Not an OutputConnection: " + name);
    }

    public static java.io.InputStream openInputStream(String name) throws IOException {
        Connection c = open(name, READ);
        if (c instanceof InputConnection) {
            return ((InputConnection) c).openInputStream();
        }
        if (c instanceof StreamConnection) {
            return ((StreamConnection) c).openInputStream();
        }
        throw new IOException("Not an InputConnection: " + name);
    }

    public static java.io.OutputStream openOutputStream(String name) throws IOException {
        Connection c = open(name, WRITE);
        if (c instanceof OutputConnection) {
            return ((OutputConnection) c).openOutputStream();
        }
        if (c instanceof StreamConnection) {
            return ((StreamConnection) c).openOutputStream();
        }
        throw new IOException("Not an OutputConnection: " + name);
    }
}
package javax.microedition.io;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public interface ContentConnection extends StreamConnection {
    String getType();
    String getEncoding();
    long getLength();
}
package javax.microedition.io;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public interface StreamConnection extends InputConnection, OutputConnection {
    // Kế thừa openInputStream() và openOutputStream() từ 2 interface trên
}
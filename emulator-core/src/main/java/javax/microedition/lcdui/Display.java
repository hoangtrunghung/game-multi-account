package javax.microedition.lcdui;

import java.util.HashMap;
import java.util.Map;
import javax.microedition.midlet.MIDlet;

public class Display {
    private static Map<MIDlet, Display> displays = new HashMap<>();

    private MIDlet midlet;
    private Displayable current;
    private Object listener;   // com.yourorg.emulatorcore.DisplayListener

    private Display(MIDlet midlet) {
        this.midlet = midlet;
    }

    public static Display getDisplay(MIDlet m) {
        Display d = displays.get(m);
        if (d == null) {
            d = new Display(m);
            displays.put(m, d);
        }
        return d;
    }

    public void setDisplayListener(Object l) {
        this.listener = l;
    }

    public void setCurrent(Displayable next) {
        this.current = next;
        next.setCurrentDisplay(this);
        if (listener != null) {
            try {
                listener.getClass()
                        .getMethod("onDisplayableChanged", Displayable.class)
                        .invoke(listener, next);
            } catch (Exception ignored) {}
        }
    }

    public Displayable getCurrent() {
        return current;
    }
}
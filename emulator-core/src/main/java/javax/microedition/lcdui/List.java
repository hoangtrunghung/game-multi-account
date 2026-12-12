package javax.microedition.lcdui;

import java.util.Vector;

public class List extends Displayable {
    public static final int IMPLICIT = 1;
    public static final int EXCLUSIVE = 2;
    public static final int MULTIPLE = 3;
    public static final Command SELECT_COMMAND = new Command("", Command.SCREEN, 0);

    private int type;
    private Vector<String> elements = new Vector<>();
    private Vector<Image> images = new Vector<>();
    private boolean[] selected;

    public List(String title, int type) {
        setTitle(title);
        this.type = type;
    }

    public List(String title, int type, String[] stringElements, Image[] imageElements) {
        setTitle(title);
        this.type = type;
        if (stringElements != null) {
            for (int i = 0; i < stringElements.length; i++) {
                elements.addElement(stringElements[i]);
                images.addElement(imageElements != null && i < imageElements.length ? imageElements[i] : null);
            }
            selected = new boolean[elements.size()];
        }
    }

    public int append(String stringPart, Image imagePart) {
        elements.addElement(stringPart);
        images.addElement(imagePart);
        selected = new boolean[elements.size()];
        return elements.size() - 1;
    }

    public void insert(int index, String stringPart, Image imagePart) {
        elements.insertElementAt(stringPart, index);
        images.insertElementAt(imagePart, index);
    }

    public void delete(int index) {
        if (index >= 0 && index < elements.size()) {
            elements.removeElementAt(index);
            images.removeElementAt(index);
        }
    }

    public void deleteAll() {
        elements.removeAllElements();
        images.removeAllElements();
    }

    public int size() { return elements.size(); }
    public String getString(int index) { return elements.elementAt(index); }
    public Image getImage(int index) { return images.elementAt(index); }
    public void set(int index, String stringPart, Image imagePart) {
        elements.setElementAt(stringPart, index);
        images.setElementAt(imagePart, index);
    }
    public int getSelectedIndex() { return -1; }
    public void setSelectedIndex(int index, boolean selected) {}
    public boolean isSelected(int index) { return selected != null && index < selected.length && selected[index]; }
    public int getSelectedFlags(boolean[] selectedArray) { return 0; }
    public void setSelectedFlags(boolean[] selectedArray) {}
    public void addCommand(Command cmd) { super.addCommand(cmd); }
}
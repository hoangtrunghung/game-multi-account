package javax.microedition.lcdui;

import java.util.Vector;

public class Form extends Displayable {
    private Vector<Item> items = new Vector<>();
    private ItemStateListener itemStateListener;

    public Form(String title) {
        setTitle(title);
    }

    public Form(String title, Item[] items) {
        setTitle(title);
        if (items != null) {
            for (Item item : items) {
                append(item);
            }
        }
    }

    public int append(Item item) {
        items.addElement(item);
        return items.size() - 1;
    }

    public int append(String str) {
        items.addElement(new StringItem(null, str));
        return items.size() - 1;
    }

    public int append(Image img) {
        items.addElement(new ImageItem(null, img, ImageItem.LAYOUT_DEFAULT, null));
        return items.size() - 1;
    }

    public void insert(int index, Item item) {
        items.insertElementAt(item, index);
    }

    public void delete(int index) {
        if (index >= 0 && index < items.size()) {
            items.removeElementAt(index);
        }
    }

    public void deleteAll() {
        items.removeAllElements();
    }

    public int size() {
        return items.size();
    }

    public Item get(int index) {
        return items.elementAt(index);
    }

    public void set(int index, Item item) {
        items.setElementAt(item, index);
    }

    public void setItemStateListener(ItemStateListener listener) {
        this.itemStateListener = listener;
    }

    public ItemStateListener getItemStateListener() {
        return itemStateListener;
    }
}
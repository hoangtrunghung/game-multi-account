package javax.microedition.lcdui;

import java.util.Vector;

public class ChoiceGroup extends Item implements Choice {
    private int choiceType;
    private Vector<String> strings = new Vector<>();
    private Vector<Image> images = new Vector<>();
    private boolean[] selected;

    public ChoiceGroup(String label, int choiceType) {
        super(label);
        this.choiceType = choiceType;
    }

    public ChoiceGroup(String label, int choiceType, String[] stringElements, Image[] imageElements) {
        super(label);
        this.choiceType = choiceType;
        if (stringElements != null) {
            for (int i = 0; i < stringElements.length; i++) {
                strings.addElement(stringElements[i]);
                images.addElement(imageElements != null && i < imageElements.length ? imageElements[i] : null);
            }
            selected = new boolean[strings.size()];
        }
    }

    public int size() { return strings.size(); }
    public String getString(int index) { return strings.elementAt(index); }
    public Image getImage(int index) { return images.elementAt(index); }

    public int append(String stringPart, Image imagePart) {
        strings.addElement(stringPart);
        images.addElement(imagePart);
        selected = new boolean[strings.size()];
        return strings.size() - 1;
    }

    public void insert(int index, String stringPart, Image imagePart) {
        strings.insertElementAt(stringPart, index);
        images.insertElementAt(imagePart, index);
    }

    public void delete(int index) {
        if (index >= 0 && index < strings.size()) {
            strings.removeElementAt(index);
            images.removeElementAt(index);
        }
    }

    public void deleteAll() {
        strings.removeAllElements();
        images.removeAllElements();
    }

    public void set(int index, String stringPart, Image imagePart) {
        strings.setElementAt(stringPart, index);
        images.setElementAt(imagePart, index);
    }

    @Override
    public int getSelectedIndex() {
        if (selected == null) return -1;
        for (int i = 0; i < selected.length; i++) if (selected[i]) return i;
        return -1;
    }

    @Override
    public void setSelectedIndex(int index, boolean sel) {
        if (selected == null) selected = new boolean[strings.size()];
        if (index < 0 || index >= selected.length) return;
        if (choiceType == Choice.EXCLUSIVE) {
            for (int i = 0; i < selected.length; i++) selected[i] = false;
        }
        selected[index] = sel;
    }

    @Override
    public boolean isSelected(int index) {
        return selected != null && index >= 0 && index < selected.length && selected[index];
    }

    @Override
    public int getSelectedFlags(boolean[] selectedArray) {
        if (selectedArray == null) return 0;
        int count = 0;
        for (int i = 0; i < selectedArray.length; i++) {
            selectedArray[i] = isSelected(i);
            if (selectedArray[i]) count++;
        }
        return count;
    }

    @Override
    public void setSelectedFlags(boolean[] selectedArray) {
        if (selectedArray == null) return;
        selected = new boolean[strings.size()];
        for (int i = 0; i < Math.min(selectedArray.length, selected.length); i++) {
            selected[i] = selectedArray[i];
        }
    }
    public int getChoiceType() {
        return choiceType;
    }
}
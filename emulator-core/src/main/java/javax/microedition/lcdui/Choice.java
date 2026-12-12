package javax.microedition.lcdui;

public interface Choice {
    int EXCLUSIVE = 1;
    int MULTIPLE = 2;
    int IMPLICIT = 3;

    int size();
    String getString(int index);
    Image getImage(int index);
    int append(String stringPart, Image imagePart);
    void insert(int index, String stringPart, Image imagePart);
    void delete(int index);
    void deleteAll();
    void set(int index, String stringPart, Image imagePart);
    int getSelectedIndex();
    void setSelectedIndex(int index, boolean selected);
    boolean isSelected(int index);
    int getSelectedFlags(boolean[] selectedArray);
    void setSelectedFlags(boolean[] selectedArray);
}
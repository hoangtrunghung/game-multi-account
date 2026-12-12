package javax.microedition.lcdui;

import java.util.Vector;

public abstract class Displayable {
    private String title;
    private Display currentDisplay;
    private Vector<Command> commands = new Vector<>();
    private CommandListener commandListener;

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public void addCommand(Command cmd) {
        if (cmd != null && !commands.contains(cmd)) {
            commands.addElement(cmd);
        }
    }

    public void removeCommand(Command cmd) {
        commands.removeElement(cmd);
    }

    public void setCommandListener(CommandListener l) {
        this.commandListener = l;
    }

    public CommandListener getCommandListener() {
        return commandListener;
    }

    public int getCommandCount() {
        return commands.size();
    }

    public Command getCommand(int index) {
        return commands.elementAt(index);
    }

    public boolean isShown() {
        return currentDisplay != null && currentDisplay.getCurrent() == this;
    }

    void setCurrentDisplay(Display d) {
        this.currentDisplay = d;
    }

    public Display getCurrentDisplay() {
        return currentDisplay;
    }

}
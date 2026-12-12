package com.yourorg.emulatorcore;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FormOverlayPanel extends JPanel {

    private static final Color BG_NORMAL = new Color(240, 240, 240);
    private static final Color BG_FOCUS = new Color(255, 250, 200);

    private int remoteFocusIndex = -1;      // -1 = chưa có
    private int lastRemoteFocusIndex = -1;  // để un-highlight
    private final Map<javax.microedition.lcdui.Item, JComponent> itemComponents = new HashMap<>();
    private final List<Component> focusables = new ArrayList<>();
    private javax.microedition.lcdui.Form form;
    private final java.awt.KeyEventDispatcher navDispatcher;
    private JScrollPane scrollPane;
    // Thêm vào đầu class
    private int lastSize = -1;

    public FormOverlayPanel() {
        setLayout(new BorderLayout());
        setBackground(BG_NORMAL);
        setFocusable(true);

        navDispatcher = e -> {
            if (e.getID() != KeyEvent.KEY_PRESSED) return false;

            Window w = SwingUtilities.getWindowAncestor(FormOverlayPanel.this);
            if (w == null || !w.isActive()) return false;

            Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .getFocusOwner();
            if (focus == null) return false;
            if (!SwingUtilities.isDescendingFrom(focus, FormOverlayPanel.this)) return false;

            int key = e.getKeyCode();
            boolean shift = (e.getModifiersEx() & InputEvent.SHIFT_DOWN_MASK) != 0;

            if (key == KeyEvent.VK_UP || key == KeyEvent.VK_LEFT) {
                moveFocus(-1);
                return true;
            }
            if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_RIGHT) {
                moveFocus(1);
                return true;
            }
            if (key == KeyEvent.VK_TAB) {
                moveFocus(shift ? -1 : 1);
                return true;
            }
            if (key == KeyEvent.VK_ENTER) {
                if (focus instanceof AbstractButton) {
                    ((AbstractButton) focus).doClick();
                    return true;
                }
                fireFirstCommand();
                return true;
            }
            if (key == KeyEvent.VK_ESCAPE) {
                fireLastCommand();
                return true;
            }
            return false;
        };

        KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .addKeyEventDispatcher(navDispatcher);
    }

    public void buildFrom(javax.microedition.lcdui.Form form) {
        this.form = form;
        this.lastSize = form.size();   // ★ THÊM DÒNG NÀY
        removeAll();
        itemComponents.clear();
        focusables.clear();

        String title = form.getTitle();
        if (title != null && !title.isEmpty()) {
            JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
            titleLabel.setOpaque(true);
            titleLabel.setBackground(new Color(200, 210, 220));
            titleLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            add(titleLabel, BorderLayout.NORTH);
        }

        // Content — dùng ScrollablePanel để content luôn khớp width viewport
        ScrollablePanel content = new ScrollablePanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(BG_NORMAL);
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        for (int i = 0; i < form.size(); i++) {
            javax.microedition.lcdui.Item item = form.get(i);
            if (item == null) continue;
            JComponent c = buildItem(item);
            if (c != null) {
                content.add(c);
                content.add(Box.createVerticalStrut(6));
                itemComponents.put(item, c);
            }
        }

        scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0));
        scrollPane.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 0));
        add(scrollPane, BorderLayout.CENTER);

        JPanel cmdPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 4));
        cmdPanel.setBackground(new Color(220, 220, 220));
        cmdPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));

        for (int i = 0; i < form.getCommandCount(); i++) {
            javax.microedition.lcdui.Command cmd = form.getCommand(i);
            JButton btn = new JButton(cmd.getLabel());
            btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
            btn.setFocusable(true);
            btn.addActionListener(e -> fireCommand(cmd));
            cmdPanel.add(btn);
        }
        add(cmdPanel, BorderLayout.SOUTH);

        SwingUtilities.invokeLater(() -> {
            collectFocusables(content, focusables);
            installFocusHandlers();
            if (!focusables.isEmpty()) {
                focusables.get(0).requestFocusInWindow();
            }
        });

        revalidate();
        repaint();
    }

    /** Gắn focus listener: scroll + highlight. */
    private void installFocusHandlers() {
        for (Component c : focusables) {
            if (!(c instanceof JComponent)) continue;
            JComponent jc = (JComponent) c;
            jc.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    applyFocusHighlight(jc, true);
                    scrollToFocus(jc);
                }
                @Override
                public void focusLost(FocusEvent e) {
                    applyFocusHighlight(jc, false);
                }
            });
        }
    }

    private void applyFocusHighlight(JComponent c, boolean focused) {
        if (c instanceof JTextField) {
            c.setBackground(focused ? BG_FOCUS : Color.WHITE);
        } else if (c instanceof JRadioButton || c instanceof JCheckBox) {
            c.setBackground(focused ? BG_FOCUS : BG_NORMAL);
        }
    }

    /** Chỉ scroll theo chiều dọc, không scroll ngang. */
    private void scrollToFocus(JComponent c) {
        if (scrollPane == null) return;
        SwingUtilities.invokeLater(() -> {
            try {
                Rectangle r = c.getBounds();
                Container parent = c.getParent();
                Container view = (Container) scrollPane.getViewport().getView();
                while (parent != null && parent != view) {
                    r.x += parent.getX();
                    r.y += parent.getY();
                    parent = parent.getParent();
                }

                JViewport vp = scrollPane.getViewport();
                Rectangle viewRect = vp.getViewRect();

                int newY = viewRect.y;
                int margin = 8;
                if (r.y - margin < viewRect.y) {
                    newY = Math.max(0, r.y - margin);
                } else if (r.y + r.height + margin > viewRect.y + viewRect.height) {
                    newY = r.y + r.height + margin - viewRect.height;
                }
                // Ép X = 0, chỉ thay đổi Y
                vp.setViewPosition(new Point(0, Math.max(0, newY)));
            } catch (Exception ignored) {}
        });
    }

    private JComponent buildItem(javax.microedition.lcdui.Item item) {
        if (item instanceof javax.microedition.lcdui.TextField) {
            javax.microedition.lcdui.TextField tf =
                    (javax.microedition.lcdui.TextField) item;

            JPanel col = new JPanel();
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            col.setBackground(BG_NORMAL);
            col.setAlignmentX(Component.LEFT_ALIGNMENT);

            String label = tf.getLabel();
            if (label != null && !label.isEmpty()) {
                JLabel lbl = new JLabel("<html><body style='width:180px'>"
                        + escapeHtml(label) + "</body></html>");
                lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
                lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
                col.add(lbl);
                col.add(Box.createVerticalStrut(2));
            }

            JTextField jtf = new JTextField(tf.getString());
            jtf.setFont(new Font("SansSerif", Font.PLAIN, 12));
            jtf.setAlignmentX(Component.LEFT_ALIGNMENT);
            // QUAN TRỌNG: max size bằng Short.MAX_VALUE để không tràn viewport
            jtf.setMaximumSize(new Dimension(Short.MAX_VALUE, 24));
            jtf.setPreferredSize(new Dimension(200, 24));
            jtf.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { tf.setString(jtf.getText()); }
                public void removeUpdate(DocumentEvent e) { tf.setString(jtf.getText()); }
                public void changedUpdate(DocumentEvent e) {}
            });
            col.add(jtf);
            return col;
        }

        if (item instanceof javax.microedition.lcdui.StringItem) {
            javax.microedition.lcdui.StringItem si =
                    (javax.microedition.lcdui.StringItem) item;
            String text = si.getText() != null ? si.getText() : "";
            JLabel lbl = new JLabel("<html><body style='width:200px'>"
                    + escapeHtml(text).replace("\n", "<br>")
                    + "</body></html>");
            lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
            lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            return lbl;
        }

        if (item instanceof javax.microedition.lcdui.ChoiceGroup) {
            javax.microedition.lcdui.ChoiceGroup cg =
                    (javax.microedition.lcdui.ChoiceGroup) item;
            JPanel inner = new JPanel();
            inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
            inner.setBackground(BG_NORMAL);
            inner.setAlignmentX(Component.LEFT_ALIGNMENT);

            String label = cg.getLabel();
            if (label != null && !label.isEmpty()) {
                JLabel lbl = new JLabel("<html><body style='width:180px'>"
                        + escapeHtml(label) + "</body></html>");
                lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
                lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
                inner.add(lbl);
            }

            boolean exclusive = (cg.getChoiceType()
                    == javax.microedition.lcdui.Choice.EXCLUSIVE);
            ButtonGroup bg = new ButtonGroup();
            for (int i = 0; i < cg.size(); i++) {
                final int idx = i;
                if (exclusive) {
                    JRadioButton rb = new JRadioButton(cg.getString(i), cg.isSelected(i));
                    rb.setBackground(BG_NORMAL);
                    rb.setFont(new Font("SansSerif", Font.PLAIN, 12));
                    rb.setAlignmentX(Component.LEFT_ALIGNMENT);
                    rb.setFocusable(true);
                    rb.addActionListener(e -> cg.setSelectedIndex(idx, true));
                    notifyItemChanged(cg);
                    bg.add(rb);
                    inner.add(rb);
                } else {
                    JCheckBox cb = new JCheckBox(cg.getString(i), cg.isSelected(i));
                    cb.setBackground(BG_NORMAL);
                    cb.setFont(new Font("SansSerif", Font.PLAIN, 12));
                    cb.setAlignmentX(Component.LEFT_ALIGNMENT);
                    cb.setFocusable(true);
                    cb.addActionListener(e -> cg.setSelectedIndex(idx, cb.isSelected()));
                    notifyItemChanged(cg);
                    inner.add(cb);
                }
            }
            return inner;
        }

        if (item instanceof javax.microedition.lcdui.ImageItem) {
            javax.microedition.lcdui.ImageItem ii =
                    (javax.microedition.lcdui.ImageItem) item;
            if (ii.getImage() != null) {
                java.awt.image.BufferedImage bi = ii.getImage().getBufferedImage();
                JLabel lbl = new JLabel(new ImageIcon(bi));
                lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
                return lbl;
            }
            return new JLabel("");
        }

        return null;
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void collectFocusables(Container c, List<Component> out) {
        for (Component comp : c.getComponents()) {
            if (comp instanceof JTextField
                    || comp instanceof JRadioButton
                    || comp instanceof JCheckBox
                    || comp instanceof JButton) {
                if (((JComponent) comp).isFocusable() && comp.isEnabled()) {
                    out.add(comp);
                }
                continue;
            }
            if (comp instanceof Container) {
                collectFocusables((Container) comp, out);
            }
        }
    }

    private void moveFocus(int delta) {
        if (focusables.isEmpty()) return;
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .getFocusOwner();
        int idx = focusables.indexOf(owner);
        if (idx < 0) idx = 0;
        int newIdx = idx + delta;
        if (newIdx < 0 || newIdx >= focusables.size()) return;   // stop, không wrap
        focusables.get(newIdx).requestFocusInWindow();
    }

    private void fireCommand(javax.microedition.lcdui.Command cmd) {
        javax.microedition.lcdui.CommandListener listener = form.getCommandListener();
        if (listener == null) return;

        ClassLoader gameCl = form.getClass().getClassLoader();
        ClassLoader old = Thread.currentThread().getContextClassLoader();
        try {
            if (gameCl != null) Thread.currentThread().setContextClassLoader(gameCl);
            listener.commandAction(cmd, form);
        } finally {
            Thread.currentThread().setContextClassLoader(old);
        }
    }

    private void fireFirstCommand() {
        if (form == null || form.getCommandCount() == 0) return;
        fireCommand(form.getCommand(0));
    }

    private void fireLastCommand() {
        if (form == null || form.getCommandCount() == 0) return;
        fireCommand(form.getCommand(form.getCommandCount() - 1));
    }

    public void fireCommandByIndex(int idx) {
        if (form == null) return;
        if (idx < 0 || idx >= form.getCommandCount()) return;
        fireCommand(form.getCommand(idx));
    }
    /**
     * Nhận key từ remote (TeamTabPanel.handleRemoteKey).
     * Không qua AWT key dispatcher — inject trực tiếp vào logic nav.
     */
    public void handleRemoteKey(int awtCode, int midpCode,
                                boolean shift, boolean pressed) {
        if (!pressed) return;

        // ★ Wrap trong EDT — vì remote gọi từ thread IPC
        SwingUtilities.invokeLater(() -> {
            try {
                handleRemoteKeyEDT(awtCode, midpCode, shift);
            } catch (Exception e) {
                System.err.println("[FOP] handleRemoteKey fail: " + e);
            }
        });
    }

    private void handleRemoteKeyEDT(int awtCode, int midpCode, boolean shift) {
        if (focusables.isEmpty()) return;

        // Init focus state lần đầu
        if (remoteFocusIndex < 0) {
            remoteFocusIndex = 0;
            lastRemoteFocusIndex = -1;
        }

        // F1/F2 → fire command
        if (awtCode == KeyEvent.VK_F1) {
            fireCommandByIndex(0);
            return;
        }
        if (awtCode == KeyEvent.VK_F2) {
            fireCommandByIndex(getCommandCount() - 1);
            return;
        }

        // UP
        if (awtCode == KeyEvent.VK_UP || awtCode == KeyEvent.VK_LEFT) {
            if (remoteFocusIndex > 0) {
                applyRemoteHighlight(remoteFocusIndex, false);
                remoteFocusIndex--;
                applyRemoteHighlight(remoteFocusIndex, true);
                scrollToFocusable(remoteFocusIndex);
            }
            return;
        }

        // DOWN
        if (awtCode == KeyEvent.VK_DOWN || awtCode == KeyEvent.VK_RIGHT) {
            if (remoteFocusIndex < focusables.size() - 1) {
                applyRemoteHighlight(remoteFocusIndex, false);
                remoteFocusIndex++;
                applyRemoteHighlight(remoteFocusIndex, true);
                scrollToFocusable(remoteFocusIndex);
            }
            return;
        }

        // TAB
        if (awtCode == KeyEvent.VK_TAB) {
            int delta = shift ? -1 : 1;
            int newIdx = remoteFocusIndex + delta;
            if (newIdx >= 0 && newIdx < focusables.size()) {
                applyRemoteHighlight(remoteFocusIndex, false);
                remoteFocusIndex = newIdx;
                applyRemoteHighlight(remoteFocusIndex, true);
                scrollToFocusable(remoteFocusIndex);
            }
            return;
        }

        // ENTER — click button hoặc fire command
        if (awtCode == KeyEvent.VK_ENTER) {
            Component c = focusables.get(remoteFocusIndex);
            if (c instanceof AbstractButton) {
                ((AbstractButton) c).doClick();
                return;
            }
            fireFirstCommand();
            return;
        }

        // ESC — fire last command
        if (awtCode == KeyEvent.VK_ESCAPE) {
            fireLastCommand();
            return;
        }

        // Chars — gõ vào JTextField đang remote-focus
        Component c = focusables.get(remoteFocusIndex);
        if (c instanceof JTextField && midpCode >= 32 && midpCode < 127) {
            JTextField tf = (JTextField) c;
            tf.setText(tf.getText() + (char) midpCode);
        }
    }

    /** Highlight remote-focus field (khác focus thật). */
    private void applyRemoteHighlight(int idx, boolean on) {
        if (idx < 0 || idx >= focusables.size()) return;
        Component c = focusables.get(idx);
        if (!(c instanceof JComponent)) return;
        JComponent jc = (JComponent) c;
        if (on) {
            jc.setBorder(BorderFactory.createLineBorder(new Color(66, 133, 244), 2));
        } else {
            jc.setBorder(null);
        }
        jc.repaint();
    }

    /** Scroll tới field được remote-focus. */
    private void scrollToFocusable(int idx) {
        if (idx < 0 || idx >= focusables.size()) return;
        Component c = focusables.get(idx);
        if (c instanceof JComponent) {
            scrollToFocus((JComponent) c);
        }
    }

    /** Reset remote focus khi user click chuột (chuyển về chế độ local). */
    public void resetRemoteFocus() {
        if (remoteFocusIndex >= 0) {
            applyRemoteHighlight(remoteFocusIndex, false);
        }
        remoteFocusIndex = -1;
    }
    /**
     * Trigger ItemStateListener của Form khi item thay đổi.
     * Sau đó, nếu form.size() khác lastSize → form đã thay đổi cấu trúc → rebuild.
     */
    private void notifyItemChanged(javax.microedition.lcdui.Item item) {
        // 1. Gọi listener MIDP
        javax.microedition.lcdui.ItemStateListener listener = form.getItemStateListener();
        if (listener != null) {
            try {
                listener.itemStateChanged(item);
            } catch (Exception ex) {
                System.err.println("[FormOverlay] itemStateChanged failed: " + ex);
                ex.printStackTrace();
            }
        }

        // 2. Nếu form thay đổi cấu trúc → rebuild sau khi listener chạy xong
        SwingUtilities.invokeLater(() -> {
            if (form == null) return;
            int curSize = form.size();
            if (curSize != lastSize) {
                System.out.println("[FormOverlay] Rebuild form: "
                        + lastSize + " → " + curSize);
                buildFrom(form);
            }
        });
    }

    public int getCommandCount() {
        return form == null ? 0 : form.getCommandCount();
    }

    // ===============================================================
    // ScrollablePanel — content luôn khớp width viewport
    // ===============================================================
    private static class ScrollablePanel extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect,
                                              int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect,
                                               int orientation, int direction) {
            return 40;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;   // ← ép content width = viewport width
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
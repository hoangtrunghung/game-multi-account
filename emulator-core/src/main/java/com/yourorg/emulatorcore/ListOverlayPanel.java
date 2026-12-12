package com.yourorg.emulatorcore;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;

public class ListOverlayPanel extends JPanel {

    // Dùng fully-qualified name cho MIDP List để tránh nhầm với java.util.List
    private javax.microedition.lcdui.List list;
    private JList<String> jlist;              // ★ field để remote điều khiển

    public ListOverlayPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(240, 240, 240));
    }

    public void buildFrom(javax.microedition.lcdui.List list) {
        this.list = list;
        removeAll();

        String title = list.getTitle();
        if (title != null && !title.isEmpty()) {
            JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
            titleLabel.setOpaque(true);
            titleLabel.setBackground(new Color(200, 210, 220));
            titleLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            add(titleLabel, BorderLayout.NORTH);
        }

        DefaultListModel<String> model = new DefaultListModel<>();
        int n = list.size();
        for (int i = 0; i < n; i++) {
            String s = list.getString(i);
            model.addElement(s != null ? s : "");
        }

        jlist = new JList<>(model);   // ★ gán vào field
        jlist.setFont(new Font("SansSerif", Font.PLAIN, 12));
        jlist.setFixedCellHeight(24);
        jlist.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        if (model.size() > 0) jlist.setSelectedIndex(0);

        JScrollPane scroll = new JScrollPane(jlist);
        scroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(scroll, BorderLayout.CENTER);

        JPanel cmdPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 4));
        cmdPanel.setBackground(new Color(220, 220, 220));
        cmdPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));

        final javax.microedition.lcdui.List finalList = list;
        jlist.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int sel = jlist.getSelectedIndex();
                    if (sel >= 0) {
                        int cmdCount = finalList.getCommandCount();
                        for (int i = 0; i < cmdCount; i++) {
                            javax.microedition.lcdui.Command c = finalList.getCommand(i);
                            if (c.getCommandType()
                                    == javax.microedition.lcdui.Command.OK) {
                                fire(c);
                                return;
                            }
                        }
                        if (cmdCount > 0) fire(finalList.getCommand(0));
                    }
                }
            }
        });

        int cmdCount = list.getCommandCount();
        for (int i = 0; i < cmdCount; i++) {
            javax.microedition.lcdui.Command cmd = list.getCommand(i);
            JButton btn = new JButton(cmd.getLabel());
            btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
            btn.addActionListener(e -> fire(cmd));
            cmdPanel.add(btn);
        }
        add(cmdPanel, BorderLayout.SOUTH);

        revalidate();
        repaint();
    }

    private void fire(javax.microedition.lcdui.Command cmd) {
        javax.microedition.lcdui.CommandListener l = list.getCommandListener();
        if (l != null) l.commandAction(cmd, list);
    }

    private void fireCommand(javax.microedition.lcdui.Command cmd) {
        javax.microedition.lcdui.CommandListener listener = list.getCommandListener();
        if (listener == null) return;

        ClassLoader gameCl = list.getClass().getClassLoader();
        ClassLoader old = Thread.currentThread().getContextClassLoader();
        try {
            if (gameCl != null) Thread.currentThread().setContextClassLoader(gameCl);
            listener.commandAction(cmd, list);
        } finally {
            Thread.currentThread().setContextClassLoader(old);
        }
    }

    // ============================================================
    // Public API cho EmulatorInstance
    // ============================================================

    public int getCommandCount() {
        return list == null ? 0 : list.getCommandCount();
    }

    public void fireCommandByIndex(int idx) {
        if (list == null) return;
        if (idx < 0 || idx >= list.getCommandCount()) return;
        fireCommand(list.getCommand(idx));
    }

    /**
     * Nhận key từ remote (TeamTabPanel.handleRemoteKey).
     * Điều khiển selection trong JList + fire command.
     */
    public void handleRemoteKey(int awtCode, int midpCode,
                                boolean shift, boolean pressed) {
        if (!pressed) return;
        SwingUtilities.invokeLater(() -> {
            try {
                handleRemoteKeyEDT(awtCode, midpCode, shift);
            } catch (Exception e) {
                System.err.println("[LOP] handleRemoteKey fail: " + e);
            }
        });
    }

    private void handleRemoteKeyEDT(int awtCode, int midpCode, boolean shift) {
        if (jlist == null) return;

        if (awtCode == KeyEvent.VK_F1) {
            fireCommandByIndex(0);
            return;
        }
        if (awtCode == KeyEvent.VK_F2) {
            fireCommandByIndex(getCommandCount() - 1);
            return;
        }

        if (awtCode == KeyEvent.VK_UP || awtCode == KeyEvent.VK_LEFT) {
            int sel = jlist.getSelectedIndex();
            if (sel > 0) {
                jlist.setSelectedIndex(sel - 1);
                jlist.ensureIndexIsVisible(sel - 1);
            }
            return;
        }
        if (awtCode == KeyEvent.VK_DOWN || awtCode == KeyEvent.VK_RIGHT) {
            int sel = jlist.getSelectedIndex();
            if (sel < jlist.getModel().getSize() - 1) {
                jlist.setSelectedIndex(sel + 1);
                jlist.ensureIndexIsVisible(sel + 1);
            }
            return;
        }

        if (awtCode == KeyEvent.VK_ENTER) {
            int sel = jlist.getSelectedIndex();
            if (sel < 0) return;
            int cmdCount = getCommandCount();
            for (int i = 0; i < cmdCount; i++) {
                javax.microedition.lcdui.Command c = list.getCommand(i);
                if (c.getCommandType() == javax.microedition.lcdui.Command.OK) {
                    fireCommand(c);
                    return;
                }
            }
            if (cmdCount > 0) fireCommand(list.getCommand(0));
            return;
        }

        if (awtCode == KeyEvent.VK_ESCAPE) {
            int cmdCount = getCommandCount();
            for (int i = 0; i < cmdCount; i++) {
                javax.microedition.lcdui.Command c = list.getCommand(i);
                int t = c.getCommandType();
                if (t == javax.microedition.lcdui.Command.CANCEL
                        || t == javax.microedition.lcdui.Command.BACK) {
                    fireCommand(c);
                    return;
                }
            }
            if (cmdCount > 0) fireCommand(list.getCommand(cmdCount - 1));
            return;
        }

        if (midpCode >= '1' && midpCode <= '9') {
            int idx = midpCode - '1';
            if (idx >= 0 && idx < jlist.getModel().getSize()) {
                jlist.setSelectedIndex(idx);
                jlist.ensureIndexIsVisible(idx);
            }
        }
    }
}
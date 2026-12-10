package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Dark left navigation.
 * Items are plain custom-painted rows (no default Swing look) with hover
 * and active states. The bottom shows the logged-in staff and Logout.
 */
public class Sidebar extends JPanel {

    public static final int WIDTH = 232;

    private final List<NavItem> items = new ArrayList<>();
    private final String[] order = {
            "dashboard", "properties", "owners", "renters", "rent",
            "sales", "payments", "repairs", "reports", "settings"
    };
    private final String[] labels = {
            "Dashboard", "Properties", "Owners", "Renters", "Rent",
            "Sales", "Payments", "Repairs", "Reports", "Settings"
    };

    private String activeKey = "dashboard";
    private java.util.function.Consumer<String> navigator;
    private Runnable logoutHandler;

    private final JLabel userLabel = new JLabel("Office Admin");
    private final JLabel roleLabel = new JLabel("Staff");

    public Sidebar() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(UITheme.SIDEBAR);
        setPreferredSize(new Dimension(WIDTH, 700));
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        add(logo());
        add(Box.createVerticalStrut(14));

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        for (int i = 0; i < order.length; i++) {
            NavItem item = new NavItem(order[i], labels[i]);
            items.add(item);
            list.add(item);
            list.add(Box.createVerticalStrut(3));
        }
        add(list);
        add(Box.createVerticalGlue());

        add(Box.createVerticalStrut(8));
        add(userBlock());
        add(Box.createVerticalStrut(14));
    }

    private JPanel logo() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(20, 24, 6, 24));

        JLabel name = new JLabel("Property Office");
        name.setFont(UITheme.bold(16));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Management System");
        sub.setFont(UITheme.regular(11));
        sub.setForeground(UITheme.SIDEBAR_TEXT);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        p.add(name);
        p.add(Box.createVerticalStrut(2));
        p.add(sub);
        return p;
    }

    private JPanel userBlock() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x1F, 0x29, 0x37)),
                BorderFactory.createEmptyBorder(12, 16, 4, 16)));

        JLabel hint = new JLabel("LOGGED IN AS");
        hint.setFont(UITheme.bold(10));
        hint.setForeground(new Color(0x6B, 0x72, 0x80));
        hint.setAlignmentX(LEFT_ALIGNMENT);

        userLabel.setFont(UITheme.bold(13));
        userLabel.setForeground(Color.WHITE);
        userLabel.setAlignmentX(LEFT_ALIGNMENT);

        roleLabel.setFont(UITheme.regular(11));
        roleLabel.setForeground(UITheme.SIDEBAR_TEXT);
        roleLabel.setAlignmentX(LEFT_ALIGNMENT);

        LogoutButton logout = new LogoutButton();
        logout.setAlignmentX(LEFT_ALIGNMENT);

        p.add(hint);
        p.add(Box.createVerticalStrut(6));
        p.add(userLabel);
        p.add(Box.createVerticalStrut(1));
        p.add(roleLabel);
        p.add(Box.createVerticalStrut(10));
        p.add(logout);
        return p;
    }

    public void setNavigator(java.util.function.Consumer<String> navigator) {
        this.navigator = navigator;
    }

    public void setLogoutHandler(Runnable logoutHandler) {
        this.logoutHandler = logoutHandler;
    }

    public void setLoggedInUser(String fullName) {
        userLabel.setText(fullName == null || fullName.isBlank() ? "Staff" : fullName);
    }

    public void setActive(String key) {
        activeKey = key;
        for (NavItem item : items) {
            item.repaint();
        }
    }

    /** The module currently shown on screen. */
    public String activeKey() {
        return activeKey;
    }

    public void enableItems(boolean[] enabled) {
        for (int i = 0; i < items.size() && i < enabled.length; i++) {
            items.get(i).moduleEnabled = enabled[i];
            items.get(i).repaint();
        }
    }

    // ------------------------------------------------------------ inner types

    private final class NavItem extends JPanel {
        private final String key;
        private final String text;
        private boolean hovering;
        boolean moduleEnabled = true;

        NavItem(String key, String text) {
            this.key = key;
            this.text = text;
            setOpaque(false);
            setLayout(null);
            setPreferredSize(new Dimension(WIDTH - 24, 36));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (moduleEnabled && navigator != null) {
                        navigator.accept(key);
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hovering = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovering = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            boolean active = key.equals(activeKey);
            if (active) {
                g2.setColor(UITheme.SIDEBAR_ACTIVE);
                g2.fillRoundRect(0, 0, w, h, 8, 8);
            } else if (hovering && moduleEnabled) {
                g2.setColor(UITheme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, w, h, 8, 8);
            }

            Color iconColour = !moduleEnabled
                    ? new Color(0x4B, 0x55, 0x63)
                    : active ? Color.WHITE : UITheme.SIDEBAR_TEXT;
            SidebarIcon.paint(key, g2, 14, (h - 18) / 2, iconColour);

            g2.setFont(UITheme.bold(UITheme.SIZE_BASE));
            g2.setColor(!moduleEnabled
                    ? new Color(0x4B, 0x55, 0x63)
                    : active ? UITheme.SIDEBAR_TEXT_ACTIVE : UITheme.SIDEBAR_TEXT);
            int ty = (h + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
            g2.drawString(text, 44, ty);

            if (active) {
                g2.setColor(new Color(255, 255, 255, 120));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(w - 10, h / 2 - 5, w - 10, h / 2 + 5);
            }
            g2.dispose();
        }
    }

    /** The Logout row at the bottom of the sidebar. */
    private final class LogoutButton extends JButton {
        LogoutButton() {
            super("Logout");
            setFont(UITheme.bold(UITheme.SIZE_SMALL));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            setMinimumSize(new Dimension(90, 34));
            setPreferredSize(new Dimension(WIDTH - 32, 34));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            addActionListener(e -> {
                if (logoutHandler != null) {
                    logoutHandler.run();
                }
            });
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(getModel().isRollover() ? UITheme.SIDEBAR_HOVER : new Color(0x1F, 0x29, 0x37));
            g2.fillRoundRect(0, 0, w, h, 8, 8);

            if (isFocusOwner()) {
                g2.setColor(UITheme.SIDEBAR_TEXT);
                g2.drawRoundRect(1, 1, w - 3, h - 3, 8, 8);
            }
            g2.setFont(getFont());
            g2.setColor(Color.WHITE);
            String text = getText();
            int tx = (w - g2.getFontMetrics().stringWidth(text)) / 2;
            int ty = (h + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
            g2.drawString(text, tx, ty);
            g2.dispose();
        }
    }
}

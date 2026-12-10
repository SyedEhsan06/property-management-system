package com.pms.util;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/** Small helpers that keep every screen looking the same. */
public final class UIUtils {

    public static final Insets PAD = new Insets(10, 12, 10, 12);
    public static final Insets GAP_Y = new Insets(6, 0, 6, 0);

    private UIUtils() {
    }

    // ------------------------------------------------------------- components

    public static JPanel panel(java.awt.LayoutManager layout, java.awt.Color background) {
        JPanel p = new JPanel(layout);
        p.setBackground(background);
        return p;
    }

    /** A white rounded-ish card with a subtle border. */
    public static JPanel card() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UITheme.CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        return p;
    }

    public static JPanel card(int padding) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UITheme.CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(padding, padding, padding, padding)));
        return p;
    }

    public static JLabel label(String text, Font font, java.awt.Color colour) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(colour);
        return l;
    }

    /** Header block used at the top of every module page. */
    public static JPanel header(String title, String subtitle) {
        JPanel wrap = new JPanel(new BorderLayout(0, 3));
        wrap.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(UITheme.bold(UITheme.SIZE_TITLE));
        t.setForeground(UITheme.TEXT);
        wrap.add(t, BorderLayout.NORTH);
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel s = new JLabel(subtitle);
            s.setFont(UITheme.regular(UITheme.SIZE_BASE));
            s.setForeground(UITheme.TEXT_SECONDARY);
            wrap.add(s, BorderLayout.SOUTH);
        }
        return wrap;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.bold(UITheme.SIZE_SECTION));
        l.setForeground(UITheme.TEXT);
        return l;
    }

    /** Horizontal gap of a fixed height. */
    public static JComponent gap(int height) {
        JComponent c = new JComponent() {
        };
        c.setOpaque(false);
        c.setPreferredSize(new Dimension(1, height));
        return c;
    }

    // ------------------------------------------------------------ grid layout

    /** Adds a label + control row to a GridBagLayout form. */
    public static void addRow(GridBagLayout gbl, GridBagConstraints c, int row,
                              Component label, Component field) {
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(6, 0, 6, 16);
        gbl.setConstraints(label, c);

        c.gridx = 1;
        c.weightx = 1;
        c.insets = new Insets(6, 0, 6, 0);
        gbl.setConstraints(field, c);
    }

    /** Builds the constraints object used by {@link #addRow}. */
    public static GridBagConstraints formConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(6, 0, 6, 0);
        return c;
    }

    /** A labelled scroll pane with a fixed preferred height (used in forms). */
    public static JScrollPane scrollForArea(Component area, int rows) {
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(10, rows * 20 + 20));
        sp.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        return sp;
    }

    // ---------------------------------------------------------------- dialogs

    /** Sizes a dialog relative to its parent and centres it. */
    public static void showDialog(JDialog dialog) {
        dialog.pack();
        Window parent = dialog.getOwner();
        if (parent != null) {
            Dimension pd = parent.getSize();
            Dimension sd = dialog.getSize();
            int w = Math.max(sd.width, Math.min(pd.width - 120, 1000));
            int h = Math.max(sd.height, pd.height - 160);
            dialog.setSize(w, h);
            dialog.setLocationRelativeTo(parent);
        } else {
            dialog.setLocationRelativeTo(null);
        }
        dialog.setVisible(true);
    }

    public static void limitHeight(Component c, int max) {
        Dimension d = c.getPreferredSize();
        if (d.height > max) {
            d.height = max;
            c.setPreferredSize(d);
        }
    }

    /** Vertical list container with consistent gaps (used for cards in a column). */
    public static JPanel vStack(int gap) {
        JPanel p = new JPanel();
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(gap, gap, gap, gap));
        return p;
    }

    /** Row of components with a fixed gap (used for toolbars). */
    public static JPanel hRow(Component... components) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        for (Component c : components) {
            p.add(c);
        }
        return p;
    }

    public static JLabel centre(JLabel l) {
        l.setHorizontalAlignment(SwingConstants.CENTER);
        return l;
    }
}

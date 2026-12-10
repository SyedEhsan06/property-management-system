package com.pms.ui.components;

import com.pms.util.DateUtils;
import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.text.JTextComponent;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Factory methods so every form uses the same field style and sizes.
 */
public final class Fields {

    private Fields() {
    }

    public static JTextField text() {
        JTextField f = new JTextField();
        style(f);
        return f;
    }

    public static JTextField text(int columns) {
        JTextField f = new JTextField(columns);
        style(f);
        return f;
    }

    public static JTextField number() {
        JTextField f = text();
        f.setToolTipText("Numbers only, for example 45000");
        return f;
    }

    public static JTextField date() {
        JTextField f = text();
        f.setToolTipText("Date format: YYYY-MM-DD, for example " + DateUtils.toDb(DateUtils.today()));
        return f;
    }

    public static JTextField money() {
        JTextField f = text();
        f.setToolTipText("Amount in rupees, for example 18000");
        return f;
    }

    public static JComboBox<String> combo(String[] options) {
        JComboBox<String> c = new JComboBox<>(options);
        c.setFont(UITheme.regular(UITheme.SIZE_BASE));
        c.setPreferredSize(new Dimension(10, 36));
        c.setFocusable(false);
        return c;
    }

    public static JSpinner integer(int min, int max, int value) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
        s.setFont(UITheme.regular(UITheme.SIZE_BASE));
        s.setPreferredSize(new Dimension(10, 36));
        return s;
    }

    public static JTextArea area(int rows, int cols) {
        JTextArea a = new JTextArea(rows, cols);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(UITheme.regular(UITheme.SIZE_BASE));
        a.setForeground(UITheme.TEXT);
        a.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return a;
    }

    public static JScrollPane areaScroll(JTextArea area) {
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(10, 76));
        sp.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        return sp;
    }

    /** Label used on the left of a form row. */
    public static JLabel label(String text, boolean required) {
        JLabel l = new JLabel(text + (required ? " *" : ""));
        l.setFont(UITheme.bold(UITheme.SIZE_SMALL));
        l.setForeground(required ? UITheme.TEXT : UITheme.TEXT_SECONDARY);
        return l;
    }

    public static String value(JTextComponent c) {
        return c == null ? "" : c.getText().trim();
    }

    public static String value(JComboBox<String> c) {
        Object v = c == null ? null : c.getSelectedItem();
        return v == null ? "" : v.toString().trim();
    }

    public static int value(JSpinner s) {
        Object v = s == null ? null : s.getValue();
        return v instanceof Number n ? n.intValue() : 0;
    }

    public static String value(JTextArea a) {
        return a == null ? "" : a.getText().trim();
    }

    private static void style(JTextComponent f) {
        f.setFont(UITheme.regular(UITheme.SIZE_BASE));
        f.setForeground(UITheme.TEXT);
        f.setCaretColor(UITheme.TEXT);
        f.setPreferredSize(new Dimension(10, 36));
        f.setBorder(BorderFactory.createCompoundBorder(
                RoundedBorder.create(UITheme.BORDER, 8),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
    }

    public static Font baseFont() {
        return UITheme.regular(UITheme.SIZE_BASE);
    }
}

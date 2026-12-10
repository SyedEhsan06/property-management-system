package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;

/**
 * A single KPI tile: label, key figure and a short explanation.
 * Coloured accent bar on the left.
 */
public class StatCard extends JPanel {

    private final JLabel titleLabel = new JLabel("");
    private final JLabel valueLabel = new JLabel("0");
    private final JLabel hintLabel = new JLabel("");

    public StatCard(String label, String value, String hint, Color accent) {
        setLayout(new BorderLayout(0, 4));
        setBackground(UITheme.CARD);
        setBorder(BorderFactory.createCompoundBorder(
                new AccentBorder(accent),
                BorderFactory.createEmptyBorder(10, 16, 12, 14)));
        setPreferredSize(new Dimension(180, 110));

        titleLabel.setFont(UITheme.bold(11));
        titleLabel.setForeground(UITheme.TEXT_SECONDARY);
        add(titleLabel, BorderLayout.NORTH);
        setLabel(label);

        valueLabel.setFont(UITheme.bold(UITheme.SIZE_KPI));
        valueLabel.setForeground(UITheme.TEXT);
        add(valueLabel, BorderLayout.CENTER);

        hintLabel.setFont(UITheme.regular(UITheme.SIZE_TINY));
        hintLabel.setForeground(UITheme.TEXT_SECONDARY);
        add(hintLabel, BorderLayout.SOUTH);

        setValue(value);
        setHint(hint);
    }

    public void setLabel(String label) {
        titleLabel.setText(label == null ? "" : label.toUpperCase());
    }

    public String debug() {
        return titleLabel.getText() + "=" + valueLabel.getText();
    }

    public void setValue(String value) {
        valueLabel.setText(value == null ? "0" : value);
    }

    public void setHint(String hint) {
        hintLabel.setText(hint == null ? "" : hint);
    }

    /** Left accent line + normal border. */
    private record AccentBorder(Color accent) implements javax.swing.border.Border {
        @Override
        public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int width, int height) {
            g.setColor(UITheme.BORDER);
            g.drawRect(x, y, width - 1, height - 1);
            g.setColor(accent);
            g.fillRoundRect(x + 1, y + 1, 3, height - 2, 3, 3);
        }

        @Override
        public java.awt.Insets getBorderInsets(java.awt.Component c) {
            return new java.awt.Insets(4, 6, 3, 2);
        }

        @Override
        public boolean isBorderOpaque() {
            return true;
        }
    }
}

package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;

/**
 * Friendly empty state used when a table has no rows yet,
 * e.g. "No properties found. Add your first property."
 */
public class EmptyStatePanel extends JPanel {

    public EmptyStatePanel(String title, String message) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(UITheme.CARD);
        setBorder(BorderFactory.createEmptyBorder(40, 20, 40, 20));

        JLabel t = new JLabel(title);
        t.setFont(UITheme.bold(UITheme.SIZE_SECTION));
        t.setForeground(UITheme.TEXT);
        t.setAlignmentX(CENTER_ALIGNMENT);

        JLabel m = new JLabel(message);
        m.setFont(UITheme.regular(UITheme.SIZE_BASE));
        m.setForeground(UITheme.TEXT_SECONDARY);
        m.setAlignmentX(CENTER_ALIGNMENT);

        add(t);
        add(Box.createVerticalStrut(6));
        add(m);
    }

    public static EmptyStatePanel forSearch() {
        return new EmptyStatePanel("No matching records",
                "Try a different search word or clear the filters.");
    }
}

package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Slim top bar: current page title on the left, today's date and the
 * logged-in staff on the right.
 */
public class TopBar extends JPanel {

    private final JLabel title = new JLabel("Dashboard");
    private final JLabel date = new JLabel();
    private final JLabel staff = new JLabel();

    public TopBar() {
        setLayout(new BorderLayout(12, 0));
        setBackground(UITheme.CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));
        setPreferredSize(new Dimension(100, 62));

        title.setFont(UITheme.bold(13));
        title.setForeground(UITheme.TEXT_SECONDARY);
        add(title, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new javax.swing.BoxLayout(right, javax.swing.BoxLayout.Y_AXIS));

        date.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        date.setForeground(UITheme.TEXT_SECONDARY);
        date.setAlignmentX(RIGHT_ALIGNMENT);

        staff.setFont(UITheme.bold(UITheme.SIZE_SMALL));
        staff.setForeground(UITheme.TEXT);
        staff.setAlignmentX(RIGHT_ALIGNMENT);

        right.add(date);
        right.add(staff);
        add(right, BorderLayout.EAST);

        setDate(LocalDate.now());
    }

    public void setPageTitle(String text) {
        title.setText(text);
    }

    public void setStaffName(String name) {
        staff.setText(name == null ? "" : name);
    }

    public void setDate(LocalDate d) {
        date.setText(d.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));
    }
}

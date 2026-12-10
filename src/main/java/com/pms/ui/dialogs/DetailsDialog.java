package com.pms.ui.dialogs;

import com.pms.ui.components.StyledButton;
import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/**
 * Read-only "View" window used by every module: a label/value grid that can be
 * copied from, with a Close button. Never shows database ids or SQL.
 */
public class DetailsDialog extends JDialog {

    private static final int LABEL_COLUMN = 190;

    public DetailsDialog(Window owner, String title, String subtitle, String[][] rows) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        JLabel heading = new JLabel(title);
        heading.setFont(UITheme.bold(17));
        heading.setForeground(UITheme.TEXT);

        JLabel sub = new JLabel(subtitle == null ? "" : subtitle);
        sub.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        sub.setForeground(UITheme.TEXT_SECONDARY);

        JPanel header = new JPanel(new GridBagLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        GridBagConstraints hc = new GridBagConstraints();
        hc.gridx = 0;
        hc.gridy = 0;
        hc.anchor = GridBagConstraints.LINE_START;
        header.add(heading, hc);
        hc.gridy = 1;
        hc.insets = new Insets(3, 0, 0, 0);
        header.add(sub, hc);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(6, 22, 6, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(5, 0, 5, 16);

        int row = 0;
        if (rows != null) {
            for (String[] pair : rows) {
                if (pair == null || pair.length < 2) {
                    continue;
                }
                c.gridx = 0;
                c.gridy = row;
                c.weightx = 0;
                JLabel label = new JLabel(pair[0]);
                label.setFont(UITheme.bold(UITheme.SIZE_SMALL));
                label.setForeground(UITheme.TEXT_SECONDARY);
                grid.add(label, c);

                c.gridx = 1;
                c.weightx = 1;
                grid.add(valueField(pair[1]), c);
                row++;
            }
        }

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(grid, BorderLayout.CENTER);

        StyledButton close = StyledButton.primary("Close");
        close.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(0, 12, 0, 12)));
        footer.add(close);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.CARD);
        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(close);
    }

    /** Read-only field so the value can be selected and copied. */
    private JComponent valueField(String value) {
        JTextField field = new JTextField(value == null ? "" : value);
        field.setEditable(false);
        field.setOpaque(false);
        field.setBorder(null);
        field.setFont(UITheme.regular(UITheme.SIZE_BASE));
        field.setForeground(UITheme.TEXT);
        field.setPreferredSize(new Dimension(10, 24));
        field.setToolTipText(value == null ? "" : value);
        return field;
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            pack();
            setSize(Math.max(getPreferredSize().width, 480), getPreferredSize().height);
            setLocationRelativeTo(getOwner());
        }
        super.setVisible(visible);
    }

    /** Small helper so callers can build rows fluently. */
    public static String[] row(String label, String value) {
        return new String[]{label, value == null ? "" : value};
    }
}

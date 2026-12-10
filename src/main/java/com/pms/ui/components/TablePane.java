package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.CardLayout;

/**
 * Table plus a friendly empty state, swapped with a CardLayout.
 * Used by every list module so "no rows" always looks deliberate.
 */
public class TablePane extends JPanel {

    private static final String TABLE = "table";
    private static final String EMPTY = "empty";

    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final JTable table;
    private final EmptyStatePanel empty;

    public TablePane(JTable table, String emptyTitle, String emptyMessage) {
        super(new BorderLayout());
        this.table = table;
        this.empty = new EmptyStatePanel(emptyTitle, emptyMessage);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(UITheme.CARD);

        cards.setOpaque(true);
        cards.setBackground(UITheme.CARD);
        cards.add(scroll, TABLE);
        cards.add(empty, EMPTY);
        add(cards, BorderLayout.CENTER);
        layout.show(cards, TABLE);
    }

    public JTable table() {
        return table;
    }

    /** Shows the table when there are rows, the empty state otherwise. */
    public void showRows(boolean hasRows) {
        layout.show(cards, hasRows ? TABLE : EMPTY);
    }

    public JComponent component() {
        return cards;
    }
}

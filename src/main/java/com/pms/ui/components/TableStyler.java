package com.pms.ui.components;

import com.pms.util.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JLabel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.HashMap;
import java.util.Map;

/**
 * One place that makes every table look the same: row height, zebra rows,
 * header style, cell padding, right aligned money columns and coloured status
 * pills (green / orange / red) for the Status and Priority columns.
 */
public final class TableStyler {

    /** Horizontal padding of every cell (kept small so 8 columns fit at 1100 px). */
    private static final int PAD = 10;
    /** Extra room given to the header/cell that follows a right aligned column. */
    private static final int PAD_AFTER_MONEY = 14;
    private static final String PAD_PROPERTY = "pms.leftPad";

    private TableStyler() {
    }

    /** Table model whose cells are not editable from the UI. */
    public static class ReadOnlyModel extends DefaultTableModel {
        public ReadOnlyModel(String[] columns, int rows) {
            super(columns, rows);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }

    public static void apply(JTable table) {
        table.setRowHeight(38);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(UITheme.BORDER);
        table.setIntercellSpacing(new java.awt.Dimension(0, 0));
        table.setCellSelectionEnabled(false);
        table.setColumnSelectionAllowed(false);
        table.setRowSelectionAllowed(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(UITheme.TABLE_SELECTION);
        table.setSelectionForeground(UITheme.TEXT);
        table.setBackground(UITheme.CARD);
        table.setForeground(UITheme.TEXT);
        table.setFont(UITheme.regular(UITheme.SIZE_BASE));
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new java.awt.Dimension(10, 36));
        header.setDefaultRenderer(new HeaderRenderer(SwingConstants.LEFT));
        header.setBackground(UITheme.TABLE_HEADER_BG);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER));

        table.setDefaultRenderer(Object.class, new RowRenderer(SwingConstants.LEFT));

        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            if (isStatusHeader(column.getHeaderValue())) {
                column.setCellRenderer(new BadgeRenderer());
            } else {
                setPadding(column);
            }
        }
    }

    /** Status and Priority columns get a coloured pill instead of plain text. */
    private static boolean isStatusHeader(Object header) {
        if (header == null) {
            return false;
        }
        String text = header.toString().trim();
        return "Status".equalsIgnoreCase(text)
                || "Priority".equalsIgnoreCase(text)
                || text.toLowerCase().endsWith(" status");
    }

    private static void setPadding(TableColumn column) {
        column.setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, leftPad(table, column), 0, PAD));
                if (!isSelected) {
                    setBackground(row % 2 == 0 ? UITheme.CARD : UITheme.TABLE_ROW_ALT);
                    setForeground(UITheme.TEXT);
                }
                return c;
            }
        });
    }

    /** Right aligns columns whose header starts with the given words. */
    public static void rightAlign(JTable table, String... headerStarts) {
        Map<Integer, Integer> pads = new HashMap<>();
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            Object h = table.getColumnModel().getColumn(i).getHeaderValue();
            String hs = h == null ? "" : h.toString();
            for (String start : headerStarts) {
                if (hs.startsWith(start)) {
                    table.getColumnModel().getColumn(i).setCellRenderer(
                            new RowRenderer(SwingConstants.RIGHT));
                    if (i + 1 < table.getColumnModel().getColumnCount()) {
                        pads.put(i + 1, PAD_AFTER_MONEY);
                    }
                    break;
                }
            }
        }
        table.putClientProperty(PAD_PROPERTY, pads);
        table.getTableHeader().setDefaultRenderer(new MixedHeaderRenderer(headerStarts, pads));
    }

    /** Extra left padding for the column that follows a money column. */
    private static int leftPad(JTable table, int column) {
        Object value = table == null ? null : table.getClientProperty(PAD_PROPERTY);
        if (value instanceof Map<?, ?> map) {
            Object pad = map.get(column);
            if (pad instanceof Integer integer) {
                return integer;
            }
        }
        return PAD;
    }

    /** Header renderer that right aligns only the money columns. */
    private static final class MixedHeaderRenderer implements TableCellRenderer {
        private final String[] starts;
        private final Map<Integer, Integer> pads;
        private final HeaderRenderer left = new HeaderRenderer(SwingConstants.LEFT);
        private final HeaderRenderer right = new HeaderRenderer(SwingConstants.RIGHT);

        MixedHeaderRenderer(String[] starts, Map<Integer, Integer> pads) {
            this.starts = starts;
            this.pads = pads == null ? Map.of() : pads;
            right.setBorder(BorderFactory.createEmptyBorder(0, PAD, 0, PAD + 6));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            if (isRightAligned(table, column, starts)) {
                return right.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            }
            left.setBorder(BorderFactory.createEmptyBorder(0, pads.getOrDefault(column, PAD), 0, PAD));
            return left.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        }
    }

    private static boolean isRightAligned(JTable table, int column, String[] starts) {
        Object h = table.getColumnModel().getColumn(column).getHeaderValue();
        String hs = h == null ? "" : h.toString();
        for (String start : starts) {
            if (hs.startsWith(start)) {
                return true;
            }
        }
        return false;
    }

    private static Border cellBorder(int left) {
        return BorderFactory.createEmptyBorder(0, left, 0, PAD);
    }

    // ------------------------------------------------------------- renderers

    /** Draws a coloured pill (same colours as the on-screen StatusBadge). */
    private static final class BadgeRenderer extends JComponent implements TableCellRenderer {
        private String status = "";
        private JTable padTable;
        private int padColumn;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            status = value == null ? "" : value.toString();
            this.padTable = table;
            this.padColumn = column;
            setOpaque(true);
            setBackground(isSelected ? UITheme.TABLE_SELECTION
                    : (row % 2 == 0 ? UITheme.CARD : UITheme.TABLE_ROW_ALT));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (status.isBlank()) {
                return;
            }
            StatusBadge badge = StatusBadge.of(status);
            Dimension size = badge.getPreferredSize();
            badge.setSize(size);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = leftPad(padTable, padColumn);
            int y = (getHeight() - size.height) / 2;
            g2.translate(x, y);
            badge.paint(g2);
            g2.dispose();
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer(int alignment) {
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, PAD, 0, PAD));
            setHorizontalAlignment(alignment);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setFont(UITheme.bold(UITheme.SIZE_SMALL));
            setForeground(UITheme.TEXT_SECONDARY);
            setBackground(UITheme.TABLE_HEADER_BG);
            return this;
        }
    }

    private static final class RowRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        RowRenderer(int alignment) {
            this.alignment = alignment;
            setHorizontalAlignment(alignment);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setBorder(cellBorder(leftPad(table, column)));
            setHorizontalAlignment(alignment);
            if (isSelected) {
                setBackground(UITheme.TABLE_SELECTION);
                setForeground(UITheme.TEXT);
            } else {
                setBackground(row % 2 == 0 ? UITheme.CARD : UITheme.TABLE_ROW_ALT);
                setForeground(UITheme.TEXT);
            }
            return c;
        }
    }
}

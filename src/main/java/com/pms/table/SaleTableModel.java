package com.pms.table;

import com.pms.model.Sale;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Table columns for the Sales list. */
public class SaleTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Sale ID", "Sale Date", "Property", "Buyer", "Sale Price", "Staff", "Payment Status"
    };

    private final List<Sale> rows = new ArrayList<>();

    public void setRows(List<Sale> sales) {
        rows.clear();
        rows.addAll(sales);
        fireTableDataChanged();
    }

    public Sale getRowAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public List<Sale> allRows() {
        return rows;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Sale s = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> "#" + s.getId();
            case 1 -> DateUtils.toDisplay(s.getSaleDate());
            case 2 -> safe(s.getPropertyCode()) + " - " + safe(s.getPropertyName());
            case 3 -> safe(s.getBuyerName());
            case 4 -> NumberUtils.formatRupees(s.getSalePrice());
            case 5 -> safe(s.getStaffName());
            case 6 -> safe(s.getPaymentStatus());
            default -> "";
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}

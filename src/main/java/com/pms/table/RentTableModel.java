package com.pms.table;

import com.pms.model.Rental;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Table columns for the Rent list. */
public class RentTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Rent ID", "Property", "Renter", "Start Date", "End Date", "Monthly Rent", "Due Day", "Status"
    };

    private final List<Rental> rows = new ArrayList<>();

    public void setRows(List<Rental> rentals) {
        rows.clear();
        rows.addAll(rentals);
        fireTableDataChanged();
    }

    public Rental getRowAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public List<Rental> allRows() {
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
        Rental r = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> "#" + r.getId();
            case 1 -> safe(r.getPropertyCode()) + " - " + safe(r.getPropertyName());
            case 2 -> safe(r.getTenantName());
            case 3 -> DateUtils.toDisplay(r.getStartDate());
            case 4 -> DateUtils.toDisplay(r.getEndDate());
            case 5 -> NumberUtils.formatRupees(r.getMonthlyRent());
            case 6 -> r.getRentDueDay();
            case 7 -> safe(r.getStatus());
            default -> "";
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}

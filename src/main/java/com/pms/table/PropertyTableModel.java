package com.pms.table;

import com.pms.model.Property;
import com.pms.util.NumberUtils;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Table columns for the Properties list. */
public class PropertyTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Code", "Name", "Type", "Owner", "City", "Rent", "Value", "Status"
    };

    private final List<Property> rows = new ArrayList<>();

    public void setRows(List<Property> properties) {
        rows.clear();
        rows.addAll(properties);
        fireTableDataChanged();
    }

    public Property getRowAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public List<Property> allRows() {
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
        Property p = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> safe(p.getPropertyCode());
            case 1 -> safe(p.getPropertyName());
            case 2 -> safe(p.getPropertyType());
            case 3 -> safe(p.getOwnerName());
            case 4 -> safe(p.getCity());
            case 5 -> NumberUtils.formatRupees(p.getMonthlyRent());
            case 6 -> NumberUtils.formatRupees(p.getPropertyValue());
            case 7 -> safe(p.getStatus());
            default -> "";
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}

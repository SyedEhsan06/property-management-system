package com.pms.table;

import com.pms.model.MaintenanceRequest;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Table columns for the Repairs list. */
public class RepairTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Repair ID", "Property", "Issue", "Priority", "Status",
            "Est. Cost", "Act. Cost", "Requested On"
    };

    private final List<MaintenanceRequest> rows = new ArrayList<>();

    public void setRows(List<MaintenanceRequest> repairs) {
        rows.clear();
        rows.addAll(repairs);
        fireTableDataChanged();
    }

    public MaintenanceRequest getRowAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public List<MaintenanceRequest> allRows() {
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
        MaintenanceRequest m = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> "#" + m.getId();
            case 1 -> safe(m.getPropertyCode()) + " - " + safe(m.getPropertyName());
            case 2 -> safe(m.getIssue());
            case 3 -> safe(m.getPriority());
            case 4 -> safe(m.getStatus());
            case 5 -> NumberUtils.formatRupees(m.getEstimatedCost());
            case 6 -> NumberUtils.formatRupees(m.getActualCost());
            case 7 -> DateUtils.toDisplay(m.getRequestDate());
            default -> "";
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}

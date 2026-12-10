package com.pms.table;

import com.pms.model.Payment;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Table columns for the Payments list. */
public class PaymentTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Payment ID", "Date", "Renter", "Property", "Type", "Method", "Amount", "Status"
    };

    private final List<Payment> rows = new ArrayList<>();

    public void setRows(List<Payment> payments) {
        rows.clear();
        rows.addAll(payments);
        fireTableDataChanged();
    }

    public Payment getRowAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public List<Payment> allRows() {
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
        Payment p = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> "#" + p.getId();
            case 1 -> DateUtils.toDisplay(p.getPaymentDate());
            case 2 -> {
                String name = safe(p.getRenterName());
                yield name.isBlank() ? "-" : name;
            }
            case 3 -> safe(p.getPropertyName());
            case 4 -> safe(p.getPaymentType());
            case 5 -> safe(p.getPaymentMethod());
            case 6 -> NumberUtils.formatRupees(p.getAmount());
            case 7 -> safe(p.getStatus());
            default -> "";
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}

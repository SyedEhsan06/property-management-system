package com.pms.ui.panels;

import com.pms.model.Payment;
import com.pms.service.PaymentService;
import com.pms.service.ServiceException;
import com.pms.table.PaymentTableModel;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.PaymentDialog;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;
import com.pms.util.Options;
import com.pms.util.ValidationUtils;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.util.List;

/**
 * Payments: everything the office has received, is waiting for or refunded.
 * Only rows marked "Paid" are counted as revenue in the reports.
 */
public class PaymentsPanel extends CrudPanel {

    private final PaymentService service = new PaymentService();
    private final PaymentTableModel paymentModel = new PaymentTableModel();

    private final JComboBox<String> statusFilter;
    private final JComboBox<String> rangeFilter;

    public PaymentsPanel(String actor) {
        super(actor, "Payments", "Money received and pending for rent, deposits and repairs",
                "Search payment...",
                "No payments found",
                "Record a payment, or change the search and filters.",
                "Record Payment");

        bindModel(paymentModel, "Amount");
        setColumnWidths(76, 100, 110, 112, 92, 100, 96, 104);

        statusFilter = addFilterCombo(Options.withAll(Options.PAYMENT_STATUSES), this::reload);
        rangeFilter = addFilterCombo(DateRanges.OPTIONS, this::reload);
    }

    @Override
    protected void reload() {
        try {
            String[] range = DateRanges.bounds(rangeFilter.getSelectedIndex());
            List<Payment> rows = service.search(query(), range[0], range[1], null, null,
                    filterValue(statusFilter));
            paymentModel.setRows(rows);
            tablePane.showRows(!rows.isEmpty());
            setCount(rows.size(), "payment");
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("Payments could not be loaded.", e);
        }
    }

    private Payment selected() {
        return paymentModel.getRowAt(selectedModelRow());
    }

    @Override
    protected void viewSelected() throws Exception {
        Payment p = selected();
        if (p == null) {
            return;
        }
        new DetailsDialog(SwingUtilities.getWindowAncestor(this),
                NumberUtils.formatRupees(p.getAmount()),
                "Payment #" + p.getId() + " - " + p.getStatus(),
                new String[][]{
                        DetailsDialog.row("Amount", NumberUtils.formatRupees(p.getAmount())),
                        DetailsDialog.row("Status", p.getStatus()),
                        DetailsDialog.row("Date", DateUtils.toDisplay(p.getPaymentDate())),
                        DetailsDialog.row("Type", p.getPaymentType()),
                        DetailsDialog.row("Method", p.getPaymentMethod()),
                        DetailsDialog.row("Reference", p.getReferenceNumber()),
                        DetailsDialog.row("Renter", p.getRenterName()),
                        DetailsDialog.row("Property", p.getPropertyName()),
                        DetailsDialog.row("Notes", p.getNotes()),
                        DetailsDialog.row("Recorded on", DateUtils.toDisplay(p.getCreatedDate()))
                }).setVisible(true);
    }

    @Override
    protected void editSelected() throws Exception {
        Payment p = selected();
        if (p == null) {
            return;
        }
        new PaymentDialog(SwingUtilities.getWindowAncestor(this), service.findById(p.getId()),
                actor, this::reload).setVisible(true);
    }

    @Override
    protected void deleteSelected() throws Exception {
        Payment p = selected();
        if (p == null) {
            return;
        }
        if (!confirm("Delete Payment",
                "Delete the payment of " + NumberUtils.formatRupees(p.getAmount()) + "?")) {
            return;
        }
        service.delete(p.getId(), actor);
        reload();
        info("Payment deleted", "The payment record was removed.");
    }

    @Override
    protected void addSelected() throws Exception {
        new PaymentDialog(SwingUtilities.getWindowAncestor(this), null, actor, this::reload)
                .setVisible(true);
    }

    static String orEmpty(String value) {
        return ValidationUtils.valueOr(value, "");
    }
}

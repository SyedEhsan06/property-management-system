package com.pms.ui.dialogs;

import com.pms.model.Payment;
import com.pms.model.Rental;
import com.pms.service.PaymentService;
import com.pms.service.ServiceException;
import com.pms.ui.components.Fields;
import com.pms.ui.components.IdCombo;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;
import com.pms.util.Options;
import com.pms.util.ValidationUtils;

import javax.swing.JTextArea;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Add / Edit form for a payment. */
public class PaymentDialog extends BaseDialog {

    private final PaymentService service = new PaymentService();
    private final Payment existing;
    private final String actor;
    private final Runnable onSaved;

    private final IdCombo rentLink = new IdCombo();
    private final JTextField amount = Fields.money();
    private final JTextField paymentDate = Fields.date();
    private final JComboBox<String> type = Fields.combo(Options.PAYMENT_TYPES);
    private final JComboBox<String> method = Fields.combo(Options.PAYMENT_METHODS);
    private final JTextField reference = Fields.text();
    private final JComboBox<String> status = Fields.combo(Options.PAYMENT_STATUSES);
    private final JTextArea notes = Fields.area(3, 30);

    public PaymentDialog(java.awt.Window owner, Payment existing, String actor, Runnable onSaved) {
        super(owner, existing == null ? "Record Payment" : "Edit Payment",
                existing == null ? "Record money received or due" : "Payment #" + existing.getId());
        this.existing = existing;
        this.actor = actor;
        this.onSaved = onSaved;
        setSaveText(existing == null ? "Record Payment" : "Save Changes");

        loadRentLinks();

        addWideRow("Link to rent (optional)", rentLink, false);
        addRow("Amount", amount, true);
        addRow("Payment date", paymentDate, true);
        addRow("Payment type", type, true);
        addRow("Payment method", method, true);
        addRow("Reference number", reference, false);
        addRow("Status", status, true);
        addWideRow("Notes", Fields.areaScroll(notes), false);

        if (existing != null) {
            rentLink.selectId(existing.getRentId() == null ? -1 : existing.getRentId());
            amount.setText(NumberUtils.formatGrouping(existing.getAmount()));
            paymentDate.setText(DateUtils.toDb(existing.getPaymentDate()));
            type.setSelectedItem(existing.getPaymentType());
            method.setSelectedItem(existing.getPaymentMethod());
            reference.setText(existing.getReferenceNumber());
            status.setSelectedItem(existing.getStatus());
            notes.setText(existing.getNotes());
        } else {
            paymentDate.setText(DateUtils.toDb(LocalDate.now()));
            status.setSelectedItem(Payment.STATUS_PAID);
        }
    }

    /** Loads every rent agreement so a payment can be tied to it (optional). */
    private void loadRentLinks() {
        try {
            List<Rental> rents = Choices.rents();
            List<Integer> ids = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            for (Rental r : rents) {
                ids.add(r.getId());
                labels.add("#" + r.getId() + " - " + r.getPropertyName() + " - " + r.getTenantName());
            }
            rentLink.setChoices(ids, labels);
            if (existing == null || existing.getRentId() == null) {
                rentLink.addPlaceholder("Not linked to a rent");
            }
        } catch (ServiceException ignored) {
            // Without links the payment can still be recorded manually.
            rentLink.setChoices(new ArrayList<>(), new ArrayList<>());
            rentLink.addPlaceholder("Not linked to a rent");
        }
    }

    @Override
    protected boolean onSave() throws Exception {
        double value = parse(Fields.value(amount), "Amount");
        if (value <= 0) {
            showError("Amount must be greater than zero.");
            return false;
        }
        LocalDate date = DateUtils.parseFlexible(Fields.value(paymentDate));
        if (date == null) {
            showError("Payment date is required (YYYY-MM-DD).");
            return false;
        }
        if (!ValidationUtils.isRequired(Fields.value(type))) {
            showError("Please choose a payment type.");
            return false;
        }
        if (!ValidationUtils.isRequired(Fields.value(method))) {
            showError("Please choose a payment method.");
            return false;
        }

        Payment p = existing == null ? new Payment() : existing;
        int link = rentLink.selectedId();
        p.setRentId(link > 0 ? link : null);
        p.setAmount(value);
        p.setPaymentDate(date);
        p.setPaymentType(Fields.value(type));
        p.setPaymentMethod(Fields.value(method));
        p.setReferenceNumber(Fields.value(reference));
        p.setStatus(Fields.value(status));
        p.setNotes(Fields.value(notes));

        if (existing == null) {
            service.create(p, actor);
        } else {
            service.update(p, actor);
        }
        if (onSaved != null) {
            onSaved.run();
        }
        return true;
    }

    private double parse(String text, String field) throws ServiceException {
        if (!ValidationUtils.isRequired(text)) {
            return 0;
        }
        double v = NumberUtils.parseNumber(text);
        if (Double.isNaN(v)) {
            throw new ServiceException(field + " must be a number, for example 18000.");
        }
        return v;
    }
}

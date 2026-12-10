package com.pms.ui.dialogs;

import com.pms.model.Property;
import com.pms.model.Sale;
import com.pms.service.SaleService;
import com.pms.service.ServiceException;
import com.pms.ui.components.Fields;
import com.pms.ui.components.IdCombo;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;
import com.pms.util.Options;
import com.pms.util.ValidationUtils;

import javax.swing.JCheckBox;
import javax.swing.JTextArea;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.time.LocalDate;
import java.util.List;

/**
 * Add / Edit form for a property sale.
 * When the property is rented right now, the sale form offers to end that rent
 * inside the same database transaction.
 */
public class SaleDialog extends BaseDialog {

    private final SaleService service = new SaleService();
    private final Sale existing;
    private final String actor;
    private final Runnable onSaved;

    private final IdCombo property = new IdCombo();
    private final JTextField buyerName = Fields.text();
    private final JTextField buyerPhone = Fields.text();
    private final JTextField buyerEmail = Fields.text();
    private final JTextField salePrice = Fields.money();
    private final JTextField saleDate = Fields.date();
    private final JTextField staffName = Fields.text();
    private final JComboBox<String> paymentStatus = Fields.combo(Options.SALE_PAYMENT_STATUSES);
    private final JCheckBox endActiveRent = new JCheckBox("End the active rent of this property (required while it is rented)");
    private final JTextArea notes = Fields.area(3, 30);

    private final List<Property> propertyChoices;

    public SaleDialog(java.awt.Window owner, Sale existing, String actor, Runnable onSaved) {
        super(owner, existing == null ? "Record Sale" : "Edit Sale",
                existing == null ? "Sell a property" : "Sale #" + existing.getId());
        this.existing = existing;
        this.actor = actor;
        this.onSaved = onSaved;
        setSaveText(existing == null ? "Record Sale" : "Save Changes");

        List<Property> loaded;
        try {
            loaded = Choices.properties(true);
        } catch (ServiceException e) {
            loaded = List.of();
        }
        this.propertyChoices = loaded;
        Choices.fill(property, loaded, Property::getId,
                p -> p.getPropertyCode() + " - " + p.getPropertyName() + " (" + p.getCity() + ")");

        addRow("Property", property, true);
        addRow("Buyer name", buyerName, true);
        addRow("Buyer phone", buyerPhone, true);
        addRow("Buyer email", buyerEmail, false);
        addRow("Sale price", salePrice, true);
        addRow("Sale date", saleDate, true);
        addRow("Staff", staffName, true);
        addRow("Payment status", paymentStatus, true);
        endActiveRent.setFont(com.pms.util.UITheme.regular(com.pms.util.UITheme.SIZE_SMALL));
        endActiveRent.setForeground(com.pms.util.UITheme.TEXT);
        addFullRow(endActiveRent);
        addWideRow("Notes", Fields.areaScroll(notes), false);

        if (existing != null) {
            property.selectId(existing.getPropertyId());
            property.setEnabled(false);
            buyerName.setText(existing.getBuyerName());
            buyerPhone.setText(existing.getBuyerPhone());
            buyerEmail.setText(existing.getBuyerEmail());
            salePrice.setText(NumberUtils.formatGrouping(existing.getSalePrice()));
            saleDate.setText(DateUtils.toDb(existing.getSaleDate()));
            staffName.setText(existing.getStaffName());
            paymentStatus.setSelectedItem(existing.getPaymentStatus());
            notes.setText(existing.getNotes());
        } else {
            saleDate.setText(DateUtils.toDb(LocalDate.now()));
            staffName.setText(actor);
            paymentStatus.setSelectedItem("Paid");
        }
    }

    @Override
    protected boolean onSave() throws Exception {
        if (property.selectedId() <= 0) {
            showError("Please choose a property.");
            return false;
        }
        if (!ValidationUtils.isRequired(Fields.value(buyerName))) {
            showError("Buyer name is required.");
            return false;
        }
        if (!ValidationUtils.isPhone(Fields.value(buyerPhone))) {
            showError("Buyer phone must be exactly 10 digits.");
            return false;
        }
        if (!ValidationUtils.isEmailOrBlank(Fields.value(buyerEmail))) {
            showError("Buyer email does not look correct.");
            return false;
        }
        double price = parse(Fields.value(salePrice), "Sale price");
        if (price <= 0) {
            showError("Sale price must be greater than zero.");
            return false;
        }
        LocalDate date = DateUtils.parseFlexible(Fields.value(saleDate));
        if (date == null) {
            showError("Sale date is required (YYYY-MM-DD).");
            return false;
        }
        if (!ValidationUtils.isRequired(Fields.value(staffName))) {
            showError("Staff name is required.");
            return false;
        }

        Sale s = existing == null ? new Sale() : existing;
        s.setPropertyId(property.selectedId());
        s.setBuyerName(Fields.value(buyerName));
        s.setBuyerPhone(Fields.value(buyerPhone));
        s.setBuyerEmail(Fields.value(buyerEmail));
        s.setSalePrice(price);
        s.setSaleDate(date);
        s.setStaffName(Fields.value(staffName));
        s.setPaymentStatus(Fields.value(paymentStatus));
        s.setNotes(Fields.value(notes));

        if (existing == null) {
            service.create(s, endActiveRent.isSelected(), actor);
        } else {
            service.update(s, actor);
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
            throw new ServiceException(field + " must be a number, for example 4500000.");
        }
        return v;
    }
}

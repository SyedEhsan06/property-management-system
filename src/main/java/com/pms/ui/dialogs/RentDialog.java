package com.pms.ui.dialogs;

import com.pms.model.Property;
import com.pms.model.Rental;
import com.pms.model.Tenant;
import com.pms.service.RentalService;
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
import java.util.List;

/**
 * Add / Edit form for a rent agreement.
 * Picking a property suggests its rent and deposit; the service applies the
 * real rules (sold properties, one active rent per property).
 */
public class RentDialog extends BaseDialog {

    private final RentalService service = new RentalService();
    private final Rental existing;
    private final String actor;
    private final Runnable onSaved;

    private final IdCombo property = new IdCombo();
    private final IdCombo renter = new IdCombo();
    private final JTextField startDate = Fields.date();
    private final JTextField endDate = Fields.date();
    private final JTextField monthlyRent = Fields.money();
    private final JTextField deposit = Fields.money();
    private final javax.swing.JSpinner dueDay = Fields.integer(1, 31, 5);
    private final JComboBox<String> status = Fields.combo(Options.RENT_STATUSES);
    private final JTextArea notes = Fields.area(3, 30);

    private final List<Property> propertyChoices;

    public RentDialog(java.awt.Window owner, Rental existing, String actor, Runnable onSaved) {
        super(owner, existing == null ? "Add Rent Agreement" : "Edit Rent Agreement",
                existing == null ? "Set the rent terms" : existing.getPropertyCode());
        this.existing = existing;
        this.actor = actor;
        this.onSaved = onSaved;
        setSaveText(existing == null ? "Add Rent" : "Save Changes");

        List<Property> loaded;
        try {
            loaded = Choices.properties(true);
        } catch (ServiceException e) {
            loaded = List.of();
        }
        this.propertyChoices = loaded;
        Choices.fill(property, loaded, Property::getId,
                p -> p.getPropertyCode() + " - " + p.getPropertyName() + " (" + p.getCity() + ")");

        try {
            List<Tenant> renters = Choices.renters();
            Choices.fill(renter, renters, Tenant::getId,
                    t -> t.getFullName() + " - " + t.getPhone());
        } catch (ServiceException ignored) {
            // handled on save: the id will be -1 and a clear message is shown
        }

        addRow("Property", property, true);
        addRow("Renter", renter, true);
        addRow("Start date", startDate, true);
        addRow("End date", endDate, true);
        addRow("Monthly rent", monthlyRent, true);
        addRow("Security deposit", deposit, false);
        addRow("Rent due day", dueDay, true);
        addRow("Status", status, true);
        addWideRow("Notes", Fields.areaScroll(notes), false);

        if (existing != null) {
            property.selectId(existing.getPropertyId());
            renter.selectId(existing.getTenantId());
            startDate.setText(DateUtils.toDb(existing.getStartDate()));
            endDate.setText(DateUtils.toDb(existing.getEndDate()));
            monthlyRent.setText(NumberUtils.formatGrouping(existing.getMonthlyRent()));
            deposit.setText(NumberUtils.formatGrouping(existing.getSecurityDeposit()));
            dueDay.setValue(existing.getRentDueDay());
            status.setSelectedItem(existing.getStatus());
            notes.setText(existing.getNotes());
        } else {
            startDate.setText(DateUtils.toDb(LocalDate.now()));
            endDate.setText(DateUtils.toDb(LocalDate.now().plusYears(1)));
            status.setSelectedItem(Rental.STATUS_ACTIVE);
        }

        property.addActionListener(e -> suggestTerms());
    }

    /** Fills rent + deposit from the selected property when they are still empty. */
    private void suggestTerms() {
        if (existing != null) {
            return;
        }
        int id = property.selectedId();
        for (Property p : propertyChoices) {
            if (p.getId() == id) {
                if (!ValidationUtils.isRequired(Fields.value(monthlyRent)) && p.getMonthlyRent() > 0) {
                    monthlyRent.setText(NumberUtils.formatGrouping(p.getMonthlyRent()));
                }
                if (!ValidationUtils.isRequired(Fields.value(deposit)) && p.getSecurityDeposit() > 0) {
                    deposit.setText(NumberUtils.formatGrouping(p.getSecurityDeposit()));
                }
                return;
            }
        }
    }

    @Override
    protected boolean onSave() throws Exception {
        if (property.selectedId() <= 0) {
            showError("Please choose a property.");
            return false;
        }
        if (renter.selectedId() <= 0) {
            showError("Please choose a renter. Add one from the Renters page first.");
            return false;
        }

        LocalDate start = DateUtils.parseFlexible(Fields.value(startDate));
        if (start == null) {
            showError("Start date is required (YYYY-MM-DD).");
            return false;
        }
        LocalDate end = DateUtils.parseFlexible(Fields.value(endDate));
        if (end == null) {
            showError("End date is required (YYYY-MM-DD).");
            return false;
        }
        if (end.isBefore(start)) {
            showError("End date cannot be before the start date.");
            return false;
        }

        double rent = parse(Fields.value(monthlyRent), "Monthly rent");
        if (rent <= 0) {
            showError("Monthly rent must be greater than zero.");
            return false;
        }
        double depositValue = parse(Fields.value(deposit), "Security deposit");
        if (depositValue < 0) {
            showError("Security deposit cannot be negative.");
            return false;
        }

        Rental r = existing == null ? new Rental() : existing;
        r.setPropertyId(property.selectedId());
        r.setTenantId(renter.selectedId());
        r.setStartDate(start);
        r.setEndDate(end);
        r.setMonthlyRent(rent);
        r.setSecurityDeposit(depositValue);
        r.setRentDueDay(Fields.value(dueDay));
        r.setStatus(Fields.value(status));
        r.setNotes(Fields.value(notes));

        if (existing == null) {
            service.create(r, actor);
        } else {
            service.update(r, actor);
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

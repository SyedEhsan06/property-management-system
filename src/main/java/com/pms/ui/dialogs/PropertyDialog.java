package com.pms.ui.dialogs;

import com.pms.model.Owner;
import com.pms.model.Property;
import com.pms.service.PropertyService;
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
 * Add / Edit form for a property. Also used by the Payments and Reports
 * screens wherever a property has to be captured.
 */
public class PropertyDialog extends BaseDialog {

    private final PropertyService service = new PropertyService();
    private final Property existing;
    private final String actor;
    private final Runnable onSaved;

    private final JTextField code = Fields.text();
    private final JTextField name = Fields.text();
    private final JComboBox<String> type = Fields.combo(Options.PROPERTY_TYPES);
    private final IdCombo ownerCombo = new IdCombo();
    private final JTextArea address = Fields.area(2, 30);
    private final JTextField city = Fields.text();
    private final JComboBox<String> state = Fields.combo(Options.STATES);
    private final JTextField pin = Fields.text();
    private final JTextField area = Fields.number();
    private final JTextField bedrooms = Fields.number();
    private final JTextField bathrooms = Fields.number();
    private final JTextField floor = Fields.text();
    private final JComboBox<String> furnished = Fields.combo(Options.FURNISHED_STATUSES);
    private final JTextField value = Fields.money();
    private final JTextField monthlyRent = Fields.money();
    private final JTextField deposit = Fields.money();
    private final JComboBox<String> status = Fields.combo(Options.PROPERTY_STATUSES);
    private final JTextArea description = Fields.area(3, 30);

    public PropertyDialog(java.awt.Window owner, Property existing, String actor, Runnable onSaved) {
        super(owner, existing == null ? "Add Property" : "Edit Property",
                existing == null ? "Enter the property details" : existing.getPropertyCode());
        this.existing = existing;
        this.actor = actor;
        this.onSaved = onSaved;
        setSaveText(existing == null ? "Add Property" : "Save Changes");

        try {
            List<Owner> owners = Choices.owners();
            Choices.fill(ownerCombo, owners, Owner::getId,
                    o -> o.getFullName() + " (" + (ValidationUtils.isRequired(o.getPhone()) ? o.getPhone() : "no phone") + ")");
        } catch (ServiceException ignored) {
            // The owner dropdown stays empty; the save step will explain it.
        }

        addRow("Property code", code, true);
        addRow("Property name", name, true);
        addRow("Property type", type, true);
        addRow("Owner", ownerCombo, true);
        addWideRow("Address", Fields.areaScroll(address), true);
        addRow("City", city, true);
        addRow("State", state, false);
        addRow("PIN code", pin, false);
        addRow("Area (sq.ft)", area, false);
        addRow("Bedrooms", bedrooms, false);
        addRow("Bathrooms", bathrooms, false);
        addRow("Floor", floor, false);
        addRow("Furnished", furnished, false);
        addRow("Property value", value, true);
        addRow("Monthly rent", monthlyRent, true);
        addRow("Security deposit", deposit, false);
        addRow("Status", status, true);
        addWideRow("Description", Fields.areaScroll(description), false);

        fill(existing);
    }

    private void fill(Property p) {
        if (p == null) {
            code.setText(nextSuggestedCode());
            type.setSelectedIndex(0);
            state.setSelectedItem("Bihar");
            furnished.setSelectedIndex(0);
            status.setSelectedItem(Property.STATUS_AVAILABLE);
            city.setText("");
            return;
        }
        code.setText(p.getPropertyCode());
        name.setText(p.getPropertyName());
        type.setSelectedItem(p.getPropertyType());
        ownerCombo.selectId(p.getOwnerId());
        address.setText(p.getAddress());
        city.setText(p.getCity());
        state.setSelectedItem(p.getState());
        pin.setText(p.getPinCode());
        area.setText(p.getArea() > 0 ? String.valueOf((long) p.getArea()) : "");
        bedrooms.setText(p.getBedrooms() > 0 ? String.valueOf(p.getBedrooms()) : "");
        bathrooms.setText(p.getBathrooms() > 0 ? String.valueOf(p.getBathrooms()) : "");
        floor.setText(p.getFloor());
        furnished.setSelectedItem(p.getFurnishedStatus());
        value.setText(p.getPropertyValue() > 0 ? NumberUtils.formatGrouping(p.getPropertyValue()) : "");
        monthlyRent.setText(p.getMonthlyRent() > 0 ? NumberUtils.formatGrouping(p.getMonthlyRent()) : "");
        deposit.setText(p.getSecurityDeposit() > 0 ? NumberUtils.formatGrouping(p.getSecurityDeposit()) : "");
        status.setSelectedItem(p.getStatus());
        description.setText(p.getDescription());
    }

    /**
     * Suggests the next free code so the user rarely has to invent one.
     * It keeps the style of the existing codes (the demo data uses P-1001,
     * so the suggestion becomes P-1013; a first ever code stays PROP-001).
     */
    private String nextSuggestedCode() {
        try {
            List<Property> all = service.search(null, null, null, null, "oldest");
            String prefix = null;
            int max = 0;
            int width = 4;
            for (Property p : all) {
                String c = p.getPropertyCode();
                if (c == null || c.isBlank()) {
                    continue;
                }
                int i = c.length();
                while (i > 0 && Character.isDigit(c.charAt(i - 1))) {
                    i--;
                }
                if (i == 0 || i == c.length()) {
                    continue; // no trailing number in this code
                }
                String digits = c.substring(i);
                int value;
                try {
                    value = Integer.parseInt(digits);
                } catch (NumberFormatException ignored) {
                    continue;
                }
                if (value > max) {
                    max = value;
                    prefix = c.substring(0, i);
                    width = digits.length();
                }
            }
            if (prefix == null) {
                return "PROP-001";
            }
            return prefix + String.format("%0" + width + "d", max + 1);
        } catch (ServiceException e) {
            return "PROP-001";
        }
    }

    @Override
    protected boolean onSave() throws Exception {
        String propertyCode = Fields.value(code);
        String propertyName = Fields.value(name);

        if (!ValidationUtils.isRequired(propertyCode)) {
            showError("Property code is required.");
            return false;
        }
        if (!ValidationUtils.isValidCode(propertyCode)) {
            showError("Property code may only use letters, numbers and dashes.");
            return false;
        }
        if (!ValidationUtils.isRequired(propertyName)) {
            showError("Property name is required.");
            return false;
        }
        if (!ValidationUtils.isRequired(Fields.value(city))) {
            showError("City is required.");
            return false;
        }
        if (ownerCombo.selectedId() <= 0) {
            showError("Please choose an owner.");
            return false;
        }

        double propertyValue = number(Fields.value(value), "Property value");
        if (propertyValue < 0) {
            showError("Property value cannot be negative.");
            return false;
        }
        double rent = number(Fields.value(monthlyRent), "Monthly rent");
        if (rent < 0) {
            showError("Monthly rent cannot be negative.");
            return false;
        }
        double depositValue = number(Fields.value(deposit), "Security deposit");
        if (depositValue < 0) {
            showError("Security deposit cannot be negative.");
            return false;
        }
        double areaValue = number(Fields.value(area), "Area");
        if (areaValue < 0) {
            showError("Area cannot be negative.");
            return false;
        }
        int bed = number(Fields.value(bedrooms), "Bedrooms") < 0 ? -1
                : (int) number(Fields.value(bedrooms), "Bedrooms");
        int bath = number(Fields.value(bathrooms), "Bathrooms") < 0 ? -1
                : (int) number(Fields.value(bathrooms), "Bathrooms");
        if (bed < 0 || bath < 0) {
            showError("Bedrooms and bathrooms cannot be negative.");
            return false;
        }
        if (ValidationUtils.isRequired(Fields.value(pin)) && !ValidationUtils.isPin(Fields.value(pin))) {
            showError("PIN code must be 6 digits.");
            return false;
        }

        Property p = existing == null ? new Property() : existing;
        p.setPropertyCode(propertyCode);
        p.setPropertyName(propertyName);
        p.setPropertyType(Fields.value(type));
        p.setOwnerId(ownerCombo.selectedId());
        p.setOwnerName("");
        p.setAddress(Fields.value(address));
        p.setCity(Fields.value(city));
        p.setState(Fields.value(state));
        p.setPinCode(Fields.value(pin));
        p.setArea(areaValue);
        p.setBedrooms(bed);
        p.setBathrooms(bath);
        p.setFloor(Fields.value(floor));
        p.setFurnishedStatus(Fields.value(furnished));
        p.setPropertyValue(propertyValue);
        p.setMonthlyRent(rent);
        p.setSecurityDeposit(depositValue);
        p.setStatus(Fields.value(status));
        p.setDescription(Fields.value(description));
        if (p.getCreatedDate() == null) {
            p.setCreatedDate(LocalDate.now());
        }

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

    /** Parses a user typed amount (commas allowed). */
    private double number(String text, String field) throws ServiceException {
        if (!ValidationUtils.isRequired(text)) {
            return 0;
        }
        double v = NumberUtils.parseNumber(text);
        if (Double.isNaN(v)) {
            throw new ServiceException(field + " must be a number, for example 4500000.");
        }
        return v;
    }

    /** Not used - dates are handled by DateUtils elsewhere. */
    static String today() {
        return DateUtils.toDb(DateUtils.today());
    }
}

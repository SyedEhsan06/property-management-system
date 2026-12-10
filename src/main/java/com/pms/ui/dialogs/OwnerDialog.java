package com.pms.ui.dialogs;

import com.pms.model.Owner;
import com.pms.service.OwnerService;
import com.pms.ui.components.Fields;
import com.pms.util.NumberUtils;
import com.pms.util.Options;
import com.pms.util.ValidationUtils;

import javax.swing.JTextArea;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/** Add / Edit form for an owner. */
public class OwnerDialog extends BaseDialog {

    private final OwnerService service = new OwnerService();
    private final Owner existing;
    private final String actor;
    private final Runnable onSaved;

    private final JTextField fullName = Fields.text();
    private final JTextField phone = Fields.text();
    private final JTextField email = Fields.text();
    private final JTextArea address = Fields.area(2, 30);
    private final JTextField city = Fields.text();
    private final JComboBox<String> state = Fields.combo(Options.STATES);
    private final JTextField pin = Fields.text();
    private final JComboBox<String> idType = Fields.combo(Options.ID_TYPES);
    private final JTextField idNumber = Fields.text();
    private final JTextArea notes = Fields.area(3, 30);

    public OwnerDialog(java.awt.Window owner, Owner existing, String actor, Runnable onSaved) {
        super(owner, existing == null ? "Add Owner" : "Edit Owner",
                existing == null ? "Enter the owner details" : existing.getFullName());
        this.existing = existing;
        this.actor = actor;
        this.onSaved = onSaved;
        setSaveText(existing == null ? "Add Owner" : "Save Changes");

        addRow("Full name", fullName, true);
        addRow("Phone (10 digits)", phone, true);
        addRow("Email", email, false);
        addRow("City", city, true);
        addWideRow("Address", Fields.areaScroll(address), false);
        addRow("State", state, false);
        addRow("PIN code", pin, false);
        addRow("ID type", idType, false);
        addRow("ID number", idNumber, false);
        addWideRow("Notes", Fields.areaScroll(notes), false);

        if (existing != null) {
            fullName.setText(existing.getFullName());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
            address.setText(existing.getAddress());
            city.setText(existing.getCity());
            state.setSelectedItem(existing.getState());
            pin.setText(existing.getPin());
            idType.setSelectedItem(existing.getIdType());
            idNumber.setText(existing.getIdNumber());
            notes.setText(existing.getNotes());
        } else {
            state.setSelectedItem("Bihar");
        }
    }

    @Override
    protected boolean onSave() throws Exception {
        String name = Fields.value(fullName);
        String phoneText = Fields.value(phone);

        if (!ValidationUtils.isRequired(name)) {
            showError("Full name is required.");
            return false;
        }
        if (!ValidationUtils.isPhone(phoneText)) {
            showError("Phone must be exactly 10 digits.");
            return false;
        }
        if (!ValidationUtils.isEmailOrBlank(Fields.value(email))) {
            showError("Email address does not look correct.");
            return false;
        }
        if (!ValidationUtils.isRequired(Fields.value(city))) {
            showError("City is required.");
            return false;
        }
        if (ValidationUtils.isRequired(Fields.value(pin)) && !ValidationUtils.isPin(Fields.value(pin))) {
            showError("PIN code must be 6 digits.");
            return false;
        }

        Owner o = existing == null ? new Owner() : existing;
        o.setFullName(name);
        o.setPhone(phoneText);
        o.setEmail(Fields.value(email));
        o.setAddress(Fields.value(address));
        o.setCity(Fields.value(city));
        o.setState(Fields.value(state));
        o.setPin(Fields.value(pin));
        o.setIdType(Fields.value(idType));
        o.setIdNumber(Fields.value(idNumber));
        o.setNotes(Fields.value(notes));

        if (existing == null) {
            service.create(o, actor);
        } else {
            service.update(o, actor);
        }
        if (onSaved != null) {
            onSaved.run();
        }
        return true;
    }

    static String group(double value) {
        return NumberUtils.formatGrouping(value);
    }
}

package com.pms.ui.dialogs;

import com.pms.model.Tenant;
import com.pms.service.RenterService;
import com.pms.ui.components.Fields;
import com.pms.util.Options;
import com.pms.util.ValidationUtils;

import javax.swing.JTextArea;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/** Add / Edit form for a renter (the screen always says "Renter"). */
public class RenterDialog extends BaseDialog {

    private final RenterService service = new RenterService();
    private final Tenant existing;
    private final String actor;
    private final Runnable onSaved;

    private final JTextField fullName = Fields.text();
    private final JTextField phone = Fields.text();
    private final JTextField email = Fields.text();
    private final JTextField occupation = Fields.text();
    private final JTextField city = Fields.text();
    private final JTextArea address = Fields.area(2, 30);
    private final JComboBox<String> state = Fields.combo(Options.STATES);
    private final JTextField pin = Fields.text();
    private final JComboBox<String> idType = Fields.combo(Options.ID_TYPES);
    private final JTextField idNumber = Fields.text();
    private final JTextField emergencyContact = Fields.text();
    private final JTextField emergencyPhone = Fields.text();
    private final JTextArea notes = Fields.area(3, 30);

    public RenterDialog(java.awt.Window owner, Tenant existing, String actor, Runnable onSaved) {
        super(owner, existing == null ? "Add Renter" : "Edit Renter",
                existing == null ? "Enter the renter details" : existing.getFullName());
        this.existing = existing;
        this.actor = actor;
        this.onSaved = onSaved;
        setSaveText(existing == null ? "Add Renter" : "Save Changes");

        addRow("Full name", fullName, true);
        addRow("Phone (10 digits)", phone, true);
        addRow("Email", email, false);
        addRow("Occupation", occupation, false);
        addRow("City", city, true);
        addWideRow("Address", Fields.areaScroll(address), false);
        addRow("State", state, false);
        addRow("PIN code", pin, false);
        addRow("ID type", idType, false);
        addRow("ID number", idNumber, false);
        addRow("Emergency contact", emergencyContact, false);
        addRow("Emergency phone", emergencyPhone, false);
        addWideRow("Notes", Fields.areaScroll(notes), false);

        if (existing != null) {
            fullName.setText(existing.getFullName());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
            occupation.setText(existing.getOccupation());
            city.setText(existing.getCity());
            address.setText(existing.getAddress());
            state.setSelectedItem(existing.getState());
            pin.setText(existing.getPin());
            idType.setSelectedItem(existing.getIdType());
            idNumber.setText(existing.getIdNumber());
            emergencyContact.setText(existing.getEmergencyContact());
            emergencyPhone.setText(existing.getEmergencyPhone());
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
        if (ValidationUtils.isRequired(Fields.value(emergencyPhone))
                && !ValidationUtils.isPhone(Fields.value(emergencyPhone))) {
            showError("Emergency phone must be exactly 10 digits.");
            return false;
        }

        Tenant t = existing == null ? new Tenant() : existing;
        t.setFullName(name);
        t.setPhone(phoneText);
        t.setEmail(Fields.value(email));
        t.setOccupation(Fields.value(occupation));
        t.setCity(Fields.value(city));
        t.setAddress(Fields.value(address));
        t.setState(Fields.value(state));
        t.setPin(Fields.value(pin));
        t.setIdType(Fields.value(idType));
        t.setIdNumber(Fields.value(idNumber));
        t.setEmergencyContact(Fields.value(emergencyContact));
        t.setEmergencyPhone(Fields.value(emergencyPhone));
        t.setNotes(Fields.value(notes));

        if (existing == null) {
            service.create(t, actor);
        } else {
            service.update(t, actor);
        }
        if (onSaved != null) {
            onSaved.run();
        }
        return true;
    }
}

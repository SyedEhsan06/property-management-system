package com.pms.ui.dialogs;

import com.pms.model.MaintenanceRequest;
import com.pms.model.Property;
import com.pms.service.RepairService;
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

/** Add / Edit form for a repair (maintenance request). */
public class RepairDialog extends BaseDialog {

    private final RepairService service = new RepairService();
    private final MaintenanceRequest existing;
    private final String actor;
    private final Runnable onSaved;

    private final IdCombo property = new IdCombo();
    private final JTextField issue = Fields.text();
    private final JTextArea description = Fields.area(3, 30);
    private final JTextField requestDate = Fields.date();
    private final JComboBox<String> priority = Fields.combo(Options.REPAIR_PRIORITIES);
    private final JComboBox<String> status = Fields.combo(Options.REPAIR_STATUSES);
    private final JTextField assignedStaff = Fields.text();
    private final JTextField estimatedCost = Fields.money();
    private final JTextField actualCost = Fields.money();
    private final JTextField completionDate = Fields.date();
    private final JTextArea notes = Fields.area(3, 30);

    public RepairDialog(java.awt.Window owner, MaintenanceRequest existing, String actor, Runnable onSaved) {
        super(owner, existing == null ? "Add Repair" : "Edit Repair",
                existing == null ? "Report a repair for a property" : "Repair #" + existing.getId());
        this.existing = existing;
        this.actor = actor;
        this.onSaved = onSaved;
        setSaveText(existing == null ? "Add Repair" : "Save Changes");

        try {
            List<Property> properties = Choices.properties(false);
            Choices.fill(property, properties, Property::getId,
                    p -> p.getPropertyCode() + " - " + p.getPropertyName() + " (" + p.getCity() + ")");
        } catch (ServiceException ignored) {
            // handled on save
        }

        addRow("Property", property, true);
        addRow("Issue", issue, true);
        addWideRow("Description", Fields.areaScroll(description), false);
        addRow("Request date", requestDate, true);
        addRow("Priority", priority, true);
        addRow("Status", status, true);
        addRow("Assigned staff", assignedStaff, false);
        addRow("Estimated cost", estimatedCost, false);
        addRow("Actual cost", actualCost, false);
        addRow("Completion date", completionDate, false);
        addWideRow("Notes", Fields.areaScroll(notes), false);

        if (existing != null) {
            property.selectId(existing.getPropertyId());
            issue.setText(existing.getIssue());
            description.setText(existing.getDescription());
            requestDate.setText(DateUtils.toDb(existing.getRequestDate()));
            priority.setSelectedItem(existing.getPriority());
            status.setSelectedItem(existing.getStatus());
            assignedStaff.setText(existing.getAssignedStaff());
            estimatedCost.setText(existing.getEstimatedCost() > 0
                    ? NumberUtils.formatGrouping(existing.getEstimatedCost()) : "");
            actualCost.setText(existing.getActualCost() > 0
                    ? NumberUtils.formatGrouping(existing.getActualCost()) : "");
            completionDate.setText(DateUtils.toDb(existing.getCompletionDate()));
            notes.setText(existing.getNotes());
        } else {
            requestDate.setText(DateUtils.toDb(LocalDate.now()));
            priority.setSelectedItem("Medium");
            status.setSelectedItem(MaintenanceRequest.STATUS_OPEN);
        }
    }

    @Override
    protected boolean onSave() throws Exception {
        if (property.selectedId() <= 0) {
            showError("Please choose a property.");
            return false;
        }
        if (!ValidationUtils.isRequired(Fields.value(issue))) {
            showError("Issue is required. Tell us what needs fixing.");
            return false;
        }
        LocalDate requested = DateUtils.parseFlexible(Fields.value(requestDate));
        if (requested == null) {
            showError("Request date is required (YYYY-MM-DD).");
            return false;
        }
        double estimated = parse(Fields.value(estimatedCost), "Estimated cost");
        double actual = parse(Fields.value(actualCost), "Actual cost");
        LocalDate completed = null;
        if (ValidationUtils.isRequired(Fields.value(completionDate))) {
            completed = DateUtils.parseFlexible(Fields.value(completionDate));
            if (completed == null) {
                showError("Completion date must be a real date (YYYY-MM-DD).");
                return false;
            }
            if (completed.isBefore(requested)) {
                showError("Completion date cannot be before the request date.");
                return false;
            }
        }

        MaintenanceRequest m = existing == null ? new MaintenanceRequest() : existing;
        m.setPropertyId(property.selectedId());
        m.setIssue(Fields.value(issue));
        m.setDescription(Fields.value(description));
        m.setRequestDate(requested);
        m.setPriority(Fields.value(priority));
        m.setStatus(Fields.value(status));
        m.setAssignedStaff(Fields.value(assignedStaff));
        m.setEstimatedCost(estimated);
        m.setActualCost(actual);
        m.setCompletionDate(completed);
        m.setNotes(Fields.value(notes));

        if (existing == null) {
            service.create(m, actor);
        } else {
            service.update(m, actor);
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
            throw new ServiceException(field + " must be a number, for example 5000.");
        }
        if (v < 0) {
            throw new ServiceException(field + " cannot be negative.");
        }
        return v;
    }
}

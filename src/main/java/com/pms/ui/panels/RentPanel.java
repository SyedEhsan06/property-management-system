package com.pms.ui.panels;

import com.pms.model.Rental;
import com.pms.service.RentalService;
import com.pms.service.ServiceException;
import com.pms.table.RentTableModel;
import com.pms.ui.components.StyledButton;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.Dialogs;
import com.pms.ui.dialogs.RentDialog;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;
import com.pms.util.Options;
import com.pms.util.ValidationUtils;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.util.List;

/**
 * Rent agreements. The "Change Status" action is how an active rent is ended;
 * the service then returns the property to Available.
 */
public class RentPanel extends CrudPanel {

    private final RentalService service = new RentalService();
    private final RentTableModel rentModel = new RentTableModel();

    private final JComboBox<String> statusFilter;

    public RentPanel(String actor) {
        super(actor, "Rent", "Rent agreements between the office and renters",
                "Search rent...",
                "No rent agreements found",
                "Add a rent agreement, or change the search and status filter.",
                "Add Rent");

        bindModel(rentModel, "Monthly Rent");
        setColumnWidths(64, 138, 98, 100, 100, 100, 68, 114);

        statusFilter = addFilterCombo(Options.withAll(Options.RENT_STATUSES), this::reload);
        addToolbarAction(StyledButton.secondary("Change Status"), e -> runQuiet(this::changeStatus));
    }

    @Override
    protected void reload() {
        try {
            List<Rental> rows = service.search(query(), filterValue(statusFilter));
            rentModel.setRows(rows);
            tablePane.showRows(!rows.isEmpty());
            setCount(rows.size(), "rent agreement");
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("Rent records could not be loaded.", e);
        }
    }

    private Rental selected() {
        return rentModel.getRowAt(selectedModelRow());
    }

    private void changeStatus() throws Exception {
        Rental rent = selected();
        if (rent == null) {
            info("Change Status", "Select a rent agreement first.");
            return;
        }
        Object chosen = javax.swing.JOptionPane.showInputDialog(this,
                "New status for rent #" + rent.getId() + "\n"
                        + rent.getPropertyName() + " - " + rent.getTenantName(),
                "Change Status", javax.swing.JOptionPane.QUESTION_MESSAGE,
                null, Options.RENT_STATUSES,
                ValidationUtils.valueOr(rent.getStatus(), Rental.STATUS_ACTIVE));
        if (chosen == null) {
            return;
        }
        service.changeStatus(rent.getId(), chosen.toString(), actor);
        reload();
        info("Status updated", "Rent #" + rent.getId() + " is now \"" + chosen + "\".");
    }

    /** Runs an action and reports failures with a friendly message. */
    private void runQuiet(Action action) {
        try {
            action.run();
        } catch (ServiceException e) {
            Dialogs.error(this, "Not allowed", e.getMessage());
        } catch (Exception e) {
            showFailure("That action could not be completed.", e);
        }
    }

    @Override
    protected void viewSelected() throws Exception {
        Rental r = selected();
        if (r == null) {
            return;
        }
        new DetailsDialog(SwingUtilities.getWindowAncestor(this),
                r.getPropertyName(), "Rent agreement #" + r.getId(),
                new String[][]{
                        DetailsDialog.row("Status", r.getStatus()),
                        DetailsDialog.row("Property", r.getPropertyCode() + " - " + r.getPropertyName()),
                        DetailsDialog.row("City", r.getPropertyCity()),
                        DetailsDialog.row("Renter", r.getTenantName()),
                        DetailsDialog.row("Renter phone", r.getTenantPhone()),
                        DetailsDialog.row("Start date", DateUtils.toDisplay(r.getStartDate())),
                        DetailsDialog.row("End date", DateUtils.toDisplay(r.getEndDate())),
                        DetailsDialog.row("Monthly rent", NumberUtils.formatRupees(r.getMonthlyRent())),
                        DetailsDialog.row("Security deposit", NumberUtils.formatRupees(r.getSecurityDeposit())),
                        DetailsDialog.row("Rent due day", "Day " + r.getRentDueDay() + " of every month"),
                        DetailsDialog.row("Added on", DateUtils.toDisplay(r.getCreatedDate())),
                        DetailsDialog.row("Notes", r.getNotes())
                }).setVisible(true);
    }

    @Override
    protected void editSelected() throws Exception {
        Rental r = selected();
        if (r == null) {
            return;
        }
        new RentDialog(SwingUtilities.getWindowAncestor(this), service.findById(r.getId()),
                actor, this::reload).setVisible(true);
    }

    @Override
    protected void deleteSelected() throws Exception {
        Rental r = selected();
        if (r == null) {
            return;
        }
        if (!confirm("Delete Rent Agreement",
                "Delete rent #" + r.getId() + " for \"" + r.getPropertyName() + "\"?\n"
                        + "Active rents must be ended first.")) {
            return;
        }
        service.delete(r.getId(), actor);
        reload();
        info("Rent removed", "The rent record was deleted.");
    }

    @Override
    protected void addSelected() throws Exception {
        new RentDialog(SwingUtilities.getWindowAncestor(this), null, actor, this::reload)
                .setVisible(true);
    }
}

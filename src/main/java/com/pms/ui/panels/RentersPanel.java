package com.pms.ui.panels;

import com.pms.model.Tenant;
import com.pms.service.RenterService;
import com.pms.service.ServiceException;
import com.pms.table.RenterTableModel;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.RenterDialog;
import com.pms.util.DateUtils;
import com.pms.util.ValidationUtils;

import javax.swing.SwingUtilities;
import java.util.List;

/** Renters: search, view, edit, add and delete (kept when they have rent history). */
public class RentersPanel extends CrudPanel {

    private final RenterService service = new RenterService();
    private final RenterTableModel renterModel = new RenterTableModel();

    public RentersPanel(String actor) {
        super(actor, "Renters", "People renting the properties",
                "Search renter...",
                "No renters found",
                "Add a renter, or change the search box.",
                "Add Renter");

        bindModel(renterModel, "Added On");
        setColumnWidths(144, 104, 160, 92, 88, 104, 96);
    }

    @Override
    protected void reload() {
        try {
            List<Tenant> rows = service.search(query());
            renterModel.setRows(rows);
            tablePane.showRows(!rows.isEmpty());
            setCount(rows.size(), "renter");
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("Renters could not be loaded.", e);
        }
    }

    private Tenant selected() {
        return renterModel.getRowAt(selectedModelRow());
    }

    @Override
    protected void viewSelected() throws Exception {
        Tenant t = selected();
        if (t == null) {
            return;
        }
        new DetailsDialog(SwingUtilities.getWindowAncestor(this),
                t.getFullName(), "Renter",
                new String[][]{
                        DetailsDialog.row("Full name", t.getFullName()),
                        DetailsDialog.row("Phone", t.getPhone()),
                        DetailsDialog.row("Email", t.getEmail()),
                        DetailsDialog.row("Occupation", t.getOccupation()),
                        DetailsDialog.row("Address", t.getAddress()),
                        DetailsDialog.row("City", t.getCity()),
                        DetailsDialog.row("State", t.getState()),
                        DetailsDialog.row("PIN code", t.getPin()),
                        DetailsDialog.row("ID type", t.getIdType()),
                        DetailsDialog.row("ID number", t.getIdNumber()),
                        DetailsDialog.row("Emergency contact", t.getEmergencyContact()),
                        DetailsDialog.row("Emergency phone", t.getEmergencyPhone()),
                        DetailsDialog.row("Added on", DateUtils.toDisplay(t.getCreatedDate())),
                        DetailsDialog.row("Notes", t.getNotes())
                }).setVisible(true);
    }

    @Override
    protected void editSelected() throws Exception {
        Tenant t = selected();
        if (t == null) {
            return;
        }
        new RenterDialog(SwingUtilities.getWindowAncestor(this), service.findById(t.getId()),
                actor, this::reload).setVisible(true);
    }

    @Override
    protected void deleteSelected() throws Exception {
        Tenant t = selected();
        if (t == null) {
            return;
        }
        String name = ValidationUtils.valueOr(t.getFullName(), "this renter");
        if (!confirm("Delete Renter",
                "Delete \"" + name + "\"?\nRenters with rent history are kept for the records.")) {
            return;
        }
        service.delete(t.getId(), actor);
        reload();
        info("Renter removed", "\"" + name + "\" was deleted.");
    }

    @Override
    protected void addSelected() throws Exception {
        new RenterDialog(SwingUtilities.getWindowAncestor(this), null, actor, this::reload)
                .setVisible(true);
    }
}

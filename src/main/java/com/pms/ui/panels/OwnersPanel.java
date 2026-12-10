package com.pms.ui.panels;

import com.pms.model.Owner;
import com.pms.service.OwnerService;
import com.pms.table.OwnerTableModel;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.OwnerDialog;
import com.pms.util.DateUtils;
import com.pms.util.ValidationUtils;

import javax.swing.SwingUtilities;

/** Owners: search, view, edit, add and delete (protected when they own property). */
public class OwnersPanel extends CrudPanel {

    private final OwnerService service = new OwnerService();
    private final OwnerTableModel ownerModel = new OwnerTableModel();

    public OwnersPanel(String actor) {
        super(actor, "Owners", "People who own the properties",
                "Search owner...",
                "No owners found",
                "Add an owner, or change the search box.",
                "Add Owner");

        bindModel(ownerModel, "Properties");
        setColumnWidths(144, 104, 160, 92, 104, 110, 74);
    }

    @Override
    protected void reload() {
        try {
            java.util.List<Owner> rows = service.search(query());
            ownerModel.setRows(rows);
            tablePane.showRows(!rows.isEmpty());
            setCount(rows.size(), "owner");
        } catch (com.pms.service.ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("Owners could not be loaded.", e);
        }
    }

    private Owner selected() {
        return ownerModel.getRowAt(selectedModelRow());
    }

    @Override
    protected void viewSelected() throws Exception {
        Owner o = selected();
        if (o == null) {
            return;
        }
        new DetailsDialog(SwingUtilities.getWindowAncestor(this),
                o.getFullName(), "Owner",
                new String[][]{
                        DetailsDialog.row("Full name", o.getFullName()),
                        DetailsDialog.row("Phone", o.getPhone()),
                        DetailsDialog.row("Email", o.getEmail()),
                        DetailsDialog.row("Address", o.getAddress()),
                        DetailsDialog.row("City", o.getCity()),
                        DetailsDialog.row("State", o.getState()),
                        DetailsDialog.row("PIN code", o.getPin()),
                        DetailsDialog.row("ID type", o.getIdType()),
                        DetailsDialog.row("ID number", o.getIdNumber()),
                        DetailsDialog.row("Properties owned", String.valueOf(o.getPropertyCount())),
                        DetailsDialog.row("Added on", DateUtils.toDisplay(o.getCreatedDate())),
                        DetailsDialog.row("Notes", o.getNotes())
                }).setVisible(true);
    }

    @Override
    protected void editSelected() throws Exception {
        Owner o = selected();
        if (o == null) {
            return;
        }
        new OwnerDialog(SwingUtilities.getWindowAncestor(this), service.findById(o.getId()),
                actor, this::reload).setVisible(true);
    }

    @Override
    protected void deleteSelected() throws Exception {
        Owner o = selected();
        if (o == null) {
            return;
        }
        String name = ValidationUtils.valueOr(o.getFullName(), "this owner");
        if (!confirm("Delete Owner",
                "Delete \"" + name + "\"?\nOnly owners without properties can be removed.")) {
            return;
        }
        service.delete(o.getId(), actor);
        reload();
        info("Owner removed", "\"" + name + "\" was deleted.");
    }

    @Override
    protected void addSelected() throws Exception {
        new OwnerDialog(SwingUtilities.getWindowAncestor(this), null, actor, this::reload)
                .setVisible(true);
    }
}

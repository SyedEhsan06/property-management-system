package com.pms.ui.panels;

import com.pms.model.MaintenanceRequest;
import com.pms.service.RepairService;
import com.pms.service.ServiceException;
import com.pms.table.RepairTableModel;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.RepairDialog;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;
import com.pms.util.Options;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.util.List;

/** Repairs: report, assign, track and close maintenance work. */
public class RepairsPanel extends CrudPanel {

    private final RepairService service = new RepairService();
    private final RepairTableModel repairModel = new RepairTableModel();

    private final JComboBox<String> statusFilter;
    private final JComboBox<String> priorityFilter;

    public RepairsPanel(String actor) {
        super(actor, "Repairs", "Maintenance work reported for the properties",
                "Search repair...",
                "No repairs found",
                "Report a repair, or change the search and filters.",
                "Add Repair");

        bindModel(repairModel, "Est.", "Act.");
        setColumnWidths(70, 122, 128, 92, 104, 86, 82, 104);

        statusFilter = addFilterCombo(Options.withAll(Options.REPAIR_STATUSES), this::reload);
        priorityFilter = addFilterCombo(Options.withAll(Options.REPAIR_PRIORITIES), this::reload);
    }

    @Override
    protected void reload() {
        try {
            List<MaintenanceRequest> rows = service.search(query(),
                    filterValue(statusFilter), filterValue(priorityFilter));
            repairModel.setRows(rows);
            tablePane.showRows(!rows.isEmpty());
            setCount(rows.size(), "repair");
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("Repairs could not be loaded.", e);
        }
    }

    private MaintenanceRequest selected() {
        return repairModel.getRowAt(selectedModelRow());
    }

    @Override
    protected void viewSelected() throws Exception {
        MaintenanceRequest m = selected();
        if (m == null) {
            return;
        }
        new DetailsDialog(SwingUtilities.getWindowAncestor(this),
                m.getIssue(), "Repair #" + m.getId() + " - " + m.getStatus(),
                new String[][]{
                        DetailsDialog.row("Property", m.getPropertyCode() + " - " + m.getPropertyName()),
                        DetailsDialog.row("City", m.getPropertyCity()),
                        DetailsDialog.row("Reported by", m.getRenterName()),
                        DetailsDialog.row("Issue", m.getIssue()),
                        DetailsDialog.row("Description", m.getDescription()),
                        DetailsDialog.row("Priority", m.getPriority()),
                        DetailsDialog.row("Status", m.getStatus()),
                        DetailsDialog.row("Assigned staff", m.getAssignedStaff()),
                        DetailsDialog.row("Requested on", DateUtils.toDisplay(m.getRequestDate())),
                        DetailsDialog.row("Estimated cost", NumberUtils.formatRupees(m.getEstimatedCost())),
                        DetailsDialog.row("Actual cost", NumberUtils.formatRupees(m.getActualCost())),
                        DetailsDialog.row("Completed on", DateUtils.toDisplay(m.getCompletionDate())),
                        DetailsDialog.row("Notes", m.getNotes())
                }).setVisible(true);
    }

    @Override
    protected void editSelected() throws Exception {
        MaintenanceRequest m = selected();
        if (m == null) {
            return;
        }
        new RepairDialog(SwingUtilities.getWindowAncestor(this), service.findById(m.getId()),
                actor, this::reload).setVisible(true);
    }

    @Override
    protected void deleteSelected() throws Exception {
        MaintenanceRequest m = selected();
        if (m == null) {
            return;
        }
        if (!confirm("Delete Repair", "Delete repair #" + m.getId() + " for \"" + m.getPropertyName() + "\"?")) {
            return;
        }
        service.delete(m.getId(), actor);
        reload();
        info("Repair deleted", "The repair record was removed.");
    }

    @Override
    protected void addSelected() throws Exception {
        new RepairDialog(SwingUtilities.getWindowAncestor(this), null, actor, this::reload)
                .setVisible(true);
    }
}

package com.pms.ui.panels;

import com.pms.model.Property;
import com.pms.service.PropertyService;
import com.pms.service.ServiceException;
import com.pms.table.PropertyTableModel;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.PropertyDialog;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;
import com.pms.util.Options;
import com.pms.util.ValidationUtils;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.util.List;

/** Properties: search, filter, sort, view, edit, add and delete. */
public class PropertiesPanel extends CrudPanel {

    private final PropertyService service = new PropertyService();
    private final PropertyTableModel propertyModel = new PropertyTableModel();

    private final JComboBox<String> statusFilter;
    private final JComboBox<String> typeFilter;
    private final JComboBox<String> sortFilter;

    private static final String[] SORTS = {
            "Newest", "Name A-Z", "Rent high", "Value high", "City", "Oldest"
    };

    public PropertiesPanel(String actor) {
        super(actor, "Properties", "Every property handled by the office",
                "Search property...",
                "No properties found",
                "Add a property, or change the search and filters.",
                "Add Property");

        bindModel(propertyModel, "Rent", "Value");
        setColumnWidths(66, 130, 82, 110, 78, 92, 112, 116);

        statusFilter = addFilterCombo(Options.withAll(Options.PROPERTY_STATUSES), this::reload);
        typeFilter = addFilterCombo(Options.withAll(Options.PROPERTY_TYPES), this::reload);
        sortFilter = addFilterCombo(SORTS, this::reload);
    }

    private String sortKey() {
        return switch (sortFilter.getSelectedIndex()) {
            case 1 -> "name";
            case 2 -> "rent";
            case 3 -> "value";
            case 4 -> "city";
            case 5 -> "oldest";
            default -> "newest";
        };
    }

    @Override
    protected void reload() {
        try {
            List<Property> rows = service.search(query(),
                    filterValue(statusFilter), filterValue(typeFilter), null, sortKey());
            propertyModel.setRows(rows);
            tablePane.showRows(!rows.isEmpty());
            setCount(rows.size(), "property");
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("Properties could not be loaded.", e);
        }
    }

    private Property selected() {
        return propertyModel.getRowAt(selectedModelRow());
    }

    @Override
    protected void viewSelected() throws Exception {
        Property p = selected();
        if (p == null) {
            return;
        }
        new DetailsDialog(SwingUtilities.getWindowAncestor(this),
                p.getPropertyName(), p.getPropertyCode() + " - " + p.getPropertyType(),
                new String[][]{
                        DetailsDialog.row("Property code", p.getPropertyCode()),
                        DetailsDialog.row("Status", p.getStatus()),
                        DetailsDialog.row("Owner", p.getOwnerName()),
                        DetailsDialog.row("Type", p.getPropertyType()),
                        DetailsDialog.row("Address", p.getAddress()),
                        DetailsDialog.row("City", p.getCity()),
                        DetailsDialog.row("State", p.getState()),
                        DetailsDialog.row("PIN code", p.getPinCode()),
                        DetailsDialog.row("Area (sq.ft)", p.getArea() > 0
                                ? NumberUtils.formatGrouping(p.getArea()) : ""),
                        DetailsDialog.row("Bedrooms", p.getBedrooms() > 0 ? String.valueOf(p.getBedrooms()) : ""),
                        DetailsDialog.row("Bathrooms", p.getBathrooms() > 0 ? String.valueOf(p.getBathrooms()) : ""),
                        DetailsDialog.row("Floor", p.getFloor()),
                        DetailsDialog.row("Furnished", p.getFurnishedStatus()),
                        DetailsDialog.row("Monthly rent", NumberUtils.formatRupees(p.getMonthlyRent())),
                        DetailsDialog.row("Security deposit", NumberUtils.formatRupees(p.getSecurityDeposit())),
                        DetailsDialog.row("Property value", NumberUtils.formatRupees(p.getPropertyValue())),
                        DetailsDialog.row("Added on", DateUtils.toDisplay(p.getCreatedDate())),
                        DetailsDialog.row("Last updated", DateUtils.toDisplay(p.getUpdatedDate())),
                        DetailsDialog.row("Description", p.getDescription())
                }).setVisible(true);
    }

    @Override
    protected void editSelected() throws Exception {
        Property p = selected();
        if (p == null) {
            return;
        }
        new PropertyDialog(SwingUtilities.getWindowAncestor(this), service.findById(p.getId()),
                actor, this::reload).setVisible(true);
    }

    @Override
    protected void deleteSelected() throws Exception {
        Property p = selected();
        if (p == null) {
            return;
        }
        String name = ValidationUtils.valueOr(p.getPropertyName(), p.getPropertyCode());
        if (!confirm("Delete Property", "Delete \"" + name + "\"?\nThis cannot be undone.")) {
            return;
        }
        service.delete(p.getId(), actor);
        reload();
    }

    @Override
    protected void addSelected() throws Exception {
        new PropertyDialog(SwingUtilities.getWindowAncestor(this), null, actor, this::reload)
                .setVisible(true);
    }
}

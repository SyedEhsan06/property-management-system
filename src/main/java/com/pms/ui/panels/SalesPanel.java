package com.pms.ui.panels;

import com.pms.model.Sale;
import com.pms.service.SaleService;
import com.pms.service.ServiceException;
import com.pms.table.SaleTableModel;
import com.pms.ui.dialogs.DetailsDialog;
import com.pms.ui.dialogs.SaleDialog;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.util.List;

/**
 * Sales of property. A sale marks the property as Sold and, when the property
 * is rented, ends that rent inside the same transaction.
 */
public class SalesPanel extends CrudPanel {

    private final SaleService service = new SaleService();
    private final SaleTableModel saleModel = new SaleTableModel();

    private final JComboBox<String> rangeFilter;

    public SalesPanel(String actor) {
        super(actor, "Sales", "Properties sold by the office",
                "Search sale...",
                "No sales found",
                "Record a sale, or change the search and the period.",
                "Record Sale");

        bindModel(saleModel, "Sale Price");
        setColumnWidths(74, 100, 164, 126, 106, 112, 104);

        rangeFilter = addFilterCombo(DateRanges.OPTIONS, this::reload);
    }

    @Override
    protected void reload() {
        try {
            String[] range = DateRanges.bounds(rangeFilter.getSelectedIndex());
            List<Sale> rows = service.search(query(), range[0], range[1]);
            saleModel.setRows(rows);
            tablePane.showRows(!rows.isEmpty());
            setCount(rows.size(), "sale");
        } catch (ServiceException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            showFailure("Sales could not be loaded.", e);
        }
    }

    private Sale selected() {
        return saleModel.getRowAt(selectedModelRow());
    }

    @Override
    protected void viewSelected() throws Exception {
        Sale s = selected();
        if (s == null) {
            return;
        }
        new DetailsDialog(SwingUtilities.getWindowAncestor(this),
                s.getPropertyName(), "Sale #" + s.getId(),
                new String[][]{
                        DetailsDialog.row("Property", s.getPropertyCode() + " - " + s.getPropertyName()),
                        DetailsDialog.row("City", s.getPropertyCity()),
                        DetailsDialog.row("Buyer", s.getBuyerName()),
                        DetailsDialog.row("Buyer phone", s.getBuyerPhone()),
                        DetailsDialog.row("Buyer email", s.getBuyerEmail()),
                        DetailsDialog.row("Sale price", NumberUtils.formatRupees(s.getSalePrice())),
                        DetailsDialog.row("Sale date", DateUtils.toDisplay(s.getSaleDate())),
                        DetailsDialog.row("Payment status", s.getPaymentStatus()),
                        DetailsDialog.row("Handled by", s.getStaffName()),
                        DetailsDialog.row("Notes", s.getNotes()),
                        DetailsDialog.row("Recorded on", DateUtils.toDisplay(s.getCreatedDate()))
                }).setVisible(true);
    }

    @Override
    protected void editSelected() throws Exception {
        Sale s = selected();
        if (s == null) {
            return;
        }
        new SaleDialog(SwingUtilities.getWindowAncestor(this), service.findById(s.getId()),
                actor, this::reload).setVisible(true);
    }

    @Override
    protected void deleteSelected() throws Exception {
        Sale s = selected();
        if (s == null) {
            return;
        }
        if (!confirm("Delete Sale",
                "Delete the sale of \"" + s.getPropertyName() + "\"?\nThe property returns to the market.")) {
            return;
        }
        service.delete(s.getId(), actor);
        reload();
        info("Sale deleted", "The sale was removed and the property is available again.");
    }

    @Override
    protected void addSelected() throws Exception {
        new SaleDialog(SwingUtilities.getWindowAncestor(this), null, actor, this::reload)
                .setVisible(true);
    }
}

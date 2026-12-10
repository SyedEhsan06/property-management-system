package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.PropertyDAO;
import com.pms.dao.RentalDAO;
import com.pms.dao.SaleDAO;
import com.pms.database.DatabaseConnection;
import com.pms.model.Property;
import com.pms.model.Rental;
import com.pms.model.Sale;
import com.pms.util.NumberUtils;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Property sales.
 *
 * Rules:
 *  - A completed sale sets the property to Sold.
 *  - A sold property can never be rented.
 *  - A property with an active rent can only be sold when that rent is
 *    ended as part of the same sale transaction.
 */
public class SaleService {

    private final SaleDAO sales = new SaleDAO();
    private final PropertyDAO properties = new PropertyDAO();
    private final RentalDAO rents = new RentalDAO();
    private final ActivityDAO activities = new ActivityDAO();

    /**
     * @param endActiveRent when true, the active rent is terminated in the same
     *                      transaction as the sale
     */
    public Sale create(Sale sale, boolean endActiveRent, String actor) throws ServiceException {
        validate(sale);
        try {
            return DatabaseConnection.inTransaction(conn -> {
                Property property = properties.findById(sale.getPropertyId())
                        .orElseThrow(() -> new ServiceException("The selected property no longer exists."));
                if (Property.STATUS_SOLD.equalsIgnoreCase(property.getStatus())) {
                    throw new ServiceException("\"" + property.getPropertyName() + "\" is already sold.");
                }

                Rental activeRent = null;
                if (rents.hasActiveRent(conn, sale.getPropertyId())) {
                    if (!endActiveRent) {
                        throw new ServiceException("\"" + property.getPropertyName()
                                + "\" has an active rent. End that rent first, or tick "
                                + "\"End the active rent\" in the sale form.");
                    }
                    activeRent = rents.findActiveByProperty(sale.getPropertyId()).orElse(null);
                    if (activeRent != null) {
                        activeRent.setStatus(Rental.STATUS_TERMINATED);
                        rents.update(conn, activeRent);
                        activities.insert(conn, entry(actor, "UPDATE", "RENT", activeRent.getId(),
                                "Rent agreement terminated for sale: " + property.getPropertyCode()));
                    }
                }

                sale.setCreatedDate(LocalDate.now());
                sales.create(conn, sale);
                properties.updateStatus(conn, sale.getPropertyId(), Property.STATUS_SOLD);
                activities.insert(conn, entry(actor, "CREATE", "SALE", sale.getId(),
                        "Property sold: " + property.getPropertyName() + " for "
                                + NumberUtils.formatRupees(sale.getSalePrice())));
                return sale;
            });
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("Unable to save this sale. Please check the entered information.", e);
        }
    }

    public void update(Sale sale, String actor) throws ServiceException {
        validate(sale);
        try {
            if (sales.findById(sale.getId()).isEmpty()) {
                throw new ServiceException("This sale no longer exists.");
            }
            sales.update(sale);
            activities.log(actor, "UPDATE", "SALE", sale.getId(),
                    "Sale updated: " + sale.getBuyerName());
        } catch (SQLException e) {
            throw new ServiceException("Unable to update this sale.", e);
        }
    }

    /** Removing a sale puts the property back on the market. */
    public void delete(int saleId, String actor) throws ServiceException {
        try {
            DatabaseConnection.inTransaction(conn -> {
                Sale sale = sales.findById(saleId)
                        .orElseThrow(() -> new ServiceException("This sale no longer exists."));
                if (!sales.delete(saleId)) {
                    throw new ServiceException("This sale no longer exists.");
                }
                if (!sales.existsForProperty(conn, sale.getPropertyId())) {
                    String status = rents.hasActiveRent(conn, sale.getPropertyId())
                            ? Property.STATUS_RENTED : Property.STATUS_AVAILABLE;
                    properties.updateStatus(conn, sale.getPropertyId(), status);
                }
                activities.insert(conn, entry(actor, "DELETE", "SALE", saleId,
                        "Sale removed: " + sale.getPropertyName()));
                return null;
            });
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("Unable to delete this sale.", e);
        }
    }

    public List<Sale> search(String keyword, String from, String to) throws ServiceException {
        try {
            return sales.search(keyword, from, to);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load sales.", e);
        }
    }

    public Sale findById(int id) throws ServiceException {
        try {
            return sales.findById(id)
                    .orElseThrow(() -> new ServiceException("This sale no longer exists."));
        } catch (SQLException e) {
            throw new ServiceException("Unable to load this sale.", e);
        }
    }

    static void validate(Sale s) throws ServiceException {
        if (s == null) {
            throw new ServiceException("No sale information was entered.");
        }
        if (s.getPropertyId() <= 0) {
            throw new ServiceException("Please choose a property.");
        }
        if (!ValidationUtils.isRequired(s.getBuyerName())) {
            throw new ServiceException("Buyer name is required.");
        }
        if (!ValidationUtils.isPhone(s.getBuyerPhone())) {
            throw new ServiceException("Buyer phone must be exactly 10 digits.");
        }
        if (!ValidationUtils.isEmailOrBlank(s.getBuyerEmail())) {
            throw new ServiceException("Buyer email does not look correct.");
        }
        if (Double.isNaN(s.getSalePrice()) || s.getSalePrice() <= 0) {
            throw new ServiceException("Sale price must be greater than zero.");
        }
        if (s.getSaleDate() == null) {
            throw new ServiceException("Sale date is required.");
        }
        if (!ValidationUtils.isRequired(s.getStaffName())) {
            throw new ServiceException("Staff name is required.");
        }
        if (!ValidationUtils.isRequired(s.getPaymentStatus())) {
            throw new ServiceException("Please choose a payment status.");
        }
    }

    private com.pms.model.Activity entry(String actor, String action, String type, Integer id, String message) {
        com.pms.model.Activity a = new com.pms.model.Activity();
        a.setActor(actor);
        a.setAction(action);
        a.setEntityType(type);
        a.setEntityId(id);
        a.setMessage(message);
        return a;
    }
}

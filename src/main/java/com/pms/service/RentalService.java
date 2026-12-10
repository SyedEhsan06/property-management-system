package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.PropertyDAO;
import com.pms.dao.RentalDAO;
import com.pms.database.DatabaseConnection;
import com.pms.model.Property;
import com.pms.model.Rental;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Rent agreements.
 *
 * Rules enforced here:
 *  1. A sold property cannot be rented.
 *  2. A property can never have two active rents.
 *  3. Creating an active rent sets the property to Rented.
 *  4. Ending an active rent can set the property back to Available.
 *  5. Rent history is always kept.
 *
 * Every multi-step change runs inside one database transaction.
 */
public class RentalService {

    private final RentalDAO rents = new RentalDAO();
    private final PropertyDAO properties = new PropertyDAO();
    private final ActivityDAO activities = new ActivityDAO();

    /** Creates a rent agreement. Active rents also move the property to Rented. */
    public Rental create(Rental rental, String actor) throws ServiceException {
        validate(rental);
        try {
            return DatabaseConnection.inTransaction(conn -> {
                Property property = properties.findById(rental.getPropertyId())
                        .orElseThrow(() -> new ServiceException("The selected property no longer exists."));
                if (Property.STATUS_SOLD.equalsIgnoreCase(property.getStatus())) {
                    throw new ServiceException("\"" + property.getPropertyName()
                            + "\" is sold and cannot be rented.");
                }
                if (Rental.STATUS_ACTIVE.equalsIgnoreCase(rental.getStatus())
                        && rents.hasActiveRent(conn, rental.getPropertyId())) {
                    throw new ServiceException("\"" + property.getPropertyName()
                            + "\" already has an active rent. End it first.");
                }

                rental.setCreatedDate(LocalDate.now());
                rents.create(conn, rental);

                if (Rental.STATUS_ACTIVE.equalsIgnoreCase(rental.getStatus())) {
                    properties.updateStatus(conn, rental.getPropertyId(), Property.STATUS_RENTED);
                }
                activities.insert(conn, entry(actor, "CREATE", "RENT", rental.getId(),
                        "Rent agreement created: " + property.getPropertyCode() + " - "
                                + property.getPropertyName()));
                return rental;
            });
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("Unable to save this rent agreement. Please check the entered information.", e);
        }
    }

    /** Updates an existing rent agreement (keeps the property status correct). */
    public void update(Rental rental, String actor) throws ServiceException {
        validate(rental);
        try {
            DatabaseConnection.inTransaction(conn -> {
                Rental existing = rents.findById(rental.getId())
                        .orElseThrow(() -> new ServiceException("This rent record no longer exists."));
                Property property = properties.findById(rental.getPropertyId())
                        .orElseThrow(() -> new ServiceException("The selected property no longer exists."));

                boolean becomingActive = Rental.STATUS_ACTIVE.equalsIgnoreCase(rental.getStatus());
                if (becomingActive && !Rental.STATUS_ACTIVE.equalsIgnoreCase(existing.getStatus())
                        && Property.STATUS_SOLD.equalsIgnoreCase(property.getStatus())) {
                    throw new ServiceException("\"" + property.getPropertyName()
                            + "\" is sold and cannot be rented.");
                }
                if (becomingActive && !Rental.STATUS_ACTIVE.equalsIgnoreCase(existing.getStatus())
                        && rents.hasActiveRent(conn, rental.getPropertyId())) {
                    throw new ServiceException("\"" + property.getPropertyName()
                            + "\" already has an active rent.");
                }

                rents.update(conn, rental);
                refreshPropertyStatus(conn, rental.getPropertyId());
                activities.insert(conn, entry(actor, "UPDATE", "RENT", rental.getId(),
                        "Rent agreement updated: " + property.getPropertyCode()));
                return null;
            });
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("Unable to update this rent agreement.", e);
        }
    }

    /**
     * Ends an active rent (Expired / Terminated / Cancelled status).
     * When no active rent is left, the property goes back to Available.
     */
    public void changeStatus(int rentId, String newStatus, String actor) throws ServiceException {
        if (!ValidationUtils.isRequired(newStatus)) {
            throw new ServiceException("Please choose a status.");
        }
        try {
            DatabaseConnection.inTransaction(conn -> {
                Rental rent = rents.findById(rentId)
                        .orElseThrow(() -> new ServiceException("This rent record no longer exists."));
                rent.setStatus(newStatus);
                rents.update(conn, rent);
                refreshPropertyStatus(conn, rent.getPropertyId());
                activities.insert(conn, entry(actor, "UPDATE", "RENT", rentId,
                        "Rent agreement marked as " + newStatus + ": "
                                + rent.getPropertyCode() + " - " + rent.getPropertyName()));
                return null;
            });
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("Unable to change the rent status.", e);
        }
    }

    /** Keeps the property status in line with its rent agreements. */
    private void refreshPropertyStatus(java.sql.Connection conn, int propertyId) throws SQLException {
        Property property = properties.findById(propertyId).orElse(null);
        if (property == null) {
            return;
        }
        boolean hasActive = rents.hasActiveRent(conn, propertyId);
        if (hasActive) {
            if (!Property.STATUS_SOLD.equalsIgnoreCase(property.getStatus())) {
                properties.updateStatus(conn, propertyId, Property.STATUS_RENTED);
            }
        } else if (Property.STATUS_RENTED.equalsIgnoreCase(property.getStatus())) {
            properties.updateStatus(conn, propertyId, Property.STATUS_AVAILABLE);
        }
    }

    public void delete(int rentId, String actor) throws ServiceException {
        try {
            DatabaseConnection.inTransaction(conn -> {
                Rental rent = rents.findById(rentId)
                        .orElseThrow(() -> new ServiceException("This rent record no longer exists."));
                if (Rental.STATUS_ACTIVE.equalsIgnoreCase(rent.getStatus())) {
                    throw new ServiceException("End the active rent before deleting it.");
                }
                if (!rents.delete(rentId)) {
                    throw new ServiceException("This rent record no longer exists.");
                }
                activities.insert(conn, entry(actor, "DELETE", "RENT", rentId,
                        "Rent record deleted: " + rent.getPropertyCode()));
                return null;
            });
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("Unable to delete this rent record.", e);
        }
    }

    public List<Rental> search(String keyword, String status) throws ServiceException {
        try {
            return rents.search(keyword, status);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load rent records.", e);
        }
    }

    public Rental findById(int id) throws ServiceException {
        try {
            return rents.findById(id)
                    .orElseThrow(() -> new ServiceException("This rent record no longer exists."));
        } catch (SQLException e) {
            throw new ServiceException("Unable to load this rent record.", e);
        }
    }

    public List<Rental> findByRenter(int renterId) throws ServiceException {
        try {
            return rents.findByTenant(renterId);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load the rent history.", e);
        }
    }

    static void validate(Rental r) throws ServiceException {
        if (r == null) {
            throw new ServiceException("No rent information was entered.");
        }
        if (r.getPropertyId() <= 0) {
            throw new ServiceException("Please choose a property.");
        }
        if (r.getTenantId() <= 0) {
            throw new ServiceException("Please choose a renter.");
        }
        if (r.getStartDate() == null) {
            throw new ServiceException("Start date is required.");
        }
        if (r.getEndDate() == null) {
            throw new ServiceException("End date is required.");
        }
        if (!ValidationUtils.isDateRange(r.getStartDate(), r.getEndDate())) {
            throw new ServiceException("End date cannot be before the start date.");
        }
        if (Double.isNaN(r.getMonthlyRent()) || r.getMonthlyRent() <= 0) {
            throw new ServiceException("Monthly rent must be greater than zero.");
        }
        if (Double.isNaN(r.getSecurityDeposit()) || r.getSecurityDeposit() < 0) {
            throw new ServiceException("Security deposit cannot be negative.");
        }
        if (r.getRentDueDay() < 1 || r.getRentDueDay() > 31) {
            throw new ServiceException("Rent due day must be between 1 and 31.");
        }
        if (!ValidationUtils.isRequired(r.getStatus())) {
            throw new ServiceException("Please choose a status.");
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

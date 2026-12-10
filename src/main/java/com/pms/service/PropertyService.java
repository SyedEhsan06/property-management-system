package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.PropertyDAO;
import com.pms.model.Property;
import com.pms.util.DateUtils;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Property business rules: validation, duplicate codes, safe delete.
 */
public class PropertyService {

    private final PropertyDAO properties = new PropertyDAO();
    private final ActivityDAO activities = new ActivityDAO();

    /** Creates a property after validating every field. */
    public Property create(Property p, String actor) throws ServiceException {
        validate(p);
        try {
            if (properties.findByCode(p.getPropertyCode()).isPresent()) {
                throw new ServiceException("Property code " + p.getPropertyCode() + " is already used.");
            }
            p.setCreatedDate(LocalDate.now());
            p.setUpdatedDate(LocalDate.now());
            if (p.getStatus() == null || p.getStatus().isBlank()) {
                p.setStatus(Property.STATUS_AVAILABLE);
            }
            properties.create(p);
            activities.log(actor, "CREATE", "PROPERTY", p.getId(),
                    "Property added: " + p.getPropertyName());
            return p;
        } catch (SQLException e) {
            throw new ServiceException("Unable to save this property. Please check the entered information.", e);
        }
    }

    /** Updates an existing property. */
    public void update(Property p, String actor) throws ServiceException {
        validate(p);
        try {
            if (properties.codeExists(p.getPropertyCode(), p.getId())) {
                throw new ServiceException("Property code " + p.getPropertyCode() + " is already used by another property.");
            }
            if (properties.findById(p.getId()).isEmpty()) {
                throw new ServiceException("This property no longer exists.");
            }
            p.setUpdatedDate(LocalDate.now());
            properties.update(p);
            activities.log(actor, "UPDATE", "PROPERTY", p.getId(),
                    "Property updated: " + p.getPropertyName());
        } catch (SQLException e) {
            throw new ServiceException("Unable to update this property. Please check the entered information.", e);
        }
    }

    /**
     * Deletes a property. A property that has rent agreements, sales or repairs
     * is kept so the history is never lost.
     */
    public void delete(int propertyId, String actor) throws ServiceException {
        try {
            Property property = properties.findById(propertyId)
                    .orElseThrow(() -> new ServiceException("This property no longer exists."));
            if (hasDependentRecords(propertyId)) {
                throw new ServiceException("\"" + property.getPropertyName()
                        + "\" has rent, sale or repair history and cannot be deleted. "
                        + "You can mark it as Sold or Under Repair instead.");
            }
            properties.delete(propertyId);
            activities.log(actor, "DELETE", "PROPERTY", propertyId,
                    "Property deleted: " + property.getPropertyName());
        } catch (SQLException e) {
            throw new ServiceException("Unable to delete this property.", e);
        }
    }

    private boolean hasDependentRecords(int propertyId) throws SQLException {
        try (var conn = com.pms.database.DatabaseConnection.getConnection();
             var ps = conn.prepareStatement(
                     "SELECT (SELECT COUNT(*) FROM rents WHERE property_id = ?)"
                             + " + (SELECT COUNT(*) FROM sales WHERE property_id = ?)"
                             + " + (SELECT COUNT(*) FROM repairs WHERE property_id = ?)")) {
            ps.setInt(1, propertyId);
            ps.setInt(2, propertyId);
            ps.setInt(3, propertyId);
            try (var rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Shared field validation used by both create and update. */
    static void validate(Property p) throws ServiceException {
        if (p == null) {
            throw new ServiceException("No property information was entered.");
        }
        if (!ValidationUtils.isRequired(p.getPropertyCode())) {
            throw new ServiceException("Property code is required.");
        }
        if (!ValidationUtils.isValidCode(p.getPropertyCode())) {
            throw new ServiceException("Property code may only use letters, numbers and dashes.");
        }
        if (!ValidationUtils.isRequired(p.getPropertyName())) {
            throw new ServiceException("Property name is required.");
        }
        if (!ValidationUtils.isRequired(p.getPropertyType())) {
            throw new ServiceException("Please choose a property type.");
        }
        if (p.getOwnerId() <= 0) {
            throw new ServiceException("Please choose an owner.");
        }
        if (!ValidationUtils.isPositiveNumber(p.getPropertyValue())) {
            throw new ServiceException("Property value cannot be negative.");
        }
        if (!ValidationUtils.isPositiveNumber(p.getMonthlyRent())) {
            throw new ServiceException("Monthly rent cannot be negative.");
        }
        if (!ValidationUtils.isPositiveNumber(p.getSecurityDeposit())) {
            throw new ServiceException("Security deposit cannot be negative.");
        }
        if (!ValidationUtils.isPositiveNumber(p.getArea())) {
            throw new ServiceException("Area cannot be negative.");
        }
        if (p.getBedrooms() < 0 || p.getBathrooms() < 0) {
            throw new ServiceException("Bedrooms and bathrooms cannot be negative.");
        }
        if (ValidationUtils.isRequired(p.getPinCode()) && !ValidationUtils.isPin(p.getPinCode())) {
            throw new ServiceException("PIN code must be 6 digits.");
        }
    }

    public List<Property> search(String keyword, String status, String type, String city, String sort)
            throws ServiceException {
        try {
            return properties.search(keyword, status, type, city, sort);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load properties.", e);
        }
    }

    public Property findById(int id) throws ServiceException {
        try {
            return properties.findById(id)
                    .orElseThrow(() -> new ServiceException("This property no longer exists."));
        } catch (SQLException e) {
            throw new ServiceException("Unable to load this property.", e);
        }
    }

    public List<String> cities() throws ServiceException {
        try {
            return properties.distinctCities();
        } catch (SQLException e) {
            throw new ServiceException("Unable to load the city list.", e);
        }
    }
}

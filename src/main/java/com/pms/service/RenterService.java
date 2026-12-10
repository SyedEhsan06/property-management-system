package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.RentalDAO;
import com.pms.dao.TenantDAO;
import com.pms.model.Tenant;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.util.List;

/** Renter business rules (the UI always says "Renter"). */
public class RenterService {

    private final TenantDAO renters = new TenantDAO();
    private final RentalDAO rents = new RentalDAO();
    private final ActivityDAO activities = new ActivityDAO();

    public Tenant create(Tenant tenant, String actor) throws ServiceException {
        validate(tenant);
        try {
            renters.create(tenant);
            activities.log(actor, "CREATE", "RENTER", tenant.getId(),
                    "Renter added: " + tenant.getFullName());
            return tenant;
        } catch (SQLException e) {
            throw new ServiceException("Unable to save this renter. Please check the entered information.", e);
        }
    }

    public void update(Tenant tenant, String actor) throws ServiceException {
        validate(tenant);
        try {
            if (renters.findById(tenant.getId()).isEmpty()) {
                throw new ServiceException("This renter no longer exists.");
            }
            renters.update(tenant);
            activities.log(actor, "UPDATE", "RENTER", tenant.getId(),
                    "Renter updated: " + tenant.getFullName());
        } catch (SQLException e) {
            throw new ServiceException("Unable to update this renter. Please check the entered information.", e);
        }
    }

    /** A renter with an active or pending rent cannot be removed. */
    public void delete(int renterId, String actor) throws ServiceException {
        try {
            Tenant tenant = renters.findById(renterId)
                    .orElseThrow(() -> new ServiceException("This renter no longer exists."));
            if (!rents.findByTenant(renterId).isEmpty()) {
                throw new ServiceException(tenant.getFullName()
                        + " has rent history and cannot be deleted.");
            }
            renters.delete(renterId);
            activities.log(actor, "DELETE", "RENTER", renterId,
                    "Renter deleted: " + tenant.getFullName());
        } catch (SQLException e) {
            throw new ServiceException("Unable to delete this renter.", e);
        }
    }

    public List<Tenant> search(String keyword) throws ServiceException {
        try {
            return renters.search(keyword);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load renters.", e);
        }
    }

    public Tenant findById(int id) throws ServiceException {
        try {
            return renters.findById(id)
                    .orElseThrow(() -> new ServiceException("This renter no longer exists."));
        } catch (SQLException e) {
            throw new ServiceException("Unable to load this renter.", e);
        }
    }

    static void validate(Tenant t) throws ServiceException {
        if (t == null) {
            throw new ServiceException("No renter information was entered.");
        }
        if (!ValidationUtils.isRequired(t.getFullName())) {
            throw new ServiceException("Full name is required.");
        }
        if (!ValidationUtils.isPhone(t.getPhone())) {
            throw new ServiceException("Phone must be exactly 10 digits.");
        }
        if (!ValidationUtils.isEmailOrBlank(t.getEmail())) {
            throw new ServiceException("Email address does not look correct.");
        }
        if (!ValidationUtils.isPinOrBlank(t.getPin())) {
            throw new ServiceException("PIN code must be 6 digits.");
        }
        if (!ValidationUtils.isPhoneOrBlank(t.getEmergencyPhone())) {
            throw new ServiceException("Emergency phone must be exactly 10 digits.");
        }
    }
}

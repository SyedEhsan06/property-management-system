package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.OwnerDAO;
import com.pms.model.Owner;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.util.List;

/** Owner business rules: validation and dependent-property protection. */
public class OwnerService {

    private final OwnerDAO owners = new OwnerDAO();
    private final ActivityDAO activities = new ActivityDAO();

    public Owner create(Owner owner, String actor) throws ServiceException {
        validate(owner);
        try {
            owners.create(owner);
            activities.log(actor, "CREATE", "OWNER", owner.getId(),
                    "Owner added: " + owner.getFullName());
            return owner;
        } catch (SQLException e) {
            throw new ServiceException("Unable to save this owner. Please check the entered information.", e);
        }
    }

    public void update(Owner owner, String actor) throws ServiceException {
        validate(owner);
        try {
            if (owners.findById(owner.getId()).isEmpty()) {
                throw new ServiceException("This owner no longer exists.");
            }
            owners.update(owner);
            activities.log(actor, "UPDATE", "OWNER", owner.getId(),
                    "Owner updated: " + owner.getFullName());
        } catch (SQLException e) {
            throw new ServiceException("Unable to update this owner. Please check the entered information.", e);
        }
    }

    /** An owner with properties cannot be removed. */
    public void delete(int ownerId, String actor) throws ServiceException {
        try {
            Owner owner = owners.findById(ownerId)
                    .orElseThrow(() -> new ServiceException("This owner no longer exists."));
            int propertyCount = owners.countProperties(ownerId);
            if (propertyCount > 0) {
                throw new ServiceException(owner.getFullName() + " still owns " + propertyCount
                        + " property/ies. Remove or move those properties first.");
            }
            owners.delete(ownerId);
            activities.log(actor, "DELETE", "OWNER", ownerId,
                    "Owner deleted: " + owner.getFullName());
        } catch (SQLException e) {
            throw new ServiceException("Unable to delete this owner.", e);
        }
    }

    public List<Owner> search(String keyword) throws ServiceException {
        try {
            return owners.search(keyword);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load owners.", e);
        }
    }

    public Owner findById(int id) throws ServiceException {
        try {
            return owners.findById(id)
                    .orElseThrow(() -> new ServiceException("This owner no longer exists."));
        } catch (SQLException e) {
            throw new ServiceException("Unable to load this owner.", e);
        }
    }

    static void validate(Owner o) throws ServiceException {
        if (o == null) {
            throw new ServiceException("No owner information was entered.");
        }
        if (!ValidationUtils.isRequired(o.getFullName())) {
            throw new ServiceException("Full name is required.");
        }
        if (!ValidationUtils.isPhone(o.getPhone())) {
            throw new ServiceException("Phone must be exactly 10 digits.");
        }
        if (!ValidationUtils.isEmailOrBlank(o.getEmail())) {
            throw new ServiceException("Email address does not look correct.");
        }
        if (!ValidationUtils.isPinOrBlank(o.getPin())) {
            throw new ServiceException("PIN code must be 6 digits.");
        }
    }
}

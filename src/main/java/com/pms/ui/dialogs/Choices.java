package com.pms.ui.dialogs;

import com.pms.model.Owner;
import com.pms.model.Property;
import com.pms.model.Rental;
import com.pms.model.Tenant;
import com.pms.service.OwnerService;
import com.pms.service.PropertyService;
import com.pms.service.RenterService;
import com.pms.service.RentalService;
import com.pms.service.ServiceException;
import com.pms.ui.components.IdCombo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Loads the dropdown choices used by the form dialogs (owners, renters,
 * properties and rent agreements) and fills an {@link IdCombo} with them.
 */
final class Choices {

    private Choices() {
    }

    static List<Owner> owners() throws ServiceException {
        return new OwnerService().search("");
    }

    static List<Tenant> renters() throws ServiceException {
        return new RenterService().search("");
    }

    /**
     * @param excludeSold when true, sold properties are left out (they can be
     *                    neither rented nor sold again)
     */
    static List<Property> properties(boolean excludeSold) throws ServiceException {
        List<Property> all = new PropertyService().search(null, null, null, null, "name");
        if (!excludeSold) {
            return all;
        }
        List<Property> result = new ArrayList<>();
        for (Property p : all) {
            if (!"Sold".equalsIgnoreCase(p.getStatus())) {
                result.add(p);
            }
        }
        return result;
    }

    static List<Rental> rents() throws ServiceException {
        return new RentalService().search(null, null);
    }

    static <T> void fill(IdCombo combo, List<T> items,
                         Function<T, Integer> id, Function<T, String> label) {
        List<Integer> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (T item : items) {
            ids.add(id.apply(item));
            labels.add(label.apply(item));
        }
        combo.setChoices(ids, labels);
    }
}

package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.MaintenanceDAO;
import com.pms.model.MaintenanceRequest;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Repairs (maintenance requests): validation, status changes, cost totals. */
public class RepairService {

    private final MaintenanceDAO repairs = new MaintenanceDAO();
    private final ActivityDAO activities = new ActivityDAO();

    public MaintenanceRequest create(MaintenanceRequest m, String actor) throws ServiceException {
        validate(m);
        try {
            if (m.getRequestDate() == null) {
                m.setRequestDate(LocalDate.now());
            }
            if (!ValidationUtils.isRequired(m.getStatus())) {
                m.setStatus(MaintenanceRequest.STATUS_OPEN);
            }
            if (MaintenanceRequest.STATUS_COMPLETED.equalsIgnoreCase(m.getStatus())
                    && m.getCompletionDate() == null) {
                m.setCompletionDate(LocalDate.now());
            }
            repairs.create(m);
            activities.log(actor, "CREATE", "REPAIR", m.getId(),
                    "Repair request created: " + m.getIssue());
            return m;
        } catch (SQLException e) {
            throw new ServiceException("Unable to save this repair. Please check the entered information.", e);
        }
    }

    public void update(MaintenanceRequest m, String actor) throws ServiceException {
        validate(m);
        try {
            if (repairs.findById(m.getId()).isEmpty()) {
                throw new ServiceException("This repair no longer exists.");
            }
            applyStatusDates(m);
            repairs.update(m);
            activities.log(actor, "UPDATE", "REPAIR", m.getId(),
                    "Repair updated: " + m.getIssue());
        } catch (SQLException e) {
            throw new ServiceException("Unable to update this repair. Please check the entered information.", e);
        }
    }

    /** Quick status change from the list (Open -> Assigned -> ... -> Completed). */
    public void changeStatus(int repairId, String newStatus, String actualCost, String actor)
            throws ServiceException {
        if (!ValidationUtils.isRequired(newStatus)) {
            throw new ServiceException("Please choose a status.");
        }
        try {
            MaintenanceRequest m = repairs.findById(repairId)
                    .orElseThrow(() -> new ServiceException("This repair no longer exists."));
            m.setStatus(newStatus);
            if (actualCost != null && !actualCost.isBlank()) {
                double cost = com.pms.util.NumberUtils.parseNumber(actualCost);
                if (Double.isNaN(cost) || cost < 0) {
                    throw new ServiceException("Actual cost cannot be negative.");
                }
                m.setActualCost(cost);
            }
            applyStatusDates(m);
            repairs.update(m);
            activities.log(actor, "UPDATE", "REPAIR", repairId,
                    "Repair " + repairId + " marked as " + newStatus + ": " + m.getIssue());
        } catch (SQLException e) {
            throw new ServiceException("Unable to change the repair status.", e);
        }
    }

    public void delete(int repairId, String actor) throws ServiceException {
        try {
            MaintenanceRequest m = repairs.findById(repairId)
                    .orElseThrow(() -> new ServiceException("This repair no longer exists."));
            repairs.delete(repairId);
            activities.log(actor, "DELETE", "REPAIR", repairId,
                    "Repair deleted: " + m.getIssue());
        } catch (SQLException e) {
            throw new ServiceException("Unable to delete this repair.", e);
        }
    }

    private void applyStatusDates(MaintenanceRequest m) {
        if (MaintenanceRequest.STATUS_COMPLETED.equalsIgnoreCase(m.getStatus())) {
            if (m.getCompletionDate() == null) {
                m.setCompletionDate(LocalDate.now());
            }
        } else {
            m.setCompletionDate(null);
        }
    }

    public List<MaintenanceRequest> search(String keyword, String status, String priority)
            throws ServiceException {
        try {
            return repairs.search(keyword, status, priority);
        } catch (SQLException e) {
            throw new ServiceException("Unable to load repairs.", e);
        }
    }

    public MaintenanceRequest findById(int id) throws ServiceException {
        try {
            return repairs.findById(id)
                    .orElseThrow(() -> new ServiceException("This repair no longer exists."));
        } catch (SQLException e) {
            throw new ServiceException("Unable to load this repair.", e);
        }
    }

    public Map<String, Integer> statusCounts() throws ServiceException {
        try {
            return repairs.countByStatusGroup();
        } catch (SQLException e) {
            throw new ServiceException("Unable to load repair totals.", e);
        }
    }

    static void validate(MaintenanceRequest m) throws ServiceException {
        if (m == null) {
            throw new ServiceException("No repair information was entered.");
        }
        if (m.getPropertyId() <= 0) {
            throw new ServiceException("Please choose a property.");
        }
        if (!ValidationUtils.isRequired(m.getIssue())) {
            throw new ServiceException("Issue is required.");
        }
        if (m.getRequestDate() == null) {
            throw new ServiceException("Request date is required.");
        }
        if (!ValidationUtils.isRequired(m.getPriority())) {
            throw new ServiceException("Please choose a priority.");
        }
        if (!ValidationUtils.isRequired(m.getStatus())) {
            throw new ServiceException("Please choose a status.");
        }
        if (Double.isNaN(m.getEstimatedCost()) || m.getEstimatedCost() < 0) {
            throw new ServiceException("Estimated cost cannot be negative.");
        }
        if (Double.isNaN(m.getActualCost()) || m.getActualCost() < 0) {
            throw new ServiceException("Actual cost cannot be negative.");
        }
        if (m.getCompletionDate() != null && m.getRequestDate() != null
                && m.getCompletionDate().isBefore(m.getRequestDate())) {
            throw new ServiceException("Completion date cannot be before the request date.");
        }
    }
}

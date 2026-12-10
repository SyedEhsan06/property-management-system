package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.MaintenanceDAO;
import com.pms.dao.OwnerDAO;
import com.pms.dao.PaymentDAO;
import com.pms.dao.PropertyDAO;
import com.pms.dao.RentalDAO;
import com.pms.dao.SaleDAO;
import com.pms.dao.TenantDAO;
import com.pms.model.Activity;
import com.pms.model.MaintenanceRequest;
import com.pms.model.Property;
import com.pms.model.Rental;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Every number shown on the dashboard is read from SQLite here.
 * Nothing on the dashboard is hard coded.
 */
public class DashboardService {

    private final PropertyDAO properties = new PropertyDAO();
    private final OwnerDAO owners = new OwnerDAO();
    private final TenantDAO renters = new TenantDAO();
    private final MaintenanceDAO repairs = new MaintenanceDAO();
    private final PaymentDAO payments = new PaymentDAO();
    private final RentalDAO rents = new RentalDAO();
    private final SaleDAO sales = new SaleDAO();
    private final ActivityDAO activities = new ActivityDAO();

    /** One KPI tile. */
    public record Stat(String label, String value, String hint) {
    }

    public List<Stat> kpis() throws SQLException {
        List<Stat> list = new ArrayList<>();
        int total = properties.countAll();
        Map<String, Integer> byStatus = properties.countByStatus();
        list.add(new Stat("Total Properties", String.valueOf(total), "in the office portfolio"));
        list.add(new Stat("Available", String.valueOf(byStatus.getOrDefault("Available", 0)), "ready to rent or sell"));
        list.add(new Stat("Rented", String.valueOf(byStatus.getOrDefault("Rented", 0)), "occupied right now"));
        list.add(new Stat("Sold", String.valueOf(byStatus.getOrDefault("Sold", 0)), "sold in total"));
        list.add(new Stat("Owners", String.valueOf(owners.search("").size()), "registered owners"));
        list.add(new Stat("Renters", String.valueOf(renters.search("").size()), "registered renters"));
        list.add(new Stat("Pending Repairs", String.valueOf(repairs.countPending()), "not completed yet"));
        list.add(new Stat("Revenue This Month", com.pms.util.NumberUtils.formatRupees(payments.revenueThisMonth()),
                "paid payments only"));
        return list;
    }

    public Map<String, Integer> propertyStatusCounts() throws SQLException {
        return properties.countByStatus();
    }

    public Map<String, Double> monthlyRevenue(int months) throws SQLException {
        return payments.revenueLastMonths(months);
    }

    public List<Property> recentProperties(int limit) throws SQLException {
        return properties.recent(limit);
    }

    public List<Activity> recentActivity(int limit) throws SQLException {
        return activities.recent(limit);
    }

    /** A single reminder line for the dashboard. */
    public record Reminder(String text, String tone) {
    }

    public List<Reminder> reminders() throws SQLException {
        List<Reminder> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(30);

        // Rent agreements that finish within the next 30 days.
        List<Rental> active = rents.search("", "Active");
        int endingSoon = 0;
        for (Rental r : active) {
            if (r.getEndDate() != null && !r.getEndDate().isBefore(today) && !r.getEndDate().isAfter(soon)) {
                endingSoon++;
            }
        }
        if (endingSoon > 0) {
            list.add(new Reminder(endingSoon == 1
                    ? "1 rent agreement ends within 30 days"
                    : endingSoon + " rent agreements end within 30 days", "warning"));
        } else {
            list.add(new Reminder("No rent agreement ends in the next 30 days", "success"));
        }

        // Payments recorded with a pending status.
        int dueRent = payments.countByStatus("Pending");
        if (dueRent > 0) {
            list.add(new Reminder(dueRent == 1 ? "1 pending payment" : dueRent + " pending payments", "warning"));
        } else {
            list.add(new Reminder("No pending payments", "success"));
        }

        int openRepairs = repairs.countPending();
        if (openRepairs > 0) {
            list.add(new Reminder(openRepairs == 1 ? "1 open repair" : openRepairs + " open repairs", "warning"));
        } else {
            list.add(new Reminder("No open repairs", "success"));
        }

        int reserved = properties.countByStatus().getOrDefault("Reserved", 0);
        if (reserved > 0) {
            list.add(new Reminder(reserved == 1 ? "1 reserved property" : reserved + " reserved properties", "info"));
        }

        list.add(new Reminder(totalValueLabel(), "info"));
        return list;
    }

    private String totalValueLabel() throws SQLException {
        double value = properties.search("", null, null, null, null).stream()
                .mapToDouble(Property::getPropertyValue).sum();
        return "Total property value " + com.pms.util.NumberUtils.formatRupees(value);
    }

    public int pendingRepairs() throws SQLException {
        return repairs.countPending();
    }

    public double revenueThisMonth() throws SQLException {
        return payments.revenueThisMonth();
    }

    public int totalSales() throws SQLException {
        return sales.countAll();
    }
}

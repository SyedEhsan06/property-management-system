package com.pms.service;

import com.pms.config.AppConfig;
import com.pms.dao.ActivityDAO;
import com.pms.model.Activity;
import com.pms.model.MaintenanceRequest;
import com.pms.model.Owner;
import com.pms.model.Payment;
import com.pms.model.Property;
import com.pms.model.Rental;
import com.pms.model.Sale;
import com.pms.model.Tenant;
import com.pms.util.DateUtils;
import com.pms.util.NumberUtils;
import com.pms.util.Options;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Reports: turns real SQLite data into an on-screen summary and into real CSV
 * files inside the {@code reports/} folder.
 *
 * A report is only reported as "written" after the file exists and has data.
 */
public class ReportService {

    /** One exportable report: the key used in code and the wording on screen. */
    public record Report(String key, String label, String hint) {
    }

    public static final List<Report> REPORTS = List.of(
            new Report("properties", "Properties", "code, status, owner, rent and value"),
            new Report("owners", "Owners", "contact details of the owners"),
            new Report("renters", "Renters", "contact details of the renters"),
            new Report("rents", "Rent", "all rent agreements and their status"),
            new Report("payments", "Payments", "every payment received or pending"),
            new Report("sales", "Sales", "properties sold, price and buyer"),
            new Report("repairs", "Repairs", "maintenance work and its cost"),
            new Report("activities", "Activity Log", "what happened in the app")
    );

    private final ActivityDAO activityDAO = new ActivityDAO();

    public Path reportsFolder() {
        return AppConfig.reportsFolder();
    }

    // -------------------------------------------------------------- summary

    /** Summary rows as {metric, value, note}, read from the database. */
    public List<String[]> summary() throws ServiceException {
        try {
            List<String[]> rows = new ArrayList<>();

            List<Property> properties = new PropertyService().search(null, null, null, null, "newest");
            rows.add(row("Properties", String.valueOf(properties.size()), "total in the office"));
            for (String status : new String[]{"Available", "Rented", "Sold", "Under Repair", "Reserved"}) {
                rows.add(row(status + " properties",
                        String.valueOf(countProperties(properties, status)), "with status " + status));
            }
            rows.add(row("Total property value",
                    NumberUtils.formatRupees(sumProperties(properties)),
                    "market value of every property"));
            rows.add(row("Monthly rent offered",
                    NumberUtils.formatRupees(sumPropertyRent(properties)),
                    "rent of all properties"));

            int owners = new OwnerService().search("").size();
            rows.add(row("Owners", String.valueOf(owners), "registered owners"));
            int renters = new RenterService().search("").size();
            rows.add(row("Renters", String.valueOf(renters), "registered renters"));

            List<Rental> rents = new RentalService().search(null, null);
            int active = 0;
            double activeRent = 0;
            for (Rental r : rents) {
                if (Options.same(r.getStatus(), Rental.STATUS_ACTIVE)) {
                    active++;
                    activeRent += r.getMonthlyRent();
                }
            }
            rows.add(row("Rent agreements", String.valueOf(rents.size()), "all time"));
            rows.add(row("Active rent agreements", String.valueOf(active), "rented right now"));
            rows.add(row("Rent collected per month", NumberUtils.formatRupees(activeRent),
                    "sum of the active agreements"));

            List<Payment> payments = new PaymentService().search(null, null, null, null, null, null);
            double paid = 0;
            double pending = 0;
            double thisMonth = 0;
            LocalDate today = DateUtils.today();
            for (Payment p : payments) {
                if (Options.same(p.getStatus(), Payment.STATUS_PAID)) {
                    paid += p.getAmount();
                    if (p.getPaymentDate() != null
                            && p.getPaymentDate().getYear() == today.getYear()
                            && p.getPaymentDate().getMonth() == today.getMonth()) {
                        thisMonth += p.getAmount();
                    }
                } else if (Options.same(p.getStatus(), "Pending")) {
                    pending += p.getAmount();
                }
            }
            rows.add(row("Payments received", NumberUtils.formatRupees(paid), "paid payments only"));
            rows.add(row("Payments waiting", NumberUtils.formatRupees(pending), "still to be collected"));
            rows.add(row("Received this month", NumberUtils.formatRupees(thisMonth),
                    "paid payments of " + monthName(today)));

            List<Sale> sales = new SaleService().search(null, null, null);
            double saleValue = 0;
            for (Sale s : sales) {
                saleValue += s.getSalePrice();
            }
            rows.add(row("Sales", String.valueOf(sales.size()), "properties sold"));
            rows.add(row("Sale value", NumberUtils.formatRupees(saleValue), "total money from sales"));

            List<MaintenanceRequest> repairs = new RepairService().search(null, null, null);
            int open = 0;
            double estimated = 0;
            double actual = 0;
            for (MaintenanceRequest m : repairs) {
                if (!Options.same(m.getStatus(), "Completed") && !Options.same(m.getStatus(), "Cancelled")) {
                    open++;
                }
                estimated += m.getEstimatedCost();
                actual += m.getActualCost();
            }
            rows.add(row("Repairs", String.valueOf(repairs.size()), "reported in total"));
            rows.add(row("Open repairs", String.valueOf(open), "not completed yet"));
            rows.add(row("Repair cost (estimated)", NumberUtils.formatRupees(estimated), "planned"));
            rows.add(row("Repair cost (actual)", NumberUtils.formatRupees(actual), "spent"));

            rows.add(row("Activity records", String.valueOf(activityDAO.count()), "logged actions"));
            return rows;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("The summary could not be loaded.");
        }
    }

    private String[] row(String metric, String value, String note) {
        return new String[]{metric, value, note};
    }

    /** "September" instead of "SEPTEMBER". */
    private String monthName(LocalDate date) {
        String name = date.getMonth().toString().toLowerCase(java.util.Locale.ENGLISH);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private int countProperties(List<Property> properties, String status) {
        int count = 0;
        for (Property p : properties) {
            if (Options.same(p.getStatus(), status)) {
                count++;
            }
        }
        return count;
    }

    private double sumProperties(List<Property> properties) {
        double total = 0;
        for (Property p : properties) {
            total += p.getPropertyValue();
        }
        return total;
    }

    private double sumPropertyRent(List<Property> properties) {
        double total = 0;
        for (Property p : properties) {
            total += p.getMonthlyRent();
        }
        return total;
    }

    // --------------------------------------------------------------- export

    /**
     * Writes one report as a CSV file and returns its full path.
     *
     * @throws ServiceException when the file cannot be written - the caller
     *                          must not show a success message in that case
     */
    public Path export(String key, String actor) throws ServiceException {
        Report report = REPORTS.stream()
                .filter(r -> r.key().equals(key))
                .findFirst()
                .orElseThrow(() -> new ServiceException("Unknown report: " + key));

        List<String[]> data;
        try {
            data = dataFor(key);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("The report data could not be read.");
        }

        Path folder = reportsFolder();
        Path file = uniqueFile(folder, key);
        try {
            Files.createDirectories(folder);
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                for (String[] line : data) {
                    writer.write(csv(line));
                    writer.newLine();
                }
            }
            if (!Files.exists(file) || Files.size(file) <= 0) {
                throw new IOException("file was not written");
            }
        } catch (IOException | RuntimeException e) {
            throw new ServiceException(
                    "The report could not be saved. Check that the \"reports\" folder is writable.");
        }

        try {
            activityDAO.log(actor, "EXPORT", "REPORT", null,
                    "Exported report: " + report.label() + " (" + file.getFileName() + ")");
        } catch (Exception ignored) {
            // the file is written; a failed log entry must not fail the export
        }
        return file;
    }

    /** File name like {@code properties-2026-09-30.csv}, never overwriting. */
    private Path uniqueFile(Path folder, String key) {
        String date = DateUtils.toDb(DateUtils.today());
        Path candidate = folder.resolve(key + "-" + date + ".csv");
        int counter = 2;
        while (Files.exists(candidate)) {
            candidate = folder.resolve(key + "-" + date + "-" + counter + ".csv");
            counter++;
        }
        return candidate;
    }

    /** CSV cell: quoted when it holds a comma, quote or line break. */
    private String csv(String[] cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String value = cells[i] == null ? "" : cells[i];
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                sb.append('"').append(value.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(value);
            }
        }
        return sb.toString();
    }

    /** Header line plus one line per record, straight from the services. */
    private List<String[]> dataFor(String key) throws Exception {
        return switch (key) {
            case "properties" -> propertyRows();
            case "owners" -> ownerRows();
            case "renters" -> renterRows();
            case "rents" -> rentRows();
            case "payments" -> paymentRows();
            case "sales" -> saleRows();
            case "repairs" -> repairRows();
            case "activities" -> activityRows();
            default -> throw new ServiceException("Unknown report: " + key);
        };
    }

    private List<String[]> propertyRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Property Code", "Name", "Type", "Owner", "City", "State", "Address",
                "Area (sq.ft)", "Bedrooms", "Bathrooms", "Monthly Rent (Rs)", "Security Deposit (Rs)",
                "Property Value (Rs)", "Status", "Created Date"});
        for (Property p : new PropertyService().search(null, null, null, null, "newest")) {
            rows.add(new String[]{
                    p.getPropertyCode(), p.getPropertyName(), p.getPropertyType(), p.getOwnerName(),
                    p.getCity(), p.getState(), p.getAddress(),
                    number(p.getArea()), number(p.getBedrooms()), number(p.getBathrooms()),
                    number(p.getMonthlyRent()), number(p.getSecurityDeposit()), number(p.getPropertyValue()),
                    p.getStatus(), date(p.getCreatedDate())
            });
        }
        return rows;
    }

    private List<String[]> ownerRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Full Name", "Phone", "Email", "City", "State", "Address", "PIN",
                "ID Type", "ID Number", "Properties Owned", "Created Date"});
        for (Owner o : new OwnerService().search("")) {
            rows.add(new String[]{
                    o.getFullName(), o.getPhone(), o.getEmail(), o.getCity(), o.getState(), o.getAddress(),
                    o.getPin(), o.getIdType(), o.getIdNumber(), String.valueOf(o.getPropertyCount()),
                    date(o.getCreatedDate())
            });
        }
        return rows;
    }

    private List<String[]> renterRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Full Name", "Phone", "Email", "Occupation", "City", "State", "Address",
                "PIN", "ID Type", "ID Number", "Emergency Contact", "Emergency Phone", "Created Date"});
        for (Tenant t : new RenterService().search("")) {
            rows.add(new String[]{
                    t.getFullName(), t.getPhone(), t.getEmail(), t.getOccupation(), t.getCity(),
                    t.getState(), t.getAddress(), t.getPin(), t.getIdType(), t.getIdNumber(),
                    t.getEmergencyContact(), t.getEmergencyPhone(), date(t.getCreatedDate())
            });
        }
        return rows;
    }

    private List<String[]> rentRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Rent ID", "Property Code", "Property", "City", "Renter", "Renter Phone",
                "Start Date", "End Date", "Monthly Rent (Rs)", "Security Deposit (Rs)", "Due Day",
                "Status", "Created Date"});
        for (Rental r : new RentalService().search(null, null)) {
            rows.add(new String[]{
                    String.valueOf(r.getId()), r.getPropertyCode(), r.getPropertyName(), r.getPropertyCity(),
                    r.getTenantName(), r.getTenantPhone(), date(r.getStartDate()), date(r.getEndDate()),
                    number(r.getMonthlyRent()), number(r.getSecurityDeposit()),
                    String.valueOf(r.getRentDueDay()), r.getStatus(), date(r.getCreatedDate())
            });
        }
        return rows;
    }

    private List<String[]> paymentRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Payment ID", "Payment Date", "Amount (Rs)", "Type", "Method", "Status",
                "Reference", "Renter", "Property", "Notes", "Created Date"});
        for (Payment p : new PaymentService().search(null, null, null, null, null, null)) {
            rows.add(new String[]{
                    String.valueOf(p.getId()), date(p.getPaymentDate()), number(p.getAmount()),
                    p.getPaymentType(), p.getPaymentMethod(), p.getStatus(), p.getReferenceNumber(),
                    p.getRenterName(), p.getPropertyName(), p.getNotes(), date(p.getCreatedDate())
            });
        }
        return rows;
    }

    private List<String[]> saleRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Sale ID", "Property Code", "Property", "City", "Buyer", "Buyer Phone",
                "Buyer Email", "Sale Price (Rs)", "Sale Date", "Payment Status", "Staff", "Created Date"});
        for (Sale s : new SaleService().search(null, null, null)) {
            rows.add(new String[]{
                    String.valueOf(s.getId()), s.getPropertyCode(), s.getPropertyName(), s.getPropertyCity(),
                    s.getBuyerName(), s.getBuyerPhone(), s.getBuyerEmail(), number(s.getSalePrice()),
                    date(s.getSaleDate()), s.getPaymentStatus(), s.getStaffName(), date(s.getCreatedDate())
            });
        }
        return rows;
    }

    private List<String[]> repairRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Repair ID", "Property Code", "Property", "City", "Issue", "Priority",
                "Status", "Assigned Staff", "Requested Date", "Completion Date", "Estimated Cost (Rs)",
                "Actual Cost (Rs)", "Reported By"});
        for (MaintenanceRequest m : new RepairService().search(null, null, null)) {
            rows.add(new String[]{
                    String.valueOf(m.getId()), m.getPropertyCode(), m.getPropertyName(), m.getPropertyCity(),
                    m.getIssue(), m.getPriority(), m.getStatus(), m.getAssignedStaff(),
                    date(m.getRequestDate()), date(m.getCompletionDate()),
                    number(m.getEstimatedCost()), number(m.getActualCost()), m.getRenterName()
            });
        }
        return rows;
    }

    private List<String[]> activityRows() throws Exception {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"When", "Staff", "Action", "Related To", "Details"});
        for (Activity a : new ActivityDAO().recent(500)) {
            rows.add(new String[]{
                    a.getCreatedDate(), a.getActor(), a.getAction(),
                    a.getEntityType() == null ? "" : a.getEntityType(),
                    a.getMessage() == null ? "" : a.getMessage()
            });
        }
        return rows;
    }

    /** Plain numbers for spreadsheets (no symbol, no thousands separator). */
    private String number(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format(java.util.Locale.ENGLISH, "%.2f", value);
    }

    private String date(LocalDate value) {
        return value == null ? "" : DateUtils.toDb(value);
    }
}

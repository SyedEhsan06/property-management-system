package com.pms;

import com.pms.database.DatabaseConnection;
import com.pms.database.DatabaseInitializer;
import com.pms.database.DemoDataSeeder;
import com.pms.model.MaintenanceRequest;
import com.pms.model.Owner;
import com.pms.model.Payment;
import com.pms.model.Property;
import com.pms.model.Rental;
import com.pms.model.Sale;
import com.pms.model.Tenant;
import com.pms.service.AuthService;
import com.pms.service.OwnerService;
import com.pms.service.PaymentService;
import com.pms.service.PropertyService;
import com.pms.service.RenterService;
import com.pms.service.RentalService;
import com.pms.service.RepairService;
import com.pms.service.ReportService;
import com.pms.service.SaleService;
import com.pms.service.ServiceException;
import com.pms.service.SettingsService;
import com.pms.util.DateUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Business rules of the office, checked end to end against a throw-away
 * database (the demo data file is never touched by the tests).
 */
class ServiceRuleTest {

    private static final String ACTOR = "Test Runner";

    private final PropertyService properties = new PropertyService();
    private final OwnerService owners = new OwnerService();
    private final RenterService renters = new RenterService();
    private final RentalService rents = new RentalService();
    private final SaleService sales = new SaleService();
    private final PaymentService payments = new PaymentService();
    private final RepairService repairs = new RepairService();

    @BeforeAll
    static void useTemporaryDatabase() throws Exception {
        System.setProperty("pms.database.folder",
                Files.createTempDirectory("pms-test-db").toString());
        System.setProperty("pms.reports.folder",
                Files.createTempDirectory("pms-test-reports").toString());
        DatabaseInitializer.initialize();
        DemoDataSeeder.ensureDefaultUser();
        DemoDataSeeder.seed();
    }

    @AfterAll
    static void restoreRealFolders() {
        System.clearProperty("pms.database.folder");
        System.clearProperty("pms.reports.folder");
    }

    // ------------------------------------------------------------ validation

    @Test
    @DisplayName("A property code can be used only once")
    void duplicatePropertyCodeIsRejected() throws Exception {
        String code = properties.search(null, null, null, null, "newest").get(0).getPropertyCode();
        int before = properties.search(null, null, null, null, "newest").size();

        ServiceException error = assertThrows(ServiceException.class,
                () -> properties.create(property(code), ACTOR));
        assertTrue(error.getMessage().contains("already used"), error.getMessage());
        assertEquals(before, properties.search(null, null, null, null, "newest").size(),
                "a rejected property must not be saved");
    }

    @Test
    @DisplayName("Property name, type and owner are required")
    void propertyRequiredFieldsAreChecked() {
        assertThrows(ServiceException.class, () -> properties.create(property(""), ACTOR));

        Property noName = property("P-TEST-NAME");
        noName.setPropertyName("  ");
        assertThrows(ServiceException.class, () -> properties.create(noName, ACTOR));

        Property noOwner = property("P-TEST-OWNER");
        noOwner.setOwnerId(0);
        assertThrows(ServiceException.class, () -> properties.create(noOwner, ACTOR));
    }

    @Test
    @DisplayName("Owner phone must be exactly 10 digits")
    void ownerPhoneIsChecked() {
        Owner owner = new Owner();
        owner.setFullName("Test Person");
        owner.setPhone("12345");
        owner.setCity("Patna");
        ServiceException error = assertThrows(ServiceException.class,
                () -> owners.create(owner, ACTOR));
        assertTrue(error.getMessage().contains("10 digits"), error.getMessage());
    }

    @Test
    @DisplayName("Renter phone must be exactly 10 digits")
    void renterPhoneIsChecked() {
        Tenant tenant = new Tenant();
        tenant.setFullName("Test Renter");
        tenant.setPhone("00112233");
        tenant.setCity("Purnia");
        assertThrows(ServiceException.class, () -> renters.create(tenant, ACTOR));
    }

    @Test
    @DisplayName("A payment must be greater than zero")
    void paymentAmountIsChecked() {
        Payment payment = new Payment();
        payment.setAmount(0);
        payment.setPaymentDate(LocalDate.now());
        payment.setPaymentType("Rent");
        payment.setPaymentMethod("Cash");
        payment.setStatus(Payment.STATUS_PAID);
        assertThrows(ServiceException.class, () -> payments.create(payment, ACTOR));
    }

    @Test
    @DisplayName("A repair must describe the issue")
    void repairIssueIsRequired() throws Exception {
        MaintenanceRequest repair = new MaintenanceRequest();
        repair.setPropertyId(propertyWithStatus(Property.STATUS_AVAILABLE).getId());
        repair.setIssue(" ");
        repair.setRequestDate(LocalDate.now());
        repair.setPriority("Medium");
        repair.setStatus("Open");
        assertThrows(ServiceException.class, () -> repairs.create(repair, ACTOR));
    }

    @Test
    @DisplayName("A rent cannot end before it starts")
    void rentDateRangeIsChecked() throws Exception {
        Rental rental = rentalOn(propertyWithStatus(Property.STATUS_AVAILABLE).getId());
        rental.setEndDate(rental.getStartDate().minusDays(1));
        assertThrows(ServiceException.class, () -> rents.create(rental, ACTOR));
    }

    // --------------------------------------------------------- rent rules

    @Test
    @DisplayName("A sold property cannot be rented")
    void soldPropertyCannotBeRented() throws Exception {
        Property sold = propertyWithStatus(Property.STATUS_SOLD);
        assertNotNull(sold, "the demo data must contain a sold property");

        ServiceException error = assertThrows(ServiceException.class,
                () -> rents.create(rentalOn(sold.getId()), ACTOR));
        assertTrue(error.getMessage().toLowerCase().contains("sold"), error.getMessage());
    }

    @Test
    @DisplayName("A property can have only one active rent")
    void onlyOneActiveRentPerProperty() throws Exception {
        Property rented = propertyWithStatus(Property.STATUS_RENTED);
        assertNotNull(rented, "the demo data must contain a rented property");

        ServiceException error = assertThrows(ServiceException.class,
                () -> rents.create(rentalOn(rented.getId()), ACTOR));
        assertTrue(error.getMessage().toLowerCase().contains("active rent"), error.getMessage());
    }

    @Test
    @DisplayName("An active rent marks the property Rented, ending it sets it Available again")
    void activeRentControlsPropertyStatus() throws Exception {
        Property property = propertyWithStatus(Property.STATUS_AVAILABLE);
        String originalStatus = property.getStatus();

        Rental rental = rents.create(rentalOn(property.getId()), ACTOR);
        assertEquals(Property.STATUS_RENTED, statusOf(property.getId()),
                "an active rent must mark the property as rented");

        // a second active rent on the same property is refused
        assertThrows(ServiceException.class, () -> rents.create(rentalOn(property.getId()), ACTOR));

        rents.changeStatus(rental.getId(), Rental.STATUS_TERMINATED, ACTOR);
        assertEquals(Property.STATUS_AVAILABLE, statusOf(property.getId()),
                "ending the only active rent must free the property");

        rents.delete(rental.getId(), ACTOR);
        assertEquals(originalStatus, statusOf(property.getId()));
    }

    @Test
    @DisplayName("An active rent cannot simply be deleted")
    void activeRentMustBeEndedBeforeDelete() throws Exception {
        Property property = propertyWithStatus(Property.STATUS_AVAILABLE);
        Rental rental = rents.create(rentalOn(property.getId()), ACTOR);

        assertThrows(ServiceException.class, () -> rents.delete(rental.getId(), ACTOR));

        rents.changeStatus(rental.getId(), Rental.STATUS_EXPIRED, ACTOR);
        rents.delete(rental.getId(), ACTOR);
        assertEquals(Property.STATUS_AVAILABLE, statusOf(property.getId()));
    }

    // ---------------------------------------------------------- sale rules

    @Test
    @DisplayName("Selling a rented property needs the \"End the active rent\" choice")
    void sellingRentedPropertyNeedsPermission() throws Exception {
        Property property = propertyWithStatus(Property.STATUS_AVAILABLE);
        Rental rental = rents.create(rentalOn(property.getId()), ACTOR);
        assertEquals(Property.STATUS_RENTED, statusOf(property.getId()));

        Sale sale = saleOn(property.getId());

        ServiceException error = assertThrows(ServiceException.class,
                () -> sales.create(sale, false, ACTOR));
        assertTrue(error.getMessage().toLowerCase().contains("active rent"), error.getMessage());
        assertEquals(Property.STATUS_RENTED, statusOf(property.getId()),
                "the refused sale must not change anything");

        Sale confirmed = sales.create(saleOn(property.getId()), true, ACTOR);
        assertEquals(Property.STATUS_SOLD, statusOf(property.getId()), "the sale must mark it sold");

        Rental ended = rents.findById(rental.getId());
        assertEquals(Rental.STATUS_TERMINATED, ended.getStatus(),
                "the active rent must be terminated by the same transaction");

        // deleting the sale hands the property back to the office
        sales.delete(confirmed.getId(), ACTOR);
        assertEquals(Property.STATUS_AVAILABLE, statusOf(property.getId()));
    }

    @Test
    @DisplayName("A property with history cannot be deleted")
    void propertyWithHistoryCannotBeDeleted() throws Exception {
        Property rented = propertyWithStatus(Property.STATUS_RENTED);
        ServiceException error = assertThrows(ServiceException.class,
                () -> properties.delete(rented.getId(), ACTOR));
        assertTrue(error.getMessage().contains("history"), error.getMessage());
    }

    @Test
    @DisplayName("An owner with properties cannot be deleted")
    void ownerWithPropertiesCannotBeDeleted() throws Exception {
        Owner owner = owners.search("").stream()
                .filter(o -> o.getPropertyCount() > 0)
                .findFirst()
                .orElseThrow(() -> new AssertionError("demo data needs an owner with a property"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> owners.delete(owner.getId(), ACTOR));
        assertTrue(error.getMessage().toLowerCase().contains("property"), error.getMessage());
    }

    @Test
    @DisplayName("A renter with rent history cannot be deleted")
    void renterWithHistoryCannotBeDeleted() throws Exception {
        Rental anyRent = rents.search(null, null).get(0);
        Tenant tenant = renters.findById(anyRent.getTenantId());

        ServiceException error = assertThrows(ServiceException.class,
                () -> renters.delete(tenant.getId(), ACTOR));
        assertTrue(error.getMessage().toLowerCase().contains("rent"), error.getMessage());
    }

    // -------------------------------------------------------------- login

    @Test
    @DisplayName("Login accepts the seeded account and rejects a wrong password")
    void loginRules() {
        AuthService auth = new AuthService();
        AuthService.Result ok = auth.login("admin", "admin123");
        assertTrue(ok.success(), ok.getError());
        assertEquals("Office Admin", ok.getUser().getFullName());

        AuthService.Result wrongPassword = auth.login("admin", "wrong-password");
        assertFalse(wrongPassword.success());
        assertFalse(wrongPassword.getError().isBlank());

        AuthService.Result unknownUser = auth.login("nobody", "admin123");
        assertFalse(unknownUser.success());
    }

    // ------------------------------------------------------------ settings

    @Test
    @DisplayName("Reset Demo Data rebuilds the demo records with working links")
    void resetDemoDataRestoresDemoRecords() throws Exception {
        // dirty the database first - a row that the reset must remove
        int before = properties.search(null, null, null, null, "newest").size();
        properties.create(property("P-RESET-1"), ACTOR);
        assertEquals(before + 1, properties.search(null, null, null, null, "newest").size());

        new SettingsService().resetDemoData();

        assertEquals(12, properties.search(null, null, null, null, "newest").size(),
                "the reset must restore the twelve demo properties");
        assertEquals(5, owners.search("").size());
        assertEquals(6, renters.search("").size());
        assertFalse(properties.search(null, null, null, null, "newest").stream()
                        .anyMatch(p -> "P-RESET-1".equals(p.getPropertyCode())),
                "the extra row must be gone");

        // every foreign key must still point at a real row
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet check = stmt.executeQuery("PRAGMA foreign_key_check")) {
            assertFalse(check.next(), "foreign key broken after the reset");
        }

        // the login survives the reset
        assertTrue(new AuthService().login("admin", "admin123").success());
    }

    // ------------------------------------------------------------- reports
    @Test
    @DisplayName("CSV export really writes a file with data")
    void exportWritesARealFile() throws Exception {
        ReportService service = new ReportService();
        assertFalse(service.summary().isEmpty(), "the summary must have rows");

        Path file = service.export("properties", ACTOR);
        assertTrue(Files.exists(file), "the CSV file must exist: " + file);
        assertTrue(Files.size(file) > 0, "the CSV file must not be empty");

        List<String> lines = Files.readAllLines(file);
        assertTrue(lines.get(0).contains("Property Code"), "header missing: " + lines.get(0));
        assertTrue(lines.size() > 1, "the report must contain rows");
    }

    // ------------------------------------------------------------- helpers

    private Property propertyWithStatus(String status) throws Exception {
        return properties.search(null, null, null, null, "newest").stream()
                .filter(p -> status.equalsIgnoreCase(p.getStatus()))
                .findFirst()
                .orElse(null);
    }

    private String statusOf(int propertyId) throws Exception {
        return properties.search(null, null, null, null, "newest").stream()
                .filter(p -> p.getId() == propertyId)
                .map(Property::getStatus)
                .findFirst()
                .orElseThrow(() -> new AssertionError("property disappeared: " + propertyId));
    }

    private Property property(String code) {
        Property p = new Property();
        p.setPropertyCode(code);
        p.setPropertyName("Test House");
        p.setPropertyType("House");
        p.setOwnerId(firstOwnerId());
        p.setAddress("1 Test Lane");
        p.setCity("Patna");
        p.setState("Bihar");
        p.setPinCode("800001");
        p.setArea(900);
        p.setBedrooms(2);
        p.setBathrooms(1);
        p.setPropertyValue(3000000);
        p.setMonthlyRent(15000);
        p.setSecurityDeposit(30000);
        p.setFurnishedStatus("Unfurnished");
        p.setStatus(Property.STATUS_AVAILABLE);
        return p;
    }

    private int firstOwnerId() {
        try {
            return owners.search("").get(0).getId();
        } catch (ServiceException e) {
            throw new IllegalStateException(e);
        }
    }

    private Rental rentalOn(int propertyId) {
        Rental rental = new Rental();
        rental.setPropertyId(propertyId);
        rental.setTenantId(firstRenterId());
        rental.setStartDate(LocalDate.now());
        rental.setEndDate(LocalDate.now().plusYears(1));
        rental.setMonthlyRent(18000);
        rental.setSecurityDeposit(50000);
        rental.setRentDueDay(5);
        rental.setStatus(Rental.STATUS_ACTIVE);
        return rental;
    }

    private int firstRenterId() {
        try {
            return renters.search("").get(0).getId();
        } catch (ServiceException e) {
            throw new IllegalStateException(e);
        }
    }

    private Sale saleOn(int propertyId) {
        Sale sale = new Sale();
        sale.setPropertyId(propertyId);
        sale.setBuyerName("Test Buyer");
        sale.setBuyerPhone("9876543210");
        sale.setSalePrice(4500000);
        sale.setSaleDate(DateUtils.today());
        sale.setStaffName(ACTOR);
        sale.setPaymentStatus("Paid");
        return sale;
    }
}

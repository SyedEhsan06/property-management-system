# 05 - Class Design

## 1. Package map

| Package | Contents | Responsibility |
|---------|----------|----------------|
| `com.pms` | `Main` | Entry point, `--init-db`, builds the frame and registers the 10 pages |
| `com.pms.config` | `AppConfig` | Folder paths and the JDBC URL (overridable for tests) |
| `com.pms.database` | `DatabaseConnection`, `DatabaseInitializer`, `DemoDataSeeder` | Connections, `PRAGMA foreign_keys`, schema, transactions, demo data |
| `com.pms.model` | `User`, `Owner`, `Tenant`, `Property`, `Rental`, `Payment`, `Sale`, `MaintenanceRequest`, `Activity` | Plain data + status constants (`Property.STATUS_RENTED`, `Payment.STATUS_PAID`, ...) |
| `com.pms.dao` | 9 DAOs | SQL with `PreparedStatement`, try-with-resources, `Optional` results |
| `com.pms.service` | 11 services + `ServiceException` | Validation, business rules, transactions, activity log |
| `com.pms.util` | `ValidationUtils`, `DateUtils`, `NumberUtils`, `PasswordUtils`, `Options`, `UITheme`, `UIUtils` | Field checks, `YYYY-MM-DD`, ₹ formatting, SHA-256 + salt, dropdown values, theme |
| `com.pms.ui.components` | `Sidebar`, `TopBar`, `TableStyler`, `StyledButton`, `SearchField`, `StatusBadge`, `StatCard`, ... | Reusable widgets |
| `com.pms.ui.panels` | `CrudPanel` + 10 pages | One card per sidebar item |
| `com.pms.ui.dialogs` | `BaseDialog`, `Fields`, `Dialogs`, 7 form dialogs, `DetailsDialog` | Add / edit / view / delete / payment forms |

## 2. Class diagram

```mermaid
classDiagram
    direction TB

    class Main {
        +main(String[] args)
        +buildMainFrame(User) MainFrame
    }
    class LoginFrame {
        -usernameField
        -passwordField
        +openMain(User)
    }
    class MainFrame {
        -sidebar Sidebar
        -cards JPanel
        +register(String, String, JPanel)
        +navigate(String)
        +setLoggedInUser(User)
        +sidebar() Sidebar
    }
    class Sidebar {
        +enableItems(boolean[])
    }
    class Refreshable {
        <<interface>>
        +onPageShown()
    }
    class CrudPanel {
        <<abstract>>
        #toolbar JPanel
        #tablePane TablePane
        #setCount(int, String)
        #addToolbarAction(String)
        +reload()* void
        +viewSelected()* void
        +editSelected()* void
        +deleteSelected()* void
        +addSelected()* void
    }
    class DashboardPanel
    class PropertiesPanel
    class OwnersPanel
    class RentersPanel
    class RentPanel
    class SalesPanel
    class PaymentsPanel
    class RepairsPanel
    class ReportsPanel
    class SettingsPanel
    class BaseDialog {
        #fields Fields
        +setVisible(boolean)
    }
    class PropertyDialog
    class RentDialog
    class SaleDialog
    class PaymentDialog
    class RepairDialog

    class AuthService {
        +login(String, String) Result
        +logout(User)
    }
    class PropertyService {
        +create(Property, String) Property
        +update(Property, String)
        +delete(int, String)
        +search(String, String, String, String, String) List~Property~
        +findById(int) Property
        +cities() List~String~
    }
    class RentalService {
        +create(Rental, String) Rental
        +changeStatus(int, String, String)
        +delete(int, String)
        +search(String, String) List~Rental~
    }
    class SaleService {
        +create(Sale, boolean, String) Sale
        +delete(int, String)
        +search(String, String, String) List~Sale~
    }
    class PaymentService {
        +create(Payment, String) Payment
        +update(Payment, String)
        +delete(int, String)
        +search(String, String, String, Integer, Integer, String) List~Payment~
    }
    class RepairService {
        +create(MaintenanceRequest, String)
        +changeStatus(int, String, String, String)
        +search(String, String, String) List~MaintenanceRequest~
    }
    class ReportService {
        +summary() List~String[]~
        +export(String, String) Path
        +reportsFolder() Path
    }
    class DashboardService {
        +kpis() List~Stat~
        +propertyStatusCounts() Map
        +monthlyRevenue(int) Map
    }
    class ServiceException {
        <<exception>>
        +getMessage() String
    }

    class PropertyDAO
    class RentalDAO
    class SaleDAO
    class PaymentDAO
    class MaintenanceDAO
    class OwnerDAO
    class TenantDAO
    class UserDAO
    class ActivityDAO

    class Property {
        +int id
        +String propertyCode
        +String propertyName
        +String propertyType
        +int ownerId
        +double monthlyRent
        +double propertyValue
        +String status
    }
    class Rental {
        +int id
        +int propertyId
        +int tenantId
        +LocalDate startDate
        +LocalDate endDate
        +double monthlyRent
        +String status
        +STATUS_ACTIVE String
        +STATUS_TERMINATED String
    }
    class Sale
    class Payment
    class MaintenanceRequest
    class Activity

    Main --> LoginFrame : opens
    LoginFrame --> MainFrame : after login
    MainFrame *-- Sidebar
    MainFrame *-- Refreshable : cards
    Refreshable <|.. DashboardPanel
    Refreshable <|.. ReportsPanel
    Refreshable <|.. SettingsPanel
    CrudPanel <|-- PropertiesPanel
    CrudPanel <|-- OwnersPanel
    CrudPanel <|-- RentersPanel
    CrudPanel <|-- RentPanel
    CrudPanel <|-- SalesPanel
    CrudPanel <|-- PaymentsPanel
    CrudPanel <|-- RepairsPanel
    CrudPanel <|-- Refreshable
    BaseDialog <|-- PropertyDialog
    BaseDialog <|-- RentDialog
    BaseDialog <|-- SaleDialog
    BaseDialog <|-- PaymentDialog
    BaseDialog <|-- RepairDialog

    PropertiesPanel --> PropertyService
    RentPanel --> RentalService
    SalesPanel --> SaleService
    PaymentsPanel --> PaymentService
    RepairsPanel --> RepairService
    ReportsPanel --> ReportService
    DashboardPanel --> DashboardService
    LoginFrame --> AuthService

    PropertyService --> PropertyDAO
    PropertyService --> ActivityDAO
    RentalService --> RentalDAO
    RentalService --> PropertyDAO
    SaleService --> SaleDAO
    SaleService --> RentalDAO
    PaymentService --> PaymentDAO
    RepairService --> MaintenanceDAO
    ReportService --> ReportService : builds rows

    PropertyService ..> ServiceException : throws
    RentalService ..> ServiceException : throws
    PropertyDAO --> Property : maps
    RentalDAO --> Rental : maps
    SaleDAO --> Sale : maps
    PaymentDAO --> Payment : maps
    MaintenanceDAO --> MaintenanceRequest : maps
    ActivityDAO --> Activity : maps
```

## 3. Why these choices

* **`CrudPanel` inheritance** - all seven list pages share the same toolbar,
  table and footer, so a rule fixed once (search width, count wording, action
  buttons) is fixed everywhere.
* **`ServiceException`** - services never show Swing dialogs; they throw a
  message written for the user, and the panel shows it. That keeps the rules
  testable without a window (`ServiceRuleTest`).
* **DAO overloads with `Connection`** - methods used inside a transaction take
  the connection as a parameter (`RentalDAO.create(conn, r)`), the read-only
  helpers open their own connection.
* **Status constants on the models** - `Property.STATUS_SOLD` is used by the
  services, the tables and the filters, so the stored wording can never drift.
* **`Optional` from the DAOs** - "record no longer exists" becomes a clean
  message instead of a `NullPointerException`.

## 4. Adding a new module (checklist)

1. Model with status constants → `com.pms.model`
2. DAO with `PreparedStatement` → `com.pms.dao`
3. Service with validation, rules and `activities` entry → `com.pms.service`
4. Table model → `com.pms.ui.panels`
5. Dialog extending `BaseDialog` → `com.pms.ui.dialogs`
6. Panel extending `CrudPanel` → register it in `Main.buildMainFrame` and add
   one more `true` in `sidebar().enableItems(...)`

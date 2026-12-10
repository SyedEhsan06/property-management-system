# 01 - Requirements

## 1. Problem

A small property office keeps its records in notebooks and spreadsheets. It
needs one desktop program that stores properties, owners, renters, rent
agreements, sales, payments and repairs in a local database, shows the day's
numbers on a screen, and produces reports without an internet connection.

## 2. Functional requirements

### FR-1 Login and logout
* FR-1.1 The user logs in with a username and password stored in SQLite.
* FR-1.2 Passwords are saved as SHA-256 with a per-user salt; plain text is never stored.
* FR-1.3 A wrong username or password shows an error and keeps the user on the login window.
* FR-1.4 **Logout** in the sidebar returns to the login window.
* FR-1.5 The default account `admin` / `admin123` is created on the first launch.

### FR-2 Navigation
* FR-2.1 One main window (`JFrame` + `CardLayout`) with the sidebar: Dashboard,
  Properties, Owners, Renters, Rent, Sales, Payments, Repairs, Reports, Settings.
* FR-2.2 The bottom of the sidebar shows the logged-in staff name and Logout.
* FR-2.3 Add / edit / view / delete / payment / sale / repair forms open as dialogs.

### FR-3 Properties
* FR-3.1 Add, view, edit and delete a property; search and filter by status, type and city.
* FR-3.2 Property code is unique and suggested automatically (`P-1013` after `P-1012`).
* FR-3.3 Required: code, name, type, owner. Validations: 10-digit phone, 6-digit PIN,
  positive area/bedrooms/bathrooms/value/rent/deposit.

### FR-4 Owners and renters
* FR-4.1 Full contact records with ID proof; owner list shows how many properties are owned.
* FR-4.2 Renters keep occupation and an emergency contact.
* FR-4.3 An owner with properties and a renter with rent history cannot be deleted.

### FR-5 Rent
* FR-5.1 Create a rent agreement: property, renter, dates, monthly rent, deposit, due day (1-31).
* FR-5.2 An agreement can only start on a property that is not sold and has no active rent.
* FR-5.3 Changing the status (Active / Ended / Expired / Terminated) also updates the property.
* FR-5.4 An active agreement must be ended before it can be deleted.

### FR-6 Sales
* FR-6.1 Sell a property with buyer name, phone, price, date and staff.
* FR-6.2 The property becomes **Sold** in the same transaction as the sale.
* FR-6.3 Selling a rented property is refused unless "End the active rent" is chosen.
* FR-6.4 Deleting a sale hands the property back to the office.

### FR-7 Payments
* FR-7.1 Record a payment: amount, date, type, method, reference, status.
* FR-7.2 Only **Paid** payments are counted as money received.
* FR-7.3 Search by keyword, filter by status and by date range (this month, last 3 months, this year).

### FR-8 Repairs
* FR-8.1 Record the issue, priority, staff, estimated and actual cost, request and completion date.
* FR-8.2 Completion date cannot be before the request date; costs cannot be negative.
* FR-8.3 Filter by status and priority.

### FR-9 Dashboard
* FR-9.1 Eight key figures, read live from SQLite.
* FR-9.2 Keep the eight key figures in view while the activity and reminder panels scroll.
* FR-9.3 Recent activity (from the `activities` table) and reminders, including agreements ending within 30 days.

### FR-10 Reports
* FR-10.1 A summary of 23 numbers read from the database.
* FR-10.2 Eight CSV exports written into `reports/` with the date in the file name;
  a file is reported as saved only after it exists and has data.
* FR-10.3 Every export is written to the activity log.

### FR-11 Settings
* FR-11.1 Shows application name, version, logged-in staff and the database location.
* FR-11.2 **Reset Demo Data** restores the fictional demo data; **Logout** ends the session.

## 3. Non-functional requirements

| ID | Requirement |
|----|-------------|
| NFR-1 | Works completely offline; the only external library is the SQLite JDBC driver. |
| NFR-2 | Java 17, built with Maven; one runnable JAR. |
| NFR-3 | All SQL uses `PreparedStatement`; connections use try-with-resources. |
| NFR-4 | Multi-row writes run in a transaction and roll back on failure. |
| NFR-5 | Light, modern admin look (white cards, blue primary, dark sidebar), layout managers only. |
| NFR-6 | Statuses stored in title case (`Available`, `Paid`, `Open`). |
| NFR-7 | Money stored as a number, displayed as Indian Rupees (`₹45,00,000`); dates as `YYYY-MM-DD`. |
| NFR-8 | Displayed figures come from the local database. |
| NFR-9 | User-facing wording uses *renter*, *repairs*, *rent*, *sale*, *payment*, *staff*. |

## 4. Use-case diagram

```mermaid
useCaseDiagram
    actor Staff
    actor Admin

    useCase "Log in with username and password" as UC1
    useCase "View dashboard figures and reminders" as UC2
    useCase "Manage properties" as UC3
    useCase "Manage owners" as UC4
    useCase "Manage renters" as UC5
    useCase "Manage rent agreements" as UC6
    useCase "Record a sale" as UC7
    useCase "Record a payment" as UC8
    useCase "Manage repairs" as UC9
    useCase "Open reports and export CSV" as UC10
    useCase "Reset demo data" as UC11
    useCase "Log out" as UC12

    Staff --> UC1
    Staff --> UC2
    Staff --> UC3
    Staff --> UC4
    Staff --> UC5
    Staff --> UC6
    Staff --> UC7
    Staff --> UC8
    Staff --> UC9
    Staff --> UC10
    Staff --> UC12
    Admin --> UC11
    UC6 ..> UC3 : updates status of
    UC7 ..> UC3 : marks Sold
    UC1 ..> UC12 : session ends with
```

## 5. Out of scope

No web access, no multi-user server, no invoicing, no accounting export other
than CSV, no user management screen (the seeded `admin` account is created by
the application).

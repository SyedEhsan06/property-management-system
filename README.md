# Property Management System

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/UI-Java%20Swing-4A90D9)
![SQLite](https://img.shields.io/badge/Database-SQLite-003B57?logo=sqlite&logoColor=white)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-24%20passing-brightgreen)
![Offline](https://img.shields.io/badge/Runs-100%25%20offline-success)

A complete **offline desktop application for a small property office**, written
from scratch in **Java Swing** with **JDBC**, **SQLite** and **Maven**. It keeps
properties, owners, renters, rent agreements, sales, rent payments and repairs
in one local database, and exports real CSV reports.

Built as a **BCA final-semester project** — no server, no cloud, no Spring, no
web framework. Just Java, Swing and SQLite, packaged as one runnable JAR.

### Highlights

- **10 working pages** — dashboard, properties, owners, renters, rent, sales,
  payments, repairs, reports and settings, plus a secure login.
- **Real business rules, not just CRUD** — a sold property cannot be rented, a
  property can have only one active rent, and selling a rented property ends the
  rent and marks it sold in a single database transaction.
- **Layered architecture** — Swing UI → services (validation and rules) → DAOs
  (`PreparedStatement` only) → SQLite.
- **Secure login** — SHA-256 password hashing with a per-user salt; no plain
  text passwords anywhere.
- **Live reports** — 23 summary figures computed from SQLite and 8 CSV exports.
- **Tested** — 24 automated tests covering the schema, the business rules and
  the UI layout.

---

## Screenshots

| Login | Dashboard |
|---|---|
| ![Login](screenshots/01-login.png) | ![Dashboard](screenshots/02-dashboard.png) |

| Properties | Rent agreements |
|---|---|
| ![Properties](screenshots/03-properties.png) | ![Rent](screenshots/06-rent.png) |

| Payments | Reports |
|---|---|
| ![Payments](screenshots/08-payments.png) | ![Reports](screenshots/10-reports.png) |

---

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| User interface | Java Swing (`JFrame`, `JDialog`, `CardLayout`, layout managers only) |
| Database access | JDBC with `PreparedStatement` and try-with-resources |
| Database | SQLite 3 (embedded, no installation needed) |
| Build and packaging | Maven, `maven-shade-plugin`, `jpackage` |
| Testing | JUnit 5 |

**Keywords:** Java, Java Swing, JDBC, SQLite, Maven, desktop application,
property management system, management information system, BCA project,
college project, final-year project, CRUD application, offline software.

---

## 1. Features

| Page | What it really does |
|------|---------------------|
| **Dashboard** | Eight live figures from SQLite, recent activity and reminders. The figures stay in view while the panels below scroll. |
| **Properties** | Add, view, edit, delete, search, filter by status/type/city, sort. Suggests the next property code (`P-1013` after `P-1012`). |
| **Owners** | Full contact records with ID proof, PIN and the number of properties each owner has. |
| **Renters** | Full contact records with occupation, ID proof and emergency contact. |
| **Rent** | Rent agreements: start/end date, monthly rent, deposit, due day. Create / change status / view / delete with all business rules enforced. |
| **Sales** | Sell a property: buyer details, price, sale date, staff. The property becomes **Sold** in the same transaction. |
| **Payments** | Rent payments: amount, date, type, method, reference and status (Paid / Pending / Waived). Only **Paid** payments are counted as money received. |
| **Repairs** | Maintenance work: issue, priority, staff, estimated and actual cost, request and completion dates. |
| **Reports** | A summary of 23 numbers read from the database plus **8 CSV exports** written into `reports/`. A file is only reported as saved after it exists and has data. |
| **Settings** | Application name, version, logged-in staff, database location, reset of the demo data and logout. |
| **Login** | Real SQLite check with SHA-256 password hashing and a per-user salt (no plain-text passwords). Default account: `admin` / `admin123`. |
| **Sidebar** | Dashboard, Properties, Owners, Renters, Rent, Sales, Payments, Repairs, Reports, Settings - with the logged-in staff name and **Logout** at the bottom. |

### Business rules that are enforced

* A **sold** property cannot be rented.
* A property can have **only one active rent**.
* An active rent marks the property **Rented**; ending it makes it **Available** again.
* An active rent must be ended before it can be deleted.
* Selling a rented property requires the *"End the active rent"* choice; sale and rent change happen in **one transaction** (rollback on failure).
* A property with history, an owner with properties and a renter with rent history cannot be deleted.
* Property codes are unique; usernames are unique.
* Validation: required fields, email, 10-digit phone, 6-digit PIN, dates (`YYYY-MM-DD`), positive money, no end date before the start date.
* Money is stored as a number and shown as Indian Rupees (`₹45,00,000`).

---

## 2. Requirements

* **JDK 17** or newer
* **Maven 3.9** or newer

No database installation is needed - SQLite runs inside the application.

## 3. Run it (macOS / Windows / Linux)

The application is a plain JAR, so it runs anywhere Java 17+ is installed.

### macOS

```bash
# option 1 - straight from the terminal (from the project folder)
java -jar target/property-management-system.jar

# option 2 - helper script (builds it first if needed)
./run.sh

# option 3 - double-clickable app + installer, no Java needed on the target Mac
./package-mac.sh
open "dist/Property Management System.app"      # or open the .dmg
```

`package-mac.sh` writes `dist/Property Management System.app` (138 MB, carries
its own Java runtime) and `dist/Property Management System-1.0.0.dmg` (61 MB).

> If the `.app` was copied from another Mac, macOS may say it is from an
> unidentified developer. Right-click it → **Open** → **Open**, or run
> `xattr -dr com.apple.quarantine "dist/Property Management System.app"`.

### Windows

```bat
:: option 1 - straight from the terminal (from the project folder)
java -jar target\property-management-system.jar

:: option 2 - helper script (builds it first if needed)
run.bat

:: option 3 - real .exe with its own Java runtime, built ON a Windows machine
package-windows.bat
```

`package-windows.bat` needs JDK 17+ and Maven **on that Windows machine** and
produces
`dist\Property Management System\Property Management System.exe`.
Zip that folder, copy it to the presentation PC and double-click the `.exe` -
no Java installation is needed there. (macOS cannot cross-compile a Windows
`.exe`; that is the only step that must happen on Windows.)

* Installer-style single `.exe` instead of a folder: add `--type exe` to the
  `jpackage` call - it additionally needs the WiX Toolset.

### Where the data is stored

The database and the CSV reports are written **next to the folder the program
was started in** (`./database`, `./reports`). If that folder is not writable -
a double-clicked app starts in `/` on macOS, or in `Program Files` on Windows -
the data automatically goes to `~/Property Management System/` instead.

## 4. Build it yourself

```bash
# build (also runs the automated tests)
mvn clean package

# start the application
java -jar target/property-management-system.jar
```

Run only the tests:

```bash
mvn test
```

## 5. Five-minute demo (viva script)

1. Start the app and log in with **`admin` / `admin123`** (wrong password shows
   an error - passwords are stored as SHA-256 + salt, never plain text).
2. **Dashboard** - eight live figures from SQLite, recent activity and reminders.
3. **Properties → Add Property** - the next code `P-1013` is suggested; try an
   empty required field to show the validation, then save.
4. **Rent → Add Rent** - try a *sold* property (refused), then a property that
   already has an active rent (refused), then a free one: the property flips to
   **Rented** and the dashboard updates.
5. **Sales** - sell a rented property: the "*End the active rent*" choice ends
   the rent and marks the property **Sold** in one transaction.
6. **Payments** - add a *Paid* payment, then check **Reports**: "Payments
   received" grew, "Payments waiting" did not.
7. **Reports → Download Properties** - a real CSV appears in `reports/`; the
   success message only shows after the file exists.
8. **Settings → Reset Demo Data** restores everything; **Logout** returns to
   the login window.

## 6. Project structure

```
property-management-system/
├── pom.xml                     Maven build (shade plugin → one runnable JAR)
├── run.sh / run.bat            start it on macOS-Linux / Windows
├── package-mac.sh              dist/*.app + dist/*.dmg   (macOS)
├── package-windows.bat         dist/*/*.exe              (run on Windows)
├── database/                   SQLite file, created on first launch
├── reports/                    CSV files written by the Reports page
├── screenshots/                Application screenshots
├── docs/                       Design documentation (01-06)
└── src/
    ├── main/java/com/pms/
    │   ├── Main.java           entry point
    │   ├── config/             AppConfig (paths, JDBC URL)
    │   ├── database/           connection, schema, demo data
    │   ├── dao/                9 DAOs - PreparedStatement only
    │   ├── model/              9 models + status constants
    │   ├── service/            11 services - validation + business rules
    │   ├── util/               dates, numbers, validation, password hashing, options
    │   └── ui/
    │       ├── LoginFrame.java, MainFrame.java   one frame + CardLayout
    │       ├── components/     theme, buttons, tables, sidebar, metric cards
    │       ├── panels/         the 10 pages
    │       └── dialogs/        add / edit / view / delete dialogs
    └── test/java/com/pms/
        ├── DatabaseInitTest.java   schema + seed checks
        ├── ServiceRuleTest.java    business rules end to end (temp database)
        ├── LayoutAudit.java         finds clipped or overflowing UI parts
        └── UiScreenshot.java        takes the screenshots
```

## 7. Architecture in one picture

```
┌────────────┐   ┌──────────────┐   ┌──────────────┐   ┌─────────────┐
│ Swing UI   │ → │  Services    │ → │  DAOs        │ → │ SQLite      │
│ panels +   │   │ validation + │   │ PreparedStatement│  database/   │
│ dialogs    │   │ rules        │   │ try-with-res │   │ *.db        │
└────────────┘   └──────────────┘   └──────────────┘   └─────────────┘
```

* One `JFrame` (`MainFrame`) with a `CardLayout`; navigation switches cards.
  Dialogs are `JDialog`s - never a new frame per page.
* Services throw `ServiceException` with a message that can be shown to the
  user; multi-statement writes run inside a transaction and roll back on error.
* Layouts use layout managers only (no `null` layouts), and every colour,
  font and spacing lives in `UITheme`.

## 8. Documentation

| File | Contents |
|------|----------|
| [docs/01-requirements.md](docs/01-requirements.md) | Functional / non-functional requirements, use-case diagram |
| [docs/02-architecture.md](docs/02-architecture.md) | Layered architecture, component and sequence diagrams |
| [docs/03-database-design.md](docs/03-database-design.md) | ER diagram, tables, keys, indexes |
| [docs/04-dfd.md](docs/04-dfd.md) | Context and level-1 data flow diagrams |
| [docs/05-class-design.md](docs/05-class-design.md) | Class diagram and package responsibilities |
| [docs/06-testing.md](docs/06-testing.md) | Test strategy, cases, layout audit, packaging |

## 9. Tests

```bash
mvn test          # 24 automated tests
```

* `DatabaseInitTest` - schema, foreign keys, hashing, demo data.
* `ServiceRuleTest` - every business rule above, run against a **temporary**
  database so the demo data file is never touched by tests.
* `LayoutAudit` (helper) - opens all 10 pages and reports clipped text,
  zero-size components and content that overflows the window.

## 10. Troubleshooting

| Problem | Fix |
|---------|-----|
| `Unable to open the database` | Make sure the folder `database/` is writable. |
| Want a fresh demo data set | Settings → **Reset Demo Data**, or delete `database/property_management.db` and start again. |
| Old CSV files in `reports/` | They are never overwritten; a new date (or `-2`, `-3`) is used. |
| Wrong Java version | `java -version` must show 17 or newer. |

---

*Academic project. All names, addresses, phone numbers and amounts in the demo
data are fictional.*

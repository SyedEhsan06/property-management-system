# 06 - Testing, Build and Submission

## 1. What is tested

| Layer | How |
|-------|-----|
| Database | `DatabaseInitTest` - schema created, every table exists, foreign keys on, SHA-256 differs per salt, demo data seeded, ₹ and date helpers |
| Business rules | `ServiceRuleTest` - every rule executed against a **temporary** database |
| User interface | `LayoutAudit` - walks all 10 pages and reports clipped text, zero-size components, negative positions and content overflowing the window |
| Visual | `UiScreenshot` - writes the PNG screenshots in `screenshots/` |

Run everything:

```bash
mvn test
```

Result: **24 tests, 0 failures** (`ServiceRuleTest` 18 + `DatabaseInitTest` 6).

Run the two helpers (development tools, not part of the graded test run):

```bash
mvn -q test-compile dependency:build-classpath -Dmdep.outputFile=cp.txt

# fail if any page has clipped or overflowing content
java -cp target/classes:target/test-classes:$(cat cp.txt) com.pms.LayoutAudit

# screenshots of every page
java -cp target/classes:target/test-classes:$(cat cp.txt) com.pms.UiScreenshot screenshots
# screenshots of every dialog
java -cp target/classes:target/test-classes:$(cat cp.txt) com.pms.UiScreenshot dialogs screenshots
```

> The tests point the application at a throw-away folder by setting
> `pms.database.folder` / `pms.reports.folder`, so `mvn test` never modifies
> `database/property_management.db`.

## 2. Business rules covered by `ServiceRuleTest`

| # | Test | Rule |
|---|------|------|
| 1 | `duplicatePropertyCodeIsRejected` | Property codes are unique; a rejected row is not saved |
| 2 | `propertyRequiredFieldsAreChecked` | Code, name, type, owner are required |
| 3 | `ownerPhoneIsChecked` | Phone must be 10 digits |
| 4 | `renterPhoneIsChecked` | Phone must be 10 digits |
| 5 | `paymentAmountIsChecked` | Amount must be greater than zero |
| 6 | `repairIssueIsRequired` | Issue is required |
| 7 | `rentDateRangeIsChecked` | End date cannot be before start date |
| 8 | `soldPropertyCannotBeRented` | A sold property cannot be rented |
| 9 | `onlyOneActiveRentPerProperty` | One active rent per property |
| 10 | `activeRentControlsPropertyStatus` | Active rent → `Rented`, ending it → `Available` |
| 11 | `activeRentMustBeEndedBeforeDelete` | "End the active rent before deleting it." |
| 12 | `sellingRentedPropertyNeedsPermission` | Sale needs the *End the active rent* choice; sale marks the property `Sold`; deleting the sale gives it back |
| 13 | `propertyWithHistoryCannotBeDeleted` | Properties with rent/sale history stay |
| 14 | `ownerWithPropertiesCannotBeDeleted` | Owner with properties stays |
| 15 | `renterWithHistoryCannotBeDeleted` | Renter with rent history stays |
| 16 | `loginRules` | Seeded account works, wrong password and unknown user are refused |
| 17 | `exportWritesARealFile` | CSV export creates a file with a header and rows |

## 3. Manual test checklist (demo script)

| Step | Expected |
|------|----------|
| Start the app | Login window; `database/property_management.db` is created on the very first start |
| Log in with `admin` / `admin123` | Dashboard opens with eight live figures, recent activity and reminders |
| Log in with a wrong password | Red error message, still on the login window |
| Properties → Add | Dialog suggests the next code (`P-1013`), validations fire on empty fields |
| Properties → delete a property with a rent history | Refused with an explanation |
| Rent → Add on a rented property | "… already has an active rent." |
| Rent → Add on a sold property | "… is already sold." |
| Rent → Add on a free property | Property status switches to **Rented**, dashboard numbers change |
| Rent → Change status → Ended | Property becomes **Available** again |
| Sales → sell a rented property without the checkbox | Refused; with *End the active rent* the rent ends and the property becomes **Sold** in one step |
| Payments → add a **Paid** payment | "Payments received" on the Reports page grows; a **Pending** one does not |
| Reports → Download Properties | Real CSV in `reports/`, message shows the file name; success is only shown after the file exists |
| Reports → Open Reports Folder | Folder opens (or the path is shown when the OS refuses) |
| Settings → Reset Demo Data | Demo data restored |
| Logout | Back to the login window; logging in again works |

## 4. Build

```bash
mvn clean package
```

* `maven-compiler-plugin` → Java 17
* `maven-surefire-plugin` 3.2.5 → JUnit 5 tests (build fails if a test fails)
* `maven-shade-plugin` → one runnable JAR with the SQLite driver inside

Output: `target/property-management-system.jar` (about 13 MB).

```bash
java -jar target/property-management-system.jar
```

## 5. Submission package (`CD_PACKAGE/`)

```
CD_PACKAGE/
├── README.txt                 how to build and run in 3 steps
├── property-management-system.jar
├── database/                  ready-to-use demo database
├── source-code/               src/ + pom.xml
├── reports/                   sample CSV exports
├── documentation/             README.md + docs/01..06
└── screenshots/               login, dashboard, every module, dialogs
```

## 6. Known limits

* One office, one computer: no multi-user locking (SQLite file locking only).
* Reports are CSV; there is no PDF printing.
* The seeded `admin` account is created by the application; there is no
  user-management screen.

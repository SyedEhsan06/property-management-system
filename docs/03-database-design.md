# 03 - Database Design

**Engine:** SQLite 3 through the `sqlite-jdbc` driver.
**File:** `database/property_management.db` (created automatically on first launch).
**Rules:** `PRAGMA foreign_keys = ON` on every connection, `PreparedStatement`
only, try-with-resources, multi-row writes inside a transaction with rollback.

## 1. Entity-Relationship diagram

```mermaid
erDiagram
    USERS ||--o{ ACTIVITIES : "logs"
    OWNERS ||--|{ PROPERTIES : "owns"
    RENTERS ||--o{ RENTS : "signs"
    PROPERTIES ||--o{ RENTS : "is let by"
    RENTS ||--o{ PAYMENTS : "receives"
    PROPERTIES ||--o{ PAYMENTS : "is paid for"
    RENTERS ||--o{ PAYMENTS : "pays"
    PROPERTIES ||--o{ SALES : "is sold by"
    PROPERTIES ||--o{ REPAIRS : "needs"
    RENTERS ||--o{ REPAIRS : "reports"

    USERS {
        int id PK
        text username UK "unique login name"
        text password_hash "SHA-256"
        text salt "per-user salt"
        text full_name
        text role "ADMIN / STAFF"
        text created_date
    }
    OWNERS {
        int id PK
        text full_name "required"
        text phone "10 digits"
        text email
        text address
        text city
        text state
        text pin "6 digits"
        text id_type
        text id_number
        text notes
        text created_date
    }
    RENTERS {
        int id PK
        text full_name "required"
        text phone "10 digits"
        text email
        text address
        text city
        text state
        text pin
        text occupation
        text id_type
        text id_number
        text emergency_contact
        text emergency_phone
        text notes
        text created_date
    }
    PROPERTIES {
        int id PK
        text property_code UK "unique, letters/numbers/dash"
        text property_name "required"
        text property_type "required"
        int owner_id FK "ON DELETE RESTRICT"
        text address
        text city
        text state
        text pin_code
        real area
        int bedrooms
        int bathrooms
        text floor
        text furnished_status
        real property_value
        real monthly_rent
        real security_deposit
        text status "Available/Rented/Sold/Under Repair/Reserved"
        text description
        text created_date
        text updated_date
    }
    RENTS {
        int id PK
        int property_id FK "ON DELETE RESTRICT"
        int tenant_id FK "ON DELETE RESTRICT"
        text start_date "YYYY-MM-DD"
        text end_date "must be >= start"
        real monthly_rent "> 0"
        real security_deposit
        int rent_due_day "1..31"
        text status "Active/Terminated/Expired/Completed/Pending"
        text notes
        text created_date
    }
    PAYMENTS {
        int id PK
        int rent_id FK "ON DELETE SET NULL"
        int tenant_id FK "ON DELETE SET NULL"
        int property_id FK "ON DELETE SET NULL"
        real amount "> 0"
        text payment_date
        text payment_type "Rent/Deposit/Late Fee/Other"
        text payment_method "Cash/UPI/Bank Transfer/Cheque/Card"
        text reference_number
        text status "Paid/Pending/Failed/Refunded"
        text notes
        text created_date
    }
    SALES {
        int id PK
        int property_id FK "ON DELETE RESTRICT"
        text buyer_name "required"
        text buyer_phone "10 digits"
        text buyer_email
        real sale_price "> 0"
        text sale_date
        text staff_name "required"
        text payment_status "Paid/Pending/Partly Paid"
        text notes
        text created_date
    }
    REPAIRS {
        int id PK
        int property_id FK "ON DELETE RESTRICT"
        int tenant_id FK "ON DELETE SET NULL"
        text issue "required"
        text description
        text request_date "required"
        text priority "Low/Medium/High/Urgent"
        text status "Open/Assigned/In Progress/Completed/Cancelled"
        text assigned_staff
        real estimated_cost ">= 0"
        real actual_cost ">= 0"
        text completion_date "not before request_date"
        text notes
        text created_date
        text updated_date
    }
    ACTIVITIES {
        int id PK
        int user_id FK "ON DELETE SET NULL"
        text actor "staff name"
        text action "CREATE / UPDATE / DELETE / LOGIN / EXPORT"
        text entity_type "PROPERTY / RENT / ..."
        int entity_id
        text message "shown on the dashboard"
        text created_date "datetime"
    }
```

## 2. Tables in words

| Table | Purpose | Rows (demo data) |
|-------|---------|------------------|
| `users` | Login accounts, hashed password + salt | 1 (`admin`) |
| `owners` | Owner master data | 5 |
| `renters` | Renter master data (was "tenant") | 6 |
| `properties` | The property register, `owner_id` → `owners` | 12 (`P-1001` … `P-1012`) |
| `rents` | Rent agreements, one row per agreement | 7 |
| `payments` | Rent payments and their status | demo payments |
| `sales` | Sales, one row per sold property | 2 |
| `repairs` | Maintenance work (was "maintenance requests") | 7 |
| `activities` | Audit trail shown as "Recent Activity" | grows with use |

## 3. Keys, constraints and indexes

* **Primary keys:** every table has `INTEGER PRIMARY KEY AUTOINCREMENT`.
* **Foreign keys:** declared with `ON DELETE RESTRICT` where history must be
  kept (properties, rents, sales, repairs) and `ON DELETE SET NULL` where the
  detail may outlive the link (payments, repairs.tenant, activities.user).
* **Unique:** `users.username`, `properties.property_code` - duplicates are
  refused by the database as well as by the service layer.
* **NOT NULL:** every column a rule depends on (names, dates, amounts, status).
* **Indexes:**

```sql
idx_properties_owner / _status / _city / _code
idx_rents_property   / _tenant  / _status
idx_payments_date    / _status  / _renter
idx_sales_property
idx_repairs_property / _status
idx_activities_created
```

## 4. Value conventions

| Topic | Convention |
|-------|------------|
| Dates | Stored as text `YYYY-MM-DD` (`java.time.LocalDate`); `activities.created_date` also stores time (`datetime`). |
| Money | Stored as `REAL` numbers (no symbol, no separators), displayed as `₹45,00,000`. |
| Statuses | Title case (`Available`, `Active`, `Paid`, `Open`); comparisons go through `Options.same(...)` so case never matters. |
| Empty text | `NULL` or empty string; display code turns empty values into `-`. |
| Passwords | `SHA-256(password + salt)`, salt stored next to the hash - never the plain password. |

## 5. How the schema is created

`DatabaseInitializer` holds one script with `CREATE TABLE IF NOT EXISTS` +
`CREATE INDEX IF NOT EXISTS`. SQLite JDBC executes one statement at a time, so
the script is split on `;` before it is sent. The method is idempotent - it can
be called on every launch.

`DemoDataSeeder` then:
1. creates `admin` / `admin123` if the `users` table is empty,
2. inserts the fictional Indian demo data (Patna, Purnia, Bhagalpur, Siliguri)
   only when `properties` has no rows.

## 6. Typical queries

```sql
-- dashboard: available properties
SELECT COUNT(*) FROM properties WHERE status = 'Available';

-- money actually received (only Paid)
SELECT SUM(amount) FROM payments WHERE status = 'Paid';

-- property with its owner in one read
SELECT p.*, o.full_name FROM properties p
JOIN owners o ON o.id = p.owner_id
WHERE p.status = ? ORDER BY p.id DESC;

-- one active rent per property (checked before every insert)
SELECT COUNT(*) FROM rents
WHERE property_id = ? AND status = 'Active';
```

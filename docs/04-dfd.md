# 04 - Data Flow Diagrams (DFD)

A DFD shows *what information moves*, not who clicks. The system is a single
offline process: every arrow into "the database" is a JDBC statement, every
arrow out is a `SELECT`.

## 1. Context diagram (Level 0)

```mermaid
flowchart LR
    staff["Staff<br/>(office employee)"]

    subgraph pms["Property Management System (desktop)"]
        proc["Property Management System<br/>Java + Swing + JDBC"]
    end

    db[("SQLite database<br/>property_management.db")]
    csv[("CSV files<br/>reports/*.csv")]
    pw["Password file?<br/>No - hashes live in the database"]

    staff -->|"username + password"| proc
    proc -->|"login ok / error"| staff

    staff -->|"property, owner, renter, rent,<br/>sale, payment and repair data"| proc
    proc -->|"KPIs, lists,<br/>summaries, messages"| staff
    proc -->|"SQL: INSERT / UPDATE / DELETE"| db
    db -->|"SQL: SELECT results"| proc
    proc -->|"report rows"| csv
```

## 2. Level-1 DFD - the five main flows

```mermaid
flowchart TB
    staff["Staff (external entity)"]
    db[("SQLite database")]
    csv[("reports/*.csv")]

    subgraph l1["Level 1 processes"]
        p1["P1<br/>Log in / Session"]
        p2["P2<br/>Manage records<br/>properties, owners, renters"]
        p3["P3<br/>Run the office rules<br/>rent, sale, payment, repair"]
        p4["P4<br/>Build the dashboard"]
        p5["P5<br/>Produce reports"]
    end

    staff -->|"1 username + password"| p1
    p1 -->|"2 verified user / error"| staff
    p1 -->|"3 current staff name"| db

    staff -->|"4 record details + search / filter"| p2
    p2 -->|"5 validated record"| db
    db -->|"6 stored rows"| p2
    p2 -->|"7 list, count, form data"| staff
    p2 -->|"8 activity entry (added/edited/deleted)"| db

    staff -->|"9 rent / sale / payment / repair form"| p3
    p3 -->|"10 rules: sold? active rent? price > 0?"| p3
    p3 -->|"11 transaction: insert + status update"| db
    db -->|"12 existing status / history"| p3
    p3 -->|"13 success or safe error message"| staff
    p3 -->|"14 activity entry"| db

    p4 -->|"15 KPI queries"| db
    db -->|"16 counts, sums, last rows"| p4
    p4 -->|"17 8 figures, recent activity,<br/>reminders"| staff

    staff -->|"18 choose report / date range"| p5
    p5 -->|"19 SELECT of the report"| db
    db -->|"20 rows"| p5
    p5 -->|"21 write + verify CSV"| csv
    p5 -->|"22 23 summary numbers"| staff
    p5 -->|"23 export activity"| db
```

## 3. Level-2 DFD - "P3 Run the office rules"

```mermaid
flowchart TB
    staff["Staff"]
    db[("SQLite")]

    p31["P3.1<br/>Validate the form"]
    p32["P3.2<br/>Check office rules"]
    p33["P3.3<br/>Write in a transaction"]
    p34["P3.4<br/>Log the activity"]

    staff -->|"field values"| p31
    p31 -->|"correct values"| p32
    p31 -->|"problem"| staff
    p32 -->|"rule check:<br/>sold? one active rent? history?"| db
    db -->|"current status"| p32
    p32 -->|"allowed"| p33
    p32 -->|"refused"| staff
    p33 -->|"INSERT + UPDATE"| db
    db -->|"SQL error"| p33
    p33 -->|"rollback - nothing changed"| p32
    p33 -->|"commit + new ids"| p34
    p34 -->|"INSERT activities"| db
    p33 -->|"success"| staff
```

## 4. Data stores

| Store | Contents written by | Contents read by |
|-------|--------------------|------------------|
| `users` | first launch (seeder) | P1 log in |
| `owners`, `renters`, `properties` | P2 | P2, P4, P5 |
| `rents`, `sales`, `payments`, `repairs` | P3 | P4, P5 |
| `activities` | P2, P3, P5 | P4 (Recent Activity) |
| `reports/*.csv` | P5 | user / office |

## 5. Notes

* Flows 10 (rule check) and 33 (transaction) are the reason a sale never
  leaves a property "Sold" while its rent is still active.
* Flow 21 is checked after writing: the file must exist and be non-empty
  before any success message appears.
* Nothing leaves the computer - there is no network flow in this diagram.

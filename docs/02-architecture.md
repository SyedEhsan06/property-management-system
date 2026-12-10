# 02 - System Architecture

## 1. Style

The application is a **layered desktop application**. Every layer only calls
the layer below it, which keeps the code easy to explain and to extend:

```
┌──────────────────────────────────────────────────────────────┐
│  UI layer        LoginFrame, MainFrame, panels, dialogs      │
│                  (Swing, layout managers only)               │
├──────────────────────────────────────────────────────────────┤
│  Service layer   AuthService, PropertyService, ...           │
│                  validation, business rules, transactions,   │
│                  activity log, ServiceException              │
├──────────────────────────────────────────────────────────────┤
│  DAO layer       PropertyDAO, RentDAO, ...                   │
│                  PreparedStatement + try-with-resources      │
├──────────────────────────────────────────────────────────────┤
│  Database        SQLite file  database/property_management.db│
└──────────────────────────────────────────────────────────────┘
```

`AppConfig` holds the paths (database folder, reports folder) and the JDBC URL.
`DatabaseConnection.getConnection()` always enables `PRAGMA foreign_keys = ON`;
`DatabaseConnection.inTransaction(...)` commits on success and rolls back on any
failure, so a partially written business action never stays in the database.

## 2. Component diagram

```mermaid
flowchart TB
    subgraph UI["UI layer (com.pms.ui)"]
        LF[LoginFrame]
        MF["MainFrame<br/>JFrame + CardLayout"]
        SB[Sidebar]
        TB[TopBar]
        subgraph PANELS["Panels"]
            DP[DashboardPanel]
            PP[PropertiesPanel]
            OP[OwnersPanel]
            RP[RentersPanel]
            RN[RentPanel]
            SP[SalesPanel]
            PAY[PaymentsPanel]
            REP[RepairsPanel]
            RPT[ReportsPanel]
            SET[SettingsPanel]
        end
        subgraph DLG["Dialogs (JDialog)"]
            PD[PropertyDialog]
            OD[OwnerDialog]
            TD[RenterDialog]
            RD[RentDialog]
            PayD[PaymentDialog]
            SD[SaleDialog]
            MD[RepairDialog]
            DET[DetailsDialog]
        end
    end

    subgraph SVC["Service layer (com.pms.service)"]
        AUTH[AuthService]
        DS[DashboardService]
        PS[PropertyService]
        OS[OwnerService]
        TS[RenterService]
        RS[RentalService]
        SS[SaleService]
        PayS[PaymentService]
        RepS[RepairService]
        RepS2[ReportService]
        SetS[SettingsService]
    end

    subgraph DAO["DAO layer (com.pms.dao)"]
        PDAO[PropertyDAO]
        ODAO[OwnerDAO]
        TDAO[TenantDAO]
        RDAO[RentalDAO]
        SDAO[SaleDAO]
        PayDAO[PaymentDAO]
        MDAO[MaintenanceDAO]
        UDAO[UserDAO]
        ADAO[ActivityDAO]
    end

    DB[("SQLite<br/>database/property_management.db")]

    LF --> AUTH
    MF --> SB
    MF --> TB
    MF --> PANELS
    PANELS --> DLG
    PANELS --> SVC
    SVC --> DAO
    DAO --> DB
```

## 3. Window structure

One `JFrame` for the whole application; navigation only swaps the card of a
`CardLayout`. Dialogs are `JDialog`s opened over the frame.

```mermaid
flowchart LR
    subgraph Frame["MainFrame (JFrame)"]
        direction LR
        SBX[Sidebar<br/>10 items + staff + Logout]
        subgraph RIGHT["Right side (BorderLayout)"]
            TX[TopBar]
            CARDS["CardLayout cards:<br/>dashboard | properties | owners |<br/>renters | rent | sales | payments |<br/>repairs | reports | settings"]
        end
    end
    CARDS -. navigate .-> SBX
```

## 4. Sequence: logging in

```mermaid
sequenceDiagram
    actor S as Staff
    participant L as LoginFrame
    participant A as AuthService
    participant U as UserDAO
    participant D as SQLite (users)

    S->>L: username + password
    L->>A: login(username, password)
    A->>U: findByUsername(username)
    U->>D: SELECT ... WHERE username = ? (PreparedStatement)
    D-->>U: row (password_hash, salt)
    U-->>A: User or empty
    alt no user or hash mismatch
        A-->>L: Result(success = false, error)
        L-->>S: "Wrong username or password."
    else match
        A-->>L: Result(success = true, user)
        L->>L: open MainFrame(user)
        L-->>S: dashboard with live KPIs
    end
```

## 5. Sequence: creating a rent agreement

```mermaid
sequenceDiagram
    actor S as Staff
    participant RP as RentPanel
    participant RD as RentDialog
    participant RS as RentalService
    participant DB as SQLite

    S->>RP: click "Add Rent"
    RP->>RD: open dialog (lists properties + renters)
    S->>RD: choose property, renter, dates, rent
    RD->>RD: field validation (required, dates, positive)
    RD->>RS: create(rent, actor)
    RS->>DB: begin transaction
    RS->>DB: property not sold? no active rent yet?
    RS->>DB: INSERT INTO rents ...
    RS->>DB: UPDATE properties SET status = 'Rented'
    RS->>DB: INSERT INTO activities (audit entry)
    alt rule violated or SQL error
        RS->>DB: rollback
        RS-->>RD: ServiceException (message for the user)
        RD-->>S: error dialog, nothing saved
    else success
        RS->>DB: commit
        RS-->>RD: saved
        RD-->>RP: reload table
    end
```

## 6. UI design rules

| Topic | Rule |
|-------|------|
| Colours | background `#F6F7F9`, cards `#FFFFFF`, sidebar `#111827`, primary `#2563EB`, text `#111827`, secondary `#6B7280`, border `#E5E7EB`, green/orange/red for statuses |
| Layout | layout managers only, never `null` layouts |
| Reuse | `CrudPanel` builds every list page (toolbar, table, footer), `BaseDialog` every form dialog, `TableStyler` every table, `UIUtils` every header and card |
| Status | shown as a coloured badge (`StatusBadge`) |
| Empty states | `EmptyStatePanel` with a hint instead of a blank table |

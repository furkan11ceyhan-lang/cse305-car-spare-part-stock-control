# Car Spare Part Stock Control System — MVP v1.0 (CSE305 Project #6)

Runnable Java 17 + Maven web application and automated test suite for Aydın Adnan Menderes University CSE305 Software Engineering (Option B: Agile / Scrum track — Final MVP Release `v1.0`).

Team:
- Muhammet Furkan Ceyhan (231805073) — Product Owner / Developer
- Utku Akın (231805080) — Scrum Master / Developer

Trello Board: https://trello.com/b/4YHMjuGU

## Delivered MVP Scope (Sprints 1–3, 12 User Stories, 64 Story Points)

### Sprint #1 — PSI-1 (Foundation, Auth & Catalogue, 21 SP)
- `US-01`: Role-based employee authentication with SHA-256 password hashing and role permissions (`ADMIN`, `SALES`, `PURCHASING`, `WAREHOUSE`, `MANAGER`).
- `US-02`: `Category` and `SparePart` CRUD with unique OEM `partNumber` and non-negative price/stock constraints.
- `US-03`: Keyword search (OEM `partNumber`, name, brand) and category/brand filtering.
- `US-04`: `VehicleModel` CRUD and many-to-many `SparePart <-> VehicleModel` compatibility mapping.
- `US-05`: `Warehouse` and `ShelfLocation` composition (`1` to `1..*`) with unique `locationCode` and shelf coordinate lookup.

### Sprint #2 — PSI-2 (Procurement & Atomic Receiving, 24 SP)
- `US-12`: `Supplier` directory CRUD with deletion protection when linked to active `PurchaseOrder` records.
- `US-06`: Real-time low-stock monitoring (`stockQuantity < minimumStockLevel`) flagging parts with unset (`null`) thresholds separately.
- `US-07`: Multi-line `PurchaseOrder` and composed `PurchaseOrderLineItem` creation (`expectedDeliveryDate >= orderDate`, automatic `totalCost`).
- `US-08`: Atomic full and partial goods receiving against open purchase orders with immutable `RECEIPT_IN` `StockTransaction` logging.

### Sprint #3 — PSI-3 / MVP Release v1.0 (Customer Sales, Dispatch & Web UI, 19 SP)
- `US-13`: `Customer` directory CRUD for individual owners and repair workshops (requiring `taxNumber` for workshops) with pending-order deletion protection.
- `US-09`: `SalesOrder` and composed `SalesOrderLineItem` creation with stock availability checks, percentage discounts (`0..100%`), payment status, and automatic `totalAmount`.
- `US-10`: Two-phase atomic warehouse dispatch preventing duplicate dispatch and negative stock, logging immutable `DISPATCH_OUT` `StockTransaction` records, and emitting low-stock alerts via `AlertNotificationService`.
- Runnable Web Application (`StockControlWebServer` + single-page HTML/CSS/JS UI) pre-seeded with automotive demo data (`DemoSeedData`).

### Post-MVP Scope (Deferred to Sprint 4 / Future Release, 10 SP)
- `US-11` (5 SP): Multi-criteria audit log filter UI.
- `US-14` (5 SP): Management KPI summary dashboard and CSV export.

## Prerequisites

- Java 17 (`openjdk@17`)
- Apache Maven 3.9+
- Google Chrome (required for automated Selenium WebDriver system tests)

## Build, Run & Test

### 1. Run the Web Application Locally

```bash
mvn compile exec:java
```

Or package and run the executable JAR:

```bash
mvn package -DskipTests
java -jar target/car-spare-part-stock-control-1.0.0.jar
```

Open `http://127.0.0.1:8080` in a browser.

Demo credentials:
- Admin: `admin` / `Admin123!`
- Sales: `sales` / `Sales123!`
- Purchasing: `purchasing` / `Purch123!`
- Warehouse: `warehouse` / `Wh123!`
- Manager: `manager` / `Mgr123!`

### 2. Run All Automated Tests (Unit + Mockito + Selenium + JaCoCo)

```bash
mvn clean test
```

This executes all 52 automated tests across five suites:
- `Sprint1FoundationTest` (7 unit/integration tests for `US-01`–`US-05`)
- `Sprint2ProcurementTest` (7 unit/integration tests for `US-12`, `US-06`, `US-07`, `US-08`)
- `Sprint3SalesDispatchTest` (6 unit/boundary tests for `US-13`, `US-09`, `US-10`)
- `MockitoServiceIsolationTest` (5 Mockito isolation tests mocking `AuditRepository` and `AlertNotificationService`)
- `SeleniumSystemTest` (24 end-to-end Chrome WebDriver system tests `ST-01`–`ST-24` + 3 measurable non-functional tests `NFR-01`–`NFR-03`)

JaCoCo coverage report is generated at `target/site/jacoco/index.html`.

### 3. Run Selenium Tests in Visible Browser Mode (for Demo Recording)

```bash
mvn test -Dtest=SeleniumSystemTest -Dheadless=false
```

## Project Layout

```text
├── pom.xml
└── src
    ├── main
    │   ├── java/edu/adu/cse305
    │   │   ├── domain/      # 13 domain entities, enums, GRASP Creator & Information Expert classes
    │   │   ├── service/     # StockControlController, AuditRepository & AlertNotificationService ports
    │   │   └── web/         # StockControlWebServer, SimpleJson, DemoSeedData
    │   └── resources
    │       ├── schema.sql   # 13-table relational schema
    │       └── web/index.html
    └── test
        └── java/edu/adu/cse305
            ├── Sprint1FoundationTest.java
            ├── Sprint2ProcurementTest.java
            ├── Sprint3SalesDispatchTest.java
            ├── MockitoServiceIsolationTest.java
            └── SeleniumSystemTest.java
```

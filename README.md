# Car Spare Part Stock Control System (CSE305 — Project #6)

Java 17 + Maven implementation of the Car Spare Part Stock Control System for Aydın Adnan Menderes University CSE305 Software Engineering (Agile / Scrum track).

Team:
- Muhammet Furkan Ceyhan (231805073) — Product Owner / Developer
- Utku Akın (231805080) — Scrum Master / Developer

Trello Board: https://trello.com/b/4YHMjuGU

## Delivered Increments

### Sprint #1 — PSI-1 (Foundation, Auth & Catalogue)
- `US-01`: Role-based employee authentication with SHA-256 password hashing and role permissions (`ADMIN`, `SALES`, `PURCHASING`, `WAREHOUSE`, `MANAGER`).
- `US-02`: `Category` and `SparePart` CRUD with unique OEM `partNumber` and non-negative price/stock constraints.
- `US-03`: Keyword search (OEM `partNumber`, name, brand) and category/brand filtering.
- `US-04`: `VehicleModel` CRUD and many-to-many `SparePart <-> VehicleModel` compatibility mapping.
- `US-05`: `Warehouse` and `ShelfLocation` composition (`1` to `1..*`) with unique `locationCode` and shelf coordinate lookup.

### Sprint #2 — PSI-2 (Procurement & Atomic Stock Receiving)
- `US-12`: `Supplier` directory CRUD with deletion protection when linked to active `PurchaseOrder` records.
- `US-06`: Real-time low-stock monitoring (`stockQuantity < minimumStockLevel`) that flags parts with unset thresholds (`null`) separately.
- `US-07`: Multi-line `PurchaseOrder` and composed `PurchaseOrderLineItem` creation (`expectedDeliveryDate >= orderDate`, automatic `totalCost` calculation).
- `US-08`: Atomic full and partial goods receiving against open purchase orders, rejecting negative or over-receipt quantities without partial state mutation, updating `stockQuantity`, transitioning order status (`OPEN -> PARTIALLY_RECEIVED -> RECEIVED`), and logging immutable `StockTransaction` records.

## Project Layout

```text
├── pom.xml
└── src
    ├── main
    │   ├── java/edu/adu/cse305
    │   │   ├── domain/      # Domain entities & GRASP Creator / Information Expert classes
    │   │   └── service/     # StockControlController (GRASP Controller) & DTOs/exceptions
    │   └── resources/
    │       └── schema.sql   # 13-table relational schema aligned with Assignment #1
    └── test
        └── java/edu/adu/cse305
            ├── Sprint1FoundationTest.java
            └── Sprint2ProcurementTest.java
```

## Build and Test

```bash
mvn test
```

Running `mvn test` executes both the Sprint #1 (`Sprint1FoundationTest`) and Sprint #2 (`Sprint2ProcurementTest`) JUnit 5 acceptance suites and generates a JaCoCo coverage report at `target/site/jacoco/index.html`.

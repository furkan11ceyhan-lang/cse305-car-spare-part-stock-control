package edu.adu.cse305.web;

import edu.adu.cse305.domain.CustomerType;
import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.EmployeeRole;
import edu.adu.cse305.domain.PaymentStatus;
import edu.adu.cse305.service.OrderLineRequest;
import edu.adu.cse305.service.SalesLineRequest;
import edu.adu.cse305.service.StockControlController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds realistic automotive spare-part inventory, procurement, and sales records
 * for immediate MVP demonstration and automated system testing.
 */
public final class DemoSeedData {
    private DemoSeedData() {
    }

    public static void seed(StockControlController ctrl) {
        ctrl.registerEmployee(new Employee("EMP-01", "admin", "Muhammet Furkan Ceyhan", EmployeeRole.ADMIN, "0555-000-0001", "Admin123!"));
        ctrl.registerEmployee(new Employee("EMP-02", "sales", "Utku Akin", EmployeeRole.SALES, "0555-000-0002", "Sales123!"));
        ctrl.registerEmployee(new Employee("EMP-03", "purchasing", "Zeynep Kaya", EmployeeRole.PURCHASING, "0555-000-0003", "Purch123!"));
        ctrl.registerEmployee(new Employee("EMP-04", "warehouse", "Ali Yilmaz", EmployeeRole.WAREHOUSE, "0555-000-0004", "Wh123!"));
        ctrl.registerEmployee(new Employee("EMP-05", "manager", "Selin Demir", EmployeeRole.MANAGER, "0555-000-0005", "Mgr123!"));

        String adminTok = ctrl.authenticate("admin", "Admin123!");

        // Categories
        ctrl.createCategory("CAT-BRK", "Brake System", "Brake pads, rotors, and calipers");
        ctrl.createCategory("CAT-ENG", "Engine", "Filters, spark plugs, and timing kits");
        ctrl.createCategory("CAT-SUS", "Suspension", "Shock absorbers and control arms");
        ctrl.createCategory("CAT-ELC", "Electrical", "Alternators, batteries, and sensors");

        // Warehouse & ShelfLocations (Composition)
        ctrl.createWarehouse("WH-01", "Aydin Central Depot", "Astis Sanayi Sitesi No:12, Aydin");
        ctrl.addShelfLocation("WH-01", "A1-R1-B1", "A1", "R1", "B1");
        ctrl.addShelfLocation("WH-01", "A1-R2-B3", "A1", "R2", "B3");
        ctrl.addShelfLocation("WH-01", "B2-R1-B1", "B2", "R1", "B1");
        ctrl.addShelfLocation("WH-01", "C1-R1-B2", "C1", "R1", "B2");

        // SpareParts
        ctrl.saveSparePart("OEM-BP-1001", "Front Ceramic Brake Pad Set", "Brembo", new BigDecimal("1450.00"), 4, 10, "CAT-BRK");
        ctrl.saveSparePart("OEM-BR-1002", "Ventilated Front Brake Rotor", "TRW", new BigDecimal("2100.00"), 14, 6, "CAT-BRK");
        ctrl.saveSparePart("OEM-OF-2001", "Synthetic Oil Filter", "Bosch", new BigDecimal("240.00"), 35, 15, "CAT-ENG");
        ctrl.saveSparePart("OEM-SP-3001", "Iridium Spark Plug Set", "NGK", new BigDecimal("680.00"), 8, null, "CAT-ENG");
        ctrl.saveSparePart("OEM-SA-4001", "Gas Front Shock Absorber", "Sachs", new BigDecimal("1850.00"), 12, 5, "CAT-SUS");
        ctrl.saveSparePart("OEM-AL-5001", "12V 120A Alternator", "Valeo", new BigDecimal("5400.00"), 6, 3, "CAT-ELC");

        ctrl.assignPartLocation("OEM-BP-1001", "A1-R1-B1");
        ctrl.assignPartLocation("OEM-BR-1002", "A1-R2-B3");
        ctrl.assignPartLocation("OEM-OF-2001", "B2-R1-B1");
        ctrl.assignPartLocation("OEM-SA-4001", "C1-R1-B2");

        // VehicleModels & Compatibility
        ctrl.createVehicleModel("VM-01", "Volkswagen", "Golf", 2020, "1.5 TSI");
        ctrl.createVehicleModel("VM-02", "Toyota", "Corolla", 2021, "1.8 Hybrid");
        ctrl.createVehicleModel("VM-03", "Renault", "Clio", 2019, "1.0 TCe");
        ctrl.createVehicleModel("VM-04", "Ford", "Focus", 2022, "1.5 EcoBlue");

        ctrl.linkPartCompatibility("OEM-BP-1001", "VM-01");
        ctrl.linkPartCompatibility("OEM-BR-1002", "VM-01");
        ctrl.linkPartCompatibility("OEM-BP-1001", "VM-02");
        ctrl.linkPartCompatibility("OEM-OF-2001", "VM-02");
        ctrl.linkPartCompatibility("OEM-OF-2001", "VM-03");
        ctrl.linkPartCompatibility("OEM-SA-4001", "VM-04");

        // Suppliers & Open PurchaseOrder
        ctrl.createSupplier("SUP-01", "Ege Otomotiv Dagitim AS", "Mert Can", "0256-222-0010", "orders@egeoto.com.tr");
        ctrl.createSupplier("SUP-02", "Anadolu Yedek Parca Ltd", "Kemal Aydin", "0256-211-0045", "satis@anadoluparca.com");

        ctrl.createPurchaseOrder(
                "PO-2026-001",
                "SUP-01",
                LocalDate.of(2026, 12, 26),
                LocalDate.of(2027, 1, 5),
                List.of(
                        new OrderLineRequest("OEM-BP-1001", 12, new BigDecimal("1100.00")),
                        new OrderLineRequest("OEM-OF-2001", 20, new BigDecimal("160.00"))
                )
        );

        // Customers & Confirmed SalesOrder
        ctrl.createCustomer("CUST-01", "Aydin Oto Tamir Servisi", CustomerType.REPAIR_WORKSHOP,
                "0256-310-4455", "servis@aydinoto.com", "3840192837");
        ctrl.createCustomer("CUST-02", "Mehmet Yildiz", CustomerType.INDIVIDUAL,
                "0532-444-1122", "mehmet.yildiz@mail.com", "");

        ctrl.createSalesOrder(
                "SO-2026-001",
                "CUST-01",
                LocalDate.of(2026, 12, 28),
                PaymentStatus.PAID,
                List.of(
                        new SalesLineRequest("OEM-BR-1002", 2, new BigDecimal("2100.00"), new BigDecimal("10")),
                        new SalesLineRequest("OEM-OF-2001", 5, new BigDecimal("240.00"), BigDecimal.ZERO)
                )
        );

        // Clear seed session so initial web clients must authenticate explicitly
        ctrl.logout(adminTok);
    }
}

package edu.adu.cse305;

import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.EmployeeRole;
import edu.adu.cse305.domain.PurchaseOrder;
import edu.adu.cse305.domain.PurchaseOrderStatus;
import edu.adu.cse305.domain.SparePart;
import edu.adu.cse305.domain.StockTransaction;
import edu.adu.cse305.domain.Supplier;
import edu.adu.cse305.domain.TransactionType;
import edu.adu.cse305.service.DomainValidationException;
import edu.adu.cse305.service.LowStockReport;
import edu.adu.cse305.service.OrderLineRequest;
import edu.adu.cse305.service.StockControlController;
import edu.adu.cse305.service.UnauthorizedAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprint #2 Acceptance Test Suite (PSI-2: US-12, US-06, US-07, US-08).
 * Verifies Procurement & Atomic Stock Receiving integrated with Sprint #1 Foundation.
 */
class Sprint2ProcurementTest {

    private StockControlController controller;
    private SparePart brakePad;
    private SparePart oilFilter;
    private SparePart sparkPlugNoThreshold;

    @BeforeEach
    void setUp() {
        controller = new StockControlController();
        controller.registerEmployee(new Employee("EMP-01", "admin", "Muhammet Furkan Ceyhan", EmployeeRole.ADMIN, "0555-000-0001", "AdminPass!1"));
        controller.registerEmployee(new Employee("EMP-02", "purchasing", "Utku Akin", EmployeeRole.PURCHASING, "0555-000-0002", "PurchPass!1"));
        controller.registerEmployee(new Employee("EMP-03", "warehouse", "Ali Yilmaz", EmployeeRole.WAREHOUSE, "0555-000-0003", "WhPass!1"));
        controller.registerEmployee(new Employee("EMP-04", "sales", "Ayse Demir", EmployeeRole.SALES, "0555-000-0004", "SalesPass!1"));

        controller.authenticate("admin", "AdminPass!1");
        controller.createCategory("CAT-BRK", "Brake System", "Brake pads and rotors");
        controller.createCategory("CAT-ENG", "Engine", "Filters and ignition");

        brakePad = controller.saveSparePart("OEM-BP-1001", "Front Brake Pad Set", "Brembo",
                new BigDecimal("1450.00"), 4, 10, "CAT-BRK");
        oilFilter = controller.saveSparePart("OEM-OF-2001", "Oil Filter", "Bosch",
                new BigDecimal("220.00"), 20, 15, "CAT-ENG");
        sparkPlugNoThreshold = controller.saveSparePart("OEM-SP-3001", "Iridium Spark Plug", "NGK",
                new BigDecimal("310.00"), 0, null, "CAT-ENG");
    }

    @Test
    @DisplayName("TC-12-01 (US-12): Full CRUD for Supplier profiles and keyword search")
    void supplierCrudAndSearchWork() {
        controller.authenticate("purchasing", "PurchPass!1");

        Supplier sup = controller.createSupplier("SUP-01", "Anadolu Oto Yedek Parca", "Kemal Kaya",
                "0256-211-0001", "orders@anadoluoto.com.tr");
        assertEquals("Anadolu Oto Yedek Parca", sup.getCompanyName());

        controller.updateSupplier("SUP-01", "Anadolu Oto AS", "Kemal Kaya",
                "0256-211-0002", "satis@anadoluoto.com.tr");
        assertEquals("Anadolu Oto AS", sup.getCompanyName());
        assertEquals(1, controller.searchSuppliers("Anadolu").size());

        controller.deleteSupplier("SUP-01");
        assertTrue(controller.searchSuppliers("Anadolu").isEmpty());
    }

    @Test
    @DisplayName("TC-12-02 (US-12): Prevents deleting a Supplier linked to an active PurchaseOrder")
    void preventsDeletingSupplierWithActivePurchaseOrder() {
        controller.authenticate("purchasing", "PurchPass!1");
        controller.createSupplier("SUP-01", "Ege Otomotiv", "Mert Can",
                "0256-222-0010", "mert@egeoto.com");

        controller.createPurchaseOrder(
                "PO-2026-001",
                "SUP-01",
                LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 26),
                List.of(new OrderLineRequest("OEM-BP-1001", 10, new BigDecimal("1100.00")))
        );

        assertThrows(DomainValidationException.class, () -> controller.deleteSupplier("SUP-01"));

        // Once fully received, order is no longer active so supplier can be deleted
        controller.authenticate("warehouse", "WhPass!1");
        controller.receivePurchaseOrderItems("PO-2026-001", Map.of("OEM-BP-1001", 10));

        controller.authenticate("purchasing", "PurchPass!1");
        assertDoesNotThrow(() -> controller.deleteSupplier("SUP-01"));
    }

    @Test
    @DisplayName("TC-06-01 (US-06): Low-stock report lists parts below threshold and flags missing thresholds separately")
    void lowStockReportSeparatesBelowThresholdAndMissingThresholds() {
        controller.authenticate("purchasing", "PurchPass!1");

        LowStockReport report = controller.getLowStockReport();
        assertEquals(1, report.getLowStockParts().size());
        assertEquals("OEM-BP-1001", report.getLowStockParts().get(0).getPartNumber());

        assertEquals(1, report.getMissingThresholdParts().size());
        assertEquals("OEM-SP-3001", report.getMissingThresholdParts().get(0).getPartNumber());
        assertFalse(sparkPlugNoThreshold.isLowStock());
        assertTrue(sparkPlugNoThreshold.hasMissingThreshold());
    }

    @Test
    @DisplayName("TC-07-01 (US-07): Create multi-line PurchaseOrder and auto-calculate totalCost")
    void createMultiLinePurchaseOrderCalculatesTotalCost() {
        controller.authenticate("purchasing", "PurchPass!1");
        controller.createSupplier("SUP-01", "Ege Otomotiv", "Mert Can",
                "0256-222-0010", "mert@egeoto.com");

        PurchaseOrder po = controller.createPurchaseOrder(
                "PO-2026-010",
                "SUP-01",
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 28),
                List.of(
                        new OrderLineRequest("OEM-BP-1001", 10, new BigDecimal("1100.00")),
                        new OrderLineRequest("OEM-OF-2001", 25, new BigDecimal("150.00"))
                )
        );

        assertEquals(PurchaseOrderStatus.OPEN, po.getStatus());
        assertEquals(2, po.getLineItems().size());
        // 10 * 1100 + 25 * 150 = 11000 + 3750 = 14750.00
        assertEquals(new BigDecimal("14750.00"), po.getTotalCost());
    }

    @Test
    @DisplayName("TC-07-02 (US-07): Rejects empty line items, invalid delivery date, and unauthorized role")
    void rejectsInvalidPurchaseOrderInputsAndUnauthorizedRole() {
        controller.authenticate("purchasing", "PurchPass!1");
        controller.createSupplier("SUP-01", "Ege Otomotiv", "Mert Can",
                "0256-222-0010", "mert@egeoto.com");

        // Empty lines
        assertThrows(DomainValidationException.class, () ->
                controller.createPurchaseOrder("PO-BAD-1", "SUP-01",
                        LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 25), List.of()));

        // expectedDeliveryDate < orderDate
        assertThrows(DomainValidationException.class, () ->
                controller.createPurchaseOrder("PO-BAD-2", "SUP-01",
                        LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 20),
                        List.of(new OrderLineRequest("OEM-BP-1001", 5, new BigDecimal("1000.00")))));

        // Sales role cannot create PurchaseOrder
        controller.authenticate("sales", "SalesPass!1");
        assertThrows(UnauthorizedAccessException.class, () ->
                controller.createPurchaseOrder("PO-BAD-3", "SUP-01",
                        LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 25),
                        List.of(new OrderLineRequest("OEM-BP-1001", 5, new BigDecimal("1000.00")))));
    }

    @Test
    @DisplayName("TC-08-01 (US-08): Partial and full receipts update stockQuantity, PO status, and log immutable StockTransactions")
    void partialAndFullReceiptsUpdateStockAndLogTransactions() {
        controller.authenticate("purchasing", "PurchPass!1");
        controller.createSupplier("SUP-01", "Ege Otomotiv", "Mert Can",
                "0256-222-0010", "mert@egeoto.com");
        PurchaseOrder po = controller.createPurchaseOrder(
                "PO-2026-020",
                "SUP-01",
                LocalDate.of(2026, 12, 22),
                LocalDate.of(2026, 12, 27),
                List.of(new OrderLineRequest("OEM-BP-1001", 10, new BigDecimal("1100.00")))
        );

        // Partial receipt: 6 of 10 (initial stock 4 -> 10, no longer below minStockLevel=10)
        controller.authenticate("warehouse", "WhPass!1");
        List<StockTransaction> tx1 = controller.receivePurchaseOrderItems("PO-2026-020", Map.of("OEM-BP-1001", 6));

        assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, po.getStatus());
        assertEquals(10, brakePad.getStockQuantity());
        assertFalse(brakePad.isLowStock());
        assertEquals(1, tx1.size());
        assertEquals(TransactionType.RECEIPT_IN, tx1.get(0).getTransactionType());
        assertEquals(6, tx1.get(0).getQuantityChanged());
        assertEquals("EMP-03", tx1.get(0).getRecordedBy().getEmployeeID());

        // Remaining receipt: 4 of 10 -> RECEIVED, stock 10 -> 14
        List<StockTransaction> tx2 = controller.receivePurchaseOrderItems("PO-2026-020", Map.of("OEM-BP-1001", 4));
        assertEquals(PurchaseOrderStatus.RECEIVED, po.getStatus());
        assertEquals(14, brakePad.getStockQuantity());
        assertEquals(1, tx2.size());
        assertEquals(2, controller.getTransactionsForPart("OEM-BP-1001").size());
    }

    @Test
    @DisplayName("TC-08-02 (US-08): Rejects negative/over-receipt quantities and preserves atomicity across multi-line batches")
    void rejectsNegativeAndOverReceiptsAtomically() {
        controller.authenticate("purchasing", "PurchPass!1");
        controller.createSupplier("SUP-01", "Ege Otomotiv", "Mert Can",
                "0256-222-0010", "mert@egeoto.com");
        PurchaseOrder po = controller.createPurchaseOrder(
                "PO-2026-030",
                "SUP-01",
                LocalDate.of(2026, 12, 22),
                LocalDate.of(2026, 12, 29),
                List.of(
                        new OrderLineRequest("OEM-BP-1001", 10, new BigDecimal("1100.00")),
                        new OrderLineRequest("OEM-OF-2001", 5, new BigDecimal("150.00"))
                )
        );

        controller.authenticate("warehouse", "WhPass!1");

        // Negative receipt rejected
        assertThrows(DomainValidationException.class, () ->
                controller.receivePurchaseOrderItems("PO-2026-030", Map.of("OEM-BP-1001", -2)));

        // Multi-line batch where line 1 is valid (5) but line 2 over-receives (6 > 5):
        // Atomicity check -> neither brakePad nor oilFilter should be mutated!
        Map<String, Integer> mixedBatch = new LinkedHashMap<>();
        mixedBatch.put("OEM-BP-1001", 5);
        mixedBatch.put("OEM-OF-2001", 6);

        assertThrows(DomainValidationException.class, () ->
                controller.receivePurchaseOrderItems("PO-2026-030", mixedBatch));

        assertEquals(4, brakePad.getStockQuantity());
        assertEquals(20, oilFilter.getStockQuantity());
        assertEquals(PurchaseOrderStatus.OPEN, po.getStatus());
        assertTrue(controller.getAllTransactions().isEmpty());
    }
}

package edu.adu.cse305;

import edu.adu.cse305.domain.Customer;
import edu.adu.cse305.domain.CustomerType;
import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.EmployeeRole;
import edu.adu.cse305.domain.PaymentStatus;
import edu.adu.cse305.domain.SalesOrder;
import edu.adu.cse305.domain.SalesOrderStatus;
import edu.adu.cse305.domain.SparePart;
import edu.adu.cse305.domain.StockTransaction;
import edu.adu.cse305.domain.TransactionType;
import edu.adu.cse305.service.DomainValidationException;
import edu.adu.cse305.service.SalesLineRequest;
import edu.adu.cse305.service.StockControlController;
import edu.adu.cse305.service.UnauthorizedAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprint #3 Acceptance & Boundary-Value Test Suite (PSI-3 / MVP: US-13, US-09, US-10).
 * Covers valid inputs, invalid inputs, and boundary values across Customer, SalesOrder, and Dispatch.
 */
class Sprint3SalesDispatchTest {

    private StockControlController controller;
    private SparePart brakePad;
    private SparePart oilFilter;

    @BeforeEach
    void setUp() {
        controller = new StockControlController();
        controller.registerEmployee(new Employee("EMP-01", "admin", "Muhammet Furkan Ceyhan", EmployeeRole.ADMIN, "0555-000-0001", "Admin123!"));
        controller.registerEmployee(new Employee("EMP-02", "sales", "Utku Akin", EmployeeRole.SALES, "0555-000-0002", "Sales123!"));
        controller.registerEmployee(new Employee("EMP-03", "warehouse", "Ali Yilmaz", EmployeeRole.WAREHOUSE, "0555-000-0003", "Wh123!"));

        controller.authenticate("admin", "Admin123!");
        controller.createCategory("CAT-BRK", "Brake System", "Braking");
        controller.createCategory("CAT-ENG", "Engine", "Engine");

        brakePad = controller.saveSparePart("OEM-BP-1001", "Front Brake Pad", "Brembo",
                new BigDecimal("1000.00"), 10, 5, "CAT-BRK");
        oilFilter = controller.saveSparePart("OEM-OF-2001", "Oil Filter", "Bosch",
                new BigDecimal("200.00"), 5, 5, "CAT-ENG");
    }

    @Test
    @DisplayName("TC-13-01 (US-13): Customer CRUD for individual & workshop profiles and keyword search")
    void customerCrudAndSearchWork() {
        controller.authenticate("sales", "Sales123!");

        Customer workshop = controller.createCustomer("CUST-01", "Aydin Oto Tamir", CustomerType.REPAIR_WORKSHOP,
                "0256-310-4455", "servis@aydinoto.com", "3840192837");
        Customer owner = controller.createCustomer("CUST-02", "Mehmet Yildiz", CustomerType.INDIVIDUAL,
                "0532-444-1122", "mehmet@mail.com", "");

        assertEquals("3840192837", workshop.getTaxNumber());
        assertEquals(1, controller.searchCustomers("3840192837").size());
        assertEquals(1, controller.searchCustomers("0532-444").size());

        controller.updateCustomer("CUST-02", "Mehmet Ali Yildiz", CustomerType.INDIVIDUAL,
                "0532-444-9999", "mehmet@mail.com", "");
        assertEquals("Mehmet Ali Yildiz", owner.getName());

        controller.deleteCustomer("CUST-02");
        assertTrue(controller.searchCustomers("Mehmet").isEmpty());
    }

    @Test
    @DisplayName("TC-13-02 (US-13): Rejects workshop without taxNumber, invalid email, and deleting customer with pending order")
    void rejectsInvalidCustomerAndActiveOrderDeletion() {
        controller.authenticate("sales", "Sales123!");

        assertThrows(DomainValidationException.class, () ->
                controller.createCustomer("CUST-BAD-1", "No Tax Garage", CustomerType.REPAIR_WORKSHOP,
                        "0256-111-2233", "garage@mail.com", ""));

        assertThrows(DomainValidationException.class, () ->
                controller.createCustomer("CUST-BAD-2", "Bad Email", CustomerType.INDIVIDUAL,
                        "0532-111-2233", "invalid-email", ""));

        controller.createCustomer("CUST-01", "Aydin Oto", CustomerType.REPAIR_WORKSHOP,
                "0256-310-4455", "servis@aydinoto.com", "1234567890");
        controller.createSalesOrder("SO-01", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(new SalesLineRequest("OEM-OF-2001", 2, new BigDecimal("200.00"), BigDecimal.ZERO)));

        assertThrows(DomainValidationException.class, () -> controller.deleteCustomer("CUST-01"));
    }

    @Test
    @DisplayName("TC-09-01 (US-09): SalesOrder discount boundary values (0%, 15%, 100%) and exact stock boundary")
    void salesOrderDiscountAndExactStockBoundariesWork() {
        controller.authenticate("sales", "Sales123!");
        controller.createCustomer("CUST-01", "Aydin Oto", CustomerType.REPAIR_WORKSHOP,
                "0256-310-4455", "servis@aydinoto.com", "1234567890");

        // Boundary: exact stockQuantity == soldQuantity (5 == 5) and 0% / 15% discounts
        SalesOrder so = controller.createSalesOrder(
                "SO-BOUND-1", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(
                        new SalesLineRequest("OEM-BP-1001", 2, new BigDecimal("1000.00"), new BigDecimal("15")),
                        new SalesLineRequest("OEM-OF-2001", 5, new BigDecimal("200.00"), BigDecimal.ZERO)
                )
        );
        // 2*1000*(0.85) = 1700.00 + 5*200*(1.0) = 1000.00 => 2700.00
        assertEquals(new BigDecimal("2700.00"), so.getTotalAmount());
        assertEquals(SalesOrderStatus.CONFIRMED, so.getStatus());

        // Boundary: 100% discount yields 0.00
        SalesOrder promo = controller.createSalesOrder(
                "SO-PROMO", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(new SalesLineRequest("OEM-BP-1001", 1, new BigDecimal("1000.00"), new BigDecimal("100")))
        );
        assertEquals(new BigDecimal("0.00"), promo.getTotalAmount());
    }

    @Test
    @DisplayName("TC-09-02 (US-09): Rejects out-of-range discounts (-1%, 101%), stock overflow (qty > stock), and empty lines")
    void rejectsInvalidSalesOrderBoundaries() {
        controller.authenticate("sales", "Sales123!");
        controller.createCustomer("CUST-01", "Aydin Oto", CustomerType.REPAIR_WORKSHOP,
                "0256-310-4455", "servis@aydinoto.com", "1234567890");

        // Boundary: stockQuantity + 1 (11 > 10)
        assertThrows(DomainValidationException.class, () ->
                controller.createSalesOrder("SO-BAD-1", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PENDING,
                        List.of(new SalesLineRequest("OEM-BP-1001", 11, new BigDecimal("1000.00"), BigDecimal.ZERO))));

        // Boundary: discountRate = 101%
        assertThrows(DomainValidationException.class, () ->
                controller.createSalesOrder("SO-BAD-2", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PENDING,
                        List.of(new SalesLineRequest("OEM-BP-1001", 1, new BigDecimal("1000.00"), new BigDecimal("101")))));

        // Boundary: discountRate = -1%
        assertThrows(DomainValidationException.class, () ->
                controller.createSalesOrder("SO-BAD-3", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PENDING,
                        List.of(new SalesLineRequest("OEM-BP-1001", 1, new BigDecimal("1000.00"), new BigDecimal("-1")))));

        // Empty lines
        assertThrows(DomainValidationException.class, () ->
                controller.createSalesOrder("SO-BAD-4", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PENDING, List.of()));
    }

    @Test
    @DisplayName("TC-10-01 (US-10): Atomic dispatch deducts stock once, logs DISPATCH_OUT StockTransaction, and blocks duplicate dispatch")
    void atomicDispatchDeductsOnceAndBlocksDuplicateDispatch() {
        controller.authenticate("sales", "Sales123!");
        controller.createCustomer("CUST-01", "Aydin Oto", CustomerType.REPAIR_WORKSHOP,
                "0256-310-4455", "servis@aydinoto.com", "1234567890");
        SalesOrder so = controller.createSalesOrder(
                "SO-DISP-1", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(new SalesLineRequest("OEM-BP-1001", 6, new BigDecimal("1000.00"), BigDecimal.ZERO))
        );

        // Sales role cannot dispatch
        assertThrows(UnauthorizedAccessException.class, () -> controller.dispatchSalesOrder("SO-DISP-1"));

        // Warehouse role dispatches successfully: stock 10 -> 4 (< minStockLevel 5 -> now low stock)
        controller.authenticate("warehouse", "Wh123!");
        List<StockTransaction> txs = controller.dispatchSalesOrder("SO-DISP-1");

        assertEquals(SalesOrderStatus.DISPATCHED, so.getStatus());
        assertEquals(4, brakePad.getStockQuantity());
        assertTrue(brakePad.isLowStock());
        assertEquals(1, txs.size());
        assertEquals(TransactionType.DISPATCH_OUT, txs.get(0).getTransactionType());
        assertEquals(-6, txs.get(0).getQuantityChanged());

        // Duplicate dispatch strictly rejected and stock untouched
        assertThrows(DomainValidationException.class, () -> controller.dispatchSalesOrder("SO-DISP-1"));
        assertEquals(4, brakePad.getStockQuantity());
    }

    @Test
    @DisplayName("TC-10-02 (US-10): Prevents negative stock atomically when a second overlapping order depletes inventory")
    void preventsNegativeStockAtomicallyAcrossOverlappingOrders() {
        controller.authenticate("sales", "Sales123!");
        controller.createCustomer("CUST-01", "Aydin Oto", CustomerType.REPAIR_WORKSHOP,
                "0256-310-4455", "servis@aydinoto.com", "1234567890");

        // Two orders both confirmed while stock=5 for oilFilter and stock=10 for brakePad
        controller.createSalesOrder("SO-A", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(new SalesLineRequest("OEM-OF-2001", 4, new BigDecimal("200.00"), BigDecimal.ZERO)));
        controller.createSalesOrder("SO-B", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(
                        new SalesLineRequest("OEM-BP-1001", 3, new BigDecimal("1000.00"), BigDecimal.ZERO),
                        new SalesLineRequest("OEM-OF-2001", 3, new BigDecimal("200.00"), BigDecimal.ZERO)
                ));

        controller.authenticate("warehouse", "Wh123!");
        controller.dispatchSalesOrder("SO-A"); // oilFilter stock: 5 -> 1
        assertEquals(1, oilFilter.getStockQuantity());

        // SO-B needs 3 brakePad (ok) AND 3 oilFilter (only 1 left) -> MUST FAIL ATOMICALLY with 0 change to brakePad!
        assertThrows(DomainValidationException.class, () -> controller.dispatchSalesOrder("SO-B"));
        assertEquals(10, brakePad.getStockQuantity());
        assertEquals(1, oilFilter.getStockQuantity());
        assertEquals(SalesOrderStatus.CONFIRMED, controller.getSalesOrder("SO-B").getStatus());
    }
}

package edu.adu.cse305;

import edu.adu.cse305.domain.CustomerType;
import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.EmployeeRole;
import edu.adu.cse305.domain.PaymentStatus;
import edu.adu.cse305.domain.PurchaseOrder;
import edu.adu.cse305.domain.SalesOrder;
import edu.adu.cse305.domain.SparePart;
import edu.adu.cse305.domain.StockTransaction;
import edu.adu.cse305.domain.TransactionType;
import edu.adu.cse305.service.AlertNotificationService;
import edu.adu.cse305.service.AuditRepository;
import edu.adu.cse305.service.DomainValidationException;
import edu.adu.cse305.service.OrderLineRequest;
import edu.adu.cse305.service.SalesLineRequest;
import edu.adu.cse305.service.StockControlController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Mockito Unit Isolation Test Suite (Assignment #5 Mandatory Requirement).
 * Isolates AuditRepository (database port) and AlertNotificationService (email/alert port)
 * using Mockito test doubles to verify controller collaborations and rollback behavior.
 */
@ExtendWith(MockitoExtension.class)
class MockitoServiceIsolationTest {

    @Mock
    private AuditRepository mockAuditRepository;

    @Mock
    private AlertNotificationService mockAlertService;

    private StockControlController controller;

    @BeforeEach
    void setUp() {
        controller = new StockControlController(mockAuditRepository, mockAlertService);
        controller.registerEmployee(new Employee("EMP-01", "admin", "Admin User", EmployeeRole.ADMIN, "0555-0001", "Admin123!"));
        controller.authenticate("admin", "Admin123!");
        controller.createCategory("CAT-BRK", "Brake System", "Braking");
        controller.saveSparePart("OEM-BP-1001", "Front Brake Pad", "Brembo",
                new BigDecimal("1450.00"), 10, 5, "CAT-BRK");
        controller.createSupplier("SUP-01", "Ege Oto", "Mert", "0256-222", "mert@ege.com");
        controller.createCustomer("CUST-01", "Aydin Tamir", CustomerType.REPAIR_WORKSHOP,
                "0256-310", "info@aydin.com", "1234567890");
    }

    @Test
    @DisplayName("MT-01: Creating PurchaseOrder notifies external AlertNotificationService once")
    void createPurchaseOrderNotifiesExternalService() {
        PurchaseOrder po = controller.createPurchaseOrder(
                "PO-MOCK-1", "SUP-01", LocalDate.of(2026, 12, 29), LocalDate.of(2027, 1, 5),
                List.of(new OrderLineRequest("OEM-BP-1001", 8, new BigDecimal("1100.00")))
        );

        verify(mockAlertService, times(1)).notifyPurchaseOrderCreated(po);
        verifyNoMoreInteractions(mockAlertService);
    }

    @Test
    @DisplayName("MT-02: Dispatching SalesOrder persists DISPATCH_OUT via AuditRepository and triggers Low-Stock Alert")
    void dispatchPersistsAuditTransactionAndTriggersLowStockAlertWhenBelowThreshold() {
        // Initial stock = 10, minStockLevel = 5 -> selling 6 leaves 4 (< 5) -> MUST trigger notifyLowStock
        SalesOrder so = controller.createSalesOrder(
                "SO-MOCK-1", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(new SalesLineRequest("OEM-BP-1001", 6, new BigDecimal("1450.00"), BigDecimal.ZERO))
        );

        controller.dispatchSalesOrder("SO-MOCK-1");

        ArgumentCaptor<StockTransaction> txCaptor = ArgumentCaptor.forClass(StockTransaction.class);
        verify(mockAuditRepository, times(1)).saveTransaction(txCaptor.capture());
        StockTransaction saved = txCaptor.getValue();
        assertEquals(TransactionType.DISPATCH_OUT, saved.getTransactionType());
        assertEquals(-6, saved.getQuantityChanged());
        assertEquals("SO-MOCK-1", saved.getReferenceOrderID());

        verify(mockAlertService, times(1)).notifyLowStock(any(SparePart.class));
        verify(mockAlertService, times(1)).notifySalesOrderDispatched(so);
    }

    @Test
    @DisplayName("MT-03: Dispatch leaving stock at exact minimumStockLevel boundary does NOT trigger Low-Stock Alert")
    void dispatchAtExactThresholdBoundaryDoesNotTriggerLowStockAlert() {
        // Initial stock = 10, minStockLevel = 5 -> selling 5 leaves 5 (5 < 5 is false!) -> NO low stock alert
        SalesOrder so = controller.createSalesOrder(
                "SO-MOCK-BOUND", "CUST-01", LocalDate.of(2026, 12, 29), PaymentStatus.PAID,
                List.of(new SalesLineRequest("OEM-BP-1001", 5, new BigDecimal("1450.00"), BigDecimal.ZERO))
        );

        controller.dispatchSalesOrder("SO-MOCK-BOUND");

        verify(mockAuditRepository, times(1)).saveTransaction(any(StockTransaction.class));
        verify(mockAlertService, never()).notifyLowStock(any());
        verify(mockAlertService, times(1)).notifySalesOrderDispatched(so);
    }

    @Test
    @DisplayName("MT-04: Failed over-receipt never writes to AuditRepository (mock verifies zero persistence)")
    void failedOverReceiptNeverWritesToAuditRepository() {
        controller.createPurchaseOrder(
                "PO-MOCK-2", "SUP-01", LocalDate.of(2026, 12, 29), LocalDate.of(2027, 1, 5),
                List.of(new OrderLineRequest("OEM-BP-1001", 5, new BigDecimal("1100.00")))
        );

        assertThrows(DomainValidationException.class, () ->
                controller.receivePurchaseOrderItems("PO-MOCK-2", Map.of("OEM-BP-1001", 6)));

        verify(mockAuditRepository, never()).saveTransaction(any());
    }

    @Test
    @DisplayName("MT-05: Stubbed AuditRepository query delegates part history lookup cleanly")
    void auditRepositoryQueryDelegatesProperly() {
        StockTransaction stubTx = mock(StockTransaction.class);
        when(mockAuditRepository.findTransactionsByPart("OEM-BP-1001")).thenReturn(List.of(stubTx));

        List<StockTransaction> history = controller.getTransactionsForPart("OEM-BP-1001");
        assertEquals(1, history.size());
        assertSame(stubTx, history.get(0));
        verify(mockAuditRepository, times(1)).findTransactionsByPart("OEM-BP-1001");
    }
}

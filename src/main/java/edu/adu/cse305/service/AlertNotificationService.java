package edu.adu.cse305.service;

import edu.adu.cse305.domain.PurchaseOrder;
import edu.adu.cse305.domain.SalesOrder;
import edu.adu.cse305.domain.SparePart;

/**
 * Port interface isolating external email/alert delivery so low-stock alerts and
 * order dispatch notifications can be verified with Mockito without external SMTP servers.
 */
public interface AlertNotificationService {
    void notifyLowStock(SparePart part);

    void notifyPurchaseOrderCreated(PurchaseOrder order);

    void notifySalesOrderDispatched(SalesOrder order);
}

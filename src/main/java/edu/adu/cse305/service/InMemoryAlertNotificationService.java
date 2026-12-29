package edu.adu.cse305.service;

import edu.adu.cse305.domain.PurchaseOrder;
import edu.adu.cse305.domain.SalesOrder;
import edu.adu.cse305.domain.SparePart;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InMemoryAlertNotificationService implements AlertNotificationService {
    private final List<String> sentNotifications = new ArrayList<>();

    @Override
    public void notifyLowStock(SparePart part) {
        sentNotifications.add("LOW_STOCK:" + part.getPartNumber() + " (" + part.getStockQuantity() + "/" + part.getMinStockLevel() + ")");
    }

    @Override
    public void notifyPurchaseOrderCreated(PurchaseOrder order) {
        sentNotifications.add("PO_CREATED:" + order.getOrderID() + " -> " + order.getSupplier().getCompanyName());
    }

    @Override
    public void notifySalesOrderDispatched(SalesOrder order) {
        sentNotifications.add("SO_DISPATCHED:" + order.getSalesOrderID() + " -> " + order.getCustomer().getName());
    }

    public List<String> getSentNotifications() {
        return Collections.unmodifiableList(sentNotifications);
    }
}

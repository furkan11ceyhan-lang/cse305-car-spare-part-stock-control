package edu.adu.cse305.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GRASP Creator & Information Expert:
 * Owns PurchaseOrderLineItem instances via Composition (1 to 1..*), computes totalCost,
 * and enforces receiving status transitions (OPEN -> PARTIALLY_RECEIVED -> RECEIVED).
 */
public class PurchaseOrder {
    private final String orderID;
    private final LocalDate orderDate;
    private final LocalDate expectedDeliveryDate;
    private PurchaseOrderStatus status;
    private BigDecimal totalCost;
    private final Supplier supplier;
    private final Employee createdBy;
    private final List<PurchaseOrderLineItem> lineItems = new ArrayList<>();

    public PurchaseOrder(String orderID, LocalDate orderDate, LocalDate expectedDeliveryDate,
                         Supplier supplier, Employee createdBy) {
        if (orderID == null || orderID.isBlank()) {
            throw new IllegalArgumentException("orderID is required");
        }
        if (orderDate == null || expectedDeliveryDate == null) {
            throw new IllegalArgumentException("orderDate and expectedDeliveryDate are required");
        }
        if (expectedDeliveryDate.isBefore(orderDate)) {
            throw new IllegalArgumentException("expectedDeliveryDate cannot precede orderDate");
        }
        if (supplier == null) {
            throw new IllegalArgumentException("Valid Supplier is required");
        }
        if (createdBy == null) {
            throw new IllegalArgumentException("Creating Employee is required");
        }
        this.orderID = orderID.trim();
        this.orderDate = orderDate;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.supplier = supplier;
        this.createdBy = createdBy;
        this.status = PurchaseOrderStatus.OPEN;
        this.totalCost = BigDecimal.ZERO;
    }

    public PurchaseOrderLineItem addLineItem(SparePart part, int orderedQuantity, BigDecimal purchaseUnitPrice) {
        if (status != PurchaseOrderStatus.OPEN) {
            throw new IllegalStateException("Cannot modify line items on order in status " + status);
        }
        if (part != null && findLineItem(part.getPartNumber()) != null) {
            throw new IllegalArgumentException("Duplicate SparePart in PurchaseOrder: " + part.getPartNumber());
        }
        PurchaseOrderLineItem item = new PurchaseOrderLineItem(part, orderedQuantity, purchaseUnitPrice);
        lineItems.add(item);
        this.totalCost = calculateTotalCost();
        return item;
    }

    public BigDecimal calculateTotalCost() {
        BigDecimal sum = BigDecimal.ZERO;
        for (PurchaseOrderLineItem item : lineItems) {
            sum = sum.add(item.getLineSubtotal());
        }
        return sum;
    }

    public PurchaseOrderLineItem findLineItem(String partNumber) {
        if (partNumber == null) {
            return null;
        }
        String normalized = partNumber.trim().toUpperCase();
        for (PurchaseOrderLineItem item : lineItems) {
            if (item.getSparePart().getPartNumber().equals(normalized)) {
                return item;
            }
        }
        return null;
    }

    public void validateReceipt(String partNumber, int receivedQuantity) {
        if (!isActive()) {
            throw new IllegalStateException("PurchaseOrder " + orderID + " is not open for receiving (status: " + status + ")");
        }
        PurchaseOrderLineItem item = findLineItem(partNumber);
        if (item == null) {
            throw new IllegalArgumentException("Part " + partNumber + " is not part of PurchaseOrder " + orderID);
        }
        item.validateReceipt(receivedQuantity);
    }

    public PurchaseOrderLineItem recordReceipt(String partNumber, int receivedQuantity) {
        validateReceipt(partNumber, receivedQuantity);
        PurchaseOrderLineItem item = findLineItem(partNumber);
        item.applyReceipt(receivedQuantity);
        refreshStatus();
        return item;
    }

    private void refreshStatus() {
        boolean allReceived = !lineItems.isEmpty();
        boolean anyReceived = false;
        for (PurchaseOrderLineItem item : lineItems) {
            if (item.getReceivedQuantity() > 0) {
                anyReceived = true;
            }
            if (!item.isFullyReceived()) {
                allReceived = false;
            }
        }
        if (allReceived) {
            this.status = PurchaseOrderStatus.RECEIVED;
        } else if (anyReceived) {
            this.status = PurchaseOrderStatus.PARTIALLY_RECEIVED;
        }
    }

    public boolean isActive() {
        return status == PurchaseOrderStatus.OPEN || status == PurchaseOrderStatus.PARTIALLY_RECEIVED;
    }

    public String getOrderID() {
        return orderID;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public LocalDate getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public PurchaseOrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public Employee getCreatedBy() {
        return createdBy;
    }

    public List<PurchaseOrderLineItem> getLineItems() {
        return Collections.unmodifiableList(lineItems);
    }
}

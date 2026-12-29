package edu.adu.cse305.domain;

import java.math.BigDecimal;

/**
 * Composed part of PurchaseOrder (1 to 1..* Composition).
 * Tracks orderedQuantity, purchaseUnitPrice, and cumulative receivedQuantity for partial/full receipts.
 */
public class PurchaseOrderLineItem {
    private final SparePart sparePart;
    private final int orderedQuantity;
    private int receivedQuantity;
    private final BigDecimal purchaseUnitPrice;

    public PurchaseOrderLineItem(SparePart sparePart, int orderedQuantity, BigDecimal purchaseUnitPrice) {
        if (sparePart == null) {
            throw new IllegalArgumentException("SparePart is required for line item");
        }
        if (orderedQuantity <= 0) {
            throw new IllegalArgumentException("orderedQuantity must be positive");
        }
        if (purchaseUnitPrice == null || purchaseUnitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("purchaseUnitPrice must be non-negative");
        }
        this.sparePart = sparePart;
        this.orderedQuantity = orderedQuantity;
        this.receivedQuantity = 0;
        this.purchaseUnitPrice = purchaseUnitPrice;
    }

    public BigDecimal getLineSubtotal() {
        return purchaseUnitPrice.multiply(BigDecimal.valueOf(orderedQuantity));
    }

    public int getRemainingQuantity() {
        return orderedQuantity - receivedQuantity;
    }

    public void validateReceipt(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Received quantity must be positive for " + sparePart.getPartNumber());
        }
        if (quantity > getRemainingQuantity()) {
            throw new IllegalArgumentException(
                    "Over-receipt rejected for " + sparePart.getPartNumber()
                            + ": requested " + quantity + ", remaining " + getRemainingQuantity());
        }
    }

    public void applyReceipt(int quantity) {
        validateReceipt(quantity);
        this.receivedQuantity += quantity;
    }

    public boolean isFullyReceived() {
        return receivedQuantity == orderedQuantity;
    }

    public SparePart getSparePart() {
        return sparePart;
    }

    public int getOrderedQuantity() {
        return orderedQuantity;
    }

    public int getReceivedQuantity() {
        return receivedQuantity;
    }

    public BigDecimal getPurchaseUnitPrice() {
        return purchaseUnitPrice;
    }
}

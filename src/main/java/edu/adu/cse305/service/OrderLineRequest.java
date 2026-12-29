package edu.adu.cse305.service;

import java.math.BigDecimal;

public final class OrderLineRequest {
    private final String partNumber;
    private final int orderedQuantity;
    private final BigDecimal purchaseUnitPrice;

    public OrderLineRequest(String partNumber, int orderedQuantity, BigDecimal purchaseUnitPrice) {
        this.partNumber = partNumber;
        this.orderedQuantity = orderedQuantity;
        this.purchaseUnitPrice = purchaseUnitPrice;
    }

    public String getPartNumber() {
        return partNumber;
    }

    public int getOrderedQuantity() {
        return orderedQuantity;
    }

    public BigDecimal getPurchaseUnitPrice() {
        return purchaseUnitPrice;
    }
}

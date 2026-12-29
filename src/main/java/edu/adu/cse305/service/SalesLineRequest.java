package edu.adu.cse305.service;

import java.math.BigDecimal;

public final class SalesLineRequest {
    private final String partNumber;
    private final int soldQuantity;
    private final BigDecimal sellingPrice;
    private final BigDecimal discountRate;

    public SalesLineRequest(String partNumber, int soldQuantity,
                            BigDecimal sellingPrice, BigDecimal discountRate) {
        this.partNumber = partNumber;
        this.soldQuantity = soldQuantity;
        this.sellingPrice = sellingPrice;
        this.discountRate = discountRate == null ? BigDecimal.ZERO : discountRate;
    }

    public String getPartNumber() {
        return partNumber;
    }

    public int getSoldQuantity() {
        return soldQuantity;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public BigDecimal getDiscountRate() {
        return discountRate;
    }
}

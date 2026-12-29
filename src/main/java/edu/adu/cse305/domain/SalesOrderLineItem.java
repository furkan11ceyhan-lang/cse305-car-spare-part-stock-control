package edu.adu.cse305.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Composed part of SalesOrder (1 to 1..* Composition).
 * Computes discounted line totals and validates stock availability per line.
 */
public class SalesOrderLineItem {
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final SparePart sparePart;
    private final int soldQuantity;
    private final BigDecimal sellingPrice;
    private final BigDecimal discountRate; // percentage 0..100

    public SalesOrderLineItem(SparePart sparePart, int soldQuantity,
                              BigDecimal sellingPrice, BigDecimal discountRate) {
        if (sparePart == null) {
            throw new IllegalArgumentException("SparePart is required for sales line item");
        }
        if (soldQuantity <= 0) {
            throw new IllegalArgumentException("soldQuantity must be positive");
        }
        if (sellingPrice == null || sellingPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("sellingPrice must be non-negative");
        }
        BigDecimal rate = discountRate == null ? BigDecimal.ZERO : discountRate;
        if (rate.compareTo(BigDecimal.ZERO) < 0 || rate.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("discountRate must be between 0 and 100");
        }
        this.sparePart = sparePart;
        this.soldQuantity = soldQuantity;
        this.sellingPrice = sellingPrice;
        this.discountRate = rate;
    }

    public BigDecimal getLineTotal() {
        BigDecimal gross = sellingPrice.multiply(BigDecimal.valueOf(soldQuantity));
        BigDecimal multiplier = HUNDRED.subtract(discountRate).divide(HUNDRED, 6, RoundingMode.HALF_UP);
        return gross.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean hasSufficientStock() {
        return sparePart.getStockQuantity() >= soldQuantity;
    }

    public SparePart getSparePart() {
        return sparePart;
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

package edu.adu.cse305.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GRASP Creator & Information Expert (honoring Sprint #2 Action Item AI-05 & AI-06):
 * Owns SalesOrderLineItem records via Composition (1 to 1..*), calculates discounted totalAmount,
 * validates stock availability, and guards against duplicate dispatch.
 */
public class SalesOrder {
    private final String salesOrderID;
    private final LocalDate saleDate;
    private BigDecimal totalAmount;
    private PaymentStatus paymentStatus;
    private SalesOrderStatus status;
    private final Customer customer;
    private final Employee processedBy;
    private final List<SalesOrderLineItem> lineItems = new ArrayList<>();

    public SalesOrder(String salesOrderID, LocalDate saleDate, PaymentStatus paymentStatus,
                      Customer customer, Employee processedBy) {
        if (salesOrderID == null || salesOrderID.isBlank()) {
            throw new IllegalArgumentException("salesOrderID is required");
        }
        if (saleDate == null) {
            throw new IllegalArgumentException("saleDate is required");
        }
        if (paymentStatus == null) {
            throw new IllegalArgumentException("paymentStatus is required");
        }
        if (customer == null) {
            throw new IllegalArgumentException("Valid Customer is required");
        }
        if (processedBy == null) {
            throw new IllegalArgumentException("Processing Employee is required");
        }
        this.salesOrderID = salesOrderID.trim();
        this.saleDate = saleDate;
        this.paymentStatus = paymentStatus;
        this.customer = customer;
        this.processedBy = processedBy;
        this.status = SalesOrderStatus.CONFIRMED;
        this.totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public SalesOrderLineItem addLineItem(SparePart part, int soldQuantity,
                                          BigDecimal sellingPrice, BigDecimal discountRate) {
        if (status != SalesOrderStatus.CONFIRMED) {
            throw new IllegalStateException("Cannot modify line items on SalesOrder in status " + status);
        }
        if (part != null && findLineItem(part.getPartNumber()) != null) {
            throw new IllegalArgumentException("Duplicate SparePart in SalesOrder: " + part.getPartNumber());
        }
        SalesOrderLineItem item = new SalesOrderLineItem(part, soldQuantity, sellingPrice, discountRate);
        if (!item.hasSufficientStock()) {
            throw new IllegalStateException(
                    "Insufficient stock for " + part.getPartNumber()
                            + ": available " + part.getStockQuantity() + ", requested " + soldQuantity);
        }
        lineItems.add(item);
        this.totalAmount = calculateTotalAmount();
        return item;
    }

    public BigDecimal calculateTotalAmount() {
        BigDecimal sum = BigDecimal.ZERO;
        for (SalesOrderLineItem item : lineItems) {
            sum = sum.add(item.getLineTotal());
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    public SalesOrderLineItem findLineItem(String partNumber) {
        if (partNumber == null) {
            return null;
        }
        String normalized = partNumber.trim().toUpperCase();
        for (SalesOrderLineItem item : lineItems) {
            if (item.getSparePart().getPartNumber().equals(normalized)) {
                return item;
            }
        }
        return null;
    }

    /**
     * Phase 1 atomicity check before dispatching (honoring AI-06):
     * Blocks duplicate dispatch and verifies stock availability on every line before any stock deduction.
     */
    public void validateDispatchEligibility() {
        if (status == SalesOrderStatus.DISPATCHED) {
            throw new IllegalStateException("SalesOrder " + salesOrderID + " has already been dispatched");
        }
        if (status == SalesOrderStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled SalesOrder " + salesOrderID + " cannot be dispatched");
        }
        if (lineItems.isEmpty()) {
            throw new IllegalStateException("SalesOrder " + salesOrderID + " has no line items to dispatch");
        }
        for (SalesOrderLineItem item : lineItems) {
            if (!item.hasSufficientStock()) {
                throw new IllegalStateException(
                        "Insufficient stock to dispatch " + item.getSparePart().getPartNumber()
                                + ": available " + item.getSparePart().getStockQuantity()
                                + ", required " + item.getSoldQuantity());
            }
        }
    }

    public void markDispatched() {
        this.status = SalesOrderStatus.DISPATCHED;
    }

    public void updatePaymentStatus(PaymentStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("paymentStatus cannot be null");
        }
        this.paymentStatus = newStatus;
    }

    public String getSalesOrderID() {
        return salesOrderID;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public SalesOrderStatus getStatus() {
        return status;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Employee getProcessedBy() {
        return processedBy;
    }

    public List<SalesOrderLineItem> getLineItems() {
        return Collections.unmodifiableList(lineItems);
    }
}

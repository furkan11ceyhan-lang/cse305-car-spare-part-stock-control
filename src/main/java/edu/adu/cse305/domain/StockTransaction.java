package edu.adu.cse305.domain;

import java.time.LocalDateTime;

/**
 * Immutable audit record for every stock movement (receipt, dispatch, or adjustment).
 */
public final class StockTransaction {
    private final String transactionID;
    private final LocalDateTime transactionDate;
    private final TransactionType transactionType;
    private final int quantityChanged;
    private final String referenceOrderID;
    private final SparePart sparePart;
    private final Employee recordedBy;

    public StockTransaction(String transactionID, LocalDateTime transactionDate,
                            TransactionType transactionType, int quantityChanged,
                            String referenceOrderID, SparePart sparePart, Employee recordedBy) {
        if (transactionID == null || transactionID.isBlank()) {
            throw new IllegalArgumentException("transactionID is required");
        }
        if (transactionDate == null || transactionType == null) {
            throw new IllegalArgumentException("transactionDate and transactionType are required");
        }
        if (quantityChanged == 0) {
            throw new IllegalArgumentException("quantityChanged cannot be zero");
        }
        if (sparePart == null || recordedBy == null) {
            throw new IllegalArgumentException("sparePart and recordedBy are required");
        }
        this.transactionID = transactionID.trim();
        this.transactionDate = transactionDate;
        this.transactionType = transactionType;
        this.quantityChanged = quantityChanged;
        this.referenceOrderID = referenceOrderID == null ? "" : referenceOrderID.trim();
        this.sparePart = sparePart;
        this.recordedBy = recordedBy;
    }

    public String getTransactionID() {
        return transactionID;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public int getQuantityChanged() {
        return quantityChanged;
    }

    public String getReferenceOrderID() {
        return referenceOrderID;
    }

    public SparePart getSparePart() {
        return sparePart;
    }

    public Employee getRecordedBy() {
        return recordedBy;
    }
}

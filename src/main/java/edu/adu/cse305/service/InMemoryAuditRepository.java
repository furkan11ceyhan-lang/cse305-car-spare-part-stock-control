package edu.adu.cse305.service;

import edu.adu.cse305.domain.StockTransaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InMemoryAuditRepository implements AuditRepository {
    private final List<StockTransaction> transactions = new ArrayList<>();

    @Override
    public void saveTransaction(StockTransaction transaction) {
        transactions.add(transaction);
    }

    @Override
    public List<StockTransaction> findAllTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    @Override
    public List<StockTransaction> findTransactionsByPart(String partNumber) {
        List<StockTransaction> result = new ArrayList<>();
        String normalized = partNumber == null ? "" : partNumber.trim().toUpperCase();
        for (StockTransaction tx : transactions) {
            if (tx.getSparePart().getPartNumber().equals(normalized)) {
                result.add(tx);
            }
        }
        return Collections.unmodifiableList(result);
    }
}

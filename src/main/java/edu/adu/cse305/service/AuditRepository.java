package edu.adu.cse305.service;

import edu.adu.cse305.domain.StockTransaction;

import java.util.List;

/**
 * Port interface isolating audit/database persistence of StockTransaction records
 * so business logic can be unit-tested independently using Mockito test doubles.
 */
public interface AuditRepository {
    void saveTransaction(StockTransaction transaction);

    List<StockTransaction> findAllTransactions();

    List<StockTransaction> findTransactionsByPart(String partNumber);
}

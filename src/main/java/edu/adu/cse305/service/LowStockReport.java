package edu.adu.cse305.service;

import edu.adu.cse305.domain.SparePart;

import java.util.Collections;
import java.util.List;

/**
 * Value object separating parts below minimumStockLevel from parts whose threshold is unset (null).
 */
public final class LowStockReport {
    private final List<SparePart> lowStockParts;
    private final List<SparePart> missingThresholdParts;

    public LowStockReport(List<SparePart> lowStockParts, List<SparePart> missingThresholdParts) {
        this.lowStockParts = Collections.unmodifiableList(lowStockParts);
        this.missingThresholdParts = Collections.unmodifiableList(missingThresholdParts);
    }

    public List<SparePart> getLowStockParts() {
        return lowStockParts;
    }

    public List<SparePart> getMissingThresholdParts() {
        return missingThresholdParts;
    }
}

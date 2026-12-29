package edu.adu.cse305.domain;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * GRASP Information Expert: SparePart owns keyword matching, location assignment,
 * vehicle compatibility linking, stock mutation invariants, and low-stock evaluation.
 */
public class SparePart {
    private final String partNumber;
    private String name;
    private String brand;
    private BigDecimal unitPrice;
    private int stockQuantity;
    private Integer minStockLevel;
    private boolean archived;
    private Category category;
    private ShelfLocation location;
    private final Set<VehicleModel> compatibleVehicles = new LinkedHashSet<>();

    public SparePart(String partNumber, String name, String brand, BigDecimal unitPrice,
                     int stockQuantity, Integer minStockLevel, Category category) {
        if (partNumber == null || partNumber.isBlank()) {
            throw new IllegalArgumentException("OEM partNumber is required");
        }
        validateCoreFields(name, brand, unitPrice, stockQuantity, minStockLevel, category);
        this.partNumber = partNumber.trim().toUpperCase();
        this.name = name.trim();
        this.brand = brand.trim();
        this.unitPrice = unitPrice;
        this.stockQuantity = stockQuantity;
        this.minStockLevel = minStockLevel;
        this.category = category;
        this.archived = false;
    }

    private static void validateCoreFields(String name, String brand, BigDecimal unitPrice,
                                           int stockQuantity, Integer minStockLevel, Category category) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("SparePart name is required");
        }
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("SparePart brand is required");
        }
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("unitPrice must be non-negative");
        }
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("stockQuantity must be non-negative");
        }
        if (minStockLevel != null && minStockLevel < 0) {
            throw new IllegalArgumentException("minimumStockLevel must be non-negative when specified");
        }
        if (category == null) {
            throw new IllegalArgumentException("SparePart must belong to a valid Category");
        }
    }

    public void updateDetails(String name, String brand, BigDecimal unitPrice,
                              Integer minStockLevel, Category category) {
        validateCoreFields(name, brand, unitPrice, this.stockQuantity, minStockLevel, category);
        this.name = name.trim();
        this.brand = brand.trim();
        this.unitPrice = unitPrice;
        this.minStockLevel = minStockLevel;
        this.category = category;
    }

    public void archive() {
        this.archived = true;
    }

    public void assignLocation(ShelfLocation loc) {
        if (loc == null) {
            throw new IllegalArgumentException("ShelfLocation cannot be null");
        }
        this.location = loc;
    }

    public void addCompatibleVehicle(VehicleModel vm) {
        if (vm == null) {
            throw new IllegalArgumentException("VehicleModel cannot be null");
        }
        this.compatibleVehicles.add(vm);
    }

    public boolean matchesKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String kw = keyword.trim().toLowerCase();
        return partNumber.toLowerCase().contains(kw)
                || name.toLowerCase().contains(kw)
                || brand.toLowerCase().contains(kw);
    }

    public boolean isLowStock() {
        return !archived && minStockLevel != null && stockQuantity < minStockLevel;
    }

    public boolean hasMissingThreshold() {
        return !archived && minStockLevel == null;
    }

    public void increaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Incoming stock quantity must be positive");
        }
        this.stockQuantity += quantity;
    }

    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Outgoing stock quantity must be positive");
        }
        if (this.stockQuantity < quantity) {
            throw new IllegalStateException("Insufficient stock for part " + partNumber);
        }
        this.stockQuantity -= quantity;
    }

    public String getPartNumber() {
        return partNumber;
    }

    public String getName() {
        return name;
    }

    public String getBrand() {
        return brand;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public Integer getMinStockLevel() {
        return minStockLevel;
    }

    public boolean isArchived() {
        return archived;
    }

    public Category getCategory() {
        return category;
    }

    public ShelfLocation getLocation() {
        return location;
    }

    public Set<VehicleModel> getCompatibleVehicles() {
        return Collections.unmodifiableSet(compatibleVehicles);
    }
}

package edu.adu.cse305.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GRASP Creator: Warehouse owns and instantiates ShelfLocation records via Composition (1 to 1..*).
 */
public class Warehouse {
    private final String warehouseID;
    private final String name;
    private final String address;
    private final List<ShelfLocation> shelves = new ArrayList<>();

    public Warehouse(String warehouseID, String name, String address) {
        if (warehouseID == null || warehouseID.isBlank()) {
            throw new IllegalArgumentException("warehouseID is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Warehouse name is required");
        }
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Warehouse address is required");
        }
        this.warehouseID = warehouseID.trim();
        this.name = name.trim();
        this.address = address.trim();
    }

    public ShelfLocation addShelfLocation(String locationCode, String aisle, String rack, String binNumber) {
        String normalized = locationCode == null ? "" : locationCode.trim().toUpperCase();
        if (findLocation(normalized) != null) {
            throw new IllegalArgumentException("Duplicate locationCode in warehouse: " + normalized);
        }
        ShelfLocation shelf = new ShelfLocation(normalized, aisle, rack, binNumber);
        shelves.add(shelf);
        return shelf;
    }

    public ShelfLocation findLocation(String locationCode) {
        if (locationCode == null || locationCode.isBlank()) {
            return null;
        }
        String target = locationCode.trim().toUpperCase();
        for (ShelfLocation shelf : shelves) {
            if (shelf.getLocationCode().equals(target)) {
                return shelf;
            }
        }
        return null;
    }

    public String getWarehouseID() {
        return warehouseID;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public List<ShelfLocation> getShelves() {
        return Collections.unmodifiableList(shelves);
    }
}

package edu.adu.cse305.domain;

public class ShelfLocation {
    private final String locationCode;
    private final String aisle;
    private final String rack;
    private final String binNumber;

    public ShelfLocation(String locationCode, String aisle, String rack, String binNumber) {
        if (locationCode == null || locationCode.isBlank()) {
            throw new IllegalArgumentException("locationCode is required");
        }
        if (aisle == null || aisle.isBlank() || rack == null || rack.isBlank() || binNumber == null || binNumber.isBlank()) {
            throw new IllegalArgumentException("aisle, rack, and binNumber are required");
        }
        this.locationCode = locationCode.trim().toUpperCase();
        this.aisle = aisle.trim();
        this.rack = rack.trim();
        this.binNumber = binNumber.trim();
    }

    public String formatCoordinates() {
        return String.format("%s (Aisle %s / Rack %s / Bin %s)", locationCode, aisle, rack, binNumber);
    }

    public String getLocationCode() {
        return locationCode;
    }

    public String getAisle() {
        return aisle;
    }

    public String getRack() {
        return rack;
    }

    public String getBinNumber() {
        return binNumber;
    }
}

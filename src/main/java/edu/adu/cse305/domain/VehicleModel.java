package edu.adu.cse305.domain;

import java.util.Objects;

public class VehicleModel {
    private final String modelID;
    private final String make;
    private final String modelName;
    private final int productionYear;
    private final String engineType;

    public VehicleModel(String modelID, String make, String modelName, int productionYear, String engineType) {
        if (modelID == null || modelID.isBlank()) {
            throw new IllegalArgumentException("modelID is required");
        }
        if (make == null || make.isBlank() || modelName == null || modelName.isBlank()) {
            throw new IllegalArgumentException("make and modelName are required");
        }
        if (productionYear < 1950 || productionYear > 2100) {
            throw new IllegalArgumentException("Invalid productionYear: " + productionYear);
        }
        if (engineType == null || engineType.isBlank()) {
            throw new IllegalArgumentException("engineType is required");
        }
        this.modelID = modelID.trim();
        this.make = make.trim();
        this.modelName = modelName.trim();
        this.productionYear = productionYear;
        this.engineType = engineType.trim();
    }

    public boolean matchesFilter(String makeFilter, String modelFilter, Integer yearFilter, String engineFilter) {
        if (makeFilter != null && !makeFilter.isBlank()
                && !this.make.toLowerCase().contains(makeFilter.trim().toLowerCase())) {
            return false;
        }
        if (modelFilter != null && !modelFilter.isBlank()
                && !this.modelName.toLowerCase().contains(modelFilter.trim().toLowerCase())) {
            return false;
        }
        if (yearFilter != null && this.productionYear != yearFilter) {
            return false;
        }
        if (engineFilter != null && !engineFilter.isBlank()
                && !this.engineType.toLowerCase().contains(engineFilter.trim().toLowerCase())) {
            return false;
        }
        return true;
    }

    public String getModelID() {
        return modelID;
    }

    public String getMake() {
        return make;
    }

    public String getModelName() {
        return modelName;
    }

    public int getProductionYear() {
        return productionYear;
    }

    public String getEngineType() {
        return engineType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VehicleModel that)) return false;
        return Objects.equals(modelID, that.modelID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(modelID);
    }
}

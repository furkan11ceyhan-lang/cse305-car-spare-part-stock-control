package edu.adu.cse305.service;

import edu.adu.cse305.domain.Category;
import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.ShelfLocation;
import edu.adu.cse305.domain.SparePart;
import edu.adu.cse305.domain.VehicleModel;
import edu.adu.cse305.domain.Warehouse;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * GRASP Controller: Single facade receiving all system events from SSDs
 * and delegating domain logic to Information Expert / Creator classes.
 */
public class StockControlController {
    private final Map<String, Employee> employeesByUsername = new LinkedHashMap<>();
    private final Map<String, Category> categoriesById = new LinkedHashMap<>();
    private final Map<String, SparePart> sparePartsByNumber = new LinkedHashMap<>();
    private final Map<String, VehicleModel> vehicleModelsById = new LinkedHashMap<>();
    private final Map<String, Warehouse> warehousesById = new LinkedHashMap<>();
    private final Map<String, ShelfLocation> locationsByCode = new LinkedHashMap<>();

    private Employee currentSession;
    private String currentSessionToken;

    public void registerEmployee(Employee employee) {
        if (employee == null) {
            throw new DomainValidationException("Employee cannot be null");
        }
        if (employeesByUsername.containsKey(employee.getUsername())) {
            throw new DomainValidationException("Duplicate username: " + employee.getUsername());
        }
        employeesByUsername.put(employee.getUsername(), employee);
    }

    public String authenticate(String username, String password) {
        if (username == null || password == null) {
            throw new UnauthorizedAccessException("Invalid credentials");
        }
        Employee employee = employeesByUsername.get(username.trim().toLowerCase());
        if (employee == null || !employee.verifyPassword(password)) {
            throw new UnauthorizedAccessException("Invalid credentials");
        }
        this.currentSession = employee;
        this.currentSessionToken = "SESS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return this.currentSessionToken;
    }

    public boolean authorize(Employee employee, String operationName) {
        return employee != null && employee.hasPermission(operationName);
    }

    protected void requirePermission(String operationName) {
        if (currentSession == null) {
            throw new UnauthorizedAccessException("Authentication required");
        }
        if (!authorize(currentSession, operationName)) {
            throw new UnauthorizedAccessException("Insufficient role privileges for " + operationName);
        }
    }

    public Employee getCurrentSession() {
        return currentSession;
    }

    public String getCurrentSessionToken() {
        return currentSessionToken;
    }

    public Category createCategory(String categoryID, String name, String description) {
        requirePermission("MANAGE_CATALOGUE");
        if (categoriesById.containsKey(categoryID)) {
            throw new DomainValidationException("Duplicate categoryID: " + categoryID);
        }
        for (Category existing : categoriesById.values()) {
            if (existing.getName().equalsIgnoreCase(name)) {
                throw new DomainValidationException("Duplicate category name: " + name);
            }
        }
        Category category = new Category(categoryID, name, description);
        categoriesById.put(category.getCategoryID(), category);
        return category;
    }

    public Category selectCategory(String categoryID) {
        requirePermission("SEARCH_CATALOGUE");
        Category category = categoriesById.get(categoryID);
        if (category == null) {
            throw new DomainValidationException("Category not found: " + categoryID);
        }
        return category;
    }

    public SparePart saveSparePart(String partNumber, String name, String brand,
                                   BigDecimal unitPrice, int stockQty, Integer minStockLevel, String categoryID) {
        requirePermission("MANAGE_CATALOGUE");
        String normalized = partNumber == null ? "" : partNumber.trim().toUpperCase();
        if (sparePartsByNumber.containsKey(normalized)) {
            throw new DomainValidationException("Duplicate OEM partNumber: " + normalized);
        }
        Category category = selectCategory(categoryID);
        try {
            SparePart part = new SparePart(normalized, name, brand, unitPrice, stockQty, minStockLevel, category);
            sparePartsByNumber.put(part.getPartNumber(), part);
            return part;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    public SparePart updateSparePart(String partNumber, String name, String brand,
                                     BigDecimal unitPrice, Integer minStockLevel, String categoryID) {
        requirePermission("MANAGE_CATALOGUE");
        SparePart part = requireSparePart(partNumber);
        Category category = selectCategory(categoryID);
        try {
            part.updateDetails(name, brand, unitPrice, minStockLevel, category);
            return part;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    public void archiveSparePart(String partNumber) {
        requirePermission("MANAGE_CATALOGUE");
        SparePart part = requireSparePart(partNumber);
        part.archive();
    }

    public List<SparePart> searchSpareParts(String keyword) {
        requirePermission("SEARCH_CATALOGUE");
        List<SparePart> results = new ArrayList<>();
        for (SparePart part : sparePartsByNumber.values()) {
            if (!part.isArchived() && part.matchesKeyword(keyword)) {
                results.add(part);
            }
        }
        return results;
    }

    public List<SparePart> filterSpareParts(String categoryID, String brand) {
        requirePermission("SEARCH_CATALOGUE");
        List<SparePart> results = new ArrayList<>();
        for (SparePart part : sparePartsByNumber.values()) {
            if (part.isArchived()) {
                continue;
            }
            boolean catOk = (categoryID == null || categoryID.isBlank())
                    || part.getCategory().getCategoryID().equals(categoryID);
            boolean brandOk = (brand == null || brand.isBlank())
                    || part.getBrand().equalsIgnoreCase(brand.trim());
            if (catOk && brandOk) {
                results.add(part);
            }
        }
        return results;
    }

    public VehicleModel createVehicleModel(String modelID, String make, String modelName,
                                           int productionYear, String engineType) {
        requirePermission("MANAGE_COMPATIBILITY");
        if (vehicleModelsById.containsKey(modelID)) {
            throw new DomainValidationException("Duplicate modelID: " + modelID);
        }
        try {
            VehicleModel vm = new VehicleModel(modelID, make, modelName, productionYear, engineType);
            vehicleModelsById.put(vm.getModelID(), vm);
            return vm;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    public List<VehicleModel> searchVehicleModels(String make, String modelName,
                                                  Integer productionYear, String engineType) {
        requirePermission("SEARCH_CATALOGUE");
        List<VehicleModel> results = new ArrayList<>();
        for (VehicleModel vm : vehicleModelsById.values()) {
            if (vm.matchesFilter(make, modelName, productionYear, engineType)) {
                results.add(vm);
            }
        }
        return results;
    }

    public void linkPartCompatibility(String partNumber, String modelID) {
        requirePermission("MANAGE_COMPATIBILITY");
        SparePart part = requireSparePart(partNumber);
        VehicleModel vm = vehicleModelsById.get(modelID);
        if (vm == null) {
            throw new DomainValidationException("VehicleModel not found: " + modelID);
        }
        part.addCompatibleVehicle(vm);
    }

    public List<SparePart> getCompatibleParts(String modelID) {
        requirePermission("SEARCH_CATALOGUE");
        VehicleModel vm = vehicleModelsById.get(modelID);
        if (vm == null) {
            throw new DomainValidationException("VehicleModel not found: " + modelID);
        }
        List<SparePart> results = new ArrayList<>();
        for (SparePart part : sparePartsByNumber.values()) {
            if (!part.isArchived() && part.getCompatibleVehicles().contains(vm)) {
                results.add(part);
            }
        }
        return results;
    }

    public Warehouse createWarehouse(String warehouseID, String name, String address) {
        requirePermission("MANAGE_WAREHOUSE");
        if (warehousesById.containsKey(warehouseID)) {
            throw new DomainValidationException("Duplicate warehouseID: " + warehouseID);
        }
        Warehouse warehouse = new Warehouse(warehouseID, name, address);
        warehousesById.put(warehouse.getWarehouseID(), warehouse);
        return warehouse;
    }

    public ShelfLocation addShelfLocation(String warehouseID, String locationCode,
                                          String aisle, String rack, String binNumber) {
        requirePermission("MANAGE_WAREHOUSE");
        Warehouse warehouse = warehousesById.get(warehouseID);
        if (warehouse == null) {
            throw new DomainValidationException("Warehouse not found: " + warehouseID);
        }
        String normalized = locationCode == null ? "" : locationCode.trim().toUpperCase();
        if (locationsByCode.containsKey(normalized)) {
            throw new DomainValidationException("Duplicate locationCode: " + normalized);
        }
        try {
            ShelfLocation shelf = warehouse.addShelfLocation(normalized, aisle, rack, binNumber);
            locationsByCode.put(shelf.getLocationCode(), shelf);
            return shelf;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    public String assignPartLocation(String partNumber, String locationCode) {
        requirePermission("MANAGE_WAREHOUSE");
        SparePart part = requireSparePart(partNumber);
        ShelfLocation shelf = locationsByCode.get(locationCode == null ? "" : locationCode.trim().toUpperCase());
        if (shelf == null) {
            throw new DomainValidationException("ShelfLocation not found: " + locationCode);
        }
        part.assignLocation(shelf);
        return shelf.formatCoordinates();
    }

    public String lookupPartLocation(String partNumber) {
        requirePermission("SEARCH_CATALOGUE");
        SparePart part = requireSparePart(partNumber);
        return part.getLocation() == null ? "UNASSIGNED" : part.getLocation().formatCoordinates();
    }

    protected SparePart requireSparePart(String partNumber) {
        String normalized = partNumber == null ? "" : partNumber.trim().toUpperCase();
        SparePart part = sparePartsByNumber.get(normalized);
        if (part == null) {
            throw new DomainValidationException("SparePart not found: " + normalized);
        }
        return part;
    }

    protected Map<String, SparePart> getSparePartsStore() {
        return sparePartsByNumber;
    }
}

package edu.adu.cse305.service;

import edu.adu.cse305.domain.Category;
import edu.adu.cse305.domain.Customer;
import edu.adu.cse305.domain.CustomerType;
import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.PaymentStatus;
import edu.adu.cse305.domain.PurchaseOrder;
import edu.adu.cse305.domain.PurchaseOrderLineItem;
import edu.adu.cse305.domain.SalesOrder;
import edu.adu.cse305.domain.SalesOrderLineItem;
import edu.adu.cse305.domain.SalesOrderStatus;
import edu.adu.cse305.domain.ShelfLocation;
import edu.adu.cse305.domain.SparePart;
import edu.adu.cse305.domain.StockTransaction;
import edu.adu.cse305.domain.Supplier;
import edu.adu.cse305.domain.TransactionType;
import edu.adu.cse305.domain.VehicleModel;
import edu.adu.cse305.domain.Warehouse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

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
    private final Map<String, Supplier> suppliersById = new LinkedHashMap<>();
    private final Map<String, PurchaseOrder> purchaseOrdersById = new LinkedHashMap<>();
    private final Map<String, Customer> customersById = new LinkedHashMap<>();
    private final Map<String, SalesOrder> salesOrdersById = new LinkedHashMap<>();
    private final Map<String, Employee> sessionsByToken = new LinkedHashMap<>();
    private final AtomicInteger transactionSequence = new AtomicInteger(1);

    private final AuditRepository auditRepository;
    private final AlertNotificationService alertNotificationService;

    private Employee currentSession;
    private String currentSessionToken;

    public StockControlController() {
        this(new InMemoryAuditRepository(), new InMemoryAlertNotificationService());
    }

    public StockControlController(AuditRepository auditRepository,
                                  AlertNotificationService alertNotificationService) {
        if (auditRepository == null || alertNotificationService == null) {
            throw new IllegalArgumentException("auditRepository and alertNotificationService are required");
        }
        this.auditRepository = auditRepository;
        this.alertNotificationService = alertNotificationService;
    }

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
        this.sessionsByToken.put(this.currentSessionToken, employee);
        return this.currentSessionToken;
    }

    public Employee resolveSession(String sessionToken) {
        if (sessionToken == null || sessionToken.isBlank()) {
            return null;
        }
        return sessionsByToken.get(sessionToken.trim());
    }

    public void activateSession(String sessionToken) {
        Employee emp = resolveSession(sessionToken);
        if (emp == null) {
            throw new UnauthorizedAccessException("Invalid or expired session token");
        }
        this.currentSession = emp;
        this.currentSessionToken = sessionToken.trim();
    }

    public void logout(String sessionToken) {
        if (sessionToken != null) {
            sessionsByToken.remove(sessionToken.trim());
            if (sessionToken.trim().equals(this.currentSessionToken)) {
                this.currentSession = null;
                this.currentSessionToken = null;
            }
        }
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

    // -------------------------------------------------------------------------
    // Sprint #2 Operations: Procurement & Atomic Stock Receiving (PSI-2)
    // -------------------------------------------------------------------------

    /**
     * US-12: Create a new Supplier record.
     */
    public Supplier createSupplier(String supplierID, String companyName, String contactPerson,
                                   String phoneNumber, String email) {
        requirePermission("MANAGE_SUPPLIER");
        if (supplierID == null || supplierID.isBlank()) {
            throw new DomainValidationException("supplierID is required");
        }
        String normalizedId = supplierID.trim();
        if (suppliersById.containsKey(normalizedId)) {
            throw new DomainValidationException("Duplicate supplierID: " + normalizedId);
        }
        try {
            Supplier supplier = new Supplier(normalizedId, companyName, contactPerson, phoneNumber, email);
            suppliersById.put(supplier.getSupplierID(), supplier);
            return supplier;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    /**
     * US-12: Update an existing Supplier record.
     */
    public Supplier updateSupplier(String supplierID, String companyName, String contactPerson,
                                   String phoneNumber, String email) {
        requirePermission("MANAGE_SUPPLIER");
        Supplier supplier = requireSupplier(supplierID);
        try {
            supplier.updateContact(companyName, contactPerson, phoneNumber, email);
            return supplier;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    /**
     * US-12: Search Suppliers by ID, companyName, contactPerson, or email.
     */
    public List<Supplier> searchSuppliers(String keyword) {
        requirePermission("MANAGE_SUPPLIER");
        List<Supplier> results = new ArrayList<>();
        for (Supplier supplier : suppliersById.values()) {
            if (supplier.matchesKeyword(keyword)) {
                results.add(supplier);
            }
        }
        return results;
    }

    /**
     * US-12: Delete a Supplier only if no active (OPEN / PARTIALLY_RECEIVED) PurchaseOrder references it.
     */
    public void deleteSupplier(String supplierID) {
        requirePermission("MANAGE_SUPPLIER");
        Supplier supplier = requireSupplier(supplierID);
        for (PurchaseOrder order : purchaseOrdersById.values()) {
            if (order.getSupplier().getSupplierID().equals(supplier.getSupplierID()) && order.isActive()) {
                throw new DomainValidationException(
                        "Cannot delete Supplier " + supplier.getSupplierID()
                                + ": linked to active PurchaseOrder " + order.getOrderID());
            }
        }
        suppliersById.remove(supplier.getSupplierID());
    }

    /**
     * US-06: Inspect all SpareParts below minimumStockLevel and flag parts with unset thresholds.
     */
    public LowStockReport getLowStockReport() {
        requirePermission("VIEW_LOW_STOCK");
        List<SparePart> lowStock = new ArrayList<>();
        List<SparePart> missingThreshold = new ArrayList<>();
        for (SparePart part : sparePartsByNumber.values()) {
            if (part.isArchived()) {
                continue;
            }
            if (part.hasMissingThreshold()) {
                missingThreshold.add(part);
            } else if (part.isLowStock()) {
                lowStock.add(part);
            }
        }
        return new LowStockReport(lowStock, missingThreshold);
    }

    /**
     * US-07: Create a PurchaseOrder with one or more PurchaseOrderLineItems.
     * Enforces valid Supplier, >= 1 line item, expectedDeliveryDate >= orderDate, and auto-calculates totalCost.
     */
    public PurchaseOrder createPurchaseOrder(String orderID, String supplierID,
                                             LocalDate orderDate, LocalDate expectedDeliveryDate,
                                             List<OrderLineRequest> lineRequests) {
        requirePermission("CREATE_PURCHASE_ORDER");
        if (orderID == null || orderID.isBlank()) {
            throw new DomainValidationException("orderID is required");
        }
        String normalizedId = orderID.trim();
        if (purchaseOrdersById.containsKey(normalizedId)) {
            throw new DomainValidationException("Duplicate orderID: " + normalizedId);
        }
        if (lineRequests == null || lineRequests.isEmpty()) {
            throw new DomainValidationException("PurchaseOrder requires at least one line item");
        }
        Supplier supplier = requireSupplier(supplierID);
        try {
            PurchaseOrder order = new PurchaseOrder(normalizedId, orderDate, expectedDeliveryDate,
                    supplier, currentSession);
            for (OrderLineRequest req : lineRequests) {
                if (req == null) {
                    throw new DomainValidationException("Line item request cannot be null");
                }
                SparePart part = requireSparePart(req.getPartNumber());
                order.addLineItem(part, req.getOrderedQuantity(), req.getPurchaseUnitPrice());
            }
            purchaseOrdersById.put(order.getOrderID(), order);
            alertNotificationService.notifyPurchaseOrderCreated(order);
            return order;
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    /**
     * US-08: Atomically receive quantities against an open PurchaseOrder.
     * Validates every line before mutating state so invalid quantities cause zero partial side effects.
     */
    public List<StockTransaction> receivePurchaseOrderItems(String orderID,
                                                            Map<String, Integer> receivedQuantities) {
        requirePermission("RECEIVE_STOCK");
        PurchaseOrder order = getPurchaseOrder(orderID);
        if (receivedQuantities == null || receivedQuantities.isEmpty()) {
            throw new DomainValidationException("At least one received line quantity is required");
        }

        // Phase 1: Full pre-validation for atomicity (no partial state mutation on error)
        try {
            for (Map.Entry<String, Integer> entry : receivedQuantities.entrySet()) {
                Integer qty = entry.getValue();
                if (qty == null) {
                    throw new DomainValidationException("Received quantity cannot be null for " + entry.getKey());
                }
                order.validateReceipt(entry.getKey(), qty);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new DomainValidationException(e.getMessage());
        }

        // Phase 2: Atomic commit (update PO line/status + SparePart stockQuantity + immutable StockTransaction)
        List<StockTransaction> createdTransactions = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<String, Integer> entry : receivedQuantities.entrySet()) {
            int qty = entry.getValue();
            PurchaseOrderLineItem item = order.recordReceipt(entry.getKey(), qty);
            SparePart part = item.getSparePart();
            part.increaseStock(qty);

            String txId = String.format("TX-%05d", transactionSequence.getAndIncrement());
            StockTransaction tx = new StockTransaction(
                    txId,
                    now,
                    TransactionType.RECEIPT_IN,
                    qty,
                    order.getOrderID(),
                    part,
                    currentSession
            );
            auditRepository.saveTransaction(tx);
            createdTransactions.add(tx);
        }
        return Collections.unmodifiableList(createdTransactions);
    }

    public PurchaseOrder getPurchaseOrder(String orderID) {
        if (orderID == null || orderID.isBlank()) {
            throw new DomainValidationException("orderID is required");
        }
        PurchaseOrder order = purchaseOrdersById.get(orderID.trim());
        if (order == null) {
            throw new DomainValidationException("PurchaseOrder not found: " + orderID);
        }
        return order;
    }

    public List<StockTransaction> getTransactionsForPart(String partNumber) {
        requirePermission("SEARCH_CATALOGUE");
        SparePart part = requireSparePart(partNumber);
        return auditRepository.findTransactionsByPart(part.getPartNumber());
    }

    public List<StockTransaction> getAllTransactions() {
        requirePermission("SEARCH_CATALOGUE");
        return auditRepository.findAllTransactions();
    }

    // -------------------------------------------------------------------------
    // Sprint #3 Operations: Customer Sales & Atomic Warehouse Dispatch (PSI-3 / MVP)
    // -------------------------------------------------------------------------

    /**
     * US-13: Register a new Customer (individual owner or repair workshop).
     */
    public Customer createCustomer(String customerID, String name, CustomerType customerType,
                                   String phoneNumber, String email, String taxNumber) {
        requirePermission("MANAGE_CUSTOMER");
        if (customerID == null || customerID.isBlank()) {
            throw new DomainValidationException("customerID is required");
        }
        String normalizedId = customerID.trim();
        if (customersById.containsKey(normalizedId)) {
            throw new DomainValidationException("Duplicate customerID: " + normalizedId);
        }
        try {
            Customer customer = new Customer(normalizedId, name, customerType, phoneNumber, email, taxNumber);
            customersById.put(customer.getCustomerID(), customer);
            return customer;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    /**
     * US-13: Update an existing Customer profile.
     */
    public Customer updateCustomer(String customerID, String name, CustomerType customerType,
                                   String phoneNumber, String email, String taxNumber) {
        requirePermission("MANAGE_CUSTOMER");
        Customer customer = requireCustomer(customerID);
        try {
            customer.updateProfile(name, customerType, phoneNumber, email, taxNumber);
            return customer;
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    /**
     * US-13: Search Customer profiles by ID, name, phoneNumber, email, or taxNumber.
     */
    public List<Customer> searchCustomers(String keyword) {
        requirePermission("MANAGE_CUSTOMER");
        List<Customer> results = new ArrayList<>();
        for (Customer c : customersById.values()) {
            if (c.matchesKeyword(keyword)) {
                results.add(c);
            }
        }
        return results;
    }

    /**
     * US-13: Delete Customer only when no open/confirmed SalesOrder references it.
     */
    public void deleteCustomer(String customerID) {
        requirePermission("MANAGE_CUSTOMER");
        Customer customer = requireCustomer(customerID);
        for (SalesOrder order : salesOrdersById.values()) {
            if (order.getCustomer().getCustomerID().equals(customer.getCustomerID())
                    && order.getStatus() == SalesOrderStatus.CONFIRMED) {
                throw new DomainValidationException(
                        "Cannot delete Customer " + customer.getCustomerID()
                                + ": linked to pending SalesOrder " + order.getSalesOrderID());
            }
        }
        customersById.remove(customer.getCustomerID());
    }

    /**
     * US-09: Create a SalesOrder with >= 1 SalesOrderLineItem, stock availability checks,
     * percentage discounts (0..100%), and automatic totalAmount calculation.
     */
    public SalesOrder createSalesOrder(String salesOrderID, String customerID,
                                       LocalDate saleDate, PaymentStatus paymentStatus,
                                       List<SalesLineRequest> lineRequests) {
        requirePermission("CREATE_SALES_ORDER");
        if (salesOrderID == null || salesOrderID.isBlank()) {
            throw new DomainValidationException("salesOrderID is required");
        }
        String normalizedId = salesOrderID.trim();
        if (salesOrdersById.containsKey(normalizedId)) {
            throw new DomainValidationException("Duplicate salesOrderID: " + normalizedId);
        }
        if (lineRequests == null || lineRequests.isEmpty()) {
            throw new DomainValidationException("SalesOrder requires at least one line item");
        }
        Customer customer = requireCustomer(customerID);
        try {
            SalesOrder order = new SalesOrder(normalizedId, saleDate, paymentStatus, customer, currentSession);
            for (SalesLineRequest req : lineRequests) {
                if (req == null) {
                    throw new DomainValidationException("Sales line item request cannot be null");
                }
                SparePart part = requireSparePart(req.getPartNumber());
                order.addLineItem(part, req.getSoldQuantity(), req.getSellingPrice(), req.getDiscountRate());
            }
            salesOrdersById.put(order.getSalesOrderID(), order);
            return order;
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new DomainValidationException(e.getMessage());
        }
    }

    /**
     * US-10: Atomically dispatch a confirmed SalesOrder (two-phase protocol honoring AI-06).
     * Phase 1 validates dispatch eligibility (blocks duplicate dispatch & negative stock).
     * Phase 2 deducts stock once, marks DISPATCHED, logs immutable DISPATCH_OUT StockTransactions,
     * and notifies external alert port when stock falls below minimumStockLevel.
     */
    public List<StockTransaction> dispatchSalesOrder(String salesOrderID) {
        requirePermission("DISPATCH_ORDER");
        SalesOrder order = getSalesOrder(salesOrderID);

        // Phase 1: Full pre-validation (zero mutation on failure)
        try {
            order.validateDispatchEligibility();
        } catch (IllegalStateException e) {
            throw new DomainValidationException(e.getMessage());
        }

        // Phase 2: Atomic commit
        List<StockTransaction> created = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (SalesOrderLineItem item : order.getLineItems()) {
            SparePart part = item.getSparePart();
            int qty = item.getSoldQuantity();
            part.decreaseStock(qty);

            String txId = String.format("TX-%05d", transactionSequence.getAndIncrement());
            StockTransaction tx = new StockTransaction(
                    txId,
                    now,
                    TransactionType.DISPATCH_OUT,
                    -qty,
                    order.getSalesOrderID(),
                    part,
                    currentSession
            );
            auditRepository.saveTransaction(tx);
            created.add(tx);

            if (part.isLowStock()) {
                alertNotificationService.notifyLowStock(part);
            }
        }
        order.markDispatched();
        alertNotificationService.notifySalesOrderDispatched(order);
        return Collections.unmodifiableList(created);
    }

    public SalesOrder getSalesOrder(String salesOrderID) {
        if (salesOrderID == null || salesOrderID.isBlank()) {
            throw new DomainValidationException("salesOrderID is required");
        }
        SalesOrder order = salesOrdersById.get(salesOrderID.trim());
        if (order == null) {
            throw new DomainValidationException("SalesOrder not found: " + salesOrderID);
        }
        return order;
    }

    // Read-only listing accessors for the runnable Web UI
    public List<Category> listCategories() {
        requirePermission("SEARCH_CATALOGUE");
        return new ArrayList<>(categoriesById.values());
    }

    public List<Warehouse> listWarehouses() {
        requirePermission("SEARCH_CATALOGUE");
        return new ArrayList<>(warehousesById.values());
    }

    public List<VehicleModel> listVehicleModels() {
        requirePermission("SEARCH_CATALOGUE");
        return new ArrayList<>(vehicleModelsById.values());
    }

    public List<Supplier> listSuppliers() {
        requirePermission("SEARCH_CATALOGUE");
        return new ArrayList<>(suppliersById.values());
    }

    public List<PurchaseOrder> listPurchaseOrders() {
        requirePermission("SEARCH_CATALOGUE");
        return new ArrayList<>(purchaseOrdersById.values());
    }

    public List<Customer> listCustomers() {
        requirePermission("SEARCH_CATALOGUE");
        return new ArrayList<>(customersById.values());
    }

    public List<SalesOrder> listSalesOrders() {
        requirePermission("SEARCH_CATALOGUE");
        return new ArrayList<>(salesOrdersById.values());
    }

    private Customer requireCustomer(String customerID) {
        if (customerID == null || customerID.isBlank()) {
            throw new DomainValidationException("customerID is required");
        }
        Customer customer = customersById.get(customerID.trim());
        if (customer == null) {
            throw new DomainValidationException("Customer not found: " + customerID);
        }
        return customer;
    }

    private Supplier requireSupplier(String supplierID) {
        if (supplierID == null || supplierID.isBlank()) {
            throw new DomainValidationException("supplierID is required");
        }
        Supplier supplier = suppliersById.get(supplierID.trim());
        if (supplier == null) {
            throw new DomainValidationException("Supplier not found: " + supplierID);
        }
        return supplier;
    }
}

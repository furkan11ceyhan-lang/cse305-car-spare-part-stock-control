package edu.adu.cse305.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import edu.adu.cse305.domain.Category;
import edu.adu.cse305.domain.Customer;
import edu.adu.cse305.domain.CustomerType;
import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.PaymentStatus;
import edu.adu.cse305.domain.PurchaseOrder;
import edu.adu.cse305.domain.PurchaseOrderLineItem;
import edu.adu.cse305.domain.SalesOrder;
import edu.adu.cse305.domain.SalesOrderLineItem;
import edu.adu.cse305.domain.ShelfLocation;
import edu.adu.cse305.domain.SparePart;
import edu.adu.cse305.domain.StockTransaction;
import edu.adu.cse305.domain.Supplier;
import edu.adu.cse305.domain.VehicleModel;
import edu.adu.cse305.domain.Warehouse;
import edu.adu.cse305.service.DomainValidationException;
import edu.adu.cse305.service.LowStockReport;
import edu.adu.cse305.service.OrderLineRequest;
import edu.adu.cse305.service.SalesLineRequest;
import edu.adu.cse305.service.StockControlController;
import edu.adu.cse305.service.UnauthorizedAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Runnable MVP Web Server (Java 17 built-in HttpServer, zero external framework overhead).
 * Serves the interactive Web UI at "/" and JSON REST endpoints at "/api/*" backed by StockControlController.
 */
public class StockControlWebServer {
    private final StockControlController controller;
    private HttpServer server;

    public StockControlWebServer(StockControlController controller) {
        this.controller = controller;
    }

    public int start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newFixedThreadPool(4));

        server.createContext("/", this::handleRoot);
        server.createContext("/api/login", ex -> handleJson(ex, false, this::handleLogin));
        server.createContext("/api/logout", ex -> handleJson(ex, true, this::handleLogout));
        server.createContext("/api/categories", ex -> handleJson(ex, true, this::handleCategories));
        server.createContext("/api/parts", ex -> handleJson(ex, true, this::handleParts));
        server.createContext("/api/vehicles/link", ex -> handleJson(ex, true, this::handleLinkVehicle));
        server.createContext("/api/vehicles", ex -> handleJson(ex, true, this::handleVehicles));
        server.createContext("/api/warehouses/shelves", ex -> handleJson(ex, true, this::handleShelves));
        server.createContext("/api/warehouses/assign", ex -> handleJson(ex, true, this::handleAssignShelf));
        server.createContext("/api/warehouses", ex -> handleJson(ex, true, this::handleWarehouses));
        server.createContext("/api/suppliers/delete", ex -> handleJson(ex, true, this::handleDeleteSupplier));
        server.createContext("/api/suppliers", ex -> handleJson(ex, true, this::handleSuppliers));
        server.createContext("/api/low-stock", ex -> handleJson(ex, true, this::handleLowStock));
        server.createContext("/api/purchase-orders/receive", ex -> handleJson(ex, true, this::handleReceivePO));
        server.createContext("/api/purchase-orders", ex -> handleJson(ex, true, this::handlePurchaseOrders));
        server.createContext("/api/customers/delete", ex -> handleJson(ex, true, this::handleDeleteCustomer));
        server.createContext("/api/customers", ex -> handleJson(ex, true, this::handleCustomers));
        server.createContext("/api/sales-orders/dispatch", ex -> handleJson(ex, true, this::handleDispatchSO));
        server.createContext("/api/sales-orders", ex -> handleJson(ex, true, this::handleSalesOrders));
        server.createContext("/api/transactions", ex -> handleJson(ex, true, this::handleTransactions));

        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public StockControlController getController() {
        return controller;
    }

    @FunctionalInterface
    private interface ApiHandler {
        String handle(HttpExchange ex, Map<String, String> body, Map<String, String> query) throws Exception;
    }

    private void handleRoot(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            send(ex, 405, "text/plain", "Method Not Allowed");
            return;
        }
        try (InputStream in = getClass().getResourceAsStream("/web/index.html")) {
            if (in == null) {
                send(ex, 500, "text/plain", "Web UI resource missing");
                return;
            }
            byte[] bytes = in.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private void handleJson(HttpExchange ex, boolean requireAuth, ApiHandler handler) throws IOException {
        try {
            String rawBody = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> body = SimpleJson.parseObject(rawBody);
            Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());

            String responseJson;
            synchronized (controller) {
                if (requireAuth) {
                    String token = ex.getRequestHeaders().getFirst("X-Session-Token");
                    if (token == null || token.isBlank() || controller.resolveSession(token) == null) {
                        send(ex, 401, "application/json",
                                "{\"error\":" + SimpleJson.quote("Authentication required: missing or invalid session token") + "}");
                        return;
                    }
                    controller.activateSession(token);
                }
                responseJson = handler.handle(ex, body, query);
            }
            send(ex, 200, "application/json", responseJson);
        } catch (UnauthorizedAccessException e) {
            int code = requireAuth && ex.getRequestHeaders().getFirst("X-Session-Token") != null ? 403 : 401;
            send(ex, code, "application/json", "{\"error\":" + SimpleJson.quote(e.getMessage()) + "}");
        } catch (DomainValidationException | IllegalArgumentException | IllegalStateException | DateTimeParseException e) {
            send(ex, 400, "application/json", "{\"error\":" + SimpleJson.quote(e.getMessage()) + "}");
        } catch (Exception e) {
            send(ex, 500, "application/json", "{\"error\":" + SimpleJson.quote("Internal error: " + e.getMessage()) + "}");
        }
    }

    private String handleLogin(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        String token = controller.authenticate(body.get("username"), body.get("password"));
        Employee emp = controller.getCurrentSession();
        return "{"
                + "\"sessionToken\":" + SimpleJson.quote(token) + ","
                + "\"employeeID\":" + SimpleJson.quote(emp.getEmployeeID()) + ","
                + "\"username\":" + SimpleJson.quote(emp.getUsername()) + ","
                + "\"fullName\":" + SimpleJson.quote(emp.getFullName()) + ","
                + "\"role\":" + SimpleJson.quote(emp.getRole().name())
                + "}";
    }

    private String handleLogout(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        String token = ex.getRequestHeaders().getFirst("X-Session-Token");
        controller.logout(token);
        return "{\"status\":\"logged_out\"}";
    }

    private String handleCategories(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Category c = controller.createCategory(body.get("categoryID"), body.get("name"), body.get("description"));
            return categoryToJson(c);
        }
        StringBuilder sb = new StringBuilder("[");
        List<Category> list = controller.listCategories();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(categoryToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleParts(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            BigDecimal price = parseDecimal(body.get("unitPrice"), "unitPrice");
            int qty = parseInt(body.get("stockQuantity"), "stockQuantity");
            Integer min = (body.get("minStockLevel") == null || body.get("minStockLevel").isBlank())
                    ? null : parseInt(body.get("minStockLevel"), "minStockLevel");
            SparePart p = controller.saveSparePart(
                    body.get("partNumber"), body.get("name"), body.get("brand"),
                    price, qty, min, body.get("categoryID"));
            return partToJson(p);
        }
        String keyword = q.get("keyword");
        String categoryID = q.get("categoryID");
        String brand = q.get("brand");
        List<SparePart> list;
        if ((categoryID != null && !categoryID.isBlank()) || (brand != null && !brand.isBlank())) {
            list = controller.filterSpareParts(categoryID, brand);
            if (keyword != null && !keyword.isBlank()) {
                list = list.stream().filter(p -> p.matchesKeyword(keyword)).toList();
            }
        } else {
            list = controller.searchSpareParts(keyword == null ? "" : keyword);
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(partToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleVehicles(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            int year = parseInt(body.get("productionYear"), "productionYear");
            VehicleModel vm = controller.createVehicleModel(
                    body.get("modelID"), body.get("make"), body.get("modelName"), year, body.get("engineType"));
            return vehicleToJson(vm);
        }
        String modelID = q.get("compatibleFor");
        if (modelID != null && !modelID.isBlank()) {
            List<SparePart> parts = controller.getCompatibleParts(modelID);
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(partToJson(parts.get(i)));
            }
            return sb.append("]").toString();
        }
        Integer year = (q.get("year") == null || q.get("year").isBlank()) ? null : parseInt(q.get("year"), "year");
        List<VehicleModel> list = controller.searchVehicleModels(q.get("make"), q.get("modelName"), year, q.get("engineType"));
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(vehicleToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleLinkVehicle(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        controller.linkPartCompatibility(body.get("partNumber"), body.get("modelID"));
        return "{\"status\":\"linked\"}";
    }

    private String handleWarehouses(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Warehouse w = controller.createWarehouse(body.get("warehouseID"), body.get("name"), body.get("address"));
            return warehouseToJson(w);
        }
        List<Warehouse> list = controller.listWarehouses();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(warehouseToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleShelves(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        ShelfLocation shelf = controller.addShelfLocation(
                body.get("warehouseID"), body.get("locationCode"),
                body.get("aisle"), body.get("rack"), body.get("binNumber"));
        return "{\"locationCode\":" + SimpleJson.quote(shelf.getLocationCode())
                + ",\"coordinates\":" + SimpleJson.quote(shelf.formatCoordinates()) + "}";
    }

    private String handleAssignShelf(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        String coords = controller.assignPartLocation(body.get("partNumber"), body.get("locationCode"));
        return "{\"status\":\"assigned\",\"coordinates\":" + SimpleJson.quote(coords) + "}";
    }

    private String handleSuppliers(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            Supplier s = controller.createSupplier(
                    body.get("supplierID"), body.get("companyName"),
                    body.get("contactPerson"), body.get("phoneNumber"), body.get("email"));
            return supplierToJson(s);
        }
        List<Supplier> list = controller.listSuppliers();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(supplierToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleDeleteSupplier(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        controller.deleteSupplier(body.get("supplierID"));
        return "{\"status\":\"deleted\"}";
    }

    private String handleLowStock(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        LowStockReport report = controller.getLowStockReport();
        StringBuilder sb = new StringBuilder("{\"lowStock\":[");
        for (int i = 0; i < report.getLowStockParts().size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(partToJson(report.getLowStockParts().get(i)));
        }
        sb.append("],\"missingThreshold\":[");
        for (int i = 0; i < report.getMissingThresholdParts().size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(partToJson(report.getMissingThresholdParts().get(i)));
        }
        return sb.append("]}").toString();
    }

    private String handlePurchaseOrders(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            LocalDate orderDate = LocalDate.parse(body.get("orderDate"));
            LocalDate expectedDate = LocalDate.parse(body.get("expectedDeliveryDate"));
            int qty = parseInt(body.get("orderedQuantity"), "orderedQuantity");
            BigDecimal price = parseDecimal(body.get("purchaseUnitPrice"), "purchaseUnitPrice");
            PurchaseOrder po = controller.createPurchaseOrder(
                    body.get("orderID"), body.get("supplierID"), orderDate, expectedDate,
                    List.of(new OrderLineRequest(body.get("partNumber"), qty, price)));
            return poToJson(po);
        }
        List<PurchaseOrder> list = controller.listPurchaseOrders();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(poToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleReceivePO(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        int qty = parseInt(body.get("receivedQuantity"), "receivedQuantity");
        List<StockTransaction> txs = controller.receivePurchaseOrderItems(
                body.get("orderID"), Map.of(body.get("partNumber"), qty));
        return "{\"status\":\"received\",\"transactionsCreated\":" + txs.size() + "}";
    }

    private String handleCustomers(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            CustomerType type = CustomerType.valueOf(body.getOrDefault("customerType", "INDIVIDUAL"));
            Customer c = controller.createCustomer(
                    body.get("customerID"), body.get("name"), type,
                    body.get("phoneNumber"), body.get("email"), body.get("taxNumber"));
            return customerToJson(c);
        }
        String keyword = q.get("keyword");
        List<Customer> list = (keyword != null && !keyword.isBlank())
                ? controller.searchCustomers(keyword)
                : controller.listCustomers();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(customerToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleDeleteCustomer(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        controller.deleteCustomer(body.get("customerID"));
        return "{\"status\":\"deleted\"}";
    }

    private String handleSalesOrders(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            LocalDate saleDate = LocalDate.parse(body.getOrDefault("saleDate", LocalDate.now().toString()));
            PaymentStatus pay = PaymentStatus.valueOf(body.getOrDefault("paymentStatus", "PAID"));
            int qty = parseInt(body.get("soldQuantity"), "soldQuantity");
            BigDecimal price = parseDecimal(body.get("sellingPrice"), "sellingPrice");
            BigDecimal disc = parseDecimal(body.getOrDefault("discountRate", "0"), "discountRate");
            SalesOrder so = controller.createSalesOrder(
                    body.get("salesOrderID"), body.get("customerID"), saleDate, pay,
                    List.of(new SalesLineRequest(body.get("partNumber"), qty, price, disc)));
            return soToJson(so);
        }
        List<SalesOrder> list = controller.listSalesOrders();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(soToJson(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String handleDispatchSO(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        List<StockTransaction> txs = controller.dispatchSalesOrder(body.get("salesOrderID"));
        return "{\"status\":\"dispatched\",\"transactionsCreated\":" + txs.size() + "}";
    }

    private String handleTransactions(HttpExchange ex, Map<String, String> body, Map<String, String> q) {
        List<StockTransaction> list = controller.getAllTransactions();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            StockTransaction tx = list.get(i);
            sb.append("{")
                    .append("\"transactionID\":").append(SimpleJson.quote(tx.getTransactionID())).append(",")
                    .append("\"transactionDate\":").append(SimpleJson.quote(tx.getTransactionDate().toString())).append(",")
                    .append("\"transactionType\":").append(SimpleJson.quote(tx.getTransactionType().name())).append(",")
                    .append("\"quantityChanged\":").append(tx.getQuantityChanged()).append(",")
                    .append("\"referenceOrderID\":").append(SimpleJson.quote(tx.getReferenceOrderID())).append(",")
                    .append("\"partNumber\":").append(SimpleJson.quote(tx.getSparePart().getPartNumber())).append(",")
                    .append("\"recordedBy\":").append(SimpleJson.quote(tx.getRecordedBy().getUsername()))
                    .append("}");
        }
        return sb.append("]").toString();
    }

    private String categoryToJson(Category c) {
        return "{\"categoryID\":" + SimpleJson.quote(c.getCategoryID())
                + ",\"name\":" + SimpleJson.quote(c.getName())
                + ",\"description\":" + SimpleJson.quote(c.getDescription()) + "}";
    }

    private String partToJson(SparePart p) {
        return "{\"partNumber\":" + SimpleJson.quote(p.getPartNumber())
                + ",\"name\":" + SimpleJson.quote(p.getName())
                + ",\"brand\":" + SimpleJson.quote(p.getBrand())
                + ",\"unitPrice\":" + p.getUnitPrice().toPlainString()
                + ",\"stockQuantity\":" + p.getStockQuantity()
                + ",\"minStockLevel\":" + (p.getMinStockLevel() == null ? "null" : p.getMinStockLevel())
                + ",\"lowStock\":" + p.isLowStock()
                + ",\"missingThreshold\":" + p.hasMissingThreshold()
                + ",\"categoryID\":" + SimpleJson.quote(p.getCategory().getCategoryID())
                + ",\"categoryName\":" + SimpleJson.quote(p.getCategory().getName())
                + ",\"location\":" + SimpleJson.quote(p.getLocation() == null ? "UNASSIGNED" : p.getLocation().formatCoordinates())
                + "}";
    }

    private String vehicleToJson(VehicleModel v) {
        return "{\"modelID\":" + SimpleJson.quote(v.getModelID())
                + ",\"make\":" + SimpleJson.quote(v.getMake())
                + ",\"modelName\":" + SimpleJson.quote(v.getModelName())
                + ",\"productionYear\":" + v.getProductionYear()
                + ",\"engineType\":" + SimpleJson.quote(v.getEngineType()) + "}";
    }

    private String warehouseToJson(Warehouse w) {
        StringBuilder shelves = new StringBuilder("[");
        List<ShelfLocation> list = w.getShelves();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) shelves.append(",");
            ShelfLocation s = list.get(i);
            shelves.append("{\"locationCode\":").append(SimpleJson.quote(s.getLocationCode()))
                    .append(",\"coordinates\":").append(SimpleJson.quote(s.formatCoordinates())).append("}");
        }
        shelves.append("]");
        return "{\"warehouseID\":" + SimpleJson.quote(w.getWarehouseID())
                + ",\"name\":" + SimpleJson.quote(w.getName())
                + ",\"address\":" + SimpleJson.quote(w.getAddress())
                + ",\"shelves\":" + shelves + "}";
    }

    private String supplierToJson(Supplier s) {
        return "{\"supplierID\":" + SimpleJson.quote(s.getSupplierID())
                + ",\"companyName\":" + SimpleJson.quote(s.getCompanyName())
                + ",\"contactPerson\":" + SimpleJson.quote(s.getContactPerson())
                + ",\"phoneNumber\":" + SimpleJson.quote(s.getPhoneNumber())
                + ",\"email\":" + SimpleJson.quote(s.getEmail()) + "}";
    }

    private String poToJson(PurchaseOrder po) {
        StringBuilder items = new StringBuilder("[");
        List<PurchaseOrderLineItem> list = po.getLineItems();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) items.append(",");
            PurchaseOrderLineItem li = list.get(i);
            items.append("{\"partNumber\":").append(SimpleJson.quote(li.getSparePart().getPartNumber()))
                    .append(",\"orderedQuantity\":").append(li.getOrderedQuantity())
                    .append(",\"receivedQuantity\":").append(li.getReceivedQuantity())
                    .append(",\"remainingQuantity\":").append(li.getRemainingQuantity())
                    .append(",\"purchaseUnitPrice\":").append(li.getPurchaseUnitPrice().toPlainString()).append("}");
        }
        items.append("]");
        return "{\"orderID\":" + SimpleJson.quote(po.getOrderID())
                + ",\"supplierID\":" + SimpleJson.quote(po.getSupplier().getSupplierID())
                + ",\"supplierName\":" + SimpleJson.quote(po.getSupplier().getCompanyName())
                + ",\"orderDate\":" + SimpleJson.quote(po.getOrderDate().toString())
                + ",\"expectedDeliveryDate\":" + SimpleJson.quote(po.getExpectedDeliveryDate().toString())
                + ",\"status\":" + SimpleJson.quote(po.getStatus().name())
                + ",\"totalCost\":" + po.getTotalCost().toPlainString()
                + ",\"lineItems\":" + items + "}";
    }

    private String customerToJson(Customer c) {
        return "{\"customerID\":" + SimpleJson.quote(c.getCustomerID())
                + ",\"name\":" + SimpleJson.quote(c.getName())
                + ",\"customerType\":" + SimpleJson.quote(c.getCustomerType().name())
                + ",\"phoneNumber\":" + SimpleJson.quote(c.getPhoneNumber())
                + ",\"email\":" + SimpleJson.quote(c.getEmail())
                + ",\"taxNumber\":" + SimpleJson.quote(c.getTaxNumber()) + "}";
    }

    private String soToJson(SalesOrder so) {
        StringBuilder items = new StringBuilder("[");
        List<SalesOrderLineItem> list = so.getLineItems();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) items.append(",");
            SalesOrderLineItem li = list.get(i);
            items.append("{\"partNumber\":").append(SimpleJson.quote(li.getSparePart().getPartNumber()))
                    .append(",\"soldQuantity\":").append(li.getSoldQuantity())
                    .append(",\"sellingPrice\":").append(li.getSellingPrice().toPlainString())
                    .append(",\"discountRate\":").append(li.getDiscountRate().toPlainString())
                    .append(",\"lineTotal\":").append(li.getLineTotal().toPlainString()).append("}");
        }
        items.append("]");
        return "{\"salesOrderID\":" + SimpleJson.quote(so.getSalesOrderID())
                + ",\"customerID\":" + SimpleJson.quote(so.getCustomer().getCustomerID())
                + ",\"customerName\":" + SimpleJson.quote(so.getCustomer().getName())
                + ",\"saleDate\":" + SimpleJson.quote(so.getSaleDate().toString())
                + ",\"paymentStatus\":" + SimpleJson.quote(so.getPaymentStatus().name())
                + ",\"status\":" + SimpleJson.quote(so.getStatus().name())
                + ",\"totalAmount\":" + so.getTotalAmount().toPlainString()
                + ",\"lineItems\":" + items + "}";
    }

    private static int parseInt(String val, String field) {
        if (val == null || val.isBlank()) {
            throw new DomainValidationException(field + " is required");
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            throw new DomainValidationException("Invalid integer for " + field + ": " + val);
        }
    }

    private static BigDecimal parseDecimal(String val, String field) {
        if (val == null || val.isBlank()) {
            throw new DomainValidationException(field + " is required");
        }
        try {
            return new BigDecimal(val.trim());
        } catch (NumberFormatException e) {
            throw new DomainValidationException("Invalid decimal for " + field + ": " + val);
        }
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) return map;
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static void send(HttpExchange ex, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static void main(String[] args) throws IOException {
        int port = 8080;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        StockControlController controller = new StockControlController();
        DemoSeedData.seed(controller);
        StockControlWebServer app = new StockControlWebServer(controller);
        int boundPort = app.start(port);
        System.out.println("Car Spare Part Stock Control System v1.0 running at http://127.0.0.1:" + boundPort);
        System.out.println("Demo accounts: admin/Admin123! | sales/Sales123! | purchasing/Purch123! | warehouse/Wh123!");
    }
}

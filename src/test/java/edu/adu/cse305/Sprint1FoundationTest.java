package edu.adu.cse305;

import edu.adu.cse305.domain.Category;
import edu.adu.cse305.domain.Employee;
import edu.adu.cse305.domain.EmployeeRole;
import edu.adu.cse305.domain.ShelfLocation;
import edu.adu.cse305.domain.SparePart;
import edu.adu.cse305.domain.VehicleModel;
import edu.adu.cse305.domain.Warehouse;
import edu.adu.cse305.service.DomainValidationException;
import edu.adu.cse305.service.StockControlController;
import edu.adu.cse305.service.UnauthorizedAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprint #1 Acceptance Test Suite (PSI-1: US-01 through US-05).
 */
class Sprint1FoundationTest {

    private StockControlController controller;
    private Employee admin;
    private Employee sales;
    private Employee warehouse;

    @BeforeEach
    void setUp() {
        controller = new StockControlController();
        admin = new Employee("EMP-01", "admin", "Muhammet Furkan Ceyhan", EmployeeRole.ADMIN, "0555-000-0001", "AdminPass!1");
        sales = new Employee("EMP-02", "sales", "Utku Akin", EmployeeRole.SALES, "0555-000-0002", "SalesPass!1");
        warehouse = new Employee("EMP-03", "warehouse", "Ali Yilmaz", EmployeeRole.WAREHOUSE, "0555-000-0003", "WhPass!1");

        controller.registerEmployee(admin);
        controller.registerEmployee(sales);
        controller.registerEmployee(warehouse);
    }

    @Test
    @DisplayName("TC-01-01 (US-01): Valid login returns session token and hashed password rejects invalid login")
    void validLoginReturnsSessionAndRejectsInvalidCredentials() {
        assertNotEquals("AdminPass!1", admin.getPasswordHash());
        String token = controller.authenticate("admin", "AdminPass!1");
        assertNotNull(token);
        assertTrue(token.startsWith("SESS-"));
        assertEquals(EmployeeRole.ADMIN, controller.getCurrentSession().getRole());

        assertThrows(UnauthorizedAccessException.class,
                () -> controller.authenticate("admin", "WrongPassword"));
    }

    @Test
    @DisplayName("TC-01-02 (US-01): Role-based authorization blocks unauthorized role operations")
    void roleBasedAuthorizationBlocksUnauthorizedOperations() {
        controller.authenticate("sales", "SalesPass!1");
        assertThrows(UnauthorizedAccessException.class,
                () -> controller.createWarehouse("WH-01", "Main Depot", "Aydin Industrial Zone"));
    }

    @Test
    @DisplayName("TC-02-01 (US-02): Create and update SparePart persists Category link and unique OEM partNumber")
    void createAndUpdateSparePartPersistsCategoryAndUniqueOem() {
        controller.authenticate("admin", "AdminPass!1");
        Category brakes = controller.createCategory("CAT-BRK", "Brake System", "Brake pads, rotors, calipers");

        SparePart part = controller.saveSparePart("OEM-BP-1001", "Front Brake Pad Set", "Brembo",
                new BigDecimal("1450.00"), 25, 10, brakes.getCategoryID());

        assertEquals("OEM-BP-1001", part.getPartNumber());
        assertEquals("Brake System", part.getCategory().getName());
        assertEquals(25, part.getStockQuantity());

        controller.updateSparePart("OEM-BP-1001", "Front Ceramic Brake Pad Set", "Brembo",
                new BigDecimal("1600.00"), 12, brakes.getCategoryID());
        assertEquals("Front Ceramic Brake Pad Set", part.getName());
        assertEquals(new BigDecimal("1600.00"), part.getUnitPrice());
    }

    @Test
    @DisplayName("TC-02-02 (US-02): Rejects duplicate OEM partNumber, negative unitPrice, and negative stockQuantity")
    void rejectsDuplicateOemAndNegativeValues() {
        controller.authenticate("admin", "AdminPass!1");
        controller.createCategory("CAT-ENG", "Engine", "Engine components");
        controller.saveSparePart("OEM-OF-2001", "Oil Filter", "Bosch",
                new BigDecimal("220.00"), 40, 15, "CAT-ENG");

        assertThrows(DomainValidationException.class, () ->
                controller.saveSparePart("OEM-OF-2001", "Duplicate Filter", "Bosch",
                        new BigDecimal("220.00"), 10, 5, "CAT-ENG"));

        assertThrows(DomainValidationException.class, () ->
                controller.saveSparePart("OEM-OF-2002", "Bad Price Filter", "Bosch",
                        new BigDecimal("-10.00"), 10, 5, "CAT-ENG"));

        assertThrows(DomainValidationException.class, () ->
                controller.saveSparePart("OEM-OF-2003", "Bad Stock Filter", "Bosch",
                        new BigDecimal("100.00"), -1, 5, "CAT-ENG"));
    }

    @Test
    @DisplayName("TC-03-01 (US-03): Partial keyword search and Category/brand filtering return shelf and stock")
    void partialKeywordSearchAndCategoryBrandFilterWork() {
        controller.authenticate("admin", "AdminPass!1");
        controller.createCategory("CAT-BRK", "Brake System", "Braking");
        controller.createCategory("CAT-FLT", "Filters", "Filters");

        controller.saveSparePart("OEM-BP-1001", "Front Brake Pad", "Brembo",
                new BigDecimal("1450.00"), 18, 8, "CAT-BRK");
        controller.saveSparePart("OEM-AF-3001", "Air Filter", "Mann",
                new BigDecimal("350.00"), 30, 10, "CAT-FLT");

        List<SparePart> byKeyword = controller.searchSpareParts("BP-10");
        assertEquals(1, byKeyword.size());
        assertEquals("Front Brake Pad", byKeyword.get(0).getName());

        List<SparePart> byFilter = controller.filterSpareParts("CAT-FLT", "Mann");
        assertEquals(1, byFilter.size());
        assertEquals("OEM-AF-3001", byFilter.get(0).getPartNumber());
    }

    @Test
    @DisplayName("TC-04-01 (US-04): Many-to-many SparePart <-> VehicleModel compatibility linking and lookup")
    void manyToManyVehicleModelCompatibilityWorks() {
        controller.authenticate("admin", "AdminPass!1");
        controller.createCategory("CAT-BRK", "Brake System", "Braking");
        controller.saveSparePart("OEM-BP-1001", "Front Brake Pad", "Brembo",
                new BigDecimal("1450.00"), 12, 5, "CAT-BRK");
        controller.saveSparePart("OEM-BR-1002", "Brake Rotor", "TRW",
                new BigDecimal("2100.00"), 6, 4, "CAT-BRK");

        controller.authenticate("sales", "SalesPass!1");
        VehicleModel golf = controller.createVehicleModel("VM-01", "Volkswagen", "Golf", 2020, "1.5 TSI");
        VehicleModel corolla = controller.createVehicleModel("VM-02", "Toyota", "Corolla", 2021, "1.8 Hybrid");

        controller.linkPartCompatibility("OEM-BP-1001", golf.getModelID());
        controller.linkPartCompatibility("OEM-BR-1002", golf.getModelID());
        controller.linkPartCompatibility("OEM-BP-1001", corolla.getModelID());

        List<VehicleModel> matches = controller.searchVehicleModels("Volks", "Golf", 2020, "TSI");
        assertEquals(1, matches.size());

        List<SparePart> golfParts = controller.getCompatibleParts("VM-01");
        assertEquals(2, golfParts.size());
        assertEquals(1, controller.getCompatibleParts("VM-02").size());
    }

    @Test
    @DisplayName("TC-05-01 (US-05): Warehouse/ShelfLocation composition enforces unique locationCode and coordinate lookup")
    void warehouseShelfCompositionAndCoordinateLookupWork() {
        controller.authenticate("admin", "AdminPass!1");
        controller.createCategory("CAT-BRK", "Brake System", "Braking");
        controller.saveSparePart("OEM-BP-1001", "Front Brake Pad", "Brembo",
                new BigDecimal("1450.00"), 12, 5, "CAT-BRK");

        controller.authenticate("warehouse", "WhPass!1");
        Warehouse wh = controller.createWarehouse("WH-01", "Aydin Central Depot", "Astis Sanayi No:12");
        ShelfLocation shelf = controller.addShelfLocation("WH-01", "A1-R2-B3", "A1", "R2", "B3");

        assertEquals(1, wh.getShelves().size());
        assertEquals("A1-R2-B3 (Aisle A1 / Rack R2 / Bin B3)", shelf.formatCoordinates());

        assertThrows(DomainValidationException.class, () ->
                controller.addShelfLocation("WH-01", "A1-R2-B3", "A1", "R2", "B4"));

        String coords = controller.assignPartLocation("OEM-BP-1001", "A1-R2-B3");
        assertTrue(coords.contains("A1-R2-B3"));
        assertEquals(coords, controller.lookupPartLocation("OEM-BP-1001"));
    }
}

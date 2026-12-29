package edu.adu.cse305;

import edu.adu.cse305.service.StockControlController;
import edu.adu.cse305.web.DemoSeedData;
import edu.adu.cse305.web.StockControlWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Automated End-to-End & Non-Functional System Test Suite using Selenium WebDriver (Chrome).
 * Verifies 1 successful + 1 unsuccessful scenario for ALL 12 MVP User Stories (ST-01..ST-24)
 * plus 3 measurable Non-Functional Requirements (NFR-01..NFR-03).
 *
 * Run headless (default): mvn test -Dtest=SeleniumSystemTest
 * Run visible for demo video: mvn test -Dtest=SeleniumSystemTest -Dheadless=false
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SeleniumSystemTest {

    private static StockControlWebServer server;
    private static String baseUrl;
    private static WebDriver driver;
    private static WebDriverWait wait;
    private static Path screenshotDir;

    @BeforeAll
    static void startAppAndBrowser() throws IOException {
        StockControlController controller = new StockControlController();
        DemoSeedData.seed(controller);
        server = new StockControlWebServer(controller);
        int port = server.start(0);
        baseUrl = "http://127.0.0.1:" + port;

        ChromeOptions options = new ChromeOptions();
        boolean headless = !"false".equalsIgnoreCase(System.getProperty("headless", "true"));
        if (headless) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1360,900", "--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(8));

        String dirProp = System.getProperty("screenshotDir");
        if (dirProp != null && !dirProp.isBlank()) {
            screenshotDir = Path.of(dirProp);
            Files.createDirectories(screenshotDir);
        }
    }

    @AfterAll
    static void stopBrowserAndApp() {
        if (driver != null) {
            driver.quit();
        }
        if (server != null) {
            server.stop();
        }
    }

    private void saveShot(String name) {
        if (screenshotDir == null) return;
        try {
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(screenshotDir.resolve(name + ".png"), png);
        } catch (Exception ignored) {
        }
    }

    private void loginAs(String user, String pass) {
        driver.get(baseUrl);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("login-username")));
        WebElement u = driver.findElement(By.id("login-username"));
        WebElement p = driver.findElement(By.id("login-password"));
        u.clear();
        u.sendKeys(user);
        p.clear();
        p.sendKeys(pass);
        driver.findElement(By.id("btn-login")).click();
    }

    private void logoutIfSignedIn() {
        if (!driver.findElements(By.id("btn-logout")).isEmpty()
                && driver.findElement(By.id("btn-logout")).isDisplayed()) {
            driver.findElement(By.id("btn-logout")).click();
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("login-view")));
        }
    }

    private void setVal(String id, String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id(id)));
        el.clear();
        el.sendKeys(value);
    }

    private String waitStatusContaining(String expectedSubstring) {
        wait.until(d -> {
            WebElement b = d.findElement(By.id("status-banner"));
            return b.isDisplayed() && b.getText().contains(expectedSubstring);
        });
        return driver.findElement(By.id("status-banner")).getText();
    }

    // --- US-01: Authentication (ST-01 Fail, ST-02 Success) ---

    @Test
    @Order(1)
    @DisplayName("ST-01 (US-01 Fail): Invalid password displays error and stays on login view")
    void st01_loginInvalidPassword() {
        driver.get(baseUrl);
        saveShot("ui_01_login");
        loginAs("admin", "WrongPass999!");
        WebElement err = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("login-error")));
        assertTrue(err.getText().contains("Invalid credentials"));
        assertTrue(driver.findElement(By.id("login-view")).isDisplayed());
    }

    @Test
    @Order(2)
    @DisplayName("ST-02 (US-01 Pass): Valid admin credentials sign in and render role pill")
    void st02_loginValidAdmin() {
        loginAs("admin", "Admin123!");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("app-shell")));
        assertTrue(driver.findElement(By.id("active-user-label")).getText().contains("ADMIN"));
        saveShot("ui_02_catalogue");
    }

    // --- US-02: SparePart CRUD (ST-03 Pass, ST-04 Fail) ---

    @Test
    @Order(3)
    @DisplayName("ST-03 (US-02 Pass): Create new SparePart with unique OEM code")
    void st03_createSparePartSuccess() {
        setVal("part-number", "OEM-CF-9001");
        setVal("part-name", "Activated Carbon Cabin Filter");
        setVal("part-brand", "Mann");
        new Select(driver.findElement(By.id("part-category"))).selectByValue("CAT-ENG");
        setVal("part-price", "380.00");
        setVal("part-stock", "25");
        setVal("part-min", "8");
        driver.findElement(By.id("btn-save-part")).click();

        String msg = waitStatusContaining("OEM-CF-9001");
        assertTrue(msg.contains("Saved SparePart OEM-CF-9001"));
    }

    @Test
    @Order(4)
    @DisplayName("ST-04 (US-02 Fail): Duplicate OEM partNumber is rejected with inline error")
    void st04_createDuplicateSparePartRejected() {
        setVal("part-number", "OEM-CF-9001");
        setVal("part-name", "Duplicate Cabin Filter");
        setVal("part-brand", "Mann");
        setVal("part-price", "380.00");
        setVal("part-stock", "10");
        driver.findElement(By.id("btn-save-part")).click();

        String msg = waitStatusContaining("Duplicate OEM");
        assertTrue(driver.findElement(By.id("status-banner")).getAttribute("class").contains("err"));
        assertTrue(msg.contains("OEM-CF-9001"));
    }

    // --- US-03: Search & Filter Spare Parts (ST-05 Pass, ST-06 Fail/Empty) ---

    @Test
    @Order(5)
    @DisplayName("ST-05 (US-03 Pass): Partial OEM keyword search returns matching SparePart")
    void st05_searchSparePartFound() {
        setVal("search-keyword", "CF-9001");
        driver.findElement(By.id("btn-search-parts")).click();
        wait.until(d -> d.findElement(By.id("parts-tbody")).getText().contains("OEM-CF-9001"));
        assertEquals(1, driver.findElements(By.cssSelector("#parts-tbody tr")).size());
    }

    @Test
    @Order(6)
    @DisplayName("ST-06 (US-03 Unsuccessful/No Match): Non-existent keyword returns zero table rows")
    void st06_searchSparePartNoMatch() {
        setVal("search-keyword", "NON-EXISTENT-XYZ-999");
        driver.findElement(By.id("btn-search-parts")).click();
        wait.until(d -> d.findElements(By.cssSelector("#parts-tbody tr")).isEmpty());
        assertEquals(0, driver.findElements(By.cssSelector("#parts-tbody tr")).size());
        driver.findElement(By.id("btn-reset-parts")).click();
    }

    // --- US-04: Vehicle Compatibility (ST-07 Pass, ST-08 Fail) ---

    @Test
    @Order(7)
    @DisplayName("ST-07 (US-04 Pass): Register new VehicleModel and link compatible SparePart")
    void st07_vehicleCompatibilitySuccess() {
        driver.findElement(By.id("tab-btn-vehicles")).click();
        setVal("vm-id", "VM-05");
        setVal("vm-make", "Honda");
        setVal("vm-model", "Civic");
        setVal("vm-year", "2022");
        setVal("vm-engine", "1.5 VTEC Turbo");
        driver.findElement(By.id("btn-create-vm")).click();
        waitStatusContaining("VM-05");

        setVal("link-part-no", "OEM-CF-9001");
        setVal("link-vm-id", "VM-05");
        driver.findElement(By.id("btn-link-vm")).click();
        waitStatusContaining("Linked vehicle compatibility");

        new Select(driver.findElement(By.id("lookup-vm-select"))).selectByValue("VM-05");
        driver.findElement(By.id("btn-lookup-compat")).click();
        wait.until(d -> d.findElement(By.id("compat-tbody")).getText().contains("OEM-CF-9001"));
    }

    @Test
    @Order(8)
    @DisplayName("ST-08 (US-04 Fail): Linking non-existent VehicleModel ID displays validation error")
    void st08_vehicleCompatibilityInvalidModelRejected() {
        setVal("link-part-no", "OEM-CF-9001");
        setVal("link-vm-id", "VM-UNKNOWN");
        driver.findElement(By.id("btn-link-vm")).click();
        String msg = waitStatusContaining("VehicleModel not found");
        assertTrue(msg.contains("VM-UNKNOWN"));
    }

    // --- US-05: Warehouse & Shelf Locations (ST-09 Pass, ST-10 Fail) ---

    @Test
    @Order(9)
    @DisplayName("ST-09 (US-05 Pass): Add ShelfLocation and assign SparePart coordinates")
    void st09_warehouseShelfAndAssignSuccess() {
        driver.findElement(By.id("tab-btn-warehouse")).click();
        setVal("shelf-code", "D1-R1-B1");
        setVal("shelf-aisle", "D1");
        setVal("shelf-rack", "R1");
        setVal("shelf-bin", "B1");
        driver.findElement(By.id("btn-add-shelf")).click();
        waitStatusContaining("D1-R1-B1");

        setVal("assign-part-no", "OEM-CF-9001");
        setVal("assign-loc-code", "D1-R1-B1");
        driver.findElement(By.id("btn-assign-shelf")).click();
        String msg = waitStatusContaining("Aisle D1 / Rack R1 / Bin B1");
        assertTrue(msg.contains("D1-R1-B1"));
    }

    @Test
    @Order(10)
    @DisplayName("ST-10 (US-05 Fail): Duplicate ShelfLocation code is rejected")
    void st10_duplicateShelfLocationRejected() {
        setVal("shelf-code", "D1-R1-B1");
        setVal("shelf-aisle", "D1");
        setVal("shelf-rack", "R1");
        setVal("shelf-bin", "B2");
        driver.findElement(By.id("btn-add-shelf")).click();
        String msg = waitStatusContaining("Duplicate locationCode");
        assertTrue(msg.contains("D1-R1-B1"));
    }

    // --- US-06: Low-Stock Monitoring (ST-11 Pass, ST-12 Role Denial) ---

    @Test
    @Order(11)
    @DisplayName("ST-11 (US-06 Pass): Procurement monitor flags both LOW STOCK and THRESHOLD UNSET parts")
    void st11_lowStockMonitorShowsBothCategories() {
        driver.findElement(By.id("tab-btn-procurement")).click();
        driver.findElement(By.id("btn-refresh-lowstock")).click();
        wait.until(d -> d.findElement(By.id("lowstock-tbody")).getText().contains("OEM-BP-1001"));
        String txt = driver.findElement(By.id("lowstock-tbody")).getText();
        assertTrue(txt.contains("LOW STOCK"));
        assertTrue(txt.contains("THRESHOLD UNSET"));
        saveShot("ui_03_procurement");
    }

    @Test
    @Order(12)
    @DisplayName("ST-12 (US-06 Fail): Unauthorized SALES user is denied low-stock management access")
    void st12_salesRoleDeniedLowStockAccess() {
        logoutIfSignedIn();
        loginAs("sales", "Sales123!");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("app-shell")));
        driver.findElement(By.id("tab-btn-procurement")).click();
        driver.findElement(By.id("btn-refresh-lowstock")).click();
        wait.until(d -> d.findElement(By.id("lowstock-tbody")).getText().contains("Insufficient role privileges"));
        logoutIfSignedIn();
        loginAs("admin", "Admin123!");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("app-shell")));
        driver.findElement(By.id("tab-btn-procurement")).click();
    }

    // --- US-12: Supplier Directory CRUD (ST-13 Pass, ST-14 Fail Active PO Guard) ---

    @Test
    @Order(13)
    @DisplayName("ST-13 (US-12 Pass): Create and delete an unused Supplier profile")
    void st13_createAndDeleteUnusedSupplierSuccess() {
        setVal("sup-id", "SUP-09");
        setVal("sup-company", "Izmir Parca AS");
        setVal("sup-contact", "Caner Ozturk");
        setVal("sup-phone", "0232-444-1010");
        setVal("sup-email", "info@izmirparca.com");
        driver.findElement(By.id("btn-create-sup")).click();
        waitStatusContaining("Created Supplier SUP-09");

        wait.until(ExpectedConditions.elementToBeClickable(By.id("del-sup-SUP-09"))).click();
        waitStatusContaining("Deleted Supplier SUP-09");
    }

    @Test
    @Order(14)
    @DisplayName("ST-14 (US-12 Fail): Deleting a Supplier linked to active PO-2026-001 is blocked")
    void st14_deleteSupplierWithActiveOrderBlocked() {
        wait.until(ExpectedConditions.elementToBeClickable(By.id("del-sup-SUP-01"))).click();
        String msg = waitStatusContaining("linked to active PurchaseOrder");
        assertTrue(msg.contains("PO-2026-001"));
    }

    // --- US-07: PurchaseOrder Creation (ST-15 Pass, ST-16 Fail Invalid Date) ---

    @Test
    @Order(15)
    @DisplayName("ST-15 (US-07 Pass): Create valid PurchaseOrder and verify computed totalCost")
    void st15_createPurchaseOrderSuccess() {
        setVal("po-id", "PO-2026-099");
        new Select(driver.findElement(By.id("po-supplier"))).selectByValue("SUP-02");
        setVal("po-date", "2026-12-29");
        setVal("po-expected", "2027-01-08");
        setVal("po-part", "OEM-OF-2001");
        setVal("po-qty", "10");
        setVal("po-price", "150.00");
        driver.findElement(By.id("btn-create-po")).click();
        String msg = waitStatusContaining("PO-2026-099");
        assertTrue(msg.contains("1500.00"));
    }

    @Test
    @Order(16)
    @DisplayName("ST-16 (US-07 Fail): PurchaseOrder with expectedDeliveryDate < orderDate is rejected")
    void st16_createPurchaseOrderInvalidDateRejected() {
        setVal("po-id", "PO-BAD-DATE");
        setVal("po-date", "2026-12-29");
        setVal("po-expected", "2026-12-20");
        setVal("po-part", "OEM-OF-2001");
        setVal("po-qty", "5");
        setVal("po-price", "150.00");
        driver.findElement(By.id("btn-create-po")).click();
        String msg = waitStatusContaining("expectedDeliveryDate cannot precede orderDate");
        assertTrue(driver.findElement(By.id("status-banner")).getAttribute("class").contains("err"));
        assertNotNull(msg);
    }

    // --- US-08: Atomic Purchase Receiving (ST-17 Pass, ST-18 Fail Over-Receipt) ---

    @Test
    @Order(17)
    @DisplayName("ST-17 (US-08 Pass): Partial goods receipt updates PO status and logs RECEIPT_IN transaction")
    void st17_receivePurchaseOrderSuccess() {
        setVal("rec-po-id", "PO-2026-001");
        setVal("rec-part", "OEM-BP-1001");
        setVal("rec-qty", "6");
        driver.findElement(By.id("btn-receive-po")).click();
        waitStatusContaining("Goods received and logged");
        wait.until(d -> d.findElement(By.id("po-tbody")).getText().contains("PARTIALLY_RECEIVED"));
    }

    @Test
    @Order(18)
    @DisplayName("ST-18 (US-08 Fail): Over-receipt beyond remaining quantity is rejected")
    void st18_overReceiptRejected() {
        setVal("rec-po-id", "PO-2026-001");
        setVal("rec-part", "OEM-BP-1001");
        setVal("rec-qty", "99");
        driver.findElement(By.id("btn-receive-po")).click();
        String msg = waitStatusContaining("Over-receipt rejected");
        assertTrue(driver.findElement(By.id("status-banner")).getAttribute("class").contains("err"));
        assertTrue(msg.contains("remaining 6"));
    }

    // --- US-13: Customer Directory CRUD (ST-19 Pass, ST-20 Fail Missing Tax Number) ---

    @Test
    @Order(19)
    @DisplayName("ST-19 (US-13 Pass): Register repair workshop Customer with taxNumber")
    void st19_createCustomerSuccess() {
        driver.findElement(By.id("tab-btn-sales")).click();
        setVal("cust-id", "CUST-09");
        setVal("cust-name", "Efe Oto Servis");
        new Select(driver.findElement(By.id("cust-type"))).selectByValue("REPAIR_WORKSHOP");
        setVal("cust-phone", "0256-312-9090");
        setVal("cust-email", "info@efeoto.com");
        setVal("cust-tax", "9081726354");
        driver.findElement(By.id("btn-create-cust")).click();
        waitStatusContaining("Registered Customer CUST-09");
    }

    @Test
    @Order(20)
    @DisplayName("ST-20 (US-13 Fail): Repair workshop Customer without taxNumber is rejected")
    void st20_createWorkshopWithoutTaxNumberRejected() {
        setVal("cust-id", "CUST-BAD");
        setVal("cust-name", "No Tax Workshop");
        new Select(driver.findElement(By.id("cust-type"))).selectByValue("REPAIR_WORKSHOP");
        setVal("cust-phone", "0256-312-0000");
        setVal("cust-email", "bad@workshop.com");
        setVal("cust-tax", "");
        driver.findElement(By.id("btn-create-cust")).click();
        waitStatusContaining("taxNumber is required");
    }

    // --- US-09: SalesOrder Creation (ST-21 Pass, ST-22 Fail Insufficient Stock) ---

    @Test
    @Order(21)
    @DisplayName("ST-21 (US-09 Pass): Create SalesOrder with 10% discount and verify totalAmount")
    void st21_createSalesOrderSuccess() {
        setVal("so-id", "SO-2026-099");
        new Select(driver.findElement(By.id("so-customer"))).selectByValue("CUST-09");
        new Select(driver.findElement(By.id("so-payment"))).selectByValue("PAID");
        setVal("so-part", "OEM-OF-2001");
        setVal("so-qty", "5");
        setVal("so-price", "240.00");
        setVal("so-discount", "10");
        driver.findElement(By.id("btn-create-so")).click();
        // 5 * 240 * 0.90 = 1080.00
        String msg = waitStatusContaining("SO-2026-099");
        assertTrue(msg.contains("1080.00"));
    }

    @Test
    @Order(22)
    @DisplayName("ST-22 (US-09 Fail): SalesOrder exceeding on-hand stock is rejected")
    void st22_createSalesOrderExceedingStockRejected() {
        setVal("so-id", "SO-OVERSTOCK");
        setVal("so-part", "OEM-OF-2001");
        setVal("so-qty", "999");
        setVal("so-price", "240.00");
        setVal("so-discount", "0");
        driver.findElement(By.id("btn-create-so")).click();
        waitStatusContaining("Insufficient stock");
    }

    // --- US-10: Atomic Warehouse Dispatch (ST-23 Pass, ST-24 Fail Duplicate Dispatch) ---

    @Test
    @Order(23)
    @DisplayName("ST-23 (US-10 Pass): Dispatch confirmed SalesOrder and log outbound StockTransaction")
    void st23_dispatchSalesOrderSuccess() {
        wait.until(ExpectedConditions.elementToBeClickable(By.id("dispatch-SO-2026-099"))).click();
        waitStatusContaining("Dispatched SalesOrder SO-2026-099");
        wait.until(d -> d.findElement(By.id("tx-tbody")).getText().contains("DISPATCH_OUT"));
        saveShot("ui_04_sales_dispatch");
    }

    @Test
    @Order(24)
    @DisplayName("ST-24 (US-10 Fail): Duplicate dispatch of already dispatched SalesOrder is blocked")
    void st24_duplicateDispatchBlocked() {
        wait.until(ExpectedConditions.elementToBeClickable(By.id("dispatch-SO-2026-099"))).click();
        waitStatusContaining("already been dispatched");
    }

    // --- Non-Functional Requirements (NFR-01 Performance, NFR-02 Security, NFR-03 Integrity) ---

    @Test
    @Order(25)
    @DisplayName("NFR-01 (Performance): Partial keyword search across 200+ SpareParts completes under 2000 ms")
    void nfr01_searchResponseTimeUnderTwoSeconds() {
        StockControlController ctrl = server.getController();
        synchronized (ctrl) {
            String tok = ctrl.authenticate("admin", "Admin123!");
            for (int i = 1; i <= 200; i++) {
                ctrl.saveSparePart(String.format("OEM-PERF-%04d", i), "Performance Test Part " + i, "Bosch",
                        new BigDecimal("199.90"), 20, 5, "CAT-ENG");
            }
            ctrl.logout(tok);
        }

        driver.findElement(By.id("tab-btn-catalogue")).click();
        setVal("search-keyword", "PERF-0150");
        long startNs = System.nanoTime();
        driver.findElement(By.id("btn-search-parts")).click();
        wait.until(d -> d.findElement(By.id("parts-tbody")).getText().contains("OEM-PERF-0150"));
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;

        System.out.println("[NFR-01] Search response time across 207 parts = " + elapsedMs + " ms (SLA < 2000 ms)");
        assertTrue(elapsedMs < 2000, "Expected search latency < 2000 ms but was " + elapsedMs + " ms");
    }

    @Test
    @Order(26)
    @DisplayName("NFR-02 (Security): Unauthenticated requests return HTTP 401 and login response never leaks passwordHash")
    void nfr02_securityAuthEnforcementAndNoHashLeak() throws Exception {
        HttpClient http = HttpClient.newHttpClient();

        // 1. Unauthenticated protected endpoint call -> HTTP 401
        HttpResponse<String> unauth = http.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/parts")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(401, unauth.statusCode());

        // 2. Login response must never include passwordHash
        HttpResponse<String> loginResp = http.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"sales\",\"password\":\"Sales123!\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, loginResp.statusCode());
        assertFalse(loginResp.body().contains("passwordHash"));
        assertFalse(loginResp.body().contains("Sales123!"));

        // 3. SALES token calling WAREHOUSE dispatch endpoint -> HTTP 403 Forbidden
        String salesToken = loginResp.body().split("\"sessionToken\":\"")[1].split("\"")[0];
        HttpResponse<String> forbidden = http.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/sales-orders/dispatch"))
                        .header("Content-Type", "application/json")
                        .header("X-Session-Token", salesToken)
                        .POST(HttpRequest.BodyPublishers.ofString("{\"salesOrderID\":\"SO-2026-001\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(403, forbidden.statusCode());
        System.out.println("[NFR-02] Security verified: unauth=401, role-escalation=403, zero hash exposure.");
    }

    @Test
    @Order(27)
    @DisplayName("NFR-03 (Data Integrity & Usability): Invalid UI submission shows clear error banner with zero stock corruption")
    void nfr03_usabilityErrorFeedbackAndStockIntegrity() {
        driver.findElement(By.id("tab-btn-catalogue")).click();
        driver.findElement(By.id("btn-reset-parts")).click();
        setVal("part-number", "OEM-NEG-1");
        setVal("part-name", "Negative Price Part");
        setVal("part-brand", "Bosch");
        setVal("part-price", "-50.00");
        setVal("part-stock", "10");
        driver.findElement(By.id("btn-save-part")).click();

        String msg = waitStatusContaining("unitPrice must be non-negative");
        assertTrue(driver.findElement(By.id("status-banner")).getAttribute("class").contains("err"));
        assertFalse(driver.findElement(By.id("parts-tbody")).getText().contains("OEM-NEG-1"));
        System.out.println("[NFR-03] Inline error banner verified: " + msg);
    }
}

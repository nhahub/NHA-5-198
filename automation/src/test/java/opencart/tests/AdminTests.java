package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.config.Config;
import opencart.pages.AdminPage;
import opencart.pages.CartPage;
import opencart.pages.CatalogPage;
import opencart.pages.LoginPage;
import opencart.pages.ProductPage;
import opencart.utils.Db;
import opencart.utils.Flows;
import opencart.utils.MailCatcher;
import opencart.utils.TestData;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static opencart.utils.Flows.IPHONE;
import static opencart.utils.Flows.MACBOOK;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/** Admin panel: US_014..US_019 / Req_010..Req_015. */
public class AdminTests extends BaseTest {

    private static final LocalDate TODAY = LocalDate.now();

    private static String in(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    // ---------------- Req_010 admin login ----------------
    @TC({"TC_072"})
    @Test(groups = {"smoke", "regression"}, description = "Admin login with valid credentials")
    public void adminLoginValid() {
        AdminPage adm = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        String title = adm.heading();
        actual("Dashboard opened ('" + title + "'), user_token in URL: " + !adm.token().isEmpty() + ", menu items: " + adm.menuTexts().size());
        assertEquals(title, "Dashboard");
        assertFalse(adm.token().isEmpty());
    }

    @TC({"TC_073"})
    @Test(groups = "regression", description = "Admin login with invalid credentials")
    public void adminLoginInvalid() {
        AdminPage adm = new AdminPage(driver).login(Config.ADMIN_USER, "WrongPass1!", false);
        String msg = adm.alertText();
        actual("Alert: '" + msg + "'; still on login page: " + adm.url().contains("common/login"));
        assertTrue(msg.contains("No match for Username and/or Password."));
        assertFalse(adm.url().contains("user_token"));
    }

    @TC({"TC_074"})
    @Test(groups = "regression", description = "Customer account cannot log in to admin")
    public void customerCannotLoginToAdmin() {
        Customer c = makeCustomer("noadmin");
        AdminPage adm = new AdminPage(driver).login(c.email, c.password, false);
        String msg = adm.alertText();
        actual("Customer e-mail entered in the Username field -> '" + msg + "'");
        assertTrue(msg.contains("No match for Username and/or Password"));
        assertFalse(adm.url().contains("user_token"));
    }

    @TC({"TC_075"})
    @Test(groups = "regression", description = "Open an admin page by direct URL without login")
    public void adminPageDirectUrlWithoutLogin() {
        AdminPage adm = new AdminPage(driver);
        driver.get(Config.BASE_URL + "/admin/index.php?route=catalog/product");
        boolean noToken = adm.loginFormShown();
        driver.get(Config.BASE_URL + "/admin/index.php?route=catalog/product&user_token=0123456789abcdef0123456789abcdef");
        boolean fakeToken = adm.loginFormShown();
        actual("catalog/product without login -> login form shown: " + noToken + "; with a fake user_token -> login form shown: " + fakeToken);
        assertTrue(noToken && fakeToken);
    }

    // ---------------- Req_011 products ----------------
    @TC({"TC_076", "TC_078", "TC_079", "TC_080"})
    @Test(groups = "regression", description = "Product lifecycle: add -> edit -> disable -> delete (same product)")
    public void productLifecycle() {
        AdminPage admin = admin();
        String model = "TP-X1-" + TestData.rand(4);
        String name = "Test Phone X1 " + model.substring(model.length() - 4);
        admin.fillNewProduct(name, name, model, "199.99", "10", "Phones & PDAs", "test-phone-" + model.toLowerCase(), true);
        String msg = admin.save("form-product");
        long pid = admin.productIdByModel(model);
        CatalogPage cat = new CatalogPage(driver);
        cat.openSearch("search=" + name.replace(" ", "+"));
        boolean found = cat.productNames().contains(name);
        cat.openCategory("24");
        boolean inCategory = cat.productNames().contains(name);
        actual("TC_076: '" + msg + "'; product_id " + pid + "; found by search: " + found + "; listed in Phones & PDAs: " + inCategory);
        assertEquals(msg, "Success: You have modified products!");
        assertTrue(found && inCategory);

        msg = admin.editProduct(pid, "249.99", "20", null);
        ProductPage pp = new ProductPage(driver);
        pp.open((int) pid);
        String text = pp.contentText();
        actual("TC_078: '" + msg + "'; storefront shows Ex Tax: $249.99: " + text.contains("Ex Tax: $249.99")
                + "; old 199.99 gone: " + !text.contains("199.99"));
        assertTrue(text.contains("Ex Tax: $249.99") && !text.contains("199.99"));

        msg = admin.editProduct(pid, null, null, false);
        cat.openSearch("search=" + name.replace(" ", "+"));
        boolean hidden = !cat.productNames().contains(name);
        pp.open((int) pid);
        String direct = pp.contentText();
        long status = Db.number("SELECT status FROM {p}product WHERE product_id=?", pid);
        actual("TC_079: '" + msg + "'; hidden from search: " + hidden + "; direct product URL -> '"
                + direct.lines().findFirst().orElse("") + "'; admin status=" + status);
        assertTrue(hidden && (direct.contains("Product not found!") || direct.contains("cannot be found")) && status == 0);

        admin.go("catalog/product", "filter_model=" + model);
        msg = admin.deleteSelected("form-product", pid);
        boolean gone = Db.number("SELECT COUNT(*) FROM {p}product WHERE product_id=?", pid) == 0;
        cat.openSearch("search=" + name.replace(" ", "+"));
        boolean absent = !cat.productNames().contains(name);
        actual("TC_080: '" + msg + "'; removed from DB/list: " + gone + "; product absent from storefront search: " + absent);
        assertTrue(gone && absent);
    }

    @TC({"TC_077"})
    @Test(groups = "regression", description = "Add a product with mandatory fields empty")
    public void productMandatoryFields() {
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        long before = Db.number("SELECT COUNT(*) FROM {p}product");
        admin.fillNewProduct("", "", "", null, null, null, null, true);
        String msg = admin.save("form-product");
        List<String> errors = admin.visibleFieldErrors();
        long after = Db.number("SELECT COUNT(*) FROM {p}product");
        actual("Alert: '" + msg + "'; field errors: " + errors + "; products in DB " + before + " -> " + after);
        assertTrue(msg.contains("Please check the form carefully"));
        assertEquals(after, before);
        assertTrue(errors.stream().anyMatch(e -> e.contains("Product Name")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Meta Title")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Model")));
    }

    // ---------------- Req_012 orders ----------------
    /** A guest order (2 x iPhone + 1 x MacBook) placed in its own browser. Returns {email, orderId, summary}. */
    private String[] guestOrder() {
        WebDriver d = secondDriver();
        String email = TestData.uniqueEmail("ordr");
        String summary = Flows.placeOrder(d, email, null, IPHONE, 2, MACBOOK, 1);
        return new String[]{email, String.valueOf(Flows.latestOrderId(email)), summary};
    }

    @TC({"TC_081", "TC_086"})
    @Test(groups = "regression", description = "List and open orders; admin details match checkout")
    public void listOpenOrderMatchesCheckout() {
        String[] order = guestOrder();
        long id = Long.parseLong(order[1]);
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        admin.go("sale/order");
        boolean listed = admin.orderListIds().contains(id);
        admin.go("sale/order.info", "order_id=" + id);
        String page = admin.contentText() + admin.pageSource();
        double total = Db.number("SELECT ROUND(total*100) FROM {p}order WHERE order_id=?", id) / 100.0;
        Map<String, Boolean> checks = new LinkedHashMap<>();
        checks.put("iPhone", page.contains("iPhone"));
        checks.put("MacBook", page.contains("MacBook"));
        checks.put("e-mail", page.contains(order[0]));
        checks.put("address", page.contains("12 Test Street"));
        checks.put(String.format("total %.2f", total), page.contains(String.format("$%,.2f", total)));
        checks.put("shipping 5.00", page.contains("$5.00"));
        actual("TC_081: order #" + id + " in list: " + listed + ", details page opened. TC_086 vs checkout summary "
                + order[2] + ": " + checks.entrySet().stream().map(e -> e.getKey() + ": " + (e.getValue() ? "match" : "MISMATCH"))
                .collect(Collectors.joining(", ")));
        assertTrue(listed);
        assertFalse(checks.containsValue(false));
    }

    @TC({"TC_082"})
    @Test(groups = "regression", description = "Filter orders by status")
    public void filterOrdersByStatus() {
        guestOrder();
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        admin.go("sale/order", "filter_order_status_id=1");   // Pending
        List<Long> ids = admin.orderListIds();
        Set<String> statuses = new HashSet<>();
        if (!ids.isEmpty()) {
            for (Map<String, Object> r : Db.query("SELECT order_status_id FROM {p}order WHERE order_id IN (" + in(ids) + ")")) {
                statuses.add(r.get("order_status_id").toString());
            }
        }
        actual("Filter Pending -> " + ids.size() + " orders on page 1, their status IDs in DB: " + statuses);
        assertFalse(ids.isEmpty());
        assertEquals(statuses, Set.of("1"));
    }

    @TC({"TC_083"})
    @Test(groups = "regression", description = "Filter orders by customer")
    public void filterOrdersByCustomer() {
        guestOrder();
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        admin.filterOrdersByCustomer("Sara Ali");
        List<Long> ids = admin.orderListIds();
        Set<String> names = new HashSet<>();
        if (!ids.isEmpty()) {
            for (Map<String, Object> r : Db.query("SELECT CONCAT(firstname,' ',lastname) n FROM {p}order WHERE order_id IN (" + in(ids) + ")")) {
                names.add(r.get("n").toString());
            }
        }
        actual("Filter customer 'Sara Ali' -> " + ids.size() + " orders, customer names: " + names);
        assertFalse(ids.isEmpty());
        assertEquals(names, Set.of("Sara Ali"));
    }

    @TC({"TC_084"})
    @Test(groups = "regression", description = "Filter orders by date")
    public void filterOrdersByDate() {
        guestOrder();
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        String day = TODAY.toString();
        admin.go("sale/order", "filter_date_from=" + day, "filter_date_to=" + day);
        List<Long> ids = admin.orderListIds();
        Set<String> dates = new HashSet<>();
        if (!ids.isEmpty()) {
            for (Map<String, Object> r : Db.query("SELECT DATE(date_added) d FROM {p}order WHERE order_id IN (" + in(ids) + ")")) {
                dates.add(r.get("d").toString());
            }
        }
        actual("Filter date " + day + " -> " + ids.size() + " orders, dates in DB: " + dates);
        assertFalse(ids.isEmpty());
        assertEquals(dates, Set.of(day));
    }

    @TC({"TC_085"})
    @Test(groups = "regression", description = "Change order status and notify the customer")
    public void changeOrderStatusNotify() {
        String[] order = guestOrder();
        long id = Long.parseLong(order[1]);
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        String msg = admin.addOrderHistory(id, "Processing", "Order is being prepared", true);
        Map<String, Object> hist = Db.one("SELECT os.name, oh.notify, oh.comment FROM {p}order_history oh JOIN {p}order_status os "
                + "ON os.order_status_id=oh.order_status_id AND os.language_id=1 WHERE order_id=? ORDER BY order_history_id DESC", id);
        MailCatcher.Mail mail = MailCatcher.waitForMail(order[0], "Update", 10);
        actual("Alert: '" + msg + "'; latest history: " + hist + "; notification e-mail: '" + (mail == null ? "NOT received" : mail.subject) + "'");
        assertTrue(msg.contains("Success"));
        assertNotNull(hist);
        assertEquals(hist.get("name"), "Processing");
        assertNotNull(mail);
    }

    // ---------------- Req_013 customers ----------------
    private static long customerId(String email) {
        return Db.number("SELECT customer_id FROM {p}customer WHERE email=?", email);
    }

    @TC({"TC_087"})
    @Test(groups = "regression", description = "Search and view a customer")
    public void searchViewCustomer() {
        Customer c = makeCustomer("find");
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        admin.go("customer/customer", "filter_email=" + c.email);
        int rows = driver.findElements(org.openqa.selenium.By.cssSelector("#customer tbody tr")).size();
        admin.click("#customer tbody tr a[href*='customer.form']");
        sleep(1500);
        String shown = admin.value("input-email");
        actual("Filter by e-mail -> " + rows + " row(s); opened customer form shows e-mail '" + shown + "'");
        assertEquals(rows, 1);
        assertEquals(shown, c.email);
    }

    @TC({"TC_088"})
    @Test(groups = "regression", description = "Edit customer details")
    public void editCustomerTelephone() {
        Customer c = makeCustomer("tel");
        long cid = customerId(c.email);
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        admin.openCustomer(cid);
        admin.typeInto("input-telephone", "01077778888");
        String msg = admin.save("form-customer");
        String tel = Db.text("SELECT telephone FROM {p}customer WHERE customer_id=?", cid);
        actual("Alert: '" + msg + "'; telephone in DB: " + tel);
        assertEquals(msg, "Success: You have modified customers!");
        assertEquals(tel, "01077778888");
    }

    @TC({"TC_089", "TC_090", "TC_091"})
    @Test(groups = "regression", description = "Disable a customer, disabled customer cannot log in, enable again")
    public void disableEnableCustomer() {
        Customer c = makeCustomer("status");
        long cid = customerId(c.email);
        AdminPage admin = admin();
        String msg = admin.setCustomerStatus(cid, false);
        long status = Db.number("SELECT status FROM {p}customer WHERE customer_id=?", cid);
        actual("TC_089: '" + msg + "', status in DB = " + status);
        assertEquals(status, 0L);
        LoginPage lp = new LoginPage(driver);
        lp.open();
        lp.login(c.email, c.password);
        String refused = lp.alertText();
        actual("TC_090: disabled customer login -> '" + refused + "'");
        assertTrue(refused.contains("requires approval") || refused.contains("No match"));
        admin.setCustomerStatus(cid, true);
        lp.login(c.email, c.password);
        lp.waitLoggedIn();
        actual("TC_091: enabled again -> login succeeds");
    }

    // ---------------- Req_014 coupons ----------------
    @TC({"TC_092"})
    @Test(groups = "regression", description = "Create a coupon")
    public void createCoupon() {
        String code = "NEW" + TestData.rand(5);
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        admin.fillCoupon("Test 10%", code, "Percentage", "10", TODAY.toString(), TODAY.plusDays(30).toString(), "100", "1", true);
        String msg = admin.save("form-coupon");
        boolean inList = admin.couponCodesInList().contains(code);
        actual("Code " + code + " (SAVE10 already exists in the test data): '" + msg + "'; shown in coupon list: " + inList);
        assertEquals(msg, "Success: You have modified coupons!");
        assertTrue(inList);
    }

    @TC({"TC_093"})
    @Test(groups = "regression", description = "Create a coupon with a duplicate code")
    public void duplicateCouponCode() {
        long before = Db.number("SELECT COUNT(*) FROM {p}coupon WHERE code='SAVE10'");
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        admin.fillCoupon("Duplicate", "SAVE10", "Percentage", "10", null, null, "100", "1", true);
        String msg = admin.save("form-coupon");
        List<String> err = admin.visibleFieldErrors();
        long after = Db.number("SELECT COUNT(*) FROM {p}coupon WHERE code='SAVE10'");
        actual("Alert: '" + msg + "'; field error: " + err + "; coupons with code SAVE10: " + before + " -> " + after);
        assertTrue((msg + String.join(" ", err)).contains("already in use"));
        assertEquals(after, before);
    }

    @TC({"TC_097", "TC_098"})
    @Test(groups = "regression", description = "Use a disabled coupon, then a deleted coupon")
    public void disabledAndDeletedCoupon() {
        String code = "DIS" + TestData.rand(5);
        AdminPage admin = admin();
        admin.fillCoupon("QA disabled", code, "Percentage", "10", TODAY.toString(), TODAY.plusDays(30).toString(), "100", "1", false);
        admin.save("form-coupon");
        Flows.addToCart(driver, IPHONE, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        String msg = cart.applyCoupon(code);
        actual("TC_097: disabled coupon " + code + " -> '" + msg + "'");
        assertTrue(msg.contains("invalid, expired or reached its usage limit"));
        long cid = Db.number("SELECT coupon_id FROM {p}coupon WHERE code=?", code);
        admin.go("marketing/coupon");
        String deleted = admin.deleteSelected("form-coupon", cid);
        msg = cart.applyCoupon(code);
        actual("TC_098: deleted ('" + deleted + "') -> applying again: '" + msg + "'");
        assertTrue(msg.contains("invalid, expired or reached its usage limit"));
    }

    @TC({"TC_108"})
    @Test(groups = "regression", description = "Coupon code length boundary (2, 21, 3, 20)")
    public void couponCodeLength() {
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        Map<Integer, Boolean> saved = new LinkedHashMap<>();
        List<String> notes = new ArrayList<>();
        for (String code : List.of("ab", TestData.repeat('C', 21), "a" + TestData.rand(2), "B" + TestData.rand(19))) {
            admin.fillCoupon("Length " + code.length(), code, "Percentage", "10", null, null, "100", "1", true);
            String msg = admin.save("form-coupon");
            boolean ok = Db.number("SELECT COUNT(*) FROM {p}coupon WHERE code=?", code) == 1;
            List<String> err = admin.visibleFieldErrors();
            saved.put(code.length(), ok);
            notes.add(code.length() + " chars -> " + (ok ? "saved" : "rejected") + " ('" + (err.isEmpty() ? msg : err.get(0)) + "')");
        }
        actual(String.join("; ", notes));
        assertFalse(saved.get(2));
        assertFalse(saved.get(21));
        assertTrue(saved.get(3));
        assertTrue(saved.get(20));
    }

    // ---------------- Req_015 users and permissions ----------------
    /** Creates group "Support xxxx" (Access + Modify on sale/order) and a user in it. Returns {username, password}. */
    private String[] supportUser(AdminPage admin) {
        String group = "Support " + TestData.rand(4);
        admin.createUserGroup(group, List.of("sale/order"), List.of("sale/order"));
        String username = "support" + TestData.rand(4).toLowerCase();
        admin.createUser(username, group, "Support@123", TestData.uniqueEmail("staff"));
        return new String[]{username, "Support@123"};
    }

    @TC({"TC_099"})
    @Test(groups = "regression", description = "Create a user group with limited permissions")
    public void createLimitedGroup() {
        AdminPage admin = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        String group = "Support " + TestData.rand(4);
        String msg = admin.createUserGroup(group, List.of("sale/order"), List.of("sale/order"));
        String perm = Db.text("SELECT permission FROM {p}user_group WHERE name=?", group);
        actual("Alert: '" + msg + "'; saved permission JSON: " + perm);
        assertEquals(msg, "Success: You have modified user groups!");
        assertTrue(perm != null && perm.replace("\\/", "/").contains("\"sale/order\""));
    }

    @TC({"TC_100", "TC_101"})
    @Test(groups = "regression", description = "Limited user sees only permitted pages; non-permitted page by URL")
    public void limitedUserPermissions() {
        String[] user = supportUser(admin());
        AdminPage limited = new AdminPage(driver).login(user[0], user[1], true);
        List<String> menu = limited.menuTexts();
        limited.go("sale/order");
        boolean ordersOk = limited.heading().contains("Orders");
        actual("TC_100: menu for '" + user[0] + "': " + menu + "; Sales > Orders opens: " + ordersOk);
        limited.go("catalog/product");
        String text = limited.contentText();
        actual("TC_101: catalog/product by URL -> '" + limited.heading() + "': " + text.contains("You do not have permission"));
        assertTrue(ordersOk);
        assertTrue(text.contains("You do not have permission to access this page"));
        assertFalse(menu.contains("Catalog"));
    }

    @TC({"TC_102"})
    @Test(groups = "regression", description = "Disable an admin user")
    public void disabledAdminUserCannotLogin() {
        AdminPage admin = admin();
        String[] user = supportUser(admin);
        long uid = Db.number("SELECT user_id FROM {p}user WHERE username=?", user[0]);
        admin.go("user/user.form", "user_id=" + uid);
        admin.setChecked(org.openqa.selenium.By.id("input-status"), false);
        admin.typeInto("input-password", "");
        String msg = admin.save("form-user");
        long status = Db.number("SELECT status FROM {p}user WHERE user_id=?", uid);
        AdminPage other = new AdminPage(driver).login(user[0], user[1], false);
        String refused = other.alertText();
        actual("Disable: '" + msg + "', status=" + status + "; login as " + user[0] + " -> '" + refused + "'");
        assertEquals(status, 0L);
        assertFalse(other.url().contains("user_token"));
    }

    @TC({"TC_103"})
    @Test(groups = "regression", description = "Delete an admin user")
    public void deletedAdminUserCannotLogin() {
        AdminPage admin = admin();
        String[] user = supportUser(admin);
        long uid = Db.number("SELECT user_id FROM {p}user WHERE username=?", user[0]);
        admin.go("user/user");
        String msg = admin.deleteSelected("form-user", uid);
        boolean gone = Db.number("SELECT COUNT(*) FROM {p}user WHERE user_id=?", uid) == 0;
        AdminPage other = new AdminPage(driver).login(user[0], user[1], false);
        String refused = other.alertText();
        actual("Delete: '" + (msg.isEmpty() ? "no message (server answers a SQL error: table oc_user_history doesn't exist)" : msg)
                + "', removed from DB: " + gone + "; login -> '" + refused + "'");
        assertTrue(gone);
        assertTrue(refused.contains("No match"));
    }

    @TC({"TC_109"})
    @Test(groups = "regression", description = "User with access but no modify permission cannot save")
    public void accessWithoutModify() {
        AdminPage admin = admin();
        String group = "ViewOnly " + TestData.rand(4);
        admin.createUserGroup(group, List.of("catalog/product"), List.of());
        String username = "staff" + TestData.rand(4).toLowerCase();
        admin.createUser(username, group, "Staff@123", TestData.uniqueEmail("staff02"));
        String before = Db.text("SELECT price FROM {p}product WHERE product_id=?", IPHONE);
        AdminPage staff = new AdminPage(driver).login(username, "Staff@123", true);
        staff.go("catalog/product.form", "product_id=" + IPHONE);
        staff.click("a[href='#tab-data']");
        staff.typeInto("input-price", "50.00");
        String msg = staff.save("form-product");
        String after = Db.text("SELECT price FROM {p}product WHERE product_id=?", IPHONE);
        actual("User " + username + " (Access only): '" + msg + "'; price in DB " + before + " -> " + after);
        assertTrue(msg.contains("You do not have permission to modify products!"));
        assertEquals(after, before);
    }
}

package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.config.Config;
import opencart.pages.AdminPage;
import opencart.pages.FormPage;
import opencart.pages.LoginPage;
import opencart.utils.Db;
import opencart.utils.TestData;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Access control: account pages need a login (Req_002), the admin permission matrix for a
 * limited user group (Req_015), and three security checks (SQL injection, tampered token, IDOR).
 */
public class AccessControlTests extends BaseTest {

    /** The limited admin user, created once for the permission matrix. */
    private static String limitedUser;
    private static final String LIMITED_PASSWORD = "Support@123";

    @DataProvider(name = "loginRequired")
    public static Object[][] loginRequired() {
        return NewCaseData.LOGIN_REQUIRED;
    }

    @DataProvider(name = "permissions")
    public static Object[][] permissions() {
        return NewCaseData.PERMISSIONS;
    }

    @TC({})
    @Test(dataProvider = "loginRequired", groups = "regression", description = "Account page needs login (data-driven)")
    public void accountPageRequiresLogin(String tc, String route) {
        FormPage page = new FormPage(driver);
        page.openStore(route, "");
        String landed = page.route();
        actual("Logged out, opened " + route + " -> " + landed);
        assertEquals(landed, "account/login", "a logged-out visitor must be sent to the login page");
    }

    @TC({})
    @Test(dataProvider = "permissions", groups = "regression", description = "Permission matrix for a limited admin user (data-driven)")
    public void permissionMatrix(String tc, String route) {
        String user = limitedUser();
        AdminPage limited = new AdminPage(driver).login(user, LIMITED_PASSWORD, true);
        limited.go(route);
        String heading = limited.heading();
        boolean denied = limited.contentText().contains("You do not have permission to access this page");
        actual("User '" + user + "' (group: sale/order only) opened " + route + " -> '" + heading + "', permission denied: " + denied);
        assertTrue(denied, "the page must be refused");
    }

    /** Creates the limited group and user once (in a separate browser). */
    private static synchronized String limitedUser() {
        if (limitedUser != null) return limitedUser;
        WebDriver d = newDriver();
        try {
            AdminPage admin = new AdminPage(d).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
            String group = "Matrix " + TestData.rand(4);
            admin.createUserGroup(group, List.of("sale/order"), List.of("sale/order"));
            String username = "matrix" + TestData.rand(4).toLowerCase();
            admin.createUser(username, group, LIMITED_PASSWORD, TestData.uniqueEmail("matrix"));
            limitedUser = username;
            return username;
        } finally {
            d.quit();
        }
    }

    @TC({"TC_414"})
    @Test(groups = "regression", description = "SQL injection text in the login e-mail")
    public void sqlInjectionLogin() {
        LoginPage login = new LoginPage(driver);
        login.open();
        login.login("' OR '1'='1' -- ", "anything");
        String msg = login.alertText();
        boolean loggedIn = login.isCustomerLoggedIn();
        actual("E-mail ' OR '1'='1' -- -> '" + msg + "'; logged in: " + loggedIn);
        assertTrue(msg.contains("No match for E-Mail Address and/or Password."));
        assertFalse(loggedIn);
    }

    @TC({"TC_415"})
    @Test(groups = "regression", description = "Tampered customer_token")
    public void tamperedToken() {
        registerCustomer("tamper");
        FormPage page = new FormPage(driver);
        page.openStore("account/edit", "deadbeef00");
        String landed = page.route();
        actual("account/edit with customer_token=deadbeef00 -> " + landed);
        assertEquals(landed, "account/login");
    }

    @TC({"TC_416"})
    @Test(groups = "regression", description = "Another customer's address by ID (IDOR)")
    public void otherCustomersAddress() {
        // customer A, in a second browser, adds an address
        WebDriver a = secondDriver();
        FormPage pa = new FormPage(a);
        opencart.pages.RegisterPage reg = new opencart.pages.RegisterPage(a);
        reg.open();
        String emailA = TestData.uniqueEmail("idor.a");
        reg.register("Alice", "Owner", emailA, Config.DEFAULT_PASSWORD, true);
        reg.waitSuccess();
        pa.openStore("account/address.form", reg.customerToken());
        pa.fill("input-firstname", "Alice");
        pa.fill("input-lastname", "Owner");
        pa.fill("input-address-1", "7 Private Street");
        pa.fill("input-city", "Alexandria");
        pa.selectCountryAndZone("63", "Al Iskandariyah");
        pa.submit("form-address", false);
        long addressA = Db.number("SELECT a.address_id FROM {p}address a JOIN {p}customer c ON c.customer_id = a.customer_id WHERE c.email = ?", emailA);

        // customer B opens A's address id
        Customer b = registerCustomer("idor.b");
        FormPage pb = new FormPage(driver);
        pb.openStore("account/address.form", b.token, "address_id=" + addressA);
        String first = pb.value("input-firstname");
        String street = pb.value("input-address-1");
        actual("B opened address_id " + addressA + " of customer A -> first name '" + first + "', address '" + street + "'");
        assertTrue(addressA > 0, "customer A's address must exist");
        assertFalse(first.contains("Alice") || street.contains("Private"), "A's data must not be shown to B");
    }
}

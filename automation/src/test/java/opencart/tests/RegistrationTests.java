package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.pages.RegisterPage;
import opencart.utils.Db;
import opencart.utils.TestData;
import org.openqa.selenium.By;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** US_001 / Req_001 - Customer registration. */
public class RegistrationTests extends BaseTest {

    private static long accounts(String email) {
        return Db.number("SELECT COUNT(*) FROM {p}customer WHERE email=?", email);
    }

    @TC({"TC_001"})
    @Test(groups = {"smoke", "regression"}, description = "Register with valid details")
    public void registerWithValidDetails() {
        String email = TestData.uniqueEmail("john.smith");
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        actual("Telephone and Confirm Password fields: " + (reg.hasTelephoneOrConfirmField()
                ? "present" : "NOT shown on the form (OpenCart 4.0.2.3 default)"));
        reg.register("John", "Smith", email, "Test@1234", true);
        String heading = reg.waitSuccess();
        actual("Redirected to success page: '" + heading + "'");
        assertEquals(heading, "Your Account Has Been Created!");
        assertTrue(reg.isCustomerLoggedIn(), "customer should be logged in");
        actual("Logout link visible -> customer is logged in");
        Map<String, Object> row = Db.one("SELECT firstname FROM {p}customer WHERE email=?", email);
        assertTrue(row != null && "John".equals(row.get("firstname")));
        actual("Customer row created in oc_customer");
    }

    @TC({"TC_002"})
    @Test(groups = "regression", description = "Register with an already registered email")
    public void registerWithExistingEmail() {
        Customer existing = makeCustomer("dup");
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        reg.register("John", "Smith", existing.email, "Test@1234", true);
        String msg = reg.alertText();
        actual("Alert: '" + msg + "'");
        assertTrue(msg.contains("already registered"));
        long count = accounts(existing.email);
        actual("Accounts with this e-mail in DB: " + count);
        assertEquals(count, 1L);
    }

    @TC({"TC_003"})
    @Test(groups = "regression", description = "Register with all mandatory fields empty")
    public void registerAllFieldsEmpty() {
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        reg.register("", "", "", "", true);
        sleep(1500);
        List<String> errors = reg.visibleFieldErrors();
        actual("Field errors: " + String.join("; ", errors));
        assertTrue(errors.contains("First Name must be between 1 and 32 characters!"));
        assertTrue(errors.contains("Last Name must be between 1 and 32 characters!"));
        assertTrue(errors.contains("E-Mail Address does not appear to be valid!"));
        assertTrue(errors.contains("Password must be between 4 and 20 characters!"));
        assertTrue(reg.url().contains("route=account/register"));
    }

    @TC({"TC_004"})
    @Test(groups = "regression", description = "Register with a password that is too short")
    public void registerPasswordTooShort() {
        String email = TestData.uniqueEmail("short");
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        reg.register("John", "Smith", email, "123", true);
        String err = reg.fieldError("error-password");
        actual("Error: '" + err + "'");
        assertEquals(err, "Password must be between 4 and 20 characters!");
        assertEquals(accounts(email), 0L);
    }

    @TC({"TC_005"})
    @Test(groups = "regression", description = "Register with a password that is too long")
    public void registerPasswordTooLong() {
        String email = TestData.uniqueEmail("long");
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        reg.register("John", "Smith", email, "Test@1234Test@1234Test@12", true);   // 25 characters
        sleep(2500);
        long created = accounts(email);
        List<String> errors = reg.visibleFieldErrors();
        actual("Field errors: " + (errors.isEmpty() ? "none" : errors) + "; account created in DB: "
                + (created > 0 ? "yes" : "no") + "; page: " + reg.route());
        assertTrue(errors.contains("Password must be between 4 and 20 characters!"));
        assertEquals(created, 0L);
    }

    @TC({"TC_006"})
    @Test(groups = "regression", description = "Register with an invalid email format")
    public void registerInvalidEmail() {
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        reg.register("John", "Smith", "john.smith@", "Test@1234", true);
        sleep(1500);
        String browser = reg.validationMessage(By.id("input-email"));
        List<String> errors = reg.visibleFieldErrors();
        actual("Server error: " + (errors.isEmpty() ? "none" : errors) + "; browser validation: '" + browser + "'");
        assertTrue(errors.contains("E-Mail Address does not appear to be valid!") || !browser.isEmpty());
        assertTrue(reg.url().contains("route=account/register"));
    }

    @TC({"TC_007"})
    @Test(groups = "regression", description = "Register without agreeing to the Privacy Policy")
    public void registerWithoutPrivacyPolicy() {
        String email = TestData.uniqueEmail("noagree");
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        reg.register("John", "Smith", email, "Test@1234", false);
        String msg = reg.alertText();
        actual("Alert: '" + msg + "'");
        assertTrue(msg.contains("You must agree to the Privacy Policy"));
        assertEquals(accounts(email), 0L);
    }

    @TC({"TC_104"})
    @Test(groups = "regression", description = "Register with first name at the length boundary (32 / 33)")
    public void registerFirstNameBoundary() {
        RegisterPage reg = new RegisterPage(driver);
        String email32 = TestData.uniqueEmail("fn32");
        String email33 = TestData.uniqueEmail("fn33");
        reg.open();
        reg.register(TestData.repeat('A', 33), "Smith", email33, "Test@1234", true);
        String err = reg.fieldError("error-firstname");
        actual("33 chars -> '" + err + "'");
        assertEquals(err, "First Name must be between 1 and 32 characters!");
        assertEquals(accounts(email33), 0L);
        reg.open();
        reg.register(TestData.repeat('A', 32), "Smith", email32, "Test@1234", true);
        reg.waitSuccess();
        actual("32 chars -> account created");
        assertEquals(accounts(email32), 1L);
    }
}

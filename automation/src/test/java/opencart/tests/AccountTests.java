package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.pages.AccountPage;
import opencart.pages.LoginPage;
import opencart.utils.Db;
import org.openqa.selenium.By;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** US_013 / Req_009 - Account details, address book and password change. Each test uses its own new customer. */
public class AccountTests extends BaseTest {

    private static long addressId(String email, String address1) {
        return Db.number("SELECT a.address_id FROM {p}address a JOIN {p}customer c USING(customer_id) "
                + "WHERE c.email=? AND a.address_1=? ORDER BY a.address_id DESC", email, address1);
    }

    @TC({"TC_065"})
    @Test(groups = "regression", description = "Edit personal details")
    public void editPersonalDetails() {
        Customer c = registerCustomer("edit");
        AccountPage acc = new AccountPage(driver);
        acc.editDetails(c.token, "firstname", "Johnny");
        String msg = acc.alertText();
        acc.open("account/edit", c.token);
        String first = acc.inputValue("input-firstname");
        String last = acc.inputValue("input-lastname");
        boolean tel = !driver.findElements(By.id("input-telephone")).isEmpty();
        actual("Alert: '" + msg + "'. Re-opened page: first name '" + first + "', last name '" + last + "' (unchanged). "
                + "Telephone field on the form: " + (tel ? "yes" : "no (hidden by default in 4.0.2.3)"));
        assertEquals(msg, "Success: Your account has been successfully updated.");
        assertEquals(first, "Johnny");
        assertEquals(last, "Smith");
    }

    @TC({"TC_066"})
    @Test(groups = "regression", description = "Edit details with an invalid email")
    public void editInvalidEmail() {
        Customer c = registerCustomer("bademail");
        AccountPage acc = new AccountPage(driver);
        acc.editDetails(c.token, "email", "johnny@");
        sleep(1500);
        List<String> errors = acc.visibleFieldErrors();
        String browser = acc.validationMessage(By.id("input-email"));
        boolean unchanged = Db.number("SELECT COUNT(*) FROM {p}customer WHERE email=?", c.email) == 1;
        actual("Server error: " + (errors.isEmpty() ? "none" : errors) + "; browser validation: '" + browser
                + "'; e-mail in DB unchanged: " + unchanged);
        assertTrue(!errors.isEmpty() || !browser.isEmpty());
        assertTrue(unchanged);
    }

    @TC({"TC_067"})
    @Test(groups = "regression", description = "Add a new address")
    public void addAddress() {
        Customer c = registerCustomer("addr");
        AccountPage acc = new AccountPage(driver);
        acc.addAddress(c.token, "25 Corniche Road", "Alexandria", "21500", "Al Iskandariyah", false);
        String msg = acc.alertText();
        String book = acc.addressBookText(c.token);
        actual("Alert: '" + msg + "'. Address book: " + book.replace("\n", " / "));
        assertTrue(msg.contains("successfully"));
        assertTrue(book.contains("25 Corniche Road"));
    }

    @TC({"TC_068"})
    @Test(groups = "regression", description = "Edit an address")
    public void editAddress() {
        Customer c = registerCustomer("editaddr");
        AccountPage acc = new AccountPage(driver);
        acc.addAddressOk(c.token, "25 Corniche Road", true);
        long id = addressId(c.email, "25 Corniche Road");
        acc.editAddress(c.token, id, "25 Corniche Road", "Cairo", "11511", "Al Qahirah", true);
        String msg = acc.alertText();
        String book = acc.addressBookText(c.token);
        actual("City + Region changed to Cairo / Al Qahirah. Alert: '" + msg + "'. Address book: " + book.replace("\n", " / "));
        assertTrue(msg.contains("successfully"));
        assertTrue(book.contains("Cairo"));
        assertFalse(book.contains("Alexandria"));
    }

    @TC({"TC_069"})
    @Test(groups = "regression", description = "Delete an address")
    public void deleteAddress() {
        Customer c = registerCustomer("deladdr");
        AccountPage acc = new AccountPage(driver);
        acc.addAddressOk(c.token, "1 Default Street", true);
        acc.addAddressOk(c.token, "2 Second Street", false);
        acc.open("account/address", c.token);
        acc.deleteAddressRow("2 Second Street");
        String msg = acc.alertText();
        sleep(800);
        String book = acc.addressBookText(c.token);
        actual("Alert: '" + msg + "'. Default address kept: " + book.contains("1 Default Street")
                + "; '2 Second Street' removed: " + !book.contains("2 Second Street"));
        assertFalse(book.contains("2 Second Street"));
        assertTrue(book.contains("1 Default Street"));
    }

    @TC({"TC_070"})
    @Test(groups = "regression", description = "Change the default address")
    public void changeDefaultAddress() {
        Customer c = registerCustomer("defaddr");
        AccountPage acc = new AccountPage(driver);
        acc.addAddressOk(c.token, "1 Default Street", true);
        acc.addAddressOk(c.token, "2 Second Street", false);
        long second = addressId(c.email, "2 Second Street");
        acc.editAddress(c.token, second, "2 Second Street", "Alexandria", "21500", "Al Iskandariyah", true);
        acc.alertText();
        long defaultId = Db.number("SELECT a.address_id FROM {p}address a JOIN {p}customer c USING(customer_id) "
                + "WHERE c.email=? AND a.`default`=1", c.email);
        acc.open("account/address.form", c.token, "address_id=" + second);
        boolean radio = acc.isRadioChecked("input-default-yes");
        actual("Default address (oc_address.default=1) is now address_id " + defaultId + " (second address " + second
                + "); 'Default Address: Yes' ticked when editing it: " + radio);
        assertEquals(defaultId, second);
        assertTrue(radio);
    }

    @TC({"TC_071", "TC_112"})
    @Test(groups = "regression", description = "Change password; old password rejected, new one works")
    public void changePassword() {
        Customer c = registerCustomer("pwd");
        AccountPage acc = new AccountPage(driver);
        acc.changePassword(c.token, "NewPass@5678", "NewPass@5678");
        String msg = acc.alertText();
        LoginPage lp = new LoginPage(driver);
        lp.logout();
        lp.open();
        lp.login(c.email, "Test@1234");
        String old = lp.alertText();
        lp.login(c.email, "NewPass@5678");
        lp.waitLoggedIn();
        actual("Alert: '" + msg + "'. Old password -> '" + old + "'. New password -> logged in to My Account");
        assertTrue(msg.contains("successfully updated"));
        assertTrue(old.contains("No match"));
    }

    @TC({"TC_110"})
    @Test(groups = "regression", description = "Edit details with an empty first name")
    public void editEmptyFirstName() {
        Customer c = registerCustomer("emptyfn");
        AccountPage acc = new AccountPage(driver);
        acc.editDetails(c.token, "firstname", "");
        String err = acc.fieldError("error-firstname");
        String name = Db.text("SELECT firstname FROM {p}customer WHERE email=?", c.email);
        actual("Error: '" + err + "'; first name in DB still '" + name + "'");
        assertEquals(err, "First Name must be between 1 and 32 characters!");
        assertEquals(name, "John");
    }

    @TC({"TC_111"})
    @Test(groups = "regression", description = "Edit details with an email used by another account")
    public void editEmailUsedByOther() {
        Customer other = makeCustomer("other");
        Customer c = registerCustomer("me");
        AccountPage acc = new AccountPage(driver);
        acc.editDetails(c.token, "email", other.email);
        String msg = acc.alertText();
        boolean unchanged = Db.number("SELECT COUNT(*) FROM {p}customer WHERE email=?", c.email) == 1;
        actual("Alert: '" + msg + "'; own e-mail unchanged in DB: " + unchanged);
        assertTrue(msg.contains("already registered"));
        assertTrue(unchanged);
    }

    // ---------- added after the instructor review (EA>2.11) ----------
    @TC({"TC_113"})
    @Test(groups = "regression", description = "Cannot delete the only (default) address")
    public void cannotDeleteOnlyAddress() {
        Customer c = registerCustomer("onlyaddr");
        AccountPage acc = new AccountPage(driver);
        acc.addAddressOk(c.token, "1 Only Street", true);
        acc.open("account/address", c.token);
        acc.deleteFirstAddressRow();
        String msg = acc.alertText();
        sleep(500);
        boolean still = acc.addressBookText(c.token).contains("1 Only Street");
        actual("Delete the only (default) address -> '" + msg + "'; address still in the book: " + still);
        assertTrue(msg.contains("Default address required") || msg.contains("at least one address"));
        assertTrue(still);
    }

    @TC({"TC_116"})
    @Test(groups = "regression", description = "Change password with a mismatched confirmation")
    public void changePasswordMismatch() {
        Customer c = registerCustomer("mismatch");
        AccountPage acc = new AccountPage(driver);
        acc.changePassword(c.token, "NewPass@5678", "Other@5678");
        String err = acc.fieldError("error-confirm");
        actual("Error: '" + err + "'");
        assertEquals(err, "Password confirmation does not match password!");
    }
}

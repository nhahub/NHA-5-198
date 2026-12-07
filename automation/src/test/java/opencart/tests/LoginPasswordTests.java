package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.config.Config;
import opencart.pages.LoginPage;
import opencart.utils.Db;
import opencart.utils.MailCatcher;
import org.testng.annotations.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/** US_002, US_003 / Req_002 - Login, logout, login attempts and password reset. */
public class LoginPasswordTests extends BaseTest {

    @TC({"TC_008"})
    @Test(groups = {"smoke", "regression"}, description = "Login with valid credentials")
    public void loginValid() {
        Customer c = makeCustomer("login");
        LoginPage lp = new LoginPage(driver);
        lp.open();
        lp.login(c.email, c.password);
        lp.waitLoggedIn();
        actual("Redirected to My Account, customer_token in URL: " + !lp.customerToken().isEmpty());
        assertTrue(lp.url().contains("customer_token="));
    }

    @TC({"TC_009"})
    @Test(groups = "regression", description = "Login with a wrong password")
    public void loginWrongPassword() {
        Customer c = makeCustomer("wrongpw");
        LoginPage lp = new LoginPage(driver);
        lp.open();
        lp.login(c.email, "WrongPass1!");
        String msg = lp.alertText();
        actual("Alert: '" + msg + "'");
        assertEquals(msg, "Warning: No match for E-Mail Address and/or Password.");
        assertTrue(lp.url().contains("route=account/login"));
    }

    @TC({"TC_010"})
    @Test(groups = "regression", description = "Login with an unregistered email")
    public void loginUnregisteredEmail() {
        LoginPage lp = new LoginPage(driver);
        lp.open();
        lp.login("nobody.here@testmail.com", "Test@1234");
        String msg = lp.alertText();
        actual("Alert: '" + msg + "'");
        assertTrue(msg.contains("No match for E-Mail Address and/or Password"));
    }

    @TC({"TC_011"})
    @Test(groups = "regression", description = "Login blocked after repeated failed attempts")
    public void loginBlockedAfterFailedAttempts() {
        Customer c = makeCustomer("lock");
        int limit = Integer.parseInt(Db.text("SELECT value FROM {p}setting WHERE `key`='config_login_attempts'"));
        LoginPage lp = new LoginPage(driver);
        lp.open();
        String last = "";
        for (int i = 0; i < limit + 1; i++) {
            lp.login(c.email, "WrongPass1!");
            last = lp.alertText();
            sleep(300);
        }
        actual("Limit=" + limit + ". Wrong password after the limit -> '" + last + "'");
        lp.login(c.email, c.password);
        String msg = lp.alertText();
        actual("Correct password during block -> '" + msg + "'");
        driver.get(Config.BASE_URL + "/index.php?route=common/home&language=en-gb");
        boolean loggedIn = lp.isCustomerLoggedIn();
        actual("Session after the refused login: customer " + (loggedIn ? "IS" : "is NOT") + " logged in (Logout link "
                + (loggedIn ? "shown" : "hidden") + ")");
        assertTrue(msg.contains("exceeded allowed number of login attempts"), "correct password must be refused during the block");
        assertFalse(loggedIn, "refused login must not create a logged-in session");
        assertTrue(last.contains("exceeded allowed number of login attempts"), "block message expected after the limit");
    }

    @TC({"TC_012"})
    @Test(groups = "regression", description = "Logout ends the session")
    public void logoutEndsSession() {
        Customer c = registerCustomer("logout");
        LoginPage lp = new LoginPage(driver);
        lp.logout();
        String heading = lp.heading();
        actual("Logout page heading: '" + heading + "'");
        driver.get(Config.BASE_URL + "/index.php?route=account/account&language=en-gb&customer_token=" + c.token);
        actual("Opening My Account URL again -> " + lp.route());
        assertEquals(heading, "Account Logout");
        assertTrue(lp.url().contains("route=account/login"));
    }

    @TC({"TC_013"})
    @Test(groups = "regression", description = "Login with empty email and password")
    public void loginEmptyFields() {
        LoginPage lp = new LoginPage(driver);
        lp.open();
        lp.login("", "");
        String msg = lp.alertText();
        actual("Alert: '" + msg + "'");
        assertTrue(msg.contains("No match"));
    }

    // ---------------- password reset (US_003) ----------------
    private static String resetLink(MailCatcher.Mail mail) {
        if (mail == null) return "";
        Matcher m = Pattern.compile("(http[^\\s\"<]*route=account/forgotten\\.reset[^\\s\"<]*)").matcher(mail.body);
        return m.find() ? m.group(1).replace("&amp;", "&") : "";
    }

    private String requestResetAndGetLink(LoginPage lp, String email) {
        lp.openForgotten();
        lp.requestReset(email);
        lp.waitForUrl("route=account/login");
        return resetLink(MailCatcher.waitForMail(email, "reset", 10));
    }

    @TC({"TC_014"})
    @Test(groups = "regression", description = "Request reset link with a registered email")
    public void resetLinkRegisteredEmail() {
        Customer c = makeCustomer("reset");
        LoginPage lp = new LoginPage(driver);
        lp.openForgotten();
        lp.requestReset(c.email);
        lp.waitForUrl("route=account/login");
        String msg = lp.alertText();
        actual("Message: '" + msg + "'");
        MailCatcher.Mail mail = MailCatcher.waitForMail(c.email, "reset", 10);
        assertNotNull(mail, "reset e-mail not received");
        actual("E-mail received: '" + mail.subject + "', contains reset link: " + (!resetLink(mail).isEmpty() ? "yes" : "no"));
        assertTrue(msg.contains("link has been sent"), "message should say a reset link was sent");
    }

    @TC({"TC_015"})
    @Test(groups = "regression", description = "Request reset link with an unregistered email")
    public void resetLinkUnregisteredEmail() {
        String email = "nobody.here@testmail.com";
        int before = MailCatcher.count(email);
        LoginPage lp = new LoginPage(driver);
        lp.openForgotten();
        lp.requestReset(email);
        String msg = lp.alertText();
        sleep(1500);
        int sent = MailCatcher.count(email) - before;
        actual("Alert: '" + msg + "'; e-mails sent to that address: " + sent);
        assertTrue(msg.contains("not found in our records"));
        assertEquals(sent, 0);
    }

    @TC({"TC_016", "TC_017", "TC_019"})
    @Test(groups = "regression", description = "Reset link opens the page, new password works, old fails, link cannot be reused")
    public void resetPasswordFullFlow() {
        Customer c = makeCustomer("resetflow");
        LoginPage lp = new LoginPage(driver);
        String link = requestResetAndGetLink(lp, c.email);
        assertFalse(link.isEmpty(), "reset link not found in the e-mail");
        driver.get(link);
        boolean fields = lp.resetPageHasPasswordFields();
        actual("TC_016: reset page '" + lp.heading() + "' with password + confirm fields: " + fields);
        assertTrue(fields);
        lp.setNewPassword("NewPass@5678", "NewPass@5678");
        lp.waitForUrl("route=account/login");
        actual("TC_017: password updated, redirected to login");
        lp.login(c.email, "NewPass@5678");
        lp.waitLoggedIn();
        actual("new password login OK");
        lp.logout();
        lp.open();
        lp.login(c.email, c.password);
        String old = lp.alertText();
        actual("old password -> '" + old + "'");
        assertTrue(old.contains("No match"));
        driver.get(link);
        String reuse = lp.alertTextOrEmpty(5);
        actual("TC_019: reused link -> '" + (reuse.isEmpty() ? lp.route() : reuse) + "'");
        assertTrue(lp.url().contains("route=account/login") || reuse.toLowerCase().contains("invalid"));
    }

    @TC({"TC_018"})
    @Test(groups = "regression", description = "Open an invalid (tampered) reset link")
    public void resetInvalidLink() {
        Customer c = makeCustomer("tamper");
        LoginPage lp = new LoginPage(driver);
        String link = requestResetAndGetLink(lp, c.email);
        String tampered = link.replaceAll("code=\\w{6}", "code=zzzzzz");
        driver.get(tampered);
        String msg = lp.alertTextOrEmpty(5);
        actual("Tampered code -> page " + lp.route() + ", message '" + msg + "'");
        assertTrue(lp.url().contains("route=account/login"));
        assertTrue(msg.toLowerCase().contains("invalid") || msg.contains("used previously"));
    }
}

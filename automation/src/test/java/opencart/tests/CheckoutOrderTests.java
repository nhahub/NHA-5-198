package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.config.Config;
import opencart.pages.AccountPage;
import opencart.pages.BasePage;
import opencart.pages.CartPage;
import opencart.pages.CheckoutPage;
import opencart.pages.LoginPage;
import opencart.pages.RegisterPage;
import opencart.utils.Db;
import opencart.utils.Flows;
import opencart.utils.MailCatcher;
import opencart.utils.TestData;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static opencart.utils.Flows.IPHONE;
import static opencart.utils.Flows.MACBOOK;
import static opencart.utils.Flows.addToCart;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/** US_010, US_011 / Req_007 (checkout) and US_012 / Req_008 (order history, data separation). */
public class CheckoutOrderTests extends BaseTest {

    @TC({"TC_050"})
    @Test(groups = {"smoke", "regression"}, description = "Guest checkout with valid details")
    public void guestCheckoutValid() {
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        co.fillGuest(TestData.uniqueEmail("sara.ali"));
        co.submitGuest();
        String step1 = co.alertText();
        assertTrue(co.chooseShipping(true));
        String step2 = co.alertText();
        assertTrue(co.choosePayment(true));
        co.agreeTerms(true);
        List<CheckoutPage.Line> rows = co.summaryRows();
        actual("Step 1: '" + step1 + "'; shipping: '" + step2 + "'; payment chosen; summary shows " + rows);
        assertTrue(step1.contains("guest account information has been saved"));
        assertFalse(rows.isEmpty());
    }

    @TC({"TC_051"})
    @Test(groups = "regression", description = "Registered checkout with a saved address")
    public void registeredCheckoutSavedAddress() {
        Customer c = registerCustomer("saved");
        new AccountPage(driver).addAddressOk(c.token, "25 Corniche Road", true);
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        boolean ticked = co.existingAddressTicked();
        String selected = co.selectedSavedAddress();
        List<String> options = co.savedAddressOptions();
        co.chooseFirstSavedAddress();
        co.chooseShipping(true);
        co.choosePayment(true);
        co.agreeTerms(true);
        boolean reached = !co.summaryRows().isEmpty();
        actual("'I want to use an existing address' ticked: " + ticked + "; saved address in the list: "
                + options.subList(1, options.size()) + "; pre-selected value: '" + selected
                + "' (customer must pick it); after picking it, summary reached without retyping: " + reached);
        assertTrue(reached);
        assertTrue(selected.contains("Corniche"), "the default saved address should be pre-selected");
    }

    @TC({"TC_052"})
    @Test(groups = "regression", description = "Mandatory billing fields empty")
    public void guestMandatoryFieldsEmpty() {
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        co.chooseGuest();
        co.submitGuest();
        List<String> errors = co.visibleFieldErrors();
        actual("Errors: " + String.join("; ", errors));
        for (String e : List.of("First Name must be between 1 and 32 characters!", "Address 1 must be between 3 and 128 characters!",
                "City must be between 2 and 128 characters!", "Please select a region / state!")) {
            assertTrue(errors.contains(e), "missing error: " + e);
        }
        assertTrue(co.shippingMethodValue().isEmpty());
    }

    @TC({"TC_053"})
    @Test(groups = "regression", description = "Guest checkout with an invalid email")
    public void guestInvalidEmail() {
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        co.fillGuest("sara.ali@");
        co.submitGuest();
        List<String> errors = co.visibleFieldErrors();
        String browser = co.validationMessage(By.id("input-email"));
        actual("Server error: " + (errors.isEmpty() ? "none" : errors) + "; browser validation: '" + browser + "'");
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("e-mail address does not appear to be valid")) || !browser.isEmpty());
    }

    @TC({"TC_054"})
    @Test(groups = "regression", description = "Continue without a delivery method")
    public void continueWithoutShippingMethod() {
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        co.fillGuest(TestData.uniqueEmail("noship"));
        co.submitGuest();
        co.chooseShipping(false);
        List<String> err = co.methodErrors();
        actual("Message(s): " + err + "; shipping method field: '" + co.shippingMethodValue() + "'");
        assertTrue(err.stream().anyMatch(e -> e.toLowerCase().contains("shipping method")));
        assertTrue(co.shippingMethodValue().isEmpty());
    }

    @TC({"TC_055"})
    @Test(groups = "regression", description = "Continue without a payment method")
    public void continueWithoutPaymentMethod() {
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        co.fillGuest(TestData.uniqueEmail("nopay"));
        co.submitGuest();
        co.chooseShipping(true);
        co.choosePayment(false);
        List<String> err = co.methodErrors();
        actual("Message(s): " + err);
        assertTrue(err.stream().anyMatch(e -> e.toLowerCase().contains("payment method")));
    }

    @TC({"TC_056"})
    @Test(groups = "regression", description = "Continue without agreeing to Terms & Conditions")
    public void confirmWithoutTerms() {
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        String email = TestData.uniqueEmail("noterms");
        co.fillGuest(email);
        co.submitGuest();
        co.chooseShipping(true);
        co.choosePayment(true);
        co.agreeTerms(false);
        boolean active = co.confirmButtonActive();
        boolean disabled = co.confirmButtonDisabled();
        String msg = co.alertTextOrEmpty(2);
        boolean placed = Db.number("SELECT COUNT(*) FROM {p}order WHERE email=? AND order_status_id>0", email) > 0;
        actual("Terms unticked. Active Confirm Order button: " + active + "; Confirm Order shown but DISABLED: " + disabled
                + "; warning about Terms & Conditions: '" + (msg.isEmpty() ? "none" : msg) + "'; order placed: " + (placed ? "yes" : "no"));
        assertFalse(placed, "order must not be placed without agreeing");
        assertTrue((msg + co.confirmAreaText()).contains("Terms & Conditions"), "a warning about the Terms & Conditions is expected");
    }

    @TC({"TC_057"})
    @Test(groups = "regression", description = "Order summary is correct")
    public void orderSummaryCorrect() {
        addToCart(driver, IPHONE, 2);
        addToCart(driver, MACBOOK, 1);
        CheckoutPage co = Flows.checkoutUntilConfirm(driver, TestData.uniqueEmail("summary"));
        List<CheckoutPage.Line> rows = co.summaryRows();
        Map<String, Double> totals = co.summaryTotals();
        actual("Rows " + rows + "; totals " + totals);
        assertEquals(rows.size(), 2);
        assertTrue(rows.stream().anyMatch(r -> r.name.equals("iPhone") && r.quantity == 2));
        assertTrue(rows.stream().anyMatch(r -> r.name.equals("MacBook") && r.quantity == 1));
        assertEquals(totals.get("Sub-Total").doubleValue(), 2 * 101.0 + 500.0, 0.001);
        assertEquals(totals.get("Flat Shipping Rate").doubleValue(), 5.0, 0.001);
        double sum = totals.entrySet().stream().filter(e -> !e.getKey().equals("Total")).mapToDouble(Map.Entry::getValue).sum();
        assertEquals(totals.get("Total").doubleValue(), BasePage.round2(sum), 0.001);
    }

    @TC({"TC_058", "TC_059", "TC_060"})
    @Test(groups = {"smoke", "regression"}, description = "Success page, empty cart and confirmation e-mail after an order")
    public void orderConfirmation() {
        String email = TestData.uniqueEmail("confirm");
        addToCart(driver, IPHONE, 1);
        CheckoutPage co = Flows.checkoutUntilConfirm(driver, email);
        String heading = co.confirmOrder();
        actual("TC_058: success page '" + heading + "'");
        CartPage cart = new CartPage(driver);
        cart.open();
        boolean empty = cart.contentText().contains("Your shopping cart is empty!");
        actual("TC_059: cart empty after order: " + empty);
        long orderId = Flows.latestOrderId(email);
        MailCatcher.Mail mail = MailCatcher.waitForMail(email, "Order", 10);
        actual("TC_060: e-mail '" + (mail == null ? "NOT received" : mail.subject) + "', contains order ID " + orderId + ": "
                + (mail != null && mail.body.contains(String.valueOf(orderId))) + ", contains product: " + (mail != null && mail.body.contains("iPhone")));
        assertEquals(heading, "Your order has been placed!");
        assertTrue(empty);
        assertNotNull(mail);
        assertTrue(mail.body.contains(String.valueOf(orderId)));
    }

    @TC({"TC_061"})
    @Test(groups = "regression", description = "New order appears in order history")
    public void orderInHistory() {
        Customer c = registerCustomer("history");
        AccountPage acc = new AccountPage(driver);
        acc.addAddressOk(c.token, "25 Corniche Road", true);
        Flows.placeOrder(driver, null, null, IPHONE, 1);
        long orderId = Flows.latestOrderId(c.email);
        acc.open("account/order", c.token);
        String table = acc.ordersTableText();
        int listed = table.split("#" + orderId + "\\b", -1).length - 1;
        actual("Order #" + orderId + " listed " + listed + " time(s); row: "
                + table.lines().filter(l -> l.contains("#" + orderId)).findFirst().orElse(""));
        assertEquals(listed, 1);
        assertTrue(table.contains("Pending"));
    }

    private static List<Long> orderIdsOf(String email) {
        List<Long> ids = new ArrayList<>();
        for (Map<String, Object> r : Db.query("SELECT order_id FROM {p}order WHERE email=? AND order_status_id>0 ORDER BY order_id", email)) {
            ids.add(Long.valueOf(r.get("order_id").toString()));
        }
        return ids;
    }

    /** Registers a customer in its own browser, adds an address and places n orders. Returns the e-mail. */
    private String customerWithOrders(String prefix, int orders) {
        WebDriver d = secondDriver();
        String email = TestData.uniqueEmail(prefix);
        RegisterPage reg = new RegisterPage(d);
        reg.open();
        reg.register("John", "Smith", email, Config.DEFAULT_PASSWORD, true);
        reg.waitSuccess();
        new AccountPage(d).addAddressOk(reg.customerToken(), "25 Corniche Road", true);
        for (int i = 0; i < orders; i++) Flows.placeOrder(d, null, null, IPHONE, 1, MACBOOK, 1);
        d.quit();
        return email;
    }

    @TC({"TC_062", "TC_063", "TC_064"})
    @Test(groups = "regression", description = "Order history lists only own orders, details, and another customer's order by URL")
    public void orderHistoryDataSeparation() {
        String a = customerWithOrders("custA", 2);
        String b = customerWithOrders("custB", 1);
        List<Long> aIds = orderIdsOf(a);
        List<Long> bIds = orderIdsOf(b);
        LoginPage lp = new LoginPage(driver);
        lp.open();
        lp.login(a, Config.DEFAULT_PASSWORD);
        lp.waitLoggedIn();
        String token = lp.customerToken();
        AccountPage acc = new AccountPage(driver);
        acc.open("account/order", token);
        List<Long> shown = new ArrayList<>();
        Matcher m = Pattern.compile("#(\\d+)").matcher(acc.ordersTableText());
        while (m.find()) shown.add(Long.valueOf(m.group(1)));
        shown.sort(null);
        actual("TC_062: A's orders " + aIds + ", B's order " + bIds + "; A's history shows " + shown);
        assertEquals(shown, aIds);
        assertFalse(shown.contains(bIds.get(0)));

        acc.open("account/order.info", token, "order_id=" + aIds.get(0));
        String info = acc.contentText();
        boolean ok = info.contains("iPhone") && info.contains("MacBook") && info.contains("Flat Shipping Rate")
                && info.contains("Pending") && info.contains("Corniche");
        actual("TC_063: details of #" + aIds.get(0) + " show products, shipping, status and address: " + ok);
        assertTrue(ok);

        acc.open("account/order.info", token, "order_id=" + bIds.get(0));
        String other = acc.contentText();
        boolean leaked = other.contains(b) || (other.contains("iPhone") && other.contains("#" + bIds.get(0)));
        actual("TC_064: opening B's order #" + bIds.get(0) + " as A -> '" + other.lines().findFirst().orElse("") + "', B's data shown: " + leaked);
        assertFalse(leaked);
    }

    @TC({"TC_107"})
    @Test(groups = "regression", description = "Customer with no orders")
    public void customerWithNoOrders() {
        Customer c = registerCustomer("noorders");
        AccountPage acc = new AccountPage(driver);
        acc.open("account/order", c.token);
        boolean shown = acc.contentText().contains("You have not made any previous orders!");
        actual(shown ? "Message: 'You have not made any previous orders!'" : "Message not shown");
        assertTrue(shown);
    }

    // ---------- added after the instructor review (EA>2.11) ----------
    @TC({"TC_114"})
    @Test(groups = "regression", description = "Order history requires login")
    public void orderHistoryRequiresLogin() {
        LoginPage lp = new LoginPage(driver);
        lp.openRoute("account/order");
        String a = lp.route();
        lp.openRoute("account/order.info", "order_id=1");
        String b = lp.route();
        actual("Logged out: account/order -> " + a + "; account/order.info&order_id=1 -> " + b);
        assertEquals(a, "account/login");
        assertEquals(b, "account/login");
    }

    @TC({"TC_115"})
    @Test(groups = "regression", description = "Open a non-existing order ID")
    public void openNonExistingOrder() {
        Customer c = registerCustomer("noorder");
        AccountPage acc = new AccountPage(driver);
        acc.open("account/order.info", c.token, "order_id=999999");
        String text = acc.contentText().toLowerCase();
        actual("order_id=999999 -> '" + acc.contentText().lines().findFirst().orElse("") + "'");
        assertTrue(text.contains("could not be found") || text.contains("cannot be found"));
    }
}

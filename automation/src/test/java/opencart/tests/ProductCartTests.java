package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.pages.BasePage;
import opencart.pages.CartPage;
import opencart.pages.LoginPage;
import opencart.pages.ProductPage;
import opencart.utils.Db;
import org.openqa.selenium.By;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static opencart.utils.Flows.CINEMA;
import static opencart.utils.Flows.IPHONE;
import static opencart.utils.Flows.MACBOOK;
import static opencart.utils.Flows.SAMSUNG_TAB;
import static opencart.utils.Flows.addToCart;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/** US_006 / Req_004 (product page) and US_007, US_008 / Req_005 (shopping cart). */
public class ProductCartTests extends BaseTest {

    @TC({"TC_031"})
    @Test(groups = "regression", description = "View product details")
    public void productDetails() {
        ProductPage pp = new ProductPage(driver);
        pp.open(CINEMA);
        String info = pp.contentText();
        boolean name = pp.name().equals("Apple Cinema 30\"");
        boolean price = info.contains("$");
        boolean description = !driver.findElement(By.id("tab-description")).getAttribute("textContent").trim().isEmpty();
        boolean image = !driver.findElements(By.cssSelector("#content img")).isEmpty();
        boolean availability = info.contains("Availability:");
        boolean options = pp.optionCount() >= 9;
        actual("name: " + name + "; price: " + price + "; description: " + description + "; image: " + image
                + "; availability: " + availability + "; options: " + options);
        assertTrue(name && price && description && image && availability && options);
    }

    @TC({"TC_032"})
    @Test(groups = "regression", description = "Add to cart without a mandatory option")
    public void addWithoutMandatoryOptions() {
        ProductPage pp = new ProductPage(driver);
        pp.open(CINEMA);
        pp.setQuantity("2");
        pp.addToCart();
        List<String> errors = pp.optionErrors();
        String cart = pp.cartButtonText();
        actual("Errors for the empty mandatory options: " + errors + " (Text, Date, Time, Date&Time have default values); header cart: '" + cart + "'");
        assertTrue(errors.size() >= 5);
        assertTrue(errors.stream().allMatch(e -> e.contains("required")));
        assertTrue(cart.startsWith("0 item"));
    }

    @TC({"TC_105"})
    @Test(groups = "regression", description = "Add to cart with all mandatory options selected")
    public void addWithAllMandatoryOptions() throws IOException {
        Path upload = Files.createTempFile("qa_upload", ".txt");
        Files.writeString(upload, "QA upload file");
        ProductPage pp = new ProductPage(driver);
        pp.open(CINEMA);
        pp.fillCinemaOptions(upload.toAbsolutePath().toString());
        pp.setQuantity("2");
        String msg = pp.addToCartAndRead();
        CartPage cart = new CartPage(driver);
        cart.open();
        List<CartPage.Row> rows = cart.rows();
        String text = rows.isEmpty() ? "" : rows.get(0).text.replace("\n", " / ");
        actual("Alert: '" + msg + "'. Cart line shows: " + text);
        assertTrue(msg.contains("Success"));
        assertTrue(text.contains("QA text") && text.contains("Textarea: QA textarea") && text.contains("File:"));
    }

    /** Tries each quantity on the iPhone page; returns "qty: alert, quantity in cart" notes and fills flags. */
    private List<String[]> tryQuantities(String... quantities) {
        List<String[]> results = new ArrayList<>();
        for (String q : quantities) {
            driver.manage().deleteAllCookies();
            ProductPage pp = new ProductPage(driver);
            pp.open(IPHONE);
            pp.setQuantity(q);
            String alert = pp.addToCartAndRead();
            CartPage cart = new CartPage(driver);
            cart.open();
            List<CartPage.Row> rows = cart.rows();
            String inCart = rows.isEmpty() || rows.get(0).quantity == null ? "0" : rows.get(0).quantity.toString();
            results.add(new String[]{q, alert.isEmpty() ? "no message" : alert, inCart});
        }
        return results;
    }

    private void checkInvalidQuantities(List<String[]> results) {
        StringBuilder sb = new StringBuilder();
        for (String[] r : results) sb.append("qty '").append(r[0]).append("': alert '").append(r[1]).append("', quantity in cart = ").append(r[2]).append("; ");
        actual(sb.toString().trim());
        for (String[] r : results) assertEquals(r[2], "0", "an invalid quantity must not reach the cart");
        for (String[] r : results) assertFalse(r[1].startsWith("Success"), "a success message must not be shown for an invalid quantity");
    }

    @TC({"TC_033"})
    @Test(groups = "regression", description = "Quantity of zero or negative")
    public void quantityZeroOrNegative() {
        checkInvalidQuantities(tryQuantities("0", "-2"));
    }

    @TC({"TC_034"})
    @Test(groups = "regression", description = "Quantity with non-numeric text")
    public void quantityNonNumeric() {
        checkInvalidQuantities(tryQuantities("abc", "@#"));
    }

    @TC({"TC_035"})
    @Test(groups = "regression", description = "Submit a review with all required fields")
    public void reviewWithRequiredFields() {
        ProductPage pp = new ProductPage(driver);
        pp.open(IPHONE);
        pp.writeReview("John", "Very good product and fast delivery.", 4);
        String alert = pp.alertTextOrEmpty(3);
        Map<String, Object> row = Db.one("SELECT status FROM {p}review WHERE product_id=? AND author='John' ORDER BY review_id DESC", IPHONE);
        actual("Message on page: '" + (alert.isEmpty() ? "none" : alert) + "'; review saved in DB: " + (row != null ? "yes" : "no")
                + " (server answers 'Error: Could not load model ...Product\\Product!' - see browser DevTools > Network)");
        assertTrue(alert.contains("Thank you for your review"));
        assertNotNull(row);
    }

    @TC({"TC_036"})
    @Test(groups = "regression", description = "Submit a review with missing fields")
    public void reviewMissingFields() {
        ProductPage pp = new ProductPage(driver);
        pp.open(IPHONE);
        pp.writeReview("", "", null);
        List<String> errors = pp.visibleFieldErrors();
        actual("Field errors shown: " + (errors.isEmpty() ? "none" : errors));
        assertTrue(errors.size() >= 2);
    }

    @TC({"TC_037"})
    @Test(groups = {"smoke", "regression"}, description = "Add a product to the cart")
    public void addToCartTest() {
        String msg = addToCart(driver, IPHONE, 1);
        sleep(1000);
        String btn = new ProductPage(driver).cartButtonText();
        actual("Alert: '" + msg + "'; header cart: '" + btn + "'");
        assertTrue(msg.contains("Success: You have added iPhone to your shopping cart!"));
        assertTrue(btn.startsWith("1 item"));
    }

    @TC({"TC_038"})
    @Test(groups = "regression", description = "Add the same product twice")
    public void addSameProductTwice() {
        addToCart(driver, IPHONE, 1);
        addToCart(driver, IPHONE, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        List<CartPage.Row> rows = cart.rows();
        CartPage.Row r = rows.get(0);
        double expected = BasePage.round2(r.unit * 2);
        actual("Cart lines: " + rows.size() + "; quantity: " + r.quantity + "; unit price " + r.unit + " x 2 = " + expected
                + " but line total shows " + r.total);
        assertEquals(rows.size(), 1);
        assertEquals(r.quantity.intValue(), 2);
        assertEquals(r.total.doubleValue(), expected, 0.001, "line total must be unit price x quantity");
    }

    @TC({"TC_039"})
    @Test(groups = "regression", description = "Checkout with an out-of-stock product")
    public void checkoutOutOfStockProduct() {
        addToCart(driver, SAMSUNG_TAB, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        String text = cart.contentText();
        boolean marked = text.contains("***");
        cart.clickCheckout();
        actual("Cart marks product with ***: " + marked + "; warning shown: " + text.contains("not available in the desired quantity")
                + "; clicking Checkout -> " + cart.route());
        assertTrue(marked);
        assertTrue(cart.url().contains("route=checkout/cart"));
    }

    @TC({"TC_040"})
    @Test(groups = "regression", description = "Change quantity in the cart")
    public void changeQuantityInCart() {
        addToCart(driver, IPHONE, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        double unit = cart.rows().get(0).unit;
        cart.updateQuantity(0, 3);
        CartPage.Row r = cart.rows().get(0);
        Map<String, Double> totals = cart.totals();
        actual("Qty " + r.quantity + "; Sub-Total (ex tax) " + totals.get("Sub-Total") + " = 3 x 101.00; line total " + r.total
                + " but unit " + unit + " x 3 = " + BasePage.round2(unit * 3) + "; cart Total " + totals.get("Total"));
        assertEquals(r.quantity.intValue(), 3);
        assertEquals(totals.get("Sub-Total").doubleValue(), 303.0, 0.001);
        assertEquals(r.total.doubleValue(), BasePage.round2(unit * 3), 0.001, "line total must be unit price x quantity");
    }

    @TC({"TC_041"})
    @Test(groups = "regression", description = "Remove an item from the cart")
    public void removeItem() {
        addToCart(driver, IPHONE, 1);
        addToCart(driver, MACBOOK, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        List<String> before = cart.names();
        cart.remove(0);
        List<String> after = cart.names();
        Double sub = cart.total("Sub-Total");
        actual("Before: " + before + "; after removing '" + before.get(0) + "': " + after + "; Sub-Total " + sub + " (= MacBook 500.00 ex tax)");
        assertEquals(after, List.of("MacBook"));
        assertEquals(sub.doubleValue(), 500.0, 0.001);
    }

    @TC({"TC_042"})
    @Test(groups = "regression", description = "Empty cart")
    public void emptyCart() {
        addToCart(driver, IPHONE, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        cart.remove(0);
        driver.navigate().refresh();
        boolean msg = cart.contentText().contains("Your shopping cart is empty!");
        boolean checkout = cart.hasCheckoutButton();
        actual("Message 'Your shopping cart is empty!' shown: " + msg + "; Checkout button shown: " + checkout);
        assertTrue(msg);
        assertFalse(checkout);
    }

    @TC({"TC_043"})
    @Test(groups = "regression", description = "Cart contents kept after login")
    public void cartKeptAfterLogin() {
        Customer c = makeCustomer("cartkeep");
        addToCart(driver, IPHONE, 1);
        LoginPage lp = new LoginPage(driver);
        lp.open();
        lp.login(c.email, c.password);
        lp.waitLoggedIn();
        CartPage cart = new CartPage(driver);
        cart.open();
        List<String> names = cart.names();
        actual("Cart after login: " + names);
        assertEquals(names, List.of("iPhone"));
    }

    @TC({"TC_106"})
    @Test(groups = "regression", description = "Set the quantity to zero in the cart")
    public void setQuantityZeroInCart() {
        addToCart(driver, IPHONE, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        cart.updateQuantity(0, 0);
        driver.navigate().refresh();
        List<CartPage.Row> rows = cart.rows();
        actual("After quantity 0: lines in cart = " + rows.size() + "; empty message: " + cart.contentText().contains("Your shopping cart is empty!"));
        assertTrue(rows.isEmpty());
    }
}

package opencart.utils;

import opencart.pages.CartPage;
import opencart.pages.CheckoutPage;
import opencart.pages.ProductPage;
import org.openqa.selenium.WebDriver;

/** Reusable business flows built from page objects (used as test preconditions). */
public final class Flows {

    public static final int IPHONE = 40;
    public static final int CINEMA = 42;
    public static final int MACBOOK = 43;
    public static final int SAMSUNG_TAB = 49;   // quantity 0 in the demo data

    private Flows() { }

    public static String addToCart(WebDriver driver, int productId, int qty) {
        ProductPage pp = new ProductPage(driver);
        pp.open(productId);
        pp.setQuantity(String.valueOf(qty));
        pp.addToCart();
        return pp.alertText();
    }

    /** Runs checkout up to the Confirm Order step. Guest when guestEmail is not null, else a logged-in customer. */
    public static CheckoutPage checkoutUntilConfirm(WebDriver driver, String guestEmail) {
        CheckoutPage co = new CheckoutPage(driver);
        co.open();
        if (guestEmail != null) {
            co.fillGuest(guestEmail);
            co.submitGuest();
        } else {
            co.chooseFirstSavedAddress();
        }
        co.chooseShipping(true);
        co.choosePayment(true);
        co.agreeTerms(true);
        return co;
    }

    /** Adds products (id, qty pairs), applies an optional coupon and confirms the order. Returns the summary text. */
    public static String placeOrder(WebDriver driver, String guestEmail, String coupon, int... idQty) {
        for (int i = 0; i < idQty.length; i += 2) addToCart(driver, idQty[i], idQty[i + 1]);
        if (coupon != null) {
            CartPage cart = new CartPage(driver);
            cart.open();
            cart.applyCoupon(coupon);
        }
        CheckoutPage co = checkoutUntilConfirm(driver, guestEmail);
        String summary = co.summaryRows() + " " + co.summaryTotals();
        co.confirmOrder();
        return summary;
    }

    public static long latestOrderId(String email) {
        return Db.number("SELECT order_id FROM {p}order WHERE email=? AND order_status_id>0 ORDER BY order_id DESC", email);
    }
}

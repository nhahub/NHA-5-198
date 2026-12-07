package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.pages.BasePage;
import opencart.pages.CartPage;
import opencart.utils.Db;
import opencart.utils.Flows;
import opencart.utils.TestData;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static opencart.utils.Flows.IPHONE;
import static opencart.utils.Flows.addToCart;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/** US_009 / Req_006 - Coupons in the cart. Coupons come from environment/test_data.sql. */
public class CouponTests extends BaseTest {

    static final String ERROR = "Warning: Coupon is either invalid, expired or reached its usage limit!";

    private CartPage cartWithIphone() {
        addToCart(driver, IPHONE, 1);
        CartPage cart = new CartPage(driver);
        cart.open();
        return cart;
    }

    private static Map<String, Double> couponLines(Map<String, Double> totals) {
        Map<String, Double> out = new LinkedHashMap<>();
        totals.forEach((k, v) -> {
            if (k.startsWith("Coupon")) out.put(k, v);
        });
        return out;
    }

    @TC({"TC_044", "TC_094"})
    @Test(groups = "regression", description = "Apply a valid coupon")
    public void applyValidCoupon() {
        CartPage cart = cartWithIphone();
        Map<String, Double> before = cart.totals();
        String msg = cart.applyCoupon("SAVE10");
        Map<String, Double> after = cart.totals();
        Double line = couponLines(after).values().stream().findFirst().orElse(null);
        actual("Alert: '" + msg + "'. Sub-Total " + after.get("Sub-Total") + ", coupon line " + line
                + ", Total " + before.get("Total") + " -> " + after.get("Total"));
        assertEquals(msg, "Success: Your coupon discount has been applied!");
        assertNotNull(line, "no coupon line in the totals");
        assertEquals(line.doubleValue(), -BasePage.round2(before.get("Sub-Total") * 0.10), 0.001);
    }

    private void rejected(String code, String label) {
        CartPage cart = cartWithIphone();
        Double before = cart.total("Total");
        String msg = cart.applyCoupon(code);
        Double after = cart.total("Total");
        actual(label + ": '" + msg + "'; Total " + before + " -> " + after);
        assertEquals(msg, ERROR);
        assertEquals(after, before);
    }

    @TC({"TC_045"})
    @Test(groups = "regression", description = "Apply an invalid coupon")
    public void invalidCoupon() {
        rejected("INVALID123", "INVALID123");
    }

    @TC({"TC_046", "TC_095"})
    @Test(groups = "regression", description = "Apply an expired coupon")
    public void expiredCoupon() {
        rejected("EXPIRED10", "EXPIRED10 (ended 2025-12-31)");
    }

    @TC({"TC_047", "TC_096"})
    @Test(groups = "regression", description = "Apply a coupon that reached its usage limit")
    public void couponUsageLimitReached() {
        String sql = "SELECT COUNT(*) FROM {p}coupon_history ch JOIN {p}coupon c USING(coupon_id) WHERE c.code='ONCE10'";
        if (Db.number(sql) == 0) {   // precondition: ONCE10 (uses per coupon = 1) is used once in a real order
            WebDriver other = secondDriver();
            Flows.placeOrder(other, TestData.uniqueEmail("once"), "ONCE10", IPHONE, 1);
        }
        long used = Db.number(sql);
        rejected("ONCE10", "ONCE10 already used " + used + " time(s) (limit 1)");
    }

    @TC({"TC_048"})
    @Test(groups = "regression", description = "Apply a second coupon")
    public void secondCouponReplacesFirst() {
        CartPage cart = cartWithIphone();
        cart.applyCoupon("SAVE10");
        Map<String, Double> first = couponLines(cart.totals());
        String msg = cart.applyCoupon("SAVE20");
        Map<String, Double> second = couponLines(cart.totals());
        actual("After SAVE10: " + first + "; after SAVE20: '" + msg + "', coupon lines now " + second);
        assertEquals(second.size(), 1);
        assertTrue(second.keySet().iterator().next().contains("SAVE20"));
    }

    @TC({"TC_049"})
    @Test(groups = "regression", description = "Discount shown as separate total line")
    public void discountSeparateLine() {
        CartPage cart = cartWithIphone();
        cart.applyCoupon("SAVE10");
        Map<String, Double> totals = cart.totals();
        actual("Totals section: " + totals);
        List<String> keys = List.copyOf(totals.keySet());
        assertEquals(keys.get(0), "Sub-Total");
        assertTrue(keys.stream().anyMatch(k -> k.startsWith("Coupon (SAVE10)")));
        assertEquals(keys.get(keys.size() - 1), "Total");
    }
}

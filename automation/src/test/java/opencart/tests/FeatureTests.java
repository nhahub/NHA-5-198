package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.config.Config;
import opencart.pages.AdminPage;
import opencart.pages.FormPage;
import opencart.utils.Db;
import opencart.utils.MailCatcher;
import opencart.utils.TestData;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.testng.Assert.assertTrue;

/**
 * Features added in Cycle_1 extension (Req_016 - Req_027): wish list, comparison, currency, Contact Us,
 * returns, newsletter, gift certificates, brands/specials, admin categories and information pages,
 * affiliate program and account history pages. A method that walks through a flow checks each
 * workbook test case on its own with verify(...), so every TC_ID gets its own result.
 */
public class FeatureTests extends BaseTest {

    private static final int IPHONE = 40;
    private static final String EURO = "€";
    private static final String POUND = "£";

    private void product(FormPage f, int id) {
        f.openStore("product/product", "", "product_id=" + id);
    }

    // ---------------- Wish list (Req_016) ----------------

    @TC({"TC_328"})
    @Test(groups = "regression", description = "Guest adds a product to the wish list")
    public void wishlistGuest() {
        FormPage f = new FormPage(driver);
        product(f, IPHONE);
        String msg = f.clickAndReadAlert("#content button[formaction*='wishlist.add']");
        verify("TC_328", msg.contains("You must login or create an account to save iPhone to your wish list!"), "Alert: '" + msg + "'");
        assertVerified();
    }

    @TC({"TC_329", "TC_330", "TC_331", "TC_332", "TC_333", "TC_334"})
    @Test(groups = "regression", description = "Wish list: add, no duplicate, list, add to cart, remove")
    public void wishlistFlow() {
        Customer c = registerCustomer("wish");
        FormPage f = new FormPage(driver);
        product(f, IPHONE);
        String a1 = f.clickAndReadAlert("#content button[formaction*='wishlist.add']");
        verify("TC_329", a1.contains("Success: You have added iPhone to your wish list!"), "Alert: '" + a1 + "'");

        product(f, IPHONE);
        f.clickAndReadAlert("#content button[formaction*='wishlist.add']");
        String header = f.textOf("#wishlist-total");
        long rows = Db.number("SELECT COUNT(*) FROM {p}customer_wishlist w JOIN {p}customer c ON c.customer_id = w.customer_id WHERE c.email = ?", c.email);
        verify("TC_330", header.contains("(1)") && rows == 1, "Added twice -> header '" + header + "', rows in oc_customer_wishlist: " + rows);
        verify("TC_334", rows == 1 && Db.number("SELECT COUNT(*) FROM {p}customer_wishlist w JOIN {p}customer c ON c.customer_id = w.customer_id "
                + "WHERE c.email = ? AND w.product_id = ?", c.email, IPHONE) == 1, "oc_customer_wishlist rows for the customer: " + rows + " (product_id 40)");

        f.openStore("account/wishlist", c.token);
        waitFor(f, "#wishlist tbody tr", 10);
        String row = f.textOf("#wishlist tbody tr");
        verify("TC_331", row.contains("iPhone") && row.contains("product 11") && row.contains("In Stock") && row.contains("$123.20"),
                "Wish list row: " + row.replace("\n", " "));

        String cart = f.clickAndReadAlert("#wishlist tbody button[formaction*='cart.add']");
        verify("TC_332", cart.contains("Success: You have added iPhone to your shopping cart!"), "Add to Cart from the wish list -> '" + cart + "'");

        String removed = f.clickAndReadAlert("#wishlist tbody a[href*='wishlist.remove'], #wishlist tbody button[formaction*='wishlist.remove']");
        sleep(1500);
        String after = f.textOf("#wishlist");
        verify("TC_333", removed.contains("Success: You have removed an item from your wishlist") && after.contains("Your wish list is empty."),
                "Remove -> '" + removed + "'; list now: '" + after + "'");
        assertVerified();
    }

    private static void waitFor(FormPage f, String css, int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end && !f.has(css)) sleep(300);
    }

    // ---------------- Product comparison (Req_017) ----------------

    @TC({"TC_335", "TC_337", "TC_338"})
    @Test(groups = "regression", description = "Compare: add, list, maximum 4 products")
    public void compareFlow() {
        FormPage f = new FormPage(driver);
        product(f, IPHONE);
        String a = f.clickAndReadAlert("#content button[formaction*='compare.add']");
        verify("TC_335", a.contains("Success: You have added iPhone to your product comparison!"), "Alert: '" + a + "'");

        product(f, 43);
        f.clickAndReadAlert("#content button[formaction*='compare.add']");
        f.openStore("product/compare", "");
        List<String> two = comparedIds(f);
        verify("TC_337", two.contains("40") && two.contains("43"), "Comparison page lists product ids " + two + " (iPhone 40, MacBook 43)");

        for (int id : new int[]{42, 49, 47}) {
            product(f, id);
            f.clickAndReadAlert("#content button[formaction*='compare.add']");
        }
        f.openStore("product/compare", "");
        List<String> ids = comparedIds(f);
        verify("TC_338", ids.size() == 4 && !ids.contains("40"), "After adding 5 products the comparison shows ids " + ids + " (iPhone 40 dropped)");
        assertVerified();
    }

    /** Product ids in the comparison, read from the Remove links (…&remove=ID). */
    private static List<String> comparedIds(FormPage f) {
        List<String> ids = new ArrayList<>();
        Object hrefs = f.runJs("return [...document.querySelectorAll(\"#content a[href*='remove=']\")].map(a => a.href).join(' ');");
        Matcher m = Pattern.compile("remove=(\\d+)").matcher(String.valueOf(hrefs));
        while (m.find()) if (!ids.contains(m.group(1))) ids.add(m.group(1));
        return ids;
    }

    @TC({"TC_336"})
    @Test(groups = "regression", description = "Compare from a category list")
    public void compareFromList() {
        FormPage f = new FormPage(driver);
        f.openStore("product/category", "", "path=24");
        String a = f.clickAndReadAlert(".product-thumb button[formaction*='compare.add']");
        verify("TC_336", a.contains("to your product comparison!"), "Compare icon on Phones & PDAs -> '" + a + "'");
        assertVerified();
    }

    @TC({"TC_339", "TC_340"})
    @Test(groups = "regression", description = "Empty comparison and removing the last product")
    public void compareRemove() {
        FormPage f = new FormPage(driver);
        f.openStore("product/compare", "");
        String empty = f.contentText();
        verify("TC_340", empty.contains("You have not chosen any products to compare."), "Empty comparison page: '" + empty.replace("\n", " ") + "'");

        product(f, IPHONE);
        f.clickAndReadAlert("#content button[formaction*='compare.add']");
        f.openStore("product/compare", "");
        f.clickCssAndWait("#content a[href*='remove=']");
        String after = f.contentText();
        verify("TC_339", after.contains("You have not chosen any products to compare."), "After Remove: '" + after.replace("\n", " ") + "'");
        assertVerified();
    }

    // ---------------- Currency (Req_018) ----------------

    private static String price(FormPage f) {
        String p = f.textOf("#content .price-new");
        return p.isEmpty() ? f.textOf("#content ul.list-unstyled h2") : p;
    }

    private static void currency(FormPage f, String code) {
        f.clickCss("#form-currency a.dropdown-toggle");
        f.clickCssAndWait("#form-currency a[href='" + code + "']");
    }

    @TC({"TC_341", "TC_342", "TC_343", "TC_344"})
    @Test(groups = "regression", description = "Currency: Euro, Pound, kept on other pages, back to Dollar")
    public void currencyFlow() {
        FormPage f = new FormPage(driver);
        product(f, IPHONE);
        String usd = price(f);
        currency(f, "EUR");
        String eur = price(f);
        verify("TC_341", eur.contains("96.66") && eur.contains(EURO), "iPhone " + usd + " -> Euro: " + eur);

        f.openStore("product/category", "", "path=24");
        String list = f.textOf(".product-thumb .price");
        verify("TC_343", list.contains(EURO) && !list.contains("$"), "Phones & PDAs list in Euro: " + list.replace("\n", " "));

        product(f, IPHONE);
        currency(f, "GBP");
        String gbp = price(f);
        verify("TC_342", gbp.contains("75.46") && gbp.contains(POUND), "Pound Sterling: " + gbp);

        currency(f, "USD");
        String back = price(f);
        verify("TC_344", back.contains("$123.20"), "Back to US Dollar: " + back);
        assertVerified();
    }

    // ---------------- Contact Us (Req_019) ----------------

    @TC({"TC_345", "TC_346"})
    @Test(groups = "regression", description = "Contact Us: valid enquiry and e-mail to the store")
    public void contactUs() {
        FormPage f = new FormPage(driver);
        String name = "QA Enquiry " + TestData.rand(5);
        String enquiry = "Do you deliver to Alexandria? Reference " + TestData.rand(6);
        f.openStore("information/contact", "");
        f.fill("input-name", name);
        f.fill("input-email", "john.contact@testmail.com");
        f.fill("input-enquiry", enquiry);
        FormPage.Response r = f.submit("form-contact", false);
        String page = f.contentText();
        verify("TC_345", r.url.contains("contact.success") && page.contains("Your enquiry has been successfully sent to the store owner!"),
                r.summary() + "; page: '" + page.replace("\n", " ") + "'");

        String storeMail = Db.text("SELECT value FROM {p}setting WHERE `key` = 'config_email' AND store_id = 0");
        MailCatcher.Mail mail = MailCatcher.waitForMail(storeMail, "Enquiry " + name, 20);
        verify("TC_346", mail != null && mail.body.contains(enquiry),
                mail == null ? "No e-mail to " + storeMail + " with subject 'Enquiry " + name + "'"
                             : "E-mail to " + storeMail + ": '" + mail.subject + "', contains the enquiry: " + mail.body.contains(enquiry));
        assertVerified();
    }

    // ---------------- Product returns (Req_020) ----------------

    private void fillReturn(FormPage f, String email, boolean guest) {
        if (guest) {
            f.fill("input-firstname", "John");
            f.fill("input-lastname", "Smith");
            f.fill("input-email", email);
        }
        f.fill("input-telephone", "01012345678");
        f.fill("input-order-id", "1");
        f.jsFill("input-date-ordered", "2026-12-01");
        f.fill("input-product", "iPhone");
        f.fill("input-model", "product 11");
        f.check("input-return-reason-1", true);
    }

    @TC({"TC_347", "TC_348", "TC_349"})
    @Test(groups = "regression", description = "Returns: guest request, stored, listed for a logged-in customer")
    public void returnsFlow() {
        FormPage f = new FormPage(driver);
        String email = TestData.uniqueEmail("ret");
        f.openStore("account/returns.add", "");
        fillReturn(f, email, true);
        FormPage.Response r = f.submit("form-return", false);
        String page = f.contentText();
        verify("TC_347", page.contains("Thank you for submitting your return request."), r.summary() + "; page: '" + page.replace("\n", " ") + "'");

        long stored = Db.number("SELECT COUNT(*) FROM {p}return WHERE email = ? AND product = 'iPhone'", email);
        verify("TC_348", stored == 1, "oc_return rows for " + email + ": " + stored);

        Customer c = registerCustomer("retc");
        f.openStore("account/returns.add", c.token);
        fillReturn(f, c.email, false);
        f.submit("form-return", false);
        long id = Db.number("SELECT return_id FROM {p}return WHERE email = ? ORDER BY return_id DESC LIMIT 1", c.email);
        f.openStore("account/returns", c.token);
        String list = f.contentText();
        verify("TC_349", id > 0 && list.contains("#" + id), "Return #" + id + " in 'Product Returns': " + list.replace("\n", " "));
        assertVerified();
    }

    // ---------------- Newsletter (Req_021) ----------------

    @TC({"TC_350", "TC_351"})
    @Test(groups = "regression", description = "Newsletter subscribe and unsubscribe")
    public void newsletter() {
        Customer c = registerCustomer("news");
        FormPage f = new FormPage(driver);
        f.openStore("account/newsletter", c.token);
        f.check("input-newsletter", true);
        FormPage.Response r1 = f.submit("form-newsletter", false);
        sleep(1000);
        long on = Db.number("SELECT newsletter FROM {p}customer WHERE email = ?", c.email);
        verify("TC_350", on == 1, "Subscribe -> " + r1.summary() + "; oc_customer.newsletter = " + on);

        f.openStore("account/newsletter", c.token);
        f.check("input-newsletter", false);
        FormPage.Response r2 = f.submit("form-newsletter", false);
        sleep(1000);
        long off = Db.number("SELECT newsletter FROM {p}customer WHERE email = ?", c.email);
        verify("TC_351", off == 0, "Unsubscribe -> " + r2.summary() + "; oc_customer.newsletter = " + off);
        assertVerified();
    }

    // ---------------- Gift certificates (Req_022) ----------------

    @TC({"TC_352", "TC_353"})
    @Test(groups = "regression", description = "Buy a gift certificate; it is added to the cart")
    public void giftCertificate() {
        FormPage f = new FormPage(driver);
        f.openStore("checkout/voucher", "");
        f.fill("input-to-name", "Sara Ali");
        f.fill("input-to-email", "sara.gift@testmail.com");
        f.fill("input-from-name", "John Smith");
        f.fill("input-from-email", "john.gift@testmail.com");
        f.check("input-theme-7", true);
        f.fill("input-amount", "50");
        f.checkAgree("form-voucher", true);
        FormPage.Response r = f.submit("form-voucher", false);
        String page = f.contentText();
        verify("TC_352", page.contains("Thank you for purchasing a gift certificate!"), r.summary() + "; page: '" + page.replace("\n", " ") + "'");

        f.openStore("checkout/cart", "");
        String cart = f.contentText();
        verify("TC_353", cart.contains("$50.00 Gift Certificate for Sara Ali"), "Cart: " + cart.replace("\n", " "));
        assertVerified();
    }

    // ---------------- Brands and specials (Req_023) ----------------

    @TC({"TC_354", "TC_355", "TC_356", "TC_357", "TC_358"})
    @Test(groups = "regression", description = "Brands index, brand page, brand link, specials")
    public void brandsAndSpecials() {
        FormPage f = new FormPage(driver);
        f.openStore("product/manufacturer", "");
        String index = f.contentText();
        boolean all = true;
        for (String b : new String[]{"Apple", "Canon", "Hewlett-Packard", "HTC", "Palm", "Sony"}) all &= index.contains(b);
        verify("TC_354", all, "Brand index: " + index.replace("\n", " "));

        f.openStore("product/manufacturer.info", "", "manufacturer_id=8", "limit=100");
        int shown = f.count(".product-thumb");
        long inDb = Db.number("SELECT COUNT(*) FROM {p}product p JOIN {p}product_to_store s ON s.product_id = p.product_id AND s.store_id = 0 "
                + "WHERE p.manufacturer_id = 8 AND p.status = 1 AND p.date_available <= NOW()");
        verify("TC_355", shown > 0 && shown == inDb, "Apple page shows " + shown + " products; enabled Apple products in the database: " + inDb);

        product(f, IPHONE);
        f.clickCssAndWait("#content a[href*='manufacturer.info']");
        verify("TC_356", f.url().contains("manufacturer_id=8") && driver.getTitle().contains("Apple"), "Brand link -> " + driver.getTitle() + " (" + f.route() + ")");

        f.openStore("product/special", "");
        int specials = f.count(".product-thumb");
        int withOld = f.count(".product-thumb .price-old");
        verify("TC_357", specials > 0 && withOld == specials, "Special Offers: " + specials + " products, " + withOld + " with an old price");

        product(f, 42);
        String now = f.textOf("#content .price-new");
        String old = f.textOf("#content .price-old");
        verify("TC_358", now.contains("110.00") && old.contains("122.00"), "Apple Cinema 30\": new " + now + ", old " + old);
        assertVerified();
    }

    // ---------------- Admin categories (Req_024) ----------------

    @TC({"TC_359", "TC_360", "TC_361", "TC_362"})
    @Test(groups = "regression", description = "Admin category: create, edit, disable, delete")
    public void adminCategoryLifecycle() {
        AdminPage a = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        FormPage f = new FormPage(driver);
        WebDriver shopDriver = secondDriver();
        FormPage shop = new FormPage(shopDriver);
        String name = "AAA QA Cat " + TestData.rand(4);

        a.go("catalog/category.form");
        f.jsFill("input-name-1", name);
        f.jsFill("input-meta-title-1", name);
        f.jsFill("input-keyword-0-1", "qa-cat-" + TestData.rand(6).toLowerCase());
        f.check("input-top", true);
        FormPage.Response r = f.submit("form-category", true);
        long id = Db.number("SELECT category_id FROM {p}category_description WHERE name = ?", name);
        shop.openStore("common/home", "");
        String menu = shop.textOf("#menu");
        verify("TC_359", r.alert.contains("Success: You have modified categories!") && id > 0 && menu.contains(name),
                "Save -> " + r.summary() + "; category_id " + id + "; in the top menu: " + menu.contains(name));

        a.go("catalog/category.form", "category_id=" + id);
        f.jsFill("input-name-1", name + " X");
        FormPage.Response r2 = f.submit("form-category", true);
        shop.openStore("product/category", "", "path=" + id);
        String page = shop.contentText();
        verify("TC_360", page.contains(name + " X"), "Edit -> " + r2.summary() + "; storefront: '" + firstLine(page) + "'");

        a.go("catalog/category.form", "category_id=" + id);
        f.check("input-status", false);
        FormPage.Response r3 = f.submit("form-category", true);
        shop.openStore("product/category", "", "path=" + id);
        String hidden = shop.contentText();
        verify("TC_361", hidden.contains("cannot be found") || hidden.contains("Category not found"),
                "Disable -> " + r3.summary() + "; storefront: '" + firstLine(hidden) + "'");

        a.go("catalog/category");
        String del = a.deleteSelected("form-category", id);
        long left = Db.number("SELECT COUNT(*) FROM {p}category WHERE category_id = ?", id);
        verify("TC_362", del.contains("Success: You have modified categories!") && left == 0, "Delete -> '" + del + "'; rows left in oc_category: " + left);
        assertVerified();
    }

    // ---------------- Admin information pages (Req_025) ----------------

    @TC({"TC_363", "TC_364", "TC_365"})
    @Test(groups = "regression", description = "Admin information page: create, disable, delete")
    public void adminInformationLifecycle() {
        AdminPage a = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        FormPage f = new FormPage(driver);
        FormPage shop = new FormPage(secondDriver());
        String title = "QA Page " + TestData.rand(4);

        a.go("catalog/information.form");
        f.jsFill("input-title-1", title);
        f.jsFill("input-meta-title-1", title);
        f.jsFill("input-keyword-0-1", "qa-page-" + TestData.rand(6).toLowerCase());
        FormPage.Response r = f.submit("form-information", true);
        long id = Db.number("SELECT information_id FROM {p}information_description WHERE title = ?", title);
        shop.openStore("information/information", "", "information_id=" + id);
        String page = shop.contentText();
        verify("TC_363", r.alert.contains("Success: You have modified information!") && page.contains(title),
                "Save -> " + r.summary() + "; storefront: '" + firstLine(page) + "'");

        a.go("catalog/information.form", "information_id=" + id);
        f.check("input-status", false);
        FormPage.Response r2 = f.submit("form-information", true);
        shop.openStore("information/information", "", "information_id=" + id);
        String hidden = shop.contentText();
        verify("TC_364", hidden.contains("cannot be found") || hidden.contains("Not Found"), "Disable -> " + r2.summary() + "; storefront: '" + firstLine(hidden) + "'");

        a.go("catalog/information");
        String del = a.deleteSelected("form-information", id);
        long left = Db.number("SELECT COUNT(*) FROM {p}information WHERE information_id = ?", id);
        verify("TC_365", del.contains("Success: You have modified information!") && left == 0, "Delete -> '" + del + "'; rows left: " + left);
        assertVerified();
    }

    private static String firstLine(String s) {
        return s.split("\n")[0];
    }

    // ---------------- Affiliate (Req_026) ----------------

    @TC({"TC_366", "TC_367", "TC_368"})
    @Test(groups = "regression", description = "Affiliate form validation")
    public void affiliateValidation() {
        Customer c = registerCustomer("aff");
        FormPage f = new FormPage(driver);

        f.openStore("account/affiliate", c.token);
        f.check("input-payment-cheque", true);
        f.jsFill("input-cheque", "");
        f.check("input-agree", true);
        FormPage.Response r1 = f.submit("form-affiliate", false);
        verify("TC_366", r1.fieldError("error-cheque").contains("Cheque Payee Name required!"), r1.summary());

        f.openStore("account/affiliate", c.token);
        f.check("input-payment-paypal", true);
        f.jsFill("input-paypal", "john@");
        f.check("input-agree", true);
        FormPage.Response r2 = f.submit("form-affiliate", false);
        verify("TC_367", r2.fieldError("error-paypal").contains("PayPal Email Address does not appear to be valid!"), r2.summary());

        f.openStore("account/affiliate", c.token);
        f.check("input-payment-cheque", true);
        f.jsFill("input-cheque", "John Smith");
        f.check("input-agree", false);
        FormPage.Response r3 = f.submit("form-affiliate", false);
        verify("TC_368", r3.alert.contains("You must agree to the"), r3.summary());
        assertVerified();
    }

    @TC({"TC_369", "TC_370"})
    @Test(groups = "regression", description = "Register as an affiliate; tracking page")
    public void affiliateRegister() {
        Customer c = registerCustomer("affok");
        FormPage f = new FormPage(driver);
        f.openStore("account/affiliate", c.token);
        f.check("input-payment-cheque", true);
        f.jsFill("input-cheque", "John Smith");
        f.check("input-agree", true);
        FormPage.Response r = f.submit("form-affiliate", false);
        sleep(1000);
        String tracking = Db.text("SELECT a.tracking FROM {p}customer_affiliate a JOIN {p}customer c ON c.customer_id = a.customer_id WHERE c.email = ?", c.email);
        long status = Db.number("SELECT a.status FROM {p}customer_affiliate a JOIN {p}customer c ON c.customer_id = a.customer_id WHERE c.email = ?", c.email);
        verify("TC_369", tracking != null && !tracking.isEmpty() && status == 1, r.summary() + "; oc_customer_affiliate status " + status + ", tracking code '" + tracking + "'");

        f.openStore("account/tracking", c.token);
        String page = f.contentText();
        verify("TC_370", page.contains("Affiliate Tracking"), "Tracking page: '" + firstLine(page) + "'");
        assertVerified();
    }

    // ---------------- Account history pages (Req_027) ----------------

    @DataProvider(name = "accountPages")
    public static Object[][] accountPages() {
        return NewCaseData.ACCOUNT_PAGES;
    }

    @TC({})
    @Test(dataProvider = "accountPages", groups = "regression", description = "Account history pages of a new customer (data-driven)")
    public void accountPages(String tc, String route, String text) {
        Customer c = registerCustomer("acc");
        FormPage f = new FormPage(driver);
        f.openStore(route, c.token);
        String page = f.contentText();
        actual(route + " -> " + page.replace("\n", " | "));
        assertTrue(page.contains(text), "the page must show '" + text + "'");
    }
}

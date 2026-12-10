package opencart.pages;

import opencart.config.Config;
import opencart.utils.Db;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** OpenCart 4.0.2.3 administration panel. Every admin URL needs the user_token added after login. */
public class AdminPage extends BasePage {

    private String token = "";

    public AdminPage(WebDriver driver) {
        super(driver);
    }

    public String token() {
        return token;
    }

    // ---------- login ----------
    public void openLogin() {
        driver.get(Config.BASE_URL + "/admin/index.php?route=common/login");
    }

    public AdminPage login(String username, String password, boolean expectSuccess) {
        openLogin();
        type(By.id("input-username"), username);
        type(By.id("input-password"), password);
        clearAlerts();
        click(By.cssSelector("#form-login button[type=submit]"));
        if (expectSuccess) {
            waitForUrl("user_token=");
            Matcher m = Pattern.compile("user_token=(\\w+)").matcher(url());
            token = m.find() ? m.group(1) : "";
        }
        return this;
    }

    public void go(String route, String... params) {
        StringBuilder u = new StringBuilder(Config.BASE_URL + "/admin/index.php?route=" + route + "&user_token=" + token);
        for (String p : params) u.append('&').append(p);
        driver.get(u.toString());
    }

    public String heading() {
        List<WebElement> h = driver.findElements(By.cssSelector("#content h1"));
        return h.isEmpty() ? "" : h.get(0).getText().trim();
    }

    public boolean loginFormShown() {
        return exists(By.id("form-login"));
    }

    public List<String> menuTexts() {
        List<String> out = new ArrayList<>();
        for (WebElement a : driver.findElements(By.cssSelector("#menu > li > a"))) {
            String t = a.getText().trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    /** Clicks Save of the form; returns the alert ("" when only field errors are shown). */
    public String save(String formId) {
        clearAlerts();
        click(By.cssSelector("button[type=submit][form=" + formId + "]:not([formaction*=delete]):not([formaction*=copy])"));
        return alertTextOrEmpty(5);
    }

    /** Ticks rows in a list and clicks the red Delete button (accepts the browser confirm). */
    public String deleteSelected(String formId, long... ids) {
        for (long id : ids) {
            By box = By.cssSelector("input[name='selected[]'][value='" + id + "']");
            showPageWith(box);
            setChecked(box, true);
        }
        clearAlerts();
        click(By.cssSelector("button.btn-danger[form=" + formId + "]"));
        driver.switchTo().alert().accept();
        return alertTextOrEmpty(6);
    }

    /**
     * Admin lists show 10 rows per page. After many test runs the row we need can be on page 2, 3, ...
     * so open the next pages of the same list until the row is there.
     */
    private void showPageWith(By row) {
        if (!driver.findElements(row).isEmpty()) return;
        String base = driver.getCurrentUrl().replaceAll("&page=\\d+", "");
        for (int page = 2; page <= 60; page++) {
            driver.get(base + "&page=" + page);
            if (!driver.findElements(row).isEmpty()) return;
            if (driver.findElements(By.cssSelector("input[name='selected[]']")).isEmpty()) return; // past the last page
        }
    }

    // ---------- products ----------
    public void fillNewProduct(String name, String metaTitle, String model, String price, String quantity,
                               String category, String keyword, boolean enabled) {
        go("catalog/product.form");
        type(By.id("input-name-1"), name);
        type(By.id("input-meta-title-1"), metaTitle);
        click(By.cssSelector("a[href='#tab-data']"));
        type(By.id("input-model"), model);
        if (price != null) type(By.id("input-price"), price);
        if (quantity != null) type(By.id("input-quantity"), quantity);
        setChecked(By.id("input-status"), enabled);
        if (category != null) {
            click(By.cssSelector("a[href='#tab-links']"));
            type(By.id("input-category"), category);
            click(By.xpath("//ul[contains(@class,'dropdown-menu')]//a[normalize-space()='" + category + "']"));
            pause(500);
        }
        if (keyword != null) {
            click(By.cssSelector("a[href='#tab-seo']"));
            type(By.id("input-keyword-0-1"), keyword);
        }
    }

    public String editProduct(long productId, String price, String quantity, Boolean enabled) {
        go("catalog/product.form", "product_id=" + productId);
        click(By.cssSelector("a[href='#tab-data']"));
        if (price != null) type(By.id("input-price"), price);
        if (quantity != null) type(By.id("input-quantity"), quantity);
        if (enabled != null) setChecked(By.id("input-status"), enabled);
        return save("form-product");
    }

    public long productIdByModel(String model) {
        return Db.number("SELECT product_id FROM {p}product WHERE model=?", model);
    }

    // ---------- coupons ----------
    public void fillCoupon(String name, String code, String type, String discount, String dateStart, String dateEnd,
                           String usesTotal, String usesCustomer, boolean enabled) {
        go("marketing/coupon.form");
        type(By.id("input-name"), name);
        type(By.id("input-code"), code);
        new Select(visible(By.id("input-type"))).selectByVisibleText(type);
        type(By.id("input-discount"), discount);
        if (dateStart != null) type(By.id("input-date-start"), dateStart);
        if (dateEnd != null) type(By.id("input-date-end"), dateEnd);
        type(By.id("input-uses-total"), usesTotal);
        type(By.id("input-uses-customer"), usesCustomer);
        setChecked(By.id("input-status"), enabled);
    }

    /** The coupon list has pages of 10: collect the codes of every page. */
    public List<String> couponCodesInList() {
        List<String> codes = new ArrayList<>();
        for (int page = 1; page <= 10; page++) {
            go("marketing/coupon", "page=" + page);
            List<WebElement> col = driver.findElements(By.cssSelector("#coupon tbody tr td:nth-child(3)"));
            if (col.isEmpty()) break;
            for (WebElement c : col) codes.add(c.getText().trim());
        }
        return codes;
    }

    // ---------- orders ----------
    public List<Long> orderListIds() {
        List<Long> ids = new ArrayList<>();
        for (WebElement td : driver.findElements(By.cssSelector("#order tbody tr td:nth-child(2)"))) {
            String t = td.getText().trim();
            if (t.matches("\\d+")) ids.add(Long.valueOf(t));
        }
        return ids;
    }

    public void filterOrdersByCustomer(String name) {
        go("sale/order");
        type(By.id("input-customer"), name);
        click(By.id("button-filter"));
        pause(1800);
    }

    public String addOrderHistory(long orderId, String statusLabel, String comment, boolean notify) {
        go("sale/order.info", "order_id=" + orderId);
        click(By.cssSelector("a[href='#tab-history']"));
        new Select(visible(By.cssSelector("#form-history #input-order-status"))).selectByVisibleText(statusLabel);
        setChecked(By.id("input-notify"), notify);
        type(By.id("input-history"), comment);
        clearAlerts();
        click(By.id("button-history"));
        return alertText(15);
    }

    // ---------- customers ----------
    public void openCustomer(long customerId) {
        go("customer/customer.form", "customer_id=" + customerId);
    }

    public String setCustomerStatus(long customerId, boolean enabled) {
        openCustomer(customerId);
        setChecked(By.id("input-status"), enabled);
        return save("form-customer");
    }

    // ---------- users and groups ----------
    public String createUserGroup(String name, List<String> access, List<String> modify) {
        go("user/user_permission.form");
        type(By.id("input-name"), name);
        for (String r : access) setChecked(By.cssSelector("input[name='permission[access][]'][value='" + r + "']"), true);
        for (String r : modify) setChecked(By.cssSelector("input[name='permission[modify][]'][value='" + r + "']"), true);
        return save("form-user-group");
    }

    public String createUser(String username, String groupName, String password, String email) {
        go("user/user.form");
        type(By.id("input-username"), username);
        new Select(visible(By.id("input-user-group"))).selectByVisibleText(groupName);
        type(By.id("input-firstname"), "Staff");
        type(By.id("input-lastname"), "Member");
        type(By.id("input-email"), email);
        type(By.id("input-password"), password);
        type(By.id("input-confirm"), password);
        setChecked(By.id("input-status"), true);
        return save("form-user");
    }

    public String pageSource() {
        return driver.getPageSource();
    }

    public void click(String css) {
        click(By.cssSelector(css));
    }

    public void typeInto(String id, String value) {
        type(By.id(id), value);
    }

    public String value(String id) {
        return driver.findElement(By.id(id)).getAttribute("value");
    }
}

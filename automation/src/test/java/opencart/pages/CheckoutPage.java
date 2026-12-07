package opencart.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * checkout/checkout (one-page checkout of OpenCart 4.0.2.3).
 * Default store settings ask only for the SHIPPING address (no payment address step).
 */
public class CheckoutPage extends BasePage {

    private static final By MODAL_SHIPPING = By.cssSelector(".modal.show #form-shipping-method");
    private static final By MODAL_PAYMENT = By.cssSelector(".modal.show #form-payment-method");

    public CheckoutPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openRoute("checkout/checkout");
    }

    // ---------- step 1: guest details + address ----------
    public void chooseGuest() {
        js("document.getElementById('input-guest').click();");
        pause(400);
    }

    public void fillGuest(String email) {
        chooseGuest();
        type(By.id("input-firstname"), "Sara");
        type(By.id("input-lastname"), "Ali");
        type(By.id("input-email"), email);
        if (isDisplayed(By.id("input-telephone"))) type(By.id("input-telephone"), "01098765432");
        type(By.id("input-shipping-address-1"), "12 Test Street");
        type(By.id("input-shipping-city"), "Alexandria");
        type(By.id("input-shipping-postcode"), "21500");
        selectByText(By.id("input-shipping-country"), "Egypt");
        selectWhenLoaded(By.id("input-shipping-zone"), "Al Iskandariyah");
    }

    public void submitGuest() {
        clearAlerts();
        click(By.id("button-register"));
        pause(1500);
    }

    // ---------- registered customer: saved address ----------
    public boolean existingAddressTicked() {
        return driver.findElement(By.id("input-shipping-existing")).isSelected();
    }

    public String selectedSavedAddress() {
        return retry(() -> new Select(driver.findElement(By.id("input-shipping-address"))).getFirstSelectedOption().getText().trim());
    }

    public List<String> savedAddressOptions() {
        return retry(() -> {
            List<String> out = new ArrayList<>();
            for (WebElement o : driver.findElements(By.cssSelector("#input-shipping-address option"))) out.add(o.getText().trim());
            return out;
        });
    }

    public void chooseFirstSavedAddress() {
        if (!existingAddressTicked()) js("document.getElementById('input-shipping-existing').click();");
        new Select(visible(By.id("input-shipping-address"))).selectByIndex(1);
        pause(1500);
    }

    // ---------- step 2 and 3: methods ----------
    public boolean chooseShipping(boolean select) {
        clearAlerts();
        click(By.id("button-shipping-methods"));
        pause(1500);
        if (!exists(MODAL_SHIPPING)) return false;
        if (select) js("document.querySelector('.modal.show input[name=shipping_method]').checked = true;");
        click(By.id("button-shipping-method"));
        pause(1500);
        return true;
    }

    public boolean choosePayment(boolean select) {
        clearAlerts();
        click(By.id("button-payment-methods"));
        pause(1500);
        if (!exists(MODAL_PAYMENT)) return false;
        if (select) js("document.querySelector('.modal.show input[name=payment_method]').checked = true;");
        click(By.id("button-payment-method"));
        pause(1500);
        return true;
    }

    /** Red messages inside the open modal or in #alert. */
    public List<String> methodErrors() {
        return retry(() -> {
            List<String> out = new ArrayList<>();
            for (WebElement e : driver.findElements(By.cssSelector(".modal.show .invalid-feedback.d-block, #alert .alert-danger"))) {
                String t = e.getText().trim();
                if (!t.isEmpty()) out.add(t);
            }
            return out;
        });
    }

    public String shippingMethodValue() {
        return driver.findElement(By.id("input-shipping-method")).getAttribute("value");
    }

    public void agreeTerms(boolean agree) {
        setChecked(By.id("input-checkout-agree"), agree);
        pause(1500);
    }

    // ---------- step 4: confirm ----------
    public static final class Line {
        public final String name;
        public final int quantity;
        public final Double total;

        Line(String name, int quantity, Double total) {
            this.name = name;
            this.quantity = quantity;
            this.total = total;
        }

        @Override
        public String toString() {
            return quantity + " x " + name + " = " + total;
        }
    }

    public List<Line> summaryRows() {
        return retry(this::readSummaryRows);
    }

    private List<Line> readSummaryRows() {
        List<Line> out = new ArrayList<>();
        for (WebElement tr : driver.findElements(By.cssSelector("#checkout-confirm tbody tr"))) {
            List<WebElement> td = tr.findElements(By.tagName("td"));
            if (td.isEmpty()) continue;
            String first = td.get(0).getText().trim();
            Matcher m = Pattern.compile("^(\\d+)\\s*x").matcher(first);
            if (!m.find()) continue;
            List<WebElement> link = td.get(0).findElements(By.tagName("a"));
            out.add(new Line(link.isEmpty() ? first : link.get(0).getText().trim(),
                    Integer.parseInt(m.group(1)), money(td.get(td.size() - 1).getText())));
        }
        return out;
    }

    public Map<String, Double> summaryTotals() {
        return retry(this::readSummaryTotals);
    }

    private Map<String, Double> readSummaryTotals() {
        Map<String, Double> out = new LinkedHashMap<>();
        for (WebElement tr : driver.findElements(By.cssSelector("#checkout-confirm tfoot tr"))) {
            List<WebElement> td = tr.findElements(By.tagName("td"));
            if (td.size() < 2) continue;
            out.put(td.get(0).getText().trim().replaceAll(":$", ""), money(td.get(1).getText()));
        }
        return out;
    }

    public boolean confirmButtonActive() {
        return exists(By.id("button-confirm"));
    }

    public boolean confirmButtonDisabled() {
        return exists(By.cssSelector("#checkout-payment button[disabled]"));
    }

    public String confirmAreaText() {
        return retry(() -> driver.findElement(By.id("checkout-confirm")).getText());
    }

    /** Clicks Confirm Order and returns the heading of the success page. */
    public String confirmOrder() {
        click(By.id("button-confirm"));
        waitForUrl("route=checkout/success");
        return text(By.cssSelector("#content h1"));
    }
}

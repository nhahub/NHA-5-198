package opencart.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** checkout/cart */
public class CartPage extends BasePage {

    public CartPage(WebDriver driver) {
        super(driver);
    }

    public static final class Row {
        public final String name;
        public final String text;
        public final Integer quantity;
        public final Double unit;
        public final Double total;

        Row(String name, String text, Integer quantity, Double unit, Double total) {
            this.name = name;
            this.text = text;
            this.quantity = quantity;
            this.unit = unit;
            this.total = total;
        }
    }

    public void open() {
        openRoute("checkout/cart");
    }

    public List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (WebElement tr : driver.findElements(By.cssSelector("#shopping-cart tbody tr"))) {
            List<WebElement> td = tr.findElements(By.tagName("td"));
            if (td.size() < 6) continue;
            List<WebElement> qty = tr.findElements(By.cssSelector("input[name=quantity]"));
            List<WebElement> link = td.get(1).findElements(By.tagName("a"));
            out.add(new Row(
                    link.isEmpty() ? td.get(1).getText().trim() : link.get(0).getText().trim(),
                    td.get(1).getText().trim(),
                    qty.isEmpty() ? null : Integer.valueOf(qty.get(0).getAttribute("value")),
                    money(td.get(4).getText()),
                    money(td.get(5).getText())));
        }
        return out;
    }

    public List<String> names() {
        List<String> n = new ArrayList<>();
        for (Row r : rows()) n.add(r.name);
        return n;
    }

    /** Totals table: "Sub-Total" -> 101.0, "Coupon (SAVE10)" -> -10.1, "Total" -> 111.08 ... */
    public Map<String, Double> totals() {
        Map<String, Double> out = new LinkedHashMap<>();
        for (WebElement tr : driver.findElements(By.cssSelector("#shopping-cart tfoot tr"))) {
            List<WebElement> td = tr.findElements(By.tagName("td"));
            if (td.size() < 2) continue;
            out.put(td.get(0).getText().trim().replaceAll(":$", ""), money(td.get(1).getText()));
        }
        return out;
    }

    public Double total(String title) {
        return totals().get(title);
    }

    public void updateQuantity(int rowIndex, int qty) {
        WebElement tr = driver.findElements(By.cssSelector("#shopping-cart tbody tr")).get(rowIndex);
        WebElement input = tr.findElement(By.cssSelector("input[name=quantity]"));
        input.clear();
        input.sendKeys(String.valueOf(qty));
        clearAlerts();
        tr.findElement(By.cssSelector("button.btn-primary")).click();
        pause(1800);
    }

    public void remove(int rowIndex) {
        clearAlerts();
        driver.findElements(By.cssSelector("#shopping-cart tbody tr")).get(rowIndex)
                .findElement(By.cssSelector("button.btn-danger")).click();
        pause(1800);
    }

    public String applyCoupon(String code) {
        if (!isDisplayed(By.id("input-coupon"))) click(By.cssSelector("button[data-bs-target='#collapse-coupon']"));
        type(By.id("input-coupon"), code);
        clearAlerts();
        click(By.cssSelector("#form-coupon button[type=submit]"));
        String msg = alertText();
        pause(1500);   // the cart list reloads by AJAX
        return msg;
    }

    public boolean hasCheckoutButton() {
        return exists(By.xpath("//div[@id='content']//a[normalize-space()='Checkout']"));
    }

    public void clickCheckout() {
        click(By.xpath("//div[@id='content']//a[normalize-space()='Checkout']"));
        pause(1500);
    }
}

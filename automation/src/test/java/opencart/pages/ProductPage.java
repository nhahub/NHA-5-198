package opencart.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/** product/product */
public class ProductPage extends BasePage {

    public ProductPage(WebDriver driver) {
        super(driver);
    }

    public void open(int productId) {
        openRoute("product/product", "product_id=" + productId);
    }

    public String name() {
        return text(By.cssSelector("#content h1"));
    }

    public void setQuantity(String qty) {
        type(By.id("input-quantity"), qty);
    }

    public void addToCart() {
        clearAlerts();
        click(By.id("button-cart"));
    }

    /** Adds the product and returns the alert text ("" when no alert appears). */
    public String addToCartAndRead() {
        addToCart();
        return alertTextOrEmpty(6);
    }

    public List<String> optionErrors() {
        pause(800);
        return visibleFieldErrors();
    }

    public int optionCount() {
        return driver.findElements(By.cssSelector("#product [id^=input-option-]")).size();
    }

    // ---------- Apple Cinema 30" options ----------
    public void fillCinemaOptions(String uploadFilePath) {
        setChecked(By.id("input-option-value-6"), true);   // Radio
        setChecked(By.id("input-option-value-8"), true);   // Checkbox
        type(By.id("input-option-208"), "QA text");         // Text
        new org.openqa.selenium.support.ui.Select(visible(By.id("input-option-217"))).selectByIndex(1);  // Select
        type(By.id("input-option-209"), "QA textarea");     // Textarea
        // File: OpenCart opens a hidden file input when the Upload button is clicked
        js("document.getElementById('button-upload-222').click();");
        pause(500);
        driver.findElement(By.cssSelector("#form-upload input[type=file]")).sendKeys(uploadFilePath);
        acceptBrowserAlert(10);   // the upload answers with a browser alert: "Your file was successfully uploaded!"
        pause(500);
    }

    // ---------- reviews ----------
    public void writeReview(String name, String text, Integer rating) {
        click(By.cssSelector("a[href='#tab-review']"));
        if (name != null) type(By.id("input-name"), name);
        type(By.id("input-text"), text);
        if (rating != null) setChecked(By.cssSelector("#form-review input[name=rating][value='" + rating + "']"), true);
        clearAlerts();
        click(By.id("button-review"));
        pause(2000);
    }
}

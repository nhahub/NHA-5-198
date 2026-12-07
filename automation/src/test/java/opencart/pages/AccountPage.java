package opencart.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** My Account pages: edit details, password, address book, order history. All need the customer_token. */
public class AccountPage extends BasePage {

    public AccountPage(WebDriver driver) {
        super(driver);
    }

    public void open(String route, String token, String... params) {
        String[] all = new String[params.length + 1];
        all[0] = "customer_token=" + token;
        System.arraycopy(params, 0, all, 1, params.length);
        openRoute(route, all);
    }

    // ---------- personal details ----------
    public void editDetails(String token, String field, String value) {
        open("account/edit", token);
        type(By.id("input-" + field), value);
        clearAlerts();
        click(By.cssSelector("#form-customer button[type=submit]"));
    }

    public String inputValue(String id) {
        return driver.findElement(By.id(id)).getAttribute("value");
    }

    // ---------- password ----------
    public void changePassword(String token, String password, String confirm) {
        open("account/password", token);
        type(By.id("input-password"), password);
        type(By.id("input-confirm"), confirm);
        clearAlerts();
        click(By.cssSelector("#form-password button[type=submit]"));
    }

    // ---------- address book ----------
    public void addAddress(String token, String address1, String city, String postcode, String zone, boolean isDefault) {
        open("account/address.form", token);
        fillAddress(address1, city, postcode, zone, isDefault);
    }

    public void editAddress(String token, long addressId, String address1, String city, String postcode, String zone, boolean isDefault) {
        open("account/address.form", token, "address_id=" + addressId);
        fillAddress(address1, city, postcode, zone, isDefault);
    }

    private void fillAddress(String address1, String city, String postcode, String zone, boolean isDefault) {
        type(By.id("input-firstname"), "John");
        type(By.id("input-lastname"), "Smith");
        type(By.id("input-address-1"), address1);
        type(By.id("input-city"), city);
        type(By.id("input-postcode"), postcode);
        selectByText(By.id("input-country"), "Egypt");
        selectWhenLoaded(By.id("input-zone"), zone);
        setChecked(By.id(isDefault ? "input-default-yes" : "input-default-no"), true);
        clearAlerts();
        click(By.cssSelector("#form-address button[type=submit]"));
    }

    /** Adds an address and waits for the success message. */
    public String addAddressOk(String token, String address1, boolean isDefault) {
        addAddress(token, address1, "Alexandria", "21500", "Al Iskandariyah", isDefault);
        return alertText();
    }

    public String addressBookText(String token) {
        open("account/address", token);
        return driver.findElement(By.id("address")).getText();
    }

    /** Clicks the red Delete button on the address-book row that contains the text. */
    public void deleteAddressRow(String rowText) {
        clearAlerts();
        WebElement row = driver.findElement(By.xpath("//div[@id='address']//tr[contains(., '" + rowText + "')]"));
        row.findElement(By.cssSelector("a.btn-danger, button.btn-danger")).click();
    }

    public void deleteFirstAddressRow() {
        clearAlerts();
        driver.findElement(By.cssSelector("#address a.btn-danger, #address button.btn-danger")).click();
    }

    public boolean isRadioChecked(String id) {
        return driver.findElement(By.id(id)).isSelected();
    }

    // ---------- orders ----------
    public String ordersTableText() {
        return driver.findElement(By.cssSelector("#content table")).getText();
    }
}

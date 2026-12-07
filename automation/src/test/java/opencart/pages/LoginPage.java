package opencart.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** account/login, account/logout, account/forgotten and the reset page */
public class LoginPage extends BasePage {

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openRoute("account/login");
    }

    public void login(String email, String password) {
        type(By.id("input-email"), email);
        type(By.id("input-password"), password);
        clearAlerts();
        click(By.cssSelector("#form-login button[type=submit]"));
    }

    public void waitLoggedIn() {
        waitForUrl("route=account/account");
    }

    public void logout() {
        openRoute("account/logout");
    }

    public String heading() {
        return text(By.cssSelector("#content h1"));
    }

    public String customerToken() {
        Matcher m = Pattern.compile("customer_token=(\\w+)").matcher(url());
        return m.find() ? m.group(1) : "";
    }

    // ---------- forgotten password ----------
    public void openForgotten() {
        openRoute("account/forgotten");
    }

    public void requestReset(String email) {
        type(By.id("input-email"), email);
        clearAlerts();
        click(By.cssSelector("#form-forgotten button[type=submit]"));
    }

    public boolean resetPageHasPasswordFields() {
        return exists(By.id("input-password")) && exists(By.id("input-confirm"));
    }

    public void setNewPassword(String password, String confirm) {
        type(By.id("input-password"), password);
        type(By.id("input-confirm"), confirm);
        click(By.cssSelector("#content form button[type=submit]"));
    }
}

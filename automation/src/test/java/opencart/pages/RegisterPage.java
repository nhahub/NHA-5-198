package opencart.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** account/register */
public class RegisterPage extends BasePage {

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openRoute("account/register");
    }

    public boolean hasTelephoneOrConfirmField() {
        return exists(By.id("input-telephone")) || exists(By.id("input-confirm"));
    }

    public void register(String firstname, String lastname, String email, String password, boolean agree) {
        type(By.id("input-firstname"), firstname);
        type(By.id("input-lastname"), lastname);
        type(By.id("input-email"), email);
        type(By.id("input-password"), password);
        setChecked(By.cssSelector("#form-register input[name=agree]"), agree);
        clearAlerts();
        click(By.cssSelector("#form-register button[type=submit]"));
    }

    /** Waits for the "Your Account Has Been Created!" page and returns its heading. */
    public String waitSuccess() {
        waitForUrl("route=account/success");
        return text(By.cssSelector("#content h1"));
    }

    /** The success page URL carries the customer_token that account pages need. */
    public String customerToken() {
        Matcher m = Pattern.compile("customer_token=(\\w+)").matcher(url());
        return m.find() ? m.group(1) : "";
    }
}

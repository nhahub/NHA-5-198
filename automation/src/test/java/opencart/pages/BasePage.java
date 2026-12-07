package opencart.pages;

import opencart.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base Page Object: waits, typing, clicking, alerts and field errors shared by every OpenCart page.
 * OpenCart 4 submits most forms with AJAX and shows the answer in a Bootstrap alert inside #alert,
 * or as red text under a field (.invalid-feedback.d-block).
 */
public abstract class BasePage {

    /** Newest alert: AJAX answers go to #alert, page messages sit inside main. */
    protected static final By ALERT = By.cssSelector("#alert .alert, main .alert");

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.WAIT_SECONDS));
        this.wait.ignoring(StaleElementReferenceException.class);
    }

    /** OpenCart redraws parts of the page with AJAX: retry an action when its element was replaced. */
    protected <T> T retry(java.util.function.Supplier<T> action) {
        StaleElementReferenceException last = null;
        for (int i = 0; i < 5; i++) {
            try {
                return action.get();
            } catch (StaleElementReferenceException e) {
                last = e;
                pause(400);
            }
        }
        throw last;
    }

    // ---------------- navigation ----------------
    public void openRoute(String route, String... params) {
        StringBuilder url = new StringBuilder(Config.BASE_URL + "/index.php?route=" + route + "&language=en-gb");
        for (String p : params) url.append('&').append(p);
        driver.get(url.toString());
    }

    public String url() {
        return driver.getCurrentUrl();
    }

    /** "index.php?route=account/login&..." -> "account/login" */
    public String route() {
        Matcher m = Pattern.compile("route=([^&]+)").matcher(url());
        return m.find() ? m.group(1) : url();
    }

    public void waitForUrl(String part) {
        new WebDriverWait(driver, Duration.ofSeconds(15)).until(ExpectedConditions.urlContains(part));
    }

    // ---------------- elements ----------------
    protected WebElement visible(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    protected void type(By by, String text) {
        retry(() -> {
            WebElement e = visible(by);
            e.clear();
            if (text != null && !text.isEmpty()) e.sendKeys(text);
            return null;
        });
    }

    protected void click(By by) {
        retry(() -> {
            WebElement e = wait.until(ExpectedConditions.elementToBeClickable(by));
            try {
                e.click();
            } catch (StaleElementReferenceException stale) {
                throw stale;
            } catch (RuntimeException intercepted) {
                js("arguments[0].click();", e);
            }
            return null;
        });
    }

    /** Clicks something that loads a new page and waits until the old page is gone. */
    protected void clickAndWaitForPage(By by) {
        WebElement old = driver.findElement(By.tagName("html"));
        click(by);
        new WebDriverWait(driver, Duration.ofSeconds(15)).until(ExpectedConditions.stalenessOf(old));
    }

    protected boolean exists(By by) {
        return !driver.findElements(by).isEmpty();
    }

    protected boolean isDisplayed(By by) {
        return retry(() -> {
            List<WebElement> list = driver.findElements(by);
            return !list.isEmpty() && list.get(0).isDisplayed();
        });
    }

    protected String text(By by) {
        return retry(() -> visible(by).getText().trim());
    }

    public String contentText() {
        return retry(() -> driver.findElement(By.id("content")).getText());
    }

    protected Object js(String script, Object... args) {
        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    protected void selectByText(By by, String label) {
        retry(() -> {
            new Select(visible(by)).selectByVisibleText(label);
            return null;
        });
    }

    /** For a region list filled by AJAX after the country changes: wait until the option exists. */
    protected void selectWhenLoaded(By by, String label) {
        // the zone list is rebuilt by AJAX (sometimes twice) after the country changes
        wait.until(d -> {
            for (WebElement o : d.findElement(by).findElements(By.tagName("option"))) {
                if (o.getText().trim().equals(label)) return true;
            }
            return false;
        });
        pause(500);
        selectByText(by, label);
    }

    /** Bootstrap switches / checkboxes: set the state with JS and fire 'change' (OpenCart listens to it). */
    public void setChecked(By by, boolean value) {
        WebElement e = driver.findElement(by);
        js("arguments[0].checked = arguments[1]; arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e, value);
    }

    protected static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------------- messages ----------------
    /** Accepts a browser (JavaScript) alert if one appears within the time; returns its text or "". */
    public String acceptBrowserAlert(int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            try {
                org.openqa.selenium.Alert a = driver.switchTo().alert();
                String t = a.getText();
                a.accept();
                return t;
            } catch (RuntimeException none) {
                pause(300);
            }
        }
        return "";
    }

    /** Text of the newest alert; waits for it to appear. */
    public String alertText() {
        return alertText(Config.WAIT_SECONDS);
    }

    public String alertText(int seconds) {
        return retry(() -> new WebDriverWait(driver, Duration.ofSeconds(seconds))
                .ignoring(StaleElementReferenceException.class)
                .until(ExpectedConditions.visibilityOfElementLocated(ALERT))
                .getText().replace("×", "").trim());
    }

    /** Alert text, or "" when none appears within the time. */
    public String alertTextOrEmpty(int seconds) {
        try {
            return alertText(seconds);
        } catch (TimeoutException e) {
            return "";
        }
    }

    public void clearAlerts() {
        js("document.querySelectorAll('#alert .alert, main .alert').forEach(a => a.remove());");
    }

    /** Red text under one field, e.g. error-firstname. */
    public String fieldError(String errorId) {
        return text(By.id(errorId));
    }

    /** All red field messages visible now. */
    public List<String> visibleFieldErrors() {
        return retry(() -> {
            List<String> out = new ArrayList<>();
            for (WebElement e : driver.findElements(By.cssSelector(".invalid-feedback.d-block"))) {
                String t = e.getAttribute("textContent");   // also errors on a tab that is not open
                t = t == null ? "" : t.trim();
                if (!t.isEmpty()) out.add(t);
            }
            return out;
        });
    }

    /** Browser's own HTML5 validation message of an input ("" when valid). */
    public String validationMessage(By by) {
        Object v = js("return arguments[0].validationMessage;", driver.findElement(by));
        return v == null ? "" : v.toString();
    }

    // ---------------- header ----------------
    public void search(String keyword) {
        type(By.cssSelector("#search input[name=search]"), keyword);
        clickAndWaitForPage(By.cssSelector("#search button"));
    }

    public String cartButtonText() {
        return text(By.cssSelector("#header-cart button.dropdown-toggle"));
    }

    public boolean isCustomerLoggedIn() {
        return exists(By.cssSelector("a[href*='route=account/logout']"));
    }

    /** "$1,202.00" -> 1202.0 ; null when there is no amount. */
    public static Double money(String text) {
        Matcher m = Pattern.compile("-?[\\d,]+\\.\\d{2}").matcher(text);
        return m.find() ? Double.valueOf(m.group().replace(",", "")) : null;
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

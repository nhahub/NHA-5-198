package opencart.base;

import opencart.config.Config;
import opencart.pages.AdminPage;
import opencart.pages.RegisterPage;
import opencart.utils.MailCatcher;
import opencart.utils.TestData;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Every test class extends this. It gives each test a fresh Chrome (driver), optional extra
 * browsers (a second customer, the admin), records the "actual result" notes and takes a
 * screenshot when a test fails.
 */
public abstract class BaseTest {

    protected WebDriver driver;
    private final List<WebDriver> extraDrivers = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();

    @BeforeSuite(alwaysRun = true)
    public void startMailCatcher() {
        MailCatcher.start(Config.MAIL_PORT);
    }

    @BeforeMethod(alwaysRun = true)
    public void openBrowser() {
        notes.clear();
        driver = newDriver();
    }

    /** Called by ResultsListener when a test fails (before @AfterMethod closes the browser). */
    public String takeScreenshot(String name) {
        if (driver == null) return "";
        try {
            Path dir = Path.of("reports", "screenshots");
            Files.createDirectories(dir);
            Path png = dir.resolve(name + ".png");
            Path tmp = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
            Files.copy(tmp, png, StandardCopyOption.REPLACE_EXISTING);
            return "reports/screenshots/" + name + ".png";
        } catch (IOException | RuntimeException e) {
            System.out.println("Screenshot failed: " + e.getMessage());
            return "";
        }
    }

    /** The actual-result notes of the current test (read by ResultsListener). */
    public List<String> notes() {
        return new ArrayList<>(notes);
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser() {
        for (WebDriver d : extraDrivers) quietQuit(d);
        extraDrivers.clear();
        quietQuit(driver);
        driver = null;
    }

    private static void quietQuit(WebDriver d) {
        try {
            if (d != null) d.quit();
        } catch (RuntimeException ignored) {
            // already closed
        }
    }

    protected static WebDriver newDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1366,900", "--disable-search-engine-choice-screen", "--no-first-run");
        if (Config.HEADLESS) options.addArguments("--headless=new");
        WebDriver d = new ChromeDriver(options);
        d.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        return d;
    }

    /** A second, independent browser (another customer, or the admin). Closed after the test. */
    protected WebDriver secondDriver() {
        WebDriver d = newDriver();
        extraDrivers.add(d);
        return d;
    }

    /** Records what the test actually saw; it becomes the "Actual Result" of the test case. */
    protected void actual(String note) {
        notes.add(note);
        System.out.println("   actual: " + note);
    }

    protected static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------------- reusable preconditions ----------------

    /** Registers a fresh customer in THIS browser and leaves them logged in. */
    protected Customer registerCustomer(String prefix) {
        String email = TestData.uniqueEmail(prefix);
        RegisterPage reg = new RegisterPage(driver);
        reg.open();
        reg.register("John", "Smith", email, Config.DEFAULT_PASSWORD, true);
        reg.waitSuccess();
        return new Customer(email, Config.DEFAULT_PASSWORD, reg.customerToken());
    }

    /** Creates a customer in a separate, short-lived browser (the customer is then logged out). */
    protected Customer makeCustomer(String prefix) {
        WebDriver d = newDriver();
        try {
            String email = TestData.uniqueEmail(prefix);
            RegisterPage reg = new RegisterPage(d);
            reg.open();
            reg.register("John", "Smith", email, Config.DEFAULT_PASSWORD, true);
            reg.waitSuccess();
            return new Customer(email, Config.DEFAULT_PASSWORD, "");
        } finally {
            quietQuit(d);
        }
    }

    /** Admin logged in, in its own browser. */
    protected AdminPage admin() {
        return new AdminPage(secondDriver()).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
    }

    public static final class Customer {
        public final String email;
        public final String password;
        public final String token;

        public Customer(String email, String password, String token) {
            this.email = email;
            this.password = password;
            this.token = token;
        }
    }
}

package opencart.base;

import io.qameta.allure.Allure;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestResult;
import opencart.config.Config;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

/**
 * Adds our project data to the Allure report (Allure itself is switched on by the allure-testng
 * dependency in pom.xml; it writes target/allure-results/).
 * - names every test after its workbook TC_ID(s), groups tests by test class (Feature) and TC_ID (Story)
 * - adds the per-TC checks of multi-TC flows and the notes the test recorded
 * - attaches a browser screenshot when a test fails
 * - links test cases to the bug they found (same as the Bug ID column of the workbook)
 * - writes the Environment panel and the failure Categories of the report
 * Runs in afterInvocation, i.e. while Allure still has the test open.
 */
public class AllureListener implements IInvokedMethodListener, ISuiteListener {

    private static final String JIRA = "https://momomahmoud000.atlassian.net/issues/?jql=project%3DKAN%20AND%20summary~%22";

    /** TC_ID -> bug it found (workbook Test_Cases column "Bug ID"). */
    private static final Map<String, String> BUG_OF = Map.ofEntries(
            Map.entry("TC_005", "BUG_005"), Map.entry("TC_011", "BUG_001"), Map.entry("TC_014", "BUG_006"),
            Map.entry("TC_033", "BUG_012"), Map.entry("TC_034", "BUG_012"), Map.entry("TC_035", "BUG_002"),
            Map.entry("TC_036", "BUG_002"), Map.entry("TC_038", "BUG_004"), Map.entry("TC_040", "BUG_004"),
            Map.entry("TC_051", "BUG_007"), Map.entry("TC_056", "BUG_008"), Map.entry("TC_067", "BUG_009"),
            Map.entry("TC_103", "BUG_003"), Map.entry("TC_136", "BUG_005"), Map.entry("TC_158", "BUG_019"),
            Map.entry("TC_178", "BUG_016"), Map.entry("TC_209", "BUG_017"), Map.entry("TC_213", "BUG_017"),
            Map.entry("TC_237", "BUG_018"), Map.entry("TC_256", "BUG_016"), Map.entry("TC_275", "BUG_016"));

    /** Bug_Report sheet: bug -> severity and summary. */
    private static final Map<String, String> BUGS = Map.ofEntries(
            Map.entry("BUG_001", "Critical - Login lock-out can be bypassed"),
            Map.entry("BUG_002", "Major - Product reviews cannot be submitted (server error)"),
            Map.entry("BUG_003", "Major - Deleting an admin user returns a raw SQL error"),
            Map.entry("BUG_004", "Major - Cart line total wrong for quantity > 1 with fixed tax"),
            Map.entry("BUG_005", "Minor - Password longer than 20 characters is accepted"),
            Map.entry("BUG_006", "Minor - Wrong message after requesting a reset link"),
            Map.entry("BUG_007", "Minor - Default address not pre-selected at checkout"),
            Map.entry("BUG_008", "Minor - No warning when Terms & Conditions are not agreed"),
            Map.entry("BUG_009", "Minor - Only address can be saved as non-default"),
            Map.entry("BUG_012", "Minor - Invalid quantity shows a success message"),
            Map.entry("BUG_016", "Minor - Password 4-20 rule not enforced on 3 forms"),
            Map.entry("BUG_017", "Minor - Returns form accepts 3-character Product Name / Model"),
            Map.entry("BUG_018", "Major - Gift certificate bought without non-refundable agreement"),
            Map.entry("BUG_019", "Major - Address saved without a country"));

    @Override
    public void beforeInvocation(IInvokedMethod method, ITestResult r) {
        if (!method.isTestMethod()) return;
        String[] ids = ids(r);
        String cls = r.getTestClass().getRealClass().getSimpleName();
        String title = String.join(", ", ids) + (ids.length > 0 ? " - " : "") + r.getMethod().getMethodName();
        Allure.getLifecycle().updateTestCase(t -> t.setName(title));
        Allure.epic("OpenCart 4.0.2.3 - UI tests");
        Allure.feature(cls.replace("Tests", ""));
        for (String id : ids) Allure.story(id);
        Allure.label("tag", cls);
        StringBuilder bugs = new StringBuilder();
        for (String id : ids) {
            String bug = BUG_OF.get(id);
            if (bug == null) continue;
            Allure.issue(bug, JIRA + bug + "%22");
            bugs.append(id).append(" found ").append(bug).append(" (").append(BUGS.get(bug)).append("). ");
        }
        if (bugs.length() > 0) Allure.description("Known defect: " + bugs.toString().trim()
                + " Logged in the workbook Bug_Report sheet and in Jira.");
    }

    @Override
    public void onFinish(ISuite suite) {
        try {
            Path dir = Path.of("target", "allure-results");
            Files.createDirectories(dir);
            String env = "Application=OpenCart 4.0.2.3 (storefront + admin)\n"
                    + "URL=" + Config.BASE_URL + "\n"
                    + "Browser=Chrome" + (Config.HEADLESS ? " (headless)" : "") + "\n"
                    + "Framework=Java " + System.getProperty("java.version") + ", Selenium 4.27, TestNG 7.10\n"
                    + "OS=" + System.getProperty("os.name") + "\n"
                    + "Database=MySQL/MariaDB (prefix " + Config.DB_PREFIX + ")\n"
                    + "Test.cycle=Cycle_1\n"
                    + "Team=DEPI Software Testing - OpenCart QA (4 members)\n";
            Files.writeString(dir.resolve("environment.properties"), env, StandardCharsets.UTF_8);
            String categories = "[\n"
                    + "  {\"name\": \"Product defects (expected result not met - see Bug_Report)\", \"matchedStatuses\": [\"failed\"]},\n"
                    + "  {\"name\": \"Test or environment errors\", \"matchedStatuses\": [\"broken\"]}\n"
                    + "]\n";
            Files.writeString(dir.resolve("categories.json"), categories, StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.out.println("Could not write Allure environment/categories: " + e.getMessage());
        }
    }

    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult r) {
        if (!method.isTestMethod()) return;
        if (r.getInstance() instanceof BaseTest) {
            BaseTest t = (BaseTest) r.getInstance();
            if (!t.notes().isEmpty()) Allure.addAttachment("Actual result (notes)", String.join("\n", t.notes()));
            Map<String, String[]> checks = t.checks();
            if (!checks.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                checks.forEach((id, v) -> sb.append(id).append(": ").append(v[0]).append(" - ").append(v[1]).append('\n'));
                Allure.addAttachment("Per test case checks", sb.toString());
            }
            if (r.getThrowable() != null && t.driver != null) {
                try {
                    byte[] png = ((TakesScreenshot) t.driver).getScreenshotAs(OutputType.BYTES);
                    Allure.addAttachment("Screenshot at failure", "image/png", new ByteArrayInputStream(png), "png");
                } catch (Exception ignored) {
                    // browser already gone - the ResultsListener screenshot is still in reports/screenshots
                }
            }
        }
    }

    private static String[] ids(ITestResult r) {
        TC tc = r.getMethod().getConstructorOrMethod().getMethod().getAnnotation(TC.class);
        Object[] p = r.getParameters();
        if (p != null && p.length > 0 && p[0] instanceof String && ((String) p[0]).startsWith("TC_")) {
            return new String[]{(String) p[0]};
        }
        return tc == null ? new String[0] : Arrays.copyOf(tc.value(), tc.value().length);
    }
}

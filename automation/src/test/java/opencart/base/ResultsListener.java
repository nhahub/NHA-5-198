package opencart.base;

import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

/**
 * Writes reports/results.json: for every workbook TC_ID the status (Pass/Fail), the actual result
 * the test recorded, the error and the screenshot path. This file fills the "Actual Result" and
 * "Status" columns of the workbook. TestNG's own HTML report is in target/surefire-reports/.
 */
public class ResultsListener implements ITestListener, ISuiteListener {

    private static final Map<String, String> RESULTS = new TreeMap<>();

    @Override
    public void onTestSuccess(ITestResult r) {
        record(r, "Pass");
    }

    @Override
    public void onTestFailure(ITestResult r) {
        record(r, "Fail");
    }

    @Override
    public void onTestSkipped(ITestResult r) {
        record(r, "Skipped");
    }

    private static synchronized void record(ITestResult r, String status) {
        TC tc = r.getMethod().getConstructorOrMethod().getMethod().getAnnotation(TC.class);
        if (tc == null) return;
        String notes = "";
        String shot = "";
        if (r.getInstance() instanceof BaseTest) {
            BaseTest t = (BaseTest) r.getInstance();
            notes = String.join(" | ", t.notes());
            if ("Fail".equals(status)) shot = t.takeScreenshot(r.getMethod().getMethodName());
        }
        String error = r.getThrowable() == null ? "" : String.valueOf(r.getThrowable().getMessage());
        if (error.length() > 400) error = error.substring(0, 400);
        String test = r.getTestClass().getRealClass().getSimpleName() + "." + r.getMethod().getMethodName();
        for (String id : tc.value()) {
            RESULTS.put(id, "{\"test\": " + json(test) + ", \"status\": " + json(status) + ", \"actual\": " + json(notes)
                    + ", \"error\": " + json(error) + ", \"screenshot\": " + json(shot) + "}");
        }
    }

    @Override
    public void onFinish(ISuite suite) {
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, String> e : RESULTS.entrySet()) {
            sb.append("  ").append(json(e.getKey())).append(": ").append(e.getValue());
            sb.append(++i < RESULTS.size() ? ",\n" : "\n");
        }
        sb.append("}\n");
        try {
            Files.createDirectories(Path.of("reports"));
            Files.writeString(Path.of("reports", "results.json"), sb.toString(), StandardCharsets.UTF_8);
            long pass = RESULTS.values().stream().filter(v -> v.contains("\"status\": \"Pass\"")).count();
            System.out.println("\n=== " + LocalDateTime.now().withNano(0) + "  test cases: " + RESULTS.size()
                    + ", passed: " + pass + ", failed/skipped: " + (RESULTS.size() - pass)
                    + "  -> reports/results.json ===");
        } catch (IOException e) {
            System.out.println("Could not write reports/results.json: " + e.getMessage());
        }
    }

    private static String json(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(' ');
                    else sb.append(c);
            }
        }
        return sb.append('"').toString();
    }
}

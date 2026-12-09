package opencart.pages;

import opencart.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;

/**
 * Generic helper for any OpenCart 4 AJAX form (storefront or admin): fill fields by id, submit the
 * form, wait for the server's answer and read the red message under one field or the alert.
 * Used by the data-driven field-validation tests and the feature tests.
 */
public class FormPage extends BasePage {

    public FormPage(WebDriver driver) {
        super(driver);
    }

    /** Opens a storefront page; token = customer_token or "" for a guest. */
    public void openStore(String route, String token, String... params) {
        String[] all = params;
        if (token != null && !token.isEmpty()) {
            all = new String[params.length + 1];
            System.arraycopy(params, 0, all, 0, params.length);
            all[params.length] = "customer_token=" + token;
        }
        openRoute(route, all);
    }

    /** Types into a visible field (by element id). */
    public void fill(String id, String value) {
        type(By.id(id), value);
    }

    /** Sets a value with JavaScript: works for fields on admin tabs that are not open. */
    public void jsFill(String id, String value) {
        WebElement e = driver.findElement(By.id(id));
        js("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change', {bubbles: true}));", e, value);
    }

    public void check(String id, boolean value) {
        setChecked(By.id(id), value);
    }

    /** Agree checkbox of a form (some have no id): the visible checkbox, not the hidden input. */
    public void checkAgree(String formId, boolean value) {
        setChecked(By.cssSelector("#" + formId + " input[name=agree][type=checkbox]"), value);
    }

    /** Unticks every radio button of a group (e.g. no return reason chosen). */
    public void clearRadios(String name) {
        js("document.querySelectorAll('input[name=\"' + arguments[0] + '\"]').forEach(r => r.checked = false);", name);
    }

    public void selectValue(String id, String value) {
        js("const s = document.getElementById(arguments[0]); s.value = arguments[1]; s.dispatchEvent(new Event('change', {bubbles: true}));", id, value);
    }

    public void selectCountryAndZone(String countryValue, String zoneLabel) {
        new Select(driver.findElement(By.id("input-country"))).selectByValue(countryValue);
        selectWhenLoaded(By.id("input-zone"), zoneLabel);
    }

    // ---------- small public helpers for the feature tests ----------
    public void clickCss(String css) {
        click(By.cssSelector(css));
    }

    /** Clicks a link/button that loads a new page and waits for it. */
    public void clickCssAndWait(String css) {
        clickAndWaitForPage(By.cssSelector(css));
    }

    public String textOf(String css) {
        List<WebElement> l = driver.findElements(By.cssSelector(css));
        return l.isEmpty() ? "" : l.get(0).getText().trim();
    }

    public List<String> texts(String css) {
        List<String> out = new ArrayList<>();
        for (WebElement e : driver.findElements(By.cssSelector(css))) out.add(e.getText().trim());
        return out;
    }

    public int count(String css) {
        return driver.findElements(By.cssSelector(css)).size();
    }

    public boolean has(String css) {
        return exists(By.cssSelector(css));
    }

    /** Clears old alerts, clicks, and returns the alert that answers the click (or ""). */
    public String clickAndReadAlert(String css) {
        clearAlerts();
        click(By.cssSelector(css));
        return alertTextOrEmpty(Config.WAIT_SECONDS);
    }

    public Object runJs(String script, Object... args) {
        return js(script, args);
    }

    public String value(String id) {
        Object v = js("const e = document.getElementById(arguments[0]); return e ? e.value : '';", id);
        return v == null ? "" : v.toString();
    }

    /**
     * Submits the form and waits for the answer: a new page, an alert, or a red field message.
     * novalidate is set so the SERVER's validation is tested, not the browser's.
     */
    public Response submit(String formId, boolean admin) {
        js("const f = document.getElementById(arguments[0]); if (f) f.setAttribute('novalidate', '');", formId);
        clearAlerts();
        js("document.querySelectorAll('.invalid-feedback.d-block').forEach(e => e.classList.remove('d-block'));");
        String before = url();
        By button = admin ? By.cssSelector("button[type=submit][form='" + formId + "']")
                          : By.cssSelector("#" + formId + " button[type=submit]");
        click(button);
        long end = System.currentTimeMillis() + Config.WAIT_SECONDS * 1000L;
        boolean navigated = false;
        while (System.currentTimeMillis() < end) {
            if (!url().equals(before)) { navigated = true; break; }
            Object n = js("return document.querySelectorAll('#alert .alert, .invalid-feedback.d-block').length;");
            if (n instanceof Number && ((Number) n).intValue() > 0) break;
            pause(200);
        }
        pause(500);
        if (!navigated && !url().equals(before)) navigated = true;
        Response r = new Response();
        r.navigated = navigated;
        r.url = url();
        if (!navigated) {
            r.alert = alertTextOrEmpty(1);
            r.fieldErrors = visibleFieldErrorsById();
        }
        r.responded = navigated || !r.alert.isEmpty() || !r.fieldErrors.isEmpty();
        return r;
    }

    /** "error-firstname: First Name must be ..." for every red message shown. */
    public List<String[]> visibleFieldErrorsById() {
        List<String[]> out = new ArrayList<>();
        for (WebElement e : driver.findElements(By.cssSelector(".invalid-feedback.d-block"))) {
            String t = e.getAttribute("textContent");
            t = t == null ? "" : t.trim();
            if (!t.isEmpty()) out.add(new String[]{e.getAttribute("id"), t});
        }
        return out;
    }

    /** The answer of the server after a submit. */
    public static final class Response {
        public boolean navigated;
        public boolean responded;
        public String url = "";
        public String alert = "";
        public List<String[]> fieldErrors = new ArrayList<>();

        /** Red message under the field with this error id, or "". */
        public String fieldError(String errorId) {
            for (String[] e : fieldErrors) if (errorId.equals(e[0])) return e[1];
            return "";
        }

        public String summary() {
            if (navigated) return "page changed to " + url.replaceAll(".*route=([^&]+).*", "$1");
            StringBuilder sb = new StringBuilder();
            if (!alert.isEmpty()) sb.append("alert '").append(alert).append("'");
            for (String[] e : fieldErrors) {
                if (sb.length() > 0) sb.append("; ");
                sb.append(e[0].replace("error-", "")).append(": '").append(e[1]).append("'");
            }
            return sb.length() == 0 ? "no answer from the server" : sb.toString();
        }
    }
}

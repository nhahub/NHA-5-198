package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.config.Config;
import opencart.pages.AdminPage;
import opencart.pages.FormPage;
import opencart.utils.TestData;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Data-driven field validation (boundary values + equivalence partitions) for 12 storefront and
 * admin forms. Every row of src/test/resources/form_cases.tsv is one workbook test case:
 * TC_ID, form, field, value, expected message (or "(accepted)"), title.
 * The other fields of the form are filled with VALID data, so only the field under test can fail.
 */
public class FormValidationTests extends BaseTest {

    static final String ACCEPTED = "(accepted)";

    @DataProvider(name = "formCases")
    public static Object[][] formCases() throws IOException {
        List<Object[]> rows = new ArrayList<>();
        // -Dtc=TC_258,TC_259 runs only those rows (re-runs); empty = all rows
        List<String> only = List.of(System.getProperty("tc", "").split(","));
        try (InputStream in = FormValidationTests.class.getResourceAsStream("/form_cases.tsv");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = r.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.isBlank()) continue;
                String[] c = line.split("\t", -1);
                if (!only.get(0).isEmpty() && !only.contains(c[0])) continue;
                rows.add(new Object[]{c[0], c[1], c[2], c[3], c[4], c[5]});
            }
        }
        return rows.toArray(new Object[0][]);
    }

    @TC({})
    @Test(dataProvider = "formCases", groups = "regression", description = "Field validation (data-driven)")
    public void fieldValidation(String tc, String form, String field, String value, String expected, String title) {
        FormPage f = new FormPage(driver);
        String formId = prepare(f, form);
        String v = expand(value);
        setField(f, form, field, v);
        FormPage.Response r = f.submit(formId, form.startsWith("a_"));

        String errorId = "postcode-eg".equals(field) ? "error-postcode" : "error-" + field;
        String got = "agree".equals(field) ? r.alert : r.fieldError(errorId);
        actual(title + " -> " + r.summary());
        if (ACCEPTED.equals(expected)) {
            assertTrue(r.responded, "the form must answer");
            assertEquals(got, "", "the value must be accepted (no message for this field)");
        } else {
            assertTrue(got.contains(expected), "expected message '" + expected + "' but got '" + got + "'");
        }
    }

    /**
     * "A{33}" -> 33 x 'A'; "R{20}" -> 20 random letters; "E{96}" -> a VALID e-mail address of exactly 96 characters
     * (40-character local part + long domain); anything else is used as it is.
     */
    static String expand(String value) {
        Matcher e = Pattern.compile("E\\{(\\d+)\\}").matcher(value);
        if (e.matches()) {
            int n = Integer.parseInt(e.group(1));
            String local = (TestData.rand(20) + TestData.rand(20)).toLowerCase();
            return local + "@" + TestData.repeat('d', n - 45) + ".com";
        }
        Matcher r = Pattern.compile("R\\{(\\d+)\\}").matcher(value);
        if (r.matches()) {                       // n random letters: a value nobody used before (e.g. a new username)
            StringBuilder sb = new StringBuilder();
            while (sb.length() < Integer.parseInt(r.group(1))) sb.append(TestData.rand(8).toLowerCase().replaceAll("[^a-z]", ""));
            return sb.substring(0, Integer.parseInt(r.group(1)));
        }
        Matcher m = Pattern.compile("A\\{(\\d+)\\}").matcher(value);
        return m.matches() ? TestData.repeat('A', Integer.parseInt(m.group(1))) : value;
    }

    // ------------------------------------------------------------------
    // Each form is opened and filled with VALID data; returns the form id.
    // ------------------------------------------------------------------

    private String prepare(FormPage f, String form) {
        switch (form) {
            case "register": {
                f.openStore("account/register", "");
                f.fill("input-firstname", "John");
                f.fill("input-lastname", "Smith");
                f.fill("input-email", TestData.uniqueEmail("fv"));
                f.fill("input-password", Config.DEFAULT_PASSWORD);
                f.checkAgree("form-register", true);
                return "form-register";
            }
            case "address": {
                Customer c = registerCustomer("fva");
                f.openStore("account/address.form", c.token);
                f.fill("input-firstname", "John");
                f.fill("input-lastname", "Smith");
                f.fill("input-address-1", "25 Baker Street");
                f.fill("input-city", "London");
                f.fill("input-postcode", "NW1 6XE");
                f.selectCountryAndZone("222", "Greater London");   // United Kingdom: postcode required
                return "form-address";
            }
            case "edit": {
                Customer c = registerCustomer("fve");
                f.openStore("account/edit", c.token);
                return "form-customer";
            }
            case "password": {
                Customer c = registerCustomer("fvp");
                f.openStore("account/password", c.token);
                f.fill("input-password", Config.DEFAULT_PASSWORD);
                f.fill("input-confirm", Config.DEFAULT_PASSWORD);
                return "form-password";
            }
            case "contact": {
                f.openStore("information/contact", "");
                f.fill("input-name", "John Smith");
                f.fill("input-email", "john.contact@testmail.com");
                f.fill("input-enquiry", "Do you ship to Alexandria, Egypt?");
                return "form-contact";
            }
            case "returns": {
                f.openStore("account/returns.add", "");
                f.fill("input-firstname", "John");
                f.fill("input-lastname", "Smith");
                f.fill("input-email", "john.return@testmail.com");
                f.fill("input-telephone", "01012345678");
                f.fill("input-order-id", "1");
                f.jsFill("input-date-ordered", "2026-12-01");
                f.fill("input-product", "iPhone");
                f.fill("input-model", "product 11");
                f.fill("input-quantity", "1");
                f.check("input-return-reason-1", true);
                return "form-return";
            }
            case "voucher": {
                f.openStore("checkout/voucher", "");
                f.fill("input-to-name", "Sara Ali");
                f.fill("input-to-email", "sara.gift@testmail.com");
                f.fill("input-from-name", "John Smith");
                f.fill("input-from-email", "john.gift@testmail.com");
                f.check("input-theme-7", true);
                f.fill("input-amount", "50");
                f.checkAgree("form-voucher", true);
                return "form-voucher";
            }
            case "a_coupon": {
                admin(f, "marketing/coupon.form");
                f.jsFill("input-name", "QA coupon");
                f.jsFill("input-code", "FV" + TestData.rand(6));
                f.jsFill("input-discount", "10");
                return "form-coupon";
            }
            case "a_customer": {
                admin(f, "customer/customer.form");
                f.jsFill("input-firstname", "John");
                f.jsFill("input-lastname", "Smith");
                f.jsFill("input-email", TestData.uniqueEmail("fvac"));
                f.jsFill("input-password", Config.DEFAULT_PASSWORD);
                f.jsFill("input-confirm", Config.DEFAULT_PASSWORD);
                return "form-customer";
            }
            case "a_user": {
                admin(f, "user/user.form");
                f.jsFill("input-username", "fv" + TestData.rand(6).toLowerCase());
                f.selectValue("input-user-group", "1");
                f.jsFill("input-firstname", "John");
                f.jsFill("input-lastname", "Smith");
                f.jsFill("input-email", TestData.uniqueEmail("fvau"));
                f.jsFill("input-password", Config.DEFAULT_PASSWORD);
                f.jsFill("input-confirm", Config.DEFAULT_PASSWORD);
                return "form-user";
            }
            case "a_category": {
                admin(f, "catalog/category.form");
                f.jsFill("input-name-1", "QA Category " + TestData.rand(4));
                f.jsFill("input-meta-title-1", "QA Category");
                f.jsFill("input-keyword-0-1", "qa-cat-" + TestData.rand(6).toLowerCase());
                return "form-category";
            }
            case "a_info": {
                admin(f, "catalog/information.form");
                f.jsFill("input-title-1", "QA Page " + TestData.rand(4));
                f.jsFill("input-meta-title-1", "QA Page");
                f.jsFill("input-keyword-0-1", "qa-page-" + TestData.rand(6).toLowerCase());
                return "form-information";
            }
            default:
                throw new IllegalArgumentException("unknown form " + form);
        }
    }

    /** Logs the admin in, in THIS browser, and opens the form. */
    private void admin(FormPage f, String route) {
        AdminPage a = new AdminPage(driver).login(Config.ADMIN_USER, Config.ADMIN_PASSWORD, true);
        a.go(route);
    }

    private void setField(FormPage f, String form, String field, String v) {
        switch (field) {
            case "postcode-eg":       // Egypt does not require a postcode
                f.selectCountryAndZone("63", "Al Iskandariyah");
                f.jsFill("input-postcode", "");
                return;
            case "country":
                f.selectValue("input-country", "0");   // "--- Please Select ---"
                sleep(1500);
                return;
            case "zone":
                f.selectValue("input-zone", "");
                return;
            case "reason":
                f.clearRadios("return_reason_id");
                return;
            case "theme":
                f.clearRadios("voucher_theme_id");
                return;
            case "agree":
                f.checkAgree(form.equals("voucher") ? "form-voucher" : "form-register", false);
                return;
            default:
                break;
        }
        String id = "input-" + field;
        f.jsFill(id, v);
        if (field.equals("password") && (form.equals("password") || form.startsWith("a_"))) f.jsFill("input-confirm", v);
    }
}

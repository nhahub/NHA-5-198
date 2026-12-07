package opencart.db;

import opencart.config.Config;
import opencart.utils.Db;
import org.testng.annotations.AfterClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * Database testing.
 * Part 1 - static checks: every query in db_checks.sql returns the rows that BREAK a rule (PASS = 0 rows).
 * Part 2 - transaction checks: place an order through the storefront API, then check what was written to the DB.
 * Writes reports/db_report.md. Run after the UI suite (DB_011 needs the lock-out test's data).
 */
public class DatabaseTests {

    private static final List<String[]> REPORT = new ArrayList<>();   // id, title, status, actual

    // ---------------- Part 1: static checks ----------------
    @DataProvider(name = "checks")
    public Object[][] checks() throws IOException {
        String sql;
        try (InputStream in = getClass().getResourceAsStream("/db_checks.sql")) {
            if (in == null) throw new IOException("db_checks.sql not found in src/test/resources");
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<Object[]> out = new ArrayList<>();
        Matcher m = Pattern.compile("(?m)^-- @id (\\S+)\\n-- @title ([^\\n]+)\\n-- @req ([^\\n]+)\\n((?:(?!^-- @id ).*\\n?)*)").matcher(sql);
        while (m.find()) {
            StringBuilder q = new StringBuilder();
            for (String line : m.group(4).split("\\n")) {
                if (!line.trim().startsWith("--")) q.append(line).append('\n');
            }
            String query = q.toString().trim().replaceAll(";\\s*$", "").replace("oc_", Config.DB_PREFIX);
            out.add(new Object[]{m.group(1), m.group(2).trim(), query});
        }
        return out.toArray(new Object[0][]);
    }

    @Test(dataProvider = "checks", description = "Static database check (PASS = 0 rows)")
    public void staticCheck(String id, String title, String query) {
        List<Map<String, Object>> rows;
        try {
            rows = Db.query(query);
        } catch (RuntimeException e) {
            REPORT.add(new String[]{id, title, "Fail", "Query error: " + e.getMessage()});
            throw e;
        }
        String actual = rows.isEmpty() ? "0 rows - rule holds"
                : rows.size() + " row(s) break the rule, e.g. " + rows.subList(0, Math.min(3, rows.size()));
        REPORT.add(new String[]{id, title, rows.isEmpty() ? "Pass" : "Fail", actual});
        System.out.println(id + "  " + (rows.isEmpty() ? "Pass" : "FAIL") + "  " + title + "  -> " + actual);
        assertTrue(rows.isEmpty(), id + " " + title + ": " + actual);
    }

    // ---------------- Part 2: action through the API, then check the DB ----------------
    private final HttpClient http = HttpClient.newHttpClient();
    private String token;

    private String post(String route, String... kv) throws IOException, InterruptedException {
        StringJoiner form = new StringJoiner("&");
        for (int i = 0; i < kv.length; i += 2) {
            form.add(URLEncoder.encode(kv[i], StandardCharsets.UTF_8) + "=" + URLEncoder.encode(kv[i + 1], StandardCharsets.UTF_8));
        }
        String url = Config.BASE_URL + "/index.php?route=" + route + (token == null ? "" : "&api_token=" + token);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form.toString())).build();
        return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String jsonValue(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"?([^\",}]*)").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private void check(String id, String title, boolean ok, String actual) {
        REPORT.add(new String[]{id, title, ok ? "Pass" : "Fail", actual});
        System.out.println(id + "  " + (ok ? "Pass" : "FAIL") + "  " + title + "  -> " + actual);
    }

    @Test(description = "Order placed through the API is stored correctly (DB_033 - DB_040)")
    public void orderThroughApiIsStored() throws Exception {
        String email = "db.check." + System.currentTimeMillis() + "@testmail.com";
        long stockBefore = Db.number("SELECT quantity FROM {p}product WHERE product_id=40");
        token = null;
        token = jsonValue(post("api/account/login", "username", "Default", "key", "DEPI-OCART-QA-API-KEY-2026"), "api_token");
        if (token.isEmpty()) fail("API login failed - check the API key and allowed IP (environment/test_data.sql)");

        post("api/sale/cart.add", "product_id", "40", "quantity", "2");
        List<Map<String, Object>> cart = Db.query("SELECT product_id, quantity FROM {p}cart WHERE session_id=?", token);
        check("DB_033", "Adding a product to the cart writes one oc_cart row with the right product and quantity",
                cart.size() == 1 && "40".equals(cart.get(0).get("product_id").toString()) && "2".equals(cart.get(0).get("quantity").toString()),
                "oc_cart rows for the API session: " + cart);

        post("api/sale/coupon", "coupon", "SAVE10");
        post("api/sale/customer", "customer_id", "0", "customer_group_id", "1", "firstname", "Db", "lastname", "Check",
                "email", email, "telephone", "0100000000");
        String[] addr = {"firstname", "Db", "lastname", "Check", "address_1", "12 Test Street", "city", "Alexandria",
                "postcode", "21500", "country_id", "63", "zone_id", "1006"};
        post("api/sale/shipping_address", concat(new String[]{"shipping_address_id", "0"}, addr));
        post("api/sale/payment_address", concat(new String[]{"payment_address_id", "0"}, addr));
        post("api/sale/shipping_method");
        post("api/sale/shipping_method.save", "shipping_method", "flat.flat");
        post("api/sale/payment_method");
        post("api/sale/payment_method.save", "payment_method", "cod.cod");
        String confirm = post("api/sale/order.confirm");
        long orderId = Long.parseLong("0" + jsonValue(confirm, "order_id").replaceAll("\\D", ""));

        Map<String, Object> order = Db.one("SELECT email, order_status_id, currency_code, currency_value, ip FROM {p}order WHERE order_id=?", orderId);
        check("DB_034", "A confirmed order is saved in oc_order with the customer e-mail and status Pending (1)",
                order != null && email.equals(order.get("email")) && "1".equals(order.get("order_status_id").toString()),
                "API answer " + confirm + "; oc_order row: " + order);

        List<Map<String, Object>> lines = Db.query("SELECT name, quantity, price FROM {p}order_product WHERE order_id=?", orderId);
        check("DB_035", "The order lines in oc_order_product match the cart (iPhone x 2 at 101.00)",
                lines.size() == 1 && "iPhone".equals(lines.get(0).get("name")) && "2".equals(lines.get(0).get("quantity").toString())
                        && Double.parseDouble(lines.get(0).get("price").toString()) == 101.0, lines.toString());

        Map<String, Double> totals = new LinkedHashMap<>();
        for (Map<String, Object> r : Db.query("SELECT code, value FROM {p}order_total WHERE order_id=?", orderId)) {
            totals.put(r.get("code").toString(), Double.parseDouble(r.get("value").toString()));
        }
        boolean totalsOk = near(totals.get("sub_total"), 202.0) && near(totals.get("coupon"), -20.2)
                && near(totals.get("shipping"), 5.0) && near(totals.get("total"), 186.8);
        check("DB_036", "oc_order_total holds sub_total 202.00, coupon -20.20 (10%), shipping 5.00, total 186.80", totalsOk, "stored: " + totals);

        List<Map<String, Object>> hist = Db.query("SELECT ch.amount FROM {p}coupon_history ch JOIN {p}coupon c USING(coupon_id) "
                + "WHERE c.code='SAVE10' AND ch.order_id=?", orderId);
        check("DB_037", "The coupon use is recorded once in oc_coupon_history with amount -20.20",
                hist.size() == 1 && near(Double.parseDouble(hist.get(0).get("amount").toString()), -20.2), hist.toString());

        long stockAfter = Db.number("SELECT quantity FROM {p}product WHERE product_id=40");
        check("DB_038", "Product stock (oc_product.quantity) goes down by the ordered quantity",
                stockAfter == stockBefore - 2, "iPhone stock before " + stockBefore + ", after " + stockAfter);

        List<Map<String, Object>> oh = Db.query("SELECT order_status_id FROM {p}order_history WHERE order_id=?", orderId);
        check("DB_039", "Order creation writes the first oc_order_history entry (status Pending)",
                !oh.isEmpty() && "1".equals(oh.get(0).get("order_status_id").toString()), oh.toString());

        check("DB_040", "The order stores the currency (USD, rate 1.0) and the customer IP used at checkout",
                order != null && "USD".equals(order.get("currency_code")) && near(Double.parseDouble(order.get("currency_value").toString()), 1.0)
                        && order.get("ip") != null && !order.get("ip").toString().isEmpty(), String.valueOf(order));

        long failed = REPORT.stream().filter(r -> r[0].compareTo("DB_033") >= 0 && "Fail".equals(r[2])).count();
        assertEquals(failed, 0L, "transaction checks failed - see reports/db_report.md");
    }

    private static boolean near(Double v, double expected) {
        return v != null && Math.abs(v - expected) < 0.005;
    }

    private static String[] concat(String[] a, String[] b) {
        String[] out = new String[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    @AfterClass(alwaysRun = true)
    public void writeReport() throws IOException {
        long pass = REPORT.stream().filter(r -> "Pass".equals(r[2])).count();
        StringBuilder md = new StringBuilder("# Database test report\n\n**" + pass + " / " + REPORT.size() + " passed**\n\n"
                + "| ID | Check | Status | Actual result |\n|---|---|---|---|\n");
        REPORT.sort((x, y) -> x[0].compareTo(y[0]));
        for (String[] r : REPORT) {
            String act = r[3].replace("|", "/").replace("\n", " ");
            md.append("| ").append(r[0]).append(" | ").append(r[1]).append(" | ").append(r[2]).append(" | ")
                    .append(act.length() > 220 ? act.substring(0, 220) : act).append(" |\n");
        }
        Files.createDirectories(Path.of("reports"));
        Files.writeString(Path.of("reports", "db_report.md"), md.toString());
        System.out.println("\n=== Database checks: " + pass + "/" + REPORT.size() + " passed -> reports/db_report.md ===");
    }
}

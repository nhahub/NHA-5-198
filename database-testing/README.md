# Database testing (MySQL / MariaDB)

| File | Purpose |
|---|---|
| `db_checks.sql` | 32 static checks. Each query returns the rows that **break** a rule → PASS = 0 rows. Run them one by one in phpMyAdmin (SQL tab). |
| `automation/src/test/java/opencart/db/DatabaseTests.java` | Runs all 32 checks automatically (TestNG data provider) + 8 transaction checks: places an order through the storefront API, then verifies `oc_cart`, `oc_order`, `oc_order_product`, `oc_order_total`, `oc_coupon_history`, `oc_order_history` and the stock. |

Run from IntelliJ: right-click `automation/testng-db.xml` → Run (or `mvn test -Dsuite=testng-db.xml`).
Report: `automation/reports/db_report.md`.

Areas covered: schema (tables, keys, engine/charset, column sizes), customers (unique e-mail, hashed passwords, addresses,
one default address), orders (orphans, line totals, totals consistency, status history, ownership), coupons (unique codes,
length, usage limit, history), catalogue, admin users/permissions, API key and IP security.

Expected failures (product defects): DB_001 missing table `oc_user_history` (BUG_003), DB_009 customer without a default
address (BUG_009), DB_030 empty permission JSON (BUG_015).

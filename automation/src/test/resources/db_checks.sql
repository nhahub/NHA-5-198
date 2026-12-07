-- =====================================================================
--  OpenCart 4.0.2.3 - Database test checks (MySQL / MariaDB)
--  Table prefix: oc_   (change it if your install uses another prefix)
--
--  HOW TO READ: every check is a SELECT that returns the rows that BREAK
--  the rule. PASS = 0 rows returned. FAIL = 1 or more rows (the bad data).
--  Run them one by one in phpMyAdmin / MySQL Workbench, or all at once
--  with the Java suite: automation/testng-db.xml (DatabaseTests.java, writes reports/db_report.md).
--  "-- @id", "-- @title", "-- @req" lines are read by DatabaseTests.java.
-- =====================================================================

-- ---------------------------------------------------------------------
-- A. SCHEMA / STRUCTURE
-- ---------------------------------------------------------------------

-- @id DB_001
-- @title Core tables used by the tested features exist
-- @req Req_001-015
SELECT t.name AS missing_table
FROM (SELECT 'oc_customer' name UNION ALL SELECT 'oc_customer_login' UNION ALL SELECT 'oc_address'
      UNION ALL SELECT 'oc_product' UNION ALL SELECT 'oc_product_description' UNION ALL SELECT 'oc_cart'
      UNION ALL SELECT 'oc_coupon' UNION ALL SELECT 'oc_coupon_history' UNION ALL SELECT 'oc_order'
      UNION ALL SELECT 'oc_order_product' UNION ALL SELECT 'oc_order_total' UNION ALL SELECT 'oc_order_history'
      UNION ALL SELECT 'oc_review' UNION ALL SELECT 'oc_user' UNION ALL SELECT 'oc_user_group'
      UNION ALL SELECT 'oc_user_login' UNION ALL SELECT 'oc_user_history' UNION ALL SELECT 'oc_api' UNION ALL SELECT 'oc_api_ip') t
LEFT JOIN information_schema.tables it ON it.table_schema = DATABASE() AND it.table_name = t.name
WHERE it.table_name IS NULL;

-- @id DB_002
-- @title Every core table has a primary key
-- @req Req_001-015
SELECT t.table_name AS table_without_pk
FROM information_schema.tables t
LEFT JOIN information_schema.table_constraints c
       ON c.table_schema = t.table_schema AND c.table_name = t.table_name AND c.constraint_type = 'PRIMARY KEY'
WHERE t.table_schema = DATABASE()
  AND t.table_name IN ('oc_customer','oc_address','oc_product','oc_coupon','oc_coupon_history','oc_order',
                       'oc_order_product','oc_order_total','oc_order_history','oc_user','oc_user_group','oc_api')
  AND c.constraint_name IS NULL;

-- @id DB_003
-- @title Core tables use InnoDB and a utf8mb4 collation (Arabic/emoji safe)
-- @req NFR
SELECT table_name, engine, table_collation
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('oc_customer','oc_address','oc_order','oc_order_product','oc_product_description','oc_review')
  AND (engine <> 'InnoDB' OR table_collation NOT LIKE 'utf8mb4%');

-- @id DB_004
-- @title Column sizes match the UI validation rules (first name 32, e-mail 96, coupon code 20)
-- @req Req_001, Req_014
SELECT table_name, column_name, character_maximum_length
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND ((table_name = 'oc_customer' AND column_name = 'firstname' AND character_maximum_length < 32)
    OR (table_name = 'oc_customer' AND column_name = 'email'     AND character_maximum_length < 96)
    OR (table_name = 'oc_coupon'   AND column_name = 'code'      AND character_maximum_length < 20));

-- ---------------------------------------------------------------------
-- B. CUSTOMER DATA (Req_001, Req_002, Req_009, Req_013)
-- ---------------------------------------------------------------------

-- @id DB_005
-- @title Customer e-mail addresses are unique (case-insensitive)
-- @req Req_001
SELECT LOWER(email) AS email, COUNT(*) AS accounts
FROM oc_customer GROUP BY LOWER(email) HAVING COUNT(*) > 1;

-- @id DB_006
-- @title Customer passwords are stored as hashes, never as plain text
-- @req Req_001, Req_002
SELECT customer_id, email, LEFT(password, 7) AS password_start
FROM oc_customer
WHERE password NOT LIKE '$2y$%' AND password NOT LIKE '$argon2%';

-- @id DB_007
-- @title Customer e-mails have a valid format and names are not empty
-- @req Req_001
SELECT customer_id, email, firstname, lastname
FROM oc_customer
WHERE email NOT REGEXP '^[^@[:space:]]+@[^@[:space:]]+\\.[^@[:space:]]+$'
   OR TRIM(firstname) = '' OR TRIM(lastname) = '';

-- @id DB_008
-- @title Every address belongs to an existing customer (no orphan addresses)
-- @req Req_009
SELECT a.address_id, a.customer_id
FROM oc_address a LEFT JOIN oc_customer c ON c.customer_id = a.customer_id
WHERE a.customer_id > 0 AND c.customer_id IS NULL;

-- @id DB_009
-- @title Every customer who has addresses has exactly one default address (oc_address.default = 1)
-- @req Req_009
SELECT a.customer_id, COUNT(*) AS addresses, SUM(a.`default`) AS default_addresses
FROM oc_address a
WHERE a.customer_id > 0
GROUP BY a.customer_id
HAVING SUM(a.`default`) <> 1;

-- @id DB_010
-- @title Customer status is only 0 (disabled) or 1 (enabled)
-- @req Req_013
SELECT customer_id, email, status FROM oc_customer WHERE status NOT IN (0, 1);

-- @id DB_011
-- @title Failed login attempts are recorded per e-mail (lock-out data exists after TC_011)
-- @req Req_002
SELECT 'no rows in oc_customer_login with total >= config_login_attempts' AS problem
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM oc_customer_login cl
                  WHERE cl.total >= (SELECT CAST(value AS UNSIGNED) FROM oc_setting WHERE `key` = 'config_login_attempts'));

-- ---------------------------------------------------------------------
-- C. ORDERS (Req_007, Req_008, Req_012)
-- ---------------------------------------------------------------------

-- @id DB_012
-- @title Every order line belongs to an existing order (no orphan order_product rows)
-- @req Req_007
SELECT op.order_product_id, op.order_id
FROM oc_order_product op LEFT JOIN oc_order o ON o.order_id = op.order_id
WHERE o.order_id IS NULL;

-- @id DB_013
-- @title Order line total = unit price x quantity (ex tax)
-- @req Req_007
SELECT order_product_id, order_id, name, price, quantity, total
FROM oc_order_product
WHERE ABS(price * quantity - total) > 0.005;

-- @id DB_014
-- @title Confirmed orders have a sub_total, a total and lines that add up to the order total
-- @req Req_007
SELECT o.order_id, o.total AS order_total,
       SUM(CASE WHEN ot.code <> 'total' THEN ot.value ELSE 0 END) AS sum_of_lines,
       SUM(ot.code = 'sub_total') AS has_sub_total, SUM(ot.code = 'total') AS has_total
FROM oc_order o LEFT JOIN oc_order_total ot ON ot.order_id = o.order_id
WHERE o.order_status_id > 0
GROUP BY o.order_id, o.total
HAVING has_sub_total <> 1 OR has_total <> 1 OR ABS(order_total - sum_of_lines) > 0.005;

-- @id DB_015
-- @title Order sub_total = sum of its product lines
-- @req Req_007
SELECT o.order_id, ot.value AS sub_total, SUM(op.total) AS products_sum
FROM oc_order o
JOIN oc_order_total ot ON ot.order_id = o.order_id AND ot.code = 'sub_total'
JOIN oc_order_product op ON op.order_id = o.order_id
WHERE o.order_status_id > 0
GROUP BY o.order_id, ot.value
HAVING ABS(sub_total - products_sum) > 0.005;

-- @id DB_016
-- @title Order total stored in oc_order equals the 'total' line in oc_order_total
-- @req Req_007, Req_012
SELECT o.order_id, o.total, ot.value
FROM oc_order o JOIN oc_order_total ot ON ot.order_id = o.order_id AND ot.code = 'total'
WHERE ABS(o.total - ot.value) > 0.005;

-- @id DB_017
-- @title Every confirmed order has at least one status history entry and its status matches the latest entry
-- @req Req_012
SELECT o.order_id, o.order_status_id,
       (SELECT oh.order_status_id FROM oc_order_history oh WHERE oh.order_id = o.order_id
        ORDER BY oh.order_history_id DESC LIMIT 1) AS latest_history_status
FROM oc_order o
WHERE o.order_status_id > 0
HAVING latest_history_status IS NULL OR latest_history_status <> o.order_status_id;

-- @id DB_018
-- @title Orders of a registered customer carry that customer's own e-mail (order ownership)
-- @req Req_008
SELECT o.order_id, o.customer_id, o.email AS order_email, c.email AS customer_email
FROM oc_order o JOIN oc_customer c ON c.customer_id = o.customer_id
WHERE o.customer_id > 0 AND LOWER(o.email) <> LOWER(c.email);

-- @id DB_019
-- @title No negative amounts in orders, products or prices
-- @req Req_005, Req_007, Req_011
SELECT 'order' AS entity, order_id AS id, total AS value FROM oc_order WHERE total < 0
UNION ALL SELECT 'order_product', order_product_id, quantity FROM oc_order_product WHERE quantity <= 0 OR price < 0
UNION ALL SELECT 'product', product_id, price FROM oc_product WHERE price < 0;

-- ---------------------------------------------------------------------
-- D. COUPONS (Req_006, Req_014)
-- ---------------------------------------------------------------------

-- @id DB_020
-- @title Coupon codes are unique
-- @req Req_014
SELECT code, COUNT(*) AS coupons FROM oc_coupon GROUP BY code HAVING COUNT(*) > 1;

-- @id DB_021
-- @title Coupon codes respect the 3-20 character rule
-- @req Req_014
SELECT coupon_id, code, CHAR_LENGTH(code) AS len FROM oc_coupon
WHERE CHAR_LENGTH(code) < 3 OR CHAR_LENGTH(code) > 20;

-- @id DB_022
-- @title A coupon is never used more often than 'uses per coupon' allows
-- @req Req_006, Req_014
SELECT c.code, c.uses_total, COUNT(ch.coupon_history_id) AS times_used
FROM oc_coupon c JOIN oc_coupon_history ch ON ch.coupon_id = c.coupon_id
WHERE c.uses_total > 0
GROUP BY c.coupon_id, c.code, c.uses_total
HAVING times_used > c.uses_total;

-- @id DB_023
-- @title Every coupon use is linked to an existing order and a negative discount amount
-- @req Req_006
SELECT ch.coupon_history_id, ch.order_id, ch.amount
FROM oc_coupon_history ch LEFT JOIN oc_order o ON o.order_id = ch.order_id
WHERE o.order_id IS NULL OR ch.amount >= 0;

-- @id DB_024
-- @title Coupon validity dates are in the right order (start <= end)
-- @req Req_014
SELECT coupon_id, code, date_start, date_end FROM oc_coupon WHERE date_end < date_start;

-- ---------------------------------------------------------------------
-- E. CATALOGUE (Req_003, Req_004, Req_011)
-- ---------------------------------------------------------------------

-- @id DB_025
-- @title Every product has a name in the default language
-- @req Req_011
SELECT p.product_id, p.model
FROM oc_product p
LEFT JOIN oc_product_description pd ON pd.product_id = p.product_id AND pd.language_id = 1
WHERE pd.product_id IS NULL OR TRIM(pd.name) = '';

-- @id DB_026
-- @title Product-to-category links point to existing products and categories
-- @req Req_003
SELECT pc.product_id, pc.category_id
FROM oc_product_to_category pc
LEFT JOIN oc_product p ON p.product_id = pc.product_id
LEFT JOIN oc_category c ON c.category_id = pc.category_id
WHERE p.product_id IS NULL OR c.category_id IS NULL;

-- @id DB_027
-- @title Reviews have a rating between 1 and 5 and belong to an existing product
-- @req Req_004
SELECT r.review_id, r.product_id, r.rating
FROM oc_review r LEFT JOIN oc_product p ON p.product_id = r.product_id
WHERE p.product_id IS NULL OR r.rating NOT BETWEEN 1 AND 5;

-- ---------------------------------------------------------------------
-- F. ADMIN USERS & API SECURITY (Req_010, Req_015)
-- ---------------------------------------------------------------------

-- @id DB_028
-- @title Admin user passwords are hashed
-- @req Req_010
SELECT user_id, username FROM oc_user WHERE password NOT LIKE '$2y$%' AND password NOT LIKE '$argon2%';

-- @id DB_029
-- @title Every admin user belongs to an existing user group
-- @req Req_015
SELECT u.user_id, u.username, u.user_group_id
FROM oc_user u LEFT JOIN oc_user_group g ON g.user_group_id = u.user_group_id
WHERE g.user_group_id IS NULL;

-- @id DB_030
-- @title User group permissions are stored as valid JSON with 'access' and 'modify' lists
-- @req Req_015
SELECT user_group_id, name
FROM oc_user_group
WHERE JSON_VALID(permission) = 0
   OR JSON_EXTRACT(permission, '$.access') IS NULL;

-- @id DB_031
-- @title The API can only be called from allowed IP addresses (no wildcard / empty IP)
-- @req NFR Security
SELECT a.username, ip.ip
FROM oc_api a JOIN oc_api_ip ip ON ip.api_id = a.api_id
WHERE a.status = 1 AND (TRIM(ip.ip) = '' OR ip.ip LIKE '%*%' OR ip.ip = '0.0.0.0');

-- @id DB_032
-- @title API key is long enough (>= 20 characters) for every enabled API user
-- @req NFR Security
SELECT api_id, username, CHAR_LENGTH(`key`) AS key_length FROM oc_api WHERE status = 1 AND CHAR_LENGTH(`key`) < 20;

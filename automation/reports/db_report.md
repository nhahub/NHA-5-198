# Database test report

**37 / 40 passed**

| ID | Check | Status | Actual result |
|---|---|---|---|
| DB_001 | Core tables used by the tested features exist | Fail | 1 row(s) break the rule, e.g. [{missing_table=oc_user_history}] |
| DB_002 | Every core table has a primary key | Pass | 0 rows - rule holds |
| DB_003 | Core tables use InnoDB and a utf8mb4 collation (Arabic/emoji safe) | Pass | 0 rows - rule holds |
| DB_004 | Column sizes match the UI validation rules (first name 32, e-mail 96, coupon code 20) | Pass | 0 rows - rule holds |
| DB_005 | Customer e-mail addresses are unique (case-insensitive) | Pass | 0 rows - rule holds |
| DB_006 | Customer passwords are stored as hashes, never as plain text | Pass | 0 rows - rule holds |
| DB_007 | Customer e-mails have a valid format and names are not empty | Pass | 0 rows - rule holds |
| DB_008 | Every address belongs to an existing customer (no orphan addresses) | Pass | 0 rows - rule holds |
| DB_009 | Every customer who has addresses has exactly one default address (oc_address.default = 1) | Fail | 2 row(s) break the rule, e.g. [{customer_id=23, addresses=1, default_addresses=0}, {customer_id=57, addresses=1, default_addresses=0}] |
| DB_010 | Customer status is only 0 (disabled) or 1 (enabled) | Pass | 0 rows - rule holds |
| DB_011 | Failed login attempts are recorded per e-mail (lock-out data exists after TC_011) | Pass | 0 rows - rule holds |
| DB_012 | Every order line belongs to an existing order (no orphan order_product rows) | Pass | 0 rows - rule holds |
| DB_013 | Order line total = unit price x quantity (ex tax) | Pass | 0 rows - rule holds |
| DB_014 | Confirmed orders have a sub_total, a total and lines that add up to the order total | Pass | 0 rows - rule holds |
| DB_015 | Order sub_total = sum of its product lines | Pass | 0 rows - rule holds |
| DB_016 | Order total stored in oc_order equals the 'total' line in oc_order_total | Pass | 0 rows - rule holds |
| DB_017 | Every confirmed order has at least one status history entry and its status matches the latest entry | Pass | 0 rows - rule holds |
| DB_018 | Orders of a registered customer carry that customer's own e-mail (order ownership) | Pass | 0 rows - rule holds |
| DB_019 | No negative amounts in orders, products or prices | Pass | 0 rows - rule holds |
| DB_020 | Coupon codes are unique | Pass | 0 rows - rule holds |
| DB_021 | Coupon codes respect the 3-20 character rule | Pass | 0 rows - rule holds |
| DB_022 | A coupon is never used more often than 'uses per coupon' allows | Pass | 0 rows - rule holds |
| DB_023 | Every coupon use is linked to an existing order and a negative discount amount | Pass | 0 rows - rule holds |
| DB_024 | Coupon validity dates are in the right order (start <= end) | Pass | 0 rows - rule holds |
| DB_025 | Every product has a name in the default language | Pass | 0 rows - rule holds |
| DB_026 | Product-to-category links point to existing products and categories | Pass | 0 rows - rule holds |
| DB_027 | Reviews have a rating between 1 and 5 and belong to an existing product | Pass | 0 rows - rule holds |
| DB_028 | Admin user passwords are hashed | Pass | 0 rows - rule holds |
| DB_029 | Every admin user belongs to an existing user group | Pass | 0 rows - rule holds |
| DB_030 | User group permissions are stored as valid JSON with 'access' and 'modify' lists | Fail | 1 row(s) break the rule, e.g. [{user_group_id=2, name=Demonstration}] |
| DB_031 | The API can only be called from allowed IP addresses (no wildcard / empty IP) | Pass | 0 rows - rule holds |
| DB_032 | API key is long enough (>= 20 characters) for every enabled API user | Pass | 0 rows - rule holds |
| DB_033 | Adding a product to the cart writes one oc_cart row with the right product and quantity | Pass | oc_cart rows for the API session: [{product_id=40, quantity=2}] |
| DB_034 | A confirmed order is saved in oc_order with the customer e-mail and status Pending (1) | Pass | API answer {"order_id":31,"success":"Success: You have modified orders!","points":0,"commission":"$0.00"}; oc_order row: {email=db.check.1796638690413@testmail.com, order_status_id=1, currency_code=USD, currency_value=1. |
| DB_035 | The order lines in oc_order_product match the cart (iPhone x 2 at 101.00) | Pass | [{name=iPhone, quantity=2, price=101.0000}] |
| DB_036 | oc_order_total holds sub_total 202.00, coupon -20.20 (10%), shipping 5.00, total 186.80 | Pass | stored: {sub_total=202.0, shipping=5.0, coupon=-20.2, total=186.8} |
| DB_037 | The coupon use is recorded once in oc_coupon_history with amount -20.20 | Pass | [{amount=-20.2000}] |
| DB_038 | Product stock (oc_product.quantity) goes down by the ordered quantity | Pass | iPhone stock before 936, after 934 |
| DB_039 | Order creation writes the first oc_order_history entry (status Pending) | Pass | [{order_status_id=1}] |
| DB_040 | The order stores the currency (USD, rate 1.0) and the customer IP used at checkout | Pass | {email=db.check.1796638690413@testmail.com, order_status_id=1, currency_code=USD, currency_value=1.00000000, ip=127.0.0.1} |

-- =====================================================================
--  OpenCart 4.0.2.3 - QA test environment configuration and test data
--  Run ONCE on a fresh install (phpMyAdmin > database > SQL tab, or:
--     mysql -u root -p opencart < test_data.sql )
--  Table prefix: oc_  (change it if you chose another prefix at install)
--  All data is fictional (Test Plan section 5.6).
-- =====================================================================

-- 1) Storefront API: fixed key for the Postman collection + allow local calls
UPDATE oc_api SET `key` = 'DEPI-OCART-QA-API-KEY-2026', status = 1 WHERE username = 'Default';
INSERT INTO oc_api_ip (api_id, ip)
SELECT api_id, '127.0.0.1' FROM oc_api WHERE username = 'Default'
  AND NOT EXISTS (SELECT 1 FROM oc_api_ip WHERE ip = '127.0.0.1');
INSERT INTO oc_api_ip (api_id, ip)
SELECT api_id, '::1' FROM oc_api WHERE username = 'Default'
  AND NOT EXISTS (SELECT 1 FROM oc_api_ip WHERE ip = '::1');

-- 2) Terms & Conditions must be agreed at checkout (TC_056): information page 2
UPDATE oc_setting SET value = '2' WHERE `key` = 'config_checkout_id';

-- 3) E-mails: run enable_mail.sql as well (the Java suite catches the e-mails on 127.0.0.1:1025)

-- 4) Coupons used by TC_044-049, TC_093-096 and the API collection
--    (dates are relative to the test period Dec 2026)
INSERT INTO oc_coupon (name, code, type, discount, logged, shipping, total, date_start, date_end, uses_total, uses_customer, status, date_added) VALUES
('QA 10 percent',  'SAVE10',    'P', 10, 0, 0,   0, '2026-01-01', '2027-12-31', 100, 10, 1, NOW()),
('QA 20 percent',  'SAVE20',    'P', 20, 0, 0,   0, '2026-01-01', '2027-12-31', 100, 10, 1, NOW()),
('QA fixed 20',    'FIX20',     'F', 20, 0, 0, 100, '2026-01-01', '2027-12-31', 100, 10, 1, NOW()),
('QA expired',     'EXPIRED10', 'P', 10, 0, 0,   0, '2025-01-01', '2025-12-31', 100, 10, 1, NOW()),
('QA future',      'FUTURE10',  'P', 10, 0, 0,   0, '2027-06-01', '2027-12-31', 100, 10, 1, NOW()),
('QA one use 10',  'ONCE10',    'P', 10, 0, 0,   0, '2026-01-01', '2027-12-31',   1,  1, 1, NOW()),
('QA disabled',    'OFF10',     'P', 10, 0, 0,   0, '2026-01-01', '2027-12-31', 100, 10, 0, NOW());

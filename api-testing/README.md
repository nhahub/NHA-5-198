# API testing - Postman / Newman

Collection: `OpenCart_API.postman_collection.json` (31 requests, 131 checks) · Environment: `OpenCart_Local.postman_environment.json`

## In Postman
1. Import both files (File > Import).
2. Select the environment **OpenCart Local**; `base_url` is `http://localhost/opencart` (XAMPP); change it if your store is elsewhere.
3. Run the collection with the **Runner**, folders in order (01 -> 06). Request API_003 saves `api_token`; all later requests use it.

## From the command line
```bash
npm install -g newman newman-reporter-htmlextra
newman run OpenCart_API.postman_collection.json -e OpenCart_Local.postman_environment.json \
  -r cli,htmlextra --reporter-htmlextra-export reports/newman_report.html
```

## Coverage

| Folder | Endpoints | What is checked |
|---|---|---|
| 01 Authentication | `api/account/login` | wrong / empty key, valid login + token, calls without or with a fake token |
| 02 Cart | `api/sale/cart`, `cart.add`, `cart.edit`, `cart.remove` | JSON schema, line total = price x qty, Total = sum of lines, unknown product, missing options, quantity 0 |
| 03 Coupons | `api/sale/coupon` | invalid, expired, not started, valid (-10% line) |
| 04 Customer & addresses | `api/sale/customer`, `shipping_address`, `payment_address` | e-mail validation, required fields, optional field handling |
| 05 Methods | `api/sale/shipping_method(.save)`, `payment_method(.save)` | order of calls, Flat Rate 5.00, Cash On Delivery, unknown method |
| 06 Order | `api/sale/order.confirm` | order created, repeat confirm does not duplicate |

Every request also checks: status 200, valid JSON body, response time < 2 s.

Cycle_1 result: 125/131 checks passed - the 6 failures are bugs BUG_010 to BUG_014 (see the workbook).

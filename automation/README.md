# OpenCart 4.0.2.3 - UI automation (Java · Selenium WebDriver · TestNG · Maven)

98 automated tests that execute the **116 workbook test cases**, plus **40 database checks**.
Open this folder in IntelliJ IDEA (File → Open → select the folder with `pom.xml`).

## Structure (Page Object Model)

```
src/test/java/opencart/
├── config/Config.java        URL, admin login, DB, mail port (override with -Dbase.url=... etc.)
├── base/
│   ├── BaseTest.java         opens/closes Chrome per test, second browser, actual-result notes, screenshots
│   ├── TC.java               @TC({"TC_001"}) links a test to its workbook test case(s)
│   └── ResultsListener.java  writes reports/results.json (TC_ID -> Pass/Fail + actual result)
├── pages/                    BasePage + Register, Login, Catalog, Product, Cart, Checkout, Account, Admin
├── utils/
│   ├── Db.java               JDBC helper (checks results in MySQL)
│   ├── Flows.java            add to cart, checkout, place order
│   ├── MailCatcher.java      built-in local SMTP server: catches reset / order e-mails
│   └── TestData.java         unique e-mails per run
├── tests/                    8 test classes, one per area (Registration ... Admin)
└── db/DatabaseTests.java     database testing (src/test/resources/db_checks.sql + order through the API)
testng.xml                    full suite      testng-smoke.xml  smoke only      testng-db.xml  DB only
```

## Before running

1. XAMPP: Apache + MySQL started, OpenCart 4.0.2.3 at `http://localhost/opencart`, `test_data.sql` loaded.
2. E-mail settings loaded (`environment/enable_mail.sql`) - the store sends its e-mails to the built-in mail catcher.
3. Chrome installed (the driver is downloaded automatically).

Defaults (change in `Config.java` or with `-D`): URL `http://localhost/opencart`, admin `admin` / `Admin@123`,
DB `jdbc:mysql://localhost:3306/opencart` user `root`, empty password.

## Run

| What | IntelliJ | Command line |
|---|---|---|
| Everything | Maven panel → Lifecycle → double-click **test** | `mvn test` |
| Smoke suite | right-click `testng-smoke.xml` → Run | `mvn test -Dsuite=testng-smoke.xml` |
| Database checks | right-click `testng-db.xml` → Run | `mvn test -Dsuite=testng-db.xml` |
| One class | right-click e.g. `CouponTests` → Run | `mvn test -Dtest=CouponTests` |
| Without a visible browser | | `mvn test -Dheadless=true` |

The full run takes about 10-15 minutes (one fresh Chrome per test).

## Reports

| File | Content |
|---|---|
| `target/surefire-reports/index.html` | TestNG HTML report (pass/fail per test, errors) |
| `reports/results.json` | per TC_ID: status, actual result observed, screenshot - fills the workbook |
| `reports/screenshots/` | screenshot of every failed test |
| `reports/db_report.md` | database check results |
| `target/mailbox/` | every e-mail the store sent during the run |

## Why some tests fail

A failing test is a **product defect**, linked to a bug in the workbook's Bug_Report sheet, e.g.
`LoginPasswordTests.loginBlockedAfterFailedAttempts` (TC_011) → BUG_001 lock-out bypass,
`ProductCartTests.reviewWithRequiredFields` (TC_035) → BUG_002 reviews cannot be submitted.

## Manual testing tip

When you test by hand with the e-mail settings on, run `MailCatcher` alone (right-click `utils/MailCatcher.java`
→ Run 'MailCatcher.main()') so the store's e-mails have somewhere to go; stop it before running the suite.
Or switch e-mails off with `environment/disable_mail.sql`.

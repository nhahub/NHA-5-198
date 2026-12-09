# OpenCart E-Commerce QA - DEPI Graduation Project (Software Testing Track)

Full test cycle on **OpenCart 4.0.2.3** (storefront + admin panel): static review, manual and automated UI testing
(Java, Selenium WebDriver, TestNG), API testing (Postman) and database testing (SQL).

| | Cycle_1 (7 + 9 Dec 2026) |
|---|---|
| UI test cases | **397 / 416 passed** (95.4%) |
| API requests (Postman / Newman, 131 checks) | **26 / 31 passed** (83.9%) |
| Database checks | **37 / 40 passed** (92.5%) |
| All tests | **460 / 487 passed** (94.5%) |
| Requirement coverage | **27 / 27** (100%) |
| Defects reported | **19** (1 Critical, 6 Major, 10 Minor, 2 Trivial) |

Every failure is a product defect, logged in the workbook `Bug_Report` sheet and in Jira.

## Team

| Member | Role |
|---|---|
| Mohamed Mahmoud Mohamed Ismail | QA Lead / Test Manager, Database Tester |
| Mohamed Hani Mohamed | Functional Tester (storefront + admin) |
| Mohamed Ali Mohamed Ali Elshaer | API Tester + Security/RBAC |
| Eyad Mohamed Mahmoud Abdelaziz | Automation Tester |

## Repository structure

```
docs/                Project proposal, test plan, project documentation, presentation, infographic
test-management/     Testing_Project_OpenCart_v2.xlsx (requirements, user stories, test cases, SIQs, traceability,
                     bugs, API/DB test cases, summary) + jira/ CSV import files
environment/         XAMPP setup guide, test_data.sql, enable_mail.sql / disable_mail.sql
automation/          Maven project (open in IntelliJ): Selenium WebDriver + TestNG, Page Object Model,
                     all 416 test cases (data-driven where a rule has many values) + DatabaseTests (40 DB checks), built-in mail catcher
api-testing/         Postman collection + environment, Newman reports
database-testing/    db_checks.sql (run in phpMyAdmin) - automated by automation/.../db/DatabaseTests.java
run_all.sh           Runs the UI + DB suite (mvn test) and the API collection (newman)
```

## Quick start

1. Set up XAMPP + OpenCart 4.0.2.3 and load the SQL files: [environment/README.md](environment/README.md).
2. Open `automation/` in IntelliJ IDEA → Maven panel → Lifecycle → **test** (or `mvn test`). See [automation/README.md](automation/README.md).
3. Import `api-testing/` into Postman and run the collection, or `newman run ...` ([api-testing/README.md](api-testing/README.md)).

## Jira

Import in this order with Jira's CSV importer (System > External system import > CSV): `jira_1_user_stories.csv` (Story),
`jira_2_test_cases.csv` (Task, label `test-case`), `jira_3_bugs.csv` (Bug).
Files 1-3 hold every item. For a board that already has the first 150 items, import only the 9 Dec additions (US_020-031, TC_117-416, BUG_016-019): `jira_4_new_user_stories.csv`, `jira_5_new_test_cases.csv`, `jira_6_new_bugs.csv`. Map *Summary, Issue Type, Description, Priority, Labels*.

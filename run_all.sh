#!/usr/bin/env bash
# Runs the automated suites: UI + database (Maven/TestNG) and API (Newman).
# Requirements: OpenCart at $OC_BASE_URL, environment/test_data.sql + enable_mail.sql loaded.
set -u
BASE="${OC_BASE_URL:-http://localhost/opencart}"
cd "$(dirname "$0")"

echo "== 1/2 UI automation + database checks (Selenium + TestNG)"
(cd automation && mvn test -Dbase.url="$BASE")

echo "== 2/2 API tests (Postman collection via Newman)"
(cd api-testing && newman run OpenCart_API.postman_collection.json -e OpenCart_Local.postman_environment.json \
   --env-var base_url="$BASE" -r cli,htmlextra,json \
   --reporter-htmlextra-export reports/newman_report.html --reporter-json-export reports/newman_report.json)

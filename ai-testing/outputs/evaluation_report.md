# DeepEval: AI-generated vs team-written test cases

Generator AI: **gemini-3.6-flash** - Judge AI: **gemini-3.5-flash-lite** - metric: DeepEval G-Eval, threshold 0.7 - 2026-12-10 14:01

## Average score per metric

| Metric | TEAM | AI |
|---|---|---|
| AC coverage | 1.00 | 1.00 |
| Clarity & executability | 0.96 | 1.00 |
| Requirement fidelity | 0.98 | 1.00 |

## Per requirement

| Req | Source | Test cases | AC coverage | Clarity & executability | Requirement fidelity |
|---|---|---|---|---|---|
| Req_002 | TEAM | 27 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |
| Req_002 | AI | 10 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |
| Req_005 | TEAM | 8 | 1.00 ✅ | 0.90 ✅ | 0.90 ✅ |
| Req_005 | AI | 7 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |
| Req_006 | TEAM | 6 | 1.00 ✅ | 0.90 ✅ | 1.00 ✅ |
| Req_006 | AI | 7 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |
| Req_007 | TEAM | 12 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |
| Req_007 | AI | 7 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |
| Req_008 | TEAM | 6 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |
| Req_008 | AI | 5 | 1.00 ✅ | 1.00 ✅ | 1.00 ✅ |

## Judge's reasons

### Req_002 - TEAM
- **AC coverage (1.00):** The output fully covers every acceptance criterion from US_002 and US_003. It maps each one to dedicated test cases, such as TC_008 for successful login, TC_011 for temporary blocking after repeated failed attempts, TC_014 for password reset via registered email, and TC_018 and TC_019 for invalid or reused reset links. Furthermore, it appropriately includes boundary and negative cases like empty fields and SQL injection.
- **Clarity & executability (1.00):** The test cases follow all evaluation steps by providing concrete, ordered UI steps, specific test data values instead of placeholders, and fully observable, verifiable expected results for each scenario related to login, logout, and password recovery.
- **Requirement fidelity (1.00):** The test cases closely align with the requirements and acceptance criteria for US_002 and US_003, covering valid login, failed attempts, logout, and password recovery correctly. The expected results are accurate and stay within the scope of the requirements, earning a high score.

### Req_002 - AI
- **AC coverage (1.00):** The actual output covers all eight acceptance criteria across US_002 and US_003 comprehensively. Furthermore, it appropriately includes negative and boundary cases such as wrong passwords, unregistered emails, temporary account blocking after repeated failures, and invalid or already used reset links.
- **Clarity & executability (1.00):** The test cases successfully follow all evaluation steps. They provide concrete, ordered UI steps, use explicit test data values such as john.doe@example.com instead of placeholders, and define clear, observable expected results with precise error messages and route verifications. All requirements from US_002 and US_003 are thoroughly covered without ambiguity.
- **Requirement fidelity (1.00):** The test cases closely align with the requirements and acceptance criteria for login, logout, temporary blocking, and password recovery. The expected results accurately reflect the functionality without inventing unsupported features, and follow the specified criteria.

### Req_005 - TEAM
- **AC coverage (1.00):** All acceptance criteria from US_007 and US_008 are fully covered by the test cases in the actual output, including adding products, updating quantities, removing items, empty cart state, and cart persistence after login. Additionally, appropriate boundary and negative cases like out-of-stock checkout and setting quantity to zero are included, demonstrating complete alignment with the evaluation steps.
- **Clarity & executability (0.90):** The actual output provides concrete and ordered steps, specific test data such as iPhone, and observable expected results that align with the user stories. However, some steps like 'Click Add to Cart' or 'Open a product page' slightly lack navigation details, but overall the test cases are executable and clear.
- **Requirement fidelity (0.90):** The test cases closely align with the provided requirements and acceptance criteria from US_007 and US_008, accurately covering adding products, updating quantities, removing items, empty cart behavior, and cart persistence after login. The expected results correctly reflect the acceptance criteria, though TC_106 introduces a minor logical extension for setting quantity to zero, it remains within standard e-commerce expectations without contradicting the rules.

### Req_005 - AI
- **AC coverage (1.00):** The actual output thoroughly covers all seven acceptance criteria defined across user stories US_007 and US_008. Each criterion is mapped to a dedicated test case (AI_R005_01 through AI_R005_07), including boundary and negative scenarios like out-of-stock validation and empty cart states.
- **Clarity & executability (1.00):** The test cases follow all evaluation steps with concrete, ordered UI steps, specific test data values instead of placeholders, and fully observable expected results covering all requirements from US_007 and US_008 without any ambiguity.
- **Requirement fidelity (1.00):** The test cases closely align with the requirements and acceptance criteria from US_007 and US_008. All seven test cases directly address adding products, changing quantities, out-of-stock validation, removing items, empty cart behavior, and cart persistence after login without inventing unmentioned features or contradicting any criteria.

### Req_006 - TEAM
- **AC coverage (1.00):** The actual output successfully includes test cases covering all six acceptance criteria, including valid percentage coupons, invalid codes, expired codes, usage limits, replacing a single active coupon, and displaying the discount as a separate line. Boundary and negative cases are properly addressed, demonstrating strong alignment with the evaluation steps.
- **Clarity & executability (0.90):** The test cases follow the evaluation steps well by providing concrete and ordered UI steps, using specific test data instead of placeholders, and having observable expected results. Minor improvements could be made to make the error messages match the exact text from the acceptance criteria across all negative test cases, but overall the test cases are well-structured and executable.
- **Requirement fidelity (1.00):** The test cases closely align with all acceptance criteria from US_009, covering valid, invalid, expired, and used-up coupons, single coupon enforcement, and the separate discount line. The expected results correctly reflect the requirements without inventing unauthorized features, yielding a high score.

### Req_006 - AI
- **AC coverage (1.00):** The actual output covers all six acceptance criteria thoroughly, including valid percentage and fixed amount coupons, invalid codes, expired or not-yet-started coupons, usage limits, and single-coupon replacement behavior. All boundary and negative cases specified in the input are successfully verified by corresponding test cases.
- **Clarity & executability (1.00):** The test cases are exceptionally well-written, containing concrete, ordered UI steps, specific test data (such as MacBook priced at $602.00 and coupon codes like SAVE10), and fully observable expected results that directly align with the requirements and acceptance criteria.
- **Requirement fidelity (1.00):** The test cases closely align with the requirements and acceptance criteria, covering valid percentage/fixed coupons, invalid codes, expired and not-yet-started coupons, usage limits, and single-coupon replacement correctly without inventing unsupported features.

### Req_007 - TEAM
- **AC coverage (1.00):** The actual output covers all acceptance criteria from US_010 and US_011 successfully, including guest and registered checkouts, mandatory fields, error handling, shipping and payment methods, terms and conditions, order summary, success page, cart reset, confirmation email, and order history.
- **Clarity & executability (1.00):** The test cases follow concrete, ordered UI steps, use specific test data instead of placeholders, and provide observable and verifiable expected results for both guest and registered checkouts, aligning closely with all evaluation steps.
- **Requirement fidelity (1.00):** The test cases closely adhere to the requirements and acceptance criteria for US_010 and US_011, covering guest and registered checkouts, mandatory fields, payment/shipping options, order summaries, cart resets, confirmation emails, and order history correctly without inventing extraneous rules.

### Req_007 - AI
- **AC coverage (1.00):** The actual output covers all acceptance criteria from both US_010 and US_011, including guest and registered checkouts, mandatory fields, saved addresses, missing/invalid fields, payment/shipping methods, terms and conditions, order summary calculations, order confirmation page, cart reset, e-mail notification, and order history restrictions for guests versus registered customers. Boundary and negative cases such as missing required fields, invalid email format, and unchecked terms and conditions are all thoroughly addressed.
- **Clarity & executability (1.00):** The actual output thoroughly covers all evaluation steps. Each test case provides concrete, ordered UI steps, uses specific test data instead of placeholders, and details observable and verifiable expected results such as error messages, page titles, and cart counts. Additionally, preconditions are well-defined and cover guest and registered checkouts, validations, terms and conditions, order summaries, and post-order behaviors.
- **Requirement fidelity (1.00):** The test cases closely align with the provided requirements and acceptance criteria for US_010 and US_011. They comprehensively cover guest and registered checkouts, mandatory fields, validation errors for missing fields and invalid emails, terms and conditions enforcement, order summary calculations, cart resets, and order history rules without inventing any unsupported features.

### Req_008 - TEAM
- **AC coverage (1.00):** The actual output covers all five acceptance criteria and successfully includes the negative, boundary, and security test cases as required by the criteria, such as unauthorized URL tampering, not-logged-in redirection, and empty order history states.
- **Clarity & executability (1.00):** The test cases follow all evaluation steps successfully. They provide concrete, ordered UI steps, utilize specific test data rather than vague placeholders, and define observable expected results that directly map to the acceptance criteria. Additionally, preconditions are well-defined and cover security requirements such as unauthorized URL manipulation and login redirects.
- **Requirement fidelity (1.00):** The test cases closely align with the security requirements and acceptance criteria, covering order isolation, details view, URL manipulation protection, login redirection, and empty history states without inventing any unsupported features.

### Req_008 - AI
- **AC coverage (1.00):** The actual output covers all five acceptance criteria provided in the input, including the order history listing, order details view, URL manipulation security check, guest redirection, and the empty state for customers without orders. Negative and boundary cases are properly addressed, demonstrating complete alignment with the evaluation steps.
- **Clarity & executability (1.00):** The test cases are extremely well-written, containing concrete, ordered UI steps, specific test data without placeholders like john.doe@example.com and specific passwords, and fully observable expected results covering all acceptance criteria successfully without ambiguity.
- **Requirement fidelity (1.00):** The test cases closely align with all five acceptance criteria for US_012 and the security requirement Req_008. The expected results correctly verify column headers, order details, security URL manipulation resulting in 'Order could not be found!', guest redirection to the login page, and the empty state message for new customers without inventing any unmentioned features.

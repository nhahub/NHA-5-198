# Human review: AI test cases vs. what OpenCart really does

The judge (DeepEval G-Eval) compares **text with text**: requirement vs. test case. It never runs anything.
So the team did one more check: each AI expected result was compared with the **actual result our own
automated tests recorded** on OpenCart 4.0.2.3 (`automation/reports/results.json`, run of 2026-12-10).
The AI test cases themselves were **not executed** - this is a desk check against recorded behaviour.

## 1. The AI cases would have found 4 of our known bugs

| AI case | AI expects | OpenCart really does (our TC) | Bug it would catch |
|---|---|---|---|
| AI_R005_02 | MacBook x 2 -> line total $1,204.00 | line total wrong when a fixed tax applies and qty > 1 (TC_038) | BUG_004 |
| AI_R005_04 | iPhone x 3 -> line total $369.60 | line total shows 365.6 (TC_040) | BUG_004 |
| AI_R002_06 | "An email with a confirmation link has been sent..." | "Success: Your password has been successfully updated." (TC_014) | BUG_006 |
| AI_R007_02 | saved address is auto-selected | "--- Please Select ---" is pre-selected (TC_051) | BUG_007 |
| AI_R007_05 | "Warning: You must agree to the Terms & Conditions!" | no warning, button only disabled (TC_056) | BUG_008 |

## 2. But several expected results are invented - they would cause false failures

| AI case | AI expects | OpenCart really shows (our TC) |
|---|---|---|
| AI_R008_03 | "Order could not be found!" and URL `account/order/info` | "The page you requested cannot be found!"; 4.0.2.3 uses `account/order.info` (TC_064) |
| AI_R002_07 | "...not found in our records, please try again!" | "Warning: The E-Mail Address was not found in our records!" (TC_015) |
| AI_R002_10 | "Warning: Password reset link is invalid..." and route `forgotten\|reset` | "Password reset code is invalid or was used previously!" (TC_018) |
| AI_R007_06 | Canon EOS 5D costs $100.00 | Canon EOS 5D costs $98.00 in the store (TC_307) |
| AI_R005_04 | cart sub-total $369.60 | sub-total is shown ex tax: $303.00; only the Total is $369.60 (TC_040) |

The judge gave all of these **1.00 for "Requirement fidelity"** - it cannot know the real messages.

## 3. And it would miss our Critical bug

AI_R002_04 (login lock-out) checks only the warning message. OpenCart does show the message - but it
also logs the customer in (BUG_001, Critical, TC_011). Our test checks the session as well; the AI case
would **pass** and miss the most serious defect of the project.

## 4. The judge is not consistent either

The same 27 team test cases for Req_002 got **0.50** for "Requirement fidelity" from one judge model
(gemini-3.7-flash, reason: lock-out limits and exact messages "invented") and **1.00** from another
(gemini-3.5-flash-lite). Those "invented" details are exactly what we observed when we ran OpenCart.
Final scores use one judge for everything (gemini-3.5-flash-lite).

## Conclusion

- AI is useful for **fast first drafts**: 36 cases in minutes, every acceptance criterion covered, and some
  expectations that match real bugs.
- AI expected results must be **verified against the real application** - messages, prices and routes were
  invented, and the most critical bug would be missed.
- An LLM judge measures how good test cases **look**, not whether they are **true**. Execution found our 19 bugs.

# AI-assisted test design, evaluated with DeepEval

An experiment added on top of the main project: **can an AI model write useful test cases for our
requirements, and how do they compare with the test cases we wrote ourselves?**

| Step | Script | What happens |
|---|---|---|
| 1 | `1_generate.py` | A **generator AI** (Gemini) reads 5 of our requirements (Req_002, 005, 006, 007, 008) with their user stories and acceptance criteria, and writes test cases. It never sees our own test cases. |
| 2 | `2_evaluate.py` | **DeepEval** scores both sets - the team's cases from the workbook and the AI's cases - with a **second AI as the judge** (a different Gemini model), using three G-Eval metrics. |

Metrics (DeepEval G-Eval, score 0-1, pass threshold 0.7):

1. **AC coverage** - every acceptance criterion has a test case; negative and boundary cases are present.
2. **Clarity & executability** - concrete steps, specific test data, observable expected results.
3. **Requirement fidelity** - expected results agree with the requirement; nothing invented.

Results: `outputs/evaluation_report.md` (summary + the judge's reasons), `outputs/evaluation.csv`,
`outputs/ai_test_cases.md` (what the AI wrote).

**Important:** the AI-generated test cases are *not* part of our 416 executed test cases and were not run
against OpenCart. They are reviewed by the team and used only for this comparison. An LLM judge is
itself an AI and can be wrong - the scores are an opinion with reasons, not a ground truth.

## Results (10 Dec 2026)

Generator **gemini-3.6-flash**, judge **gemini-3.5-flash-lite** (one judge for all scores).

| Metric (average of 5 requirements) | TEAM (59 cases) | AI (36 cases) |
|---|---|---|
| AC coverage | 1.00 | 1.00 |
| Clarity & executability | 0.96 | 1.00 |
| Requirement fidelity | 0.98 | 1.00 |

The scores alone say "AI wins". The [human review](outputs/human_review.md) says more: the AI cases would have caught
BUG_004, 006, 007 and 008, but several expected messages, routes and a price are invented (false failures if run), the
lock-out case would miss the Critical BUG_001, and the same team test cases got 0.50 from one judge model and 1.00 from
another. **AI is a good first-draft assistant; expected results must be verified against the real application.**

## Run it

```
cd ai-testing
pip install -r requirements.txt
copy .env.example .env          (then put your Gemini API key in .env - never commit it)
python 1_generate.py
python 2_evaluate.py
```

The free Gemini tier allows only a few requests per minute; the scripts wait and retry automatically
(about 35 requests in total, 5-10 minutes).

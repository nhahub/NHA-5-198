"""Step 2 - DeepEval scores both test case sets with a second AI model as the judge.

For each of the 5 requirements there are two candidates:
  - TEAM : our own test cases from the workbook (written and executed by us)
  - AI   : the test cases from step 1
Each one is a DeepEval LLMTestCase (input = requirement + acceptance criteria, actual_output = test cases)
and is scored by three G-Eval metrics (0.0 - 1.0, pass threshold 0.7):
  1. Acceptance-criteria coverage
  2. Clarity and executability
  3. Requirement fidelity (no invented behaviour, expected results match the requirement)
Output: outputs/evaluation.json, outputs/evaluation.csv, outputs/evaluation_report.md
"""
import csv
import inspect
import json
import sys
import os
import time
from datetime import datetime

from deepeval.metrics import GEval
from deepeval.models import GeminiModel
from deepeval.test_case import LLMTestCase

try:  # deepeval 4.x name; older versions call it LLMTestCaseParams
    from deepeval.test_case import SingleTurnParams as P
except ImportError:  # pragma: no cover
    from deepeval.test_case import LLMTestCaseParams as P

from common import OUTPUTS, call_with_retry, format_cases, format_requirement, load_env, load_requirements

THRESHOLD = 0.7

METRICS = {
    "AC coverage": [
        "List every acceptance criterion in the input.",
        "For each criterion, check whether at least one test case in the actual output verifies it.",
        "Check that negative and boundary cases are included where the criteria imply them (invalid data, limits, missing fields).",
        "Score high only if every criterion is covered; lower the score for each criterion that has no test case.",
    ],
    "Clarity & executability": [
        "Check that each test case has concrete, ordered UI steps a tester can follow without guessing.",
        "Check that test data uses specific values instead of placeholders.",
        "Check that every expected result is observable and verifiable (a message, a page, a value), not vague.",
        "Lower the score for test cases that are ambiguous, missing preconditions or impossible to execute as written.",
    ],
    "Requirement fidelity": [
        "Check that every expected result agrees with the requirement and acceptance criteria in the input.",
        "Penalise test cases that invent features, rules or messages the requirement does not mention.",
        "Penalise test cases whose expected result contradicts an acceptance criterion.",
        "Score high when the test cases stay within the requirement and their expected results are correct.",
    ],
}


def make_judge(name):
    """DeepEval versions differ: newer ones take model=, older ones model_name=. A wrong keyword is silently
    ignored and DeepEval falls back to its default Gemini model - so check which model we really got."""
    params = inspect.signature(GeminiModel.__init__).parameters
    key = "model" if "model" in params else "model_name"
    judge = GeminiModel(**{key: name}, api_key=os.environ["GOOGLE_API_KEY"], temperature=0)
    real = getattr(judge, "name", None) or getattr(judge, "model_name", None)
    if real != name:
        sys.exit(f"DeepEval is using {real} instead of {name} - stop, the judge must be the model we chose.")
    return judge


def main():
    load_env()
    gen = json.loads((OUTPUTS / "ai_test_cases.json").read_text(encoding="utf-8"))
    # JUDGE_MODEL may list several models (comma-separated): when the free daily quota of one runs out,
    # the next one continues. Every score records which judge gave it.
    judges = [j.strip() for j in (os.environ.get("JUDGE_MODEL") or gen["judge_model"]).split(",") if j.strip()]
    judges = [j for j in judges if j != gen["generator_model"]]
    if not judges:
        sys.exit("The judge must be a different model from the generator - set JUDGE_MODEL in .env")
    current = 0
    judge = make_judge(judges[0])
    print(f"Generator: {gen['generator_model']}   |   Judge: {judges[0]}\n")
    ai_by_req = {r["req_id"]: r["ai_test_cases"] for r in gen["requirements"]}

    # scores already done by an earlier (interrupted) run are kept, so a re-run only does the missing ones
    partial_file = OUTPUTS / "evaluation_partial.json"
    done = json.loads(partial_file.read_text(encoding="utf-8")) if partial_file.exists() else {}
    if done:
        print(f"Resuming: {sum(len([k for k in v if k in METRICS]) for v in done.values())} scores already done\n")
    rows = []
    for r in load_requirements():
        rid = r["req_id"]
        for source, cases in (("TEAM", r["team_test_cases"]), ("AI", ai_by_req.get(rid, []))):
            tc = LLMTestCase(input=format_requirement(r), actual_output=format_cases(cases))
            row = done.get(f"{rid}|{source}") or {"req_id": rid, "source": source, "test_cases": len(cases)}
            for name, steps in METRICS.items():
                if name in row:
                    print(f"{rid} {source:4} {name:25} {row[name]:.2f} (from earlier run)")
                    continue
                print(f"{rid} {source:4} {name:25} judging ...", end="\r", flush=True)
                while True:
                    metric = GEval(name=name, evaluation_steps=steps, model=judge, threshold=THRESHOLD,
                                   evaluation_params=[P.INPUT, P.ACTUAL_OUTPUT], async_mode=False)
                    try:
                        call_with_retry(lambda: metric.measure(tc), f"{rid} {source} {name}")
                        break
                    except Exception as e:  # noqa: BLE001
                        if "PerDay" not in str(e) and "per day" not in str(e):
                            raise
                        print(f"\n   Daily free quota of {judges[current]} is used up.")
                        current += 1
                        if current >= len(judges):
                            sys.exit("No judge model left for today. The scores so far are saved - add another model "
                                     "to JUDGE_MODEL in .env (comma-separated) and run again to continue.")
                        judge = make_judge(judges[current])
                        print(f"   Continuing with judge {judges[current]}\n")
                row[name + " judge"] = judges[current]
                row[name] = round(metric.score, 2)
                row[name + " reason"] = metric.reason
                print(f"{rid} {source:4} {name:25} {metric.score:.2f} {'PASS' if metric.score >= THRESHOLD else 'FAIL'}")
                done[f"{rid}|{source}"] = row
                partial_file.write_text(json.dumps(done, indent=2, ensure_ascii=False), encoding="utf-8")
                time.sleep(4)
            rows.append(row)

    names = list(METRICS)
    used = sorted({x[n + " judge"] for x in rows for n in names if x.get(n + " judge")})
    judge_name = ", ".join(used)
    with open(OUTPUTS / "evaluation.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["Req_ID", "Source", "Test cases", *names, *[n + " - judge's reason" for n in names]])
        for x in rows:
            w.writerow([x["req_id"], x["source"], x["test_cases"], *[x[n] for n in names], *[x[n + " reason"] for n in names]])
    (OUTPUTS / "evaluation.json").write_text(json.dumps(
        {"evaluated_at": datetime.now().isoformat(timespec="seconds"), "generator_model": gen["generator_model"],
         "judge_model": judge_name, "threshold": THRESHOLD, "rows": rows}, indent=2, ensure_ascii=False), encoding="utf-8")

    def avg(src, n):
        v = [x[n] for x in rows if x["source"] == src]
        return sum(v) / len(v) if v else 0

    md = ["# DeepEval: AI-generated vs team-written test cases", "",
          f"Generator AI: **{gen['generator_model']}** - Judge AI: **{judge_name}** - "
          f"metric: DeepEval G-Eval, threshold {THRESHOLD} - {datetime.now():%Y-%m-%d %H:%M}", "",
          "## Average score per metric", "", "| Metric | TEAM | AI |", "|---|---|---|"]
    for n in names:
        md.append(f"| {n} | {avg('TEAM', n):.2f} | {avg('AI', n):.2f} |")
    md += ["", "## Per requirement", "", "| Req | Source | Test cases | " + " | ".join(names) + " |",
           "|---|---|---|" + "---|" * len(names)]
    for x in rows:
        md.append(f"| {x['req_id']} | {x['source']} | {x['test_cases']} | " + " | ".join(
            f"{x[n]:.2f} {'✅' if x[n] >= THRESHOLD else '❌'}" for n in names) + " |")
    md += ["", "## Judge's reasons", ""]
    for x in rows:
        md.append(f"### {x['req_id']} - {x['source']}")
        for n in names:
            md.append(f"- **{n} ({x[n]:.2f}):** {x[n + ' reason']}")
        md.append("")
    (OUTPUTS / "evaluation_report.md").write_text("\n".join(md), encoding="utf-8")

    print("\nAverage   TEAM   AI")
    for n in names:
        print(f"{n:25} {avg('TEAM', n):.2f}   {avg('AI', n):.2f}")
    partial_file.unlink(missing_ok=True)
    print("\nSaved outputs/evaluation_report.md, evaluation.csv, evaluation.json")


if __name__ == "__main__":
    main()

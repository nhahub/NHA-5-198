"""Step 1 - an AI model (Gemini) writes test cases for 5 of our requirements.

Input : inputs/requirements.json  (requirement + user stories + acceptance criteria, taken from the workbook)
Output: outputs/ai_test_cases.json and outputs/ai_test_cases.md
The AI sees only the requirement text - never our own test cases - so the comparison in step 2 is fair.
"""
import json
import time
from datetime import datetime

from google.genai import types

from common import OUTPUTS, call_with_retry, client, format_requirement, load_requirements, pick_models

PROMPT = """You are a senior QA engineer. Write manual functional test cases for the web shop
OpenCart 4.0.2.3 (storefront + admin panel) for the requirement below.

Rules:
- Cover every acceptance criterion with at least one test case.
- Include positive, negative and boundary cases where they make sense.
- Steps must be concrete UI actions; test data must be specific values; the expected result must be observable.
- Do not invent features that the requirement does not mention.
- Number the test cases AI_{req}_01, AI_{req}_02, ...

Return only JSON: a list of objects with the keys
"id", "title", "preconditions", "steps", "test_data", "expected".

Requirement:
{text}
"""


def main():
    c = client()
    gen_model, judge_model = pick_models(c)
    print(f"Generator model: {gen_model}   |   Judge model (step 2): {judge_model}")
    result = {"generated_at": datetime.now().isoformat(timespec="seconds"), "generator_model": gen_model,
              "judge_model": judge_model, "requirements": []}
    md = [f"# AI-generated test cases\n\nGenerator: **{gen_model}** - {result['generated_at']}\n"
          "These cases were written by an AI model and are **not** part of the executed test suite.\n"]
    for r in load_requirements():
        rid = r["req_id"]
        print(f"{rid}: asking {gen_model} to write test cases (can take 1-2 minutes) ...", flush=True)
        prompt = PROMPT.replace("{req}", rid.replace("Req_", "R")).replace("{text}", format_requirement(r))
        resp = call_with_retry(lambda: c.models.generate_content(
            model=gen_model, contents=prompt,
            config=types.GenerateContentConfig(temperature=0.2, response_mime_type="application/json")), rid)
        text = resp.text.strip()
        if text.startswith("```"):
            text = text.strip("`").split("\n", 1)[1]
        cases = json.loads(text)
        for t in cases:
            for k in ("steps", "test_data", "preconditions", "expected"):
                if isinstance(t.get(k), list):
                    t[k] = "\n".join(str(x) for x in t[k])
                elif isinstance(t.get(k), dict):
                    t[k] = "; ".join(f"{a}: {b}" for a, b in t[k].items())
        result["requirements"].append({"req_id": rid, "ai_test_cases": cases})
        print(f"{rid}: AI wrote {len(cases)} test cases (team has {len(r['team_test_cases'])})")
        md.append(f"\n## {rid} - {r['requirement']}\n")
        for t in cases:
            md.append(f"**{t.get('id')} - {t.get('title')}**  \nPreconditions: {t.get('preconditions')}  \n"
                      f"Steps: {t.get('steps')}  \nTest data: {t.get('test_data')}  \nExpected: {t.get('expected')}\n")
        time.sleep(5)
    (OUTPUTS / "ai_test_cases.json").write_text(json.dumps(result, indent=2, ensure_ascii=False), encoding="utf-8")
    (OUTPUTS / "ai_test_cases.md").write_text("\n".join(md), encoding="utf-8")
    print("\nSaved outputs/ai_test_cases.json and outputs/ai_test_cases.md")


if __name__ == "__main__":
    main()

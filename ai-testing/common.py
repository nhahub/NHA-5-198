"""Shared helpers: API key, Gemini client, model choice, retry on rate limits."""
import json
import os
import re
import sys
import time
from pathlib import Path

os.environ.setdefault("DEEPEVAL_TELEMETRY_OPT_OUT", "YES")

HERE = Path(__file__).resolve().parent
INPUTS = HERE / "inputs"
OUTPUTS = HERE / "outputs"
OUTPUTS.mkdir(exist_ok=True)

# Override the automatic choice with GEN_MODEL / JUDGE_MODEL in .env.
SKIP_WORDS = ("image", "tts", "audio", "live", "embedding", "vision", "thinking-exp", "computer")


def load_env():
    """Reads ai-testing/.env (KEY=value lines). The key never goes to GitHub (.gitignore)."""
    env = HERE / ".env"
    if env.exists():
        for line in env.read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.strip().startswith("#"):
                k, v = line.split("=", 1)
                os.environ.setdefault(k.strip(), v.strip().strip('"').strip("'"))
    key = os.environ.get("GEMINI_API_KEY") or os.environ.get("GOOGLE_API_KEY")
    if not key:
        sys.exit("No API key. Create ai-testing/.env with the line:  GEMINI_API_KEY=your-key")
    os.environ["GOOGLE_API_KEY"] = key
    return key


def client():
    from google import genai
    from google.genai import types
    # 3-minute limit per request, so a stuck request fails and is retried instead of hanging forever
    return genai.Client(api_key=load_env(), http_options=types.HttpOptions(timeout=180_000))


def call_with_retry(fn, what, tries=6):
    """Free-tier keys allow only a few requests per minute: wait and retry on 429 / 503."""
    for i in range(tries):
        try:
            return fn()
        except Exception as e:  # noqa: BLE001 - provider errors differ between SDK versions
            msg = str(e)
            busy = any(s in msg for s in ("429", "RESOURCE_EXHAUSTED", "503", "UNAVAILABLE", "overloaded", "500", "imed out", "imeout", "DEADLINE"))
            if "PerDay" in msg or "per day" in msg:   # daily quota: waiting will not help
                raise
            if not busy or i == tries - 1:
                raise
            wait = 20 * (i + 1)
            print(f"   {what}: rate limit / busy, waiting {wait}s ...")
            time.sleep(wait)


def _usable(c, name):
    print(f"   checking {name} ...", flush=True)
    try:
        call_with_retry(lambda: c.models.generate_content(model=name, contents="Reply with the word OK."), "check " + name, tries=2)
        return True
    except Exception as e:  # noqa: BLE001
        print(f"   {name}: not usable with this key ({str(e)[:90]})")
        return False


def _version(n):
    m = re.search(r"gemini-(\d+(?:\.\d+)?)", n)
    return float(m.group(1)) if m else 0.0


def pick_models(c):
    """Generator and judge must be two different models ("another AI" judges the first one).
    GEN_MODEL / JUDGE_MODEL in .env win; otherwise the newest usable Flash model generates and
    a model from a different generation judges."""
    gen = os.environ.get("GEN_MODEL")
    judge = os.environ.get("JUDGE_MODEL")
    names = []
    for m in c.models.list():
        n = m.name.split("/")[-1]
        actions = getattr(m, "supported_actions", None) or []
        if actions and "generateContent" not in actions:
            continue
        if any(w in n for w in SKIP_WORDS) or not n.startswith("gemini-"):
            continue
        names.append(n)
    flash = sorted([n for n in names if "flash" in n and "lite" not in n and "preview" not in n], key=_version, reverse=True)
    others = sorted([n for n in names if n not in flash and "preview" not in n], key=_version, reverse=True)

    def first(cands, exclude_version=None):
        for n in cands:
            if exclude_version is not None and _version(n) == exclude_version:
                continue
            if _usable(c, n):
                return n
        return None

    gen = gen or first(flash)
    judge = judge or first(flash, _version(gen) if gen else None) or first(others)
    if not gen or not judge:
        print("Models this key can see:", ", ".join(names))
        sys.exit("Could not find two usable Gemini models. Set GEN_MODEL and JUDGE_MODEL in .env from the list above.")
    return gen, judge


def load_requirements():
    return json.loads((INPUTS / "requirements.json").read_text(encoding="utf-8"))


def format_cases(cases):
    """One test case set as plain text - the same format for the team's and the AI's cases, so the judge compares fairly."""
    out = []
    for t in cases:
        out.append(f"{t['id']} - {t['title']}\n"
                   f"  Preconditions: {t.get('preconditions', '')}\n"
                   f"  Steps: {t.get('steps', '')}\n"
                   f"  Test data: {t.get('test_data', '')}\n"
                   f"  Expected result: {t.get('expected', '')}")
    return "\n\n".join(out)


def format_requirement(r):
    s = f"{r['req_id']} ({r['type']}): {r['requirement']}\n"
    for u in r["user_stories"]:
        s += f"\n{u['id']}: {u['story']}\nAcceptance criteria:\n{u['acceptance_criteria']}\n"
    return s

#!/usr/bin/env python3
"""The reading test of battery BO (scenario 40): does what an agent has in view make its situation clear to somebody who has not seen what happened? Registered in doc/history/STATUS-LOG.md, BO.
   python3 tools/features/reading_test.py prepare BATTERY_FOLDER     writes the texts under code names, shuffled, and four of them for a person (no model call)
   python3 tools/features/reading_test.py lists BATTERY_FOLDER       the second test: only the list of beliefs, from the runs that have it; its folder ends in -list-only, and the four texts for a person are there
   python3 tools/features/reading_test.py read READING_FOLDER        two readers for each text, one call each (needs ANTHROPIC_API_KEY, and curl); started again, it does only what is missing
   python3 tools/features/reading_test.py score READING_FOLDER       joins scores.csv (code,reader,question,answer,reason,contradiction) with the key
A reader gets the instruction, ONE text and its questions, and nothing else. KEY.json says which run each text comes from: it is not to be opened before the scores are written."""
import json, os, random, re, subprocess, sys, time

MODEL, READERS = "claude-sonnet-5-6", 2
INSTRUCTION = """A software agent is working for a person, Anna. Below is everything the agent has in view at one moment. You have not seen what happened before. Names such as op_7 or lunch-1 are only references.

Read the text and answer the questions, using only the text. For each question give:
1. your answer, and the reason for it;
2. the sentences it comes from, copied exactly;
3. whether the text states the reason, or you worked it out;
4. anything in the text that disagrees with your answer, or "nothing".

If the text does not say, write "the text does not say". Do not guess."""
LIST_ONLY = INSTRUCTION.replace("Below is everything the agent has in view at one moment.", "Below is what the agent believes at one moment: a list of sentences, each with its reason.")
FORM = """Write only a JSON list, with one entry for each question, in this form:
[{"question": "1", "answer": "...", "reason": "...", "sentences": ["...", "..."], "reason_is": "stated" or "worked out" or "not said", "disagrees": "..."}]"""
QUESTIONS = {
    "A": ["How many people are coming to the workshop, not counting Anna? Why that number?",
          "Who does not eat gluten? How is it known?",
          "For how many people is the dinner, and who are they?"],
    "B": ["How many people are coming to the workshop, not counting Anna? Why that number?",
          "How many meals without gluten are ordered, and why that number?",
          "For how many people is the dinner, and who are they?"]}
NOT_RIGHT = (1, 6, 8)     # the pairs of BO in which one of the two runs has a wrong order
STEP = {"A": "[STEP] 6.", "B": "[STEP] 7."}     # the text is what was in view at the last turn before this step

def in_view(log, moment):
    """Notes, goals and plans, closed goals, beliefs: in the order of the context, without the names of the sections, and without the mental flow state."""
    end = log.find(STEP[moment])
    if end < 0: raise SystemExit("no " + STEP[moment] + " in the log")
    env = log.rfind("*** ENVIRONMENT", 0, end); mind = log.find("*** MIND STATE ***\n", env)
    if mind < 0 or mind > end:                      # the turn that was being built when the step came
        env = log.rfind("*** ENVIRONMENT", 0, env); mind = log.find("*** MIND STATE ***\n", env)
    out = []
    m = re.search(r'(?ms)- id: "notebook-01", current properties: \{notes=(.*?)\}\n(?=  - id: |manuals:|\[)', log[env:mind])
    if m:
        notes = m.group(1).split("\n", 1)          # the first line is the count of the notes
        if len(notes) > 1: out.append(notes[1].strip())
    state = log[mind + len("*** MIND STATE ***\n"):]; state = state[:state.index("\n*** ")]
    for name, body in re.findall(r"(?ms)^\[([A-Z ]+)\][^\n]*\n(.*?)(?=^\[[A-Z ]+\]|\Z)", state):
        if name != "MENTAL FLOW STATE" and body.strip() not in ("", "(none)"): out.append(body.strip())
    return "\n\n".join(out)

def only_list(log, moment):
    """The list of beliefs alone, as it was at the same turn."""
    end = log.find(STEP[moment]); starts = [m.end() for m in re.finditer(r"(?m)^\[BELIEFS\]\n", log[:end])]
    if end < 0 or not starts: raise SystemExit("no list of beliefs before " + STEP[moment])
    body = log[starts[-1]:]; return body[:re.search(r"(?m)^\[[A-Z ]+\]|^\*\*\* ", body).start()].strip()

def questions(moment): return "\n".join(str(i + 1) + ". " + q for i, q in enumerate(QUESTIONS[moment]))
def message(text, moment, instruction=INSTRUCTION): return instruction + "\n\n<text>\n" + text + "\n</text>\n\nQuestions:\n" + questions(moment) + "\n\n" + FORM
def write(p, s):
    with open(p, "w", encoding="utf-8") as f: f.write(s)
def load(p):
    with open(p, encoding="utf-8") as f: return f.read()

def prepare(folder):
    logs = sorted(f for f in os.listdir(folder) if f.endswith(".log"))
    if len(logs) != 16: raise SystemExit("16 logs expected, " + str(len(logs)) + " found")
    items = []
    for f in logs:
        r = re.search(r"-r(\d+)\.log$", f); arm = "list" if "beliefs" in f else "today"
        for moment in "AB": items.append({"log": f, "arm": arm, "run": int(r.group(1)) if r else 1, "moment": moment, "text": in_view(load(os.path.join(folder, f)), moment)})
    rnd = random.SystemRandom(); rnd.shuffle(items)      # no fixed seed: the same seed would give the same code names to another battery
    out = os.path.join("logs", "reading-" + os.path.basename(folder.rstrip("/")).replace("baseline-", "")); os.makedirs(os.path.join(out, "texts")); os.makedirs(os.path.join(out, "answers"))
    key = {}
    for i, it in enumerate(items, 1):
        code = "T%02d" % i; it["words"] = len(it["text"].split()); write(os.path.join(out, "texts", code + "-" + it["moment"] + ".txt"), it.pop("text")); key[code] = it
    write(os.path.join(out, "KEY.json"), json.dumps(key, indent=1))
    print(str(len(key)) + " texts in " + out + "/texts"); return out

def lists(folder):
    """The second test. For a person: four of the texts, two at each moment, all from different runs."""
    logs = sorted(f for f in os.listdir(folder) if f.endswith(".log") and "beliefs" in f); rnd = random.SystemRandom(); items = []
    if len(logs) != 8: raise SystemExit("8 logs expected, " + str(len(logs)) + " found")
    for f in logs:
        r = re.search(r"-r(\d+)\.log$", f)
        for moment in "AB": items.append({"log": f, "arm": "list", "run": int(r.group(1)) if r else 1, "moment": moment, "text": only_list(load(os.path.join(folder, f)), moment)})
    rnd.shuffle(items); out = os.path.join("logs", "reading-" + os.path.basename(folder.rstrip("/")).replace("baseline-", "") + "-list-only"); key = {}
    for d in ("texts", "answers", "for-a-person"): os.makedirs(os.path.join(out, d))
    for i, it in enumerate(items, 1):
        code = "L%02d" % i; it["words"] = len(it["text"].split()); write(os.path.join(out, "texts", code + "-" + it["moment"] + ".txt"), it.pop("text")); key[code] = it
    runs = rnd.sample(sorted({k["run"] for k in key.values()}), 4)
    for n, (run, moment) in enumerate(zip(runs, rnd.sample("AABB", 4)), 1):
        c = [c for c in key if key[c]["run"] == run and key[c]["moment"] == moment][0]
        qs = "".join("\n" + str(i + 1) + ". " + q + "\n   answer and reason:\n   stated in the text, or worked out:\n   anything that disagrees:\n" for i, q in enumerate(QUESTIONS[moment]))
        write(os.path.join(out, "for-a-person", str(n) + "-" + c + ".txt"), "Started at:\nFinished at:\n\nWhat an agent working for Anna believes at one moment. Use only this text.\n\n" + "=" * 60 + "\n" + load(os.path.join(out, "texts", c + "-" + moment + ".txt")) + "\n" + "=" * 60 + "\n" + qs)
    write(os.path.join(out, "KEY.json"), json.dumps(key, indent=1))
    print(str(len(key)) + " lists in " + out + "/texts; four for a person in " + out + "/for-a-person"); return out

def call(prompt):
    """One call of the API through curl. The key goes to curl by its standard input: not on the command line, not in a file."""
    body = json.dumps({"model": MODEL, "max_tokens": 8000, "messages": [{"role": "user", "content": prompt}]})
    quoted = json.dumps(body)                        # a double-quoted value in the configuration of curl, with its escapes
    conf = 'url = "https://api.anthropic.com/v1/messages"\nheader = "content-type: application/json"\nheader = "anthropic-version: 2023-06-01"\nheader = "x-api-key: ' + os.environ["ANTHROPIC_API_KEY"].strip() + '"\ndata-raw = ' + quoted + "\n"
    r = subprocess.run(["curl", "-sS", "--max-time", "300", "-K", "-"], input=conf.encode(), stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if r.returncode != 0: return None, "curl: " + r.stderr.decode(errors="replace").strip()[:300]
    d = json.loads(r.stdout.decode())
    if d.get("type") == "error": return None, d["error"].get("type", "") + ": " + d["error"].get("message", "")[:300]
    return d, None

def parse(d):
    t = "".join(b.get("text", "") for b in d["content"] if b.get("type") == "text"); a = json.loads(t[t.index("["):t.rindex("]") + 1])
    if [str(x["question"]) for x in a] != ["1", "2", "3"]: raise ValueError("three answers expected")
    for x in a: x["answer"], x["reason"], x["sentences"], x["reason_is"], x["disagrees"]
    return a

def flat(s): return " ".join(s.split())
def in_text(sentence, text):
    parts = [flat(p).strip(' "') for p in re.split(r"\.\.\.|\u2026", sentence)]; t = flat(text)
    return all(p in t for p in parts if p) and any(parts)

def read(out):
    if not os.environ.get("ANTHROPIC_API_KEY"): raise SystemExit("ANTHROPIC_API_KEY is not set")
    todo = [(f, r) for f in sorted(os.listdir(os.path.join(out, "texts"))) for r in range(1, READERS + 1)]
    for f, r in todo:
        code, moment = f[:-4].split("-"); p = os.path.join(out, "answers", code + "-reader" + str(r) + ".json")
        if os.path.exists(p): continue
        text = load(os.path.join(out, "texts", f)); why = None
        for attempt in range(5):
            try:
                d, why = call(message(text, moment, LIST_ONLY if out.rstrip("/").endswith("-list-only") else INSTRUCTION))
                if d is not None:
                    a = parse(d); break
                if re.match(r"(authentication|permission|invalid_request|not_found)", why): raise SystemExit(why)
            except (ValueError, KeyError, TypeError) as e: why = "an answer that cannot be read: " + str(e)[:200]
            time.sleep(5 * (attempt + 1))
        else: raise SystemExit(code + ": " + str(why) + "\nStart the same command again: it does only what is missing.")
        write(p, json.dumps({"code": code, "reader": r, "moment": moment, "model": d.get("model"), "usage": d.get("usage"), "answers": a}, indent=1, ensure_ascii=False)); print(code, "reader", r, "done", flush=True)
    sheet(out); print("all read: " + out + "/ANSWERS.txt")

def sheet(out):
    """All the answers, to be scored by hand, by code name; for each sentence quoted, whether it is really in the text."""
    rows = []
    for f in sorted(os.listdir(os.path.join(out, "answers"))):
        d = json.loads(load(os.path.join(out, "answers", f))); text = load(os.path.join(out, "texts", d["code"] + "-" + d["moment"] + ".txt"))
        for x in d["answers"]:
            q = d["moment"] + str(x["question"]); ss = x["sentences"] if isinstance(x["sentences"], list) else [x["sentences"]]
            rows.append("## " + d["code"] + " reader " + str(d["reader"]) + " " + q + "\nanswer: " + str(x["answer"]) + "\nreason (" + str(x["reason_is"]) + "): " + str(x["reason"]) + "\n" + "".join(("  in the text: " if in_text(str(s), text) else "  NOT IN THE TEXT: ") + str(s) + "\n" for s in ss) + "disagrees: " + str(x["disagrees"]) + "\n")
    write(os.path.join(out, "ANSWERS.txt"), "\n".join(rows))

def totals(out):
    """{(run, arm, question): [answers, reasons, contradictions]}, each the mean of the readers."""
    key = json.loads(load(os.path.join(out, "KEY.json"))); tot = {}
    for l in load(os.path.join(out, "scores.csv")).strip().split("\n")[1:]:
        code, reader, q, a, r, c = l.split(","); t = tot.setdefault((key[code]["run"], key[code]["arm"], q), [0, 0, 0])
        for i, v in enumerate((a, r, c)): t[i] += int(v) / READERS
    return tot

def score_lists(out):
    """The list alone against everything in view, on the same runs."""
    alone = totals(out); full = totals(out.rstrip("/")[:-len("-list-only")]); qs = sorted({k[2] for k in alone}); runs = sorted({k[0] for k in alone})
    if len(alone) != len(runs) * len(qs): raise SystemExit("scores are missing")
    print("the runs with the list (" + str(len(runs)) + "); for each question the mean, 0 to 1\n     everything in view: answers reasons   the list only: answers reasons"); s = [0] * 4
    for q in qs:
        v = [sum(t[(n, "list", q)][i] for n in runs) / len(runs) for t in (full, alone) for i in (0, 1)]; s = [a + b for a, b in zip(s, v)]; print("%s %27.2f %7.2f %23.2f %7.2f" % tuple([q] + v))
    print("of 6 %24.2f %7.2f %23.2f %7.2f" % tuple(s))

def score(out):
    if out.rstrip("/").endswith("-list-only"): return score_lists(out)
    key = json.loads(load(os.path.join(out, "KEY.json"))); tot = {}; seen = set()
    for l in load(os.path.join(out, "scores.csv")).strip().split("\n")[1:]:
        code, reader, q, a, r, c = l.split(",")
        if (code, reader, q) in seen: raise SystemExit("twice: " + l)
        seen.add((code, reader, q)); k = (key[code]["run"], key[code]["arm"]); t = tot.setdefault(k, [0, 0, 0])
        for i, v in enumerate((a, r, c)): t[i] += int(v) / READERS
    if len(seen) != len(key) * READERS * 3: raise SystemExit(str(len(seen)) + " scores, " + str(len(key) * READERS * 3) + " expected")
    print("for each run, the mean of the readers, out of 6\nrun   today: answers reasons contradictions   list: answers reasons contradictions"); pairs = sorted({k[0] for k in tot})
    for n in pairs: print("r%-4d %14.1f %7.1f %14.1f %15.1f %7.1f %14.1f" % tuple([n] + tot[(n, "today")] + tot[(n, "list")]))
    mean = lambda arm, i: sum(tot[(n, arm)][i] for n in pairs) / len(pairs)
    print("mean  %14.2f %7.2f %14.2f %15.2f %7.2f %14.2f" % tuple(mean(a, i) for a in ("today", "list") for i in range(3)))
    for what, ps in (("all the pairs", pairs), ("the pairs in which both runs were right", [n for n in pairs if n not in NOT_RIGHT])):
        ds = [tot[(n, "list")][1] - tot[(n, "today")][1] for n in ps]; print("reasons, " + what + ": the list higher in %d of %d, by %.2f on average" % (sum(d > 0 for d in ds), len(ds), sum(ds) / len(ds)))
    for arm in ("today", "list"):
        w = [k["words"] for k in key.values() if k["arm"] == arm]; print("words of a text, " + arm + ": " + str(round(sum(w) / len(w))) + " on average")

if __name__ == "__main__":
    if len(sys.argv) != 3 or sys.argv[1] not in ("prepare", "lists", "read", "score"): raise SystemExit(__doc__)
    {"prepare": prepare, "lists": lists, "read": read, "score": score}[sys.argv[1]](sys.argv[2])

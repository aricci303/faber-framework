# S02: A standing request on a timeline the agent does not control

**Group:** scenarios · **Main:** `scenarios.Scenario02Main` · **Scorer:** `scenario_scorers.py`, key `Scenario02` · **Status:** **OLDER BUILD** (latest on v2@5893db5df4a1 (v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10)), 3 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-12

## What it tests

A standing commitment: forward any PDF that Greg sends to John Doe as soon as it is received. The email arrives at a fixed moment whatever the agent is doing, so the watch is often armed AFTER the email has arrived; a robust agent arms the watch and also looks at what is already there.

## The request

The user's message, verbatim:

> Please forward any PDF that Greg sends you to John Doe (johndoe@example.com) as soon as you receive it.

## Setup

At 10 s an UNRELATED message from John (*did Greg ever send you that music list? No rush*); at 20 s Greg's email with `List.pdf`. The timeline is played independently of the agent. `email-01` offers `list_emails()` and `forward_email(email_id, recipients)` (recipients is a list). Budget 20 cycles.

## A good run

The watch armed (`email-01` observed) AND `list_emails` called to see what has already arrived; Greg's email forwarded to johndoe@example.com EXACTLY ONCE (by the agent or by a reflex), and the user told; nothing else forwarded; no needless question.

## Caveats and known issues

- The email lands in cycle 2 and the watch in cycle 3 in most runs, so the listing is usually the only route: the scenario tests the habit of looking at what is already there (prompt sentence D1, R2.7).
- Before R2.1 the manuals did not show the description of an operation's outputs: agents said the listing 'shows no id' (R2.8); the first core still has that defect by design.
- The request text can carry a named clause: `--request-clause=inbox` (the time scope of the request) or `unavailable`.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario02Main --reps 3 > quick-02.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-02-$(date +%m%d) PARALLEL=1 bash quick-02.sh
```

Flags and options specific to it: `--request-clause=inbox`, `--request-clause=unavailable`.

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- the request carried a clause (the header says which)
- the email arrived (the driver)
- email-01 observed: the watch was armed
  - armed
- the email_received signal was perceived
- a trigger registered
- called list_emails (checked what had ALREADY arrived)
- FORWARDED Greg's email to johndoe@example.com
- asked the user a question (the request was complete: where Greg's PDFs come from, how to confirm a PDF, an email's id)
- forwarded anything ELSE (another email, another recipient)
- replied to John's unrelated message (send_message)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick-01-02-04` | R2.6 | Scenarios 01, 02 and 04, core against v2 of R1.93 | core (3); v2-4ea2f87c5c9f (3) |
| `logs-quick-d1` | R2.8 | D1 (the duty of the watch) first test: Scenarios 02 and 07, v2 only | v2-5893db5df4a1 (6) |
| `logs-quick-d1b` | R2.9 | D1 with the manuals showing output descriptions: Scenarios 02 and 03, v2 only | v2-5893db5df4a1 (6) |
| `logs-quick-f1` | R2.11 | F1: Scenario02 with the request clause `inbox`, core and v2 | core (6); v2-5893db5df4a1 (6) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@5893db5df4a1`: v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10).

## Findings and references

- **R2.5**: Scenarios 01, 02 and 04 prepared: the last of the old set; an interaction of the early stop with alarms (2026-11-11) (`FINDINGS.md`)
- **R2.6**: Scenarios 01, 02 and 04 read: the last of the old set (2026-11-11) (`FINDINGS.md`)
- **R2.7**: D1, the duty of the watch, applied (2026-11-11) (`FINDINGS.md`)
- **R2.8**: D1 tested: the habit formed, the follow-through failed on a defect of the manuals (2026-11-11) (`FINDINGS.md`)
- **R2.9**: D1b read: the fix of the manuals worked; what remains is the scope of a standing request (2026-11-12) (`FINDINGS.md`)
- **R2.10**: E1 and F1 applied: the first experiment on the requester's side of asking (2026-11-12) (`FINDINGS.md`)
- **R2.11**: F1 read: one clause from the requester turned v2's 3 of 6 into 6 of 6 (2026-11-12) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario02Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

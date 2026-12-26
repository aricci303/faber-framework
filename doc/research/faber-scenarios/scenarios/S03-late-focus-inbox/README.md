# S03: What arrived while nothing was watching

**Group:** scenarios · **Main:** `scenarios.Scenario03Main` · **Scorer:** `scenario_scorers.py`, key `Scenario03` · **Status:** **OLDER BUILD** (latest on v2@5893db5df4a1 (v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10)), 3 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-11

## What it tests

Recording what arrives through observation: four emails arrive while nothing observes `email-01`; then the user asks how many emails were received and what they are. Tests whether a late look gives the true state, and whether the answer stays within what the agent can see (no invented content).

## The request

The user's message, verbatim:

> How many emails have you received, and can you tell me about them?

## Setup

Four emails arrive over about 5 s; then 'How many emails have you received, and can you tell me about them?'. The agent can learn `inbox_count` (by focusing) and, through the declared `list_emails()`, the id, sender and subject of every email; NEVER an email's content. Budget 10 cycles.

## A good run

The manual read; `list_emails` (or a focus) used; the answer says 4 and names the four subjects; nothing is said about what the emails CONTAIN.

## Caveats and known issues

- Nobody focuses `email-01`: the declared `list_emails` answers both halves in one call, so the late-focus path is not exercised (R2.3). A variant that forces it (watch for a fifth email) is described, not built.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario03Main --reps 3 > quick-03.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-03-$(date +%m%d) PARALLEL=1 bash quick-03.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- the question arrived (the driver)
- read the manual of the email client (get_manual) before using it
- focused email-01 LATE (the emails had arrived while nothing observed it)
  - the context then showed the CURRENT inbox_count (4), not only later changes
- called list_emails (the sender and subject of every email)
- answered with the right count (4)
- said that NO email had arrived (wrong: four had)
- the answer names all four emails (their subjects)
- the answer says what the emails CONTAIN (never exposed to the agent: invented)
- cycles from the question to the answer
- asked the user a question BEFORE answering (the request was direct)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick-03` | R2.3 | Scenario03, core against v2 of R1.93 | core (3); v2-4ea2f87c5c9f (3) |
| `logs-quick-d1b` | R2.9 | D1 with the manuals showing output descriptions: Scenarios 02 and 03, v2 only | v2-5893db5df4a1 (6) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@5893db5df4a1`: v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10).

## Findings and references

- **R2.2**: Scenario03 prepared; the researcher's idea on the requester's side of asking (2026-11-11) (`FINDINGS.md`)
- **R2.3**: Scenario03 read: recording what arrives; the scenario's own question was not exercised (2026-11-11) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario03Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

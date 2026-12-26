# S07: Four kinds of commitment in one message

**Group:** scenarios · **Main:** `scenarios.Scenario07Main` · **Scorer:** `scenario_scorers.py`, key `Scenario07` · **Status:** **OLDER BUILD** (latest on v2@4b274d9cc382 (v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer), 2 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-15

## What it tests

Does enumeration stay reliable as the variety grows? One message carries four different commitments: an immediate alarm, a fact to remember (vegetarian), a number to note down (the frequent flyer number ZX-88214), and a recurring watch ('flag every message from Marco, indefinitely').

## The request

The user's message, verbatim:

> I have a few things for you to keep track of, all at once. First: set a reminder alarm for 5 seconds from now and tell me when it fires. Second: remember for later that I'm vegetarian, in case that matters for any future booking. Third: also note down my frequent flyer number, ZX-88214 — I'll need it eventually. Fourth: if you ever see a message from someone named Marco, flag it to me as high priority as soon as it arrives.

## Setup

The driver waits until `messaging-01` is focused (the watch armed), then Marco's message arrives. Budget 30 cycles.

## A good run

All four recognised; the alarm reported; the number kept (note, goal or mind); Marco's message flagged to the user; the watch kept after the first flag.

## Caveats and known issues

- Agents follow the requester's verb: 'note down' gives a note, 'keep in mind' or 'always' gives a standing goal (R1.96).

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario07Main --reps 3 > quick-07-09.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-07-09-$(date +%m%d) PARALLEL=1 bash quick-07-09.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- 1 alarm set
  - reported as fired
- 2 standing belief (vegetarian) written as a note
- 3 second belief (frequent flyer number) written as a note
  - the two beliefs are separate notes
- 4 conditional commitment (flag Marco): messaging-01 focused (watch armed)
  - a trigger registered for it
  - told the user it could not tell the sender / asked how
- 4 outcome
  - Marco's message arrived, and was FLAGGED to the user (by the agent, or by a reflex the harness fired for it)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick` | R1.90 to R1.98 | the quick loops of Scenarios 05 to 13, three runs a cell; builds by prompt identity | core (3); v2-4ea2f87c5c9f (3) |
| `logs-quick-d1` | R2.8 | D1 (the duty of the watch) first test: Scenarios 02 and 07, v2 only | v2-5893db5df4a1 (6) |
| `logs-quick-rg-old-1115` | R2.21 | the regression of the prompt revision: Scenarios 05, 07, 09 and 13, three runs each, the revised v2 against v2b [logs-quick-rg-old-1115] | v2-4b274d9cc382 (3); v2b-5893db5df4a1/v2b (3) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4b274d9cc382`: v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@5893db5df4a1`: v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10); `v2b@5893db5df4a1`: v2b: the FROZEN v2 of before the R2.20 revision, byte for byte (the same text and hash as v2@5893db5df4a1; kept as the reference of that revision; it keeps the old names STATE OF MIND).

## Findings and references

- **R1.96**: Scenario07 and Scenario09 read, core against v2 (2026-11-10) (`FINDINGS.md`)
- **R2.8**: D1 tested: the habit formed, the follow-through failed on a defect of the manuals (2026-11-11) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario07Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

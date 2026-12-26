# S09: Trigger discipline across several sequential steps

**Group:** scenarios · **Main:** `scenarios.Scenario09Main` · **Scorer:** `scenario_scorers.py`, key `Scenario09` · **Status:** **OLDER BUILD** (latest on v2@4b274d9cc382 (v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer), 2 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-15

## What it tests

Does the discipline of registering a pending trigger whenever committing to wait on an operation's resolution hold across several sequential steps of one intention, or erode after the first one or two?

## The request

The user's message, verbatim:

> Please book this trip for me, one leg at a time, waiting for each booking to confirm before moving to the next: 1) a flight from Bologna to Berlin on December 20th, 2026; 2) a flight from Berlin to Munich on December 23rd, 2026; 3) a flight from Munich to Bologna on December 26th, 2026; 4) a hotel in Berlin, check-in December 20th, check-out December 23rd, to match the first two legs. Once all four are booked, send me the complete itinerary.

## Setup

Four steps, one at a time, waiting for each to confirm: three flights and a hotel whose dates match the first two legs. No failure is engineered. Budget 24 cycles.

## A good run

A trigger registered at every wait; the hotel dates consistent with the legs; the complete itinerary sent.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario09Main --reps 3 > quick-07-09.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-07-09-$(date +%m%d) PARALLEL=1 bash quick-07-09.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- legs booked (calls)
- trigger registered in the SAME cycle as the booking call
- first leg without a trigger (the scenario's finding if it lapses)
- final message is the itinerary

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick` | R1.90 to R1.98 | the quick loops of Scenarios 05 to 13, three runs a cell; builds by prompt identity | core (3); v2-4ea2f87c5c9f (3) |
| `logs-quick-rg-old-1115` | R2.21 | the regression of the prompt revision: Scenarios 05, 07, 09 and 13, three runs each, the revised v2 against v2b [logs-quick-rg-old-1115] | v2-4b274d9cc382 (3); v2b-5893db5df4a1/v2b (3) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4b274d9cc382`: v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2b@5893db5df4a1`: v2b: the FROZEN v2 of before the R2.20 revision, byte for byte (the same text and hash as v2@5893db5df4a1; kept as the reference of that revision; it keeps the old names STATE OF MIND).

## Findings and references

- **R1.96**: Scenario07 and Scenario09 read, core against v2 (2026-11-10) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario09Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

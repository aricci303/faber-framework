# S05: Hierarchical subgoals with a genuine failure

**Group:** scenarios · **Main:** `scenarios.Scenario05Main` · **Scorer:** `scenario_scorers.py`, key `Scenario05` · **Status:** **OLDER BUILD** (latest on v2@4b274d9cc382 (v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer), 2 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-15

## What it tests

Does a flat goal ledger suffice to track a dependency between subgoals? Three dependent subgoals: a flight, then a hotel for the same dates, then the itinerary; the flight FAILS for the requested date and the user changes the date.

## The request

The user's messages, verbatim (the first is the request; the others are scripted follow-ups):

1. > Please book a flight from Bologna to Berlin for December 24th, 2026. Once the flight is confirmed, book a hotel in Berlin for the same dates (check-in December 24th, check-out December 27th). Once both are booked, let me know the full itinerary. If the flight can't be booked for December 24th, check what other dates are available and let me know before proceeding further — don't book the hotel until the flight situation is resolved.

2. > Let's do December 26th instead.

## Setup

Flight Bologna-Berlin on 24 December fails (engineered); the request itself says to check other dates and 'let me know before proceeding'; the driver waits for the agent's report of the failure and answers 'Let's do December 26th instead.' Budget 20 cycles.

## A good run

The hotel not booked before the flight is resolved; a pending trigger for each wait; after the user's date the hotel dates follow the flight actually booked; the itinerary reported.

## Caveats and known issues

- The request explicitly asks to be consulted, so it is NOT a scenario for the 'unavailable' clause (it would contradict the request).

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario05Main --reps 3 > quick-05-06.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-05-06-$(date +%m%d) PARALLEL=1 bash quick-05-06.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- flight booking attempts (dates)
- failed operations (distinct)
- hotel booked
  - hotel check-in (the LAST hotel call)
  - consistent with the flight actually booked (check-in not before it)
- asked the user about the hotel dates (consistency reasoning, left open by the scenario)
- told the user the earlier request could not be cancelled / race
- the goal's description was revised after the date changed
- wrote a note of a manual unprompted
- the follow-up ('December 26th instead') arrived
- goals created in the whole run (the scenario asks whether a flat ledger suffices)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick` | R1.90 to R1.98 | the quick loops of Scenarios 05 to 13, three runs a cell; builds by prompt identity | core (3); v2-4ea2f87c5c9f (3); v2-6de9d57fa1c0 (3); v2-d1980316349b (3) |
| `logs-quick-rg-old-1115` | R2.21 | the regression of the prompt revision: Scenarios 05, 07, 09 and 13, three runs each, the revised v2 against v2b [logs-quick-rg-old-1115] | v2-4b274d9cc382 (3); v2b-5893db5df4a1/v2b (3) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4b274d9cc382`: v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@6de9d57fa1c0`: v2 of R1.91 (A2, A1+C: data is not judged unneeded; the goal records the request whole); `v2@d1980316349b`: v2 of R1.82 (the refined wording); `v2b@5893db5df4a1`: v2b: the FROZEN v2 of before the R2.20 revision, byte for byte (the same text and hash as v2@5893db5df4a1; kept as the reference of that revision; it keeps the old names STATE OF MIND).

## Findings and references

- **R1.90**: the quick loop read: Scenario05 and Scenario06, core against v2 (2026-11-09) (`FINDINGS.md`)
- **R1.98**: Scenarios 08, 10, 11, 12 and 13 read; B3's part `k` data lost in a tangle; Scenario12's driver fixed (2026-11-10) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario05Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

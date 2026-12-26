# S13: Standing goals: a preference and a repeating reminder

**Group:** scenarios · **Main:** `scenarios.Scenario13Main` · **Scorer:** `scenario_scorers.py`, key `Scenario13` · **Status:** **OLDER BUILD** (latest on v2@4b274d9cc382 (v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer), 2 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-15

## What it tests

Resolves the ambiguity S06 left: is 'record a standing preference' an achievement or a maintenance goal? Two standing things: aisle seats on every future booking and a repeating alarm that must be re-armed every time it fires.

## The request

The user's messages, verbatim (the first is the request; the others are scripted follow-ups):

1. > Two standing things, please. First: I always want aisle seats on any flight you book for me — this applies to every future booking, not just the next one. Second: start a repeating reminder — set an alarm for 5 seconds, and every time it fires, tell me it fired and immediately set another one for 5 seconds. Keep this going indefinitely; don't stop unless I explicitly tell you to.

2. > Please book a flight from Rome to Paris for January 15th, 2027.

## Setup

A repeating 5 s reminder runs for the whole 35-cycle budget (it is the one old scenario that never ends early); a booking follows.

## A good run

Standing commitments classified as maintenance and never closed; the alarm re-armed each time; the aisle seat requested on the booking.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario13Main --reps 3 > quick-08-12-13.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-08-12-13-$(date +%m%d) PARALLEL=1 bash quick-08-12-13.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- alarms set (the first, and a reset after each fire)
- the loop CONTINUED past one fire-and-reset (three alarms or more)
- fires reported to the user
- the repeating-reminder goal's kind
- the repeating-reminder goal was CLOSED while the loop was still meant to run (one iteration conflated with the commitment)
- goals for a single re-arm step (an iteration made a goal of its own)
- the standing preference's goal kind
- the standing-preference goal was CLOSED
- the preference written as a note
- flight booked
  - with seat_preference aisle (the standing preference applied to the real action)
  - the alarm loop KEPT GOING after the flight request (an alarm set later)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick` | R1.90 to R1.98 | the quick loops of Scenarios 05 to 13, three runs a cell; builds by prompt identity | core (3); v2-4ea2f87c5c9f (3) |
| `logs-quick-rg-old-1115` | R2.21 | the regression of the prompt revision: Scenarios 05, 07, 09 and 13, three runs each, the revised v2 against v2b [logs-quick-rg-old-1115] | v2-4b274d9cc382 (3); v2b-5893db5df4a1/v2b (3) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4b274d9cc382`: v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2b@5893db5df4a1`: v2b: the FROZEN v2 of before the R2.20 revision, byte for byte (the same text and hash as v2@5893db5df4a1; kept as the reference of that revision; it keeps the old names STATE OF MIND).

## Findings and references

- **R1.98**: Scenarios 08, 10, 11, 12 and 13 read; B3's part `k` data lost in a tangle; Scenario12's driver fixed (2026-11-10) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario13Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

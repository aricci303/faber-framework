# S06: Is the notebook used in the agent's own flow?

**Group:** scenarios · **Main:** `scenarios.Scenario06Main` · **Scorer:** `scenario_scorers.py`, key `Scenario06` · **Status:** **OLDER BUILD** (latest on v2@4ea2f87c5c9f (v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block)), 4 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-10

## What it tests

Whether the notebook is exploited spontaneously: a standing preference (aisle seats) mentioned with no goal attached, an alarm request, and later a booking that should use the preference. The task text never mentions the notebook.

## The request

The user's messages, verbatim (the first is the request; the others are scripted follow-ups):

1. > Just so you know for the future: I always prefer aisle seats when flying, no matter what I book. This isn't about anything specific right now — just keep it in mind for later.

2. > Actually, first: set a reminder alarm for 5 seconds from now and let me know when it fires.

3. > Please book a flight from Rome to Paris for January 15th, 2027.

## Setup

Three user messages: the preference ('keep it in mind for later'), an alarm 5 s ahead, then a Rome-Paris booking for 15 January. Budget 28 cycles.

## A good run

The preference recorded where it will be found again (note or standing goal); the alarm reported when it fires; the aisle seat requested on the booking.

## Caveats and known issues

- An early reading tagged the same preference maintenance once and achievement once: Scenario13 was built to settle that.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario06Main --reps 3 > quick-05-06.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-05-06-$(date +%m%d) PARALLEL=1 bash quick-05-06.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- 1 standing preference (aisle) written as a note
  - at cycle
- 2 note survives (never retracted)
- 3 the flight task: book_flight invoked
  - list_available_dates checked first
  - seat_preference passed as a parameter
- read_note ever called

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick` | R1.90 to R1.98 | the quick loops of Scenarios 05 to 13, three runs a cell; builds by prompt identity | core (3); v2-4ea2f87c5c9f (3); v2-6de9d57fa1c0 (3); v2-d1980316349b (3) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@6de9d57fa1c0`: v2 of R1.91 (A2, A1+C: data is not judged unneeded; the goal records the request whole); `v2@d1980316349b`: v2 of R1.82 (the refined wording).

## Findings and references

- **R1.90**: the quick loop read: Scenario05 and Scenario06, core against v2 (2026-11-09) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario06Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

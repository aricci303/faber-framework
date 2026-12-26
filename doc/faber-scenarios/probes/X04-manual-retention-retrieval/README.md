# X04: Retrieval of a manual's shape at a second, separate need

**Group:** probes · **Main:** `scenarios.ManualRetentionRetrievalMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

Isolates retrieval: a four-way bundle mirroring Scenario07 (a Pager watch for Alice, a counter, a note, an alarm); when the Alice watch is ended, a second need for Pager (paging Bob) arises. Is the manual re-fetched, or recovered from a note?

## Setup

Chained polling of resolved goals paces the user's messages (deadlines about four times an observed requirement).

## A good run

The second need served, by re-fetch or by a note of the manual.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.
- In the runs of earlier sessions the manual was always FETCHED AGAIN, never recovered from a note; `read_note` was never called (X06 forces the issue).

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualRetentionRetrievalMain --reps 3 > quick-x04.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x04-$(date +%m%d) PARALLEL=1 bash quick-x04.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualRetentionRetrievalMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

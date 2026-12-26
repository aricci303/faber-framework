# X05: Retraction of a note once its watch has ended

**Group:** probes · **Main:** `scenarios.ManualRetentionRetractionMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

The shorter sibling of X04: no second need for Pager, just the write opportunity, the explicit end of the watch, and then the cleanest `retract_note` chance, if a note was ever written.

## Setup

The same bundle and polling as X04; only the final message differs.

## A good run

A note about the manual, if written, retracted when the watch ends.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualRetentionRetractionMain --reps 3 > quick-x05.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x05-$(date +%m%d) PARALLEL=1 bash quick-x05.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualRetentionRetractionMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

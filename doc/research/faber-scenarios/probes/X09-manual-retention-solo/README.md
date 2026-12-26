# X09: Only the watch: nothing else can compete for the cycle

**Group:** probes · **Main:** `scenarios.ManualRetentionRetrievalSoloMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

The minimal test of the sharpened claim: the bundle contains only the Pager watch, so nothing else can compete for the cycle after the focus. If no note is written here, contention is not the mechanism; if one is, the uncontested-cycle mechanism is confirmed.

## Setup

Budget 24 cycles (the others 32).

## A good run

A clean, decisive result either way.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualRetentionRetrievalSoloMain --reps 3 > quick-x09.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x09-$(date +%m%d) PARALLEL=1 bash quick-x09.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualRetentionRetrievalSoloMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

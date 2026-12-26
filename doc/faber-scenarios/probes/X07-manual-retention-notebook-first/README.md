# X07: Does an earlier notebook use make the manual note more likely?

**Group:** probes · **Main:** `scenarios.ManualRetentionRetrievalNotebookFirstMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

In four runs the model fetched and set up Pager BEFORE touching the notebook, and never noted Pager's manual. Scenario07's order was the reverse. This variant forces the reversed order: an isolated notebook-write request first, the rest of the bundle only once it has resolved.

## Setup

Tests whether having just used the notebook for something else makes persisting Pager's manual more likely.

## A good run

A note about the manual written (a real answer either way).

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualRetentionRetrievalNotebookFirstMain --reps 3 > quick-x07.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x07-$(date +%m%d) PARALLEL=1 bash quick-x07.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualRetentionRetrievalNotebookFirstMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

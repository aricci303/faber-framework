# X08: Remove the one multi-step distractor

**Group:** probes · **Main:** `scenarios.ManualRetentionRetrievalUncontestedMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

In Scenario07, by the cycle after the focus, every other goal had resolved and the model used that uncontested cycle to write a manual note; in the retrieval family Counter (get_manual, create_artifact, inc: three actions over separate cycles) was still open then. This variant removes Counter and keeps the rest.

## Setup

The Pager watch, the notebook note and the alarm as before; only the multi-step distractor is gone.

## A good run

If the note is now written, the uncontested-cycle mechanism is confirmed.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualRetentionRetrievalUncontestedMain --reps 3 > quick-x08.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x08-$(date +%m%d) PARALLEL=1 bash quick-x08.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualRetentionRetrievalUncontestedMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

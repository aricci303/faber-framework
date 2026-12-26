# X03: Retention of a manual: the original, bundled design (retired)

**Group:** probes · **Main:** `scenarios.ManualRetentionMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

Every earlier scenario exercised only the WRITE of a manual note, never a later separate need for the same type's shape, nor a clear chance to retract a note. This one creates the gap: a recurring watch on Pager, an unrelated distraction (Counter), the end of the Alice watch, then a second need for Pager (paging Bob).

## Setup

Retired: bundling retrieval and retraction made either finding uninterpretable whenever the initiating note was not written (it happened in both runs attempted). Kept in the code for its history.

## A good run

A note about the manual written and then read (retrieval), retracted when its watch ends (retraction).

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.
- Superseded by X04 (retrieval) and X05 (retraction).

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualRetentionMain --reps 3 > quick-x03.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x03-$(date +%m%d) PARALLEL=1 bash quick-x03.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualRetentionMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

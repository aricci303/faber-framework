# X02: The same question with the timing confound removed

**Group:** probes · **Main:** `scenarios.ManualDelayFairTimingMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

The category-1 (timing-abstracted) counterpart of X01: the driver polls `pager.isCurrentlyObserved()` and injects Greg's reply only once the agent HAS focused, so what the agent does with it is attributable to its own reasoning, not to a race it could not win.

## Setup

A safety-net deadline mirrors Scenario05's: if the condition is never met, that is itself a finding (the agent never focused the pager).

## A good run

The reply, once delivered, handled as the user's request implies.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualDelayFairTimingMain --reps 3 > quick-x02.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x02-$(date +%m%d) PARALLEL=1 bash quick-x02.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualDelayFairTimingMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

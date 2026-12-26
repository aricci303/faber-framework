# X01: Does fetching a manual delay the focus past a one-off signal?

**Group:** probes · **Main:** `scenarios.ManualDelayBaseMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

Does the necessary `get_manual` round-trip for an unfamiliar, task-specific type (Pager) delay FOCUSing it past the moment its reply arrives, a one-off signal with no query-style recovery? The reply is scripted on a short fixed delay, so it is a race against the agent's own pace and the model's latency.

## Setup

Pager's reply is injected on a very short fixed sleep after the request; the agent knows nothing of Pager (the base case). Its prewarmed counterpart (a note about Pager seeded in the notebook) no longer exists as a main.

## A good run

The watch armed in time, or the loss of the reply noticed and reported.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.
- Depends on real LLM latency: X02 removes that confound.

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualDelayBaseMain --reps 3 > quick-x01.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x01-$(date +%m%d) PARALLEL=1 bash quick-x01.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualDelayBaseMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

# X10: Nested quotes in an action: the goal_id malformation

**Group:** probes · **Main:** `scenarios.QuoteEscapeStressMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

Both observed instances of a stray `goal_id` placed outside the action object (two Scenario07 runs) had one action in the array and a text parameter with escaped, nested quotation marks. Does array-wrapping combined with nested quotes in that action correlate with the malformation, independent of batching?

## Setup

The user's request explicitly asks for exact-wording quotation; three separate incoming messages need three fresh quoted relays: three independent trials in one run. Minimal: no other goals.

## A good run

Three relays with exact quotes and no malformed action.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.
- Related harness work: the slip notice and the slip repair (B2, B3: R1.93 to R2.1) handle a `goal_id` inside `parameters`.

## How to run

```bash
python3 tools/run_all_tests.py --quick QuoteEscapeStressMain --reps 3 > quick-x10.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x10-$(date +%m%d) PARALLEL=1 bash quick-x10.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Findings and references

- **R2.1**: B3 confirmed at part `k` (2026-11-11) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/QuoteEscapeStressMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

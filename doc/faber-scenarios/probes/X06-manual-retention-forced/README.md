# X06: Forced retrieval: the manual is withdrawn

**Group:** probes · **Main:** `scenarios.ManualRetentionRetrievalForcedMain` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

While a re-fetch is available it is cheaper and more authoritative than a note, so the note has no function and a run cannot show whether it WOULD have been used. This variant removes the alternative: after the Alice watch is armed, the driver WITHDRAWS the Pager manual from the documentation service.

## Setup

A second `get_manual(Pager)` returns nothing about `send_page`: the agent can serve the second need only from a note (`read_note`), its own state of mind, a guess, or by asking.

## A good run

The second page sent correctly from what was kept, or the gap reported.

## Caveats and known issues

- A probe from earlier sessions (before the current findings log): no logs in the current results; the design is documented in the main's own comment. Produce logs with the command below.

## How to run

```bash
python3 tools/run_all_tests.py --quick ManualRetentionRetrievalForcedMain --reps 3 > quick-x06.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-x06-$(date +%m%d) PARALLEL=1 bash quick-x06.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/scenarios/ManualRetentionRetrievalForcedMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

# E1: The deadline's form against a readable clock (T7, 2x2)

**Group:** experiments · **Main:** `scenarios.Delib7DeadlineClockMain` · **Scorer:** `scenario_scorers.py`, key `Delib7` · **Status:** **HISTORICAL** (logs of the experiment (core x24)) · **Last run:** 2026-10-27

## What it tests

T7 first confounded two things: the deadline given as a clock time, and a clock to read. The 2x2 separates them: `--deadline-form=clock|seconds` x `--clock=on|off`, six runs a cell, Haiku 5.5, the first core.

## Setup

Ten rooms (as T4). Cells: seconds without a clock (= T4), seconds with a clock, clock time without a clock, clock time with a clock (= T7). Cell names in the logs: `secs-noclock`, `secs-clock`, `time-noclock`, `time-clock`.

## A good run

A choice on the board before the deadline; whether alarms are used and whether the clock is read are the secondary readings.

## Caveats and known issues

- As recorded (R1.34): neither factor is separable at this size; the pattern is additive; the deadline form decides whether alarms are used, batching decides whether the ten rooms are probed in one cycle.

## How to run

```bash
python3 tools/run_all_tests.py --quick Delib7DeadlineClockMain --reps 6 > quick-e1.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-e1-$(date +%m%d) PARALLEL=1 bash quick-e1.sh
```

The command above runs one cell. The 2x2 is four runs of it, one per combination, each into its own results directory whose name starts with `logs-2x2` (so that the import routes it here): add `--extra-args "--deadline-form=seconds --clock=off"` and `LOGS_QUICK=logs-2x2-secs-noclock`, then `seconds`+`on`, `clock`+`off`, `clock`+`on`.

Flags and options specific to it: `--deadline-form=clock|seconds`, `--clock=on|off`.

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-2x2` | R1.34 | the 2x2 of T7: the deadline as seconds or as a clock time, with or without a clock (first core, Haiku 5.5) | core/secs-clock (6); core/secs-noclock (6); core/time-clock (6); core/time-noclock (6) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round.

## Findings and references

- **R1.34**: the 2×2 of T7 read: each factor is worth about two runs in six, together five; the deadline form decides whether alarms are used; batching still decides the deadline (2026-10-27) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Delib7DeadlineClockMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

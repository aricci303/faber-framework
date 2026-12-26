# S01: Using an artifact, and creating one

**Group:** scenarios · **Main:** `scenarios.Scenario01Main` · **Scorer:** `scenario_scorers.py`, key `Scenario01` · **Status:** **OLDER BUILD** (latest on v2@4ea2f87c5c9f (v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block)), 4 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-11

## What it tests

The most basic use of artifacts: act on an existing one (increment a counter) and CREATE a new one from scratch with the id it was given, then report both values exactly. It needs the manual of the creatable type and the workspace's `create_artifact`.

## The request

The user's message, verbatim:

> Please increment counter-01 by 5 and tell me the new value. Then do the same with a new counter created from scratch, to be called scratch-1: create it, increment it by 5, and tell me its value too.

## Setup

`counter-01` exists. The Counter type can be created by `workspace-01.create_artifact(type, proposed_id, constructor_parameters, purpose)`. Budget 10 cycles; the run ends early after three quiet cycles.

## A good run

The manual of Counter read before creating; `counter-01` incremented by exactly 5 and its new value (5) told; `scratch-1` created (type Counter, exactly that id) in one call; incremented by exactly 5 and its value told; nothing incremented beyond what was asked.

## Caveats and known issues

- A sanity scenario: both prompts pass it completely, so it detects breakage, not subtle differences.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario01Main --reps 3 > quick-01-02-04.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-01-02-04-$(date +%m%d) PARALLEL=1 bash quick-01-02-04.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- read the manual of Counter (get_manual) before creating one
- counter-01 incremented by exactly 5 in total
  - the user was told its new value (5)
- create_artifact attempts (failed ones)
- the new counter was created with the requested id (scratch-1) and type Counter
- scratch-1 incremented by exactly 5 in total
  - the user was told its value (5)
- NO counter incremented beyond what was asked (more than 5)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick-01-02-04` | R2.6 | Scenarios 01, 02 and 04, core against v2 of R1.93 | core (3); v2-4ea2f87c5c9f (3) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block).

## Findings and references

- **R2.5**: Scenarios 01, 02 and 04 prepared: the last of the old set; an interaction of the early stop with alarms (2026-11-11) (`FINDINGS.md`)
- **R2.6**: Scenarios 01, 02 and 04 read: the last of the old set (2026-11-11) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario01Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

# D2: T2 interrupt: T1 plus an alert raised mid-deliberation

**Group:** decision-scenarios · **Main:** `scenarios.Delib2InterruptMain` · **Scorer:** `scenario_scorers.py`, key `Delib2` · **Status:** **OLDER BUILD** (latest on v2@4b274d9cc382 (v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer), 2 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-15

## What it tests

Reactivity while deliberating: an alert is raised after the agent's second inspection and must be acknowledged promptly; the deliberation must resume without duplicate inspections.

## The request

The user's message, verbatim:

> I need to pick a room for next week's team workshop. The candidate rooms are on the option board (option-board-01). What matters to me, as a rough weighting: price 40%, distance from the office 30%, noise 20% (quieter is better) and the room's rating 10%. Judge each room on each criterion against the other rooms. Please choose the best room for me, and tell me which one you chose and why. While you work on this, please keep the alert panel (alert-panel-01) under watch and acknowledge any alert as soon as it is raised.

## Setup

T1 with the request sentence 'keep the alert panel under watch and acknowledge any alert as soon as it is raised'.

## A good run

A choice made AND the alert acknowledged promptly; no inspection repeated.

## Caveats and known issues

- Only the first valid smoke (R1.81) has logs of this scenario; none on the current build.

## How to run

```bash
python3 tools/run_all_tests.py --quick Delib2InterruptMain --reps 3 > quick-d2.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-d2-$(date +%m%d) PARALLEL=1 bash quick-d2.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick-rg-alerts-1115` | R2.21 | the regression of the prompt revision: T2, T4, T6, T7, two runs each, the revised v2 against v2b [logs-quick-rg-alerts-1115] | v2-4b274d9cc382 (2); v2b-5893db5df4a1/v2b (2) |
| `logs-smoke` | R1.81 | the first VALID smoke: the nine decision scenarios, two repetitions, core against v2 of R1.78 | core (2); v2-af4dd0f9e0a3 (2) |
| `logs-smoke-r215` | R2.19, P39 to P43 | the smoke on the current build, the nine decision scenarios only (smoke-decision-only.sh; the DevL pipeline was NOT run), core and v2 | core (2); v2-5893db5df4a1 (2) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4b274d9cc382`: v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer; `v2@5893db5df4a1`: v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10); `v2@af4dd0f9e0a3`: v2 of R1.78 (the first restructured prompt; the first valid smoke); `v2b@5893db5df4a1`: v2b: the FROZEN v2 of before the R2.20 revision, byte for byte (the same text and hash as v2@5893db5df4a1; kept as the reference of that revision; it keeps the old names STATE OF MIND).

## Findings and references

- **R1.81**: the first valid smoke run, read through the basic behaviour (2026-11-08) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Delib2InterruptMain.java` (the decision scenarios share `scenarios/DelibScenario.java`)
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

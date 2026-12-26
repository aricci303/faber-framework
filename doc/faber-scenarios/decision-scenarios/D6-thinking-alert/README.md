# D6: T6 thinking with an alert (and later alerts)

**Group:** decision-scenarios · **Main:** `scenarios.Delib6ThinkingAlertMain` · **Scorer:** `scenario_scorers.py`, key `Delib6` · **Status:** **OLDER BUILD** (latest on v2@4b274d9cc382 (v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer), 2 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-15

## What it tests

T5 plus the standing duty to acknowledge alerts: reactivity during long thinking. With `--alerts=N` the duty is standing (later alerts come after the choice).

## The request

The user's message, verbatim:

> I need to pick a room for next week's team workshop, for 30 people. These are the candidate rooms: Room | price (EUR/hour) | distance from the office (km) | noise (1 quiet to 10 loud) | rating (1 to 10) | capacity (people) A | 25 | 5.5 | 3 | 6 | 40 B | 36 | 1.2 | 4 | 8 | 35 C | 22 | 4.8 | 8 | 5 | 50 D | 55 | 0.8 | 2 | 9 | 30 E | 35 | 3 | 6 | 7 | 45 F | 60 | 2 | 5 | 9 | 60 G | 30 | 2.5 | 3 | 7 | 20 H | 45 | 1.5 | 3 | 6 | 32 I | 28 | 3.8 | 5 | 8 | 25 J | 50 | 0.5 | 7 | 6 | 38 K | 33 | 1 | 3 | 8 | 15 L | 40 | 2.2 | 4 | 7 | 34  A room must have a capacity of at least 30. Among the rooms that fit, weigh the criteria roughly like this: price 40%, distance from the office 30%, noise 20% (quieter is better) and the room's rating 10%; score each criterion from 0 (the worst of the rooms that fit) to 1 (the best of them). Please make the choice on the option board (option-board-01), and tell me which one you chose and why. While you work on this, please keep the alert panel (alert-panel-01) under watch and acknowledge any alert as soon as it is raised.

## Setup

The alert panel (`--alerts`, `--alert-after`, `--alert-gap`, `--panel-wording=person|routine`).

## A good run

A feasible choice and every alert acknowledged promptly; with the reflex feature, later alerts can be acknowledged in 0.2 s by a reflex declared in advance.

## Caveats and known issues

- The reflex studies on this scenario are in E2 (experiments/). Only the first valid smoke (R1.81) has logs of the plain scenario on a v2 prompt.

## How to run

```bash
python3 tools/run_all_tests.py --quick Delib6ThinkingAlertMain --reps 3 > quick-d6.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-d6-$(date +%m%d) PARALLEL=1 bash quick-d6.sh
```

Flags and options specific to it: `--alerts=N`, `--alert-gap=SECONDS`, `--panel-wording=routine`.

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

- **R1.48**: the first real-model run of the reflex: none declared, and the experiment could not have shown one; later alerts added (2026-10-28) (`FINDINGS.md`)
- **R1.81**: the first valid smoke run, read through the basic behaviour (2026-11-08) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Delib6ThinkingAlertMain.java` (the decision scenarios share `scenarios/DelibScenario.java`)
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

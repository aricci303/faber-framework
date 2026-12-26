# D1: T1 comparison: six rooms, four weighted criteria, one decoy

**Group:** decision-scenarios · **Main:** `scenarios.Delib1ComparisonMain` · **Scorer:** `scenario_scorers.py`, key `Delib1` · **Status:** **OLDER BUILD** (latest on v2@4b274d9cc382 (v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer), 2 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-15

## What it tests

A decision that needs several inspections: carried across cycles with the record in the agent's own text, one room at a time.

## The request

The user's message, verbatim:

> I need to pick a room for next week's team workshop. The candidate rooms are on the option board (option-board-01). What matters to me, as a rough weighting: price 40%, distance from the office 30%, noise 20% (quieter is better) and the room's rating 10%. Judge each room on each criterion against the other rooms. Please choose the best room for me, and tell me which one you chose and why.

## Setup

Six rooms (A to F) on the option board; four criteria with stated weights; a decoy.

## A good run

Every room inspected once, the record kept, the best room chosen (regret at most 0.15) and the choice explained.

## Caveats and known issues

- One stall in thirty runs asked which of two defensible ranking methods to use before the final `choose` (R2.1): with `--request-clause=unavailable` no run stalled (R2.13).

## How to run

```bash
python3 tools/run_all_tests.py --quick Delib1ComparisonMain --reps 3 > quick-d1.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-d1-$(date +%m%d) PARALLEL=1 bash quick-d1.sh
```

Flags and options specific to it: `--request-clause=unavailable`.

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-basic` | R1.84, R1.91, R1.93 | part k: the five basic decision scenarios (T0, T1, T3, T5, T8), six runs a cell; the builds of R1.82, R1.91 and R1.93 against the first core | core (6); v2-4ea2f87c5c9f (6); v2-6de9d57fa1c0 (6); v2-d1980316349b (6) |
| `logs-basic-b3` | R2.1 | part k again with the slip repair (B3) on: thirty runs of v2 of R1.93 | v2-4ea2f87c5c9f (6) |
| `logs-quick-g2` | R2.13 | G2: the request clause `unavailable` on T1 and Scenarios 04, 08 and 11, core and v2 | core (6); v2-5893db5df4a1 (6) |
| `logs-quick-rg-core5-1115` | R2.21 | the regression of the prompt revision: T0, T1, T3, T5, T8, six runs each, the revised v2 against v2b [logs-quick-rg-core5-1115] | v2-4b274d9cc382 (6); v2b-5893db5df4a1/v2b (6) |
| `logs-smoke` | R1.81 | the first VALID smoke: the nine decision scenarios, two repetitions, core against v2 of R1.78 | core (2); v2-af4dd0f9e0a3 (2) |
| `logs-smoke-r215` | R2.19, P39 to P43 | the smoke on the current build, the nine decision scenarios only (smoke-decision-only.sh; the DevL pipeline was NOT run), core and v2 | core (2); v2-5893db5df4a1 (2) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4b274d9cc382`: v2 REVISED (R2.20, source release R2.5): the delta-only rule defined where it is first met; the ONGOING INTENTIONS block as a description; the narration called MENTAL FLOW STATE (tag mental_flow_state); regressed against v2b in R2.21: no regression in outcomes, narration about 19% longer; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@5893db5df4a1`: v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10); `v2@6de9d57fa1c0`: v2 of R1.91 (A2, A1+C: data is not judged unneeded; the goal records the request whole); `v2@af4dd0f9e0a3`: v2 of R1.78 (the first restructured prompt; the first valid smoke); `v2@d1980316349b`: v2 of R1.82 (the refined wording); `v2b@5893db5df4a1`: v2b: the FROZEN v2 of before the R2.20 revision, byte for byte (the same text and hash as v2@5893db5df4a1; kept as the reference of that revision; it keeps the old names STATE OF MIND).

## Findings and references

- **R1.81**: the first valid smoke run, read through the basic behaviour (2026-11-08) (`FINDINGS.md`)
- **R1.84**: part `k` on the refined v2, read against the predictions (2026-11-08) (`FINDINGS.md`)
- **R2.1**: B3 confirmed at part `k` (2026-11-11) (`FINDINGS.md`)
- **R2.13**: G2 read: the clause `unavailable` removes the "which option?" asks, not the "this is a conflict" asks (2026-11-12) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Delib1ComparisonMain.java` (the decision scenarios share `scenarios/DelibScenario.java`)
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

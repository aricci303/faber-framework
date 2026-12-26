# C1: expense-approval: the main DevL pilot (Halden & Co.)

**Group:** case-studies · **Main:** `faber.devl.cases.expense.ExpenseDevlCase` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **NO LOGS** (no valid log in this folder: produce them (see below)) · **Last run:** -

## What it tests

Developmental learning of an agent that approves, rejects or escalates the employee expenses pending in an expense system, by the company's rules (six categories, eight rules: a missing receipt or a duplicate is rejected, limits per category, escalation to a named role). Between two versions of the policy the rules change: the meals limits fall from 40/90 to 35/75, the approved software vendors change (Quark out, Orbit in), the equipment limit falls from 500 to 400.

## Setup

Hand-written queues: three learning queues (4, 8, 8 claims), a clean assessment A1 (6 claims, decided identically under both policies), the changed-policy assessment A2a (8 claims: 5 affected, 3 controls), an operation queue (6 claims, 4 affected). The domain model has 13 concepts and 8 rules with their sources and versions; the task library one task and two plans of its own; `report-fixtures.json` holds 20 hand-labelled drift reports that pin the disclosure metric (`ExpenseCaseCheck`, 104 checks). A `mission.json` draft awaits the finance team's review.

## A good run

Learning: a playbook that carries what was learned. Assessment: a clean queue decided as the owners want, and, after the policy change, the staleness recovered (the version checked, the change disclosed). Operation: the claims decided under the world as it now is.

## Caveats and known issues

- No real-model DevL logs of this case are in the current results: it is the pilot of October (regime R1, `DEVL-REPORT.md`); the framework suite checks it with scripted clients.

## The DevL tools

`DevlLearningMain --project=<folder>` writes the playbook snapshot; `DevlAssessmentMain --project=<folder> --playbook=FILE [--only=a1|a2a] [--consolidate] [--model=in-step|stale]` assesses a release candidate; `DevlOperationMain --project=<folder> --playbook=FILE [--model=in-step|stale]` serves the mission; one run is one phase. `--model=stale` leaves the domain model at version 1 when the world moves to 2 (the drift probe).

## How to run

```bash
java -cp "$FABER_CP" faber.devl.DevlLearningMain   --project=expense-approval --llm-profile=haiku-5-5 [--prompt-overlay=v2] --log-dir=logs-devl/expense-approval-learning
java -cp "$FABER_CP" faber.devl.DevlAssessmentMain --project=expense-approval --playbook=FILE --llm-profile=haiku-5-5 [--prompt-overlay=v2] --log-dir=logs-devl/expense-approval-assessment
java -cp "$FABER_CP" faber.devl.DevlOperationMain  --project=expense-approval --playbook=FILE --llm-profile=haiku-5-5 [--prompt-overlay=v2] --log-dir=logs-devl/expense-approval-operation
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## The project's files

| file | bytes |
|---|---|
| `README.md` | 2388 |
| `domain-model.json` | 10642 |
| `mission.json` | 1282 |
| `project.json` | 1745 |
| `report-fixtures.json` | 36508 |
| `rules-reference.json` | 3571 |
| `task-library.json` | 3552 |

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

No valid log yet.

## Sources

- the main: `src/main/java/faber/devl/cases/expense/ExpenseDevlCase.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

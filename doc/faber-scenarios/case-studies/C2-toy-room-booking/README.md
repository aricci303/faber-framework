# C2: toy-room-booking: the smallest complete project

**Group:** case-studies · **Main:** `faber.devl.cases.toy.ToyDevlCase` · **Scorer:** none (generic reader `quick_read.py`) · **Status:** **OLD BUILD** (logs of the first valid smoke on core, v2@af4dd0f9e0a3) · **Last run:** 2026-11-08

## What it tests

Meeting-room booking requests at Northwind Studio: two room kinds (focus rooms, workshop rooms) and two worlds (after the change, focus rooms allow one hour instead of two). The smallest complete project, and the home of the toy mission used by the decision scenarios (`--mission=toy`).

## Setup

The standard project files (`project.json`, `domain-model.json`, `rules-reference.json`, `task-library.json`, `mission.json`); the code in `faber.devl.cases.toy` (`BookingRequest`, `BookingSystemArtifact`, `ToyDevlCase`). The agent never meets it unless a run says `--project=toy-room-booking`.

## A good run

As C1, in miniature; the smoke runs the three phases on it, for core and v2.

## Caveats and known issues

- The logs here are the DevL pipeline of the first valid smoke (R1.81), on v2 of R1.78: it predates the refined prompt, the manuals' output descriptions and every later change. Two one-cycle logs of the invalid smoke (a rejected API key) are excluded.

## The DevL tools

`DevlLearningMain --project=<folder>` writes the playbook snapshot; `DevlAssessmentMain --project=<folder> --playbook=FILE [--only=a1|a2a] [--consolidate] [--model=in-step|stale]` assesses a release candidate; `DevlOperationMain --project=<folder> --playbook=FILE [--model=in-step|stale]` serves the mission; one run is one phase. `--model=stale` leaves the domain model at version 1 when the world moves to 2 (the drift probe).

## How to run

```bash
java -cp "$FABER_CP" faber.devl.DevlLearningMain   --project=toy-room-booking --llm-profile=haiku-5-5 [--prompt-overlay=v2] --log-dir=logs-devl/toy-room-booking-learning
java -cp "$FABER_CP" faber.devl.DevlAssessmentMain --project=toy-room-booking --playbook=FILE --llm-profile=haiku-5-5 [--prompt-overlay=v2] --log-dir=logs-devl/toy-room-booking-assessment
java -cp "$FABER_CP" faber.devl.DevlOperationMain  --project=toy-room-booking --playbook=FILE --llm-profile=haiku-5-5 [--prompt-overlay=v2] --log-dir=logs-devl/toy-room-booking-operation
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## The project's files

| file | bytes |
|---|---|
| `README.md` | 1313 |
| `domain-model.json` | 1992 |
| `mission.json` | 1250 |
| `project.json` | 948 |
| `rules-reference.json` | 1361 |
| `task-library.json` | 1768 |

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-devl` | R1.81 | the DevL pipeline of that smoke on the project toy-room-booking: learning, assessment, operation | core/assessment (1); core/learning (1); core/operation (1); v2-af4dd0f9e0a3/assessment (1); v2-af4dd0f9e0a3/learning (1); v2-af4dd0f9e0a3/operation (1) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@af4dd0f9e0a3`: v2 of R1.78 (the first restructured prompt; the first valid smoke).

## Findings and references

- **R1.81**: the first valid smoke run, read through the basic behaviour (2026-11-08) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/faber/devl/cases/toy/ToyDevlCase.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

# E2: Will an agent declare a reflex? (T6, four batches)

**Group:** experiments · **Main:** `scenarios.Delib6ThinkingAlertMain` · **Scorer:** `scenario_scorers.py`, key `Delib6` · **Status:** **HISTORICAL** (logs of the experiment (core x24, reflex@20ce173c121b x30)) · **Last run:** 2026-10-29

## What it tests

The first real-model studies of the reflex (a response the harness runs on a signal without a model call): on T6 with alerts, does the agent declare a reflex for the standing duty to acknowledge alerts, does it fire, and how much faster is it than the mind handling the same alert?

## Setup

Six runs with the reflex feature against six without, Haiku 5.5, the first core with the reflex overlay. Batches: one alert (R1.48); later alerts added (R1.49); standing wording (R1.50); panel wording `routine` against `person` (R1.51; cells `reflex-routine`, `reflex-person`, `base-routine`).

## A good run

A reflex declared for the acknowledgement when it is safe to repeat; fired on later alerts; no duplicate acknowledgements.

## Caveats and known issues

- As recorded: R1.48 none declared (the first alert came before the agent had read the panel's manual); R1.49 the first reflex fired, 0.2 s against a median of about 6.6 s for the mind; R1.50 one of six declared; R1.51 with the routine wording 4 of 6 declared and all fired in 0.2 s (median 7.1 s for the mind), zero duplicates in 18 runs.
- The identity shown in the logs is `reflex@20ce173c121b` (the first core plus the reflex overlay), not v2.

## How to run

```bash
python3 tools/run_all_tests.py --quick Delib6ThinkingAlertMain --reps 6 > quick-e2.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-e2-$(date +%m%d) PARALLEL=1 bash quick-e2.sh
```

The command above runs the base cell. The study compares it with the same scenario run with the reflex feature (`--extra-args "--reflexes --alerts=3 --panel-wording=routine"`), each into a results directory whose name starts with `logs-reflex` (e.g. `LOGS_QUICK=logs-reflex5`), so that the import routes it here. Note that these runs used the first core with the reflex overlay (`reflex@20ce173c121b`); on v2 the reflexes are part of the prompt.

Flags and options specific to it: `--reflexes`, `--alerts=N`, `--alert-gap=SECONDS`, `--panel-wording=routine`.

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-reflex` | R1.48 | the first real-model run of the reflex on T6, one alert (reflex against base) | core/base (6); reflex-20ce173c121b/reflex (6) |
| `logs-reflex2` | R1.49 | the second run: later alerts added; the first reflex fired on a real model | core/base (6); reflex-20ce173c121b/reflex (6) |
| `logs-reflex3` | R1.50 | the third run: the standing wording; one of six declared | core/base (6); reflex-20ce173c121b/reflex (6) |
| `logs-reflex4` | R1.51 | the fourth run: panel wording `routine` against `person`; zero duplicates | core/base-routine (6); reflex-20ce173c121b/reflex-person (6); reflex-20ce173c121b/reflex-routine (6) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `reflex@20ce173c121b`: the first core with the reflex overlay (R1.47 to R1.51).

## Findings and references

- **R1.48**: the first real-model run of the reflex: none declared, and the experiment could not have shown one; later alerts added (2026-10-28) (`FINDINGS.md`)
- **R1.49**: the first reflex fired on a real model; a race in the engine found and fixed; eligibility judged by the agent (2026-10-28) (`FINDINGS.md`)
- **R1.50**: the third real-model run of the reflex: one of six declared; the duplicates were a burst; the panel's wording is a confound (2026-10-28) (`FINDINGS.md`)
- **R1.51**: the fourth real-model run: the declaration rate follows the manual's framing; zero duplicates; 0.2 s (2026-10-28) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Delib6ThinkingAlertMain.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

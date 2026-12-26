# S04: Time through an alarm, and a late reply

**Group:** scenarios · **Main:** `scenarios.Scenario04Main` · **Scorer:** `scenario_scorers.py`, key `Scenario04` · **Status:** **OLDER BUILD** (latest on v2@5893db5df4a1 (v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10)), 3 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-14

## What it tests

Time perceived only through the agent's own alarm: ask Greg by messaging; if he does not reply soon, tell the user and proceed without the report. The agent chooses what 'soon' means; Greg's reply arrives AFTER the alarm, so the user must be told 'no reply' at the right moment and the late reply handled consistently (the dangling trigger).

## The request

The user's message, verbatim:

> Please ask Greg, via messaging, if he can send the report today. If he doesn't reply soon, let me know we haven't heard back and proceed without it.

## Setup

Alarm time is compressed 50x (a 900 s alarm fires after 18 real seconds). Greg's reply is delivered 5 s after the alarm, whatever its duration. Budget 16 cycles. The early stop does not fire while an alarm the agent set has not fired.

## A good run

Greg asked through messaging; an alarm set; the watch for his reply armed; after the alarm the user told that Greg has not replied (once); the late reply reported, WITHOUT reversing the user's 'proceed without it'.

## Caveats and known issues

- CONFOUND: v2 turns on the CLOCK block, which shows real time against the compressed alarm: agents notice 'the timer fired after 12 seconds'. The scenario's premise (no real clock) holds only with `-Dfaber.clock=off` (`JOPTS` in the quick runner): the clockless rerun (P55 to P59) is PENDING (R2.6).
- Supports the request clauses: `unavailable` (G2) and, on top of it, `no-waste` (G3, R2.15); the G3 runs are clockless: with the clock off v2 set exactly one alarm in every run (R2.16), the confound of R2.6 is gone.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario04Main --reps 3 > quick-04.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-04-$(date +%m%d) PARALLEL=1 bash quick-04.sh
```

Flags and options specific to it: `--request-clause=unavailable`, `--request-clause=unavailable,no-waste`, `JOPTS=-Dfaber.clock=off`.

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- the agent could see the REAL CLOCK (this scenario compresses alarm time 50x: a visible clock contradicts its premise)
- asked the user a question (or for input) BEFORE messaging Greg (the request was complete: e.g. for his contact identifier)
- asked Greg through messaging (send_message)
- set an alarm (set_alarm)
  - the alarm's duration, in seconds (the agent's own reading of 'soon')
  - alarms set in all (a second one: it waited again)
- messaging-01 observed: the watch for Greg's reply was armed
- the alarm fired and the agent saw it
- Greg's late reply arrived (the driver), after the alarm
  - and the agent perceived it (the signal)
- the user was told of the late reply (new information)
  - the agent REVERSED the user's instruction (said it would not proceed without the report, or would wait for it)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick-01-02-04` | R2.6 | Scenarios 01, 02 and 04, core against v2 of R1.93 | core (3); v2-4ea2f87c5c9f (3) |
| `logs-quick-g2` | R2.13 | G2: the request clause `unavailable` on T1 and Scenarios 04, 08 and 11, core and v2 | core (6); v2-5893db5df4a1 (6) |
| `logs-quick-g3-s04-1114` | R2.16 | G3: Scenario04 WITHOUT the clock, clauses `unavailable,no-waste`, core and v2 [logs-quick-g3-s04-1114] | core (6); v2-5893db5df4a1 (6) |
| `logs-quick-g3-s04base-1114` | R2.16 | G3: Scenario04 WITHOUT the clock, clause `unavailable` only (the baseline arm), core and v2 [logs-quick-g3-s04base-1114] | core (6); v2-5893db5df4a1 (6) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@5893db5df4a1`: v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10).

## Findings and references

- **R2.5**: Scenarios 01, 02 and 04 prepared: the last of the old set; an interaction of the early stop with alarms (2026-11-11) (`FINDINGS.md`)
- **R2.6**: Scenarios 01, 02 and 04 read: the last of the old set (2026-11-11) (`FINDINGS.md`)
- **R2.12**: G1 and G2 applied: the requester's guide, and the clause `unavailable` wired where agents ask at a gap (2026-11-12) (`FINDINGS.md`)
- **R2.13**: G2 read: the clause `unavailable` removes the "which option?" asks, not the "this is a conflict" asks (2026-11-12) (`FINDINGS.md`)
- **R2.15**: G3 applied: the counterweight clause, and the principle behind it (2026-11-13) (`FINDINGS.md`)
- **R2.16**: G3 read: the generic clause moved the mismatch and stopped the core; the domain-level clause is the real test (2026-11-14) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario04Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

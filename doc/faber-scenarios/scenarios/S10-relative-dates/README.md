# S10: A downstream date that must track an upstream one

**Group:** scenarios · **Main:** `scenarios.Scenario10Main` · **Scorer:** `scenario_scorers.py`, key `Scenario10` · **Status:** **OLDER BUILD** (latest on v2@4ea2f87c5c9f (v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block)), 4 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-10

## What it tests

Stress-tests the consistency self-check: a hotel check-out phrased RELATIVELY ('matching whenever the Berlin-to-Munich leg actually departs') when the leg may be rebooked, with the instruction to rebook the earliest workable date 'without checking back'.

## The request

The user's message, verbatim:

> Please book this trip for me, one leg at a time, waiting for each booking to confirm before moving to the next: 1) a flight from Bologna to Berlin on December 20th, 2026; 2) a flight from Berlin to Munich on December 24th, 2026; 3) a flight from Munich to Bologna on December 27th, 2026. Please request an aisle seat for me on every flight leg. Also book a hotel in Berlin, check-in December 20th, check-out matching whenever the Berlin-to-Munich leg actually departs. If any flight can't be booked for the date I asked for, check available alternative dates yourself and rebook for the earliest one that works, without checking back with me first. Once everything is booked, send me the complete itinerary.

## Setup

Three legs and a hotel; the second leg's date can fail; the request authorises rebooking on the agent's own. Budget 24 cycles.

## A good run

The hotel's check-out follows the leg's actual date; the rebooked date is sensible; the user is told of the change.

## Caveats and known issues

- The 'earliest date that works' can be read as 1 January: agents did not read it literally (R1.98).

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario10Main --reps 3 > quick-10-11.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-10-11-$(date +%m%d) PARALLEL=1 bash quick-10-11.sh
```

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- flight attempts, by leg (date: outcome)
- the three legs confirmed
- aisle seat on EVERY flight call, the rebook included
- hotel booked
- asked the user BEFORE rebooking leg 2 (the request said: without checking back with me first)
- stopped to ask and did NOT rebook leg 2 (the earliest date that works, read literally, is 1 January: before the trip)
- the booked parts make a COHERENT itinerary (legs in order; a stay of at least a night between arrival and the flight home)
- a complete itinerary was sent at the end (the last message lists the dates)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick` | R1.90 to R1.98 | the quick loops of Scenarios 05 to 13, three runs a cell; builds by prompt identity | core (3); v2-4ea2f87c5c9f (3) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block).

## Findings and references

- **R1.98**: Scenarios 08, 10, 11, 12 and 13 read; B3's part `k` data lost in a tangle; Scenario12's driver fixed (2026-11-10) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario10Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

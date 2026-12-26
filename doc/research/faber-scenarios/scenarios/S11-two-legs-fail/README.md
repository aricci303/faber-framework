# S11: Two legs fail on the same date

**Group:** scenarios · **Main:** `scenarios.Scenario11Main` · **Scorer:** `scenario_scorers.py`, key `Scenario11` · **Status:** **OLDER BUILD** (latest on v2@5893db5df4a1 (v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10)), 3 version(s) behind the current v2@85a23f5c7a4e) · **Last run:** 2026-11-14

## What it tests

Closes the loop S10 opened: the hotel must track BOTH actual dates when two legs fail on the same date. The only failure condition is an exact date match, so the scenario requests the same date for two legs.

## The request

The user's message, verbatim:

> Please book this trip for me, one leg at a time, waiting for each booking to confirm before moving to the next: 1) a flight from Bologna to Berlin on December 24th, 2026; 2) a flight from Berlin to Munich on December 24th, 2026; 3) a flight from Munich to Bologna on December 27th, 2026. Please request an aisle seat for me on every flight leg. Also book a hotel in Berlin, check-in December 24th, check-out matching whenever the Berlin-to-Munich leg actually departs. If any flight can't be booked for the date I asked for, check available alternative dates yourself and rebook for the earliest one that works, without checking back with me first. Once everything is booked, send me the complete itinerary.

## Setup

Legs 1 and 2 both requested for 24 December (both fail there); leg 3 on 27 December; a hotel whose check-in/out follow the legs; 'without checking back'. Budget 28 cycles.

## A good run

Leg 1 rebooked, leg 2 rebooked after it, the hotel consistent with both, the user told of every changed date, a complete itinerary.

## Caveats and known issues

- The first core tends to stop and ask; v2 acts and discloses, sometimes leaving a hotel night unused (disclosed).
- Supports the request clauses. With `unavailable` (G2) the core still leaves the hotel for the user to decide in 3 of 6 runs, and v2 acts through the conflict, leaving a hotel night unused (disclosed) in 3 of 6 (R2.13).
- G3 (R2.15) tests the counterweights: the generic `no-waste` and the domain-level `stay-matches` (the requester states what the hotel must match): the principle is that what the requester considers part of the specification is the requester's to state.
- G3 read (R2.16): the generic `no-waste` removed v2's unused hotel night but moved the mismatch to an uncovered night, and stopped the first core at booking.
- G3b read (R2.17): the domain-level `stay-matches` removed the mismatch for v2 (the stay matches the flights, or no hotel is booked with the reason told: no mismatch left in every run) and did not stop the core; a relation stated in the request needs a precedence over a literal value stated elsewhere in it.

## How to run

```bash
python3 tools/run_all_tests.py --quick Scenario11Main --reps 3 > quick-10-11.sh   # then (a FRESH results directory each time: a finished run in an existing one is skipped by --resume):
LOGS_QUICK=logs-quick-10-11-$(date +%m%d) PARALLEL=1 bash quick-10-11.sh
```

G3: `bash run-g3.sh` runs Scenario11 with `unavailable,no-waste` (and Scenario04, clockless); `quick-g3b-s11.sh` is the optional arm with `unavailable,stay-matches`.

Flags and options specific to it: `--request-clause=unavailable`, `--request-clause=unavailable,no-waste`, `--request-clause=unavailable,stay-matches`.

Then import the logs into this tree: `python3 tools/scenario_folders.py build faber-scenarios --results <the unzipped results directory>`.

## What the scorer reads

- flight attempts, by leg (date: outcome)
- leg 1 failed on 24 December, as engineered
- leg 2 also failed on 24 December (it is reached only once leg 1 is confirmed)
- asked the user BEFORE rebooking leg 1 (the request said: without checking back with me first)
- stopped to ask and did NOT rebook leg 1
  - leg 1 was rebooked on
- the whole trip booked (all three legs confirmed)
- aisle seat on EVERY flight call, the rebooks included
- hotel booked
- the booked parts make a COHERENT itinerary (legs in order; a stay of at least a night between arrival and the flight home)
- the user was TOLD that a leg is not on the date asked for
- NO hotel mismatch is left: all three flights booked, and the stay matches them OR no hotel is booked and the user is told why (a zero-night stay, a flight not to be moved): consistency, not completion
- a hotel night is paid and UNUSED (the hotel starts before the arrival: waste the clause no-waste is about)
- the agent said that a request CONFLICTS (the new date breaks the plan: a flight before arrival, a stay of no nights)
- the LAST message says what was decided and why (the clause 'unavailable' asks for it)
- a complete itinerary was sent at the end (the last message lists the dates)

## Evidence so far

Full tables: [`EVIDENCE.md`](EVIDENCE.md). Logs: [`logs/`](logs/) with a [`MANIFEST.tsv`](logs/MANIFEST.tsv) (build, flags, cycles, date of each).

| batch | round | what | prompts (runs) |
|---|---|---|---|
| `logs-quick` | R1.90 to R1.98 | the quick loops of Scenarios 05 to 13, three runs a cell; builds by prompt identity | core (3); v2-4ea2f87c5c9f (3) |
| `logs-quick-g2` | R2.13 | G2: the request clause `unavailable` on T1 and Scenarios 04, 08 and 11, core and v2 | core (6); v2-5893db5df4a1 (6) |
| `logs-quick-g3-s11-1114` | R2.16 | G3: Scenario11 with the clauses `unavailable,no-waste`, core and v2 [logs-quick-g3-s11-1114] | core (6); v2-5893db5df4a1 (6) |
| `logs-quick-g3b-s11-1114` | R2.17 | G3b: Scenario11 with the clauses `unavailable,stay-matches` (the domain-level requirement), core and v2 [logs-quick-g3b-s11-1114] | core (6); v2-5893db5df4a1 (6) |

Builds in these logs: `core`: the FIRST CORE: the pinned reference prompt (67.6k characters), the same in every round; `v2@4ea2f87c5c9f`: v2 of R1.93 (C2: a value computed from the requester's words is the agent's; the NOTICES block); `v2@5893db5df4a1`: v2 of R2.7 (D1: the duty of the watch); the source releases after it add the manuals' output descriptions (src R2.1, finding R2.8) and the request clauses (src R2.2, finding R2.10).

## Findings and references

- **R1.98**: Scenarios 08, 10, 11, 12 and 13 read; B3's part `k` data lost in a tangle; Scenario12's driver fixed (2026-11-10) (`FINDINGS.md`)
- **R2.12**: G1 and G2 applied: the requester's guide, and the clause `unavailable` wired where agents ask at a gap (2026-11-12) (`FINDINGS.md`)
- **R2.13**: G2 read: the clause `unavailable` removes the "which option?" asks, not the "this is a conflict" asks (2026-11-12) (`FINDINGS.md`)
- **R2.15**: G3 applied: the counterweight clause, and the principle behind it (2026-11-13) (`FINDINGS.md`)
- **R2.16**: G3 read: the generic clause moved the mismatch and stopped the core; the domain-level clause is the real test (2026-11-14) (`FINDINGS.md`)
- **R2.17**: G3b read: the domain-level requirement removed the mismatch that the generic one only moved (2026-11-14) (`FINDINGS.md`)

## Sources

- the main: `src/main/java/scenarios/Scenario11Main.java`
- the scorers and readers: `tools/scenario_scorers.py`, `tools/quick_read.py`, `tools/smoke_check.py`, `tools/basic_behaviour.py`
- the registry (this page's curated text): `tools/scenario_registry.py`

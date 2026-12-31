# Issues: the register

One row per issue, with an id that is never reused. The evidence is in `history/STATUS-LOG.md`, under the battery named in the row. All of it comes from one model (`claude-haiku-5-5`) and small samples.

## The three classes

1. **Architecture**: the harness and the model together lack something that every agent needs, whatever the domain. The remedy is in the agent (harness, prompt, mental flow).
2. **Specification**: the domain was specified poorly for the agent (manuals, mission, wording of requests or scenarios). The remedy is in the design and development stage, with designers and developers; see `SPECIFICATION-PRINCIPLES.md`.
3. **Model**: a disposition of the model in use, which neither the harness and prompt cause nor the specification explains. The remedy is another model, or a harness that is robust to it.

**How to sort.** Would a better manual, mission or request have prevented it? Yes: 2. No: 1 or 3. In part: mixed. Between 1 and 3 only the same scenario, harness and prompt with another model can decide (`--model=ID`); until then the class is written "1 or 3".

**States.** *open*: to be worked on. *watch*: rare or not seen again; reopened if it returns. *limit*: known and accepted for now. *closed*.

## Open

| Id | Issue | Class | Evidence | Next step | Old labels |
|---|---|---|---|---|---|
| ISS-01 | A question that arrives while the agent is consulting its record is not answered | 1 or 3 | about 2 in 11 runs, all with overlapping questions (FRQ, FR1); 0 in 4 (PRB) | first case of the theme "robustness to user input" | E4 |
| ISS-03 | Cost of the record of the past | 1 | +12% input tokens (FR3) | look at what is sent every turn and what only when needed | E8 |
| ISS-05 | An offer that the user does not take up is carried on as an open item | 1 or 3, and a design choice | 1 of 3 runs with an offer (OO r6); also SAT, SAF, EV2 | decide whether an offer lapses (SP-B4) | OO r6 |
| ISS-06 | Offers of things the tool cannot do (change a seat, a return leg) | mixed | 3 of 6 (OO), 2 of 6 (OT), 6 of 20 (SW) | battery with and without a "does not do" sentence in the manual (SP-C5) | |
| ISS-09 | Asks for a yes, or for a detail, instead of acting on a clear request | mixed | varies between batches: 5 of 10, then 0 of 10 with the same build (SCF); 4 of 8 (FR2), 0 of 16 (FR3); 1 of 5 (scenario 13); scenario 11 (FR4) asked although told not to, see ISS-35 | say in the request who decides (SP-A4); avoid conditions nobody can check (SP-A5) | G2, L11 |
| ISS-35 | The agent was shown the time of day but never the date, so it could not tell that a date is past | 1; and 2 for the service that offers past dates | code (`Clock`); scenario 11 (FR4, and REG3R r2) read "the earliest date" as 1 January 2026 | **confirmed and remedied (DT): "the earliest date" booked as 1 January 2026 in 4 of 4 without the date, 0 of 4 with it.** In every stamp since 0.43.0 (TS: no damage; the form of `since`/`before` not exercised). Left: no run with a model that lasts days | |
| ISS-12 | The agent forgets or denies its own operations once a goal is closed | 1 or 3 | without the record: a booking denied in 5 of 15 (SCR), one of two bookings omitted (RGB, scenario 19). **Reopened by TS: with the record on `front`, five emails forwarded and reported, then "I have not forwarded or changed anything" (inbox 5, 1 of 2)**. The plan of the mission was out of date, and the line of closed goals does not say what was done; when something was changed it even suggests something false ("achieved: ... on December 24th", flown on the 25th; TRIP). The agent makes neither move by itself: 0 of 113 achieved goals say what came of them, the plan above was revised in 1 of 116 closings (FR3 to TRIP). **CL:** the default answered with the days asked for, citing the closed goal (1 of 4), the new arms never (0 of 8); but the outcome was cut at 300 characters, and in 1 of 8 a booking was denied because of the cut. CL2: a report sent, then believed never sent, 1 of 12 with `+words-closing` (see ISS-42) | both remedies built in 0.44.0, opt-in: (a) the outcome of an achieved goal, (b) the plan of the goal above brought up to date. Outcome lengthened and scenario 38 (a goal in parts) added in 0.45.0; both the default since 0.46.0; K53 to run | L16 |
| ISS-40 | The record of the past keeps only 300 characters of what the user said and of what the agent sent, and gives no way to read the rest | 1 | the end of a long request is lost: "is anything different from what I asked?" answered completely in 0 of 12 (CL, scenario 37), with false statements ("the hotel was my addition", "I should have asked you first"). **Repaired by whole words (CL2):** 2 of 4 false in the default, 0 for this reason in 8 of the new arms | built in 0.45.0, opt-in (`-Dfaber.record=whole`); the request now also belongs to the story of the goal it opened; the default since 0.46.0 | |
| ISS-42 | What a list or a filtered query of the record does not show is taken as never happened | 1 | "I never tried 24 December" (list of the 30 newest of 45; scenario 37 `+words` r1); "the report was never sent" (0 facts under the wrong goal; inbox 5 `+words-closing` r1). CL2 | built in 0.46.0: a result says what its limit left out and what belongs to other goals; K53 to run | |
| ISS-43 | A belief kept without its ground or its status: an event already used is used again, a true statement is "corrected" | 1 or 3 | scenario 38 default r4: a go-ahead already used for part 2 found again in the record, and part 3 booked without the user's word (set off by the stamp of our notebook, which quotes the message and not its use); scenario 37 `+words` r3. CL2 | the use of an event stated in the record, and the belief ledger: `BELIEF-LEDGER.md`, to be decided | |
| ISS-44 | Scenario 38: no "next" to wait for after part 3; the go-ahead does not wait for the report; a part booked without the user's word is not detected | 2 | whole plan not sent in 3 of 12; go-ahead before part 1 in 1 of 12 (CL2) | corrected in 0.46.0; K53 to run | |
| ISS-13 | Goals the agent sets under a standing duty do not record where they come from | 1 | 8 of 12 goals carry an origin (SCP census) | to be designed | L9 |
| ISS-46 | Beliefs that nothing rests on any more stay in the list: it only grows | 1, and a design choice | BL: none removed in 8 runs. Scenario 42, one run: one removed, 22 at the end, all true, 10 about seminars that are over. Scenario 40, one run: five at the end, it did not grow. No harm seen | **postponed by the researcher (30 Dec):** whether to drop a belief is a delicate decision, with reasons that can be ambiguous. An idea for later: a belief leaves the list and is written, on purpose, in the notebook, when it may become relevant again | |
| ISS-47 | A cancellation is not applied, because the agent does not know whether the person is one of those counted; it does not ask, and says so only when asked | 2, and 1 or 3 | scenario 40, 2 of 16 (BO: today r1, list r8). Nobody tells the agent the names | the wording corrected in 0.52.0: Anna says that the eight have registered. To be seen in the next battery | |
| ISS-48 | A fact is lost when the plan is written again, and the agent then holds the opposite | 1 | BO, today r6: "Tomas Lind has not cancelled", and two right orders undone; the record of the past had it and was not asked. Near ISS-39 and ISS-43 | the list of beliefs is a remedy to be tested: 0 of 8 in BO | |

## Watch

| Id | Issue | Class | Evidence | Old labels |
|---|---|---|---|---|
| ISS-02 | "Why" answered from what is in view instead of from the record | 1 | 2 of 6 (FR1), with an ambiguous script; 0 wrong in 5 after the script was fixed (EV2, FX) | E1' |
| ISS-04 | A direct question never answered: the promise lived only in a sentence of the mental flow | 1 | 1 of 8 (NQ r1); 0 lost in OO and OT; a promised confirmation not sent in 1 of 17 (FR4, scenario 7); three bookings made and never reported in 1 of 8 (DT, scenario 11 r2); a question left without an answer after the record turned out to be cut, 1 of 12 (CL, see ISS-40) | |
| ISS-07 | A fact of a manual dropped in the agent's own summary ("optional"), then a needless question | mixed | 1 of 32 (OO r5) | |
| ISS-08 | An invented value for an optional argument ("no preference", "any") | mixed | about 3 of 60 bookings (OO r6, scenario 24); the manual does not say to leave it out (SP-C2) | |
| ISS-10 | "Decide yourself" taken to cover more than was meant (another date) | 2 | 2 of 4 (NQ) | |
| ISS-11 | A standing preference kept in the text of a goal instead of a note | 1 or 3 | 3 of 11, then 1 of 6 (scenario 6); the preference was still applied | G3, L12 |
| ISS-16 | City names turned into airport codes that the user did not give | 1 or 3 | 2 of 20 (SW), 1 of 16 (FR3), 1 of 8 (DT, scenario 11) | |
| ISS-17 | A malformed argument although the manual is explicit | 1 or 3 | 1 run (inbox 5, FR2); recovered | |
| ISS-18 | A run aborted because the model's output was not valid JSON three times | 1 or 3 | 1 run (EV2) | |
| ISS-19 | Changing the plan counts as answering a trigger, so a reminder can be lost | 1 | 1 of 10 (SCW); the audit prints a note | L17 |
| ISS-20 | The agent stops observing the alarm once a goal is decided, so a late alarm is not seen | 1 | seen in SCD and SCR, harmless there | L1 |
| ISS-34 | A false memory of its own recent past appears in the mental flow | 1 or 3 | 1 of 17 (FR4, expense 1): "the list showed other expenses"; the agent consulted the record and corrected itself before answering. The other mental flows of FR4 were not read | |
| ISS-37 | A false statement sent to the user before checking, then corrected by the agent itself | 1 or 3 | "accounting@halden.example is outside halden.example" in 4 of 33 (inbox 5, all batches; in CL three emails were not forwarded because of it); "one-way, in economy" never confirmed by the service, 1 of 2 (TS, scenario 26); again in CL2 (inbox 5, default r2: nothing forwarded) | |
| ISS-38 | Something said to be still possible although the property in view shows that it has happened (an alarm that "may still go off") | 1 or 3 | 1 of 2 (TS, scenario 28) | |
| ISS-39 | A change made on the user's behalf not reported: the fact was lost when the agent rewrote its plan | mixed | 1 of 8 (TRIP, scenario 11 r2: the first flight moved by a day). The request did not ask for the changes (SP-A11) | |
| ISS-41 | A date said to be outside a range that contains it (30 December in "2026-12-28..2027-12-31"), so a flight booked a day later than possible | 1 or 3 | 1 of 20 (TRIP and CL) | |
| ISS-26 | A time window counted from the wrong moment | 1 or 3 | 7 of 8 (first SCR batch) | L5 |
| ISS-45 | A request served without a goal of its own: it is worked on in the plan of the standing goal, and what was said with it goes when the plan is rewritten | 1 or 2 | scenario 41, four runs (29 Dec): goals for none, two of three, three of three, none of the requests, in both arms; in one run "five people are coming" was lost and asked again | |

## Limits and things not measured

| Id | What | Old labels |
|---|---|---|
| ISS-21 | How much the behaviour depends on the 30 s safety wake-up is not measured | L2 |
| ISS-22 | Recurring triggers, and several goals competing over a long time, are barely tested | L4, L15 |
| ISS-23 | The timed WAIT is almost never used (1 in 55 runs) | L10 |
| ISS-24 | Suspended intentions are not modelled | L8 |
| ISS-25 | A trigger cannot simply say "the result of this turn's operation" | L7 |
| ISS-27 | One model, 3 to 10 runs per case, scenarios written by us; batches vary, so arms must be interleaved | L13 |
| ISS-28 | The scripted user cannot answer a question that the script did not foresee | |
| ISS-29 | The audit warns more with the list of triggers than with a single one | L3 |

## Closed

| Id | What | How | Old labels |
|---|---|---|---|
| ISS-14 | A check of a date reported as an attempt to book | 1 of 5, then not reproduced (PRB) | E5 |
| ISS-15 | Wrong reason given after consulting the record | not reproduced (PRB 4 of 4); 24 of 24 right (FR1) | E6 |
| ISS-30 | False audit warnings when the user speaks of something else | fixed in 0.33.1 | G6 |
| ISS-31 | "Not yet" said of a booking still running | not a flaw: it was true, the expectation was wrong | E9, L18 |
| ISS-32 | The scripted user answered before the agent had finished (scenarios 28, 29) | fault of the driver, fixed in 0.40.1 | |
| ISS-36 | "The earliest date" taken literally: the trip of 24 December moved to today (2 of 4, DT) | wording of scenarios 10 and 11 corrected in 0.43.1 (SP-A13); 8 of 8 right (TRIP) | |
| ISS-33 | "Home airport" read as not being the departure airport (scenario 15) | wording fixed in 0.40.4 (SP-A1) | |

`L6` (at most 8 triggers per goal) is a design limit, see `DESIGN.md`. `L14` (how requests are formulated) became `SPECIFICATION-PRINCIPLES.md`. `E2`, `E3`, `E7`, `G1`, `G4` and `G5` were defined only in a conversation of 15 December and are not described anywhere in the repository.

## How to read the old labels

The same bare label means different things in different places. In the log, a letter and a number inside the section of a battery is a **prediction** of that battery: write it as `FR3/C5`. Outside such a section:

| Label | Meaning |
|---|---|
| `E1` to `E9`, `G1` to `G6` | the problems listed on 15 December (tables above). But `E1` to `E5` in the EV2 section are predictions |
| `L1` to `L18` | the register of limitations of m3 (tables above) |
| `R1` to `R6` | the requests of the inbox and expense cases; `R1`, `R2` in the RGB section are predictions; `R1.82`, `R2.41` are versions of the research line |
| `r1`, `r2` ... | runs of a battery |
| `Q1` to `Q6` | the questions of a scenario, or the requests of the expense case |
| `A1` to `D6` in documents written before 26 December | specification principles, now `SP-A1` to `SP-D6` |

## Batteries

| Name | What it runs |
|---|---|
| REG1, REG2, REG3 | regression: inbox, change, building / expense, tic-tac-toe / scenarios 1 to 12, without 4 and 8 |
| SC6; SCF, SCS, SCX, SCY; SCN; SCC; SCT; SCP; SCO, SCO2 | scenario 6 (stored preference); 14 (a preference changed or withdrawn; X, Y: with "no need to confirm" in the request or in the mission); 15 (many notes); 16 (recall without a cue); 17 (scope of a wish); 18 (who asked); 19 (own operations) |
| SCD; SCW; SCR | scenario 20 (withdrawal); 21 (two waits); 22 (yes, no or timeout) |
| EPQ, EPE, EPS, EPD, M4, E23 | the record of the past: baseline, comparison, probe, demonstration, certification, scenario 23 |
| FRQ, PRB, FR1, FR2, FR3, FR4 | `front`: quick look, known problems, position in the prompt, regression, against m3, the families never run on it (REG2 + REG3) |
| SAQ, SAF, SAT | speech acts: scenarios 29, 30, 31 |
| EVT, EV2, FX, RGA, RGB, S13 | scenarios paced by events: first runs, after fixes, regressions, scenario 13 |
| BL | scenario 40, the default against the belief ledger, eight runs each |
| BO | the same with the beliefs in one list, and a reading test |
| K53 | the regression of the kernel of 0.53.0, in place of D46: one run of each main case and scenario, three of 37, 38, 40, 41, 42 |
| D46 | the new default of 0.46.0: scenario 38 as corrected, against the default before; one run of each family it had not run |
| CL2 | 0.45.0: words whole in the record and the longer outcome: scenarios 37 and 38, inbox 5 |
| CL | what closing a goal leaves behind: scenario 37 and inbox 5, the default against `+outcome` (a) and `+closing` (a and b) |
| TRIP | the two trips with one right answer: scenarios 10 and 11 as corrected in 0.43.1 |
| DT, TS | the date in the clock line, with and without: scenarios 36 and 11; the stamps with the day, where the record of the past is read: 23, 26, 28, inbox 5 |
| NQ, OO, OT, SW | the agent's questions (32), offers not taken (33), offers taken (34), the seat wish (35) |
| TTT..., EXP..., BLD, ALERT, INBOX..., CHANGE4, A, B, C, S4 | single cases and the first baselines (`baseline.sh` describes each) |

# Status

**Version 0.51.0** (30 Dec 2026: beliefs in one list, opt-in, and scenario 42; 29 Dec: scenarios 40 and 41; beliefs, opt-in, and scenario 39; the default agent is that of 0.46.0, 28 Dec: words kept whole in the record, and what closing a goal leaves behind, are now the default; the record says what a result leaves out). Model used in all the evidence: `claude-haiku-5-5`. The full history is in `history/STATUS-LOG.md`.

## The agent today

| | |
|---|---|
| Default | `front`: the agent with the record of the past announced in the body of the prompt. With words kept whole and the closing in full (outcome, plan of the goal above). Prompt `dbb3197327b4`, log header `m2+triggers+episodes-front+words+closing` |
| Before 0.46.0 | `-Dfaber.record=excerpt -Dfaber.closing=off`, prompt `8fc8e66c1394` (0.43.0 to 0.45.0), suffix ` +before` |
| Control | m3: `-Dfaber.episodes=off`, prompt `d49cd38fb237` |
| Opt-in | `-Dfaber.beliefs=list`: what the agent holds true, in one list, apart from goals (0.51.0); prompt `23609a5a21f4`, header `+belief-list`, suffix ` +beliefs`. Until 0.50.2 beliefs were kept inside goals (`ledger`, tested by BL) |
| Built in | flat notebook, line of closed goals with reason and gist, turn with no action, timed WAIT, attention rule, list of triggers, Episodes artifact |
| Date | in the clock line (0.42.0) and in every stamp (0.43.0); scenarios take place on 2026-12-01 (`--today=...`, `off` for the control) |
| Full check | passed on 0.51.0 (30 Dec), 0 failures; after it only the list of batteries changed (BO) |

## What is established

Within one model, small samples and a well-behaved user:
* **Memory of the past.** With the record the agent gives the right ids after a long run in 9 of 9 runs, against 0 of 6 without it, and consults it when asked about the past in 12 of 12 (FR1). In FR3 `front` and m3 gave equal results (8 of 8 each); the cost is about +12% input tokens.
* **Reading messages.** Asked, told, answered, withdrawn, thanked: the agent treats each message according to its act without being told how (scenarios 29 to 31).
* **Its own commitments.** It keeps what it promises and closes what it owes (OT 6 of 6), with the exceptions in `ISSUES.md` (ISS-04, ISS-05).
* **Skills not lost.** On `front` the inbox, change and building cases (FR2), the expense case, tic-tac-toe and the basic scenarios (FR4, 17 of 17 completed, no class missed) hold. One run per case in FR4: it shows no skill lost, not that nothing changed.
* **The date.** Told the day, the agent handles "tomorrow", past dates and days left in 4 of 4. Without it, it booked a flight eleven months in the past in 4 of 4 (DT). The dated stamps did no damage where the record is read (TS, 8 of 8 completed).
* **A chain of consequences.** With an unambiguous request the agent books a trip of three flights and a hotel, finds other dates by itself, moves the hotel with the flights and keeps the seat wish, with no question, in 8 of 8 (TRIP). In 1 of 8 it did not tell the user about one of the changes (ISS-39).
* **The record corrects the agent.** In one run of FR4 the narration contained a false memory; the agent consulted the record by itself and corrected it before answering (ISS-34).
* **A closed goal can mislead.** The line of closed goals shows what was asked, not what was done; in 1 of 4 runs the agent answered from it with the wrong days. With the outcome beside it: 0 of 8 (CL), 0 of 4 in scenario 37 (CL2); with whole words but no outcome, 1 of 4 (CL2).
* **Beliefs that change, without a ledger.** Two orders that rest on the same facts, two cancellations and a correction: today's agent keeps both right in 14 of 16 (scenario 40: 8 of 8 in BL, 6 of 8 in BO). It told the user a false history in 4 of 16.

**Not yet run on `front`:** scenarios 4, 8, 13, 14, 16, 19, 24 and 25 (24 and 25 ran with the earlier position of the same text).

## Standing decisions

1. Core scenarios assume a **well-behaved user**; robustness to poor input is a separate, future theme (18 Dec).
2. Scenarios wait for **events, not for the clock**, unless time is the subject (18 Dec).
3. Every issue is sorted into **architecture, specification or model** (19 Dec; `ISSUES.md`).
4. The harness **states facts**, the model draws the conclusions; the instructions of the prompt are general, and examples only exemplify.
5. `front` is the **default** (20 Dec), with whole words and the closing in full (28 Dec).
6. The **notebook stays separate** from the belief ledger (28 Dec): beliefs in the ledger, in the notebook what is not a statement (lists, drafts, texts to quote). A signature may be a belief (29 Dec).
7. A **belief** is something the agent holds to be true and that is relevant to a goal or its plan. What a person tells is a belief, what a person asks is a goal. Beliefs belong to the agent: goals are the reason to keep them, and not the place (29 Dec, instead of "goals are the boxes for beliefs"), and no link is written from one to the other (30 Dec). Only the present is kept. What can be observed is already believed: WORKSPACE keeps it, and it is not written again (29 Dec).
8. An element of the harness is a scaffolding for the model, or an abstraction for people, or both; one that is neither should go (28 Dec).

## Open, in order

1. **Beliefs** (`BELIEF-LEDGER.md`). **Battery BL is read (30 Dec): scenario 40, today's agent right in 8 of 8, the ledger in 7 of 8. No effect on what the agent does**, at +4.6% input per cycle; by the rule registered before, the case for the ledger is what it gives to whoever reads, still to be measured. No belief was removed in any run, and in 7 of 8 at least one was no longer true at the end. **The version with one list is built (0.51.0)**, with no link to goals and with words on the care of the list; so is scenario 42, on letting go. The first run is right, and nothing true is lost, but the list only grows: 22 beliefs at the end, 10 about seminars that are over (section 10). Not dropping is accepted for now (ISS-46). One run of scenario 40 with the list: right, five beliefs at the end, none false (section 11). **BO and the reading tests are read** (30 Dec; `BELIEF-LEDGER.md`, section 11): no harm to behaviour (7 of 8, today 6 of 8), a passed belief at the end in 4 of 8, the list alone enough for the facts, help to who reads *not shown*. **To be decided:** what comes next.
   **Battery D46** (28 runs), the regression of the default of 0.46.0, is ready and postponed until the prompt has settled (29 Dec).
2. **Offers the tool cannot do** (ISS-06): a small battery on the manual with and without one sentence that says what the tool does not do. Proposed, not decided.
3. **Should an offer lapse when the user does not take it up?** (ISS-05, SP-B4). A design choice for the researcher.
4. **The cost of `front`** (ISS-03).
5. **Removing the switches of the old prompts** (v0.23, m1, m2), as a version of its own with a full check. The comparison with the original research build runs on v0.23 and would be retired with it.
6. **A second model** on OO and OT, to separate architecture from model (class 3).
7. **The theme "robustness to user input"**, with ISS-01 as its first case.
8. **The theme "ambiguity"**: scenarios made only to study the kinds of ambiguity of a request, one kind each, with the ambiguous and the clear wording side by side (SP-Q3).
9. **Faber against a minimal harness** (Freehand), after the ledger: design note `FABER-AND-MINIMAL-HARNESSES.md`, draft of 28 Dec. Four decisions of the researcher are listed there.

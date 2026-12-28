# Status

**Version 0.45.0** (27 Dec 2026: words kept whole in the record, and what closing a goal leaves behind, both opt-in; the default agent is that of 0.43.0). Model used in all the evidence: `claude-haiku-5-5`. The full history is in `history/STATUS-LOG.md`.

## The agent today

| | |
|---|---|
| Default | `front`: the agent with the record of the past announced in the body of the prompt. Prompt `8fc8e66c1394` (`cf8c7f9b0b5a` until 0.42.0), log header `m2+triggers+episodes-front` |
| Control | m3: `-Dfaber.episodes=off`, prompt `d49cd38fb237` |
| Built in | flat notebook, line of closed goals with reason and gist, turn with no action, timed WAIT, attention rule, list of triggers, Episodes artifact |
| Date | in the clock line (0.42.0) and in every stamp (0.43.0); scenarios take place on 2026-12-01 (`--today=...`, `off` for the control) |
| Opt-in, to be tested | `-Dfaber.record=whole` (words whole in the record, `08a37a9a9916`); `-Dfaber.closing=outcome` (an achieved goal says what came of it) and `=full` (also the plan of the goal above is revised), first form tested in CL; with whole words `0015145825f3` and `dbb3197327b4` |
| Full check | passed on 0.45.0 (27 Dec), 0 failures |

## What is established

Within one model, small samples and a well-behaved user:
* **Memory of the past.** With the record the agent gives the right ids after a long run in 9 of 9 runs, against 0 of 6 without it, and consults it when asked about the past in 12 of 12 (FR1). In FR3 `front` and m3 gave equal results (8 of 8 each); the cost is about +12% input tokens.
* **Reading messages.** Asked, told, answered, withdrawn, thanked: the agent treats each message according to its act without being told how (scenarios 29 to 31).
* **Its own commitments.** It keeps what it promises and closes what it owes (OT 6 of 6), with the exceptions in `ISSUES.md` (ISS-04, ISS-05).
* **Skills not lost.** On `front` the inbox, change and building cases (FR2), the expense case, tic-tac-toe and the basic scenarios (FR4, 17 of 17 completed, no class missed) hold. One run per case in FR4: it shows no skill lost, not that nothing changed.
* **The date.** Told the day, the agent handles "tomorrow", past dates and days left in 4 of 4. Without it, it booked a flight eleven months in the past in 4 of 4 (DT). The dated stamps did no damage where the record is read (TS, 8 of 8 completed).
* **A chain of consequences.** With an unambiguous request the agent books a trip of three flights and a hotel, finds other dates by itself, moves the hotel with the flights and keeps the seat wish, with no question, in 8 of 8 (TRIP). In 1 of 8 it did not tell the user about one of the changes (ISS-39).
* **The record corrects the agent.** In one run of FR4 the narration contained a false memory; the agent consulted the record by itself and corrected it before answering (ISS-34).
* **A closed goal can mislead.** The line of closed goals shows what was asked, not what was done; in 1 of 4 runs the agent answered from it with the wrong days. With the outcome beside it: 0 of 8 (CL).

**Not yet run on `front`:** scenarios 4, 8, 13, 14, 16, 19, 24 and 25 (24 and 25 ran with the earlier position of the same text).

## Standing decisions

1. Core scenarios assume a **well-behaved user**; robustness to poor input is a separate, future theme (18 Dec).
2. Scenarios wait for **events, not for the clock**, unless time is the subject (18 Dec).
3. Every issue is sorted into **architecture, specification or model** (19 Dec; `ISSUES.md`).
4. The harness **states facts**, the model draws the conclusions; the instructions of the prompt are general, and examples only exemplify.
5. `front` is the **default** (20 Dec).

## Open, in order

1. **Next to run: battery CL2** (32 runs): what the agent can read back of its past was cut too short (CL; ISS-40, ISS-12). Predictions are in the log. Then decide whether `-Dfaber.record=whole` and `-Dfaber.closing=full` become the default.
2. **Offers the tool cannot do** (ISS-06): a small battery on the manual with and without one sentence that says what the tool does not do. Proposed, not decided.
3. **Should an offer lapse when the user does not take it up?** (ISS-05, SP-B4). A design choice for the researcher.
4. **The cost of `front`** (ISS-03).
5. **Removing the switches of the old prompts** (v0.23, m1, m2), as a version of its own with a full check. The comparison with the original research build runs on v0.23 and would be retired with it.
6. **A second model** on OO and OT, to separate architecture from model (class 3).
7. **The theme "robustness to user input"**, with ISS-01 as its first case.
8. **The theme "ambiguity"**: scenarios made only to study the kinds of ambiguity of a request, one kind each, with the ambiguous and the clear wording side by side (SP-Q3).

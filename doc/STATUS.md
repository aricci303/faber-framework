# Status

**Version 0.41.0** (21 Dec 2026; documentation reorganised 26 Dec 2026). Model used in all the evidence: `claude-haiku-5-5`. The full history is in `history/STATUS-LOG.md`.

## The agent today

| | |
|---|---|
| Default | `front`: the agent with the record of the past announced in the body of the prompt. Prompt `cf8c7f9b0b5a`, log header `m2+triggers+episodes-front` |
| Control | m3: `-Dfaber.episodes=off`, prompt `d49cd38fb237` |
| Built in | flat notebook, line of closed goals with reason and gist, turn with no action, timed WAIT, attention rule, list of triggers, Episodes artifact |
| Full check | passed on 0.41.0 (21 Dec), 0 failures |

## What is established

Within one model, small samples and a well-behaved user:
* **Memory of the past.** With the record the agent gives the right ids after a long run in 9 of 9 runs, against 0 of 6 without it, and consults it when asked about the past in 12 of 12 (FR1). In FR3 `front` and m3 gave equal results (8 of 8 each); the cost is about +12% input tokens.
* **Reading messages.** Asked, told, answered, withdrawn, thanked: the agent treats each message according to its act without being told how (scenarios 29 to 31).
* **Its own commitments.** It keeps what it promises and closes what it owes (OT 6 of 6), with the exceptions in `ISSUES.md` (ISS-04, ISS-05).
* **Skills not lost.** The inbox, change and building cases hold their classes on `front` (FR2, 9 of 9).

**Not yet run on `front`:** the expense case, tic-tac-toe, and scenarios 1 to 5, 7 to 14, 16, 19, 24 and 25 (24 and 25 ran with the earlier position of the same text).

## Standing decisions

1. Core scenarios assume a **well-behaved user**; robustness to poor input is a separate, future theme (18 Dec).
2. Scenarios wait for **events, not for the clock**, unless time is the subject (18 Dec).
3. Every issue is sorted into **architecture, specification or model** (19 Dec; `ISSUES.md`).
4. The harness **states facts**, the model draws the conclusions; the instructions of the prompt are general, and examples only exemplify.
5. `front` is the **default** (20 Dec).

## Open, in order

1. **Offers the tool cannot do** (ISS-06): a small battery on the manual with and without one sentence that says what the tool does not do. Proposed, not decided.
2. **Should an offer lapse when the user does not take it up?** (ISS-05, SP-B4). A design choice for the researcher.
3. **The cost of `front`** (ISS-03).
4. **Removing the switches of the old prompts** (v0.23, m1, m2), as a version of its own with a full check. The comparison with the original research build runs on v0.23 and would be retired with it.
5. **A second model** on OO and OT, to separate architecture from model (class 3).
6. **The theme "robustness to user input"**, with ISS-01 as its first case.

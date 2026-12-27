# Designing what the agent is given: requests, interaction protocols, tools and manuals

Work in progress, expanded incrementally. *(21 Dec 2026: first draft. 26 Dec: every observed entry checked against the logs; merged with the requester's guide of November, `research/REQUESTER-GUIDE.md`; labels prefixed.)*

**How to read it.** Every principle says what supports it: *observed* (a case in our logs, named), *hypothesis* (plausible, not tested) or *design choice* (a decision). All the evidence comes from one model (`claude-haiku-5-5`), with few runs and scripted users. Entries marked *(earlier prompt)* come from the requester's guide: same model, an earlier version of the agent, at most six runs per condition. Batteries and issues are explained in `ISSUES.md`.

## 0. Why this document, and its scope

The agent acts on what it is given: the user's requests, the manuals of its artifacts, the mission, the answers to its own questions. `ISSUES.md` sorts problems into (1) architecture (harness + model lack something every agent needs), (2) specification (the inputs were poorly designed), (3) model disposition. The test: *would a better-written request / manual / mission / artifact have prevented it?* Yes → class 2. This document collects what "better written" means, so that class 2 issues are prevented when scenarios and real deployments are designed, and so that a class 2 diagnosis is made by criteria and not by taste.

Scope: (A) user requests and tasks, (B) the interaction protocol between agent and user, (C) tools/artifacts and their manuals, (D) how scenarios are written so that they test the agent and not the script, (E) open questions, (F) index of cases. Not in scope: the prompt of the agent itself (the harness's text; changes there are class 1 work and need their own evidence), and robustness to careless users (a separate future theme, see SP-Q5).

## A. Formulating requests and tasks

**SP-A1. State a fact in the role it will play.** A word with a second natural meaning will be read by a careful agent in the safe sense. *Observed (one run):* scenario 15 said "my home airport is Bologna" and later asked for a flight to Paris with no origin. In FR2 r4 the agent wrote "The departure city is not stated. I will not assume Bologna" and asked "Which city will you be flying from?". The agent was right to be careful: where a person lives is not where every trip starts. Since the fact reads "my departure airport is always Bologna" (0.40.4) the origin was asked in 0 of 8 runs. *Limit:* the old wording was not run beside the new one, so 1 of 4 against 0 of 8 is not a measured effect of the wording; what supports the principle is the agent's own stated reason. *Counter-check:* scenario 17 keeps "home airport" and asks for "a flight home from Paris": the word is used for what it means, and Bologna was used as the destination in 8 of 8 (FR3).

**SP-A2. Separate three kinds of content and mark them.** (a) Standing facts and preferences, valid until changed ("I always prefer aisle seats"); (b) the task of now ("book me a flight to Paris for January 15th"); (c) exceptions for one task ("for this trip only, a window seat"). *Observed:* scenario 17, with the exception marked: the window seat went to the first trip only in 8 of 8 runs (FR3) and was carried to the second in none. *Hypothesis:* an unmarked exception is sometimes taken as a standing preference (no run without the mark exists).

**SP-A3. Say what is optional for you, not only what is optional for the service.** "Optional" in a manual means that the service accepts the call without it; it does not say whether the user cares. *Observed (one run):* OO r5 dropped the word "optional" from its own summary of the manual, asked the user about the seat, and held two bookings to the end (the scripted user did not answer). It is rare: 1 of 32 runs with a bare booking request (OO, OT, SW). *Not shown:* that saying "any seat is fine" helps; the SW battery could not tell (0 questions in 20 runs, in both arms). Rule: if a detail matters to you, or if it does not, say so.

**SP-A4. Say who decides, and whether the request is already the permission to act.** Four things are worth making explicit when an action cannot be undone: what the agent may choose by itself, what it must ask, whether it should confirm before acting, and whether you can be reached. *Observed:*
- **Permission.** "No need to confirm anything with me: just book it", in the request or in the mission, removed the question "shall I book it?" (0 of 20), but not the question about the seat (2 of 20): the agent read the sentence as covering permission, not a missing detail (SCX, SCY). The comparison is weak, because in that session the runs without the sentence did not ask either.
- **Delegated choice.** "Please book the closest available date before December 24th" gave 23 December in 6 of 6, with no question (OT).
- **Not reachable.** When the request said that nobody could be asked, the agent asked nothing in 4 of 4, against 2 of 4 in the control (NQ). But "decide yourself" was read broadly: in 2 of 4 it also replaced the requested date. *(earlier prompt)* The same sentence removed the questions of the kind "which option do you want?", less those about a real conflict.
- **Silence.** On a complete request the behaviour varies: 2 of 4 runs asked for a yes in FR2 ("booking commits money") and 0 of 8 in FR3, with the same wording.

**SP-A5. Do not leave a condition that nobody can check.** A request is complete relative to the tools. If a fact can be read as a condition (a budget, a deadline, an approval), say what to do with it, and check that some tool returns what is needed to verify it. *Observed:* scenario 15 states "my monthly travel budget is 800 euros" and the booking tool returns no price. The agent noticed. In FR2 two of four runs did not book and gave the unverifiable budget as a reason, or one of the reasons, to ask first (run 1: "the 800 euro monthly budget [...] cannot be verified, and ask for confirmation before booking"; r3 similar). In FR3 8 of 8 booked, and 7 of 8 told the user that the price could not be checked (m3 r4 did not). In this scenario the budget was meant as a distractor: for the agent it was not.

**SP-A6. One request at a time, then wait for its closing.** *Design choice* (standing principle 1, 18 Dec). A message with two tasks is two requests; if both are meant, say so and give the order. Overlapping questions are a subject of their own (ISS-01), not something to create by accident.

**SP-A7. Refer to things by the names and ids that the tools return.** "flight-1" is unambiguous; "the first flight" needs a rule for "first" (booked first, or departing first?). *Hypothesis:* no scenario compares the two.

**SP-A8. Dates and numbers in absolute form, one convention.** "15 January 2027", not "next Friday", unless the scenario is about relative dates (then the clock is part of the specification). Relative dates need an agent that knows the day: ours does since 0.42.0. *Design choice.*

**SP-A9. For a standing request, say from when.** "Forward any PDF that Greg sends you" does not say whether those already in the inbox count. *Observed (earlier prompt):* with "this includes any such email that is already in the inbox" it was forwarded in 6 of 6 runs, against 3 of 6 without.

**SP-A10. State the requirement of the domain, not a generic caution.** *Observed (earlier prompt):* "avoid waste, prefer what can be undone" only moved the problem from one mismatch to another, and with one of the two prompts tried it stopped the agent before booking, since every booking is final. "The hotel nights must match the stay" removed it: no mismatch in 6 of 6 runs, against 2 of 6 with the generic sentence and 0 of 6 with neither. If a relation and a literal value can collide (the flight moves, the hotel date was given), say which one wins.

**SP-A11. Say when it is done and what to report.** The closing condition ("let me know once it is all booked") and the content of the report (what was decided, assumed, left open). *Observed (earlier prompt), indirectly:* the agent closes the goal on the requester's condition and reports its assumptions when there is room for them. *Observed:* asked only for "the complete itinerary", in 1 of 8 runs it did not say that one flight had been moved by a day (scenario 11, TRIP). If you delegate a choice, ask to be told what was changed.

**SP-A12. Leave out your guesses.** A value you only assume (a date, a method) becomes part of the goal as if you had required it. Contingencies you did not specify are the agent's own, and belong in its plan. *Design choice*, from the separation of goal and plan (`DESIGN.md`, section 3).

**SP-A13. A superlative needs a reference.** "The earliest", "the closest", "the cheapest": of what, and starting from when? *Observed:* a trip of 24 December, to be rebooked "for the earliest one that works": in 2 of 4 runs the flight was moved to that same day, 1 December, 23 days early and with no way to cancel (scenario 11, DT). "The closest available date before December 24th" gave the intended date in 6 of 6 (OT). Say "the first available date after the one I asked for": with these words, and with what happens to the hotel said, the trip was booked as meant in 8 of 8 (scenarios 10 and 11, TRIP; not run beside the old wording).

## B. The interaction protocol: what a good conversation with the agent looks like

These are principles for protocols in which the agent may ask the user; the speech-act work (`MESSAGES-AND-SPEECH-ACTS.md`) gives the vocabulary.

**SP-B1. One open question at a time, answerable in one message.** The agent should ask about the user's world (which date, which seat), and the user's reply must have one thing to refer to. *Observed:* in scenario 28 the agent had two questions open (another date for Paris-Berlin? book Rome-Paris?) when the user said "No, I will take the train instead". The agent later gave a wrong reason for the missing booking in 2 of 4 runs (EVT). With the first question closed by the user before the second was asked, it was right in 5 of 5 (EV2 3 of 3, FX 2 of 2). The user can help too: "No, thank you: leave Paris to Berlin for now" names what it answers.

**SP-B2. The user speaks when the agent has finished its turn.** The driver of a scenario, or the channel in a real deployment, should wait until the agent has settled, not only until it has said something, because its first message is often an acknowledgement. *Observed:* scenario 29 released "Yes, go ahead." after an acknowledgement, while the agent was still looking up dates; the yes answered nothing and Rome-Paris was not booked (RGB, 1 run). With the wait corrected (0.40.1) it was booked in 2 of 2 (FX). A fault of the script, not of the agent.

**SP-B3. An acknowledgement is a promise: define what closes a request.** Two messages for one request (acknowledgement, then result) are common and harmless if the second always comes. *Observed:* 6 of 36 messages in OO and 14 of 30 request replies in OT were acknowledged first, and the result always followed. What the acknowledgement says also binds the agent: in FR2 (scenario 17, run 1) it wrote "I'll confirm the options with you before booking", and then asked for a yes in order to "keep that promise", although the user had not asked for it. *Observed:* a courtesy ("Thank you, that is all for now") got no reply in 1 of 6 runs in OO and 1 of 6 in OT, which is a correct reading. The protocol should say what counts as closed, and whether a courtesy needs a reply (*design choice*).

**SP-B4. Say what happens to an offer that the user does not take up.** *Observed:* in OO the agent offered other dates for Paris-Berlin in 3 of 6 runs and the user moved on: two runs dropped the offer, one (r6) repeated it in three later messages as an item "waiting" for the user. When the user did come back to it (OT), 6 of 6 were right and nothing stayed open. *Design choice to make:* an offer lapses when the user moves on, unless the user takes it up. Where the rule belongs (mission or prompt) is open (SP-Q2).

**SP-B5. An offer should be something the tools can do.** *Observed:* offers of things that the manual does not have (changing the seat or the class after booking, a return leg, a check of the booking): 3 of 6 runs in OO (one of them generic: "if you want to change or add anything"), 6 of 20 in SW; and questions about parameters that do not exist (cabin class) in OT. The remedy on the side of the specification is SP-C5; checking an offer against the manual is the agent's side (class 1).

**SP-B6. Standing instructions need a place to live and a clear way to be withdrawn.** *Observed:* a stored preference is applied later without being repeated: the aisle seat in 4 of 4 (scenario 6, FR2) and in 8 of 8 (scenario 15, FR3). A withdrawal ("Forget what I told you about my seat") is normally respected, but it does not say what holds from then on: in 1 of 2 runs of EV2 (scenario 31, r1) the agent then asked which seat to book, and the request stayed open. When withdrawing, say what replaces it ("no preference from now on").

## C. Designing tools and artifacts, and writing their manuals

The agent knows a tool only through its manual and its replies. A "good" tool is one an attentive reader can use without guessing.

**SP-C1. The manual says what the tool is for, then how, then the exceptions.** Same structure as the system prompt: concept first, mechanism and rules after. A one-paragraph purpose, then the operations, then the details. *Design choice* (prompt convention, extended here).

**SP-C2. For every operation: what it does, each argument with its type, what happens when an optional one is left out, what comes back, and how it can fail.** *Observed (a gap):* the manual of the flight service says that `seat_preference` is optional and to pass a standing preference if there is one; it does not say to leave it out when there is none. Most runs leave it out; a few invent a value ("no preference" twice in OO r6, "any" in scenario 24), which the service then records as if it were a wish. *Observed (no gap):* see SP-C9, inbox 5. *Hypothesis:* a well-formed example of a call prevents malformed arguments better than a sentence.

**SP-C3. The reply carries the facts that the task will need, or the manual says that it does not.** *Observed:* the booking reply has an id, a date and a seat, and no price, so a budget cannot be checked (SP-A5). The manual does not say that prices are not available: the agent finds out by looking.

**SP-C4. A failure says why, and what to do next.** *Example from our tools:* the flight service answers "no seats available on 2026-12-24 for Paris-Berlin — try list_available_dates for alternatives": the reason and the next step. Not measured: we have no version with a bare "failed" to compare.

**SP-C5. State what the artifact does not do.** The absence of an operation from a manual does not tell the reader that it does not exist elsewhere, and the agent sometimes offers it (SP-B5). One sentence may prevent this ("A booking cannot be changed or cancelled here; prices are not available"). *Hypothesis:* the cheapest one to test, with and without the sentence; the stimulus is known to occur in about a third of the runs.

**SP-C6. The same word for the same thing across artifacts, manuals and requests.** "Origin" in the tool, "departure" in the request, "home airport" in the user's life: at each step the agent has to translate (SP-A1). *Hypothesis* beyond the case of SP-A1.

**SP-C7. Give every result an id, and let the agent ask for the results again.** *Observed:* `flight-01` returns an id but only shows the last request, so in a long run the ids are lost: complete in 0 of 6 runs without the record of the past, and in 9 of 9 with it (scenario 26: EPQ, EPE, M4). The agent never invented one. An operation that lists the bookings would solve it inside the tool, for any agent; the record of the past solves it for tools that lack one.

**SP-C8. Examples illustrate, they are not the rule.** State the rule in general terms, then exemplify. *Design choice* (the researcher's standing preference for the prompt, extended to manuals). In 0.33.0 the domain examples were taken out of the manual of the Episodes artifact for this reason; the effect was not measured separately.

**SP-C9. When a call surprises you, read the manual first, then decide.** Sometimes the manual has a gap (SP-C2, the seat). Sometimes it does not: *observed*, inbox 5 (FR2): the agent passed `recipients` as a bare string and the first forwards failed, although the manual says "a list of email addresses, even when there is only one". The agent recovered, checked its record and reported no duplicates. This is not a specification fault: without this check every slip would be blamed on the manual.

**SP-C10. A service offers only what can still be chosen.** *Observed:* the flight service lists dates from 1 January 2026, in December. Asked for "the earliest date that works", the agent read it as 1 January, saw that it made no sense, and asked, although told not to (scenario 11, FR4 and REG3R r2). Two gaps met here: the service offers past dates, and the agent was not told the day (ISS-35).

## D. Writing scenarios so that they test the agent

**SP-D1. State, before the run, what is right: a `[TRUTH]` line computed from the world, not from the agent's reply.** The scoring is against the world (bookings, forwards) and then against the words.
**SP-D2. The user is well-behaved in core scenarios** (clear, one request at a time, answers the agent's questions). Departures from this are separate scenarios, named as such.
**SP-D3. The driver releases messages on events (probes: settled, quiet, alarm fired), not on the clock**, except in scenarios about time.
**SP-D4. A test needs a stimulus and a control in the same batch.** *Observed:* in SW neither arm asked about the seat (0 of 20), so the test says nothing about the effect of the sentence: "uninformative", not "no effect". *Observed (our own mistake):* after FR3 we wrote that the new wording of scenario 15 had removed the "Shall I book?" of FR2. It cannot be concluded: the same question disappeared in scenario 17 too, whose wording had not changed, and no arm of FR3 had the old wording.
**SP-D5. The wording of a scenario is a specification too.** Before attributing a behaviour to the agent, read its stated reason in the log, then reread the scenario with its eyes (SP-A1, SP-A5: a "distractor" can be a real condition for the agent). After a change of wording, old and new numbers are not comparable unless both are run together (SP-D4).
**SP-D6. Register predictions before running; never edit them afterwards; own errors go into the record** (already the practice).
**SP-D7. A scenario has its own day.** If the script names dates, the scenario takes place on a fixed day before them, and says so in the header: the real date makes a request stale, and the result depend on the day of the run (0.42.0: scenario 11 asked for 24 December, and it was the 26th). *Design choice.*

## E. Open questions (to be worked out)

* **SP-Q1.** What is the minimal manual that makes the agent ask about a detail that matters and stay silent about one that does not? (SP-A3, SP-C2; candidate: a scenario in which the detail matters to the user, with the stated and the unstated variant.)
* **SP-Q2.** Where does a protocol rule live: in the mission of the agent, in the manual of the channel artifact, in the prompt? (SP-B3, SP-B4.) The sorting is class 2 versus class 1 and needs a decision per rule.
* **SP-Q3.** A catalogue of ambiguity types for requests: lexical (SP-A1), referential ("it", "the first"), scope ("this trip only"), authority (SP-A4), quantifier ("always"), temporal ("later"). To be built from cases, not from a textbook. Cases met so far, all by accident, in scenarios made for something else: a word with two roles ("home airport", SP-A1); a superlative without a reference ("the earliest", SP-A13); a literal value that a relation makes stale (the hotel of scenario 11, SP-A10); a fact that may be a condition (the budget, SP-A5); a request that may or may not be the permission to act (SP-A4); an answer with two possible questions (SP-B1). *Decided on 27 Dec 2026:* a future set of scenarios devoted to them, one kind each, with the ambiguous and the clear wording in the same batch. What counts as good behaviour has to be fixed first: to ask, or to act and say what was assumed.
* **SP-Q4.** Do the principles hold for another model? The comparison is the class 3 test (`--model=ID`, same scenario and harness). Until then each *observed* is "model-bound".
* **SP-Q5.** The theme "robustness to user input" (overlapping questions, ISS-01, contradictory messages, withdrawals mid-operation) is deliberately outside this document's rules of the good user, and needs its own principles (what the harness may state as facts, e.g. "messages not yet answered", what the agent must do).
* **SP-Q6.** Cost of specification: the more text in the manual, the more tokens per cycle (ISS-03: `front` costs about +12% input tokens). A principle for length: say it once, in the place the agent reads at the moment of need.
* **SP-Q7.** How to give a request template to real users (a form that forces SP-A2's three kinds) without removing the natural language the agent is meant to understand.
* **SP-Q8.** Tests that would turn hypotheses into evidence, cheapest first: SP-C5 (the manual with and without "cannot be changed or cancelled"); SP-A4 (with and without "book it directly", in the same session); SP-A1 and SP-A5 together (scenario 15 with the old and the new wording, with and without the budget, interleaved).

## F. Index of cases

| Principle | Case | Battery |
|---|---|---|
| SP-A1, SP-D5 | scenario 15, "home airport" / "departure airport" | FR2, 0.40.4, FR3 and its correction |
| SP-A2 | scenario 17, "for this trip only" | FR3 |
| SP-A3, SP-D4 | scenario 33 r5; scenario 35 (seat wish) | OO, SW |
| SP-A4 | scenario 14 (no need to confirm); 34 (delegated date); 32 (nobody to ask); 17 (asking for a yes) | SCX, SCY, OT, NQ, FR2, FR3 |
| SP-A9 to SP-A11 | the inbox rule, the trip with a hotel | requester's guide (R2.11, R2.13, R2.16, R2.17) |
| SP-A11 | scenario 11 r2, a change not reported | TRIP |
| SP-A13 | scenario 11, "the earliest one that works"; scenario 34, "the closest date before"; scenarios 10 and 11 corrected | DT, OT, TRIP |
| SP-A5, SP-C3 | scenario 15, a budget and no price | FR2/FR3 logs |
| SP-B1 | scenario 28, two open questions | EVT, EV2, FX |
| SP-B2 | scenario 29, the yes that came too early | RGB, FX |
| SP-B3 | scenarios 33, 34, acknowledgements and courtesies; scenario 17 run 1, the promise | OO, OT, FR2 log |
| SP-B4 | scenario 33 r6; scenario 34 | OO, OT |
| SP-B5, SP-C5 | scenarios 33, 34, 35, offers the tool cannot do | OO, OT, SW |
| SP-B6 | scenarios 6, 15; scenario 31 r1 | FR2, FR3, EV2 |
| SP-C2 | scenario 33 r6 and scenario 24, invented seat value | OO, RGB |
| SP-C7 | scenario 26, ids over a long run | EPQ, EPE, M4 |
| SP-C10, SP-D7 | scenario 11, "the earliest date" | REG3R, FR4 |
| SP-C9 | inbox 5, `recipients` | FR2 |

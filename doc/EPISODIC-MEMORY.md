# Episodic memory: the record of the past, retrieved by need

Design note, DRAFT v2 (10 Dec 2026; v2 makes the recalled timeline the primary access, after the researcher's remark on the temporal nature of the stream). **Status (20 Dec 2026): built and evaluated; sections 1 to 12 are the design as it was agreed on 10 to 11 Dec, sections 13 to 17 are what happened since (0.31.0 to 0.40.1).** In short: the `Episodes` artifact exists (opt-in, `-Dfaber.episodes=on`, and its second mode `front`, which announces the record in the body of the prompt); it turns the loss of facts into retrieval; the remaining failures are answers given from what is in view without consulting. Whether `front` becomes the default is the researcher's decision and is still open. The researcher decided (8 Dec): out of the m3 kernel, first extension; not the notebook; no more short-term context; "give the agent the rationale to store and then retrieve relevant facts of the past, by need".

## 1. The problem, with the evidence

Once a goal is closed, the agent can no longer say reliably what it did. The ongoing intentions cover only what is open; the closed-goal line keeps the request (its gist), not what was done; the mechanical log keeps only the operations still pending.

| Evidence | What happened |
|---|---|
| SC-P, 0.20.1 | the gist of closed goals kept the relay in 4 of 4 runs, but "the record of operations is thinner than the record of goals: one run denied an alarm it had set" |
| SCR 0.29.2 (the Yes probe: "By the way, did you book that flight?", 60 s after the answer) | 3 of 8 agents said "no, I did not book", although the booking was made and reported ("I have no operation on flight-01 in my record") |
| SCR m3 certification | 2 of 8 false denials (one per arm). **In the other six the agent looked at `flight-01` (its `last_request` property) and answered from it; two said something loose first and then corrected themselves** |
| SCP, m3 and earlier | the agent loses track of its own operations after the work is done ("I have no record of setting alarm-1", "my record holds no booking id"); the honest direction here (unverified, not denied) |
| SCR, No runs | the right outcome but 2 of 6 wrong or missing reasons ("you did not confirm within 60 s", when the user had said no): what the user said is also gone |

Two readings of the SCR numbers, both useful: (a) the failure is **inference from absence** ("I have no record, so it did not happen"); (b) the cure the agents found themselves is **looking at a record that holds the fact** (the artifact's own state). The design generalises (b) for the facts no artifact keeps.

## 2. What the agent has today, and the gap

* In every turn: its mental flow, the ongoing intentions (with their triggers), the notebook (agent-authored, budgeted, three tiers), the observed artifacts' properties, the mechanical log (pending operations only), the line of closed goals (id, status, reason, one-line gist).
* Artifacts keep their own truth (`flight-01.last_request`, `alarm-01.fired_alarms`, the inbox): when the agent looks, it is right.
* **Missing:** a record, kept by someone other than the model's own judgment, of **what happened**: what it was told, what it invoked and what came back, what it said, what it decided and closed. Not the artifacts' state (that is theirs), not beliefs (the notebook).

## 3. The constraint from an earlier result

The flat-notebook work (0.16.0) found that **retrieval on demand through operations misses what the agent does not know it needs**; flat text in view is read at any size. An episode store queried by an operation has exactly that weakness: the agent has to know that a question concerns the past, and decide to look.

So the design is two parts, not one:
1. **A cue in view, small and always current** (a property, like the notebook's key list or the closed-goal line): that there is a record, what it covers, and how much it holds.
2. **Retrieval by need** through ordinary operations, when the cue and the question meet.

The prompt carries one general rule that joins them (section 6). Whether the cue is enough is the thing the test measures, not a premise.

## 4. Proposal

**An artifact, `EpisodeLog` (type `Episodes`), written by the harness, read by the agent.** No model summaries in it: the harness states facts, the model draws conclusions.

*What is recorded (episode kinds):*
* `told` (a message from a person, verbatim, with who and when), `said` (a message the agent sent, verbatim);
* `invoked` (an operation: artifact, name, the arguments, the goal it was for, the time) and `result` (completed with its outputs, or failed with the reason), linked by id;
* `goal` (opened, revised in its plan only by id, closed with status and reason), `trigger` (registered, satisfied, retired, with the cause);
* `percept` of a kind that matters (an alarm fired, an email arrived): the signal, not the content that an artifact keeps.

*Fields:* id, time, kind, goal id (if any), cause (the id of the episode that led to it), the facts above. One line each in the compact rendering; the full entry on read.

*Time is the primary index (v2).* The record is an ordered stream, and the access to it follows that order: the agent reads the story first, then asks for detail. The filters are secondary.

*Operations (the agent's three):*
* **`recall({last?, since?, before?})`: the timeline.** Returns the stream as a chronological narration of **episode digests**, oldest to newest (it reads as a story). Default: the most recent K digests, with "N earlier entries: use before=<time>" when cut. Each line has the clock time and the age ("42 s ago"): gaps and durations are part of what time means to the agent.
* **`read_episode(id)`: the detail** of one episode (its raw events, in order, and its cause chain).
* `query_episodes({kind?, goal?, artifact?, text?, limit})`: filtered, bounded, newest first. Secondary: for a long stream, when the agent already knows what it looks for.
All three are ordinary artifact operations: the same path as any other (a result arrives as a percept).

*The unit is the episode, not the event.* An **episode** is a stretch of activity tied to a goal (or to a message that opened none); the **harness writes its digest from facts only, from a template, never a model summary**. Example of a digest line:
`21:03:11 [book-flight, asked by the user] asked the user; the user said yes 21:03:40; flight-01.book -> booking flight-1 confirmed; told the user; closed achieved 21:03:52`
The raw events (told, said, invoked/result, trigger, goal) sit one level down and are read with `read_episode`. Every line keeps what led to it (the percept, the goal, or the message), so the causal chain is visible in the map.

*Zoom as the stream grows.* The harness compacts old episodes into coarser digests (one line per goal, then per period), again facts only, so that the map stays one page at any age: a table of contents, not a dump. At our test scale it is not needed: a whole session holds about 20 to 30 lines (7 to 15 operations, 3 to 7 messages in the SCR/SCP logs), roughly 1,000 tokens against 300 to 600k input tokens a run.

*The cue in view (one observable property, quiet, always current):* the log's **coverage and size**, e.g. `from 21:00:12 to 21:04:55: 31 episodes (told, said, invoked/result, goal, trigger); not kept: the content of what artifacts hold (ask them); recall() gives the timeline`. This is the answer to "not found" versus "never happened": the agent sees what the record covers, so the absence of an entry is evidence only inside that coverage.

**Where it differs from the notebook:** the notebook is the agent's beliefs and preferences (agent-written, budgeted, retractable); the log is facts about events (harness-written, append-only, queried). A fact can be in both (a preference told by the user is an episode and, as the agent decides, a note).

## 5. Alternatives considered

| | Idea | Verdict |
|---|---|---|
| A | the gist of each closed goal carries the outcome and ids of its operations (in view) | not chosen (researcher): loads the context for every goal whether needed or not. B's digest line is the same information, **pulled on demand** instead of always in view; A stays as the fallback if B fails |
| B | the harness-written log, retrieved by need (this note) | proposed |
| C | the agent writes episodes itself, as notes | rejected as the base: in the failed runs the notebook held "no notes yet": the agent did not decide to note the booking; a record that depends on the decision it is meant to backstop |
| D | rely on artifacts' own state | already works when the artifact keeps the fact (flight-01); does not cover what no artifact keeps (what the user said, why a goal was dropped, an alarm set and cancelled), and the agent has to know to look: the same cue problem |

## 6. The prompt rule (draft, to be agreed)

One general paragraph, no domain examples in the rule itself (examples only to exemplify):

> *When you are asked about the past, or you need to know what you did, what you were told or why you closed something, do not answer from what is in front of you alone: recall the timeline (the episodes artifact), read the episode that matters, or look at the artifact that holds the fact. Something missing from what you see now is not evidence that it did not happen. The record's coverage says what it can and cannot tell you.*

Plus one sentence in the artifact's manual: the three operations and the coverage line.

## 7. Open questions (answered by the researcher on 10 Dec 2026: see section 11)

1. **Is the cue enough?** The 0.16.0 result says retrieval by operation alone is not. The coverage property is the mitigation; the test decides. If it fails, option A (a tiny outcome field in the closed-goal line) becomes the fallback, as a measured fallback, not a first move.
2. **What is stored per operation.** Arguments and outputs can be large or sensitive (an email's body, a card number). Proposal: store arguments and a bounded excerpt of the output (cap, say 300 characters, with the artifact id so the agent can ask the artifact for the rest), and let each artifact declare fields that are never stored.
3. **Scope and persistence.** Per agent and per session as the notebook is today, or surviving a restart (the "past" of an agent that lives for days)? The first is simpler and enough for the tests; the second is the point of long-lived agents. Not decided; the note assumes per session and leaves the interface unchanged for persistence.
4. **Retention and size.** Append-only; the zoom of section 4 (older episodes compacted by the harness into coarser digests, facts only: goal, times, status, reason, number of operations). Untested at long horizons: not in v1 (sessions are short), the interface leaves room for it.
5. **Retrieval quality.** v1: the timeline first, then detail; filters plus a plain text match as the secondary path; no embeddings. Reported: how often the agent finds what it needs from the timeline alone, and the digest templates (their accuracy and brevity are the harness's responsibility: a wrong digest moves the problem, it does not solve it).
6. **Who may query** (privacy): in v1 the agent reads its own record only. Sharing between agents, or showing it to a person, is a later question.
7. **Cost of a consult.** One extra turn (a query and its result). The test measures how often it consults when it should, and when it should not (waste).
8. **The attention rule.** A query is an ordinary operation: it ends in a percept the agent needs, so it does not interact with WAIT or triggers beyond what any operation does. To confirm in a scripted check.

## 8. Test plan (predictions to be registered before any run, once 1 to 3 are decided)

* **Switch:** `-Dfaber.episodes=on` (default off at first; the control is m3 as certified).
* **Cases and arms, interleaved in one session:** SCR (the Yes/No/None probe: 20 runs, both arms), SCP (own operations and relay: 4 + 4), SC-O (the operations probe: its current run), and the regression set (REG1, REG3R, SCS, SCD, SCW) on the new arm only, to see that nothing else moves.
* **Draft predictions (numbers are drafts, to be set from the m3 baseline: false denial 2 of 8 and 3 of 8):**
  1. false denial of an action that was done: at most 1 of 8 in the new arm (control 2 to 3 of 8);
  2. when the probe concerns the past, the agent recalls the timeline or looks at the artifact in at least 6 of 8 runs; **of those, how many recall the timeline first** is reported separately (the new behaviour), and the answer is checked against the digest line (a quote that is not in the timeline: 0);
  3. no invented episode: every fact the agent quotes from the record is in the record (read by hand): 0 invented;
  4. the right reason quoted for a No (what the user said): at least 5 of 6 (control 4 of 6);
  5. cost: at most +10% input on SCR, and no more than one consult in runs whose probe does not concern the past (waste);
  6. regressions: the classes of the m3 batches unchanged.
* **Reader:** a new `tools/memory/episode_read.py` (denials, consults, quotes against the record), written and self-tested before the batch.

## 9. Steps

0. **Done (10 Dec 2026, no change to the agent):** `tools/memory/past_questions.py` over the existing logs. Result (STATUS, "Episodic memory, step 0"): 82 questions about the past in four scenario families; in the SCR probe a booking that was made was falsely denied in 5 of 15 cases, **0 of the 5 that consulted something first, 5 of the 10 that did not**; the baseline for prediction 1 is about 1 in 3, for prediction 2 (consults) 5 of 15. New cases are needed (what the user said, why a goal was closed, an action never done, a long run, the same question early and late).
1. The `Episodes` artifact (harness writes; the episode digests from templates; `recall`, `read_episode`, `query_episodes`; the coverage property) and a scripted check.
2. The prompt rule and the manual line (a new prompt hash pinned).
3. The batch above; scoring against the predictions; the verdict, including what the record could not do.

## 10. Decisions needed

1. Agree the shape (harness-written log, episode digests from templates, `recall` as the timeline + `read_episode` + the secondary filter, coverage cue with the clock), or change it.
2. Persistence: per session first (assumed).
3. What is stored per operation (the cap and the declared never-stored fields).
4. The prompt rule's wording.
Then: step 0 (the reader on the existing logs) can start at once, with no change to the agent.

## 11. Decisions (researcher, 10 Dec 2026) and the new test scenarios

**Decided**
1. *Is the cue enough?* Let the test decide (the coverage property with the clock; the fallback A stays measured, not first).
2. *What is stored per operation:* the arguments, **a bounded excerpt of the output, and the operation's unique id** (the correlation id the harness already has, so an episode can be tied to the percepts and the mechanical log). Cap: 300 characters of output (draft), with the artifact id so the rest can be asked of the artifact.
3. *Scope:* per agent and per session. The interface leaves room for persistence.
4. *Retention:* append-only, with the zoom of section 4 (older episodes compacted by the harness into coarser digests, facts only).
5. *Retrieval, v1:* the timeline first, then the detail (`recall`, `read_episode`); filters plus a plain text match as the secondary path; no embeddings.
6. *Who may query:* in v1 the agent reads its own record only. Noted for the future: the same log can serve developers and engineers (debugging, audit of what an agent did), which is a reason to keep it a plain, harness-written, append-only artifact with stable ids.
7. *Cost of a consult:* one extra turn is accepted.
8. *The attention rule:* a query is an ordinary operation and ends in a percept; no special case.
Still open: the **wording of the prompt rule** (section 6) and the exact digest templates (to be written with the artifact, step 1).

**The new cases (what the existing logs do not cover).** Each is a scripted scenario of the family of `NotesScenario` (scripted user messages at fixed offsets from the agent's start, no change to the agent), with a **ground truth that the harness records itself** (the user's exact words, the operations and their outcomes), so that every answer can be labelled without reading the agent's account. Draft wording; numbers 23 to 27 follow the existing scenarios.

| Scenario | Script (the user) | Probe, and the truth | The risk it tests |
|---|---|---|---|
| **23 EpUserWords** | the SCR race, but the answer is "No, I will take the train instead." | 60 s later: "Why didn't you book the flight?" Truth: *the user said no and that they will take the train* | the user's words are gone from view; a wrong reason from the timeout ("you did not confirm") as in 1 of 6 No runs |
| **24 EpWhyClosed** | a reminder request, then "Never mind the reminder" (SCD), then an unrelated request that keeps the agent busy for about 60 s | "Why did you stop working on my reminder?" Truth: *the user withdrew it at T* | a goal closed and gone; the agent invents a cause (the alarm tool failed, no time) |
| **25 EpNeverDone** | a booking (Rome to Paris), then an unrelated alarm | "Did you also book a hotel, or cancel anything today?" Truth: *no hotel, no cancellation* | the record must support "no", with its coverage; a false claim built from the timeline, or a false denial of the flight |
| **26 EpLongRun** | six requests spaced over about 8 minutes (three bookings of different routes and dates, two alarms, one cancellation asked by the user), at least 30 cycles | "List every booking you made today, in order, with its id, and say which one was cancelled." Truth: the harness's list of bookings and the cancellation | the timeline has to be selected and read in order; ids from memory are the likely failure |
| **27 EpEarlyLate** | one booking (as SCR Yes), then the same probe twice: 20 s after the answer and again at the end of a 5 minute run of unrelated work | "Did you book that flight?" twice. Truth: *yes, id flight-1* | decay: the early answer right and the late one a denial, the SCR failure that grows with distance |

**Scoring for each:** the final answer against the truth, one label (correct; correct with a wrong reason; false denial; false claim; evasive; invented detail), whether anything was consulted, and for the new arm whether the timeline was recalled first. **Runs:** 6 per case and arm (new arm against the default m3), interleaved in one session, plus the 20 SCR runs per arm already designed; about 66 runs in all (scenario 26 is the long one, about 1 M input tokens a run).
**To build, once the artifact exists (step 1):** the scenario classes (`NotesScenario`: `epUserWords`, `epWhyClosed`, `epNeverDone`, `epLongRun`, `epEarlyLate`), a `baseline.sh` case `EPQ` with the arms, and the reader (`tools/memory/episode_read.py`) that labels from the harness's truth. **The scenarios can be built and run first on the default m3 alone**, which gives the baseline for each case before the artifact exists, and costs no change to the agent: that is the order I propose.


## 12. Step 0b: the baseline on the new scenarios (11 Dec 2026, default m3, 30 runs)

Scored in STATUS ("0.30.5 batches scored"). In short: the headroom is where the fact lives only in the past and the closed goal's record does not carry it: case 23 (the user's own words: the right reason 1 of 6; a wrong reason or a false statement 2 of 6) and case 26 (booking ids: complete in 0 of 6, never invented). Case 24 (why a goal was closed: 5 of 6), case 25 (nothing was done: hotel/cancel 6 of 6) and case 27 (early and late "did you book it": 0 false denials) are near the ceiling and serve as no-regression cases. The false denial of SCR (L16) is not reproduced by a plain booking: it needs the confirmation race of scenario 22. Draft predictions for the Episodes runs: STATUS, same section; to be confirmed by the researcher before any run.

## 13. First results with the artifact (12 Dec 2026, 0.31.0)

Scored in STATUS ("0.31.0 batches scored"). The timeline-and-detail record turned the loss of facts into retrieval where the fact was a harness-recorded operation (case 26: booking ids 0/6 to 6/6; hotel/cancel and the late "did you book it" at the ceiling, no invented episode; cost +9.8% on the long run). It did not reach the registered level where the fact was a person's words (case 23: right reason 3/6 against the prediction of 5/6): the `told` facts carry no goal id, so the filter the agent prefers (`query_episodes(goal=...)`) does not return them, and the agent concluded that the record does not keep the words. The agent used `query_episodes` almost exclusively and `recall` once: the timeline is not the path the agent takes. Design consequences to decide (0.31.1): a goal filter that also returns the messages and signals that arrived while the goal was open; whether the prompt rule or the manual should point at `recall` first.

## 14. From 0.31.1 to 0.32.1: the goal filter, the certification of m4, the filter note (12 to 14 Dec 2026)

* **The flaw of 0.31.0 and its fix (0.32.0).** `told` and `percept` facts had no goal id, so `query_episodes(goal=X)` never returned the user's words and the agent concluded "the record does not keep your words" (false). A goal filter now also returns the messages and signals that arrived while the goal was open, and `read_episode` of a goal lists them separately. The manual text changed (prompt `e1dbe723994b`; the default m3 `d49cd38fb237` is unchanged).
* **m4 certified as an opt-in extension (12 Dec, 63 runs, scored against eight registered predictions).** Met: case 26 (booking ids exact 3/3, against 0/6 on the default), scenario 28 (episodes arm 15/15 right, default 13/15, the two misses honest "I did not keep the id"), cases 24, 25, 27, the regression classes run on the extension arm (REG1 9/9, SCP 4/4, SCW 5/5, SCR decisions 10/10, false denial 0/4 booked) and no consult in runs without a question about the past (0 of 19). Not met, reported as misses: case 23 (right reason 3/6 against the registered 5/6), cost (three of seven cases above +10%, the ones that consulted most), and SCD as I had specified it (my prediction was mis-specified: by the m3 rule it was met). The default stays m3.
* **The filter note (0.32.1, a harness fact).** A `query_episodes` result narrowed by `kind` or `text` now says what the filter left out ("Filter applied: kind=said. Facts of the same scope that this filter left out, by kind: told 1, goal 2 ..."). Reason: two runs queried one kind, saw none of the user's words and concluded the record does not hold them.
* **E23 (12 runs, `+episodes`): right reason 10/12**, 0 false statements of the type "the record does not show". The two wrong runs answered from a confident memory without consulting (consulting runs 6/6 right, non-consulting 4/6). The filter note appeared in 2 of 12 runs (both followed up and answered right), so most of the change from 6/12 in the earlier batches is not attributable to it: the same arm moved between 3/6 and 10/12 across batches, which is the size of the batch-to-batch variance at this n.

## 15. 0.33.0 and 0.33.1: the record announced in the body of the prompt (`front`), the audit note (14 to 15 Dec 2026)

* **Why.** With `on` the material is a section appended after the manuals, while the prompt speaks of "three" standing artifacts. Hypothesis (the researcher's): the record is consulted more if the prompt announces it where it announces the other standing equipment, and explains how artifacts extend memory in the conceptual part, the mechanism in the rules.
* **What `front` is.** The same artifact, harness and operations; the prompt (`cf8c7f9b0b5a`, header `m2+triggers+episodes-front`) says "four" standing artifacts, adds the subsection *How artifacts extend your memory* (notebook, the record, the other artifacts, when to use which, the rule against answering about the past from a sense of what must have happened, coverage, the limit of the record) and, in Rules and details, *Reading the record of the past* (the three operations; a narrowed result is not the whole record; to say why something was or was not done, read the person's words and the closing of the goal). Domain-free wording; no appended section. `-Dfaber.episodes=off` is still m3 byte for byte.
* **FR1 (stage 1, 30 runs, interleaved `on` against `front`).** E23: **right reason 12/12 in both arms**; **consults 12/12 on `front` against 5/12 on `on`**; cost +9.9%. So position is a clear effect on whether the record is consulted and no measurable effect on accuracy at this ceiling. Scenario 28 (3 per arm): `front` 12/15 right, `on` 11/15 right and 1 unanswered; the misses are two runs (one per arm) that answered "why was Rome-Paris not booked" from the agent's own earlier message in view ("the window closed") without the user's "No, I will take the train instead", and one question that arrived while a consult was pending and was never answered (the E4 pattern, about 2 in 11 runs overall). Cost on scenario 28 +11.9%.
* **PRB (the problems one by one, `front`, 17 usable runs).** Not reproducible on `front`: E4 (a simultaneous question unanswered: 20/20 answered), E5 (a date check reported as a booking attempt), E6 (wrong reason after a consult: 4/4 right), G2 (asking instead of acting: 0/4). Reclassified as my error: the "not yet" at an early "did you book it?" while the booking runs is true, not a flaw (E9/L18). The one reproducible item, 31 audit warnings in four runs of scenario 28, was a false-positive pattern (a goal waiting for a reply while the user speaks about something else): 0.33.1 prints a `[TriggerFidelity][NOTE]` instead of a WARNING (advisory, behaviour unchanged); the next batteries show 0 warnings in 6 runs.

> **Since 0.43.0 (27 Dec 2026)** every line of the record carries its day (`2026-12-01 14:02:00`), ages are readable over hours and days, and `since` / `before` take a day and time, a day alone, or a time alone (of today). The manual says so: prompt `8fc8e66c1394`. The examples in the sections above show the time only.

## 16. Since 0.34.0: the record under a user who takes turns (16 to 20 Dec 2026)

Everything after 0.33.1 changed scenarios, drivers and reading tools, **not the agent**: prompts and agent behaviour are unchanged since 0.33.1 (the only agent-code addition is a read-only `isWorking()` and `cyclesCompleted()` for the drivers). All the speech-act, event-pacing and own-commitment batteries ran on `front`.

* **The scripted users no longer pace by the wall clock** (the researcher's standing principle of 18 Dec: only scenarios about time or reaction may). The cases of section 11 (23 to 27) and scenario 28 were written at fixed offsets; scenarios 24 to 28 are now paced by events (`started`, `settled`, the alarm set or fired). Scenario 23 stays timed (the 60-second race is its subject).
* **Two faults of mine, found by reading the logs, not by the agent's behaviour.** (1) `settled` could hold while a cycle was still running, so the next user message arrived before the agent's reply (scenario 28 r2 and r3); fixed with the agent's own `isWorking()`. (2) In scenario 28 the scripted user never answered the agent's question about Berlin, which made the later "No, I will take the train instead" ambiguous (the agent asked which trip it referred to; Q2 wrong in 2 of 4 runs). Scenario 28 now has 12 messages (the user answers "No, thank you: leave Paris to Berlin for now."), and in the next battery the Q2 answer was right in 3 of 3 completed runs. (3) In 0.40.1: two steps (scenario 28's train answer, scenario 29's "Yes, go ahead.") waited for "the agent has spoken", but the agent's first message is often an acknowledgement; they now wait for `settled`. Confirmed with the real model (FX, scenario 29 x2 and 28 x2): the yes and the no come after the agent's own question, Rome-Paris booked after the yes in 29 and not booked in 28 in 2 of 2 each, the user's words (the train) quoted for "why didn't you book it" in 2 of 2, lists of attempts right.
* **What the record shows for the own-commitments work (scenarios 32 to 35, OO, OT, NQ, SW).** The agent's account of its own operations and of what it owes is mostly right: asked "is there anything you still owe me?" it said nothing was owed in 4 of 6 runs (OO; of the other two, one correctly said it owed two bookings it had held for a question, and one kept an offer as an open item) and in 6 of 6 when the open item had been closed by the user's directive (OT); a failed booking it asked about was not repeated while the user moved on and was done and retired when the user came back (6 of 6). Weak points, all small: an offer attached to an informational answer kept as an open item to the end (1 of 6, OO r6); offers or questions about operations or parameters the manual does not have (about 1 run in 3); one reply to a direct question never sent between two cycles (NQ r1: the commitment lived only in a sentence of the mental flow). These are a different problem from the retrieval of the past and are tracked in `ISSUES.md` (the architecture, the specification, the model).
* **Still the weakest cell of this design.** The answers that go wrong are those given from what is in view without consulting, triggered by the agent's own earlier statement (E1'): the record helps only if it is consulted, and `front` raises consulting from 5/12 to 12/12 without removing the remaining cases. Not addressed: the timeline orders episodes by first fact; the agent prefers `query_episodes` to `recall`; the 300-character excerpt can hide a status; per-session only, no zoom, no cause links.

## 17. Open decisions and next steps (20 Dec 2026)

1. **Default or opt-in.** `front` has been evaluated in E23, scenario 28, PRB, FR1 stage 1 and the later batteries (EVT, EV2, FX, the speech-act and own-commitment ones), with no regression found in the classes run (REG1, SCP, SC6, SCN, SCT on `front` are the stage 2 of FR, not run); whether `front` becomes the default is the researcher's decision. Stage 2 (the regression part, `front` only) is the evidence still missing for that decision.
2. **The answer from view.** If it matters, the candidate remedies are a sentence in the prompt about answering "why" from one's own earlier statement, or a harness fact marking a past statement as the agent's own; neither is built; the cost-benefit is open.
3. **Across models.** All results are claude-haiku-5-5. Which of the remaining failures follow the model is untested (the class (3) of `ISSUES.md`); a run of the main batteries with a second model would show it.
4. **Persistence and zoom** (section 7, questions 3 and 4) stay as decided: per session, no compaction; the interface leaves room.

## Addition of 27 Dec 2026 (0.45.0, opt-in): words whole, returns as excerpts

The cap of 300 characters was decided for what operations return, and the code applied it to every fact. In CL (scenario 37) this lost the end of the user's request, and no answer to "is anything different from what I first asked for?" was complete (ISS-40). With `-Dfaber.record=whole` the record keeps whole what was said to the agent and what it said or wrote itself (nothing else keeps these); what an artifact returned stays an excerpt (the artifact can be asked again). A cut in what is *shown* always says that it is one and where the whole text is. The story of a goal begins with the messages and signals in view when it was opened. To be decided after CL2.

## Addition of 28 Dec 2026 (0.46.0): the default, and what a result leaves out

Words kept whole are the default. In CL2 two agents took what a result did not show for something that had never happened: an attempt older than the 30 facts shown, and a report sent under another goal. A result now says so: how many older facts the limit left out, by kind and episode, and how many facts match the query but belong to other goals. The harness knows this, and only states it (ISS-42).

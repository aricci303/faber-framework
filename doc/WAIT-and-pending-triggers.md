# WAIT and pending triggers: what is concept and what is mechanism (version 2)

**Status (26 Dec 2026): built, and the default.** Steps 1 and 2a (the turn with no action, the timed WAIT) since 0.26.0, step 2b (the attention rule) since 0.28.0, the list of triggers since 0.30.0. Not done: step 4 (ISS-25) and the `suspended` state (ISS-24). The sections below are the design as it was reasoned out, so they speak of these as proposals; the present state is in `DESIGN.md`. *Version 1 is kept as `history/WAIT-and-pending-triggers-v1.md`.*

## 0. What changed from version 1, and why

Three decisions of the researcher, which correct or settle points of version 1:

1. **"Waiting" is not a state of an intention.**Version 1 said an intention is *active or waiting* and that a trigger is "the commitment of a waiting intention". That mixed the state of an intention with the structure of its plan. An agent that waits for an event is still pursuing the intention: waiting is *part of the plan in execution*.
2. **Timed waiting is an action; event waiting is not.** Deciding to let N seconds pass is something the agent does (it chooses the duration and commits to it). Waiting for an event is not an action: it is a step of the plan, and the turn then has no action. So `WAIT` survives, but only as a real action with a parameter: `{"kind": "WAIT", "seconds": N}`. (Option 2 of the previous message; chosen.)
3. **`suspended` is postponed** to a later milestone. It is described in section 9 so that nothing in this milestone closes the door on it.

## 1. What is being asked

The prompt should reach a milestone in which **waiting** and **pending triggers** each have one stable conceptual statement, and everything that exists only to make them work with today's models and harness is **separate** from it, labelled as such, and removable when models or harness change.

* **Concept layer**: what the agent *is* (BDI: goals, intentions, plans, commitments, perception). It should read the same for any model and any harness.
* **Mechanical layer**: how a commitment is written so the harness can check it, which percepts start a turn, what is audited, what a model must be told twice because it forgets.

## 2. Where the prompt is today (a finding)

The prompt has the two parts already: *Overview of the concepts* (lines 32–104) and *Rules and details* (from 419). **The Overview says nothing about waiting or triggers.** Both first appear as an action (line ~741) and as a JSON field (line ~1043). The idea behind each is left to the reader, and the prompt spends many lines compensating: the `goal_id` on a WAIT ("a confirmed, recurring gap"), "register a trigger every time you wait, also the fourth". Both are symptoms of one thing: **waiting is stated twice**, as an action (WAIT) and as a commitment (the trigger), and neither is stated as the idea it is.

## 3. The concept (revised)

**Intentions.** An intention is *active* or *closed* (achieved, or dropped, with a reason: "aborted" is a dropping whose reason is that the goal became unachievable). *Suspended* is a third state, for a later milestone (section 9).

**Plans and their steps.** The plan of an active intention is what the agent does about it. A step is one of:
* an **action** to take now (invoke an operation, look at an artifact, a step of reasoning);
* a **conditional step**: *when E happens, do A*: the plan says what it waits for and what it will do. The checkable form of a conditional step is the **pending trigger** (condition, response, once or standing). A **reflex** is a conditional step whose response is delegated in advance to the harness: decided now, performed without deliberation.
* a **timed pause**: let some time pass, then look again.

A standing disposition (a maintenance goal) is an active intention whose plan is a rule: *whenever E, do A*; it stays after the rule fires.

**A turn.** The agent advances an active intention by taking an action or a step of reasoning. If no active intention has a step it can take now, because the next step of each depends on something that has not happened yet, the turn has **no action**. That is a decision, not an absence: the mental flow says what the agent is waiting for, and the trigger says how it will recognise it.

**Time.** There are two different things and the prompt should keep them apart:
* **A timed wait is an action of this turn**: *let up to N seconds pass.* The agent chooses N. It is used when what it needs is a moment, not an event (a result that usually comes within seconds and that nothing names; a state it wants to look at again shortly).
* **An alarm is a commitment to be notified** (a date, a time of day, a long delay). It lives beyond the turn, is an event, and a conditional step can wait on it.

**Attention: what starts the next turn.** After a step of reasoning, at once. Otherwise: when something new arrives that the agent has not seen and that matters to it: an event from the world, a failure of one of its operations, an event that a pending trigger names, or the end of a timed wait. The success of an operation the agent invoked is news only if it is waiting for it; otherwise it is delivered with the next turn and does not start one.

| Concept | Today | Under the concept |
|---|---|---|
| nothing to do now | the action WAIT, alone | a turn with no action (step 1, built, opt-in) |
| "let a moment pass" | WAIT alone, with a hidden 30 s | the action WAIT with `seconds` (step 2a) |
| "do not wake me for my own results" | the action WAIT closing a batch | the attention rule: a result starts a turn only if a trigger names it, or it failed (step 2b) |
| "I need this result" | no WAIT; the next turn starts at once | a conditional step: a trigger on the result, written in the turn that invokes it |
| the wait is checkable | a trigger *and* a WAIT | the trigger alone |

## 4. The inventory: concept or mechanism?

### 4.1 WAIT

| In the prompt today | Concept or mechanism | Under the milestone |
|---|---|---|
| WAIT is the decision to be idle ("not an absence") | concept: idleness is a decision about the state of the plans | a turn with no action; "say what you are waiting for" stays |
| `goal_id` on a WAIT, with the insistence | **mechanism**: a workaround for the audit "no intention, no action" and for a model that does not see waiting as part of a plan | gone (step 1) |
| WAIT takes no duration; use `alarm-01` for a deadline | concept (time is perceived through the alarm), but it hides a real action | **WAIT with `seconds` is the timed pause; the alarm stays for what outlives a turn** (step 2a) |
| batched WAIT: "my own results do not wake me" | concept (attention) in a mechanical form; the name says *wait* and means *do not wake me* | the attention rule (step 2b) |
| the test: "will anything I do or say next depend on how they turned out?" | concept: the criterion for expecting a result | stays, as the criterion for writing a trigger on a result |
| WAIT only as the last action; FOCUS/STOP_OBSERVING allowed before | mechanism (parse invariants) | the timed WAIT is still last-only; the rest disappears with the batched form |
| a failure wakes at once | concept (a failure is news) + mechanism (the held rule) | concept in the prompt; the rule in the harness |
| the confirmation of the agent's own FOCUS does not wake it | mechanism (the 0.22.0 fix) | stays in the harness; no prompt text |
| the idle agent wakes after 30 s | **mechanism** (a heartbeat the agent never chose) | stays at first (a safety timeout); the agent's own look-again is the timed WAIT; decide later whether the heartbeat can go |

### 4.2 Pending triggers

| In the prompt today | Concept or mechanism | Under the milestone |
|---|---|---|
| a commitment to respond later, once a condition is met | **concept**: a conditional step of a plan | moves to the Overview ("plans and what they wait for") |
| `condition` and `planned_action` in free text, echoed every turn | concept (the agent's own record of what it waits for and will do) | stays |
| `recurring`: once, or a standing rule | concept (persistence), with a mechanical lifecycle (a one-shot trigger retires when addressed) | concept in the Overview; lifecycle in the harness |
| a trigger sees only what happens from now on; look at what has already arrived | concept (the temporal boundary of perception, as for FOCUS) | moves with the perception text |
| `signal_artifact_id`, `signal_name` | **mechanism**: the machine-checkable encoding of the condition | stays, labelled as how the harness reads a trigger |
| `operation_name`, with a paragraph on why | **mechanism, caused by the percept encoding** (every operation yields an identically shaped `operation_completed`) | candidate for removal (7.5 of version 1; step 4) |
| `signal_name_alternatives` | mechanism ("either outcome") | candidate for removal with the above |
| `signal_value_contains` | mechanism (a filter) | stays |
| "include `pending_trigger` only the turn you commit or revise; resupply the whole object" | mechanism (update semantics) | stays, in the mechanical part |
| a goal has **one** pending trigger | mechanism (the data model) with a conceptual cost: a plan with two conditional steps | to decide: a list? |
| "register a trigger every time you wait, also the fourth" | mechanism (a model habit) | disappears with the lone WAIT: the trigger becomes the only way to wait for an event |
| the audit: a satisfied trigger must be addressed by an action citing its goal | mechanism (accountability) with a conceptual core (commitments are honoured) | stays in the harness; the prompt states the core |
| a trigger's matching completion wakes the agent inside a batched WAIT | mechanism linking the two | the general wake rule (step 2b) |
| reflex: "would I choose differently if I thought about it again when it happens?" | **concept**: the criterion for delegating a decision | stays |
| reflex: `{name}` substitution, one-shot, disabled when it cannot act | mechanism | stays, in the mechanical part |
| `reactivity` | concept about how the agent works (turn length), apart from what to respond to | untouched |

## 5. The evidence (from `verify/real-model/`, 162 runs)

* **Idle turns** (910 end in a lone WAIT): 70% only a standing goal active; 27% every achievement goal has a pending trigger; **3%** neither, and those are legitimate (an operation in flight, the user's next message). So the plans explain the idle turn in 97% of cases. (`tools/memory/idle_measure.py`, `idle_rest.py`.)
* **Cycles with a user message** among the percepts: 511; 16 (3.1%) end in a lone WAIT: the baseline for the "no stall" prediction of step 1. (`idle_msg.py`.)
* **Triggers on results.** In turns that invoke an operation whose result matters: of **416** that do not close with a WAIT, **207 (50%)** declare a trigger on a result in the same turn; of **51** that close with a batched WAIT, **1 (2%)**. (`idle_trigger.py`; crude: same turn only.)
* **Trigger fidelity**: 21 audit warnings against 79 resolutions in the 20 console logs we have (partial).

**Not known, and decisive for step 2b:** in the turns that need a result without a trigger, how often does the result arrive with the next turn anyway, and how often would "quiet by default" leave the agent asleep until the safety timeout? A latency cost, not a wrong action; to be measured before building. **Not known for step 2a:** how often an idle turn is in fact "let a moment pass" (what duration would the model have chosen): the 30 s idle timeouts in the existing logs are the place to look.

## 6. A mechanical fact worth knowing

After an INVOKE with no WAIT the next turn starts **at once** (`sense()` drains without blocking; `settle()` does not wait), with whatever has already arrived: usually the completion of a fast operation, not of a slow one. For a slow one the agent sees nothing new and writes a lone WAIT, and *that* turn wakes on the completion. So today "wait for a result" costs two turns unless the result is fast. Under the milestone it costs none: the trigger on the result starts the turn.

## 7. The wording, side by side

### 7.1 Overview (new, after "Goals, intentions and plans")

> **Plans, and what they wait for.** The plan of an active intention is what you do about it, step by step. A step is either something you can do now, or something that depends on an event that has not happened yet: *when E happens, I will do A*. A conditional step of that kind is recorded in the plan and, so that the harness can recognise the event, as the intention's **pending trigger**. A standing disposition is an intention whose plan is a rule: *whenever E, do A*. Each turn you advance an intention by acting or by a step of reasoning. If none of your intentions has a step you can take now, because the next step of each depends on something that has not happened yet, the turn has **no action**: `<actions>` is `[]`. Your next turn starts when something new arrives that you have not seen and that matters to you. How a trigger is written is in Pending triggers; letting time pass is in Actions.

### 7.2 Actions: the list of actions (new)

*Today:* INVOKE, FOCUS, STOP_OBSERVING, WAIT (an action that is not one).

*Draft:*

> **INVOKE**, **FOCUS**, **STOP_OBSERVING**, and **WAIT**. A turn can also end with **no action** (below).

### 7.3 Actions: the WAIT bullet (step 2a, not built)

*Today:* about 12 lines on a WAIT that "takes no external action", with the insistence on `goal_id`, and about 30 more on the batched WAIT.

*Draft:*

> - **WAIT** — let time pass. Take no other action for up to `seconds` and start the next turn when they have passed, or earlier if something new arrives that matters to you. Use it when what you need is a moment, not an event: a result that usually comes within seconds and that nothing names, a state you want to look at again shortly.
>
>       {"kind": "WAIT", "seconds": 10}
>
>   `seconds` is required, a whole number of at least 1 and at most 300; it is always the last action of the turn. If what you wait for is an event, you do not wait with an action: you write it in your plan and register its trigger (see Pending triggers), and the turn has no action. For a date, a time of day or a delay that outlives this turn, set an alarm (alarm-01): an alarm is a commitment to be notified; a WAIT is something you do now.

### 7.4 Actions: no action (step 1, built; this is the 0.24.0 text, to be re-worded for the milestone)

> **NO ACTION** — a turn can end with no action at all, when none of your ongoing intentions has anything to do now. `<actions>` is then `[]` and no entry of `<intention_changes>` carries a `reasoning` object. The harness waits until something new arrives. It is a decision, not an absence: say in your mental flow state what you are waiting for, and register the trigger that makes the wait checkable.

*Re-wording for the milestone (the 0.24.0 text says "each is waiting for something specific", which is looser than the model above):* "…when none of your ongoing intentions has a step to take now: the next step of each depends on something that has not happened yet (an operation's result, a message, a date), or is a standing rule…". **Not changed for the runs in progress:** the semantics under test do not depend on the word.

### 7.5 What starts the next turn (step 2b, not built; replaces the batched-WAIT section)

> **What starts your next turn.** After a step of reasoning, at once. Otherwise when something new arrives: an event from the world, a failure of one of your operations, an event that a pending trigger of yours names, or the end of a WAIT. The success of an operation you invoked is news only if you are waiting for it; if not, it is delivered with your next turn and does not start one. So, when you invoke an operation whose result you will use (its outputs, a confirmation you will report, data you need in order to decide), write the trigger for its result in the same turn; when nothing depends on how it turns out (a notification, a command to a device), write none.

### 7.6 Pending triggers: the order of the section

1. **What a trigger says** (concept): a conditional step of a plan; condition and response in your own words; once or standing; "it sees only what happens from now on"; the reflex idea and its criterion.
2. **How the harness reads a trigger** (mechanical, labelled so): the structural fields, the update rule, what the audit checks, reflex values and failure.

### 7.7 What leaves the prompt

The WAIT bullet and its `goal_id`; the "WAIT alone" sentences; the whole batched-WAIT section (shape, the decision test as a section of its own, "a WAIT in a batch does not wait…", "never before another action"); "register a trigger every time you wait, also the fourth" (the trigger is then the only way to wait for an event); the parse invariants of the batched form. The decision test ("will anything I do or say next depend on how they turned out?") **stays**, now as the criterion for writing a trigger on a result (7.5).

## 8. The steps, in order, each measured before the next

1. **The turn with no action** (built, opt-in; the registered predictions are in STATUS).
2. **Timed WAIT and attention rule**, in two parts so that each can be measured alone:
   * **2a. The timed WAIT**: `{"kind": "WAIT", "seconds": N}` parsed and executed (the next turn at N seconds or earlier on news that matters); the bare WAIT stays accepted as an alias of the idle turn and of the batched form, with a console notice, so that nothing regresses while the prompt changes. Needs: a parse rule (integer 1..300), a log line, a guard, a prompt variant (7.3), and the look at the existing idle timeouts (section 5).
   * **2b. The attention rule**: the batched WAIT dissolves into the wake rule (7.5). Needs the measurement of section 5 first, and the timeout design.
3. **The prompt milestone**: the Overview paragraph (7.1), the actions list (7.2), the trigger section re-ordered (7.6), the mechanical part labelled; one new pinned prompt, certified as the closing reason is (REG1, REG3, SCP, SCS and the new batches).
4. **Optional**: the trigger as "result of this turn's invoke" (removing `operation_name`, `signal_name_alternatives` and about 25 lines); a list of triggers per goal.
5. **Later milestone**: `suspended` (section 9).

## 9. Postponed: the `suspended` state

*Decided: later.* Written down so that this milestone does not close the door.

* Today the ledger has only `achieved` and `dropped` (with a `reason`, 0.23.0). A goal put aside stays active, with "on hold" in its plan.
* A real `suspended` state: the agent decides to put an intention aside, to resume or drop it later. It would be listed apart from the intentions the agent can act on; it would carry a **resume condition**, which can use the trigger structure with "resume this intention" as the response; the rule for a turn with no action would read "no active intention has a step to take now"; the closed-goals line and the ONGOING INTENTIONS block would need a place for it.
* The prompt may only describe what the harness supports, so the Overview of this milestone speaks of active and closed intentions only.

## 10. Questions that remain (for step 2a)

* **The limits of `seconds`**: 1 to 300 is a proposal. A WAIT longer than that is an alarm.
* **A timed WAIT after other actions**: `[INVOKE, WAIT{10}]` means "invoke, then let up to ten seconds pass", with the held results delivered at the end or when something matters. Is that right, or should the timed WAIT always stand alone?
* **What the model sees afterwards**: the next turn's percepts say that the time passed (a clock line), so that an empty turn is not mistaken for an error.
* **The safety timeout**: keep the 30 s idle wake for now, as a mechanism; remove it only if the evidence of 2a shows the models use the timed WAIT where they need to look again.


## 11. Where the steps stand (0.26.0)

* **1, the turn with no action:** built (0.24.0) and scored on six batches: the model uses `[]`, no stall, cost neutral.
* **2a, the timed WAIT:** built (0.25.0); its batches are pending. Decisions: allowed after other actions, the 30 s safety timeout stays, no extra clock percept.
* **2b, the attention rule: not in the milestone.** Measured (`attention_measure.py`, 162 runs): 209 turns invoke an operation whose result matters, close with no WAIT and declare no trigger on the result; the result arrived with the next cycle in 175 and the next turn acted on it in 123. "Quiet by default" would make those wait for the safety timeout unless the model writes the trigger every time (50% today). The gain is one fewer "nothing new" turn after a slow result. Next milestone, opt-in first.
* **3, the prompt milestone: built (0.26.0)** as in sections 7.1, 7.2, 7.4 and 7.6, without 7.5 (which describes 2b); certification registered in STATUS.
* **4, the trigger as the result of the invoke: deferred**, together with 2b.
* **Later:** `suspended` (section 9).

## 12. Step 2b built (0.27.0, opt-in)

The attention rule of 7.5 is implemented as `-Dfaber.attention=event` on the milestone (STATUS: "What starts the next turn"): a turn that acted and took no WAIT is followed by a cycle when something new arrives (its own completion or failure included), not at once; a step of reasoning is still followed at once; the 30 s safety stays. Predictions are registered in STATUS before any real run; the milestone remains the default until the batches are read.

## 13. Pending triggers as a list per goal (draft, nothing built; 0.28.1 tree)

*Item 4 of section 8 ("a list of triggers per goal"), worked out from the current model, the code and the logs. The researcher decides whether and when to build it.*

### 13.1 Concept and mechanism today

**Concept (section 3):** the plan of an intention may contain several conditional steps ("when E1, do A1"; "when E2, do A2"), and at a given moment more than one of them can be pending: the intention waits for the result of an operation it has just invoked *and* for the user's answer to a question it has just asked; a standing rule (maintenance goal) waits for its event *and* for the result of what it is doing about the last one.

**Mechanism:** one slot. `Intention.trigger` is a single `PendingTrigger`; `IntentionLedger.registerTrigger` replaces it (and, if the old one was a reflex that differs, adds the goal to `replacedReflexes`, which tells the mind its reflex is gone); `pendingTriggers()` is a map goal -> trigger; the reflex engine names a rule `reflex:<goal>`; `checkTriggerFidelity` walks the map; `awaitedByATrigger` (the attention rule) walks it; ONGOING INTENTIONS prints one ` - trigger:` line per goal. The prompt says it three times: `pending_trigger` is one object, "resupply the whole object" replaces it, "a goal has one pending trigger, so one reflex". `signal_name_alternatives` is the existing escape for "either outcome" of ONE event kind on ONE artifact.

### 13.2 Evidence (`tools/memory/trigger_measure.py`, 694 goals with a trigger in all the evidence logs of `verify/real-model`)

* **491 (71%) keep one event all along; 101 rewrite the same event** (wording, planned action): the single slot is enough for them.
* **203 replace the event by a different one.** Mostly a chain, the plan's next step taking the slot: manual arrives, then the search, then the booking, then the report. 190 of these had the first trigger addressed before the replacement (a `[TriggerFidelity] resolved` in between): the slot is used correctly, one conditional step after another.
* **13 replaced it with the first one unresolved.** Read by hand from the listing (not in each log): about 7 are the same standing condition re-encoded with another signal name (tic-tac-toe, `my-mission`: `property_changed` -> `turn` -> `status_changed`), 2 are placeholders (`TBD`, "to be confirmed from the manual") replaced once the manual was read, 1 is a chain step, 1 is transient (SCF r6: the `alarm_fired` trigger was replaced for a turn by the result of `set_alarm`, and the alarm was still reported next turn), and **2 are real displacements** (REG1, inbox-5, 0.11 and 0.13: a standing "a new email arrives" or "Marta replies" overwritten by the result trigger of `list_emails` / `forward_email`; in 0.11 the model wrote the standing one back two cycles later).
* **Two conditions in the words of one trigger:** 47 goals flagged by keywords after discounting "completes or fails"; by reading the listing about 7 are really two conditions ("a user message arrives, or pending_count changes"; "a new game starts, or the person writes"; "turn returns to O, or the game ends"). The model puts the second condition in words and in `signal_name_alternatives` of other kinds (10 goals use alternatives that are not completed/failed): the structural event covers one of them, the harness never sees the other.
* So: the second conditional step is **rare in what we have run (about 1% of goals, 9 of 694 counting displacements and two-in-words together)**, and the models mostly serialise (sub-goals, one step after another) without loss. What we have run is mostly one task at a time with a single standing goal, and **step 4 (a trigger on the result of this turn's invoke) is not built**, so the case it would create (a standing rule plus a result trigger, on the same goal) is not in the data.

### 13.3 The proposed design (if built)

* **A list.** `"pending_triggers": [ {...}, {...} ]`, each with a short `trigger_id` the agent chooses (unique within the goal); the fields of today's object unchanged. Resupplying a trigger with the same id replaces that trigger only; `{"trigger_id": "x", "withdraw": true}` retires one; closing the goal retires all.
* **Compatibility.** The singular `pending_trigger` stays accepted and means the trigger with id `main`: nothing regresses, and a prompt without the list behaves as today.
* **Lifecycle.** A one-shot retires when addressed; a standing one stays; independently.
* **Audit.** One check per trigger. A satisfied trigger is addressed by an action that cites its goal (or by closing the goal). Open question: if two triggers of one goal are satisfied in the same cycle, does one action addressing the goal cover both? Proposal: yes, with one warning naming the unaddressed trigger ids when the action cites neither; cheap, and the mental flow is where the model says which it answered.
* **Reflexes.** One rule per trigger (`reflex:<goal>:<id>`); "a goal has one pending trigger, so one reflex" goes; the `replacedReflexes` notice becomes per trigger.
* **Rendering.** ONGOING INTENTIONS prints ` - trigger [id]: ...` for each; the closed-goals line is unchanged.
* **Attention rule.** `awaitedByATrigger` becomes "any trigger of any goal"; nothing else changes.
* **Prompt.** One sentence in the Overview paragraph (a plan can have several conditional steps; each is a trigger, with an id), the three one-trigger statements replaced, one example. Net length: about +10 lines, minus the "resupply the whole object" caveats that become "per id". A new pinned prompt, so a **milestone m3 candidate**, certified like m2 (REG1, REG3R, SCP, SCS plus the scenario below).
* **Size of the change (estimate):** `Intention` (a list), `IntentionLedger` (register/withdraw/resolve by id), `PlanResult` (parse list and singular), `ReflexEngine` (rule ids), the audit and the rendering in `AgentArchitecture`, guards in verify: roughly 150-250 lines and 6-8 guard cases.

### 13.4 Alternatives, and what each costs

* **A. Do nothing; say it in the prompt:** one pending trigger per goal, and a second wait is a **sub-goal** (an intention of its own, with its own trigger). BDI-faithful (an intention is a goal with its plan), no code, and what the models already do. Cost: a sub-goal for every parallel wait is overhead and clutters the ledger; the two real displacements show a model that did not see the need for one.
* **B. Widen the single trigger:** `signal_name_alternatives` becomes alternatives over (artifact, signal) pairs ("any of these events"). Small change, covers "a message OR pending_count changes"; does not cover two different responses, nor a standing rule plus a result.
* **C. The list (13.3).** Conceptually the cleanest; more prompt, more audit surface, a new thing for the model to forget (the id on resupply), and the risk that models register a trigger for every wait and multiply audit warnings.

### 13.5 Recommendation (REVISED after the researcher's objection)

*First version of this section: "do not build the list now", on the strength of the 1% in the logs. The researcher's objection, accepted:* the scenarios we ran were not designed to test reactivity at large (one task, one standing goal, one thing awaited), so a low count in them says little about the general case, and the question is conceptual before it is empirical. A plan that can react to several kinds of events is what an agent *is*; a data model that allows one forces the agent to pick one event to react to, or to fragment the plan into sub-goals whose only reason is the data model. The 1% measures how rarely our scenarios asked for more, not how rarely an agent should be able to.

So: **the list is the model** (13.3), built as the next milestone candidate (m3). The evidence is kept for what it is good for: the two real displacements (REG1 inbox-5) show the failure when it is missing, and the figures give a baseline against which a built list is compared. What the general case adds to 13.3, to be decided before building:

1. **Conditions of different kinds, with different responses.** A plan is a set of *event-condition-action* rules: "when the user answers, do A; when the operation fails, do B; when the alarm fires (a timeout), do C". Each trigger has its own condition and its own planned action, as in 13.3.
2. **Independent or exclusive?** Two shapes of "several": *independent* (each can fire, and stays or retires on its own: a standing rule plus a result) and *exclusive* (a race: the first to fire answers the need and the others become moot: "the user confirms, or declines, or 60 seconds pass"). With independent triggers only, the agent has to retire the losers by hand on the next turn, and in between a stale one can fire. Proposal: an optional `group` label; when one trigger of a group is addressed, the others of the group retire with it. (Alternatives of one event kind, `signal_name_alternatives`, are the degenerate group and stay.)
3. **One event, several triggers.** An event can satisfy more than one trigger of a goal (or of several goals). Proposal: all that match are reported as satisfied; the audit asks for an action that addresses each, one action citing the goal covering the goal's triggers satisfied in that cycle, with a warning naming those it did not.
4. **Time as an event.** A timeout among the triggers is the natural form of "or if nothing comes in N seconds": today a separate alarm (alarm-01) plus a trigger on `alarm_fired`. It works with the list (an alarm trigger inside a group); whether the harness should offer a built-in timeout condition is a later question (it would remove the dependence on the alarm artifact).
5. **Results.** With the list, step 4 (a trigger on the result of this turn's invoke) stops being a way of making the single slot do two jobs: a result trigger and a standing one coexist.
6. **Scenario to test the built list**, not to gate it: *two parallel waits on one goal* (an operation whose result is needed and a user question whose answer is needed), and *a race* (a confirmation, a refusal, or a timeout). Predictions registered before any real run; ten runs on m2 and ten on m3, same session.

*Open for the researcher:* whether `group` (exclusive triggers) belongs in the first version or follows the plain list; and the name of the id field (`trigger_id`).

## 14. The list built (0.29.0, opt-in `-Dfaber.triggers=list`)

Section 13.3 with the group, as decided with the researcher (group in the first version; `trigger_id` the field). Built on m2 as a prompt variant (`system-prompt-triggers.md`, one Overview sentence, one subsection "Several triggers on one goal", the three one-trigger statements replaced). Choices made while building, to be reviewed with the first batches: (1) an action that names the goal answers every trigger of that goal satisfied in that cycle (the audit warns per trigger otherwise); (2) a recurring trigger retires with its group when another member is addressed; (3) a cap of 8 triggers a goal, refused as malformed with the ids it has; (4) a reflex belongs to one trigger, and a rule is named `reflex:<goal>:<id>` (`main` has no suffix); (5) the time running out is an alarm among the triggers of the group (no built-in timeout condition yet); (6) the singular `pending_trigger` is the id `main` and is accepted beside the list. Predictions and the two real scenarios (21 parallel waits, 22 a race) are in STATUS.

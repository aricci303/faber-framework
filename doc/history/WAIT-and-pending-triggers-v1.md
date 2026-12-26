# WAIT and pending triggers: what is concept and what is mechanism

*Analysis and a proposed milestone for the system prompt. Written for the researcher's decision; nothing here is built except step 1 (0.24.0, opt-in, `-Dfaber.idle=empty`).*

## 1. What is being asked

The prompt should reach a milestone in which **waiting** and **pending triggers** each have one stable conceptual statement, and everything that exists only to make them work with today's models and today's harness is **separate** from it, labelled as such, and removable when the models or the harness change.

Two layers, then:

* **Concept layer**: what the agent *is* (BDI: goals, intentions, commitments, perception). It should read the same for any model and any harness.
* **Mechanical layer**: how a commitment is written so the harness can check it, which percepts wake the agent, what is audited, what a model must be told twice because it forgets. This is the layer that may change.

## 2. Where the prompt is today (a finding)

The prompt is already organised in two parts: *Overview of the concepts* (lines 32–104) and *Rules and details* (from 419). But **the Overview says nothing about waiting or about triggers.** Both first appear as fields and actions in Rules and details: the WAIT bullet at line ~741, the trigger section at line ~1043. The concept is introduced *as an action* and *as a JSON field*; the idea behind each is left for the reader to infer. That is the root of two frictions we measured:

* a WAIT must carry a `goal_id` and the model writes the bare form anyway (the prompt calls it "a confirmed, recurring gap"): the model sees waiting as the absence of an action, and the prompt argues against it in about 25 lines;
* the prompt must insist, "with the same care on the fourth occasion as on the first", that a trigger be registered every time the agent waits on an operation: the model treats the trigger as paperwork next to the WAIT.

Both are symptoms of one thing: **waiting is stated twice**, once as an action (WAIT) and once as a commitment (the trigger), and neither is the concept.

## 3. The proposed concept

**An intention is either active or waiting.**

* *Active*: it has a next step the agent can take now.
* *Waiting*: its next step depends on something that has not happened yet (an operation's result, a message, a date).
* A *standing* disposition (a maintenance goal) is waiting by nature, and stays so after what it waits for happens.

**A pending trigger is the commitment of a waiting intention**: *when C happens, I will do A* (once, or whenever). Three parts: the condition (C), the response (A), the persistence (once or standing). A **reflex** is the same commitment with the response delegated in advance: decided now, performed by the harness without deliberation.

**A turn advances an active intention**, by acting or by a step of reasoning. If no intention is active, the turn has **no action**. (An empty `<actions>` already exists for a step of reasoning; the `reasoning` object tells the two apart.)

**Attention**: the next turn starts when something new arrives that the agent has not seen and that matters to it: an event from the world, a failure, an event a trigger named. The results of its *own* operations are news only if it is waiting for them; otherwise they are delivered with the next turn and do not start one.

Consequences, in the harness's terms:

| Concept | Today | Under the concept |
|---|---|---|
| idleness | the action WAIT (alone) | a turn with no action (step 1, built, opt-in) |
| "do not wake me for my own results" | the action WAIT closing a batch | the default after acting; a result starts a turn only if a trigger names it, or it failed (step 2) |
| "I need this result" | no WAIT, and the next turn starts at once | a trigger on the result, written in the turn that invokes it |
| waiting is checkable | a trigger, *and* a WAIT | the trigger alone |

The wake rule of the harness becomes one sentence: **external events, failures and events named by a trigger start a turn; a reasoning step starts the next at once; the rest of the results of the agent's own operations wait for the next turn** (and an idle agent still wakes at a timeout, 30 s today, so that it looks at the clock).

## 4. The inventory: concept or mechanism?

### 4.1 WAIT

| In the prompt today | Concept or mechanism | Under the milestone |
|---|---|---|
| WAIT is the decision to be idle ("not an absence") | concept: idleness is a decision about the state of the intentions | a turn with no action; the sentence "say what you are waiting for" stays |
| `goal_id` on a WAIT, with the insistence | **mechanism**: a workaround for the audit "no intention, no action" and for a model that does not see waiting as pursuing a goal | gone (step 1) |
| WAIT takes no duration; use `alarm-01` for a deadline | concept: time is perceived only through the alarm | stays, under the alarm |
| batched WAIT: "results of my operations do not wake me" | concept (an attention policy) in a mechanical form (a token closing a batch); the name says *wait* and means *do not wake me*, nearly the opposite | the attention rule above (step 2) |
| the test: "will anything I do or say next depend on how they turned out?" | concept: the criterion for expecting a result | stays, as the criterion for writing a trigger on a result |
| WAIT only as the last action; FOCUS/STOP_OBSERVING allowed before it | mechanism (parse invariants) | gone with the token (step 2) |
| a failure wakes at once | concept (a failure is news) + mechanism (the held/non-waking rule) | concept in the prompt; the rule stays in the harness |
| the confirmation of the agent's own FOCUS does not wake it | mechanism (the 0.22.0 friction fix) | stays in the harness; no prompt text |

### 4.2 Pending triggers

| In the prompt today | Concept or mechanism | Under the milestone |
|---|---|---|
| a commitment to respond later, once a condition is met | **concept** | moves to the Overview ("waiting and responding") |
| `condition` and `planned_action` in free text, echoed every turn | concept (the agent's own record of what it waits for and will do) | stays |
| `recurring`: once, or a standing rule | concept (the persistence), with a mechanical lifecycle (a one-shot trigger retires when addressed) | concept in the Overview; the lifecycle in the harness |
| a trigger sees only what happens from now on; look at what has already arrived | concept (the temporal boundary of perception, the same as for FOCUS) | moves with the perception text |
| `signal_artifact_id`, `signal_name` | **mechanism**: the machine-checkable encoding of the condition; "a trigger with neither can never fire" | stays, labelled as how the harness reads a trigger |
| `operation_name`, with a paragraph on why | **mechanism, caused by the percept encoding**: every operation on an artifact yields an identically shaped `operation_completed` | candidate for removal (see 5) |
| `signal_name_alternatives` | mechanism ("either outcome of an operation") | candidate for removal with the above |
| `signal_value_contains` | mechanism (a filter on the value) | stays |
| "include `pending_trigger` only the turn you commit or revise; resupply the whole object" | mechanism (update semantics) | stays, in the mechanical part |
| a goal has **one** pending trigger | mechanism (the data model) with a conceptual cost: an intention waiting for two things | to decide: allow a list? |
| "register a trigger every time you wait, also the fourth" | mechanism (a model habit) | disappears if WAIT does: the trigger becomes the only way to wait |
| the audit: a satisfied trigger must be addressed by an action citing its goal | mechanism (accountability) with a conceptual core (commitments are honoured) | stays in the harness; the prompt states the core only |
| a trigger's matching completion wakes the agent even inside a batched WAIT | mechanism linking the two | becomes the general wake rule (step 2) |
| reflex: "would I choose differently if I thought about it again when it happens?" | **concept**: the criterion for delegating a decision in advance | stays |
| reflex: `{name}` substitution, one-shot, disabled when it cannot act | mechanism | stays, in the mechanical part |
| `reactivity` | concept about how the agent works (turn length), distinct from what to respond to | untouched; the prompt already says so |

## 5. What the evidence says (from `verify/real-model/`, 162 runs)

* **Idle turns** (910 end in a lone WAIT): 70% only a standing goal active; 27% every achievement goal has a pending trigger; **3%** neither, and those are legitimate (an operation in flight, the user's next message). The ledger explains the idle turn in 97% of cases, which supports idleness as a property of the intentions. (`tools/memory/idle_measure.py`, `idle_rest.py`.)
* **Cycles with a user message** among the percepts: 511; 16 (3.1%) end in a lone WAIT. This is the baseline for the "no stall" prediction of step 1. (`idle_msg.py`.)
* **Triggers on results.** In turns that invoke an operation whose result matters (not a note, a manual, or a message to the user): of **416** that do *not* close with a WAIT, **207 (50%)** declare a trigger on a result in the same turn; of **51** that close with a batched WAIT, **1 (2%)**. So the batched WAIT is used almost only where no result is needed, as designed; and the agent already writes a trigger on a result in half of the turns that need one. The other half is not read: some may have registered it earlier, some may rely on the next turn starting at once. (`idle_trigger.py`; the measure is crude: same turn only.)
* **Trigger fidelity** (the audit): 21 warnings against 79 resolutions in the 20 console logs we have (a partial sample).

What is **not** known, and decides step 2: in the turns that need a result without a trigger, how often does the result arrive anyway with the next turn, and how often would a "quiet by default" rule have left the agent asleep until the timeout? That is a latency cost, not a wrong action, but it is the thing to measure before step 2.

## 6. A mechanical fact worth knowing

After an INVOKE with no WAIT the next turn starts **at once** (`sense()` drains without blocking; `settle()` does not wait), with whatever has already arrived: usually the completion of a fast operation, not that of a slow one. The prompt says "take no WAIT, so that my next turn starts when the result arrives": true for fast operations, imprecise for slow ones; for a slow one the agent sees nothing new, writes a lone WAIT, and *that* turn wakes on the completion. So today "wait for a result" costs two turns (invoke, then a lone WAIT) unless the result is fast. Under the milestone it costs none: the trigger on the result starts the turn.

## 7. A side-by-side draft of the wording

### 7.1 Overview (new, ~12 lines, after "Goals, intentions and plans")

> **Waiting and responding.** An intention is either one you can advance now or one that is waiting: its next step depends on something that has not happened yet (an operation's result, a message, a date). A waiting intention records what it waits for and what you will do when it comes: its **pending trigger**. A standing disposition is waiting by nature: its trigger is its condition, and it stays after it fires. Each turn advances an intention you can advance now, by acting or by a step of reasoning. If none can be advanced now, the turn has **no action**: `<actions>` is `[]`. The next turn starts when something new arrives that you have not seen and that matters to you. How a trigger is written is in Pending triggers.

### 7.2 Actions: the WAIT bullet (step 1, built)

*Today:* `- WAIT — take no external action this turn, having explicitly decided to wait for a specific pending operation or event … {"kind": "WAIT", "goal_id": "book-trip"}, not the bare {"kind": "WAIT"} …` (about 12 lines, with the insistence on `goal_id`).

*Draft (this is the text of the 0.24.0 variant):*

> **NO ACTION** — a turn can end with no action at all, when none of your ongoing intentions has anything to do now: each is waiting for something specific (an operation's result, the condition of a pending trigger, an answer) or is a standing disposition. `<actions>` is then `[]` and no entry of `<intention_changes>` carries a `reasoning` object. The harness waits until something new arrives. It is a decision, not an absence: say in your mental flow state what you are waiting for, and register the trigger that makes the wait checkable.

### 7.3 Actions: the batched WAIT (step 2, not built)

*Today:* about 30 lines (shape, "before you close a batch with WAIT, ask…", "a WAIT in a batch does not wait for these results…", "WAIT can never come before another action…").

*Draft:*

> **What starts your next turn.** After a step of reasoning, the next turn starts at once. Otherwise it starts when something new arrives: an event from the world, a failure of one of your operations, or an event a pending trigger of yours names. The success of an operation you invoked is news only if you are waiting for it; if not, it is delivered with your next turn and does not start one. So, when you invoke an operation whose result you will use (its outputs, a confirmation you will report, data you need in order to decide), write the trigger for its result in the same turn; when nothing depends on how it turns out (a notification, a command to a device), write none. If you need to be woken by a deadline, set an alarm.

### 7.4 Pending triggers: the order of the section

*Today:* one block that runs from the idea to the encoding, the lifecycle, the audit, the habit warnings and the reflex.

*Draft order (the text mostly exists; this is a re-ordering with two headings):*

1. **What a trigger says** (concept): condition and response in your own words, once or standing, "it sees only what happens from now on", the reflex idea and its criterion.
2. **How the harness reads a trigger** (mechanical, labelled so): the structural fields, the update rule (resupply the whole object), what the audit checks, reflex values and failure.

### 7.5 One candidate simplification of the mechanical part (for discussion, not for now)

Half of the encoding paragraph exists because `operation_completed` does not say *which* operation. A trigger written as the **result of one of this turn's own invokes** (`"on": {"result_of": "flight-01.book_flight"}`, bound by the harness to the operation the turn creates, and firing for either outcome) would remove `operation_name`, `signal_name_alternatives` and about 25 lines of explanation, and would make the trigger on a result what it is conceptually: *when this resolves*. The agent cannot name the operation id in the same turn (the harness assigns it), which is why the artifact and operation name are used today. This is a change of the trigger's data model, so it is the last step, if at all.

## 8. The steps, in order, each measured before the next

1. **Idle turn** (built, opt-in): idleness leaves the action list. Registered predictions in STATUS.
2. **Attention rule** (batched WAIT and the wake rule become the trigger): needs the measurement in section 5 (what happens to results that were not declared) and a design of the timeout behaviour; the lone WAIT and the batched WAIT stay accepted as aliases during the trial.
3. **Prompt milestone**: the Overview paragraph (7.1), the trigger section re-ordered (7.4), the mechanical part labelled; the whole as one new pinned prompt, certified like the closing reason (REG1, REG3, SCP, SCS and the new batches).
4. **Optional**: the trigger as "result of this turn's invoke" (7.5); a list of triggers per goal.

## 9. Questions for the researcher

* Is the proposed concept (active and waiting intentions; the trigger as the commitment of a waiting intention; attention as "what starts the next turn") the one you have in mind? In particular: is it right that a standing disposition is "waiting by nature"?
* The timeout: should an idle agent wake at a timeout at all (today 30 s), or only on events? It is a heartbeat that exists so the model can look at the clock; conceptually it is perception of time, which the prompt says comes only through the alarm.
* One trigger per goal: keep, or allow several?
* Should the mechanical layer be marked in the prompt text itself (a fixed heading, "How the harness reads this"), or only kept apart in the order of the sections?

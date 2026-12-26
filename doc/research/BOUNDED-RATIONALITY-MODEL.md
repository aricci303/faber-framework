# Bounded rationality in Faber: a consolidated model

> **Terms** are defined in **`CONCEPTS.md`**; where a word here differs from it, `CONCEPTS.md` is right.

> **Terminology note (R1.53).** In this document "deliberation" is used for the multi-cycle working-out of a problem inside a plan. Since the principles of `FABER-PRINCIPLES.md`, **"deliberation" is reserved for the decision whether and which task to adopt**, and the multi-cycle working-out is called **reasoning** ("steps of reasoning"): the field is `reasoning`, the flag `-Dfaber.reasoning` (`--bounded-flow` is unchanged), the log line `[REASONING]`, the class `ReasoningMode`. The text below keeps its original wording.


*A draft for the researcher to correct, 28 October 2026. It states the researcher's two-level view as the frame, and adds what the experiments say and what I propose; **proposals are marked as such**. It supersedes the options table of `BOUNDED-RATIONALITY.md` §6 (in particular the idea of a DEFER or CONTINUE action), and it takes the design lessons of `TIME-AWARENESS.md` as given. Nothing here is built.*

---

## 0. The principle

Reasoning is a process in time. Each *step* of it must be bounded, a deliberation may take many steps, and **reactivity is not a side effect of how fast the model happens to be: it is something the agent understands the need for, chooses, and revises while it works.** The two levels share the work in a fixed way:

* **the mental flow supplies awareness and policy** (what must I stay reactive to, how fast, and how will I work so as to be so), without breaking the atomicity and consistency of each step of reasoning, and **without any guarantee** of boundedness;
* **the mechanics supply enforcement** (interrupts the agent has enabled, budgets, a clock), and the **guarantee**.

## 1. Level one: the mental flow

### 1.1 The need to stay reactive comes from the task (the WHAT)

When the agent forms or revises an intention it should ask, from what the task says: *what could happen while I am working on this that I must respond to, and how soon?* And then, about itself: *what does my way of working do to that?* A single long cycle makes the agent deaf for its whole length; stepwise work leaves it responsive between steps; a deliberation may need to be one or the other, and the task says which.

**What the logs show** (proposal-motivating evidence): in T6 the request says "acknowledge any alert **as soon as it is raised**". In all nine runs, **33 of 59 plan texts mention the alert, 12 of those mention anything about responsiveness or order, and none mentions splitting the work into smaller steps**. The agents plan the *reaction* ("when the alert becomes non-none, acknowledge it"; "register a recurring trigger") and never their own deafness: the alert waited about 40 s behind a 4–6k-token cycle in every condition and every run, and no prompt we tried changed that. The gap is not that the agent cannot react; it is that it does not reason about **when it cannot**.

### 1.2 The attitude is revised as the work goes on

The same agent should become *less* reactive when nothing urgent can happen any more (the data are in, the rest is arithmetic), and *more* when the work reveals that something can (a long computation turns out to be long; a deadline turns out to be close; the environment gets noisy). **Proposal**: the attitude is **written in the narrative**, in the intention, where it is listed every turn and can be revised like any plan: *what I am staying reactive to, how fast, how I am working (one step or many), and what would change this*. A recorded attitude can be tested by the scorers, by reading it.

### 1.3 A deliberation is a first-class process, not an action

Today a turn ends in exactly one action (INVOKE, FOCUS, STOP_OBSERVING, WAIT), and a turn that only deliberates has no form. A "GO-ON-THINKING" or "DEFER" action would be a trick: it makes thinking look like doing. **Proposal: the commitment of a cycle is to an intention, not to an action.** A cycle may *advance an intention* in one of three ways: by acting (as now), by waiting for a named event (as now), or **by a step of deliberation on an open deliberation goal**, which changes only the narrative (the plan of that goal: what has been considered, what is assumed, the leaning, the next step). The harness, seeing an open deliberation that was advanced, **starts the next cycle at once** (no wait for a percept): that is a consequence of the intention being open, not an action. The deliberation **ends** when the agent decides (the goal is achieved and the decision carried into the parent's plan), drops it, or reaches a bound it set itself.

**What this changes, concretely**: the prompt's "your action, each turn, is exactly one of…"; the well-formedness rule that every *action* cites a goal (it becomes: every *cycle* advances a goal); the parsing of a cycle's output (actions may be empty when a deliberation goal is advanced); the harness loop (continue at once while a deliberation is open, with a cap); the logs and scorers (a cycle without an action is no longer "idle"). It keeps the model of plan and intention: a deliberation is a goal whose plan is the working record.

### 1.4 Atomicity and consistency are preserved

A *step* is atomic: it commits (the state of mind, the intention changes) only at its end, after validation; nothing is half-written. A deliberation is a *sequence* of atomic steps, and the ledger is consistent after each. What is not guaranteed is that a step is short: the model may still think long inside one (§0).

### 1.5 What the prompt must carry (topics, not wording)

(a) the principle of §0, at the level of identity, not as a rule among rules; (b) when forming or revising an intention, assess what may happen meanwhile and how soon, and **how one's own way of working affects it** (the sentence the T6 agents never wrote); (c) record the attitude in the intention and revise it; (d) a deliberation that needs more than a step is a goal advanced step by step, with the record in its plan; **independent probes may go together: the step is the decision, not the call** (`FINDINGS.md` R1.34); (e) what arrives in a percept is gone next turn unless recorded (`record-what-arrives`); (f) with the clock (`TIME-AWARENESS.md`): how long things take is information to plan with. The core's pressure the other way ("a plan exists from the moment you adopt one"; say what you will do for each outcome) is reconciled in the same pass: a plan may say that the next step is to decide.

## 2. Level two: the mechanics

### 2.1 Interrupts: enabled by the agent, executed by the harness

**The semantics (proposal).** An event from the environment may **interrupt a step in progress**: the harness cancels the model call, **discards** the partial reasoning (the hidden thinking and any partial text are lost), and **starts a new cycle from the last committed mental state** with the interrupting percept. Rollback is cheap *because* of §1.4: nothing was committed, so discarding is the rollback.

**Who decides.** *The agent*, and only the agent: an interrupt happens only for an event the agent **has enabled** as critical for the task it is doing, **recorded in the narrative** (so that no environment can seize the agent's attention, and so that it is visible every turn and revocable). The harness enforces what the agent declared.

**Where the declaration lives (proposal).** In the intention's trigger machinery: a trigger (condition, signal, operation, value) with a flag that it **may interrupt a step in progress**, attached to a goal. The matching already exists (`Intention.PendingTrigger.matches`, applied in `AgentArchitecture` around line 404); what is new is applying it **when a percept arrives while a call is in flight**, and not only between cycles.

**What the agent is told.** The next cycle's context says that the previous step was **abandoned** (when, after how long, and because of which trigger) and that **what it was working on is lost and its intentions are as they were**, so that it can decide to redo, shorten or drop. Silence would break consistency.

**Details that must not be missed**
* **The percepts that the abandoned cycle had been given must be delivered again** with the interrupting one: otherwise the interrupt would destroy exactly what `record-what-arrives` protects (the request, the table) before the agent could record it.
* **Operations already started continue**: interruption stops thinking, not acting.
* **Anti-thrash**: an agent that arms broad interrupts could be aborted again and again and never finish a thought. After a bounded number of consecutive aborts the harness lets the next step run to its end (or caps its size) and says so; a deliberation has its own budget.
* **Cost**: an aborted call is paid for what it generated; the interruption trades tokens for latency.
* **What the SDK documentation says, and what is still unverified** (`SDK-CALLS.md`): synchronously, a streamed call is closed by closing its `StreamResponse`; asynchronously the page says nothing about cancelling; the **blocking call the project uses today cannot be abandoned at all**, so the interrupt needs a **streaming client**; what the server does after a close and **what is billed** for the tokens already generated are not documented and are **measured by the probe** (`LlmProbeMain`), which has to be run on the real SDK, since the sandbox has only a stub. **The probe has been run (SDK 2.53.0, R1.39)**: closing a stream mid-generation takes under a millisecond and raises nothing, and text arrives incrementally from about a second in, so an interrupt and a live tempo are **viable on the client side**; what is billed after a close and whether events arrive during hidden thinking are still to be measured.

### 2.3 A second mechanism, proposed (R1.40): the reflex

*Framed conceptually and architecturally in `REFLEX-MODEL.md` (R1.41): a trigger is a condition with a response mode (wake, act, preempt); the reflex is available on any goal and bounded by the operation's declared eligibility, not by the reactivity cue.*

The interrupt (§2.1) makes the mind stop and start again. What the T6 alert needs is smaller: **to act at once, and think later.** A **reflex** is a reaction **the agent pre-commits** on a trigger it has **enabled** (the same intentional enabling as the interrupt, written in the narrative, listed every turn, revocable): *when this signal arrives, perform this operation, with these parameters taken from the signal.* **The harness executes it the moment the percept arrives, with no model call** (for the alert: `alert-panel-01.acknowledge` with the alert's id from `alert_raised`), logs it in the MECHANICAL LOG, and the next cycle's context says that **reflex R fired on percept P at time t and its operation is in progress**, so the agent knows without having to redo it.

* **What it gives**: a reaction of about a third of a second (the operation's own latency), against 36–46 s today and an estimated 10–25 s with an interrupt; **nothing is abandoned and nothing is billed twice**; **the atomicity of the mental flow is untouched** (no step is cut, no rollback, no redelivery); **it needs no streaming client** and no change to the SDK calls.
* **What it does not give**: judgment. The agent decides in advance and the harness executes without it, so a reflex is for **pre-decidable, idempotent, low-risk acts** (acknowledge, stop, flag, relay), declared with what it is for. A change that needs *rethinking* (the user withdraws the request; the best option disappears) still needs the interrupt.
* **Where it lives**: in the trigger machinery. `pending_trigger` already has a `planned_action` as free text; a structured **`reflex`** (an INVOKE with the artifact, the operation and parameters, where a value may be taken from the signal, e.g. `{alert_id}`) on a trigger flagged to fire **asynchronously**, evaluated when a percept arrives and not only between cycles, with the same matching (`Intention.PendingTrigger.matches`).
* **Risks to settle**: a reflex firing while a cycle in flight plans the same action (a duplicate `acknowledge`; the next context says it already fired, and a well-formed operation should tolerate it); the reflex's own failure (reported as any operation failure, in the next context); and how much the agent may pre-commit (the reactivity cue could gate it: a reflex only on `high` or `critical`).
* **My suggestion for the order**: **reflex** (no SDK dependency, solves T6), then the **streaming client with the three-phase stall detection** (it also fixes the hung-call tail), then the **interrupt** for what a reflex cannot do, then, if wanted, **step deadlines tied to the reactivity level** (the harness closes a step that exceeds N seconds on a `critical` goal and says so).

### 2.2 Companions on the mechanical side

* **A clock and tempo in every cycle** (`TIME-AWARENESS.md`): without it the agent cannot reason about response times (§1.1) or tell that it was interrupted late.
* **A turn budget and a call deadline** (a cap on the work of one step, and a timeout on the call): the guarantee that no step is unbounded, which §1 can only ask for. The first logs had a 26-minute call.
* **The settle** for operations just started (a third of the cycles were forced waits): without it a step costs two calls and a deliberation twice the latency.

## 3. The contract between the levels

| | the mind declares | the harness guarantees |
|---|---|---|
| what is critical | which events matter and how fast, per intention | an event the agent enabled is delivered within one cycle start, even during a step |
| how it works | one step or many, and its own bounds | a step that exceeds the budget or the deadline is ended |
| deliberating | an open deliberation goal, advanced step by step | the next cycle starts at once while it is open, up to a cap |
| losing work | accepts that an interrupt discards the step in progress | the agent is told what was lost; its recorded state is unchanged |
| time | uses the clock to judge latency | supplies it, stamped by the harness |

## 4. Open questions for the researcher

1. **The cycle's commitment is to an intention** (§1.3): is that the revision you meant, and should "every cycle advances a goal" replace the rule that every action cites one?
2. **Where the attitude is written**: fields of the intention (structured, so the scorers can read them) or free text in the plan?
3. **Interrupt scope**: enabled per trigger, per goal, or per deliberation step? And its default: off, until the agent enables it?
4. **After an interrupt**: only the discard and the notice, or may the agent be given the *visible* part of the abandoned step as a non-binding draft?
5. **Anti-thrash**: is a fixed bound on consecutive aborts acceptable, or should the agent set it?
6. **Order**: I would do the mental-flow revision and the clock first (they need no async call handling), and the interrupt after the SDK's cancellation has been checked.

## 5. How it would be tested (later; nothing now)

T6 is already the right testbed: *does an agent told to acknowledge an alert as soon as it is raised* (a) write an attitude that notices its own deafness, (b) split the work or arm an interrupt, and (c) what is the alert's reaction time then (about 40 s today)? With the interrupt, the reaction time should fall to about one cycle (the interrupted step's start to the next step's end), at the price of lost tokens, which the scorers can count; with the first-class deliberation, the agent's cycles in T5 and T6 should become shorter and more numerous, and T0 should stay light.

## 6. Status and the plan, as agreed (28 October 2026)

**Answers taken from the researcher's "fully agree"** (to be corrected if wrong): the attitude as **structured fields** (so that the scorers can read them); interrupts **per trigger and off until the agent enables them**; an interrupted step is **discarded with a notice and no draft**; a **fixed bound on consecutive aborts**; and the **order**: the mental-flow revision and the clock first, the interrupt after the SDK's cancellation has been checked.

**Phase 1, the clock: built (R1.36)** (`TIME-AWARENESS.md`): the harness shows the time in every cycle's context (`-Dfaber.clock=on`, off by default), each percept's time and age, and the previous turn's timing; the overlay `clock-lines` explains it; overlays combine with `+`; `--time-awareness` on the scenarios sets both.

**Phase 2, the first-class deliberation and the reactivity cue: built (R1.37), flagged off** (`-Dfaber.reasoning=on`, or `--bounded-flow` on a scenario's main, which also adds the overlay `bounded-flow`). **The researcher's decisions**: the term is **`deliberation`** (we are talking about a deliberation process); the cue is not an "attitude" but a **requested reactivity level**, a cognitive cue that is optional and takes **`low`, `normal`, `high` or `critical`** (`normal` when nothing is written); **K = 8**; **`decide_by` advisory**. Something about how the existing code behaves made it small: `sense()` already starts the next cycle at once unless the previous one committed to WAIT, so "continue immediately" needed **no new harness mechanism**.

* **The output.** `<actions>` may be `[]` when the cycle advances a deliberation, said in `<intention_changes>` on the goal it advances: `"deliberation": {"step": "what this step did", "decide_by": "optional", "steps_planned": N}`. No separate sub-goal: any open goal can be deliberated on (in T5 and T6 the request's own goal *is* the decision), and the working record stays in its plan.
* **The rule, enforced.** With the mode on, a cycle may have no action **iff** an entry carries a `deliberation` (otherwise the empty array is refused, saying what would make it well formed); the goal must be **open** (registered and ongoing, or introduced by an entry of this very cycle; an entry that closes the goal cannot also deliberate on it); and the cycle is refused as malformed, with the reason, and retried like any other, if it would be the **ninth** consecutive one on that goal. After the eighth the agent's context carries a **NOTICE** on the goal. A cycle that acts ends the deliberation (the display clears). With the mode **off** the two fields are not even read: nothing a model writes can make a response fail that did not fail before.
* **The reactivity cue.** `"reactivity": {"level": "low|normal|high|critical", "to": "optional: what to stay reactive to"}` (a bare text is accepted as the level) on any goal's entry; stored with the intention; **listed in ONGOING INTENTIONS every turn** (`- reactivity: high (to: …)`; nothing is shown for `normal`, and writing `normal` clears an earlier cue). **In this phase the harness does not act on it**: it is awareness and a record (the scorers read it); the interrupts it will one day enable are a separate step, and the agent's.
* **The display** of a deliberation in progress, under its goal: `- deliberation: step 2 of at most 8 without an action — <the step>; decide by: …; about 3 steps planned`.
* **The prompt**: the overlay `bounded-flow` (3,163 characters) says that **every turn commits to an intention** (by acting, by waiting for something specific, or by a step of deliberation), describes the object and the bound, says that a decision that fits in one turn needs no steps and that **independent probes may go together: the step is the decision, not the call**, defines the four levels, and asks the question the T6 agents never asked: *what could happen while I work on this, how soon would I need to respond, and what does my way of working, one long turn or short steps, do to that?*
* **What the logs and scorers gain**: `[REASONING] cycle N: goal G, step k of at most 8 without an action: <step>` for every step; the scorers report the steps, the goals deliberated on, the longest run, and the reactivity cues written (level and to what).
* **Not decided here**: whether `reactivity` should later drive anything (the interrupts, the deliberation bound); the interrupt remains Phase 3, after the SDK's cancellation has been checked.


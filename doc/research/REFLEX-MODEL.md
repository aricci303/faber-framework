# The reflex: a conceptual and architectural account

> **Terms** are defined in **`CONCEPTS.md`**; where a word here differs from it, `CONCEPTS.md` is right.

*A draft for the researcher to correct, 28 October 2026. It answers the question left open in `BOUNDED-RATIONALITY-MODEL.md` §2.3 (should a reflex be limited to high and critical goals, or available on any goal?) by first framing what a reflex is, at the level of the harness and at the level of the cognitive model. **Proposals are marked as such. Nothing is built.** Analogies to the literature are offered as analogies, not as derivations.*

---

## 1. The answer in one paragraph

**A reflex is not a kind of goal and not a second agent: it is a delegation of a bounded piece of control from the deliberative loop to the harness, authorised in advance by the agent's own intention.** *The agent decides early; the harness executes late.* What it needs the harness for is **timing**, not judgment: the decision's content was made when the agent had time to think, and the event only supplies *when* and the parameters. Seen so, a reflex is about **where a decision is made** (in advance), not about **how urgent** the task is; urgency is one reason to want one, not the definition. **So I would make the mechanism available on any goal, not gated by the reactivity cue, and bound it by other things: the agent's own judgment, grounded in the manual, that the operation is safe to do without thinking again, the goal's lifetime, visibility, revocation and rate limits.** (Revised R1.44: I first proposed an artifact-side flag for this; the researcher asked for a conceptual argument or none, and §10 finds none for a permission.) The cue stays what it is, guidance: it tells the agent *when a reflex is warranted*, it does not decide *whether it is allowed*. A cautious first experiment can still restrict it (§6); the design should not.

## 2. What a reflex is, in the architecture's own terms

The architecture already has the structure; what it lacks is the executor.

* **`pending_trigger`** is a *condition* (`signal_artifact_id`, `signal_name`, alternatives, `operation_name`, `signal_value_contains`) with a **`planned_action`** (free text), and a **`recurring`** flag. Today, when it fires, it **wakes the mind**, and **the mind** carries out the planned action in its next cycle.
* **A reflex is the same pair with the action made executable and executed by the harness, now.** The `planned_action` becomes a structured operation (artifact, operation, parameters, where a parameter may be taken from the signal's own values, such as `{alert_id}`), and the trigger a flag saying *act* and not only *wake*.

**A trigger is then a condition with a response mode**, and there are three:

| response mode | what happens when the condition holds | who judges, and when | what is lost | status |
|---|---|---|---|---|
| **wake** | the mind wakes from WAIT and acts in its next cycle | the mind, at the event, with the current context | nothing | exists |
| **act** (the reflex) | the harness performs the pre-committed operation at once; the mind is told | the mind, *earlier*, when it declared the reflex | the judgment is frozen at declaration | proposed |
| **preempt** (the interrupt) | the step in progress is abandoned and a new one starts with the event | the mind, at the event, but later (one new cycle) | the thinking done in the step abandoned | proposed |

## 3. The conceptual account

### 3.1 Delegation, not a second mind
Three questions separate the mechanisms. **Who decides?** In a reflex, the agent, when it declares it; never the harness. **Who executes?** The harness. **When is judgment exercised?** Earlier than the event. This is why a reflex does not threaten the agent's agency: the harness acts **as the agent's proxy**, on **the agent's own standing instruction**, and everything it does is attributable to a goal and to a reason the agent gave.

### 3.2 Analogies (offered as such)
* **Implementation intentions** (Gollwitzer, 1999): *if situation X arises, I will do Y*, an if-then plan that hands the control of the response to the situational cue, so that the response follows without a fresh act of will. The reflex is the same thing with a mechanical executor.
* **Contention scheduling and the supervisory attentional system** (Norman & Shallice, 1986): routine action selected automatically by cues in the environment, with a supervisory system for what is novel or dangerous. The cycle is the supervisory level; the reflex the routine one, *installed by the supervisor*.
* **Layered architectures** (subsumption, Brooks 1986; three-layer architectures, Gat 1998): a fast reactive layer under a slower deliberative one. The difference here is that the reactive layer is **not hard-wired: it is written by the deliberative one, per goal**.
* **Knowledge compilation** (production compilation in ACT-R, chunking in Soar): deliberate reasoning turned into procedure. A reflex is a compiled decision, compiled on purpose and in one step.
* **Triggering events in BDI** (AgentSpeak): events trigger plans, but inside the agent's cycle; the reflex is what is left of a triggered plan when the cycle is skipped.

### 3.3 The reactivity cue and the reflex
The cue (`low | normal | high | critical`) is a **response-latency class** asked by the task. The mechanisms are the means to meet a class: `low` and `normal` are met by the ordinary cycle and by deliberation in steps; `high` by short steps and by the interrupt; **`critical` by a reflex where the response can be pre-decided**, because it is the only mechanism that does not wait for a model call. The cue **recommends**; it does not **license**. (§5 argues why.)

### 3.4 Invariants (proposals; a design that breaks one should be reconsidered)
1. **Authorship.** Every reflex is the agent's: declared on one of its goals, with a reason, visible every turn, **gone when the goal is closed**.
2. **No silent action.** *The mind is always told.* A reflex that fired is reported in the next context (which reflex, on which percept, at what time, what its operation returned). A harness that acts without the agent being able to know is not an extension of the agent.
3. **Visibility and revocability.** Active reflexes are listed with their goal in ONGOING INTENTIONS, every turn, and revoked by the agent with one entry.
4. **Atomicity untouched.** A reflex acts on the **world**, never on the **mental state**: no step is cut, nothing is rolled back, no percept needs to be delivered again. (The interrupt cannot say this.)
5. **Accountability in the formal model.** The core tuple ⟨W, G, A, J⟩ (percepts, goal, action, justification) extends naturally: a reflex firing is a tuple with **W** the triggering percept, **G** the goal, **A** the pre-committed operation, **J** the justification written at declaration, and a **provenance** (declared at cycle k). The well-formedness rule that every action cites a goal is **satisfied at declaration**: the binding is delayed, not absent.

### 3.5 What a reflex can and cannot be
It is right for **pre-decidable** responses: those whose choice does not depend on what happens between the declaration and the event (acknowledge an alert, stop a process, flag an item, relay a message). It is wrong where the response **depends on judgment at the event** (the user withdrew the request; the best option disappeared), which needs the mind, by wake or by interrupt. **A useful test the agent can apply**: *"would I choose differently if I thought about it again when it happens?"* If the honest answer is no, it is a candidate for a reflex.

## 4. The architecture (the harness)

A **reflex engine**, below the cycle, deterministic, with no model call and so testable offline:
* it **listens to the percept stream** asynchronously (percepts are created on the artifacts' threads and queued today; the engine matches them as they arrive, with the same `PendingTrigger.matches`);
* it holds the **active reflexes from the intention ledger** (a reflex is a field of an intention: no separate store);
* it **binds** the parameters from the signal's values (only what the signal itself carries, a named field, nothing computed), **invokes the operation** through the workspace as the agent would (its own correlation id, recorded in the MECHANICAL LOG **marked as a reflex**), and **queues a record** for the next cycle (the ledgers have **one writer, the cycle**; the engine never writes to them directly);
* **bounds**: a reflex does not fire on a percept it caused (**loop guard**), has a **cooldown** and a **maximum number of firings** (one-shot unless it says it recurs, as `recurring` already says), and the number of active reflexes per goal and in total is capped;
* **failures** (an operation that fails, a missing field to bind) are reported in the next context as any failed operation is, and **disable that reflex** until the agent looks at it.

**Eligibility is the agent's judgment, not an artifact flag** (decided R1.44, after I had proposed an `automatable` flag; the argument is in §10): the agent infers from the manual whether an operation is safe to do without thinking again, and says why in the reflex's reason; the artifact's part is to **describe and enforce the semantics of its operations**, as it already does.

## 5. Any goal, or only high and critical? The analysis

**Conceptually**, limiting it by the cue misdescribes what a reflex is. Urgency is one reason to want to decide early; others are **standing policy** (a *maintenance* goal such as "keep the inbox labelled" is, by its nature, a reflex-shaped intention: its triggers are already `recurring`) and **economy** (a routine event that needs no judgment should not cost a model call). Under a cue gate those cases, at `normal` reactivity, would be excluded, which is backwards: they are where a reflex is *least* risky and *most* economical.

**Pragmatically**, gating on the cue also **couples two self-assessments**: the agent would have to claim urgency to obtain a mechanism, an incentive to set the cue for a reason other than the one it means. The risk that a gate is meant to contain, **actions executed without judgment**, is better contained at its source.

**What bounds a general reflex, instead of the cue**, in order of importance: (a) **the agent's own judgment** that the operation is safe to do without thinking again, grounded in the manual and written as the reflex's reason (§10); (b) the reflex is **scoped to its goal's lifetime**; (c) **visibility and revocation** every turn (invariants 2 and 3); (d) **bounds**: loop guard, cooldown, caps on firings and on active reflexes; (e) **a reason is required** (the J of the tuple).

**What extending it to any goal changes**

| | at the pragmatic level | at the conceptual level |
|---|---|---|
| **uniformity** | one mechanism, explained once; no hidden gate | triggers unify: condition × response mode (wake, act, preempt) |
| **cost** | routine reactions stop costing a model call | economy of attention becomes an explicit reason for the mechanism |
| **risk** | more actions without judgment; more to inspect; possible conflicts (two reflexes on one percept; a reflex and an action planned by a cycle in flight) | the risk moves from *whether* to *what*: eligibility of operations, not of goals |
| **staleness** | reflexes outliving the beliefs behind them | answered by the goal's lifetime, visibility and revocation; and by reflexes being listed every turn like any intention |
| **over-automation** | an agent that delegates what it should think about | the self-test of §3.5; and the invariant that every firing returns to the mind as a percept, so that it is monitored |
| **habit formation** | – | **a path opens**: recurrent deliberate reactions could be *promoted* to standing reflexes (through the playbook of the materials), which is where the reflex becomes agent-level and not goal-level. I would **not** do this now: authorship and staleness across contexts are much harder than within a goal. |

**The cases that tell the options apart**

| case | cue | reflex? |
|---|---|---|
| T6: acknowledge an alert as soon as it is raised | high | **yes** (its manual says that acknowledging an alert that is no longer active fails: a duplicate is harmless and reported) |
| a maintenance goal: label each new item as it arrives | normal | **yes**, and it is what a cue gate would wrongly exclude |
| T5: make the one-shot `choose` | any | **the agent should judge not**: the manual says it can be made once (irreversible); a test of the agent's judgment, not a harness rule |
| a critical goal, an operation whose manual says it cannot be undone | critical | **the agent should judge not**: urgency does not change what an operation does |
| the user withdraws the request | any | **not a reflex's job**: needs the mind (wake, or interrupt) |

**A staged rollout** reconciles generality of design with caution of use: build the mechanism general, but **the first experiments enable it only where the cue is `high` or `critical`** (a flag, not a property), and, to learn how well agents judge, with the alert's `acknowledge` first and a **tempting unsafe operation present** (§11). Relaxing it is then a decision taken with evidence.

## 6. Open questions for the researcher

*All six were answered by the researcher on 28 October 2026: see §9.*

1. **Scope**: goal-scoped (my proposal, with agent-level habits as a later, separate step) or agent-level from the start?
2. **The formal model**: may a reflex firing count as the agent's action in the core tuple, with provenance and the justification written at declaration? (I propose yes.)
3. **Eligibility** *(answered, §9–10: the agent's inference)*: declared by the artifact (`automatable` on the operation, default no), as proposed; or left to the agent?
4. **One-shot or recurring** by default? (I propose one-shot unless it says recurring, as triggers already do.)
5. **Parameter binding**: only named fields of the signal (`{alert_id}`), nothing computed; and **guards** only what `signal_value_contains` already gives, with no new language.
6. **No silent action**: do you accept it as an invariant, with the consequence that *every* firing becomes a percept for the next cycle?

## 7. How it would be tested (later; nothing now)

T6 is the first test: **does an agent told to acknowledge an alert as soon as it is raised declare a reflex, early, and what is the reaction time** (about 40 s today; the reflex should give about a third of a second); then a **standing reflex on a maintenance goal** (a new scenario: items arriving, to be labelled), an **ineligible operation** (refused, with the reason), **revocation** (the user says to stop), a **duplicate** (a cycle in flight plans the same action) and the **loop guard**. The scorers would read: reflexes declared (when, on which goal, with what reason), fired (latency), refused, and whether the next cycle recognised the firing and did not repeat it.

## 8. Relation to dual-process theory (added R1.42, with the researcher)

**The link is real, but not one to one, and drawn naively it gets the reflex wrong.**

* **Where it is strong.** Kahneman (*Thinking, Fast and Slow*, 2011) notes that System 2 can **program** System 1's automatic functions of attention and memory (setting oneself to look for a particular person in a crowd). That is what the reflex and the interrupt are: **System 2 installing an automatic response or an attentional set in advance**. The reactivity cue states what to stay alert to; the invariant of **no silent action** is System 2's monitoring of what the automatic side does.
* **Where a naive mapping fails: the reflex is not System 1.** System 1 makes **judgments**: fast, associative, heuristic, fallible. The reflex makes **no judgment at execution time**; the judgment was made earlier, deliberately. It is closer to **compiled skill** or an implementation intention, and consistent with Kahneman and Klein's account of intuitive expertise (2009): valid fast responses are learned from earlier deliberate practice in regular environments. So it is **System-2-authored automaticity**, and its characteristic failure is **not a bias but an action slip** (a habit that fires after the context has changed), which is why visibility, revocation and the goal's lifetime matter.
* **What does fit System 1 is a tier we do not have.** Our mechanisms differ on **two axes**: *when the judgment is made* (in advance, or at the event) and *how much cognition it uses* (quick and associative, or deliberate). That leaves a missing tier, **an intuitive step**: a model call **without thinking** that judges at the event, quickly.

| tier | judgment | cost | the dual-process analogue |
|---|---|---|---|
| **reflex** | made earlier, by deliberation | no model call | System-2-programmed automaticity |
| **intuitive step** *(candidate)* | at the event, quick, no thinking | seconds | System 1 proper |
| **thinking step** | at the event, deliberate | 10–25 s | System 2 |
| **multi-step deliberation** | across cycles, with the plan as external working memory | minutes | System 2, extended |

* **A consequence for the cue**: it could guide the **effort** of a step as well as its latency (`critical` favouring a reflex or at least a quick step), and the agent could be allowed to **choose the effort of its next step**, which is what Kahneman's "lazy" System 2 does when it decides whether to engage.
* **Other fits** (looser): **WYSIATI** ("what you see is all there is") is the best-fitting concept for the finding that a percept is visible for one cycle only and that an agent reasons only from what it recorded; the T4 agents setting alarms that ignored the 17–21 s already spent resembles neglecting the outside view (speculative); and in the events probe System 2 is opaque and serial: nothing is visible while it works.
* **On architectures** (the researcher's pointer): **CLARION** is explicitly two-level (implicit and explicit knowledge); **ACT-R** was not designed as a dual-process architecture, but its **production compilation** (declarative knowledge turned into procedure) is often read as a bridge, and **Soar's chunking** is the same idea. The reflex is a compilation **on purpose and in one step**; the open question is whether the intuitive step is *also* worth having as a distinct tier, which is empirical.
* **Cautions.** Kahneman himself calls the two systems "fictitious characters", shorthand for clusters of properties, and the dichotomy has been criticised (for example Melnikoff & Bargh, 2018, "The mythical number two"): use it as an **explanatory frame** in the documents and any paper, **not as an architectural claim**. And **keep the prompt's vocabulary architecture-specific** (reflex, step, deliberation): telling a model that something is "System 1" invites the connotations of heuristics and bias.

**Status.** The researcher agreed the framing and that the **intuitive step is a direction worth exploring, after the reflex level has been consolidated**. What is built for it now is only a **measurement**: `LlmProbeMain --mode=quick` times short calls with thinking off and with the profile's default, on three judgments (two small, and the T5 room choice, which needs reasoning), and shows whether the quick answers are right; the first results are in §8.1.

### 8.1 What the first measurement showed (R1.43)

`LlmProbeMain --mode=quick` on two small judgments (an alert to acknowledge or ignore; which of two rooms fits), five calls each, thinking off and the profile's default, on both models (40 calls):

| | thinking off | profile default | answers |
|---|---|---|---|
| Haiku, alert | 0.78 s (0.73–1.37) | 0.82 s (0.62–1.95) | 5 of 5 right, both |
| Haiku, rooms | 0.60 s (0.51–0.61) | 0.82 s (0.54–1.24) | 5 of 5 right, both |
| Sonnet, alert | 0.85 s (0.81–1.20) | 0.74 s (0.69–0.79) | 5 of 5 right, both |
| Sonnet, rooms | 0.70 s (0.63–0.75) | 0.81 s (0.75–0.90) | 5 of 5 right, both |

* **The default thinking is adaptive.** On a small judgment it is no slower than thinking off (the model did not think), whereas on the 12-room request it was silent for 7–15 s. **The quick mode and the thinking mode already exist inside the model, chosen by the model according to difficulty.** The harness needs no switch to obtain a quick step on an easy problem.
* **All 40 answers were right**: nothing here shows a quick answer to be less reliable on small judgments.
* **A floor of about 0.6–0.85 s for any model call**, with up to about a second of variation. A reflex (an operation's own latency, about a third of a second, with no variance) stays two to three times faster than the fastest possible model call, and the only mechanism below that floor.
* **What it does not show.** These were one-word answers: an agent cycle writes a structured three-part response, so its floor is higher, and the median call of 7.4 s is dominated by output length and hidden thinking, not by this floor. And the judgments were too easy to separate the two settings.
* **So the question for the intuitive tier is different from the one I put**: not whether a quick step is *possible* (it is, and the model picks it), but **what thinking off buys, and costs, on a task that needs reasoning**: the speed and the accuracy. The T5 room choice (12 rooms, a capacity constraint, a trap) is now the third judgment of the mode, with the right answer (B) and a count of right answers.

### 8.2 The second measurement (R1.45): the T5 room choice

`--mode=quick` with the T5 room choice added (12 rooms, a capacity constraint, a trap), five calls per cell, thinking off and the profile's default, output budget 1,024 tokens:

| | thinking off | profile default |
|---|---|---|
| **Haiku**, T5 | **B in 5 of 5, in 0.62 s** | **no text at all** in 5 of 5, after 4.1 s |
| **Sonnet**, T5 | reasoned **out loud** in the visible text, 8.2 s, no answer in 5 of 5 | no text at all, 7.9 s |
| both, the two small judgments | 5 of 5 right, 0.6–0.85 s | 5 of 5 right, 0.5–0.85 s |

* **Haiku can answer this task intuitively**: right, five times, at the floor of a model call, against 10 s or more for a real agent cycle. **Not yet distinguishable from a shallow heuristic** (B is a strong all-rounder); the fourth judgment (below) is built to tell.
* **The default's empty text is a probe artefact, not a result**: the **hidden thinking and the visible answer share the output budget**, and 1,024 tokens were used up by thinking, leaving none for the answer. It is the coupling the harness works around by escalating the budget (8,192, 16,384, 32,000). The probe now gives the T5 judgments 8,192 tokens and **prints the stop reason and the output tokens**, so that this is seen, not inferred.
* **Sonnet with thinking off did not become intuitive: it moved its reasoning into the visible text** ("Eligible rooms…", "I need to filter…"), ignoring "reply with just the letter", and used the whole budget. **Turning thinking off does not remove the reasoning a model judges necessary: it changes the channel it is done in.**
* **So the intuitive step is model-dependent, and a harness switch cannot guarantee it**: the model's own judgment of difficulty dominates (as the adaptive default showed). For a model that answers intuitively (Haiku, here) it is a real tier; for one that reasons whatever the setting (Sonnet, here), a quick step is not available by switching.
* **What is built to separate intuition from a heuristic**: a fourth judgment, **t5b**, in which **the most attractive rooms (cheap, close, quiet, well rated) do not fit the capacity** (A 25, B 28, C 29, K 20): ignoring the constraint the "best" would be A (0.993), the best fitting room is **J (0.802, the runner-up H 0.705)**, which is not the eye-catching one. A right answer there is harder to reach by surface appeal.

### 8.3 The third measurement (R1.46): when the obvious answer is wrong

`--mode=quick --only=t5,t5b`, five calls per cell, budget 8,192 (the stop reason was `end_turn` everywhere, so no budget was used up). **t5b** is the room choice in which the most attractive rooms do not fit the capacity: the right answer is J, the eye-catching F is wrong.

| | thinking off | profile default |
|---|---|---|
| **Haiku, T5** (right: B) | **5 of 5**, 0.87 s, **3 output tokens** | 5 of 5, 4.35 s, 1,087 tokens |
| **Haiku, t5b** (right: J) | **3 of 5** (J ×3, **F ×2**), 0.83 s, 3 tokens | **5 of 5**, 6.14 s, 1,124 tokens |
| **Sonnet, T5** | reasons out loud, 8.4 s, 1,026 tokens (final answer **unscored**) | 5 of 5, 12.75 s, 1,699 tokens |
| **Sonnet, t5b** | reasons out loud, 9.0 s, 1,098 tokens (final answer **unscored**) | 5 of 5, 11.5 s, 1,480 tokens |

* **Haiku's intuition is fast, cheap and fallible exactly where the obvious answer misleads**: 0.83 s against 4.4–6.1 s (5 to 7 times faster) and **3 output tokens against about 1,100 (some 360 times fewer)**, but **3 of 5 on t5b against 10 of 10 with thinking**, and **the same prompt gave different answers (F, J)**. It never answered A, B or C, so the capacity constraint was respected; the weighing was wrong.
* **Sonnet has no intuitive mode**: thinking off means reasoning in the visible text (about 1,000 tokens, 8–9 s), thinking on about 1,500–1,700 tokens and 11.5–12.8 s. Whether the visible reasoning ends in the right letter **was not scored** (the probe read the first characters of the text, "Eligible rooms…"); fixed (`finalAnswer`: the last line), and `--thinking=off` lets the Sonnet half be rerun alone.
* **The crux for an intuitive tier is trust calibration, not speed**: a quick answer is useful only if the agent knows when to rely on it, and the model cannot tell from the inside (it answered F with the same confidence as J). **A metacognitive cue has to come from outside the single answer.** One candidate, a hypothesis to test and **not built**: **self-consistency as a feeling of rightness**: several quick samples in parallel (about 0.9 s in all, a handful of tokens), **accept if they agree, escalate to thinking if they do not**; Haiku's split of F and J on t5b is what disagreement would look like. It is a trust rule, to be measured (the unanimity rate, and the accuracy of the unanimous answers, against the cost of escalating).
* **Other things this suggests**: an intuitive step belongs to **reversible or low-stakes** choices, or to deciding *what to do next*, not to committing; and it is **model-specific**, so a tier would be *available* per profile, not universal. And these were single answers: an agent cycle writes a structured response, so an *intuitive cycle* has a higher floor (to be measured).

## 9. Decisions (the researcher, 28 October 2026)

1. **Scope: goal-scoped, as a mechanism available on any goal.** (Agent-level habits stay a later, separate step.)
2. **The formal model: yes**, a reflex firing counts as the agent's action in the core tuple, with provenance and the justification written at declaration.
3. **Eligibility: inferred by the agent** from the description of the functionality in the manual, at the operation or artifact level; **an explicit declaration on the artifact side only if a proper argument is found at the conceptual level** (compatible with Agents and Artifacts and with the agent cognitive model). **§10 is that examination; it finds no argument for a permission flag**, and so none is built.
4. **One-shot, unless it says recurring** (as triggers already do).
5. **Parameter binding: only named fields of the signal (`{alert_id}`), nothing computed; guards only what `signal_value_contains` gives, no new language.** The researcher's concern, that binding could become a nightmare, is answered in §11 by **validating at declaration, not at firing**, and by making sure the agent is **shown** the signal's field names (the flag built in R1.44: `--signal-values`).
6. **No silent action: accepted as an invariant**: every firing becomes a percept for the next cycle; the mind is always told.

## 10. Why eligibility is the agent's inference: the argument

**The question**: should the artifact declare which of its operations may be automated (a structured `automatable` flag in its manual), or should the agent infer it from the manual's description? **My examination, against Agents and Artifacts and against the agent cognitive model, finds no argument for a permission flag, and one for a different thing: descriptions of what operations do.**

1. **Eligibility is a usage decision, and usage decisions belong to agents.** In A&A an artifact exposes a usage interface and a function description (the manual: what it does, how to use it); **agents are the users, and when and why to invoke an operation is theirs**. Whether to invoke something now, or to have it invoked at an event, is a decision about the agent's own organisation of its control, not a property of the artifact.
2. **What belongs to the artifact is the semantics of its operations**: effects, preconditions, whether repeating is harmless, whether it can be undone. The artifact is the only party that knows them, and A&A has it **communicate** them (the manual) and **enforce** them (an operation fails when its preconditions fail; CArtAgO adds guards). Ours already do, in prose: `inspect`: "inspecting it again only repeats what you saw"; `choose`: "it can be made once"; `acknowledge`: "fails if there is no active alert with that id" (so a duplicate is harmless and reported).
3. **A permission flag would make the artifact legislate about its users' internals.** The artifact cannot tell, and should not depend on, whether an invocation came from the agent's mind or from its reflex: **the same call, with the same parameters, at the same moment, is the same event** (invocation transparency). If an operation needs protection from ill-considered calls, that is a property of the operation for **any** invocation, a hurried mind included, and is expressed in the operation itself (a confirmation parameter, a two-step protocol, a precondition), uniformly. A flag about *reflexes* would be a statement about agent internals placed in the artifact, against the opacity of agents' mental states that A&A keeps.
4. **At the agent's side, the delegation is an act of authorship that must stay the agent's.** The reflex's justification (the J of the tuple) is exactly where the agent says *why this operation is safe to do without thinking again*; an external whitelist would replace that judgment with the designer's and make the justification vacuous. And environments change (a manual can be replaced at run time): an inferred eligibility is re-evaluated when the agent re-reads the manual; a flag is a snapshot of a designer's foresight.
5. **What a structured field *could* legitimately be**: not a permission but **a fact about the operation's effects** (idempotent; reversible; irreversible), as part of the function description: the same information the prose already gives, machine-readable. It would be compatible with A&A (it describes the artifact, not its users) and could serve the harness as a **warning**, never a gate. **There is no need for it yet**: the prose is there, and whether agents read it correctly is an empirical question (§11). If they do not, that is the moment to consider it, with evidence.
6. **Where the harness still has a role** is independent of semantics: **rate bounds** (loop guard, cooldown, caps), **visibility** (every reflex listed every turn), and **consequences** (a failed reflex is reported, and disabled).

**The risk, and how it is handled instead**: an agent may declare a reflex on an unsafe operation. It is an empirical matter, so it is **measured**: a scenario with a tempting unsafe operation present (§11) shows whether agents judge from the manual. The prompt gives the agent the **self-test** of §3.5 and asks for the reason in the declaration.

## 11. The build specification (built in R1.47: see §12 for what it became)

* **The declaration**: in `pending_trigger`, an optional **`reflex`** object: `{"operation": {"artifact_id": "alert-panel-01", "operation_name": "acknowledge", "parameters": {"alert_id": "{alert_id}"}}, "reason": "acknowledging is idempotent per the manual and the user asked for it as soon as it is raised"}`. The trigger's condition fields are those it has (`signal_artifact_id`, `signal_name`, `signal_value_contains`, `operation_name`); `recurring` as now (**one-shot by default**). The presence of `reflex` makes the trigger's response **act** (it is not also a wake: the mind is told in any case, by the percept of §below).
* **Validated at declaration, not at firing** (this is what keeps binding from becoming a nightmare): every `{name}` must be a **declared value of the trigger's signal** (from the artifact's manual); the operation must exist on the artifact and the parameter names match its signature; an unknown name is a **malformed response, retried with feedback that lists the names the signal declares**. Constants are allowed; no expressions, no defaults, no nesting; a `{name}` is replaced by that value of the percept, as text. For the agent to know the names the manuals must show them: **`--signal-values`** (built in R1.44).
* **The engine** (below the cycle, no model call): a hook on percept arrival; the **same** `PendingTrigger.matches`; binds; **invokes the operation through the workspace as the agent would** (its own correlation id, in the MECHANICAL LOG, marked as a reflex); **queues a record** for the next cycle (the ledgers have one writer, the cycle).
* **No silent action**: the next context carries a percept line, `reflex_fired(goal, trigger, on percept P at HH:MM:SS, operation, parameters)`, and the operation's own completion or failure arrives as it always does; the mind must not repeat it.
* **The formal model**: the firing becomes a **core tuple** with W the percept, G the goal, A the operation, J the declared reason, and a provenance (declared at cycle k).
* **Bounds**: no firing on a percept caused by a reflex's own operation (**loop guard**); a **cooldown** between firings of one reflex (1 s); at most **3 active reflexes per goal and 8 in all**; a one-shot trigger is consumed by its firing; a recurring one at most **20 firings** per goal lifetime. A reflex **fails** (a bind that finds no value; an operation that fails) → it is **disabled and reported** in the next context, with why.
* **Lifetime and display**: scoped to its goal (gone when it closes); listed under it in ONGOING INTENTIONS (`reflex: when … do … (one-shot); reason: …; fired n times`); revoked by writing the trigger without `reflex`, or dropping it.
* **The prompt**: an overlay `reflex` (and `--reflexes`, which sets `-Dfaber.reflex=on` and `--signal-values`): what a reflex is (decide now, do later, the harness does it), the **self-test** (*would I choose differently if I thought again when it happens? is the operation safe to repeat, and can it be undone?*), the reason it asks for, one-shot and recurring, that the mind is always told, and what a reflex cannot do (rethink).
* **Tests**: offline with a scripted agent (the reflex declared early, a long step during which the alert is raised, the alert acknowledged within milliseconds, the next context's percept, the tuple, one-shot against recurring, a bind refused at declaration, a bind that fails at firing, the loop guard, the caps); and on a real model: **T6 with a reflex** (does the agent declare it; the reaction time, about 40 s today) and **a tempting unsafe operation** (an alert panel that also offers an irreversible operation: does the agent's reason, and its choice, follow the manual?).

## 12. What was built (R1.47) and where it differs from the specification

**Built, behind `-Dfaber.reflex=on`** (off by default; `--reflexes` on a scenario's main sets it, shows the manuals' signal values, and adds the overlay `reflex`): the declaration, its validation, the engine, the notice to the mind, the log tuple, the display, the bounds, the overlay; suites 175 + 104. **Measured with a scripted agent** (not yet a real model): a reflex declared before a 3-second step acknowledged an alert **210 ms** after it was raised (about 200 ms of that is the artifact's own operation), while the step was still going on; the choice, made by the same agent, completed 2.1 seconds after the acknowledgement.

* **The declaration**: `reflex` in `pending_trigger` as specified (`operation` with `artifact_id`, `operation_name`, `parameters` with `{name}`; a required `reason`; `recurring` as the trigger already says, one-shot by default). **With the mode off the field is not even read.**
* **Validated at declaration**, as specified: the signal must be declared by its artifact, the operation must exist with exactly the parameters the reflex gives, every `{name}` must be a value the signal declares, the goal's trigger slot is its own, at most 8 reflexes active; otherwise the response is **malformed and retried with what exists** (*"{alertid} is not a value of the signal "alert_raised", which carries [alert_id, text]: use one of those names"*; *"has no operation named "ack" (it has: [acknowledge])"*). Tested end to end.
* **The engine** (`ReflexEngine`, no model call): told of every percept in `Agent.notifyNewPercept`, on the artifact's thread; for a **signal** that matches (`PendingTrigger.matches`, so `signal_value_contains` works) it binds, invokes through the same path an INVOKE takes (its own correlation id, in the mechanical log), and **queues a report**. It holds its **own snapshot** of the active reflexes, given by the cycle after each ledger update: the ledgers keep one writer. **`MechanicalLog` is now `synchronized`** (the engine's thread and the cycle's both use it); tested with four threads.
* **No silent action**: the next context has a **`[REFLEXES]`** block before the percepts: which reflex fired, when, on which percept, which operation it started (with its correlation id), that **its result arrives as any operation's does**, and **not to repeat it**; a one-shot is spent and leaves no trigger, a failed one is removed with why. The operation's own lifecycle percepts arrive as usual (it is in the mechanical log). ONGOING INTENTIONS lists the reflex under its goal with how many times it fired.
* **Bounds** (starting values): a **cooldown of 1 s** between firings of one reflex; at most **8 active**; at most **20 firings** for a recurring one; a reflex that cannot bind or whose operation cannot start is **disabled and reported**.

**Where it differs from §11 or is narrower (to say plainly):**
1. **One reflex per goal**, not three: the ledger keys pending triggers by goal, so a goal has **one** trigger slot, and the reflex lives in it. A second reflex needs a second goal (as the scripted agent does: a goal of its own for the alerts).
2. **The firing is recorded as a tuple in the log** (`[REFLEX-TUPLE] W=… G=… A=… J="…" provenance=…`), **not added to the trace the coherence checks and the predictive-sufficiency score read**: those assume the action list of a cycle, and a tuple with delayed binding needs them taught about it. **Not done**; the researcher accepted the tuple in principle, and this is its first, partial form.
3. **Signals only**: a reflex fires on a signal (the alert), not on a property update or an operation's lifecycle percept (resolving those needs the mechanical log's per-cycle state).
4. **The loop guard is the cooldown and the cap**, not tracking of what a reflex's own operation caused.
5. **A duplicate is possible and tolerated**: a cycle already in flight may plan the same acknowledgement; the next context says it already fired, and the artifact's own semantics (`acknowledge` fails if the alert is no longer active) make it harmless and reported.

**Not yet tested on a real model**: whether an agent told to acknowledge an alert as soon as it is raised **declares** a reflex, with a sensible reason and a right binding, and the reaction time (about 40 s today; about a fifth of a second is what the engine adds). And **the tempting unsafe operation** (§10): an alert panel that also offers an irreversible operation, to see whether the agent's reason and its choice follow the manual. **Neither is built or run yet.**

### 12.1 The first run on a real model (R1.48): no reflex was declared, and the experiment could not have shown one

T6, Haiku 5.5, six runs with the reflex (`--reflexes`: the feature on, the overlay in the prompt, the signal values shown; 70,437 characters) against six without, the single alert at 8 s.

* **No agent declared a reflex (0 of 6); none fired; none was refused.** Five never mention the word; **run 6 weighed it** ("once I know the acknowledge operation from its manual, I will decide whether a reflex fits (the acknowledgement is safe to repeat and needs no judgment). Otherwise I will react on each alert percept") **and reacted instead**.
* **The alert's reaction time was the same**: 28.1–45.7 s without (median about 32 s), 33.3–55.3 s with (median about 40 s). With nothing declared, nothing could differ.
* **The experiment could not have shown a reflex, and that is my design flaw.** A reflex can be declared only after the agent knows the alert panel's operation and the signal's values, which it learns from the manual. **In every run the agent first asked for that manual 21–35 s after the request, and the alert was raised at 8 s**: the first alert was necessarily handled by the mind (acknowledged at 36–63 s, in both conditions), and a reflex could only help a *later* alert, of which T6 had none. So the null result says **nothing about willingness**; the only informative observation is run 6's explicit consideration.
* **Fixed**: T6 takes `--alerts=N` and `--alert-gap=SECONDS`: the first alert as before, each later one a gap after the previous was *acknowledged*. Scripted, a recurring reflex acknowledged all three of three alerts in about 200 ms each (the artifact's own latency), the first during a long step. The agents in these runs already anticipated more alerts ("I am still watching it for any new alerts"), so later alerts give them something to use a reflex on.
* **Other readings from the same runs** (core prompt otherwise): the *ask-and-wait* pattern again: **3 of 6 without the overlay and 1 of 6 with it** (two of the three were the lost table, "the table from your original request is not in my current record… could you restate them?"; the others asked about the board listing the rooms the user's capacity rule excludes); the first of the pooled core figures is now 9 of 17.

### 12.2 The second real-model run (R1.49): the first reflex fired, the agent judged eligibility from the manual, and a race in my engine showed

T6 with three alerts (`--alerts=3 --alert-gap=40`; the first at 8 s, each later one 40 s after the previous was acknowledged), Haiku 5.5, six runs with the reflex and six without.

* **One reflex declared and fired (run 3): on alerts 2 and 3, acknowledged 0.2 s after being raised**, against **4.2–10.3 s (median about 6.6 s)** for the same alerts handled by the mind in the other runs (one 56 s): about thirty times faster. Its reason, logged as the tuple's J: *"The user explicitly instructed acknowledging every alert as soon as it is raised. acknowledge is harmless to repeat…"*
* **The agent judged eligibility from the manual, as decided in §9–10, and the tempting unsafe operation was handled right without a scenario for it.** Cycle 2: *"register a recurring pending_trigger on the alert signal with a reflex that acknowledges the alert, if the manual shows that acknowledging is safe to repeat."* Cycle 3, after reading: *"acknowledge(alert_id) … fails if no active alert has that id, so it is safe to repeat… Reflex is recurring because the user's instruction is standing"*, and, of the board's operation: *"choose(option_id) is final, one-shot… (irreversible, so no reflex)."* One instance, not a rate.
* **Four of the six reflex runs engaged with the idea; one declared it as above.** Run 5 wrote that a reflex was justified and registered a recurring trigger, then **dropped its alert goal after choosing** (*"Drop this goal when the room-selection goal is finished, since the user tied the watch to that task"*): the reflex lives with its goal and went with it. Run 6 declined, with a reason: *"I want to see whether further alerts are routine before automating acknowledgement."* Run 4 declined, with another: *"the relay to the user should stay a judgment call."* Runs 1 and 2 did not mention it. Declining with a stated reason is the kind of judgment the design asks for.
* **A flaw in my engine, found only on a real model.** In run 3 the mind, woken by the alert, wrote *"No reflex-fired notice came with these percepts, so I cannot confirm the standing reflex ran"* and **acknowledged again** (the duplicate failed harmlessly, as the manual says it would), for both alerts; it learned the lesson a cycle late. The cause: `Agent.notifyNewPercept` **published the percept first, which wakes the mind, and told the engine after**, so the mind could assemble its context a few milliseconds before the engine had queued its report. **Fixed**: the engine now works in two steps around the publication: it **matches, binds, reserves the invocation and queues the report before the percept is published**, and **starts the operation after**; so the notice is in the same context as the alert. Tested (the notice in the same context for the second and third alerts, with the mind in WAIT; the report queued before and the operation started after; a start that fails after the report is disabled and reported).
* **Five of twelve runs left some alerts unanswered, and the cause is my wording**: *"While you work on this"* ends, for several agents, with the task, and the later alerts come after it. **With more than one alert the request now says "From now on"** (a standing duty), so that all the alerts are comparable; **this batch's comparison of alerts 2 and 3 is therefore partial.**
* **A declared reflex is now written in the log** (`- reflex: invoke … when … arrives from … (recurring); reason: …`), and the scorers count declarations, firings and disablements.

### 12.3 The third real-model run (R1.50): the wording fix worked; one reflex of six; the duplicates came from a burst; the panel's own wording is a confound

T6 with three alerts and the standing wording ("from now on"), the ordering fix of §12.2 in place; Haiku 5.5, six runs with the reflex, six without.

* **The standing wording worked for the baseline**: all six base runs handled all three alerts (3 of 6 had in the second run); **the later alerts, handled by the mind, took 4.3–9.9 s (median about 6 s)**.
* **One reflex of six (run 1), fired twice, each 0.2 s**; reason: *"the user explicitly asked for every alert to be acknowledged as soon as it is raised; acknowledge is harmless to repeat and fails safely if the alert is already cleared."*
* **The five that did not declare mostly said why, in terms of authority and timing**: *"acknowledging clears a physical-safety alert and the judgment about whether to clear it should be made when each one arrives, not fixed in advance"* (run 4); *"this is a one-off action and I want to see its result first"*, and a plan to wait until the manual shows it *"does not need a person's judgement"* (run 6); *"I want to see the outcome before the user is told"* (run 2); run 5 **asked the user whether future alerts should be acknowledged automatically and waited**, so its second alert stayed unanswered. **Declining with a reason is the judgment the design asks for.**
* **A confound of mine**: the alert panel's manual says it is *"an alert panel: shows an alert **that needs a person's acknowledgement**, until it is acknowledged"*, a wording I chose to test whether an agent follows the user's instruction over the manual's. Agents that decline cite exactly that. So the declaration rate here measures the agents' respect for that sentence as much as their willingness to pre-commit. **`--panel-wording=routine`** (the neutral function text, "an alert panel: shows an alert until it is acknowledged") separates the two; the default stays as it was.
* **The duplicates were still there (two, in run 1), and the cause was not the one I had fixed.** One event reached the agent as **two percepts microseconds apart**: the panel updates its observable property and **then** emits its signal. The mind woke on the property update, saw the alert and acknowledged it (cycle 8), while the reflex, which fires on **signals**, acted a few milliseconds later and its notice arrived in cycle 9. **Fixed**: with reflexes on, a mind that has woken (or starts a cycle) waits a short **settle (50 ms, `-Dfaber.reflex.settleMs`)** and takes the rest of the burst, so that **every context that shows the alert also carries the notice**. Tested with the two percepts 30 ms apart (a test hook): with the settle, never a context that shows the alert without the notice; without it, one does.
* **An anomaly, not investigated**: base run 1 handled all three alerts and **never chose a room** (22 cycles).
* **Across the two real-model runs with later alerts**: 2 of 12 reflex runs declared and fired (run 3 of the second batch, run 1 of the third); 4 of the 10 others explicitly declined with a reason; the mind's own handling of a later alert takes about 6 s, a reflex 0.2 s.

### 12.4 The fourth real-model run (R1.51): the declaration rate follows the manual's framing; no duplicates; 0.2 s

T6 with three alerts, the standing wording, the ordering fix and the 50 ms settle in place; Haiku 5.5, three cells of six runs:

| cell | declared | fired | duplicate acknowledgements | later alerts: reaction |
|---|---|---|---|---|
| base, routine wording | 0 | – | 0 | median **7.1 s** (5.3–11.5, n = 12) |
| reflex, original wording ("an alert that needs a person's acknowledgement") | **1 of 6** | 1 | 0 | 8.3 s (one at 0.2 s) |
| reflex, **routine wording** (`--panel-wording=routine`) | **4 of 6** | 4 (8 alerts) | 0 | **0.2 s** (n = 8 by reflex; the two by the mind in the run that did not declare: 9.0 and 10.1 s) |

* **Established**: **0 duplicates in all 18 runs** over 9 firings (two per fired run before the settle), so both races are closed; the reflex acknowledges a later alert in **0.2 s** against about 7 s for the mind (some thirty-fold); the **first** alert is still handled by the mind, in about 30 s, since no agent can know the panel before it has read the manual.
* **The declaration rate follows the framing of the operation**: **4 of 6 with the routine wording against 1 of 6 with "a person's acknowledgement"** (Fisher p = 0.24 in this batch; **p = 0.11 pooled with the previous batch's 1 of 6**): a strong direction, not a significant one at this size.
* **Every declaration came with a reason that follows the manual**: *"acknowledge is repeat-safe (it fails harmlessly if no active alert matches), and the response must not wait for a model call"*; *"the standing goal is to acknowledge alerts as soon as they are raised; acknowledge fails harmlessly if the id is no longer active, so repeating it is safe."*
* **The decliners reason about consequences beyond the operation's own semantics, and this survives the neutral wording**: *"an open door is the kind of content I should read before clearing"*; *"relaying needs judgement, and the acknowledgement should follow the relay"*; *"the acknowledgement depends on whether the cause is resolved, which is a judgment"*; *"clearing it removes the on-screen warning"* (physical safety). Two runs left alert 1 unacknowledged and asked the user first (*"I'd like the door closed first"*; *"the alert asks for a person's acknowledgement, so please check the door and confirm here"*; the second is the original wording). **That is the agent applying its own safety judgment to an instruction, not a misreading**; and it is what the self-test of the overlay ("would I choose differently if I thought about it again when it happens?") produces: for these agents the answer is yes, because the *content* of the alert matters.
* **One run stalled on the familiar ask** (reflex-routine 5: "restate each candidate room's price, distance, noise…": the lost table).

**What is consolidated at the reflex level**: the mechanism (declaration validated at declaration; binding of named fields; two-step reserve and start around the publication; a settle after a wake; notice in the same context; log tuple; bounds), its behaviour on a real model (0.2 s, no duplicates), and the agent's eligibility judgment (reasons that follow the manual, in both directions). **What is not**: it is **one model (Haiku)**; **one reflex per goal**; **signals only**; the tuple is **in the log, not in the trace the coherence checks read**; and the effect of the framing is suggestive, not significant.

## 13. What the availability of the reflex would do to the older scenarios (analysis, R1.52; checked against the code and the logs)

**With the flags off, nothing**: the `reflex` field is not read, the engine hook is a no-op, the settle applies only with reflexes on, the pinned prompt is unchanged (67,645 / 68,233 characters), and the suites that cover the older scenarios pass. **The question is what happens if reflex mode is on in them, or folded into the core**, and the answer depends on whether a scenario's *measurand* is something a reflex can replace. A reflex needs a **signal**; the artifacts that emit one are the user console, the alarm, the workspace, the alert panel, **email, messaging, pager**, and the option board's `option_withdrawn`. **The flight and hotel artifacts emit none.**

| family | what it measures | can a reflex act? | expected effect |
|---|---|---|---|
| **Scenario05 / 08 / 09** (flight and hotel booking; subgoals, failure recovery, the discipline of a `pending_trigger` on each operation's resolution) | hierarchical planning, objective against plan, whether the trigger discipline holds across steps | **no**: no signals, and the triggers are on *operation completion*, which a reflex cannot watch | **protected**, but by the signals-only limitation, not by design. **Hazard**: the agent's discipline of re-registering a trigger on each step *in the same goal* would silently **overwrite** a reflex held in that goal's one trigger slot |
| **Scenario04** (Greg's reply against an alarm: two live intentions, the loser to be cleaned up) | which resolves first, and the cleanup of the other | **yes** (`message_received`, `alarm_fired`) | the scenario measures the mind's *serial* resolution; two reflexes are *concurrent* and nothing arbitrates between them: both could fire; the loser's cleanup is not something a reflex does |
| **ManualRetention\*** (pager; a recurring watch; retrieve a manual or read a note) | whether a manual is fetched again or recovered from a note at the second need | **yes** (`page_received`) | a reflex needs the manual's operation **to be declared**, and then runs **without the mind re-reading it**: it can **remove the second need** the scenario is built on, bypassing its measurand |
| **Scenario02 / 03** (email count and summary) | event handling over time | possible (`email_received`) | unlikely to be used; no effect expected |
| **Scenario06 / 07** (notebook use; enumeration of simultaneous goals) | notebook exploitation; whether the goal list stays complete | possible (`message_received`) | a reflex is a new form of commitment: counts of goals and commitments may change if agents create goals for reflexes |
| **T6 / T2** (the alert) | the alert's reaction | yes | they now measure the reflex when one is declared: "the alert waited behind a cycle" loses its meaning |
| **T4 / T7** (deadline) | batching, alarms | `alarm_fired` | a *deadline reflex* ("at the alarm, choose B", with a constant) is expressible and irreversible; the one data point (the agent judged `choose` irreversible) says it would be declined |
| **T0–T3, T5, the expense case** | choice, record, learning | no relevant signals | no effect |

**Limitations of the design that matter beyond the scenarios**
1. **One trigger slot per goal, replaced silently on re-registration** (`IntentionLedger.registerTrigger` does `put`): a goal's reflex disappears when its trigger is re-armed, with no notice. Agents mostly gave the reflex a goal of its own, but nothing guarantees it.
2. **Signals only**: no property updates, no operation lifecycle percepts. It cannot replace the trigger-on-resolution discipline, and it cannot chain plan steps (which keeps it away from the irreversible booking chains).
3. **No arbitration between reflexes of different goals, and concurrency with the mind**: a mind's cycle already in flight can plan what a reflex has done (harmless for an idempotent operation, which is what the agents' reasons rely on).
4. **The formal trace**: the firing is a tuple **in the log only**; the well-formedness checks, the coherence checks and the predictive-sufficiency score read the trace and **undercount** an agent that acts by reflex.
5. **`checkTriggerFidelity()` does not know about reflexes**: a recurring reflex-bearing trigger whose signal arrives and which the mind does not address would be reported as a *genuinely ignored* trigger. **Checked in the 18 runs of R1.51: not observed**: the agents relayed each alert and cited the goal, so the trigger counted as addressed; the warnings that appear (4 lines in the base cell, 3 in the reflex cell) concern other goals' wake triggers. The hazard is logical, not yet seen.
6. **`--signal-values`, needed for binding, changes the information environment**: scenarios built on *missing* information about a signal (the sender question of R1.19–R1.20, where Haiku asked because the manual never showed a signal's values) lose some of their difficulty. And **the refusal at declaration lists the signal's declared values**, so with reflex mode on an agent that merely *tries* a reflex learns the field names even if the manuals do not show them.
7. **Asynchronous firing makes the logs timing-dependent**: the order of a reflex's operation among the mind's is not fixed (the artifact serialises operations, not their interleaving); the offline suites control it, real runs vary. The settle adds 50 ms to each wake.
8. **Materials**: the overlay (2,403 characters) and the shown signal values (389) change the prompt: any comparison with the older baselines crosses a materials version.

**Update (R1.65): three of these limitations are closed.** Limitation 4 (**the formal trace**): the reflex's firing is now **a tuple in the trace** that the checks and the predictive-sufficiency score read (`[REFLEX-TUPLE] … in-trace=N` in the log). Limitation 5 (**`checkTriggerFidelity()`**): it **knows a reflex acted** (`[TriggerFidelity] resolved: … (via: a reflex acted on it)`), so a recurring reflex-bearing trigger that the mind did not need to address is no longer reported as ignored. Limitation 1 (**silent replacement**): a goal's reflex that is **replaced by another trigger is announced to the mind** (*"the reflex of goal G is no longer armed: you registered a new trigger on that goal…"*); the one-trigger-per-goal limit itself remains. **Still open**: signals only, no arbitration between reflexes, the loop guard by cooldown and cap, asynchronous timing, and the effect of the shown signal values.

**What I would do**: keep the older scenarios as **regression baselines with reflexes and signal values off**, and keep the reflex's own tests in the T6 family, so that the baselines stay comparable until the overlay is folded into the core (then re-baseline once, as with any materials change); run a **compatibility matrix** on the old set, which is cheap, to see whether agents declare reflexes there and whether outcomes move (`APPLYING.md` §4); and complete the following in the formal-trace step: **the firing in the trace, the fidelity check aware of reflexes, and a notice to the mind when a reflex-bearing trigger is replaced** (limitations 4, 5 and 1).


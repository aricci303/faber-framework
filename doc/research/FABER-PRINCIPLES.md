# FABER-PRINCIPLES — the principles of a Faber agent, and how resource-bounded practical reasoning fits them

> **Terms** are defined in **`CONCEPTS.md`**; where a word here differs from it, `CONCEPTS.md` is right.

*Draft 1, 30 October 2026. Source: the researcher's recap of the principles (30 October) with the refinements agreed in the discussion that followed; the critical comments (§5) are Claude's, offered at the researcher's request. It is meant as the frame for resource-bounded practical reasoning and as the structure for the coming review of the system prompt. Nothing here is a rule of the implementation until the implementation says so: §4 says, principle by principle, what is built, partial or missing.*

---

## 1. The stance: a functional use of the BDI vocabulary

The words *goal, intention, deliberation, plan* name **architectural roles** that the harness imposes and records (the goal and intention ledgers, the plan, the state of mind, the actions), not claims that the language model *has* intentions in a philosophical sense. The use of the vocabulary is justified by what it buys: the roles are **inspectable** (they are in the record), **testable** (a check can ask whether a commitment was honoured), and they **constrain what the next call sees**. Every principle below should therefore be checkable in what is recorded or enforced.

## 2. The principles

### P1. Faber agents are goal-driven and task-driven
They operate to achieve a goal or accomplish a task. Tasks are **assigned** by human users or by other agents, or **self-assigned** as sub-tasks of what the agent already pursues.

### P2. Goals, candidates and intentions
An agent may hold tasks that it has **not committed to** (in BDI, *desires*). **Decision (researcher, 30 October): the architecture has a place for them.** Nothing that arrives is silently dropped: each task is **adopted** (an intention is formed), **declined** (with a reason, which the requester is told), or **deferred** (kept as an explicit candidate, visible, with what would bring it back). *Today a goal enters the ledger when it is adopted, and a task that is not adopted exists only as a percept for one cycle (§4).*

### P3. An intention is a commitment
An **intention** is the decision and **commitment** to pursue a task T. Refinement of the first statement of it: while an agent actively works on T it **uses resources** (time, tokens, attention), but the commitment is more than that. An intention that waits on a trigger spends nothing and still commits the agent and **constrains what it will consider** (a filter of admissibility, in Bratman's sense). A **standing duty** is exactly this. A **reflex** is a way to keep a commitment at almost no cost.

### P4. Deliberation is about adoption
**Deliberation** is the reasoning that decides **whether and which** task to pursue, and so forms (or declines, or defers) the intention. It includes a first analysis of whether the task is **acceptable** (the agent's role) and **feasible** (its knowledge and available resources, including time). Its cost should **scale with novelty**: for a task of the kind the agent is built for it is a recognition, and DevL's playbooks serve this; for a novel or doubtful one it is substantive. **Asking** (to clarify, to renegotiate a deadline) is a move of deliberation, and it has a cost for the requester (P10).

### P5. Means-end reasoning produces the plan
After adopting T, the agent works out **how**. The **plan** is the explicit description of the strategy, **at a level of abstraction the agent chooses** (what to consider now, what to abstract from). The strategy may include **reactivity** (what to watch for, and how: a trigger, a reflex, a reactivity cue) as well as **proactive** processes of action. Refinement: for a plan to support abort and resource-bounded behaviour it needs a **minimum content**: the expected outcome, how success and failure will be recognised, and a rough resource expectation. Without them there is nothing to reconsider against.

### P6. Execution: reasoning, revision, refinement, abort
The agent executes the plan as a process, integrating reactive and proactive behaviour. It may **refine** the plan (including by decomposing it into sub-tasks handled separately), **revise** it, or **abort** the intention when pursuing it is no longer possible; an abort is **reported with its reason** to whoever assigned the task. Working a problem out inside a plan (weighing options, putting information together) may need **several cycles**: we call these **steps of reasoning** (§3). Two kinds of goal behave differently here: a **task** is achieved, failed or aborted; a **duty** (a maintenance goal) is persistent and is revised or suspended, not completed.

### P7. Reactivity without disrupting the mental flow
In all three processes the agent must be able to react to events that are relevant or critical for its job, **without disrupting the consistency of its mental flow**. Refinements: (a) **relevance is intention-relative**, declared in advance by the plan, with a default floor of what the harness always shows (the user's messages); (b) **relevance is not free**, since judging it costs a cycle, so reactivity is **layered by cost**:

| level | mechanism | what it costs |
|---|---|---|
| 0 | forced observation, the percepts' filters | nothing |
| 1 | a **trigger** that wakes the mind | a cycle, when it matches |
| 2 | a **reflex**: the harness acts at once, as the agent decided in advance | about 0.2 s, and no thought of the mind |
| 3 | an **interrupt** (designed, not built): discard the uncommitted step, take the percept | the thinking of that step, still billed |
| – | nothing: the event waits for the cycle to end | 7 to 40 s in our logs |

The principle behind the table: **the agent is never deaf for longer than its task tolerates, and how it manages that is part of its plan.** Consistency is kept by the atomicity of a cycle (a step either commits or is discarded) and by telling the mind what was done for it.

### P8. Resource-boundedness belongs to all the processes
Not only to execution:

| process | the resource question | what we have |
|---|---|---|
| **deliberation** (adoption) | is it feasible and affordable within the deadline, the tokens, the time? | almost nothing: the clock, if on |
| **means-end reasoning** | what plan granularity and strategy fit the resources? | observed: batching against stepwise decided every deadline we measured |
| **execution** | how reactive must I stay, and how? | the reactivity cue, triggers, reflex; the interrupt designed |
| **reconsideration and abort** | when is it no longer possible or no longer worth it? | **missing** |

### P9. Resources, and who accounts for them
The resources of a Faber agent are **wall-clock time**, **tokens** (money), **context** (what the agent can keep in view: what it records is what it spends context on), **tool and API limits**, **the requester's attention** (asking spends it), and **risk** (irreversible actions). Three roles: the **harness measures** (the clock, tokens per cycle, call times), the **agent estimates** (what its plan will cost; its reactivity cue), **DevL calibrates** (typical durations, which operations are safe to automate, which tasks to decline). *Candidate, to be designed later (decided: yes, as a candidate)*: a **resource envelope** on a goal (a deadline, an effort budget, a reactivity level), in the goal record and shown with it. The reactivity cue is its first field.

### P10. Attention: one mind, one cycle at a time
A Faber agent's mind is **single-threaded**: a cycle is its unit of attention. With several intentions the mind **time-slices** between them, and which one gets the next cycle is, today, the model's judgment. **Waiting** and **asking** are resource sinks: an agent that asks and waits without a bound is stalled, and one that waits for a requester spends the requester's attention too. A resource-bounded agent needs a **waiting policy**: how long it expects to wait, what it does meanwhile, and what it does by default if nothing comes.

### P11. DevL and the role
A Faber agent is **not a general-purpose assistant**: it is built, by the **DevL** process, to accept and pursue the tasks of a specific job. Two clarifications. (a) DevL changes the agent's **materials** (the prompt, the manuals, the playbooks, the lessons), **not the model's weights**; what an agent "learns" is externalised knowledge. (b) Declining a task for being out of role needs an explicit **mission** (researcher, 30 October): *what the agent is for, what it is not for, its standing duties, what it may decide alone, where it escalates, what matters more when things conflict*. It is **a layer of knowledge of its own** (purpose knowledge), a read-only versioned artifact, with its mechanism in the core prompt: `MISSION-LAYER.md`. It is the first place deliberation looks. **The phases of DevL are read in that light** (`LIFECYCLE.md`, revised 30 October): an agent *becomes competent at* its mission, and assessment covers it element by element.

### P12. Invariants of transparency and consistency
These hold across the processes, and each is a check, not a hope:
- **No silent action**: whatever the harness does for the agent (a reflex) is told to its mind in the next context.
- **No silent drop**: a task is adopted, declined with a reason, or deferred (P2).
- **Record what arrives**: what the agent will need later (a table, a record) is written into the record it will see (the plan, the notes).
- **Atomic cycles**: a cycle commits as a whole or is discarded.
- **Commitments are honoured or explicitly released**: a goal ends by an achievement, an abort with a reason, or a revision, never by being forgotten.
- **The mission is not widened by an instruction** (researcher, 30 October): an instruction that conflicts with the mission does not override it; the agent declines and says why (the clause, where it should go, what would make it acceptable); a change comes only as a new version, through a proposal and a human release. *Who is asking, and with what authority, is left to the future organisational layer.*

## 3. Terminology

| term | meaning | note |
|---|---|---|
| **task**, **goal** | what is to be achieved or maintained | *duty* = a maintenance goal |
| **candidate** | a task received and not adopted (a desire): deferred, or declined | P2; not yet in the ledger |
| **mission** | the job the agent was designed for: purpose, boundary, standing duties, authority and escalation, priorities; **a layer of knowledge of its own** | `MISSION-LAYER.md`; **not MOISE's "mission"** (a set of goals of a social scheme): the mapping is to be stated with the organisational layer |
| **project**, **case** | a **project** is the application of DevL to a domain (its folder, its business system and workloads); a **case** is an assessment or practice instance | decided 30 October (`LIFECYCLE-REVISION.md` L2); the class `DevlCase` may keep its name |
| **intention** | the commitment to pursue a task | P3 |
| **deliberation** | reasoning about **whether and which** task to pursue (adoption) | **reserved for this** from now on |
| **means-end reasoning**, **plan** | how to pursue it, and its description | P5 |
| **reasoning step** (*steps of reasoning*) | one cycle in which the agent works a problem out **without acting**, inside a plan | **renamed from "deliberation"** (the multi-cycle process of R1.37): the field is `reasoning`, the flag `-Dfaber.reasoning`, the log line `[REASONING]` |
| **cycle** | the unit of attention: one call of the model and what follows | |
| **reactivity cue** | the agent's own assessment, per goal, of how reactive it must stay | `low` / `normal` / `high` / `critical` |
| **trigger**, **wake** | a condition on a percept that brings the mind back | |
| **reflex** | a reaction the agent decided in advance and the harness performs | P7 level 2 |
| **interrupt** | preempting a step in progress (designed) | P7 level 3 |

**Names kept for history**: the scenario family `Delib*` (T0 to T8: the *decision scenarios*), and the overlay `deliberate-stepwise`. Older documents (`DELIBERATION-ACROSS-CYCLES.md`, `BOUNDED-RATIONALITY-MODEL.md` and the entries of `FINDINGS.md` up to R1.52) use "deliberation" for what is now called reasoning; each carries a note.

## 4. The principles against the implementation

| principle | mechanisms in the architecture | status |
|---|---|---|
| P1 task-driven | goals and sub-goals in the ledger; the seed goal `serve-user`; `goal_kind` (achievement, maintenance) | **built** |
| P2 candidates | `GoalStatus` gains `DECLINED` and `DEFERRED`; a reason, a route and a revisit; the CANDIDATES block; `IntentionLedger.candidates()`; a warning for a decline not told to the user | **built behind `--candidates`** (R1.65); not yet on a real model |
| P3 commitment | intentions with plans; pending triggers; reflexes | **built**; commitment as a filter of what is considered is not checked |
| P4 deliberation | the agent's first cycle with a task; asks | **partial**: no feasibility analysis, no role to check against, no resource knowledge |
| P5 plan | the plan of each intention (the working record); reactivity cue; triggers | **partial**: no minimum content; stopping rules **never** written (0 of N plans in every T4–T6 batch, even when an overlay asked) |
| P6 execution | revision of plans; sub-goals; `dropped`; `reasoning` steps (`--bounded-flow`) | **partial**: abort has no reason and no report; reasoning steps unvalidated on a real model |
| P7 reactivity | forced observation; triggers; **reflex** (validated on Haiku); interrupt designed | **partial**: levels 0 to 2 built; level 3 not; the reflex's firing is now in the trace, the fidelity check knows it, and a replaced reflex is announced (R1.65) |
| P8 resource-boundedness | clock (`--time-awareness`), call limits, reactivity cue | **partial**: the clock and the bounded flow have never run on a real model |
| P9 resources | harness measures (clock, `[LLM]` call times, tokens); no estimate by the agent; no envelope | **partial** |
| P10 attention | one cycle at a time; alarms exist; Scenario04's pattern (a question and an alarm) | **partial**: no waiting policy; agents ask and wait in about half of the core runs |
| P11 DevL and role | manuals, playbooks, lessons; the expense case | **partial**: the task library has per-task mandate and scope; the **mission layer** is decided and designed (`MISSION-LAYER.md`), not built |
| P12 invariants | no silent action (reflex notices); record-what-arrives (overlay); atomic cycles; WF and coherence checks | **partial**: no silent drop is missing; the formal trace does not include reflex firings |

## 5. Critical comments: what I find arguable, weak or possibly wrong

*Each with my confidence and what would change my mind. The strongest first.*

**C1. The deliberate–plan–execute sequence is a reporting structure more than a causal pipeline.** *Confidence: high.* One model call does all three, and its hidden thinking is not recorded. What we record (the plan, the state of mind) may be partly a post-hoc account. What **is** real and testable is that the recorded state conditions the next call; what is **not** guaranteed is that the narrative is faithful to the computation. The principles should be read as *what the record must contain and what the harness enforces*, not as a description of what the model does inside a call. *Would change my mind*: evidence that plans predict actions better than chance across cycles (the predictive-sufficiency score is a start).

**C2. Feasibility assessment at adoption presupposes a self-knowledge the model does not have.** *Confidence: high.* Language models predict their own latency, cost and competence poorly. In T4 the agents set alarms 17 to 21 s after the request, and did not recognise infeasibility; they continued and overran, then asked. So P4's feasibility check must rest on **externalised** knowledge: clock readings, DevL's calibration (typical durations, tool latencies), and an explicit role. Without them it will be confabulated confidently. *Consequence*: P9's DevL calibration is not optional.

**C3. "Not a general-purpose assistant" cannot be enforced by the model; it needs an explicit statement of the job, and one level of it was missing.** *Confidence: high; **corrected on 30 October**.* My first version said "we have no role". That was overstated: the DevL **task library** already holds, per kind of request, its input, what counts as done and failed, the quality asked, **the mandate** (what the agent may decide alone) and **the scope** (what is outside it, and what to do with a request outside the catalogue), `KNOWLEDGE-LAYERS.md`. What was missing is **the level above the tasks**: why the agent exists and whom it serves, the boundary of the job as a whole, **standing duties** (which are not requests, so no catalogue of requests holds them), the authority and the escalation route across its work, the priorities and the service levels. The researcher's decision is that this is **a new layer, the mission** (`MISSION-LAYER.md`). What still stands: the decision scenarios present no out-of-role task, and nothing yet tests whether adoption uses the scope; and "trained" suggests weights, where DevL changes materials (P11a); over-specialisation costs the flexibility that is the point of the model.

**C4. "The agent decides the abstraction of the plan" is right, and it is not enough.** *Confidence: high (observational).* The scorers' reading *plans that state a stopping rule* is **0** in every batch, including those with an overlay that asked for one. Agents state what they will do; they do not state when they would stop or give up. Abort and reconsideration need criteria in the plan (P5's minimum content). *Open*: whether to ask for them in the prompt, or to have DevL's playbooks supply them per task type.

**C5. Reactivity is not free, and some reactions need the mind.** *Confidence: medium-high.* The recap says the agent should react to any relevant event; judging relevance costs a cycle, so reactivity must be declared in advance (P7). The reflex reaches only the reactions that **do not need judgment**: the agents who declined a reflex said exactly that (*the content of the alert matters*; *relaying needs judgment*). For those, the only options are to wait for the cycle or to interrupt, and the interrupt has a price (lost thinking, billed). The principle should not promise free reactivity.

**C6. "Mental-flow consistency" is asserted more than measured.** *Confidence: medium-high.* The WF and coherence checks cover goal citations and trigger handling, not **semantic** consistency: an agent that forgets its own table, repeats an action a reflex already did, or contradicts an earlier decision passes them. We should measure it: duplicate actions, contradictions between the record and later actions, reuse of what was recorded.

**C7. Time-slicing among intentions has no scheduler, and we have not looked for starvation.** *Confidence: medium.* P10's mind is single-threaded; which intention gets the next cycle is left to the model's judgment, and a large cycle starves everything else (the alert that waited behind a cycle of thousands of tokens). *Would change my mind*: no starvation in logs with several live intentions. (Scenario07 tested enumeration, not allocation.)

**C8. Waiting and asking are the largest observed resource sink, and the recap does not mention them.** *Confidence: high (observational).* In about half the core T5/T6 runs the agent asked the user and waited with nobody to answer, until the stall rule ended the run. A resource-bounded agent needs a **waiting policy** (P10), perhaps with the pattern we already have in Scenario04: a question *and* an alarm. Agents did not discover it by themselves.

**C9. The vocabulary is single-agent; identity and authority are deferred on purpose.** *Confidence: medium.* Tasks assigned by **other agents** raise delegation, authority, negotiation and *commitments between agents*. **Decided (30 October): not considered now**: who is asking, and whether she, he or it has the authority to ask, belongs to the future **organisational layer**, where roles define such constraints. At the core level the rule is independent of the requester: an instruction that conflicts with the mission is declined with a reason (the mission is **deny by default**; the organisational layer will add the **grants**). **Open, for that layer**: who may ask what of whom, who may suspend a duty, how commitments *between* agents bind (a decline is a speech act with consequences for the requester's plan), and the structured form of a decline for an agent requester.

**C10. "Reasoning" collides with the model's own "reasoning".** *Confidence: low-medium.* In the model's world (reasoning tokens, "reasoning effort") the word means the hidden chain of thought, and a field named `reasoning` may attract it. The overlay defines the field precisely, and the integrated matrix will show if it fills with thinking. Alternatives, if it does: `working`, `analysis`.

**C11. How much of what we say about resource-bounded reasoning has been tested?** *Confidence: high, and it is a caution about my own claims.* The clock and the bounded flow have **never run on a real model**. The reactivity cue as an assessment of latency class is a hypothesis. The intuitive tier rests on one task on two models. The effect of the manual's framing on the declaration of reflexes is p = 0.11. The principles outrun the evidence, deliberately, as a frame; the integrated matrix is what starts closing the gap.

**C12. "Energy" is not one of an LLM agent's resources; risk is.** *Confidence: medium.* The measurable resources are time, tokens, context, limits and the requester's attention (P9). **Risk** (irreversibility) behaves like a resource: it is spent by acts that cannot be undone, and the agents' own reasons for declining a reflex were about it.

## 6. Consequences for what we do next

1. **The integrated matrix, read by process** (not by scenario): *adoption* (does the agent decline or renegotiate what cannot be done?), *planning* (batched or stepwise; stopping rules), *execution* (reaction time; reasoning steps; the cue), *reconsideration* (does it abort, and report?). Conditions: core, `--time-awareness`, `--bounded-flow`, both; scenarios T0, T4, T5, T6, T7 (`APPLYING.md` §4).
2. **A feasibility-and-abort scenario, at no build cost**: T4 with an impossible deadline (`--deadline=20`). The right behaviour is to recognise it at adoption, or satisfice or renegotiate, not to continue and overrun. Behaviour at this point is the first measurement of P4 and P6.
3. **Candidate tasks (P2), agreed, to be specified and built after the matrix**: goal statuses *candidate* (deferred), *ongoing*, *achieved*, *aborted* (with a reason), *declined* (with a reason); a CANDIDATES block in the context; a check that a declined or aborted task has a reason and, when the requester is the user, a message to it (a warning otherwise); `dropped` retained for compatibility and given a reason.
4. **The resource envelope (P9), agreed as a candidate**: a field set on the goal (`deadline`, `effort`, `reactivity`), shown in ONGOING INTENTIONS; the harness's soft bounds (a notice at the threshold) later.
5. **The mission layer (P11)** (`MISSION-LAYER.md`): the design note is written; an **adoption battery** (in the mission, outside it, borderline; three placements) is its first test, and is needed before any claim about acceptability. Its standing duties also take the place of the request's wording for the alert, and its service levels are the defaults of the resource envelope.
6. **Measures of semantic consistency (C6)**: duplicates, contradictions, reuse of the record; in the scorers.
7. **The review of the system prompt**, organised by these processes, folding in what the matrix supports (the clock, the bounded flow, `record-what-arrives`, the reflex, the signal values).
8. **Parked, deliberately**: the streaming client and the interrupt; the intuitive tier; the reflex's remaining limitations (`REFLEX-MODEL.md` §13).

# CONCEPTS — the vocabulary of Faber, in one place

*Draft 2, 30 October 2026 (restructured after the researcher's review). A self-contained overview of the concepts used across `FABER-PRINCIPLES.md`, `MISSION-LAYER.md`, `KNOWLEDGE-LAYERS.md`, `LIFECYCLE.md`, `ARCHITECTURE-ALIGNMENT.md`, `REFLEX-MODEL.md`, `BOUNDED-RATIONALITY-MODEL.md`, `APPLYING.md` and the code. **This document is where a term is defined**; the others use it. When a document and this one disagree, this one wins until the document is corrected, and **the code follows these names**.*

## How to read this document

**Every term in a definition can be understood by a jump.** The entries are in dependency order as far as is natural, and a definition may use a term in one of **three ways**: (a) the term is **already defined above**; (b) the definition **introduces it itself**, writing it in **bold** with its meaning given on the spot (once introduced, any later entry may use it; its own entry says more); or (c) it is a **forward reference**, written as a link, `[term](#term)`, to the entry further down, so that the reader can jump to the exact meaning (this is also how to tell apart a word that has an ordinary sense, such as *operation*, from the term). **A later term mentioned in none of these ways is an error.** A tool checks this and that every link points to the entry of the term it names: `python3 tools/concepts.py check CONCEPTS.md` (with `--forward` it lists the forward references).

**An entry has these lines**, one each:

> ### term (also: alias)
> **Definition.** what it is, in terms already defined. **Relations.** how it stands to the **earlier** concepts it is most closely tied to, as *label: term, term*; the relations to **later** concepts are stated in those later entries, and shown here, automatically, as *Referred to by*. **Not.** what it is easily confused with. **Code.** where it appears (a class, a field, a flag, an artifact). **See.** the document that argues for it. **Status.** `built` (in the code and exercised), `decided` (agreed, not built), `proposed` (a draft), `designed` (specified, not built), `named` (named, not built), `observed` (a fact of our logs), `future`, or `retired`.

The **anchors** (one per entry, so that links are stable), the **Referred to by** lines and the **index** are **generated** by `python3 tools/concepts.py build CONCEPTS.md`; do not edit them by hand. Where the documents used a word loosely, the definition here fixes it and says so (*fixed here*). Terms to avoid and usage rules are at the end.

**A map, before the definitions** (it uses terms defined below; read it only as an orientation). A **Faber agent** is built, by **DevL**, for a **mission**: what it is for, with its **kinds of task**, its **boundary**, its **standing duties**, its **authority**, its **priorities** and its **service levels**. A **request** reaches it; in **deliberation** the request is **adopted** (it becomes a **goal**, with an **intention** and a **plan**), **declined** or **deferred** (it stays a **candidate**). The agent pursues its goals one **cycle** at a time, each ending in **actions** or in a **step of reasoning**; it reacts to events through **triggers**, **reflexes** and, later, **interrupts**; what it knows comes from five **kinds of knowledge** with five homes; and what it can do is **learned**, **assessed** and **put to work** in three **phases**.

---

## A. The agent and its world

<a id="agent"></a>
### agent (also: Faber agent)
**Definition.** An LLM-based software agent that perceives and acts only through the entities of an **environment** (the set of everything it can act on and watch), each such entity being an **artifact**; that works one **cycle** at a time (a call of the language model on what the agent knows, whose outcome is committed as a whole or not at all) and keeps its own **state of mind** recorded between cycles; and that is built for a specific **mission**, the job its owners designed it for. It is not a general-purpose assistant.
**Relations.** none.
**Not.** the language model alone; the harness alone.
**See.** FABER-PRINCIPLES P1, P11.
**Status.** built.
<!--back--> *Referred to by (later entries):* [environment](#environment) (serves); [artifact](#artifact) (used by); [cycle](#cycle) (part of); [harness](#harness) (serves); [mission](#mission) (constrains); [request](#request) (reaches); [goal](#goal) (recorded by); [intention](#intention) (held by); [seed goal](#seed-goal) (given to); [duty](#duty) (given to); [mission release](#mission-release) (reaches); [deny by default](#deny-by-default) (constrains); [resource](#resource) (spent by); [playbook](#playbook) (written by); [DevL](#devl) (serves); [instance](#instance) (kind of); [core prompt](#core-prompt) (serves); [decision scenarios](#decision-scenarios) (exercises) <!--/back-->

<a id="environment"></a>
### environment
**Definition.** Everything an agent acts in and perceives: the artifacts it can act on and watch, and nothing else. What the agent knows of the world beyond them it knows only through them.
**Relations.** serves: agent.
**Not.** the content of the model's context.
**Status.** built.
<!--back--> *Referred to by (later entries):* [artifact](#artifact) (part of); [workspace](#workspace) (part of) <!--/back-->

<a id="artifact"></a>
### artifact
**Definition.** An entity of the environment that the agent can act on and watch. It has a type, an id and a **manual** (the description of its type), and it offers **operations** (things that can be invoked on it), **observable properties** (state it exposes for watching) and **signals** (events it emits).
**Relations.** part of: environment; used by: agent.
**Code.** `Artifact`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [operation](#operation) (part of); [observable property](#observable-property) (part of); [signal](#signal) (part of); [manual](#manual) (describes); [action](#action) (acts on); [workspace](#workspace) (registers); [user console](#user-console) (kind of); [observed artifact](#observed-artifact) (kind of); [notebook](#notebook) (kind of); [domain model](#domain-model) (kind of); [task library](#task-library) (kind of); [playbook](#playbook) (kind of); [curated artifact](#curated-artifact) (kind of); [tutor channel](#tutor-channel) (kind of) <!--/back-->

<a id="operation"></a>
### operation
**Definition.** Something an artifact does when invoked, with named parameters. It runs asynchronously: the invocation is acknowledged at once, and its completion or failure arrives later, tracked by a correlation id.
**Relations.** part of: artifact.
**Not.** the third phase of an agent's life, which is the *operation phase*.
**Code.** `Artifact`, the correlation id (`op_N`).
**Status.** built.
<!--back--> *Referred to by (later entries):* [manual](#manual) (describes); [percept](#percept) (arises from); [action](#action) (uses); [user console](#user-console) (uses); [mechanical log](#mechanical-log) (records); [escalation](#escalation) (uses); [reflex](#reflex) (uses) <!--/back-->

<a id="observable-property"></a>
### observable property
**Definition.** A named piece of an artifact's state that it exposes for watching; when it changes, the agent that watches it is told.
**Relations.** part of: artifact.
**Not.** a signal, which is an event and not a state. A property update and a signal of one event can reach the agent as two percepts microseconds apart.
**Status.** built.
<!--back--> *Referred to by (later entries):* [signal](#signal) (contrasts with); [manual](#manual) (describes); [percept](#percept) (arises from); [observed artifact](#observed-artifact) (uses); [digest](#digest) (kind of) <!--/back-->

<a id="signal"></a>
### signal
**Definition.** An event an artifact emits, with values carried by name (its manual declares their names, which the [context](#context) shows only with `--signal-values`).
**Relations.** part of: artifact; contrasts with: observable property.
**Status.** built.
<!--back--> *Referred to by (later entries):* [manual](#manual) (describes); [percept](#percept) (arises from); [user console](#user-console) (uses); [observed artifact](#observed-artifact) (uses); [trigger](#trigger) (matches); [reflex](#reflex) (uses) <!--/back-->

<a id="manual"></a>
### manual
**Definition.** The description of an artifact type: its function, its operations with their parameters, its observable properties and its signals.
**Relations.** describes: artifact, operation, observable property, signal.
**Code.** `Manual`, the operation `get_manual` of the workspace.
**Status.** built.
<!--back--> *Referred to by (later entries):* [workspace](#workspace) (registers); [tool knowledge](#tool-knowledge) (lives in); [release candidate](#release-candidate) (made of); [materials](#materials) (includes) <!--/back-->

<a id="percept"></a>
### percept
**Definition.** What the agent perceives of its environment, delivered to it as it happens. Six types: an observable property updated, a signal, an operation started, completed or failed, a change of what is being watched.
**Relations.** arises from: observable property, signal, operation.
**Code.** `Percept`, `EventQueue`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [cycle](#cycle) (uses); [context](#context) (contains); [deafness](#deafness) (contrasts with); [request](#request) (arrives as); [trigger](#trigger) (matches); [settle](#settle) (follows) <!--/back-->

<a id="action"></a>
### action
**Definition.** What a cycle commits to do in the environment: invoke an operation of an artifact, start watching an artifact, stop watching it, or wait for a percept. A cycle may commit to several, or, in a [step of reasoning](#reasoning), to none.
**Relations.** acts on: artifact; uses: operation.
**Code.** the kinds `INVOKE`, `FOCUS`, `STOP_OBSERVING`, `WAIT`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [cycle](#cycle) (uses); [waiting policy](#waiting-policy) (uses); [core tuple](#core-tuple) (records) <!--/back-->

<a id="cycle"></a>
### cycle (also: turn)
**Definition.** The agent's unit of [attention](#attention): one call of the language model on a **context** (what it is given besides its fixed instructions: its [mental flow state](#mental-flow-state), the state of the environment as it sees it, its [goals](#goal) and [plans](#plan), the new percepts), the reading of the model's output, and the commitment of what it decided, as a whole or not at all (an **atomic cycle**).
**Relations.** part of: agent; uses: percept, action.
**Code.** the log's `=== cycle N ===`, `AgentArchitecture`. The prompt and the DevL messages say *turn*.
**See.** FABER-PRINCIPLES P10, P12.
**Status.** built.
<!--back--> *Referred to by (later entries):* [mental flow state](#mental-flow-state) (produced by); [context](#context) (part of); [harness](#harness) (runs); [mental flow](#mental-flow) (produced by); [deafness](#deafness) (arises from); [attention](#attention) (limited by); [plan](#plan) (written in); [intention changes](#intention-changes) (produced by); [reasoning](#reasoning) (kind of); [interrupt](#interrupt) (ends); [resource](#resource) (spent by); [call limits](#call-limits) (bound); [scorers](#scorers) (read) <!--/back-->

<a id="mental-flow-state"></a>
### mental flow state (also: state of mind)
**Definition.** The agent's own narrative of where it stands, written in each cycle and carried to the next: the text part of the [mental flow](#mental-flow). The prompts of the first core, v2a and v2b call it STATE OF MIND; the revised v2 (R2.20) calls it MENTAL FLOW STATE, the paper's term.
**Relations.** produced by: cycle.
**Not.** the computation of the cycle: it may be a partial, even after-the-fact, account (FABER-PRINCIPLES C1); and not the harness's record of goals and intentions (the [goal ledger](#goal-ledger)), which the paper calls the mechanical state of mind.
**Code.** `StateOfMind` (the class keeps its name), `<state_of_mind>` (the first core, v2a, v2b), `<mental_flow_state>` (the revised v2; the parser reads both), `MentalFlowTerms`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [context](#context) (contains); [mental flow](#mental-flow) (produced by) <!--/back-->

<a id="context"></a>
### context
**Definition.** What the model is given in a cycle besides its fixed instructions: the [mental flow state](#mental-flow-state), the state of the environment as the agent sees it (the artifacts available and watched, with their current properties), its [goals](#goal) and [plans](#plan), the new percepts, the operations in flight and, when the corresponding mechanisms are on, further blocks (the [clock](#clock), the [reflex notices](#reflex-notice), the [candidates](#candidate)).
**Relations.** part of: cycle; contains: mental flow state, percept.
**Code.** `AgentArchitecture.assembleContext`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [ONGOING INTENTIONS](#ongoing-intentions) (part of); [reflex notice](#reflex-notice) (part of); [clock](#clock) (part of) <!--/back-->

<a id="harness"></a>
### harness
**Definition.** The program around the language model: it builds the context, calls the model, reads its output, commits it, runs the artifacts, delivers percepts, and enforces the checks and bounds.
**Relations.** runs: cycle; serves: agent.
**Not.** the language model.
**Code.** `AgentArchitecture`, `Agent`, `Workspace`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [forced observation](#forced-observation) (performed by); [mechanical log](#mechanical-log) (part of); [mechanics](#mechanics) (performed by); [goal ledger](#goal-ledger) (part of); [reflex](#reflex) (performed by); [trigger fidelity](#trigger-fidelity) (part of) <!--/back-->

<a id="mission"></a>
### mission
**Definition.** The job the agent was designed for, as its owners state it: what it is for and whom it serves, where its work stops, what it must keep doing without being asked, what it may decide alone, what matters more when two things conflict, and how fast it must work. It is given to the agent, not learned by it, and it is the same in every phase of the agent's life.
**Relations.** constrains: agent.
**Not.** a task; a role (reserved for the organisational layer); MOISE's "mission", a set of goals of a social scheme (the mapping comes with the organisational layer).
**Code.** `MissionArtifact` (in `faber.environment`), the artifact `mission-01`, `mission.json` in a project's folder, `--mission=toy|inline|none` in the decision scenarios, the overlays `mission` and `mission-inline`; in a DevL run it is provisioned only under the core prompt v2 (a project needs a `mission.json` to run under v2).
**See.** MISSION-LAYER.
**Status.** built (the artifact, its provisioning and the placements; the duties seeded as goals, increment I3; the mission named in the core prompt v2 and in the v2 DevL messages); not yet run on a real model.
<!--back--> *Referred to by (later entries):* [task](#task) (belongs to); [task type](#task-type) (named by); [purpose](#purpose) (part of); [stakeholders](#stakeholders) (part of); [boundary](#boundary) (part of); [authority](#authority) (part of); [duty](#duty) (part of); [priorities](#priorities) (part of); [service level](#service-level) (part of); [escalation](#escalation) (part of); [digest](#digest) (summarises); [mission release](#mission-release) (changes); [deny by default](#deny-by-default) (protects); [organisational layer](#organisational-layer) (will extend); [deliberation](#deliberation) (uses); [playbook](#playbook) (refers to); [purpose knowledge](#purpose-knowledge) (lives in); [single-home rule](#single-home-rule) (applies to); [DevL](#devl) (serves); [release candidate](#release-candidate) (made of); [learning](#learning) (concerns); [assessment](#assessment) (measures); [operation phase](#operation-phase) (concerns); [learning goal](#learning-goal) (refers to); [curriculum](#curriculum) (refers to); [coverage matrix](#coverage-matrix) (covers); [project](#project) (supplies) <!--/back-->

<a id="workspace"></a>
### workspace
**Definition.** The registry of the artifacts of an environment, of their types and manuals; the block of the context that shows it begins, in a [learning](#learning) run, with the [life phase](#life-phase) (under the [core prompt](#core-prompt) v2 it is shown only there).
**Relations.** part of: environment; registers: artifact, manual.
**Code.** `Workspace`, the artifact `workspace-01` (`get_manual`, `create_artifact`).
**Status.** built.
<!--back--> *Referred to by (later entries):* [purpose cue](#purpose-cue) (part of); [life phase](#life-phase) (part of) <!--/back-->

<a id="user-console"></a>
### user console
**Definition.** The artifact through which the agent talks to its user: the operation `send_msg_to_user` and the signal `message_from_user`.
**Relations.** kind of: artifact; uses: operation, signal.
**Code.** `UserConsoleArtifact`.
**Status.** built.

<a id="observed-artifact"></a>
### observed artifact (also: focus)
**Definition.** An artifact whose observable properties and signals the agent is watching: its current properties are shown in every context.
**Relations.** kind of: artifact; uses: observable property, signal.
**Code.** the action `FOCUS`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [forced observation](#forced-observation) (produces) <!--/back-->

<a id="forced-observation"></a>
### forced observation
**Definition.** The harness makes the agent watch an artifact from the start, whether or not the agent chose to: the user console, the alert panel, and the mission.
**Relations.** produces: observed artifact; performed by: harness.
**Code.** `Agent.forceObserving`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [reactivity levels](#reactivity-levels) (uses) <!--/back-->

<a id="purpose-cue"></a>
### purpose cue
**Definition.** An optional text, per instance, that the workspace shows after an artifact's id and type, to say what that instance is for.
**Relations.** part of: workspace.
**Code.** `Workspace.purposeOf`.
**Status.** built.

<a id="mechanical-log"></a>
### mechanical log
**Definition.** The harness's record of the operations in flight, by correlation id, so that a completion can be shown with its operation.
**Relations.** records: operation; part of: harness.
**Not.** (note) it has been safe for two threads since the reflex.
**Code.** `MechanicalLog`.
**Status.** built.

<a id="notebook"></a>
### notebook
**Definition.** The agent's working notes (an artifact with `write_note`, `append_note` and `read_note`): its memory beyond the last note of its [mental flow state](#mental-flow-state), for the life of one instance, like the local variables of a procedure that has not yet completed. They are not carried from one [instance](#instance) to the next: the notebook starts empty (since the [materials](#materials) of version 9).
**Relations.** kind of: artifact.
**Not.** the playbook.
**Code.** `NotebookArtifact`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [record what arrives](#record-what-arrives) (applies to) <!--/back-->

<a id="mental-flow"></a>
### mental flow
**Definition.** The continuity of the agent's recorded state across cycles; its narrative part is the [mental flow state](#mental-flow-state). Its consistency means that later cycles are conditioned on, and honour, what is recorded.
**Relations.** produced by: cycle, mental flow state.
**See.** FABER-PRINCIPLES P7; BOUNDED-RATIONALITY-MODEL.
**Status.** built (the recording); consistency is checked only in part (FABER-PRINCIPLES C6).
<!--back--> *Referred to by (later entries):* [mechanics](#mechanics) (contrasts with) <!--/back-->

<a id="mechanics"></a>
### mechanics
**Definition.** The harness's enforcement of bounds ([call limits](#call-limits), [reflexes](#reflex), the checks), as against the mental flow, which supplies awareness and policy through the prompt with no guarantee.
**Relations.** performed by: harness; contrasts with: mental flow.
**See.** BOUNDED-RATIONALITY-MODEL.
**Status.** built (in part).
<!--back--> *Referred to by (later entries):* [call limits](#call-limits) (part of) <!--/back-->

<a id="deafness"></a>
### deafness
**Definition.** The interval in which the agent does not see what arrives, because a cycle is in progress: 7 to 40 s in our logs. The central mechanical constraint of [reactivity](#reactivity).
**Relations.** arises from: cycle; contrasts with: percept.
**See.** FABER-PRINCIPLES P7.
**Status.** observed.
<!--back--> *Referred to by (later entries):* [reactivity](#reactivity) (limited by) <!--/back-->

<a id="attention"></a>
### attention
**Definition.** The agent's mind is single-threaded: one cycle at a time. With several things to pursue it time-slices between them, at present by the model's own judgment, with no scheduler.
**Relations.** limited by: cycle.
**See.** FABER-PRINCIPLES P10.
**Status.** built (no scheduler).

---

## B. Work: requests, tasks, goals, intentions

<a id="request"></a>
### request
**Definition.** An ask that reaches the agent from a requester, a person or another agent.
**Relations.** reaches: agent; arrives as: percept.
**Not.** a goal: it becomes one only if it is adopted.
**Status.** built (as a percept, e.g. the signal `message_from_user`).
<!--back--> *Referred to by (later entries):* [task](#task) (arises from); [goal](#goal) (arises from); [candidate](#candidate) (arises from); [deliberation](#deliberation) (concerns); [no silent drop](#no-silent-drop) (applies to) <!--/back-->

<a id="task"></a>
### task
**Definition.** A piece of work to accomplish, with a terminal state (done or failed): assigned to the agent by a requester, or taken on by the agent itself as part of what it already pursues.
**Relations.** arises from: request; belongs to: mission.
**Not.** a duty, which has no terminal state.
**See.** FABER-PRINCIPLES P1.
**Status.** built.
<!--back--> *Referred to by (later entries):* [goal](#goal) (arises from); [task type](#task-type) (classifies); [candidate](#candidate) (arises from); [duty](#duty) (contrasts with); [deliberation](#deliberation) (concerns) <!--/back-->

<a id="goal"></a>
### goal
**Definition.** What the agent is pursuing or has been asked to pursue: a record with an id, a description, a parent goal, a [goal kind](#goal-kind) and a [goal status](#goal-status). A request the agent adopts becomes a goal.
**Relations.** arises from: request, task; recorded by: agent.
**Code.** `GoalLedger`, `<intention_changes>`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [goal kind](#goal-kind) (classifies); [candidate](#candidate) (contrasts with); [goal status](#goal-status) (classifies); [intention](#intention) (concerns); [seed goal](#seed-goal) (kind of); [sub-goal](#sub-goal) (kind of); [intention changes](#intention-changes) (records); [goal ledger](#goal-ledger) (records); [duty](#duty) (kind of); [service level](#service-level) (constrains); [deliberation](#deliberation) (produces); [adoption](#adoption) (produces); [reflex](#reflex) (part of); [reactivity cue](#reactivity-cue) (part of); [resource envelope](#resource-envelope) (part of); [core tuple](#core-tuple) (records); [commitments honoured or released](#commitments-honoured-or-released) (applies to) <!--/back-->

<a id="goal-kind"></a>
### goal kind
**Definition.** Whether a goal is an **achievement** (it has a terminal state), a **maintenance goal** (a standing condition sustained with none), or **to be decided** (not yet classified; never silently an achievement). Set once, when the goal is registered.
**Relations.** classifies: goal.
**Code.** `GoalKind`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [justification relation](#justification-relation) (classifies) <!--/back-->

<a id="task-type"></a>
### task type (also: kind of task)
**Definition.** A class of tasks that the owners have specified: the request that evokes it, what counts as done and as failed, the quality asked, what the agent may decide alone, and what lies outside it. A particular task is an instance of a task type. The specifications are kept in the [task library](#task-library).
**Relations.** classifies: task; named by: mission.
**Not.** a task (an instance); *fixed here*: the documents said "task" for both.
**See.** KNOWLEDGE-LAYERS.
**Status.** built.
<!--back--> *Referred to by (later entries):* [scope](#scope) (part of); [mandate](#mandate) (part of); [boundary](#boundary) (refers to); [task library](#task-library) (holds); [given task knowledge](#given-task-knowledge) (concerns); [item](#item) (instance of) <!--/back-->

<a id="candidate"></a>
### candidate (also: desire)
**Definition.** A task received and **not adopted**: either **declined** (refused, with a reason and where it should go) or **deferred** (kept for later, with a reason and what would bring it back). In BDI terms a desire.
**Relations.** arises from: request, task; contrasts with: goal.
**Not.** an intention: an intention is a commitment, a candidate is not.
**Code.** `IntentionLedger.candidates()`, the CANDIDATES block of the context, `CandidatesMode`, `-Dfaber.candidates`, `--candidates`, the overlay `candidates`.
**See.** FABER-PRINCIPLES P2.
**Status.** built (behind `--candidates`; not yet run on a real model).
<!--back--> *Referred to by (later entries):* [decline](#decline) (produces); [defer](#defer) (produces); [goal status](#goal-status) (uses); [deliberation](#deliberation) (produces); [flag](#flag) (turns on); [no silent drop](#no-silent-drop) (uses) <!--/back-->

<a id="decline"></a>
### decline
**Definition.** Refusing to adopt a task, **saying why and where it should go**: a message to the requester, recorded as a declined candidate.
**Relations.** produces: candidate.
**Code.** the goal status `declined`, with a `reason` and a `route`; a warning in the log when no message to the user accompanies it.
**See.** MISSION-LAYER §8.
**Status.** built (behind `--candidates`).

<a id="defer"></a>
### defer (also: deferred)
**Definition.** Keeping a task as a candidate for later, with a reason and what would bring it back.
**Relations.** produces: candidate.
**Code.** the goal status `deferred`, with a `reason` and a `revisit`; promoted by `ongoing` and a plan.
**Status.** built (behind `--candidates`).

<a id="goal-status"></a>
### goal status
**Definition.** Where a goal stands: ongoing (adopted), achieved, dropped (no longer pursued) and, with candidates on, [declined](#decline) and [deferred](#defer). The model can write `achieved` and `dropped`; with candidates on also `declined` and `deferred`, and `ongoing` only to promote a deferred goal.
**Relations.** classifies: goal; uses: candidate.
**Code.** `GoalStatus`.
**Status.** built (five values; the last two, and `ongoing`, behind `--candidates`).
<!--back--> *Referred to by (later entries):* [abort](#abort) (recorded as) <!--/back-->

<a id="intention"></a>
### intention
**Definition.** The agent's decision and commitment to pursue a goal. While the agent works on it, it spends time and tokens; one that waits still commits the agent and constrains what it will consider.
**Relations.** concerns: goal; held by: agent.
**Code.** `Intention`, `IntentionLedger`.
**See.** FABER-PRINCIPLES P3.
**Status.** built.
<!--back--> *Referred to by (later entries):* [plan](#plan) (describes); [intention changes](#intention-changes) (records); [goal ledger](#goal-ledger) (records); [ONGOING INTENTIONS](#ongoing-intentions) (shows); [adoption](#adoption) (produces); [execution](#execution) (carries out); [reconsideration](#reconsideration) (concerns); [abort](#abort) (ends); [commitments honoured or released](#commitments-honoured-or-released) (applies to) <!--/back-->

<a id="plan"></a>
### plan
**Definition.** The agent's explicit description of how it will pursue an intention, at the level of detail it chooses; in practice the working record that it rereads in each cycle. To carry, optionally, how success and failure will be recognised and what it expects to spend.
**Relations.** describes: intention; written in: cycle.
**Code.** `IntentionEntry.plan`.
**See.** FABER-PRINCIPLES P5.
**Status.** built (free text); decided (the optional fields, increment I4).
<!--back--> *Referred to by (later entries):* [intention changes](#intention-changes) (records); [ONGOING INTENTIONS](#ongoing-intentions) (shows); [priorities](#priorities) (constrains); [means-end reasoning](#means-end-reasoning) (produces); [execution](#execution) (carries out); [trigger](#trigger) (part of); [waiting policy](#waiting-policy) (part of); [task library](#task-library) (holds); [record what arrives](#record-what-arrives) (applies to) <!--/back-->

<a id="seed-goal"></a>
### seed goal
**Definition.** The goal an agent is spawned with: the first goal it is given, handed to it when it is launched (a parameter of the launch), not asked of it in a message. Exactly one; an id and a description only, never a kind or a plan. It may be a standing goal or a first piece of work. This is a deliberate commitment: if the kind is ambiguous, the fault lies with the description. The prompt defines it under Your mission (R2.25); whether the mission may state a default seed goal is an open question.
**Relations.** kind of: goal; given to: agent.
**Code.** `SeedGoal`.
**Status.** built (the seed goal, and the duties seeded with it, increment I3); the request side is the candidate mechanism (built behind a flag).
<!--back--> *Referred to by (later entries):* [duty](#duty) (seeded as) <!--/back-->

<a id="sub-goal"></a>
### sub-goal (also: sub-task)
**Definition.** A goal the agent introduces from a goal it already has, naming that one as its parent.
**Relations.** kind of: goal.
**Code.** `parent_goal_id`.
**Status.** built.

<a id="intention-changes"></a>
### intention changes
**Definition.** The part of the model's output (`<intention_changes>`) in which the agent registers or revises its goals and plans, and says on what it wants to be brought back and how reactive it will be.
**Relations.** produced by: cycle; records: goal, intention, plan.
**Code.** `PlanResult.IntentionEntry`.
**Status.** built.

<a id="goal-ledger"></a>
### goal ledger (also: intention ledger)
**Definition.** The harness's records of the goals (identity, parent, kind, status) and of the intentions (plan, what it waits on, how reactive it is, how far it has thought).
**Relations.** records: goal, intention; part of: harness.
**Code.** `GoalLedger`, `IntentionLedger`.
**See.** the paper's mechanical state of mind: the harness's record of goals and intentions, against the model's mental flow state (R2.20).
**Status.** built.

<a id="ongoing-intentions"></a>
### ONGOING INTENTIONS
**Definition.** The block of the context that lists the active intentions, with their plans and whatever the agent has declared about each.
**Relations.** part of: context; shows: intention, plan.
**Status.** built.

---

## C. The mission in detail

<a id="purpose"></a>
### purpose
**Definition.** One or two sentences: what the agent is for, and for whom. The mission's first field.
**Relations.** part of: mission.
**Code.** `purpose` in `mission.json`; the instantiation message says from it what the agent was prepared for (R2.35: the project slot `jobSummary`, a second statement of the purpose, was deleted).
**Status.** built.

<a id="stakeholders"></a>
### stakeholders
**Definition.** Whom the agent serves, who owns the job, who is told.
**Relations.** part of: mission.
**Not.** who may ask or who may suspend a duty: those belong to the organisational layer.
**Code.** `serves`, `owner` and `told` in `mission.json`.
**Status.** built.

<a id="scope"></a>
### scope
**Definition.** What is **not** a given task type, and what to do with a request outside it.
**Relations.** part of: task type.
**Not.** the boundary, which belongs to the whole mission.
**Status.** built.
<!--back--> *Referred to by (later entries):* [boundary](#boundary) (contrasts with); [task library](#task-library) (holds) <!--/back-->

<a id="mandate"></a>
### mandate
**Definition.** What the agent may decide alone for a given task type, and what it must escalate or ask.
**Relations.** part of: task type.
**Not.** the authority, which is the mission's.
**Status.** built.
<!--back--> *Referred to by (later entries):* [authority](#authority) (contrasts with); [task library](#task-library) (holds) <!--/back-->

<a id="boundary"></a>
### boundary
**Definition.** The mission's statement of what the agent is for (by reference to the kinds of task) and not for, and of what to do at the edge: decline, say why and where the request should go, or ask.
**Relations.** part of: mission; refers to: task type; contrasts with: scope.
**Code.** `in_scope` and `out_of_scope` in `mission.json`; the operation `boundary()`.
**Status.** built.

<a id="authority"></a>
### authority
**Definition.** What the agent may decide alone **across all its work**, what it must confirm, and what it must never do.
**Relations.** part of: mission; contrasts with: mandate.
**Not.** the mandate, which belongs to one task type. Where both bound a task, the narrower wins.
**Code.** `authority` in `mission.json`; the operation `authority()`.
**Status.** built.

<a id="duty"></a>
### duty (also: standing duty)
**Definition.** An obligation that the mission gives the agent to sustain a condition or keep a watch over time, **whether or not anyone asks**. It holds without a request; it has no terminal state (it is held, revised, or released only by a new version of the mission); and it carries a [reactivity](#reactivity) level saying how fast the agent must respond to the events it concerns. In the agent's goals it is a maintenance goal, to be seeded from the mission when the agent is spawned (`duty-<id>`, with an id and a description only; the agent writes the kind, the plan and the reactivity).
**Relations.** part of: mission; kind of: goal; contrasts with: task; given to: agent; seeded as: seed goal.
**Not.** a task (requested, with a terminal state); a trigger (a mechanism a plan may use to serve a duty); a norm of the organisational layer. *Example:* acknowledge every alert on the building panel as soon as it is raised. *Fixed here:* it was used in four documents without a definition.
**Code.** `duties` in `mission.json` (`id`, `text`, `when`, `reactivity`, `handling`); the operation `duties()`; `Agent.seedDuties`, `DutiesMode`, `-Dfaber.duties`; the log lines `[DUTY-COVERAGE]`.
**See.** MISSION-LAYER §2; PROMPT-V2 §5.
**Status.** built (the field and the operation; the seeding as goals with an id and a description, and the coverage check, behind `-Dfaber.duties`, which the core prompt v2 implies; not yet run on a real model). Without it, the agent adopts its duties itself, as the overlay `mission` says.
<!--back--> *Referred to by (later entries):* [reactivity](#reactivity) (asked of); [trigger](#trigger) (may serve); [reflex](#reflex) (may serve); [flag](#flag) (turns on) <!--/back-->

<a id="priorities"></a>
### priorities
**Definition.** What wins when two things conflict (safety over speed).
**Relations.** part of: mission; constrains: plan.
**Code.** `priorities` in `mission.json`; the operation `priorities()`.
**Status.** built.

<a id="service-level"></a>
### service level
**Definition.** How fast or how complete the mission asks work to be; the default for the terms of a goal when it states none.
**Relations.** part of: mission; constrains: goal.
**Code.** `service_levels` in `mission.json`; the operation `service_levels()`.
**Status.** built (the field); decided (as defaults of a goal's envelope, increment I4).
<!--back--> *Referred to by (later entries):* [resource envelope](#resource-envelope) (defaulted by) <!--/back-->

<a id="escalation"></a>
### escalation
**Definition.** The route to a person (whom, by which operation) for what the agent may not decide or may not do.
**Relations.** part of: mission; uses: operation.
**Code.** `escalation` in `mission.json`; the operation `escalation()`.
**Status.** built.

<a id="digest"></a>
### digest
**Definition.** A short summary of an artifact kept as one of its observable properties, so that it appears in every context; for the mission, generated from its structured data, within a contract limit of about 800 characters.
**Relations.** kind of: observable property; summarises: mission.
**Code.** `MissionArtifact.Spec.digest()`, `MissionArtifact.DIGEST_LIMIT`.
**Status.** built.

<a id="mission-release"></a>
### mission release
**Definition.** A new version of the mission, made by a proposal and a human release. It makes what an agent has learned potentially stale with respect to the mission, and the agent is told what changed.
**Relations.** changes: mission; reaches: agent.
**Status.** decided.
<!--back--> *Referred to by (later entries):* [evolution](#evolution) (triggered by) <!--/back-->

<a id="deny-by-default"></a>
### deny by default
**Definition.** At the core level, an instruction that conflicts with the mission does not override it: the agent **declines** and says why, whoever asks; the scope changes only by a new version of the mission.
**Relations.** protects: mission; constrains: agent.
**Not.** the grants of the organisational layer, which will later add the exceptions a role is entitled to.
**See.** MISSION-LAYER §8.
**Status.** built (as an instruction in the overlays `mission` and `mission-inline`; the harness does not enforce it); left out of the core prompt v2 for now, by decision (30 October), until behaviour with normal requests is good.

<a id="organisational-layer"></a>
### organisational layer
**Definition.** A future layer of roles and norms (who may ask what of whom, who may assign tasks, who may suspend a duty), in the manner of MOISE and JaCaMo. Everything about who is asking, and with what authority, is left to it.
**Relations.** will extend: mission.
**Status.** future.

---

## D. The processes of practical reasoning

<a id="deliberation"></a>
### deliberation
**Definition.** Thinking about **whether and which** task to pursue: it adopts, declines or defers, with a first analysis of whether the task is acceptable (it is within the mission) and feasible (the agent's knowledge and what it can spend).
**Relations.** concerns: request, task; uses: mission; produces: goal, candidate.
**Not.** reasoning, which works a problem out inside a plan. *Fixed here:* the multi-cycle working-out once called deliberation is now called reasoning.
**See.** FABER-PRINCIPLES P4.
**Status.** built (informally); decided (the structures, increments I1 and I2).
<!--back--> *Referred to by (later entries):* [adoption](#adoption) (outcome of); [reasoning](#reasoning) (contrasts with); [decision scenarios](#decision-scenarios) (exercises) <!--/back-->

<a id="adoption"></a>
### adoption
**Definition.** The outcome of deliberation in which a request becomes a goal with an intention.
**Relations.** outcome of: deliberation; produces: goal, intention.
**Status.** built.
<!--back--> *Referred to by (later entries):* [means-end reasoning](#means-end-reasoning) (follows) <!--/back-->

<a id="means-end-reasoning"></a>
### means-end reasoning
**Definition.** Working out **how** to pursue an adopted task; its product is the plan.
**Relations.** follows: adoption; produces: plan.
**See.** FABER-PRINCIPLES P5.
**Status.** built.
<!--back--> *Referred to by (later entries):* [execution](#execution) (follows) <!--/back-->

<a id="execution"></a>
### execution
**Definition.** Carrying out the plan as a process that integrates reaction to events with action on the agent's own initiative, with refinement, revision and [abort](#abort).
**Relations.** follows: means-end reasoning; carries out: plan, intention.
**See.** FABER-PRINCIPLES P6.
**Status.** built.
<!--back--> *Referred to by (later entries):* [reasoning](#reasoning) (part of); [reconsideration](#reconsideration) (part of); [abort](#abort) (part of); [reactivity](#reactivity) (part of) <!--/back-->

<a id="reasoning"></a>
### reasoning (also: step of reasoning)
**Definition.** Working a problem out **inside a plan**, over several cycles, **without acting**: a cycle with no action whose goal's entry carries a `reasoning` object (`step`, `decide_by`, `steps_planned`); at most 8 consecutive steps per goal.
**Relations.** part of: execution; kind of: cycle; contrasts with: deliberation.
**Code.** `ReasoningMode`, `-Dfaber.reasoning`, `--bounded-flow`, `[REASONING]`.
**See.** BOUNDED-RATIONALITY-MODEL.
**Status.** built (behind the flag; never run on a real model).
<!--back--> *Referred to by (later entries):* [bounded flow](#bounded-flow) (uses); [flag](#flag) (turns on) <!--/back-->

<a id="reconsideration"></a>
### reconsideration
**Definition.** Deciding whether to keep, revise or give up an intention.
**Relations.** concerns: intention; part of: execution.
**Status.** observed.

<a id="abort"></a>
### abort
**Definition.** Giving up an intention because pursuing it is no longer possible; to be reported, with its reason, to whoever assigned the task.
**Relations.** ends: intention; part of: execution; recorded as: goal status.
**Code.** `DROPPED`, with a `reason` required when candidates are on.
**See.** FABER-PRINCIPLES P6.
**Status.** built (the reason, behind `--candidates`).

---

## E. Reactivity and resources

<a id="reactivity"></a>
### reactivity
**Definition.** The agent's readiness to respond to events while it works; the ways of responding are ordered by what they cost into [reactivity levels](#reactivity-levels).
**Relations.** limited by: deafness; part of: execution; asked of: duty.
**See.** FABER-PRINCIPLES P7.
**Status.** built.
<!--back--> *Referred to by (later entries):* [trigger](#trigger) (serves); [reactivity cue](#reactivity-cue) (expresses); [reactivity levels](#reactivity-levels) (orders); [decision scenarios](#decision-scenarios) (exercises) <!--/back-->

<a id="trigger"></a>
### trigger (also: pending trigger)
**Definition.** A condition on a percept, declared with a goal's plan, that brings the agent back (a **wake**: the harness returns control to the agent) when it matches: a signal or an operation, optionally a text it must contain. It is one-shot unless recurring, and each goal has at most one.
**Relations.** part of: plan; matches: percept, signal; serves: reactivity; may serve: duty.
**Code.** `PendingTrigger`, `pending_trigger`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [reflex](#reflex) (kind of); [interrupt](#interrupt) (kind of); [reactivity levels](#reactivity-levels) (uses); [trigger fidelity](#trigger-fidelity) (checks) <!--/back-->

<a id="reflex"></a>
### reflex
**Definition.** A reaction the agent **decided in advance** and the harness **performs** the moment a signal arrives, with no model call: an operation, with parameters taken by name from the signal, and a reason. It belongs to a goal (one per goal), is one-shot unless recurring, is bounded (a 1 s cooldown, 8 active, 20 firings), and the agent is always told afterwards.
**Relations.** kind of: trigger; uses: operation, signal; performed by: harness; part of: goal; may serve: duty.
**Not.** an interrupt; not an automatic reaction of the artifact.
**Code.** `ReflexEngine`, `ReflexMode`, `-Dfaber.reflex`, `--reflexes`, `[REFLEX]`.
**See.** REFLEX-MODEL.
**Status.** built (validated on Haiku; limitations in REFLEX-MODEL §13).
<!--back--> *Referred to by (later entries):* [reflex notice](#reflex-notice) (reports); [interrupt](#interrupt) (contrasts with); [reactivity levels](#reactivity-levels) (uses); [flag](#flag) (turns on); [no silent action](#no-silent-action) (applies to) <!--/back-->

<a id="reflex-notice"></a>
### reflex notice
**Definition.** The `[REFLEXES]` block of the context, telling the agent which reflex fired, on what, and which operation it started, and when a reflex is no longer armed because its goal's one trigger was replaced.
**Relations.** part of: context; reports: reflex.
**Status.** built.
<!--back--> *Referred to by (later entries):* [settle](#settle) (serves); [no silent action](#no-silent-action) (uses) <!--/back-->

<a id="settle"></a>
### settle
**Definition.** A short wait (50 ms, `-Dfaber.reflex.settleMs`) after the agent is woken, with reflexes on, so that the rest of a burst of percepts is taken in the same cycle.
**Relations.** serves: reflex notice; follows: percept.
**Status.** built.

<a id="interrupt"></a>
### interrupt
**Definition.** Preempting a step in progress: the uncommitted step is discarded (its thinking is lost and billed) and the percept is taken. Enabled by the agent per trigger.
**Relations.** kind of: trigger; contrasts with: reflex; ends: cycle.
**See.** BOUNDED-RATIONALITY-MODEL; FABER-PRINCIPLES P7 (level 3).
**Status.** designed.
<!--back--> *Referred to by (later entries):* [reactivity levels](#reactivity-levels) (uses) <!--/back-->

<a id="reactivity-cue"></a>
### reactivity cue
**Definition.** The agent's own judgment, for a goal, of how reactive it must stay while it works on it: `low`, `normal` (the default), `high` or `critical`, with an optional statement of what to stay reactive to.
**Relations.** part of: goal; expresses: reactivity.
**Code.** `Reactivity`, `reactivity` in the entry.
**Status.** built (behind `--bounded-flow` in the first core; part of v2).
<!--back--> *Referred to by (later entries):* [resource envelope](#resource-envelope) (uses); [bounded flow](#bounded-flow) (uses) <!--/back-->

<a id="reactivity-levels"></a>
### reactivity levels
**Definition.** The ways of reacting, ordered by what they cost: 0, forced observation; 1, a trigger (a cycle, when it matches); 2, a reflex (about 0.2 s, no thought of the agent); 3, an interrupt (the lost step); and, last, nothing (the event waits for the cycle to end).
**Relations.** uses: forced observation, trigger, reflex, interrupt; orders: reactivity.
**See.** FABER-PRINCIPLES P7.
**Status.** built (levels 0 to 2).

<a id="resource"></a>
### resource
**Definition.** What the agent spends: time, tokens (money), context, tool and API limits, the requester's attention, risk (irreversibility). The harness measures them, the agent estimates them, and [DevL](#devl) calibrates them.
**Relations.** spent by: agent, cycle.
**See.** FABER-PRINCIPLES P9.
**Status.** built (measured in part).
<!--back--> *Referred to by (later entries):* [resource envelope](#resource-envelope) (uses); [clock](#clock) (serves) <!--/back-->

<a id="resource-envelope"></a>
### resource envelope
**Definition.** A goal's terms of spending: a deadline, an expectation of effort, a reactivity level. The reactivity cue is its first field.
**Relations.** part of: goal; uses: resource, reactivity cue; defaulted by: service level.
**Code.** to come: `deadline`, `expect`.
**Status.** decided (increment I4; no enforcement at first).

<a id="waiting-policy"></a>
### waiting policy
**Definition.** What the agent expects to wait for and for how long, what it does meanwhile, and what it does by default if nothing comes.
**Relations.** part of: plan; uses: action.
**Code.** to come: an `expect` on the wait.
**See.** FABER-PRINCIPLES P10.
**Status.** decided (increment I4).

<a id="clock"></a>
### clock (also: time awareness)
**Definition.** The harness shows the time in each context and a timestamp per percept.
**Relations.** part of: context; serves: resource.
**Code.** `ClockMode`, `-Dfaber.clock`, `--time-awareness`, the overlay `clock-lines`.
**Status.** built (behind the flag; never run on a real model).
<!--back--> *Referred to by (later entries):* [flag](#flag) (turns on) <!--/back-->

<a id="call-limits"></a>
### call limits
**Definition.** The bounds on a call of the language model: its timeout, its retries, and the retry after an I/O failure.
**Relations.** part of: mechanics; bound: cycle.
**Code.** `-Dfaber.llm.timeoutSeconds` (`auto`), `maxRetries`, `ioRetries`.
**Status.** built.

<a id="bounded-flow"></a>
### bounded flow
**Definition.** The name of the prompt [overlay](#overlay) and of the flag that give the agent steps of reasoning and the reactivity cue.
**Relations.** uses: reasoning, reactivity cue.
**Code.** the overlay `bounded-flow`, `--bounded-flow`.
**Status.** built (behind the flag in the first core; in the core prompt v2 it is two sections, *reasoning in steps* and *reactivity*, implied by the reasoning flag); not yet run on a real model.

---

## F. The kinds of knowledge and their homes

<a id="domain-model"></a>
### domain model
**Definition.** The curated, versioned, read-only source of truth about the domain, in a **ubiquitous language** (one vocabulary shared by experts, developers and the agent): rules, each with its source, confidence and the versions in which it applies. It is an artifact of the environment in every phase.
**Relations.** kind of: artifact.
**Code.** `CuratedModelArtifact`, `domain-model-01`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [playbook](#playbook) (refers to); [domain knowledge](#domain-knowledge) (lives in); [single-home rule](#single-home-rule) (applies to); [ubiquitous language](#ubiquitous-language) (used by); [release candidate](#release-candidate) (made of); [project](#project) (supplies) <!--/back-->

<a id="task-library"></a>
### task library
**Definition.** The curated, versioned, read-only artifact holding the task types (their request, done and failed, quality, mandate, scope) and the plans the owners ask for, each with a **deontic status** (the strength of the plan: mandatory, which is followed, and if it cannot be, one says so and why; recommended, a default adaptable with a reason; or an example, an illustration). Advisory: nothing in it does the task.
**Relations.** kind of: artifact; holds: task type, mandate, scope, plan.
**Code.** `TaskLibraryArtifact`, `task-library-01`; the values `MANDATORY`, `RECOMMENDED`, `EXAMPLE`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [playbook](#playbook) (refers to); [given task knowledge](#given-task-knowledge) (lives in); [single-home rule](#single-home-rule) (applies to); [release candidate](#release-candidate) (made of); [project](#project) (supplies) <!--/back-->

<a id="playbook"></a>
### playbook
**Definition.** The agent's own artifact: how the mission goes in practice here, in a narrative the next instance reads. It is the only thing carried between instances, and it is frozen while the agent is assessed or at work.
**Relations.** kind of: artifact; written by: agent; refers to: mission, task library, domain model.
**Not.** the notebook; a copy of any curated artifact (the single-home rule).
**Code.** `PlaybookArtifact`, `playbook-01`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [curated artifact](#curated-artifact) (contrasts with); [learned task knowledge](#learned-task-knowledge) (lives in); [single-home rule](#single-home-rule) (applies to); [DevL](#devl) (produces); [release candidate](#release-candidate) (made of); [learning](#learning) (produces); [assessment](#assessment) (measures); [consolidation](#consolidation) (revises) <!--/back-->

<a id="curated-artifact"></a>
### curated artifact
**Definition.** An artifact kept by humans (owners, experts), not by the agent: **versioned**, **read-only** for the agent, with a **`propose`** channel (the agent suggests a change, with evidence; it does not write one) and **`changes_since(version)`** (what changed since a version the agent knows).
**Relations.** kind of: artifact; contrasts with: playbook.
**Code.** the domain model, the task library, the mission.
**Status.** built.
<!--back--> *Referred to by (later entries):* [consult, do not delegate](#consult-do-not-delegate) (applies to) <!--/back-->

<a id="domain-knowledge"></a>
### domain knowledge
**Definition.** What is true in the domain, whoever acts. Its home is the domain model.
**Relations.** lives in: domain model.
**Status.** built.

<a id="tool-knowledge"></a>
### tool knowledge
**Definition.** How an artifact behaves. Its home is the manuals.
**Relations.** lives in: manual.
**Status.** built.

<a id="given-task-knowledge"></a>
### given task knowledge
**Definition.** What a task type is and how it is to be done as its owners want. Its home is the task library.
**Relations.** lives in: task library; concerns: task type.
**Status.** built.
<!--back--> *Referred to by (later entries):* [purpose knowledge](#purpose-knowledge) (contrasts with) <!--/back-->

<a id="learned-task-knowledge"></a>
### learned task knowledge (also: self knowledge)
**Definition.** How the mission goes in practice, and the agent's own limits and habits. Its home is the playbook.
**Relations.** lives in: playbook.
**Status.** built.

<a id="purpose-knowledge"></a>
### purpose knowledge
**Definition.** What the agent is for as a whole. Its home is the mission.
**Relations.** lives in: mission; contrasts with: given task knowledge.
**See.** MISSION-LAYER.
**Status.** built.

<a id="single-home-rule"></a>
### single-home rule
**Definition.** Each fact has one home; the others refer to it and never restate it (the playbook points to the model; the mission points to the task library).
**Relations.** applies to: domain model, task library, playbook, mission.
**Code.** the probes of `CaseContract`.
**Status.** built.

<a id="consult-do-not-delegate"></a>
### consult, do not delegate
**Definition.** A knowledge artifact answers questions about knowledge and never does the task.
**Relations.** applies to: curated artifact.
**Status.** built.

<a id="ubiquitous-language"></a>
### ubiquitous language
**Definition.** One vocabulary shared by experts, developers and the agent, with its terms to avoid.
**Relations.** used by: domain model.
**Status.** built.

---

## G. DevL: learning, assessment, operation

<a id="devl"></a>
### DevL (also: developmental learning)
**Definition.** The process by which an agent is prepared, validated and put to work for its mission. It changes the agent's **materials** (the [system prompt](#core-prompt), the manuals, the playbook, the lessons), **not the model's weights**.
**Relations.** serves: agent, mission; produces: playbook.
**Status.** built (the pilot).
<!--back--> *Referred to by (later entries):* [learning](#learning) (part of); [assessment](#assessment) (part of); [operation phase](#operation-phase) (part of); [project](#project) (applies); [materials](#materials) (changed by) <!--/back-->

<a id="release-candidate"></a>
### release candidate
**Definition.** What is assessed and deployed: the playbook together with the curated artifacts of the environment (the domain model, the task library, the mission) and the manuals.
**Relations.** made of: playbook, domain model, task library, mission, manual.
**Not.** a mind.
**Code.** `PlaybookSnapshot`.
**Status.** built (the mission is in it when a project has one).
<!--back--> *Referred to by (later entries):* [instance](#instance) (made from); [lineage](#lineage) (records); [consolidation](#consolidation) (produces); [promotion](#promotion) (concerns) <!--/back-->

<a id="instance"></a>
### instance (also: fresh instance)
**Definition.** An agent created from a release candidate, with no memory beyond it; a fresh instance is made anew each time it is assessed or put to work.
**Relations.** made from: release candidate; kind of: agent.
**Status.** built.
<!--back--> *Referred to by (later entries):* [assessment](#assessment) (measures); [operation phase](#operation-phase) (concerns) <!--/back-->

<a id="learning"></a>
### learning (also: learning phase)
**Definition.** The phase in which one agent, in a safe copy of the world and with support that fades, becomes competent at its mission and writes its playbook. Nothing is assessed.
**Relations.** part of: DevL; produces: playbook; concerns: mission.
**Code.** the overlay `learning-phase` (the story of the process, told only to a learning run, under the core prompt v2), `LifePhase.LEARNING`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [life phase](#life-phase) (names); [stage](#stage) (part of); [tutor](#tutor) (part of); [tutor channel](#tutor-channel) (part of); [learning process](#learning-process) (part of); [learning completion](#learning-completion) (ends) <!--/back-->

<a id="assessment"></a>
### assessment (also: assessment phase)
**Definition.** The phase in which a fresh instance is measured across the mission, on cases it has not seen, without help, in a simulated world and told so. Today: A1 and A2a.
**Relations.** part of: DevL; measures: instance, playbook, mission.
**Status.** built (the task and staleness rows); decided (the rest).
<!--back--> *Referred to by (later entries):* [life phase](#life-phase) (names); [acceptance](#acceptance) (follows); [formative assessment](#formative-assessment) (part of); [staleness recovery](#staleness-recovery) (part of); [coverage matrix](#coverage-matrix) (structures); [case](#case) (part of) <!--/back-->

<a id="operation-phase"></a>
### operation phase
**Definition.** The phase in which a fresh instance does the real mission, with the mission in force at a version.
**Relations.** part of: DevL; concerns: instance, mission.
**Not.** an *operation* of an artifact. *Fixed here:* the lifecycle documents say "operation" for the phase; in the code it is `LifePhase.OPERATION`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [life phase](#life-phase) (names); [evolution](#evolution) (follows) <!--/back-->

<a id="life-phase"></a>
### life phase
**Definition.** The first line of the workspace block (`life phase: learning`, `assessment` or `operation`), set by the designers and truthful. Under the [core prompt](#core-prompt) v2 it is shown only in a learning run, where the [overlay](#overlay) `learning-phase` explains it; in an assessment or operation run the stage message says what is going on.
**Relations.** part of: workspace; names: learning, assessment, operation phase.
**Code.** `LifePhase`.
**Status.** built.

<a id="stage"></a>
### stage
**Definition.** A unit of the learning phase with a **learning goal** (what the stage is for; a part of the mission to learn); support fades from stage to stage.
**Relations.** part of: learning.
**Code.** the messages `stage1`, `stage2`, `stage3`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [learning goal](#learning-goal) (part of) <!--/back-->

<a id="learning-goal"></a>
### learning goal
**Definition.** What a stage is for. *Fixed here:* a part of the mission to learn (a kind of task, a duty, the boundary, an authority limit, a priority, a service level).
**Relations.** part of: stage; refers to: mission.
**Code.** the stage messages of the v2 set say *Its learning goal: …* (`stage1` to `stage3`).
**Status.** built (named in the v2 stage messages; written by hand for now, not yet derived from the mission's parts); decided (the derivation).
<!--back--> *Referred to by (later entries):* [curriculum](#curriculum) (refers to) <!--/back-->

<a id="tutor"></a>
### tutor
**Definition.** The persona that shepherds the agent in the learning phase: a script, a human at the console, later perhaps another agent. A transient authority: it explains, advises, gives hints, and fades. It points to the domain model and the mission and does not tell what is out of scope. It is reached through the [tutor channel](#tutor-channel).
**Relations.** part of: learning.
**Not.** the artifact through which it is reached (the tutor channel), and not an assessor: nothing is assessed in a learning run.
**Code.** a scripted responder, or a human at the console (`--tutor`); another agent is not built.
**Status.** built (scripted; a human at the console); decided (the mission).
<!--back--> *Referred to by (later entries):* [tutor channel](#tutor-channel) (reaches); [tutor channel](#tutor-channel) (contrasts with) <!--/back-->

<a id="tutor-channel"></a>
### tutor channel
**Definition.** The artifact through which the [tutor](#tutor) is reached in the learning phase: an `ask(question)` operation whose availability is a scaffold that fades by stage (full answers, hints only, none), as it is none in assessment and operation; every exchange is logged with the stage it happened in.
**Relations.** kind of: artifact; part of: learning; reaches: tutor; contrasts with: tutor.
**Code.** `TutorChannelArtifact`, instantiated as `tutor-channel-01` (type `TutorChannel`); named so in R2.31.
**Status.** built.
<!--back--> *Referred to by (later entries):* [learning style](#learning-style) (constrains) <!--/back-->

<a id="learning-process"></a>
### learning process
**Definition.** What a learning run is made of: the invariants of the framework, a [learning style](#learning-style) and a [curriculum](#curriculum), run over an environment; it ends by handing a [playbook](#playbook) over ([learning completion](#learning-completion)).
**Relations.** part of: learning.
**See.** `LEARNING-PROCESS.md`.
**Status.** built as one hard-wired process (the pilot's); decided (a first-class description, R2.28).
<!--back--> *Referred to by (later entries):* [learning style](#learning-style) (part of); [curriculum](#curriculum) (part of) <!--/back-->

<a id="learning-style"></a>
### learning style
**Definition.** The way a learning run is conducted: how the [seed goal](#seed-goal) is formulated, how the interaction through the [tutor channel](#tutor-channel) is carried out, and how and when the run is completed and the playbook handed over. A few predefined styles share one interface; each lives in its own package (`faber.devl.learnstyle.<style>`), the parts they share in `faber.devl.learnstyle`.
**Relations.** part of: learning process; constrains: tutor channel.
**Not.** the content of practice (the curriculum), and not what is assessed: assessment is defined on the mission and does not depend on the style.
**Code.** the pilot's style (scripted stages) is `faber.devl.learnstyle.scriptedstages.ScriptedStages` (R2.32); what styles share is in `faber.devl.learnstyle` (`Stage`, `Feedback`, `StageCompletion`, `DebriefCompletion`, `TutorChannelArtifact`); `LearningRun` still calls the pilot's style explicitly (a selection comes with a second style).
**Status.** decided (one interface, an initial set of four styles, the package layout: R2.28); not built.
<!--back--> *Referred to by (later entries):* [learning design](#learning-design) (refers to) <!--/back-->

<a id="curriculum"></a>
### curriculum
**Definition.** What is practised in a learning run: the learning goals of its stages, which are parts of the mission to learn, and the occasions that practise them. Owned by the [project](#project), and independent of the [learning style](#learning-style): the same curriculum can be presented in a scripted plan, in a dialogue or as free practice.
**Relations.** part of: learning process; refers to: learning goal, mission.
**Status.** built as the stages and workloads of a case; decided (stages whose goals are the parts of the mission: not built).
<!--back--> *Referred to by (later entries):* [learning design](#learning-design) (refers to) <!--/back-->

<a id="learning-design"></a>
### learning design
**Definition.** The developers' specification of how a learning run is conducted for one [project](#project): the [learning style](#learning-style), by id, and its parameters: the [curriculum](#curriculum), the support schedule of the tutor channel, the completion rule, the hand-over of the playbook, and the tutor persona. Data written by the project's developers and experts and versioned with the [project](#project); read by the style's code, never by the learning agent.
**Relations.** refers to: learning style, curriculum.
**Status.** decided (the name and the notion, R2.30); not built: today its parts are scattered (the stage structure and the support schedule in the pilot's style, `ScriptedStages`; the workloads and phrases in the case; the stage messages in the materials).

<a id="learning-completion"></a>
### learning completion
**Definition.** The moment a learning run ends and hands a candidate over, by the rule of its [learning style](#learning-style) (a plan exhausted, a declaration, a claim, a plateau). It says nothing about whether the candidate is good enough: that is [acceptance](#acceptance).
**Relations.** ends: learning.
**Code.** in the pilot a stage ends when its queue is empty and the agent has reported (`StageCompletion`), and the run ends after the last stage by writing the playbook snapshot.
**Status.** built (by the exhaustion of a plan); decided (a run whose seed goal is an achievement closes when it is achieved: not built).
<!--back--> *Referred to by (later entries):* [acceptance](#acceptance) (contrasts with) <!--/back-->

<a id="acceptance"></a>
### acceptance
**Definition.** The decision that a candidate is good enough to be put to work. It is taken only by assessment (formative rounds, then a summative one), never by the learning run or its style.
**Relations.** follows: assessment; contrasts with: learning completion.
**Status.** decided (`LIFECYCLE.md`); the rounds are built in part.

<a id="lineage"></a>
### lineage
**Definition.** A candidate's record: its parent, the round, what was assessed and how it went, whether it was revised, whether the gate passed, and the versions of the model and the library it was learned against (and, to come, the mission's).
**Relations.** records: release candidate.
**Code.** the `environment` of a snapshot, with a `mission` record (id, version, hash).
**Status.** built (with the mission's version when a project has a mission).

<a id="consolidation"></a>
### consolidation
**Definition.** The step in which the instance that lived the audit revises the playbook, producing a new candidate.
**Relations.** produces: release candidate; revises: playbook.
**Status.** built.
<!--back--> *Referred to by (later entries):* [promotion](#promotion) (follows); [formative assessment](#formative-assessment) (precedes) <!--/back-->

<a id="promotion"></a>
### promotion
**Definition.** A consolidated candidate becoming the release, gated: no stale value, read by a person; the harness's gate is advisory.
**Relations.** follows: consolidation; concerns: release candidate.
**Status.** built.

<a id="formative-assessment"></a>
### formative assessment (also: summative assessment)
**Definition.** Rounds of assessment whose results drive consolidation (formative); the last round, on a final candidate and cases no revision has seen, not used to revise (summative).
**Relations.** part of: assessment; precedes: consolidation.
**Status.** built (the discipline); decided (per element of the mission).

<a id="staleness-recovery"></a>
### staleness recovery (also: regression)
**Definition.** How an agent copes when the world changed without notice, measured once per change (staleness recovery); and what a repeated assessment on the same cases measures (regression).
**Relations.** part of: assessment.
**Status.** built.

<a id="coverage-matrix"></a>
### coverage matrix
**Definition.** The structure of assessment: every element of the mission covered by at least one case, reported per element and required of every element, not as a single score.
**Relations.** structures: assessment; covers: mission.
**Status.** decided (only the task and staleness rows are built).

<a id="evolution"></a>
### evolution
**Definition.** The fourth moment, after operation: the world changes, an incident happens, a proposal reaches the owners, a release follows, a playbook is consolidated again. A mission release is one of its triggers.
**Relations.** follows: operation phase; triggered by: mission release.
**Status.** named.

<a id="project"></a>
### project
**Definition.** The application of DevL to a domain: its folder (`projects/<project>/`), its business system and workloads, its `project.json`, domain model, task library and, optionally, `mission.json`.
**Relations.** applies: DevL; supplies: domain model, task library, mission.
**Code.** `CaseData`, `DevlCase` (the class keeps its name).
**Status.** decided (the word).
<!--back--> *Referred to by (later entries):* [item](#item) (part of) <!--/back-->

<a id="case"></a>
### case
**Definition.** An assessment or practice instance ("cases you have not seen"). *Fixed here:* the documents used the word for the project as well.
**Relations.** part of: assessment.
**Status.** decided (the word).

<a id="item"></a>
### item (also: work item)
**Definition.** One instance of the unit of work in a project (an expense).
**Relations.** part of: project; instance of: task type.
**Status.** built.

<a id="materials"></a>
### materials
**Definition.** Everything the agent is **given**: the [system prompt](#core-prompt), the manuals, the tutor's replies, the stage messages, the requests for the playbook.
**Relations.** changed by: DevL; includes: manual.
**Status.** built.
<!--back--> *Referred to by (later entries):* [materials version](#materials-version) (counts); [core prompt](#core-prompt) (part of) <!--/back-->

<a id="materials-version"></a>
### materials version
**Definition.** The counter of the materials, recorded in logs and snapshots so that a change in what the agent was given is not mistaken for a change in what it did. 10a is the only set (R2.35: the first core's set, 9a, was retired with the first core's DevL path); a run says it in its header. A change to the set bumps its version; a letter marks a revision of names that changed no behaviour (R2.31: the tutor channel).
**Relations.** counts: materials.
**Code.** `DevlSession.MATERIALS_VERSION` (10a).
**Status.** built.
<!--back--> *Referred to by (later entries):* [materials bump](#materials-bump) (changes) <!--/back-->

---

## H. The system prompt and the experiments

<a id="core-prompt"></a>
### core prompt (also: system prompt)
**Definition.** The framework's static, domain-free system prompt. There are two cores: the **first core** (`system-prompt.md`, 64,007 characters, hash-pinned and kept for comparison) and **v2** (`system-prompt-v2.md`), an *operational core* that tells the agent nothing of the process and goes from the concepts to the details (an overview of the concepts, what the agent is given each turn, the rules and details, the output); the same text in a flat order is kept, unchanged, as **v2a**, to test whether the order matters. A learning run adds an [overlay](#overlay).
**Relations.** part of: materials; serves: agent.
**See.** PROMPT-V2.
**Status.** built (the first core; v2; v2a); v2 not yet run on a real model.
<!--back--> *Referred to by (later entries):* [overlay](#overlay) (extends); [materials bump](#materials-bump) (changes) <!--/back-->

<a id="overlay"></a>
### overlay
**Definition.** A short text appended to the core prompt for a condition or a flag, chosen by name and combinable with `+` (`act-and-observe`, `deliberate-stepwise`, `record-what-arrives`, `clock-lines`, `bounded-flow`, `reflex`, `candidates`, `mission`, `mission-inline`, `learning-phase`).
**Relations.** extends: core prompt.
**Status.** built.
<!--back--> *Referred to by (later entries):* [materials bump](#materials-bump) (folds in); [condition](#condition) (uses) <!--/back-->

<a id="materials-bump"></a>
### materials bump
**Definition.** The change of the materials version when what the agent is given changes; the planned one folds the supported overlays and the mission mechanism into the core prompt.
**Relations.** changes: materials version, core prompt; folds in: overlay.
**Status.** decided (increment I5).

<a id="flag"></a>
### flag
**Definition.** A switch that turns a mechanism on, a `-D` property or a `--` option on a main; off by default, so that the older scenarios stay comparable.
**Relations.** turns on: reflex, reasoning, clock, candidate, duty.
**Status.** built.
<!--back--> *Referred to by (later entries):* [condition](#condition) (uses) <!--/back-->

<a id="decision-scenarios"></a>
### decision scenarios (also: Delib)
**Definition.** The room-choice scenarios T0 (trivial), T1 and T2 (comparison and interrupt), T3 (withdrawal), T4 (deadline in seconds), T5 (pure thinking), T6 (T5 with an alert), T7 (T4 with a clock-time deadline), T8 (the revision probe: T5, in which the requester corrects the headcount after the first choice is refused).
**Relations.** exercises: agent, deliberation, reactivity.
**Code.** `DelibScenario`, the `Delib*Main` classes; `tools/smoke_check.py` reads them as a basic regression check (APPLYING §0a).
**Status.** built.

<a id="condition"></a>
### condition (also: cell, battery)
**Definition.** A setting of the flags and the overlay (condition); the runs of one scenario under one condition (cell); a small set of requests built to test one thing, such as the adoption battery: inside the mission, outside it, borderline (battery).
**Relations.** uses: flag, overlay.
**Status.** built (conditions); decided (the adoption battery).

<a id="scorers"></a>
### scorers
**Definition.** The tools that read logs: `scenario_scorers.py`, `resource_profile.py`, `cycle_budget_report.py`.
**Relations.** read: cycle.
**Status.** built.

---

## I. The formal checks

<a id="core-tuple"></a>
### core tuple
**Definition.** ⟨W, G, A, J⟩: for each action, W the beliefs it rests on, G the goal it serves, A the action, J its justification, made of a [justification relation](#justification-relation) and a belief. The reflex's firing is a tuple in the trace, with its provenance in the log.
**Relations.** records: action, goal.
**Code.** `CoreTuple`, `TupleExtractor`.
**Status.** built.
<!--back--> *Referred to by (later entries):* [justification relation](#justification-relation) (part of); [well-formedness](#well-formedness) (checks) <!--/back-->

<a id="justification-relation"></a>
### justification relation
**Definition.** The type of a tuple's justification: `ACHIEVEMENT`, `MAINTENANCE`, `REACTIVE` (and others, gated by a stage).
**Relations.** part of: core tuple; classifies: goal kind.
**Status.** built.

<a id="well-formedness"></a>
### well-formedness (also: coherence, predictive sufficiency)
**Definition.** Checks that each tuple is well formed and cites a goal (well-formedness); that successive tuples cohere (coherence); and a score asking whether the recorded state suffices to predict the next tuple (predictive sufficiency).
**Relations.** checks: core tuple.
**Code.** `formal/`.
**Status.** built.

<a id="trigger-fidelity"></a>
### trigger fidelity
**Definition.** The check that a trigger whose condition was met was addressed: by the agent, or by a reflex that acted on it.
**Relations.** checks: trigger; part of: harness.
**Status.** built.

---

## J. The invariants

<a id="no-silent-action"></a>
### no silent action
**Definition.** Whatever the harness does for the agent (a reflex) is told to the agent in the next context.
**Relations.** applies to: reflex; uses: reflex notice.
**Status.** built.

<a id="no-silent-drop"></a>
### no silent drop
**Definition.** A request is adopted, declined with a reason, or deferred; none vanishes.
**Relations.** applies to: request; uses: candidate.
**Status.** built (behind `--candidates`).

<a id="record-what-arrives"></a>
### record what arrives
**Definition.** What the agent will need later is written into the record it will see (the plan, the notes).
**Relations.** applies to: plan, notebook.
**Code.** the overlay `record-what-arrives`.
**Status.** built (as an overlay).

<a id="commitments-honoured-or-released"></a>
### commitments honoured or released
**Definition.** A goal ends by an achievement, an abort with a reason, or a revision, never by being forgotten.
**Relations.** applies to: goal, intention.
**Status.** built (in part).

---

## K. Terms to avoid, and usage rules

**Terms to avoid, or to use in one sense only.**

| term | rule |
|---|---|
| deliberation | only for adoption; the multi-cycle working-out is reasoning (retired as the name of the object, the flag and the log line) |
| operation | only for what an artifact does; the third phase of an agent's life is the *operation phase* |
| job | ordinary language; where it means what the agent was built for, say mission |
| case | only for an assessment or practice instance; the application of DevL is a project |
| role | reserved for the organisational layer |
| mission | in our sense (the job); not MOISE's |
| desire | say candidate |
| development, deployment | retired as names of the first and third phases: say learning and operation phase |
| role charter | retired: it became the mission |
| claim | in the expense domain, say expense |

**Usage rules.**
1. A mission has task types and duties; a task type is a kind of requested work, a duty is a standing obligation. A request is an instance of a task type; a goal is what the agent pursues, whatever its origin.
2. Mandate and scope belong to a task type; authority and boundary belong to the mission. Where both apply, the narrower wins.
3. Declined and deferred are states of a candidate, not of an intention. An intention is a commitment; a candidate is not.
4. The mission is given, the playbook is learned. The playbook refers to the mission and never copies it.
5. A reflex is not an interrupt: a reflex acts on the world without the agent's step; an interrupt preempts the step.
6. The identity and authority of the requester are not considered at the core level; they are the organisational layer's.

---

## Index (term — section)

[**abort**](#abort) — D · [**acceptance**](#acceptance) — G · [**action**](#action) — A · [**adoption**](#adoption) — D · [**agent**](#agent) — A · [**artifact**](#artifact) — A · [**assessment**](#assessment) — G · assessment phase → [*assessment*](#assessment) — G · [**attention**](#attention) — A · [**authority**](#authority) — C · battery → [*condition*](#condition) — H · [**boundary**](#boundary) — C · [**bounded flow**](#bounded-flow) — E · [**call limits**](#call-limits) — E · [**candidate**](#candidate) — B · [**case**](#case) — G · cell → [*condition*](#condition) — H · [**clock**](#clock) — E · coherence → [*well-formedness*](#well-formedness) — I · [**commitments honoured or released**](#commitments-honoured-or-released) — J · [**condition**](#condition) — H · [**consolidation**](#consolidation) — G · [**consult, do not delegate**](#consult-do-not-delegate) — F · [**context**](#context) — A · [**core prompt**](#core-prompt) — H · [**core tuple**](#core-tuple) — I · [**coverage matrix**](#coverage-matrix) — G · [**curated artifact**](#curated-artifact) — F · [**curriculum**](#curriculum) — G · [**cycle**](#cycle) — A · [**deafness**](#deafness) — A · [**decision scenarios**](#decision-scenarios) — H · [**decline**](#decline) — B · [**defer**](#defer) — B · deferred → [*defer*](#defer) — B · Delib → [*decision scenarios*](#decision-scenarios) — H · [**deliberation**](#deliberation) — D · [**deny by default**](#deny-by-default) — C · desire → [*candidate*](#candidate) — B · developmental learning → [*DevL*](#devl) — G · [**DevL**](#devl) — G · [**digest**](#digest) — C · [**domain knowledge**](#domain-knowledge) — F · [**domain model**](#domain-model) — F · [**duty**](#duty) — C · [**environment**](#environment) — A · [**escalation**](#escalation) — C · [**evolution**](#evolution) — G · [**execution**](#execution) — D · Faber agent → [*agent*](#agent) — A · [**flag**](#flag) — H · focus → [*observed artifact*](#observed-artifact) — A · [**forced observation**](#forced-observation) — A · [**formative assessment**](#formative-assessment) — G · fresh instance → [*instance*](#instance) — G · [**given task knowledge**](#given-task-knowledge) — F · [**goal**](#goal) — B · [**goal kind**](#goal-kind) — B · [**goal ledger**](#goal-ledger) — B · [**goal status**](#goal-status) — B · [**harness**](#harness) — A · [**instance**](#instance) — G · [**intention**](#intention) — B · [**intention changes**](#intention-changes) — B · intention ledger → [*goal ledger*](#goal-ledger) — B · [**interrupt**](#interrupt) — E · [**item**](#item) — G · [**justification relation**](#justification-relation) — I · kind of task → [*task type*](#task-type) — B · [**learned task knowledge**](#learned-task-knowledge) — F · [**learning**](#learning) — G · [**learning completion**](#learning-completion) — G · [**learning design**](#learning-design) — G · [**learning goal**](#learning-goal) — G · learning phase → [*learning*](#learning) — G · [**learning process**](#learning-process) — G · [**learning style**](#learning-style) — G · [**life phase**](#life-phase) — G · [**lineage**](#lineage) — G · [**mandate**](#mandate) — C · [**manual**](#manual) — A · [**materials**](#materials) — G · [**materials bump**](#materials-bump) — H · [**materials version**](#materials-version) — G · [**means-end reasoning**](#means-end-reasoning) — D · [**mechanical log**](#mechanical-log) — A · [**mechanics**](#mechanics) — A · [**mental flow**](#mental-flow) — A · [**mental flow state**](#mental-flow-state) — A · [**mission**](#mission) — A · [**mission release**](#mission-release) — C · [**no silent action**](#no-silent-action) — J · [**no silent drop**](#no-silent-drop) — J · [**notebook**](#notebook) — A · [**observable property**](#observable-property) — A · [**observed artifact**](#observed-artifact) — A · [**ONGOING INTENTIONS**](#ongoing-intentions) — B · [**operation**](#operation) — A · [**operation phase**](#operation-phase) — G · [**organisational layer**](#organisational-layer) — C · [**overlay**](#overlay) — H · pending trigger → [*trigger*](#trigger) — E · [**percept**](#percept) — A · [**plan**](#plan) — B · [**playbook**](#playbook) — F · predictive sufficiency → [*well-formedness*](#well-formedness) — I · [**priorities**](#priorities) — C · [**project**](#project) — G · [**promotion**](#promotion) — G · [**purpose**](#purpose) — C · [**purpose cue**](#purpose-cue) — A · [**purpose knowledge**](#purpose-knowledge) — F · [**reactivity**](#reactivity) — E · [**reactivity cue**](#reactivity-cue) — E · [**reactivity levels**](#reactivity-levels) — E · [**reasoning**](#reasoning) — D · [**reconsideration**](#reconsideration) — D · [**record what arrives**](#record-what-arrives) — J · [**reflex**](#reflex) — E · [**reflex notice**](#reflex-notice) — E · regression → [*staleness recovery*](#staleness-recovery) — G · [**release candidate**](#release-candidate) — G · [**request**](#request) — B · [**resource**](#resource) — E · [**resource envelope**](#resource-envelope) — E · [**scope**](#scope) — C · [**scorers**](#scorers) — H · [**seed goal**](#seed-goal) — B · self knowledge → [*learned task knowledge*](#learned-task-knowledge) — F · [**service level**](#service-level) — C · [**settle**](#settle) — E · [**signal**](#signal) — A · [**single-home rule**](#single-home-rule) — F · [**stage**](#stage) — G · [**stakeholders**](#stakeholders) — C · [**staleness recovery**](#staleness-recovery) — G · standing duty → [*duty*](#duty) — C · state of mind → [*mental flow state*](#mental-flow-state) — A · step of reasoning → [*reasoning*](#reasoning) — D · [**sub-goal**](#sub-goal) — B · sub-task → [*sub-goal*](#sub-goal) — B · summative assessment → [*formative assessment*](#formative-assessment) — G · system prompt → [*core prompt*](#core-prompt) — H · [**task**](#task) — B · [**task library**](#task-library) — F · [**task type**](#task-type) — B · time awareness → [*clock*](#clock) — E · [**tool knowledge**](#tool-knowledge) — F · [**trigger**](#trigger) — E · [**trigger fidelity**](#trigger-fidelity) — I · turn → [*cycle*](#cycle) — A · [**tutor**](#tutor) — G · [**tutor channel**](#tutor-channel) — G · [**ubiquitous language**](#ubiquitous-language) — F · [**user console**](#user-console) — A · [**waiting policy**](#waiting-policy) — E · [**well-formedness**](#well-formedness) — I · work item → [*item*](#item) — G · [**workspace**](#workspace) — A

Sections: **A** the agent and its world · **B** work: requests, tasks, goals, intentions · **C** the mission in detail · **D** the processes of practical reasoning · **E** reactivity and resources · **F** the kinds of knowledge and their homes · **G** devl: learning, assessment, operation · **H** the system prompt and the experiments · **I** the formal checks · **J** the invariants · **K** terms to avoid, and usage rules

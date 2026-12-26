# The learning process: what it is for, what a learning style is, and what must not vary

> **DRAFT (R2.27, revised R2.28), written for the researcher's correction.** Nothing here is built; where the text says *decided* it records a decision already in the other documents, and where it says *proposed* or *sketch* it is new and open. **Terms** are defined in **`CONCEPTS.md`**, which is right where a word here differs; the terms this note proposes are listed at the end and are **not yet in it**. Sources: `LIFECYCLE.md` (read in full), `KNOWLEDGE-LAYERS.md` (headings, the four homes and the playbook section), `ARTIFACT-PLAYBOOK.md` (headings and the passages on form), the code of `DevlSession` and the phase runs, `TutorChannelArtifact` and `StageCompletion`. `ARCHITECTURE-ALIGNMENT.md` and `MISSION-LAYER.md` were not read for this note.

> **Agreed by the researcher (R2.28):** the note as the base description of the learning process; **one interface for the learning styles**, the four of section 7 being an **initial set** open to others (human-inspired ones among them: section 7.1); **completion is only a hand-over, not acceptance**; the **hook** (a run whose seed goal is an achievement closes when it is achieved) is **agreed in principle**; the **flow-shaped form** of the playbook (an orientation, situation entries, episodes as evidence) is the **leading candidate**, to be confirmed by the comparison of forms. **Also agreed (R2.29)**: where a style lives (section 10): a package per predefined style, the shared parts in the common package, the same on the resource side, tutors included; and the terms of section 14, now in the glossary. **Also agreed (R2.30)**: the **learning design** is the developers' specification of how a learning run is conducted for one project (section 10), under that name. **Also agreed (R2.31)**: the artifact is the tutor channel in the code too (`tutor-channel-01`, type `TutorChannel`, class `TutorChannelArtifact`), the materials versions becoming 9a and 10a.

> **Decision (R2.71):** the framework gives the seed goal no mandatory structure or content (any seed goal on `v2s`); DevL explores a **methodological practice** in which the seed goal is designed to refer to the mediating cognitive artifacts (mission, domain model, task library, in the flat style, the dynamic style for what is large). The unit of study is the **seed design** (the seed text, the artifacts, and the initial focus of the agent). Nothing is built; the plan is in `FINDINGS.md` R2.71.

## 1. What the learning phase is for

DevL is the process by which an agent is **prepared, validated and put to work** for its mission (`CONCEPTS.md`). The **learning phase** is the first of its three phases: **one agent, in a safe copy of the world, with support that fades on purpose, becomes competent at its mission and writes its playbook.**

* **The mission is given, not learned.** It is a curated, read-only, versioned artifact, identical in all three phases. What is learned is **competence in carrying it out**: the practice, recorded in the playbook **by reference to the mission and never as a copy of it**.
* **What leaves the phase is not an agent.** It is the **playbook**, which together with the curated artifacts (domain model, task library, mission) and the manuals is the **release candidate**. Every assessment and every operation instantiates a **fresh** agent from it: *what is assessed is a release candidate, never a mind*. The agent that learned is the **author** of the playbook, not the product.
* **Nothing is assessed in a learning run.** Whether the candidate is good enough is decided by assessment (section 9).

*As an analogy only* (the materials avoid software vocabulary on purpose): learning is design and implementation, the playbook is the build, assessment is testing, consolidation is fixing after the tests, operation is deployment, evolution is maintenance. The analogy breaks at one point that matters: **the author of the build is the agent itself.**

## 2. Three axes

| axis | what it decides | owned by | in the pilot |
|---|---|---|---|
| **framework** | the invariants of every learning run (section 4) | the framework's developers | `DevlSession`, `PhaseRun`, `LearningRun` |
| **style** | **how** learning is conducted (section 5) | developers and experts, *per mission* | **the pilot's style: `ScriptedStages`** (R2.32: it was hard-wired in the runner) |
| **content** | **what** is practised: the parts of the mission to learn (section 8) | the project (domain experts) | the case's workloads and the stage messages |

The code already separates the framework from the case (the domain). It does **not** separate the style from the framework: the pilot's way of learning *is* the framework's. That is the reason to make the style a first-class thing.

## 3. The environment of a learning run

* **A safe copy of the world**: the project's business system and workloads, as artifacts. Artifacts are instantiated from Java classes (artifact types; the session provisions them in the workspace, for instance `TutorChannelArtifact.type` as `tutor-channel-01`). In the pilot the set is fixed by the project; *in the more general case (not built) the agent would find or create kinds of artifacts useful for its mission*.
* **The curated artifacts**, kept by humans, versioned, read-only for the agent, with a `propose` channel and `changes_since`: the **domain model**, the **task library** (optional), the **mission**. They are **the same in every phase and part of the release**: they are not learning scaffolding.
* **The manuals** of the artifacts (tool knowledge, written by developers), also part of the release.
* **The playbook** (`playbook-01`): written by the agent, **writable in learning and in consolidation, frozen while the agent is assessed or at work**.
* **The learning-only scaffold**: the **tutor channel** (the artifact through which the tutor is reached; in the code `tutor-channel-01`, operation `ask(question)`), the **practice feedback**, and the `learning-phase` overlay that tells the agent it is being prepared. This is the only part of the environment that **fades away** and is absent in assessment and operation.

## 4. What must not vary (the invariants, *decided* unless marked)

1. The **playbook is the only product** of the phase: the only knowledge carried from one instance to the next.
2. It is **written by the agent**, for a reader who was not there, **by reference** to the curated artifacts (the single-home rule), not as a copy of them.
3. **Nothing is assessed** in a learning run.
4. The **curated artifacts are identical** in learning, assessment and operation.
5. The **tutor points to the domain model and the mission** and does not state what they state; it never says what is out of scope (recognising that is the competence).
6. The support **fades**: what the agent will not have in assessment and operation (the tutor) it must not depend on. *(Guarded in part: `PlaybookWatch` flags a playbook that mentions asking the tutor.)*
7. *(Proposed)* **Assessment is defined on the mission, not on the curriculum or the style** (section 9).

## 5. The learning style

**A learning style is the way a learning run is conducted.** The researcher proposed three dimensions; I propose two additions, marked.

1. **How the seed goal is formulated.** A standing goal (*serve the requests that arrive*), an achievement (*become competent at the mission*), a goal about a task type (*improve on this kind of task*). The seed goal's kind decides what *finishing* means for the run (see 3).
2. **How the interaction through the tutor channel is carried out.** Who the tutor is (a script, a human at the console; *another agent: not built*), who takes the initiative (the tutor sets tasks, the agent asks, or the agent chooses its own practice), the **support schedule** and how it fades, and which **feedback** goes with the practice.
3. **How and when the learning phase is considered completed.** The plan is exhausted, the tutor declares it, the agent claims it and a budget confirms, performance plateaus. **Completion is not acceptance**: it says when the run *hands a candidate over*; acceptance is decided by assessment, outside the style.
4. *(Added)* **The hand-over protocol**: when and how the playbook is written (at every debrief, as the pilot does, or once at the end), and by what request. The request's wording is one of the things that shape the form of the playbook (section 11).
5. *(Added, and separate from the style)* **The content of practice**: the curriculum (section 8). A style says how content is presented and sequenced, not what it is.

The dimensions are **coupled**: an achievement seed goal pairs naturally with a tutor's declaration of completion, a standing goal with a scheduled plan. So a style is chosen **as a whole**. A natural hook, *agreed in principle (R2.28)*: if the seed goal is an achievement (*become competent at the mission*), the run could end when it is achieved, confirmed through the tutor channel.

## 6. The pilot's style, as it is (from the code)

* **Seed goal**: the generic standing `serve-user` (*serve the user's requests as they arise*), in learning as everywhere; **the stage message arrives as the work**, naming the stage's learning goal (written by hand).
* **Tutor channel**: `tutor-channel-01`, `ask(question)`; availability **FULL, FULL, HINTS** over three stages (`NONE` in assessment and operation), every exchange logged with its stage; answered by a **scripted responder**, or by a **human at the console**, who may then teach what a script cannot (how to work, where judgment is needed).
* **Completion and hand-over**: a **stage** ends when its queue has been emptied **and** the agent has reported afterwards (a grace period ends it otherwise); each stage closes with a **debrief that asks for the playbook** (the first starts it, the later ones revise it); the run ends after the last stage, **by writing the playbook snapshot**: *completion by the exhaustion of a plan*, not by a judgment of competence.
* **Content**: a queue of items (expense claims in the real project, bookings in the toy one). *Decided, not built*: stages whose learning goals are **parts of the mission** (a duty held while busy, the boundary, an authority limit, priorities, a service level), which need workloads that can produce those occasions.

## 7. Sketches of other styles (*sketches, not designed*)

| | pilot: scripted stages | tutor-led dialogue | self-directed practice | episodic, RL-like |
|---|---|---|---|---|
| seed goal | generic standing | achievement (*become competent at the mission*) | achievement | about a task type |
| tutor channel | fading answers, debriefs | tutor sets tasks and gives feedback | on request only | structured feedback per episode |
| completion | plan exhausted | tutor's declaration | agent's claim and a budget | performance plateau |
| good for | a queue of similar items | judgment, boundaries, authority | a mission with few given tasks | a repeatable task with a measurable result |

I would define **a few named styles with one common interface** (*agreed, R2.28: the four above are an initial set, open to others*), document the pilot's as the first, and sketch one contrasting style on paper before building any.

**Styles inspired by human learning** (*the researcher's pointer, R2.28; sketches, to be developed*). The vocabulary of the environment already comes from education (a scaffold that fades, constructive alignment). Candidates: **theory-building** (Gopnik's developmental learning and *theory theory*: the learner as a scientist who forms intuitive theories, tests them by acting and by watching, and revises them on evidence); **apprenticeship** (modelling, coaching, fading); **deliberate practice** (focused tasks with immediate feedback); **case-based learning** (from worked cases); **learning by teaching** (the agent explains to a novice, or to the tutor as a learner). Each differs from the others in the three dimensions of section 5, **not in the invariants of section 4**.

### 7.1 A theory-building style (a sketch)

* **Seed goal**: an inquiry, an achievement: *build and test an account of how this work goes here*.
* **Tutor channel**: a source of **testimony** (answers to the agent's questions), not of tasks; the agent chooses what to try.
* **Practice**: the agent **intervenes** in the safe copy to see what happens; exploration is the point, and the safe copy is what makes it possible (limits on what it may do are to be set).
* **Completion (hand-over)**: the account predicts the outcomes of probes it has not tried, within a budget.
* **Playbook**: the account itself, as **hypotheses with a status and their evidence**, the experiments being the **episodes as evidence**: the flow-shaped form of section 11 almost as it stands.
* **Tensions with the invariants, and how they resolve**: the domain model is curated and given, so the account is about **practice** (what works here), not about the domain's rules; where an experiment contradicts a curated artifact the agent does not rewrite it: it **proposes** a change with the evidence (the `propose` channel); exploration stays in the safe copy.
* **To check with the researcher**: how Gopnik's account maps (this is described from general knowledge; the researcher knows the sources better).

### 7.2 The first alternative on the toy project: tutor-led dialogue (*proposed, after the first feedback of R2.33*)

* **Why this one**: it changes exactly the dimension the pilot lacks, **the initiative**, and it makes the tutor channel the way of working: in the pilot style the tutor is optional (under v2 it was never asked in the first smoke). The self-directed and theory-building styles need practice the toy world does not offer (a fixed queue of requests, no experiments).
* **Seed goal**: an achievement, *become competent at the mission* (the mission artifact says what it is).
* **Tutor channel**: the tutor **sets the next task** (releases a request of the case's queue), the agent works it, the tutor **gives feedback on it** (the practice feedback of the case) and answers questions; the support fades as the run goes on (feedback and hints withdrawn).
* **Completion (hand-over)**: the tutor **declares** it, by a rule of the learning design (for instance: all the kinds of request of the curriculum met, and the last N handled right without help); the agent then writes the playbook.
* **Needs in the code** (S2): the interface of a style (the seed goal; the tutor's behaviour; the completion rule; the hand-over), a scripted tutor that releases tasks and judges (it is the scripted tutor of today, plus initiative), and a case contract that does not fix three learning workloads (`StageKey`).
* **What it would show**: whether the same mission, curriculum and assessment give a better, worse or different playbook when the initiative is the tutor's; the assessment is the same, because it is defined on the mission.

## 8. The content of practice: the curriculum

*Decided* (`LIFECYCLE.md`): **a stage's learning goal is a part of the mission to learn**, not only a kind of work, which is constructive alignment: the mission states the intended outcomes, the stages build them, the assessment checks them. Learning has to include **occasions that a work queue rarely produces**: a request out of scope, a duty that fires while the agent is busy, two things in conflict. The decision scenarios T0 to T8 are prototypes of such occasions. The curriculum is **owned by the project** and **independent of the style**: the same curriculum can be presented in a scripted plan, in a dialogue, or as free practice.

## 9. Completion is not acceptance: assessment independent of style

Assessment measures a **fresh instance made from the release candidate**, on cases it has not seen, without help, in rounds: **formative** rounds drive consolidation, the last, **summative**, is not used to revise (`LIFECYCLE.md`). Its cases come from **the mission** (the coverage matrix: a kind of task, the boundary, a duty, authority, priorities, service levels, staleness recovery), **not from what was practised**. That is what makes the outcome independent of the style, **provided** the playbook carries no residue of it (a tutor that will not exist, a feedback signal that will not be given). The watch on the playbook is the first guard.

## 10. Where a style lives, and how it is recorded

**Agreed at first glance (R2.29): a package per predefined style.** `faber.devl.learnstyle` holds what the styles share: the interface and base classes, the stage mechanics, the debrief and hand-over helpers, the tutor channel artifact and the tutors that any style can use. **Each predefined style has its own package**, `faber.devl.learnstyle.<style>` (for example `scriptedstages`, `tutorled`, `selfdirected`, `episodic`, `theorybuilding`), with the classes specific to it, **including its own tutors** (a tutor that only makes sense in one style, such as the testimony source of the theory-building style). **The resource side mirrors it**: `faber/devl/learnstyle/` for the shared materials and `faber/devl/learnstyle/<style>/` for the style's own (its stage messages, its requests for the playbook, its tutor's replies).

*Proposed, to be discussed:*

* **The interface** a style implements: the three dimensions and the hand-over (how the seed goal is formulated; how the interaction through the tutor channel runs; when the run is complete; how the playbook is handed over). It is extracted **when a second style exists**, not from one example, so as not to abstract too early.
* **The project chooses; it does not implement: the learning design** (*the researcher's name, R2.30*). The **learning design** is the developers' specification of how a learning run is conducted for one project: the **style**, by id, and its parameters: the **curriculum** (the stages and their learning goals), the **support schedule** (how the tutor channel fades), the **completion rule**, the **hand-over** (when and how the playbook is requested) and the **tutor persona**. It is **data** written by the project's developers and experts and **versioned with the project**. **Who reads it**: the style's code, which sets up the seed goal, the tutor channel's availability, the stage messages and the completion rule from it; the tutor only as far as the style says (a scripted tutor is in effect its compiled form, a human tutor uses it as a lesson plan, an agent-tutor might receive it as its brief); **not the learning agent**, which sees the stage messages and the tutor's answers. **Today** its parts are scattered: the three-stage structure and the support schedule in the pilot's style (`ScriptedStages`), the workloads and phrases in the case (`DevlCase`), the stage messages in the materials. The mission may recommend a style.
* **The materials split in two**, since the materials are what the agent is given (`LIFECYCLE.md`, the materials versions): the common ones (the system prompt, the manuals) and the style's. **The candidate's lineage records the style, with its materials version, next to the model's and the mission's versions**, so that a playbook says under which style it was learned.
* **A way to get there without breaking the pilot**: (S0) this note; (S1) move the pilot's style into its package, **behaviour and texts unchanged** (the suite pins them, and a run before and after must read the same); (R) **done in R2.35**: the runner split by phase (`DevlSession`, `PhaseRun`, `LearningRun`, `AssessmentRun`, `OperationRun`), which S2 needed; (S2) extract the interface when a second style is designed; (S3) the project's learning design; (S4) the second style. Moving packages and resources touches the tests, the manifest, the tools and the documents that name paths.
* **A caution**: the common package should stay small. What two styles do in the same way is shared; what looks shared but is one style's habit is not.

## 11. The form of the playbook, and the mental flow (the researcher's question, R2.27)

**The question.** Could the playbook be arranged as self-narrated episodes, rules or suggestions, *like a snapshot of the agent's mental flow to be resumed* when an instance is launched in assessment or operation?

**What the documents say already.** The form is **text first, a narrative in the agent's own words, no sections or typed references**, chosen because it is **constructionist** (the agent builds what it will use) and because **a narrative is how a fresh reader takes it in**; it *may later sit next to structured entries (a plan per task type)*, and **the choice is left open**: *narrative only, structured entries only, or both*. A **comparison of forms** (a narrative note, a note plus a structured index, a first-class artifact, measured on what fresh instances do) is listed as a step to consider and **has not been run**. The four playbooks seen in the runs are narratives with **the same skeleton, which follows the categories of the request that asks for them**: so the **request is a lever on the form**.

**What holds in the researcher's idea.** The reason for a narrative *is* the reason for the mental flow: a reader takes a connected account in better than a list of facts. And the mental flow state gives three usable lessons: write in **units small enough to read at a decision point** (the delta); give a **starting orientation** (what to check first, what the agent tends to get wrong), which is what a note at the start of a flow is for; and **keep what changed separate from what stays**.

**Cautions, from our own findings.**
1. **A fresh instance is not the learner resumed.** In the first regime the letter told history *as the reader's own*, and was untrue in places (`KNOWLEDGE-LAYERS.md`). A snapshot of the learner's flow, read as the instance's own memory, repeats that. Episodes belong as **evidence told impersonally** (*in practice, when X happened, Y worked*), not as autobiography. What a fresh flow can use is not *a resumed flow* but **knowledge in the form a new flow consumes**.
2. **How often a fresh instance reads the playbook is itself behaviour, and there is a first measurement.** In the four assessment and operation runs of the first valid smoke (the toy project, an earlier build of the prompt: `C2` in the scenario folders) the fresh instance read the playbook **exactly once, in cycle 3, and never again** (28 and 18 cycles in the two assessments, 11 and 12 in the two operation runs), while the learning runs read it 3 to 5 times and revised it 3 times; in the first regime the instance likewise read its note once in A1 and never in A2a. **Four runs of one project on an old build are a hint, not a finding**, to be repeated on the current prompt. If it holds, **the form must serve a single reading at the start**, and its key content must survive the delta-only rule (what is read in one cycle is gone the next unless the agent records it): which is close to the researcher's idea of a state to resume. The other use, consulting it at decision points, would need content findable by situation, and nothing yet shows that fresh instances do it.
3. **Episodes age fastest.** A rule or an episode should say which curated artifact and version it depends on, by reference, so that `changes_since` can mark it stale.
4. **Style residues** (section 9) are likelier in episodes than in advice.

**Options.** (N) a narrative, as today; (S) situation-indexed entries (*when X: do Y, check Z, if it fails W*), each with a status (reliable, tentative, unsure) and a reference; (N+S) both, the narrative as the view; (E) episodes kept as short impersonal evidence next to the entries; (F, *flow-shaped; the leading candidate, agreed in principle in R2.28*) an **orientation** section, **situation-indexed entries**, and **episodes as evidence**, with the self-knowledge (what the agent is unsure of) in the orientation.

**How to decide: by measurement, not by taste.** Rewrite **the same learning** (one consolidated playbook) into each form by a fixed procedure; assess each with **fresh instances on the same cases** (assessment is independent of the form by construction); compare competence across the mission's elements, the **cost of reading** (tokens), the behaviour when the world changed (is the version checked, is the stale entry noticed), and **consistency with the single-home rule**. Predictions are written before any run.

**An idea not tested**: the harness could seed an instance's **first mental flow state** from the playbook's orientation, so that the flow *starts* from it. It does not resume the learner; it gives a new flow a starting state.

## 12. What is built, and what is not

**Built**: the three phases, one per run; the playbook as an artifact (text first), frozen at work; the tutor channel with fading availability, scripted or human; stages with debriefs; consolidation and candidates with lineage; the watch on the playbook. **Built since (S1a, R2.32)**: the pilot's style as a package of its own (`faber.devl.learnstyle.scriptedstages.ScriptedStages`), the parts every style shares in `faber.devl.learnstyle` (`Stage`, `Feedback`, `StageCompletion`, `DebriefCompletion`, `TutorChannelArtifact`), with the texts the agent reads unchanged. **Not built**: the interface of a style and the selection of one (the runner calls the pilot's style explicitly); **the resource side** of the style (S1b: the two messages files still mix the style's texts, the framework's and the tutor's replies); **the case contract still assumes the pilot's style** (it supplies exactly three learning workloads, `StageKey.LEARNING_1` to `LEARNING_3`); a learning design in the project; the style in the lineage; a seed goal for learning other than `serve-user`; stages derived from the mission's parts; completion other than the exhaustion of a plan; a tutor that is another agent; the comparison of forms of the playbook.

## 13. Open questions

* Which seed goal for a learning run, and what should its end mean (section 5; *the achievement hook is agreed in principle*)?
* Who judges completion, if not the plan: the tutor, the agent, the performance, a budget?
* Is the style recorded in the project, in the lineage, or both? *(the project's learning design, and the lineage: agreed in principle, R2.30)*
* Which human-inspired styles to design next, and does the theory-building style (7.1) need a place for experiments in the safe copy that the pilot's workloads do not give?
* How many styles are worth designing, and which one for `expense-approval` (a queue of claims with few duties)?
* Which form of the playbook, decided by the comparison of section 11?
* Should the agent be able to find or create kinds of artifacts in learning (the general case), and under which curation?
* Learning at work: the notebook of an operating instance as evidence for the next learning round (`FINDINGS.md` R2.23).

## 14. Terms added to the glossary (R2.29)

Added to `CONCEPTS.md` (132 entries): **tutor** (revised: the persona), **tutor channel** (the artifact), **learning process**, **learning style**, **curriculum**, **learning design** (R2.30), **learning completion** and **acceptance**. *The glossary names the hand-over **learning completion**, and not *completion*: the plain word keeps its everyday sense in the definitions of an operation and of the mechanical log, and in the code's `operation_completed`.*

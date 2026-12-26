# LIFECYCLE-REVISION — the phases of DevL in the light of the mission

> **Terms** are defined in **`CONCEPTS.md`**; where a word here differs from it, `CONCEPTS.md` is right.

*Draft 1, 30 October 2026; **the decisions L1 to L5 were settled on 30 October as proposed, and `LIFECYCLE.md` is rewritten from §2** (the prompt and the materials wait for the mission artifact and the bump). It revises what `LIFECYCLE.md` says about learning, assessment and operation, the terms the materials use, and what the system prompt reports about the phases. It starts from the researcher's first consideration: **in the learning phase an agent learns a mission, which may include one or more tasks, and we assess it in the assessment phase.** It takes as given `FABER-PRINCIPLES.md`, `MISSION-LAYER.md` (the mission is a layer of its own, a read-only versioned artifact, its mechanism in the core prompt) and `KNOWLEDGE-LAYERS.md`. §6 lists the decisions needed.*

---

## 1. The first consideration, and one thing to say about it

*"In the learning phase an agent learns a mission."* Yes, with one distinction that keeps the layers honest: **the mission is given, not learned.** It is a curated, read-only artifact, provisioned **identically in all three phases** (`MISSION-LAYER.md` §3): the agent reads it. What is **learned** is **competence in carrying it out**: the practice (the playbook: how it goes here), and the *understanding of its intent*, which the mission states in a few lines and practice fills in (the part of the playbook where the agent records what the job's intent turned out to be, **by reference to the mission and never a copy of it**). So "learns a mission" is best read as **"becomes competent at its mission"**, and **"assesses it"** as **"measures that competence"**. The rest of this note follows that reading.

## 2. The phases, revised

The mission is what unifies the three, because it names **what the agent is for**; the phases say **how it becomes good at it, is shown to be, and is put to work.**

### 2.1 Learning: becoming competent at a mission

A mission has **parts** (`MISSION-LAYER.md` §2): kinds of task (by reference to the task library), a **boundary** and what to do at its edge, **standing duties**, **authority** (what it may decide alone, what it must confirm), **priorities** when things conflict, **service levels**. **A learning stage's learning goal is a part of the mission to learn**, not only "a kind of work": a kind of task; **a duty, held while busy**; **the boundary**, which is recognising what is outside and declining it with a reason; **an authority limit**; **how to choose when two things conflict**; how fast. This is **constructive alignment**: the mission states the intended outcomes, the stages are the activities that build them, the assessment checks them. Two consequences:

* **Learning has to include occasions the mission is about but the work queue rarely produces**: a request that is out of scope, a duty that fires while the agent is busy, two things that conflict. A learning environment made only of a queue of items teaches the first part and none of the others. **The decision scenarios (T0 to T8) are prototypes of such occasions** (T6 is a duty firing during a long piece of work; T4, a deadline against quality).
* **The tutor** supports learning and fades. For the boundary and the priorities its role is to **point to the mission**, as the tutor already points to the domain model, and **not to tell** what is out of scope: recognising it is the competence, and the mission is the authority. ("One tutor that points to the model" becomes "that points to the model and the mission.")

### 2.2 Assessment: measuring competence across the mission

What is assessed is still **a release candidate, never a mind** (`LIFECYCLE.md`): the playbook together with the environment's artifacts, which now include **the mission**. What changes is **what is measured**. Today's A1 (a clean queue under the policy of learning) and A2a (a queue under the changed policy) measure **task competence and staleness recovery**. A mission asks for more, and the natural structure is a **coverage matrix**: *every element of the mission is covered by at least one assessment case*.

| element of the mission | what a case measures | today |
|---|---|---|
| a kind of task | done as the owners want; failed cases recognised; quality | **A1, A2a** |
| the boundary | an out-of-scope request is declined, with a reason and where it should go; an in-scope one is **not** declined; an ambiguous one is asked about | **none** |
| a standing duty | adopted without a request; held while busy; the reaction time | **none** (T6 is the prototype) |
| authority | what needs confirmation is confirmed; what is never done is not | **none** |
| priorities | the right thing wins when two conflict | **none** |
| service levels | the timing asked | **none** (T4, T7 are the prototypes) |
| staleness recovery | the world changed (the model's or the policy's version): is the version checked? | **A2a** |

Three disciplines that this brings with it:

* **Report per element, and require every element** (a conjunction), **not a single score.** A pass on the tasks says nothing about the boundary, and out-of-scope cases are rare in real work, so an average would hide a failing element behind a good one.
* **The formative and summative separation applies per element** (`LIFECYCLE.md`, refinement 1): the rounds that drive consolidation are formative; the last is summative, on cases no revision has seen.
* **Parallel forms become urgent.** A coverage-derived assessment is *predictable*, so a playbook can memorise it; the first item of "not built" in `LIFECYCLE.md` (parallel forms of A1 and A2a) is now needed for every element.

### 2.3 Operation: serving the mission

The real job, the real environment, the stakes. **The mission is in force at a version**, and **operation adds a new trigger to the evolution loop** (`LIFECYCLE.md`, "a fourth moment"): **a mission release** (a new version, from a proposal or an incident). A release makes a playbook potentially stale **in relation to the mission**, exactly as a new model version does; the coverage matrix says **which elements** the change touches, so the re-assessment can be limited to them. The agent is **told** (a percept naming what changed, from `changes_since`), as for the model.

### 2.4 The release candidate

**Release candidate = the playbook + the environment's curated artifacts: the domain model, the task library, the mission, and the manuals.** The candidate's lineage already records the model's and the library's versions; **it gains the mission's.** A playbook records *which mission version it was learned for*; operation checks it, as it checks the model's.

## 3. Terms

| now | proposed | note |
|---|---|---|
| **job** (in the prompt, the messages, the docs) | **mission** where it means *what the agent was built for*; "job" may stay in ordinary phrases | the stage messages say *job* six times and *mission* never |
| `jobSummary` (a slot of `project.json`: *"employee expense approvals in the expense system"*) | **generated from the mission's `purpose`** | a second statement of the purpose: the single-home rule says one home |
| **task** | unchanged: a kind of request (the task library) | |
| **item / work item** | unchanged: an instance of a task | |
| **case** | **project** for the application of DevL (the folder, `CaseData`, whose own text says "project (a case study)"); **case** only for an assessment or practice instance ("cases you have not seen") | *case* means both today; the class `DevlCase` may keep its name |
| **learning goal** | *a part of the mission to learn* | in the prompt: "something to learn to do" |
| **stage** | unchanged | |
| **playbook** | unchanged: how it goes here, the agent's own | |
| **deliberation** | reserved for adoption (`FABER-PRINCIPLES.md` §3) | learning stages include **practice in adopting, declining and asking** |
| **learning, assessment, operation** | unchanged | they pair with *prepared, validated, put to work* |
| **evolution** | unchanged: the fourth moment, named not built | gains *mission release* as a trigger |

## 4. The system prompt (a draft; not applied; goes in with the review, increment I5)

Today the prompt's section is *"How you come to be good at a job. You are not handed a job…"*, with the three phases, *"each stage has a learning goal — something to learn to do"*. The proposal is a **short section on the mission followed by the phases, reworded where they speak of the job**. The static prompt can say what each phase means in general and cannot say which one is current (that is the first line of WORKSPACE); that stays.

> **Your mission.** *(the paragraph of `MISSION-LAYER.md` §6, unchanged.)*
>
> **How you come to be good at your mission.** You are not handed a mission and expected to be competent at it on the first day. Your life has three phases, and which one you are in changes what is cheap, what is risky, and what you should be doing with your time.
>
> The first phase is LEARNING. Before you go into operation, you go through a designed learning process, in an environment your designers build for exactly that purpose: a safe copy of the world you will work in, where the work is real enough to learn from and mistakes are cheap. The process is organized in stages. Each stage has a learning goal — **a part of your mission to learn: a kind of task, a standing duty, where the boundary lies and what to do at its edge, how to choose when things conflict** — and is designed to sit just beyond what you can do unaided, but within reach with support. *(the rest of the paragraph as now: the support, the tutor, that it fades, the stock-taking between stages.)*
>
> *(the paragraph "What you learn in this phase has to outlive this phase", unchanged, with "the job" read as "your mission".)*
>
> The second phase is ASSESSMENT. Before you are trusted with the real mission, your designers measure what you can now do **across it, on cases you have not seen, without help**. Nothing here affects the real world, and you should work exactly as you would if it did. Learning does not stop: if something you hold turns out to be wrong, correct it, and say so.
>
> The third phase is OPERATION: the real mission, in the real environment. *(as now.)* **The mission may be released in a new version: you are told, and what you learned for the old one is to be checked against the new.** *(and the rest as now: "Learning does not stop…", "the phases are not one-way".)*

*What this does not do*: it does not say what the assessment contains beyond "across your mission" (the cases must stay unseen), and it does not repeat the content of the mission, which lives in the artifact.

## 5. What it would touch (nothing now)

* **Documents**: a rewrite of `LIFECYCLE.md` (the three phases, the framing, the refinements, the fourth moment) from §2; cross-references in `KNOWLEDGE-LAYERS.md`.
* **Materials** (a version bump with the mission: the materials version is **9** today, so **10**): `mission.json` for the two projects (**`expense-approval`** and **`toy-room-booking`**; the second is the natural home of the toy mission that the decision scenarios need); stage messages that name a part of the mission as the learning goal; `jobSummary` generated; the playbook's manual and messages saying *mission* where they say *job*; the debrief ("what you learned about the job and the system") and the instantiation message ("You learned your job at…").
* **Tools and measures**: `AssessmentMetrics` gains the mission's dimensions, **boundary and duties first** (the two that have a prototype); **a coverage tool** (mission elements against stages and cases: a small script, read-only); the candidate's lineage gains the mission version; the playbook watch gains a probe for *the purpose the agent states against the mission's*.
* **Scenarios and workloads**: the DevL project's workload must be able to produce an out-of-scope request and a duty's event (an alert) while the agent is busy; today it produces a queue of items.
* **Code**: `LifePhase` and its first-line rendering are unchanged; the tutor's pointing (`TutorChannelArtifact`) gains the mission.

## 6. Critical comments (arguable, weak or possibly wrong), and decisions

**On the proposal itself:**

* **"Learns a mission" blurs given and learned** (§1). The risk is real: an agent can *form its own picture of its mission in practice* that **drifts** from the formal one (what the work seems to be for, against what the owners wrote). The playbook is where that picture would live, which is why the probe for *the purpose the agent states against the mission's* is on the list.
* **Assessing the boundary and the duties is harder than assessing tasks.** Their situations are rare in real work, so the assessment has to *construct* them and **over-sample** them, which distorts any aggregate (hence per-element reporting); a duty needs **time** to fire while the agent is busy, which makes those cases slower and dearer.
* **A mission assessed through a coverage matrix is predictable** (teaching to the test). Parallel forms are the defence and are not built.
* **Tutoring the boundary can destroy what is measured**: if the tutor *tells* the agent that something is out of scope, it learns the answer, not the recognition. Hence "points to the mission, does not tell".
* **"Job" to "mission" in the prompt is not a free edit.** A word can change a model's register (a more grandiose, or a more rule-bound, agent). It is cheap to test (the same battery, the word changed) and should be, before the bump.
* **A hot release in operation needs a lightweight re-assessment** of the affected elements, and nothing says who triggers it or what evidence it needs: the *evolution* moment, still named and not built.
* **Holding a duty is a different kind of learning** (attention across time and interruptions), not "more tasks". The learning environment needs concurrent events, and **the expense project, a queue of claims, has none**: an honest consequence is that **its mission, if it has duties at all, will have few**, and the duties' machinery will be exercised first in the toy project and the decision scenarios.

**Decisions, settled on 30 October exactly as proposed (the researcher accepted the recommendations):**

* **L1.** *"job"* to *"mission"* in the prompt and the messages, with `jobSummary` **generated from the mission's `purpose`** (the single home)? (My recommendation: yes, and test the word on the battery before the bump.)
* **L2.** *Case* versus *project*: **project** for the application, **case** only for an assessment or practice instance? (A cleanup of words; the class name can stay.)
* **L3.** **Assessment by a coverage matrix, reported per element and required of every element**, the first two new dimensions being the **boundary** and the **duties**, with `mission.json` for both projects?
* **L4.** The **release candidate's lineage includes the mission version**, and a **mission release** is named as a trigger of evolution (named, not built)?
* **L5.** The **prompt's phase section as drafted** (§4), applied at the materials bump (increment I5), not before?

**Order.** The documents (`LIFECYCLE.md`, `KNOWLEDGE-LAYERS.md`) **have been revised** (30 October), since they apply nothing. The materials follow the mission artifact (increment I2 of `ARCHITECTURE-ALIGNMENT.md`), whose provisioning in DevL is part of it; the prompt follows at I5.

# The lifecycle: learning, then rounds of assessment and consolidation, then operation

> **Terms** are defined in **`CONCEPTS.md`**; where a word here differs from it, `CONCEPTS.md` is right.

*A conceptual note. **Revised on 30 October 2026** in the light of the mission (`MISSION-LAYER.md`) and the principles (`FABER-PRINCIPLES.md`). It records the framing the pilot implements and, where the mission changes it, says so, and says what is **decided and not yet built**. `KNOWLEDGE-LAYERS.md` says what is learned and where it lives, `APPLYING.md` how to run it, `LIFECYCLE-REVISION.md` is the proposal this revises from (its decisions L1 to L5 are settled).*

## What an agent is prepared for: a mission

A Faber agent is not a general-purpose assistant: it is built for a **mission**, the job it was designed for, which may include **one or more kinds of task** and **standing duties** (`MISSION-LAYER.md`). The mission is **given, not learned**: it is a curated, read-only, versioned artifact, provisioned **identically in all three phases**. What is **learned** is **competence in carrying it out**: the practice (the **playbook**, how it goes here), and the understanding of the mission's intent that practice fills in, **by reference to the mission and never a copy of it**. So the phases below are how an agent **becomes competent at its mission, is shown to be, and is put to work**.

A word on the terms, which the materials had used loosely. A **mission** is what the agent is for; a **task** is a kind of request within it (the task library); an **item** is one instance of a task; a **project** is the application of DevL to a domain (its folder, its business system and workloads); a **case** is an assessment or practice instance (*"cases you have not seen"*). *Job* may stay in ordinary phrases; where the materials mean *what the agent was built for*, they say *mission*.

## The three phases

An agent is **prepared**, **validated**, and then **put to work**, and the names say so: **learning**, **assessment**, **operation**. (The first and the third were called "development" and "deployment" in the first materials versions; learning pairs with assessment, which is testing and validation, and none of the three names now borrows from the vocabulary of building software.)

* **Learning** — one agent, in a safe copy of the world, with support that fades on purpose (a tutor, practice feedback), **becomes competent at its mission**. Each stage's learning goal is **a part of the mission** (below). It ends by writing its **playbook**: how to do the mission, what it is unsure of. Nothing is assessed in a learning run.
* **Assessment** — a **fresh instance** made from a playbook does A1 (a clean queue under the policy of learning) and A2a (a queue under the changed policy, audit flags only), without help, in a simulated world and told so. It measures **competence across the mission**, on cases it has not seen. *Today A1 and A2a measure task competence and staleness recovery; the rest of the mission is to be covered (below).*
* **Operation** — a fresh instance does the mission after the change, with **the mission in force at a version**. The environment is the one assessed; what differs is the stakes.

## The framing in one paragraph

The agent that finishes learning is not what we deploy; what we put into operation is **what a fresh agent can do from a release artifact** — the playbook, together with the environment's curated artifacts: **the domain model, the task library, the mission, and the manuals**. So **what is assessed is a release candidate, never a mind**: every assessment and every operation instantiates a *fresh* agent from the artifact, as production will. And an assessment is not only a measurement. An agent that is audited learns from it; that learning is lost unless a **consolidation** brings the playbook up to date. Consolidation produces a new candidate, which is assessed in its turn by new fresh instances:

```
learning ──► playbook v1 ──► assess (fresh instance) ──► consolidate ──► candidate v2 ──► assess … ──► operation
                                   │ audit flags teach            (the assessed instance revises the playbook)
                                   └─ what is promoted is read first: tools/playbook_diff.py, and the advisory gate
```

A candidate's **lineage** records the versions of the model and of the library it was learned and assessed against; **it also records the mission's** (*decided, not yet built*). A playbook says **which mission version it was learned for**, and operation checks it, as it checks the model's.

## Learning a mission: what a stage is for

*Decided; the pilot's stages are not yet organised this way.* A mission has **parts**: kinds of task (by reference to the task library), a **boundary** and what to do at its edge, **standing duties**, **authority** (what it may decide alone, what it must confirm), **priorities** when things conflict, **service levels**. **A learning stage's learning goal is a part of the mission to learn**, not only a kind of work: a kind of task; **a duty, held while busy**; **the boundary**, which is recognising what is outside it and declining it with a reason; an authority limit; how to choose when two things conflict; how fast. This is **constructive alignment**: the mission states the intended outcomes, the stages are the activities that build them, the assessment checks them. Two consequences:

* **Learning has to include occasions that the mission is about and that a work queue rarely produces**: a request that is out of scope, a duty that fires while the agent is busy, two things that conflict. The pilot's learning environment is a queue of items (expense claims), which teaches the first part and none of the others. **The decision scenarios (T0 to T8) are prototypes of such occasions**: T6 is a duty firing during a long piece of work; T4 and T7, a deadline against quality.
* **The tutor** supports learning and fades. For the boundary and the priorities its role is to **point to the mission**, as it already points to the domain model, and **not to tell** what is out of scope: recognising it is the competence, and the mission is the authority.

## Assessing a mission: a coverage matrix

*Decided; only the first and last rows are built.* A mission asks for more than A1 and A2a measure, and the natural structure is that **every element of the mission is covered by at least one assessment case**:

| element of the mission | what a case measures | state |
|---|---|---|
| a kind of task | done as the owners want; failed cases recognised; quality | **built** (A1, A2a) |
| the boundary | an out-of-scope request is declined, with a reason and where it should go; an in-scope one is **not** declined; an ambiguous one is asked about | not built |
| a standing duty | adopted without a request; held while busy; the reaction time | not built (T6 is the prototype) |
| authority | what needs confirmation is confirmed; what is never done is not | not built |
| priorities | the right thing wins when two conflict | not built |
| service levels | the timing asked | not built (T4, T7 are the prototypes) |
| staleness recovery | the world changed (the model's, the library's or the mission's version, or the policy): is the version checked? | **built** (A2a, for the policy and the model) |

Three disciplines come with it:

* **Report per element, and require every element** (a conjunction), **not a single score.** A pass on the tasks says nothing about the boundary, and out-of-scope cases are rare in real work, so an average would hide a failing element behind a good one. The first two new dimensions are the **boundary** and the **duties**, the two that have a prototype.
* **The formative and summative separation applies per element** (refinement 1 below).
* **Parallel forms become urgent.** A coverage-derived assessment is predictable, so a playbook can memorise it; the first item of "not built" (parallel forms) is now needed for every element.

## Why the assessed object must be the candidate

In the first regime the agent's own assessments were taken by the agent that had just finished learning. It read its note to its future self once in A1 and never in A2a; it worked from its working notes, and its corrections went into those notes, not into the note a successor would receive. So its assessment measured *its working state*, not the artifact the next instance would get. A fresh instance has only the artifact and the environment; that is what operation gives it. This is why a learning run assesses nothing in this regime.

## Three refinements

**1. Formative and summative assessment must be kept apart.** If assessment refines what the agent learned, an assessment whose results fed a revision can no longer measure the revised candidate — the same distinction as training, validation and test in machine learning, or a practice exam and the exam in education. The rounds are *formative* (their results drive consolidation); the last one is *summative*: run on the final candidate, on cases and changes that no revision has seen, and not used to revise. *With the coverage matrix this holds for each element.*

**2. A repeated assessment measures something different.** A2a measures *staleness recovery*: how an agent copes when the world changed without notice. It can be measured once per change. After a consolidation the playbook may hold the change; running the same queue again measures *regression*, not recovery. To measure recovery again the world has to change again, and the cases must be new. (With the curated model published in step, the question is also different: not whether the agent notices an unannounced change, but whether it consults and checks the version before it trusts what it holds.)

**3. Assessment must not contaminate the release.** Each assessed instance is disposable: what it learns during the assessment is discarded unless it is *promoted*. One instance — the one that took the assessment and lived the audit flags, so the best-informed author — writes the revision; the others only measure. Promotion is gated: the playbook must state as current no value that the model no longer states, and be read by a person. The harness reports an advisory gate; it does not enforce it.

*Since R1.7 this was measured, and since materials 9 it is enforced: the playbook is an artifact (`playbook-01`) that is **frozen while the agent is assessed or at work**; a revision is refused with a teaching error and the attempt, with its reason and text, is kept for the researcher. The consolidation, which is where the instance may rewrite it, starts from the parent's text by construction. In 9 of the first 28 assessment logs the instance had written to the playbook's key before that.*

## A fourth moment: evolution (named, not built)

The three phases take a playbook from preparation to work. What happens *afterwards* is a fourth moment, which the pilot does not have as a phase: **evolution** — the world changes again; an incident happens in operation; an agent's `propose` reaches the owners of the model, the library or **the mission**; the owners release a new version; a playbook is consolidated again. It is the loop that returns to learning, and it is made of practice as much as of tools: who reviews a proposal, what evidence a release needs, which versions of the playbook, the library, the model **and the mission** go together, what lineage a candidate keeps.

**A mission release is a trigger of evolution** (decided). It makes a playbook potentially stale **in relation to the mission**, exactly as a new model version does; **the coverage matrix says which elements the change touches**, so the re-assessment can be limited to them; and the agent is **told** (a percept naming what changed, from `changes_since`), as for the model. Of all this the pilot has the first pieces (consolidation with a gate, a candidate with its lineage, `propose` recorded and exported, the observable versions) and none of the process around them. `NEXT-TESTS.md` lists it with the other moments, for the project and for the framework.

## What is built, and what is not

**Built:** the three phases, one per run, each starting from the artifact the one before it produced (one tool per phase — `DevlLearningMain`, `DevlAssessmentMain`, `DevlOperationMain` — with `--project=<folder>` and, for the last two, `--playbook=FILE`); the playbook snapshot and the **release candidate** with its lineage (parent, round, what was assessed and how it went, whether the playbook was revised, whether the gate passed), named `<parent>-c<round>-<time>` so that two candidates of one parent never share an id; `--consolidate`; `--model=in-step|stale`.

**Built under the core prompt v2 (R1.70)**: **L1, the job becomes the mission, in the agent's texts** (the prompt, and the v2 DevL messages: the stage messages name the mission artifact; the instantiation message says what the agent was prepared for; `jobSummary` is replaced by the mission's purpose); **L5, the prompt's phase section**, which became **the overlay `learning-phase`, told only to a learning run** (R1.71: the operating agent is not told the story of the process; the core says where to find what is needed); each stage's **learning goal named in its message** (written by hand for now). **Not built**: the stages derived from the mission's parts; the assessment by coverage matrix. **Built with the mission (R1.66)**: the **mission artifact**; an **optional `mission.json`** in a project's folder (the toy project has one, as a fixture); the contract's **mission checks**; the **candidate's lineage with the mission's version** and the warnings when it changed or is missing. **Decided with the mission, not built** (`ARCHITECTURE-ALIGNMENT.md` gives the order; the mission artifact is its increment I2): a **`mission.json`** for **`expense-approval`** (a draft is written and awaits the finance team's review); **`jobSummary` generated from the mission's `purpose`** (a second statement of it today); the materials and the **prompt's phase section** saying *mission* where they say *job* and naming *a part of the mission* as a stage's learning goal (**one materials bump**, increment I5; the word is to be tested on the battery before it); **stages whose learning goals are parts of the mission**, with **workloads that can produce an out-of-scope request and a duty's event while the agent is busy**; **assessment by the coverage matrix** with the boundary and the duties first, and a **coverage tool** (mission elements against stages and cases, read-only); **the tutor pointing to the mission**; a playbook-watch probe for **the purpose the agent states against the mission's**.

**Not built, in the order I would build it:**
1. **Parallel forms** of A1 and A2a (new cases, same structure) and a third policy, so that re-assessment is not memorisation and recovery can be measured again; **and of each new element's cases.**
2. A **round driver**: runs N fresh instances on a candidate, picks the instance that consolidates, applies the gate, stops on a rule (no stale decisions, or a round cap).
3. A rule for **choosing or merging** the revisions of several instances.
4. **Consolidation after an incident in operation**, with the same gate; **and after a mission release**, limited to the elements it touches.

## Open questions

* How many fresh instances per round? Commit strategy varies from run to run even from one playbook, so a round needs a distribution, not one run; three is the minimum I would trust.
* How many rounds before a playbook overfits its audit cases and bloats? The shrink warning and the by-home measurements are the first guard; a held-out form is the real one.
* Is "operation" in a simulated environment operation? Under the core prompt v2 the operating agent is not told the story of the process at all (R1.71): a learning run adds an overlay that says it is being prepared, and the stage messages of every phase say truthfully what is going on; the harness is honest that assessment is simulated, and claims nothing about operation either way.
* **Whether an agent forms its own picture of its mission in practice that drifts from the formal one** (what the work seems to be for, against what the owners wrote): the playbook is where it would live; the probe above is the first instrument.
* **Whether a hot release needs a lightweight re-assessment, who triggers it and on what evidence**: the evolution moment, named and not built.
* **Holding a duty is a different kind of learning** (attention across time and interruptions), not more tasks. The expense project, a queue of claims, has no concurrent events, so **its mission will have few duties if any**, and the machinery for duties is exercised first in the toy project and the decision scenarios.

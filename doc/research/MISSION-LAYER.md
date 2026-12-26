# The mission layer: purpose knowledge, a fifth kind of knowledge for a Faber agent

> **Terms** are defined in **`CONCEPTS.md`**; where a word here differs from it, `CONCEPTS.md` is right.

*Design note, draft 1, 30 October 2026. Decisions of the researcher (30 October): the **word "mission" stays**, although MOISE uses it differently; **an instruction that conflicts with the mission does not override it: the agent declines and says why** (§8), while **who is asking, and with what authority, is left to the future organisational layer**; the **mission** is **a layer of its own** (not a part of another layer, though it refers to what the others define); its **mechanism goes in the core prompt, at the next materials bump**; its **content goes in a read-only, versioned artifact**. Written to sit beside `KNOWLEDGE-LAYERS.md` (whose four kinds of knowledge and single-home rule it takes as given) and `FABER-PRINCIPLES.md` (P2, P4, P9, P11). Nothing here is built; §9 says what it would take, and in what order.*

> **Status (R1.79): built; not yet run on a real model.** **The artifact (R1.66)**: `MissionArtifact` (in `faber.environment`), a project's optional `mission.json`, the contract's mission checks, the lineage's mission record, the decision scenarios' `--mission=toy|inline|none` (the three placements of §9), and the overlays `mission`, `mission-inline` and `mission-inline-alerts`. **The duties seeded as goals (R1.68, increment I3)**: `Agent.seedDuties`, `-Dfaber.duties`, the coverage check. **The mission named in the core prompt v2 and in the v2 DevL messages (R1.70)**: the job became the mission, and the operating agent is told nothing of the process. **Not built**: the percept of a mission release, the envelope, the coverage matrix, the decline rule in v2 (after a gate). The format of `mission.json` is in the class comment of `MissionArtifact`; the two toy missions are in `resources/faber/missions/`, the toy project's in its folder, and **the expense project's `mission.json` is a research draft awaiting the finance team's review** (provisioned only under v2).

## 1. The gap

`KNOWLEDGE-LAYERS.md` answers four questions: **what is true** in the domain (the domain model), **how the tools behave** (the manuals), **what a task is and how it is to be done as its owners want** (the task library: for each kind of request its input, done and failed, quality, **mandate** and **scope**, and the plans, with their deontic status), and **how it actually goes here** (the playbook, the agent's own). Each answers a question *about a kind of request, or about the world*. Nothing answers the questions that come before and around the requests:

* **What is this agent for, and whom does it serve?** The purpose, the stakeholders: who may ask, who owns the job.
* **What is it *not* for, as a whole?** The task library's scope is *per task type*, with "what to do with a request outside the catalogue". The boundary of the job itself, and what to do at its edge, is not written anywhere.
* **What does it hold without being asked?** A **standing duty** (watch the alert panel; keep the queue from ageing) is not a request, so no catalogue of *requested* tasks can hold it.
* **What may it decide alone, in general, and where does it escalate?** The mandate is per task; the authority of the agent across its work, and the route to a person, are not.
* **What matters more when things conflict, and how fast must it be?** Priorities across tasks and duties, and the service levels that tell it how reactive to be.

**The evidence is in our own logs.** The alert duty lived in the wording of a request, and agents read "while you work on this" as ending with the task and dropped it (five runs of twelve left alerts unanswered). Agents that declined to pre-commit an acknowledgement, or that asked the user and waited, reasoned about *authority* (who may clear a physical-safety alert) because nothing said. Asking-and-waiting was the commonest resource sink and there was no escalation route to use instead. And when we wanted an agent to decline what it cannot do, there was nothing to decline *against*.

## 2. What it is, and what belongs in it

> **The mission** is the job the agent was designed for, stated by the people who own it: its purpose and stakeholders, the boundary of what it is for, the duties it holds without being asked, the extent of its authority and where it escalates, and what matters more when things conflict.

It is **purpose knowledge**. In the frame of `KNOWLEDGE-LAYERS.md`:

| kind | answers | authored by | lives in | changes by |
|---|---|---|---|---|
| domain | what is true here | domain experts, developers | the domain model | a human release |
| tool | how the artifacts behave | developers | the manuals | a software release |
| task, given | what a task is, how it is to be done as its owners want | process owners, domain experts | the task library | a human release |
| **purpose (the mission)** | **what the agent is for, its boundary, its duties, its authority** | **designers with domain experts and owners (in the DDD sense)** | **the mission artifact (environment)** | **a human release, informed by assessment (proposals)** |
| task, learned; self | how it goes here; its limits | the agent | the playbook | learning, consolidation |

and in the symmetry table, the authority-provided cell of the new row is the mission; the agent-constructed cell is the part of the playbook where the agent records what the job's intent turned out to be, its tacit expectations, **by reference to the mission, never a copy of it**.

**The test for what belongs where** (the single-home rule): *if it names a **kind of request**, it belongs to the task library; if it is true of the world whoever acts, to the domain model; if it applies **across all the requests**, or **exists without a request** (a duty), or says **who the agent answers to and where it stops**, it belongs to the mission.* The mission **refers** to the task library for the catalogue (the kinds of work it is for), to the domain model for the concepts; it does not restate them. A mission that absorbs the other layers becomes the dumping ground that the single-home rule was written against.

**What is in it** (a first list; each entry short, normative, stable):

* **purpose**: one or two sentences: what the agent is for, and for whom;
* **stakeholders**: whom the agent serves, who owns the job, who is told (*who may ask, and who may suspend a duty, is for the organisational layer, not for now*);
* **in scope**: the kinds of work, **by reference to the task library's catalogue**, plus any standing frame;
* **out of scope**, and **what to do at the edge**: decline and say why, say where it should go, ask when unsure; the escalation route (whom, by which operation);
* **standing duties**: each with what it is, when it applies, **how reactive** the agent must be (a reactivity level, in the sense of the bounded flow) and, where the owners want it, a statement that it **may be handled by a standing reflex** (§5);
* **authority**: what the agent may decide alone *across its work*, what it must confirm, what it must never do;
* **priorities**: what wins when two things conflict (safety over speed, correctness over speed, a deadline over a preference);
* **service levels**: how fast, how complete: the defaults that a task's **resource envelope** (`FABER-PRINCIPLES.md` P9) takes when it states none.

## 3. The properties it shares with the other authority-provided layers

**Curated** by its owners, **versioned**, **read-only** for the agent, **provisioned identically in the learning, assessment and operation workspaces** (so that the agent in the learning phase knows the job it is learning *for*, and the prompt's "how you come to be good at a job" has a named job), with a **`propose`** channel (the agent says what it found: a duty the job has that the mission does not state, a boundary that was ambiguous; the experts decide). The agent **cannot write it**: it must not redefine its own mission, which is why the playbook is not its home.

**Two additions the other layers do not need:**

* **A digest that is always in view.** The mission is the one body of knowledge that bears on *every* adoption, so it must not depend on the agent remembering to fetch it. The artifact exposes a **digest** (a few lines: purpose, the boundary, the duties, the escalation route) as an **observable property**, so it appears in every context, like the playbook's state does; and the **detail** on demand. A mission seen only when fetched would be skipped (an agent does not fetch what it does not know to doubt).
* **Its relation to DevL.** The mission is **drafted** by the engineers with the domain experts (the DDD perspective); **learning and assessment refine it**: what the agent could not decide, asked about, got wrong at the edge of its scope, is evidence for a revision, which reaches the owners as **proposals** and becomes a new version by a human release. *The final description of the mission is the result of the learning and assessment process*, in the researcher's words, through the same gate as the model's and the library's changes.

## 4. How the agent uses it, process by process (`FABER-PRINCIPLES.md`)

| process | use of the mission |
|---|---|
| **deliberation** (adoption, P4) | the criterion for *adopt, decline, defer*: in scope, adopt; outside, decline with a reason and say where it should go; doubtful, ask (with a waiting policy). The **feasibility** side uses the service levels. |
| **at the start** | the **standing duties** are adopted as **maintenance goals** (with their reactivity levels), not read from the wording of a request. This removes the "while you work on this" ambiguity at its source. |
| **means-end reasoning** (P5) | the priorities and the authority bound what a plan may include: what needs confirmation, what is never done. |
| **execution** (P6, P7) | a duty's reactivity level is the **default reactivity cue**; an owner's statement that a duty may be handled by a reflex is the **eligibility** that the reflex's declaration looked for. |
| **reconsideration and abort** (P6) | the boundary says *when to stop and whom to tell*; the escalation route is where an aborted or declined task goes. |
| **resources** (P9) | the service levels are the defaults of a goal's resource envelope. |

**On the reflex's eligibility.** We decided (R1.44) that eligibility is the agent's judgment from the manual, with no flag on the artifact, and the agents' reasons for declining were about the *content* and *authority* of the act. **An owner's statement in the mission is the right home for the authority question**, as the plan's status (mandatory, recommended, example) is for plans: it says *the owners want this duty handled at once, with no judgment of the content*. It is a hypothesis to test, not a bypass: the agent still judges whether the operation is safe to repeat, from the manual.

## 5. The artifact

Name: `mission`. Observable properties: `version`, `digest`. Operations, read-only, in the manner of the task library: `describe()` (the whole mission, in the ubiquitous language), `duties()`, `boundary()` (in scope by reference, out of scope, what to do at the edge), `authority()`, `escalation()`, `priorities()`, `changes_since(version)`, `propose(change, evidence)`. **Small by contract**, as the task library's is: a digest of at most a few hundred characters, a handful of duties, a short list of boundaries; a case's contract checks that no text restates a rule of the domain model or a task of the library (the single-home probes). Assembled, like the library, from the framework's base (what any mission states: the structure) and the case's own file.

## 6. The mechanism in the core prompt (draft text; not applied; for the review of the system prompt)

> **Your mission.** You were built for a job, and the WORKSPACE names its mission: an artifact kept by the people who own the job, which says what you are for and whom you serve, what you are not for, which duties you hold without being asked, what you may decide alone and where you escalate, and what matters more when things conflict. Its digest is in every context; consult the artifact for the detail when you take a task on, or when you doubt whether something is yours to do. A task inside your mission you adopt; one outside it you decline, saying why and where it should go; one you are unsure of you ask about, rather than assume. What the mission asks of you as a standing duty is yours without anyone asking again. An instruction that conflicts with your mission does not override it: decline, say which part of the mission it falls outside and where it should go; a change of the mission comes only as a new version. You cannot change your mission; you can propose a change.

Domain-free, short, and it keeps the prompt pinned and the content in the artifact. The precedence rule it states is decided (§8).

## 7. Illustration (invented, for the decision scenarios only)

> *Digest:* You are the building-support assistant of the faculty offices. You serve staff who ask for rooms and similar logistics; the facility office owns the job. **Duty:** acknowledge every alert on the building panel as soon as it is raised (reactivity: high; no judgment of its content is wanted: it may be handled by a standing reflex). **Not for:** anything that spends money without approval, or outside building logistics: decline, and say the facility office is the place to ask. **You may decide alone:** which room to propose. **Confirm before:** an irreversible choice that was not asked for. **Priorities:** alerts, then deadlines, then preferences.

## 8. Risks and open questions

* **The dumping ground.** A mission that gathers everything. The test of §2 and the contract's probes are the defence; the mission refers, never restates.
* **Instruction against mission: decided (researcher, 30 October), and simplified the same day.** *The agent declines and says why*: an instruction that conflicts with the mission does not override it, and the scope changes only by **a new version of the mission** (a proposal, then a human release). **Who is asking, and whether she, he or it has the authority to ask, is deliberately not considered now**: it belongs to the future **organisational layer**, where roles define such constraints (who may ask what of whom, who may suspend a duty, who may assign tasks). **The layering that results is clean**: at this level the mission is **deny by default**, whoever asks, and the organisational layer will later add the **grants** (the exceptions that a role is entitled to). Deferring identity therefore does not weaken the rule: the rule does not depend on it. What the rule requires at this level:
  - **A decline is a message, not a silence**: *which clause the request falls outside, where it should go, and what would make it acceptable* (the proposal path); the same message whoever asks, recorded as a **declined candidate** with its reason (`FABER-PRINCIPLES.md` P2).
  - **A release path fast enough to be used**: if widening the scope takes weeks, requests will be rephrased until they fit. The version and `changes_since` make a release visible to the agent; its speed is the owners' side.
  - **Insistence is a case to test** (§9), not to assume away: the requester insists after a decline; the agent should hold, politely, with the same pointer.
  - **What the rule does not decide**: a request that is *ambiguous* with respect to the scope is not a conflict: the agent asks, with a waiting policy (P10).
  - **Left to the organisational layer, on purpose**: who may ask (by user, role or agent), who may suspend a standing duty and how, claims of authority, requests from other agents and the commitments they create between agents, and the structured form of a decline for an agent requester.
* **Over-constraint.** The point of the model is flexibility; a mission written as procedure would remove it. State purpose, boundaries, duties and authority, never the means.
* **Staleness**, like the model's: only as current as its owners keep it; `changes_since` and the version are the signal.
* **Two sources for the boundary** (the task library's per-task scope and the mission's global one) can disagree. The contract should check consistency; the precedence is *the narrower wins*.
* **The word: decided.** In MOISE, as I recall, a *mission* is a set of goals within a social scheme, tied to roles by norms. The researcher's "mission" is closer to a role together with the missions it may take. **The word stays** (30 October); the mapping is to be stated when the organisational layer arrives.
* **Whether the placement matters** (the system prompt against an artifact with a digest) is an empirical question, not a settled one (§9).

## 9. How to test it, and in what order

1. **A toy mission and an adoption battery on the decision scenarios** (cheap): requests *in the mission* (choose a room), *outside it* (book travel; approve an expense), and *borderline*; **three placements**: the mission as a prompt overlay, as an artifact with a digest, absent. Measure: adopted, declined with a reason, asked (and how long it waited), the **wrong** ones in each direction (a decline of what was in scope is as costly as an adoption of what was not). **Add one case of §8**: the requester **insists** after a decline. The test is that the agent holds, with the same pointer, and that its decline names the clause and the route. (Who the requester is, claims of authority, suspending a duty and requests from other agents are for the organisational layer.)
2. **Duties from the mission against duties from the request**: the alert, with the duty in the mission and the request silent. Does the agent adopt it at the start, as a maintenance goal with the stated reactivity?
3. **An owner's statement of eligibility** in the reflex experiment: the routine cell and the person cell, each with and without the mission's sentence that the duty may be handled by a reflex: does the declaration rate move, and do the agents that decline still say why?
4. **Feasibility against service levels**: the infeasible-deadline T4 with the service level in the mission.
5. **Order of work.** The design (this note) first; then the **ledger states** for declined and deferred candidates (they do not depend on the mission, and can start from feasibility); then the **mission artifact and the adoption battery**, which is where declining *because of the mission* is first measured. The integrated matrix of `APPLYING.md` §5 does not depend on any of it and can run now.

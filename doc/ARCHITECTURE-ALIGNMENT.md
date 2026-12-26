# ARCHITECTURE-ALIGNMENT — bringing the code and the system prompt in line with FABER-PRINCIPLES.md and MISSION-LAYER.md

> **Terms** are defined in **`CONCEPTS.md`**; where a word here differs from it, `CONCEPTS.md` is right.

*Plan, draft 1, 30 October 2026. A proposal for the researcher's reasoning, **not a build**: nothing in it is implemented. It rests on a reading of the code as it stands (§1), proposes the structures related to the mission (§2) and the other changes the principles ask for (§3), orders them in increments with their tests (§4), and lists the decisions needed (§6). The numbers P1–P12 and C1–C12 are those of `FABER-PRINCIPLES.md`.*

---

## Status of the increments (updated as they are built)

| increment | state |
|---|---|
| **I1** candidates, reasons, the CANDIDATES block, the checks; **I1b** the reflex's loose ends | **built, behind `-Dfaber.candidates` / `--candidates`** (R1.65); scripted tests pass; **not yet run on a real model** |
| **I2** the mission artifact, its data and contract, provisioning in a DevL project and in the decision scenarios, the overlays | **built** (R1.66): `MissionArtifact`, `mission.json`, the contract, the lineage, `--mission=toy|inline|none`; **not yet run on a real model** |
| **I3** duties seeded as goals, with a coverage check | **built** (R1.68), behind `-Dfaber.duties`, implied by the core prompt v2; not yet run on a real model |
| **I5a** the prompt restructured: **the core prompt v2** (an operational core in one vocabulary, the process story only in a learning overlay, a v2 set of DevL messages, materials 10 in a v2 run, **concepts first, then details**, the flat order kept as v2a) | **built** (R1.68 to R1.78, `PROMPT-V2.md`); **not yet run on a real model** (the first smoke run, R1.79, failed on a rejected key) |
| **I5b** the materials bump: v2 as the default, the first core's messages retired | **decided**, after the tests |
| **I4** the plan minimum, the envelope, the waiting policy | not started |

> **Decided (30 October, R1.69): the decline question is out of the core prompt v2 until behaviour with normal requests is good** (`PROMPT-V2.md` §9). The I1 machinery stays built behind its flag.

## 0. The shape of the change

Three kinds of change, with different risks:

* **Structural** (the ledgers, the protocol, a new artifact): additive, and behind a flag until validated, as the clock, the reasoning steps and the reflex have been. With the flags off nothing changes: that is what keeps the older scenarios comparable (`REFLEX-MODEL.md` §13).
* **Provisioning** (what an agent is given: the mission artifact, seeded duties): data-driven, per case; absent means as before.
* **The system prompt**: described last (§4, I5), because the prompt must describe a protocol that exists and has been seen to work. Until then each new part reaches the agent as an **overlay**, as the others do, and one **materials bump** folds in what the experiments support.

## 1. The principles against the code (gap analysis)

| principle | what the code has now | what is missing | increment |
|---|---|---|---|
| **P1** task-driven | `SeedGoal` (id and description only, **by a deliberate commitment**: the assigner's description must be clear enough to need no injected kind or plan); `GoalKind` (achievement, maintenance, to-be-decided) | exactly **one** seed goal: no place for goals that come from the mission | I3 |
| **P2** candidates | `GoalStatus` is `ONGOING, ACHIEVED, DROPPED`; the model can write only `achieved` or `dropped`; `dropped` carries **no reason** | **declined** and **deferred** states; a **reason** (and where it should go); a candidate list in the context; "no silent drop" | I1 |
| **P3** intention = commitment | `Intention` (plan, trigger, reactivity, reasoning); pending triggers; reflexes | commitment as a *filter* of what is considered is not checked (and need not be, now) | – |
| **P4** deliberation = adoption | nothing structural; the agent's first cycle with a task | the **mission** to adopt against (I2), a **decline** to say (I1), **feasibility** information (I4) | I1, I2, I4 |
| **P5** plan | `plan` as free text, the working record | a **minimum content**: how success and failure are recognised, a resource expectation. Stopping rules are written in **0** of the plans of every T4–T6 batch | I4 |
| **P6** execution, abort | plan revision; sub-goals; `dropped`; reasoning steps (`--bounded-flow`) | abort **with a reason, told to whoever assigned the task**; task against duty is covered by `GoalKind` | I1 |
| **P7** reactivity by cost | levels 0 to 2 built (forced observation, trigger, reflex); level 3 (interrupt) specified | the reflex's tuple **not in the trace**; `checkTriggerFidelity()` unaware of reflexes; no notice when a reflex-bearing trigger is replaced (`REFLEX-MODEL.md` §13) | I1b |
| **P8, P9** resources | the harness clock; call limits; the reactivity cue (the first field of an envelope) | an **envelope** on a goal (deadline, expectation); soft bounds; service levels as defaults | I4 |
| **P10** attention | one cycle at a time; alarms; `WAIT` | a **waiting policy**: how long it expects to wait, what by default; an overdue notice | I4 |
| **P11** DevL and the mission | task library, domain model, playbook as artifacts, provisioned per phase from `projects/<project>/` | the **mission** artifact, its case file, its contract probes, its place in the messages | I2 |
| **P12** invariants | no silent action (reflex notices); atomic cycles; WF and coherence checks; `record-what-arrives` as an overlay | **no silent drop**; commitments honoured **or released with a reason**; the overlays folded into the core | I1, I3, I5 |

**The facts the plan leans on.** (a) The WORKSPACE block already renders, **every cycle**, the current properties of each *observed* artifact; the playbook's state reaches the agent that way. So **a mission artifact whose `digest` is an observable property and which is observed from the start is "always in view" with no new rendering code.** (b) The task library is built from a framework base file plus the case's own file (`projects/<project>/task-library.json`), loaded by `CaseData`, provisioned in `DevlSession`, and checked by `CaseContract`: the mission can follow the same path. (c) Ledger and protocol are small: `PlanResult.IntentionEntry` (nine fields), `GoalLedger` and `IntentionLedger`, `TupleExtractor`, `WellFormedness`, `Coherence`.

## 2. The structures for the mission

### 2.1 The artifact: `MissionArtifact`

**Where it lives.** In `faber.environment`, beside the other environment artifacts, **not** in `faber.devl`: the mission is a layer of the framework (any deployed agent has one), and the decision scenarios and the DevL cases both provision it. The DevL case supplies its content from its project folder.

**What it is.** Curated, versioned, read-only, with a `propose` channel, as the task library is (`MISSION-LAYER.md` §3 and §5). Observable properties: **`version`** and **`digest`**. Operations: `describe()`, `duties()`, `boundary()`, `authority()`, `escalation()`, `priorities()`, `service_levels()`, `changes_since(version)`, `propose(change, evidence)`. Who may ask and who may suspend a duty are **not** in it (deferred to the organisational layer, R1.56).

**Its data**, `mission.json` in the project folder, **structured** so that the digest can be generated and the contract can probe it:

```json
{ "version": "1",
  "purpose": "…one or two sentences…",
  "serves": ["…"], "owner": "…", "told": ["…"],
  "in_scope": [ { "task": "<id in the task library>" }, { "frame": "…a standing frame, in words…" } ],
  "out_of_scope": [ { "what": "…", "at_the_edge": "decline, say why, and where it should go", "route": "…" } ],
  "duties": [ { "id": "watch-alerts", "text": "…", "when": "…", "reactivity": "high", "handling": "reflex_ok" } ],
  "authority": { "alone": ["…"], "confirm_before": ["…"], "never": ["…"] },
  "priorities": ["…"],
  "service_levels": [ { "what": "…", "within": "…" } ] }
```

* **The digest is generated, not authored**: purpose, the boundary in one line, the duty ids with their reactivity, the escalation route. **A contract limit** (about 800 characters): a longer one fails the case, because what is always in view must stay small.
* **`handling: reflex_ok`** (optional) is the owners' statement that a duty may be handled by a standing reflex (`MISSION-LAYER.md` §4): a *hypothesis to test*, not a bypass; the agent still judges safety from the manual.
* **`in_scope.task`** refers to the task library by id: the mission **refers** and never restates (the single-home rule).

**Contract (`CaseContract.missionProblems`).** Every `in_scope.task` exists in the library; no duty or boundary text restates a rule of the domain model (the existing rule probes); the digest is within the limit; each duty has a valid reactivity level; each `out_of_scope` entry has a route; and, where the library and the mission both bound a task, **the narrower wins** (a check, not a guess).

**Provisioning.** `CaseData.missionResource()` is **optional** (absent: no mission artifact, as now); `DevlSession` provisions `mission-01` next to the library, **observed from the start** (as `forceObserving` does for the user console), in every phase; the materials version counts it (currently **9**; the next is **10**). For the **decision scenarios**, `DelibScenario --mission=toy|none` provisions a toy mission (the illustration of `MISSION-LAYER.md` §7), which is what the placement experiment needs.

### 2.2 The duties

**Decision needed (D1).** A duty must become an intention without a request. Two ways:

* **A. Seeded by the harness**: at spawn, one goal per duty, **id and description only** (`duty-<id>`, the duty's text), exactly as the seed goal is; the agent writes the **kind** (maintenance, normally) and the **plan** and the **reactivity** in its first cycle. This **respects the seed-goal commitment** (the harness pre-decides neither kind nor plan), it is deterministic, and it makes "no silent drop" checkable. It generalises "exactly one seed goal" to "the request, and the duties". A provenance tag (`from the mission, version 1`) is shown with each in ONGOING INTENTIONS.
* **B. Adopted by the agent**, from the digest and the prompt paragraph ("what the mission asks of you as a standing duty is yours"). More faithful to the agent's authorship; but it can be forgotten (we have seen agents drop a standing duty), and nothing says it was adopted.

**My recommendation: A, with a coverage check.** After the first cycles, if a duty has no open goal and no decline, the harness says so in the context, as it does for an unaddressed trigger. When the mission's **version changes at runtime**, a percept names what changed (`changes_since`), new duties are seeded and removed ones are closed *with a notice*.

### 2.3 What the agent does with it (the prompt, later)

The mechanism is the paragraph drafted in `MISSION-LAYER.md` §6, in the core prompt at the bump; until then an **overlay `mission`** (behind a flag) carries it, which is also the **prompt placement** of the placement experiment (the artifact with a digest against the same content inline against absent).

## 3. The other structures the principles ask for

### 3.1 Candidates, declines, reasons (P2, P4, P6, P12) — increment I1

* **Statuses.** `GoalStatus` gains **`DECLINED`** (never adopted; a reason; where it should go) and **`DEFERRED`** (a candidate: not now; a reason; what would bring it back). `DROPPED` stays, **with a required reason**. The model's wire values: `achieved`, `dropped`, **`declined`**, **`deferred`**, and **`ongoing` only to promote a deferred goal** (today there is no way to *say* "ongoing", on purpose; promoting is the one case that needs it).
* **Fields.** `IntentionEntry` gains **`reason`** (required for dropped, declined, deferred), **`route`** (optional, for a decline) and **`revisit`** (optional, for a deferral).
* **Ledger.** A candidate is an intention with no active plan: `activeIntentions()` excludes it; **`candidates()`** lists the deferred; the declined and dropped are kept in `resolvedIntentions()` for audit.
* **Context.** A block **CANDIDATES** (deferred, not yet adopted, each with its reason and what would bring it back), shown every cycle until promoted or declined: *nothing silently dropped*, and nothing silently kept either.
* **Checks.** `WellFormedness`: a reason is **required** (a malformed response is retried with feedback, as the others are); a declined or dropped goal whose requester was the user should have a **message to the user in the same cycle** (a warning, not a refusal: the agent may have said it already). The **tuple extractor** gives a decline no action tuple of its own (the message that tells the requester is the action, and cites the goal).
* **Flag** `-Dfaber.candidates` (default off; with it off, `declined` and `deferred` are refused as unknown values, as now, and a reason is not required). The statuses reach the agent through an **overlay `candidates`**, until the bump.

### 3.1b The reflex's loose ends (P7, P12) — increment I1b, bundled with I1 because it touches the same code

The **reflex firing in the trace** (so that the well-formedness and coherence checks and the predictive-sufficiency score count it); **`checkTriggerFidelity()` aware of reflexes** (a fired reflex-bearing trigger counts as addressed); a **notice to the mind when a reflex-bearing trigger is replaced** (today `registerTrigger` overwrites silently). All three were deferred by the researcher (R1.52, "good enough"); they are listed here because I1 opens `TupleExtractor`, `Coherence` and `IntentionLedger` anyway. **Optional**, to be decided (D7).

### 3.2 Plan minimum and the envelope (P5, P8, P9, P10) — increment I4

* **On the goal entry, optional**: **`done_when`**, **`give_up_when`** (how success and failure are recognised: the stopping rule that is written in 0 of the plans), **`expect`** (a resource expectation in words), **`deadline`** (seconds from now, or a clock time when the clock is on). Displayed in ONGOING INTENTIONS, as the reactivity cue is. **No enforcement at first**: we do not know whether agents will fill them (the stopping rule is the warning). The step after: the harness's **soft bound**, a notice when a stated deadline is near or passed (needs the clock).
* **Waiting policy**: `WAIT` takes an optional **`expect`** (what it waits for, and for how long); when the clock is on and the time has passed, a notice in the next context names the goal, what was awaited and the plan's fallback. This is the answer to the asked-and-waited sink (C8).
* **Service levels from the mission** are the defaults of `deadline` and `reactivity` when the goal states none.

### 3.3 Measuring semantic consistency (C6) — in the scorers, no code in the kernel

Duplicate actions, contradictions between the record and a later action, reuse of what was recorded. A tool, not a mechanism.

## 4. The increments, with their tests

| # | what | touches | flag | offline tests | real-model test | risk |
|---|---|---|---|---|---|---|
| **I1** | candidates (declined, deferred), reasons, the CANDIDATES block, the WF checks; **I1b** the reflex's loose ends (optional) | `GoalStatus`, `PlanResult`, `Intention`, `IntentionLedger`, `AgentArchitecture`, `TupleExtractor`, `WellFormedness`, `Coherence`, an overlay | `faber.candidates` | the parse of each status and field, the refusals, the ledger, the block, the checks, the tuples | decline and defer batteries (below) | medium: a protocol change, small |
| **I2** | `MissionArtifact`, its data and contract, provisioning in DevL (optional file) and in the decision scenarios (`--mission=toy`), the overlay `mission` | `faber.environment` (new), `CaseData`, `CaseContract`, `DevlSession`, `DelibScenario`, an overlay | `faber.mission` (the overlay) | the parse, the digest and its limit, the contract probes, the provisioning, the digest in the context | **the adoption battery**, three placements | low: additive, data-driven |
| **I3** | duties seeded as goals; the coverage check; the mission version change | `SeedGoal` (a list), `Agent`, `AgentArchitecture` | with the mission | seeding with id and description only, the provenance tag, the coverage notice, the version change | duties from the mission against from the request (the alert) | medium: touches the seed |
| **I4** | the envelope fields, the waiting policy, the soft bound | `PlanResult`, `Intention`, the display, `AgentArchitecture` | `faber.envelope` | parse, display, the overdue notice | does the stopping-rule rate rise from 0? the infeasible T4 | low to medium: may stay empty |
| **I5** | **the system prompt, restructured by process** (*the restructure is done as the core prompt v2, R1.70 to R1.78; the bump remains*), with the mission paragraph, the new vocabulary and statuses, and the folded overlays (`record-what-arrives`, the reasoning steps and reactivity cue, the clock lines, the reflex), **one materials bump** | `system-prompt.md`, `SystemPrompt`, the overlays, `DevlSession`'s materials version | – | the pinned hashes, the structure, the regression of the older scenarios | the older scenarios as regression baselines; the matrix and the batteries again | **high**: the prompt is the one pinned thing; hence last |

**What the lifecycle decisions (L1 to L5, `LIFECYCLE-REVISION.md`, settled 30 October) add to the increments.** To **I2**: `mission.json` for **both projects** (`expense-approval`, and `toy-room-booking`, which is also the home of the decision scenarios' toy mission); **`jobSummary` generated from the mission's `purpose`** (the slot stops being required when a mission exists: `CaseData.REQUIRED_SLOTS`); the **candidate's lineage with the mission version** (the playbook snapshot and the consolidation record); **the tutor pointing to the mission**; the playbook-watch probe for *the purpose the agent states against the mission's*. To **I5**: *job* to *mission* in the prompt and in the messages (`devl-messages.json`: the playbook content, the debrief, the instantiation), the **phase section as drafted** in `LIFECYCLE-REVISION.md` §4, and **a test of the word on the battery before the bump**. Later, outside these increments: stages whose learning goals are parts of the mission, **assessment by the coverage matrix** (the boundary and the duties first) with a read-only **coverage tool**, and workloads that can produce an out-of-scope request and a duty's event while the agent is busy.

**The real-model batteries** (cheap, Haiku first): the **adoption battery** (in the mission, outside it, borderline; **declines, deferrals, asks and the wrong ones in each direction**; insistence), at **three placements**; the **duties** battery (the alert as a duty of the mission, the request silent); the **owner's statement of reflex eligibility** in the reflex cells; the **infeasible T4** with a service level; and, for I4, the **stopping-rule rate**.

**The order, and the matrix.** I1 and I2 are independent and can be built in either order; I3 needs I2; I4 is independent; I5 is last. **The integrated matrix does not depend on any of this and can run now, in the background, on `src-R1.53.zip`**: it tests the clock and the reasoning steps that already exist, and its predictions are written.

## 5. Risks worth saying aloud

* **Form-filling.** Every field the model must write costs tokens and invites ritual: a reason that says nothing, an envelope left empty (the stopping rule has never been written, even when asked). **Each structure must pay for itself with a test that could fail**; required fields only where the harness needs them (the reason).
* **Over-declining.** Deny-by-default can decline what was in scope. The battery counts the wrong declines **as costly as** the wrong adoptions.
* **The mission as dumping ground**, and **copying into the playbook** (a duplicate of the mission's text drifts from it): probes in the contract, a watch in the playbook instruments.
* **A digest in every context** costs a few hundred tokens a cycle: small against 4,000 to 10,000, but not nothing; the limit is part of the contract.
* **Seeding duties touches the one commitment of the seed goal.** Option A keeps it (id and description only); the doc of `SeedGoal` should say so.
* **Flags and comparability.** Flags default off keep the older scenarios as baselines; the bump re-baselines them once. The cost is that the code carries both for a while.

## 6. Decisions (settled on 30 October: the researcher accepted all the recommendations)

* **D1. Duties**: **A**, seeded by the harness (id and description only) **with a coverage check** (my recommendation), or **B**, adopted by the agent from the digest?
* **D2. The protocol of candidates**: statuses `declined` and `deferred`; `dropped` with a **required reason**; `ongoing` allowed **only to promote a deferred goal**; fields `reason`, `route`, `revisit`; **the reason required** (a retry with feedback if missing)?
* **D3. Where the artifact lives**: `faber.environment`, with the case's `mission.json` optional in the project folder and a toy mission for the decision scenarios?
* **D4. The digest**: **generated** from the structured data, with a contract limit (about 800 characters)?
* **D5. The envelope**: the optional fields (`done_when`, `give_up_when`, `expect`, `deadline`) added **without enforcement**, and the waiting policy, in I4?
* **D6. The flag policy**: every new mechanism behind a flag, default off, one **materials bump** at I5 that flips what the experiments support?
* **D7. The reflex's loose ends** (the firing in the trace, the fidelity check, the replacement notice): **in I1** (my recommendation, since it touches the same code), or later?
* **D8. The order**: I1 and I2 first (either order), the matrix running in the background meanwhile?

**All eight are settled as recommended**: D1 **A**, duties seeded by the harness (id and description only) with a coverage check; D2 the candidate protocol as stated (`declined`, `deferred`, `dropped` with a required reason, `ongoing` only to promote a deferred goal; the reason required); D3 the artifact in `faber.environment`, with the optional `mission.json` and a toy mission for the decision scenarios; D4 the digest generated, under a contract limit; D5 the envelope's optional fields without enforcement, and the waiting policy; D6 every new mechanism behind a flag, default off, one materials bump at I5; D7 the reflex's loose ends in I1; D8 I1 and I2 first, the matrix in the background. **The names used in the code are those of `CONCEPTS.md`.**

# Wrap-up before the DevL phases (R2.19, 14 November 2026)

*Note (R2.20): after this wrap-up the prompt was revised (the delta-only rule defined, the ONGOING INTENTIONS block restructured, the narration renamed MENTAL FLOW STATE): the revised v2 is `v2@4b274d9cc382`; its regression against the frozen `v2b@5893db5df4a1` (the v2 described below) ran in R2.21: no regression in outcomes over 100 runs, and a narration about 19% longer, a cost that option 2 removes (the current `v2@574eab6016af`: narration within noise of v2b in T8, outcomes 10 of 10: `FINDINGS.md` R2.24; the working prompt, now `v2@85a23f5c7a4e` (the seed goal defined), was confirmed against v2b on 100 runs of 13 scenarios in R2.26: no regression). Every status and count below refers to `v2@5893db5df4a1` (= `v2b`).*

*Where the work on the system prompt and the operation phase stands, on what kind of evidence, and what has to be revised before the DevL pipeline is tested again. Every number below has its source in `FINDINGS.md` (round in brackets) or in the scenario folders (`faber-scenarios/`).*

## 1. Where we are

- **The prompt** (`v2@5893db5df4a1`, 81,440 characters as sent, against 67,645 for the pinned first core): restructured into an operational core, concepts first, one vocabulary, with the **mission, its duties and the toolbox of cognitive artifacts** (mission, domain model, task library, playbook; the manuals) as part of what an agent knows when it boots. It addresses the **operation** phase; the learning phase is an overlay told only to learning runs (R1.71).
- **Refinements since the restructuring**: data in a request is not judged unneeded and the goal records the request whole (R1.91); a value computed from the requester's words is the agent's own (R1.93); a duty to look at what is already there when a watch is armed (D1, R2.7).
- **The harness around it**: the slip repair (B3) and notice, the early stop of the old scenarios (now aware of pending alarms), the manuals showing the description of each operation's outputs (found in R2.8, where agents said the listing showed no email id; source release R2.1), request clauses (R2.10; source release R2.2), JVM options per batch. *(Findings are numbered R1.x and R2.x; source packages src-R2.x have their own numbers.)*
- **The tools**: scorers for the thirteen numbered scenarios and the decision scenarios, with self-tests; **`faber-scenarios/`** (36 folders: README, evidence computed from the logs, the logs); the requester's guide.

## 2. What was tested, and what the logs say (535 valid logs, 67 invalid excluded)

| group | folders | on the current prompt | note |
|---|---|---|---|
| numbered scenarios S01–S13 | 13 | **6 current** (S02, S03, S04, S07, S08, S11), **7 one prompt step behind** (S01, S05, S06, S09, S10, S12, S13) | `quick-refresh-old.sh` would bring the 7 up |
| decision scenarios D0–D8 | 9 | **all 9 current** (this smoke) | two runs a cell: a check, not a measurement |
| probes X01–X10 | 10 | none | designed before the findings log; produce logs only if a question needs them |
| experiments E1, E2 | 2 | historical (October, first core) | |
| case studies C1, C2 | 2 | C1 none; C2 the old smoke's DevL pipeline | the DevL review's subject |

**What is settled enough to rely on (with its strength):**
- **v2 does not regress against the first core**: NO REGRESSION in the first valid smoke (R1.81, with a warning on T3) and in this one (R2.19); v2 passed 17 of 18 decision runs against 11 of 18 for the core (p = 0.04, an after-the-fact pooling). Most of the difference is one mechanism: **the core loses data given in the request** (in T5 and T8 four of four core runs ended asking for the room table or for figures it should have kept; v2 0 of 4), seen before in part `k` (table kept 12 of 12 against 6 of 12, p = 0.014, R1.91).
- **The slip repair removes hard format failures** (0 against 6, 30 runs, R2.1; 0 again here against 2 in the core).
- **The requester can move the line between asking and acting**: one sentence on the scope of a standing request took v2 from forwarding 3 of 6 to 6 of 6 (R2.11); an availability clause removes "which option?" questions (R2.13); a domain-level requirement removes a mismatch which a generic one only moves (v2: no mismatch left in 6 of 6 against 0 of 6 and 2 of 6; R2.17). All at six runs a cell: direction clear, proof partial.
- **The clock confound was diagnosed correctly**: with the clock off v2 set exactly one alarm in 12 of 12 runs (R2.16).

## 3. What the evidence is, and is not

- **Kinds**: (a) the framework suite, 192 + 104 = 296 checks with scripted clients: mechanisms, pinned texts, not behaviour; (b) real-model runs, 3 to 6 per condition (30 in part `k`), predictions written before each run and scored with their misses; (c) readings, which needed correcting in almost every first round and were verified only on synthetic logs and by my reading of runs.
- **Limits that the paper must not hide**: **one model, Haiku 5.5, in every valid log held** (Sonnet runs belong to earlier prompts); **no plain ReAct baseline**; small n (most single comparisons are not significant); a prompt identity that is a hash, not the whole build (the manifest records the flags).

## 4. What is NOT covered

- **The mission, duties and playbook machinery in operation**: every recent run had `--mission=none`; the parts of the prompt about duties registered before the first turn, the sources of knowledge and the playbook were present but not exercised.
- **DevL with a real model since the rework**: only the first valid smoke (R1.81, `toy-room-booking`, on the prompt of R1.78); `expense-approval` has no real-model run among the logs held.
- **Scenario04 without a clause and without the clock** (P55 to P59; partly answered by G3), the probes, other models, multi-agent and long-running behaviour.

## 5. What to revise about the DevL phases, before testing them (the agenda)

1. **The learning overlay against v2.** A learning run is v2 plus `learning-phase.md` (3.0k, R1.71, written for the vocabulary of R1.7x): reread it against the current text (the goal discipline, the duty of the watch, the NOTICES block, the output descriptions) for contradictions and gaps.
2. **How the phases take place** (see `LEARNING-PROCESS.md`, a draft of R2.27: the learning process, the learning style, the curriculum, the form of the playbook; R2.29: a package per predefined style, `faber.devl.learnstyle.<style>`; R2.30: the learning design of a project; R2.32: S1a done, the pilot's style is its own package)**.** One run is one phase; the loop between learning and assessment is driven by the developer, not automatic; what each phase is told (the operating agent is not told the story); the playbook as the only knowledge carried between instances, and the notebook as the agent's own memory. Compare with how the paper describes the process (its closed learning-assessment loop and its metrics) and say plainly which parts are implemented.
3. **Which changes since the rework touch a phase**: the goal discipline applies to the stage messages; D1 fits duties (a duty is a standing watch); the manuals' output descriptions change what a learning agent sees of every artifact, DevL ones included; a request clause is a way to state a stage's requirement.
4. **The increments decided and not built**: stages derived from the mission's parts; assessment by a coverage matrix; `mission.json` for `expense-approval` (a draft awaiting the finance team); the materials' wording from *job* to *mission*; workloads that produce out-of-scope requests and duty events while the agent is busy; the source of the seed goal (R2.25: a launch parameter today, the authority; may the mission state a default as an observable property, the launch parameter winning?).
5. **Memory and lifetimes (R2.23, the researcher's reading; read `KNOWLEDGE-LAYERS.md` and `LIFECYCLE.md` first)**: the mental flow state (one turn), the notebook (one instance, empty at spawn; notes taken to support the work are forgotten, like the locals of a procedure that has completed) and the playbook (across instances, the release artifact, frozen at work); to decide: (a) a READ-ONLY home for the agent's identity and configuration instead of seeding the notebook (with the organisational layer?); (b) the notebook of an operating instance, and of an assessed one, as EVIDENCE (with provenance, selection and privacy) for the next learning or consolidation round, from operation to a new version too; (c) where the REQUESTER's standing instructions (*aisle seat for all future flights*) live across instances: neither the notebook nor the playbook holds them today.
6. **Only then, what to run**: the DevL pipeline of the smoke (P42) on the revised phases, and a first real-model run of `expense-approval`.

*Decisions that are the researcher's*: the scope of the phase revision; whether the mission machinery gets a decision-scenario run with `--mission=toy` before DevL (a cheap bridge); whether the probes are worth logs.

# What was removed from the research tree, and why it could go

Every row was removed in a batch that was checked against the reference transcript (`verify/check.sh`): the model is sent the same system prompt and the same contexts.

## The audit layer (batch 1) — 800 lines, 14 classes

`faber.agent.formal` (`WellFormedness`, `Coherence`, `PredictiveSufficiencyProtocol`, `Relation`, `CoreTuple`, `TupleExtractor`) and `faber.agent.stages`. They checked each cycle (WF1 to WF8, coherence C1 to C4) and printed `[tuple]`, `[WF]`, `[Coherence]` and `[REFLEX-TUPLE]` lines and an end-of-run "predictive sufficiency" score. None of it reached the model. **One part of it was essential and is kept:** `TupleExtractor.extract` also applied the model's `<intention_changes>` to the two ledgers; that is now `AgentArchitecture.applyIntentionChanges()` (six lines). `checkTriggerFidelity` is kept too: it looks like an audit but it resolves pending triggers, which the model sees.
The log ends each cycle with `*** END OF CYCLE ***` instead of `*** VALIDATION ***`.

## The modes (batch 2) — each hard-wired to the value the v2 core implies

| Switch | Consolidated value | Where it went |
|---|---|---|
| `faber.clock` | on | `Clock` (the formatting only) |
| `faber.reflex` | on (at most 8 active, 20 firings, 1 s cooldown, 50 ms settle) | constants in `ReflexEngine`, `AgentArchitecture` |
| `faber.reasoning` | on (bound 8 consecutive cycles without an action) | constant in `AgentArchitecture` |
| `faber.slipNotice`, `faber.slipRepair` | on | `Notices` (the two texts) |
| `faber.manual.signalValues`, `faber.manual.outputDescriptions` | on | `Manual` |
| `faber.mentalFlow` | on (implied by the prompt that says `<mental_flow_state>`) | `MentalFlowTerms` (constants) |
| `faber.duties` | on, but only a *structured* mission has duties; a text mission has none | removed with the structured mission |
| `faber.candidates` | **off** (declined and deferred goals) | removed: `validateCandidates`, `candidatesBlock`, `warnUntoldDeclines`, the status values, the parsing |
| observed view | ids-first, focus once | the layout and the FOCUS case of `AgentArchitecture` |

The inventory missed one switch at first (`faber.mentalFlow`, implied by the prompt); the prompt-hash check caught the consequence.

## Prompt and model (batch 3)

`SystemPrompt` composed a core text, an overlay and the manuals, adapted the overlay's wording, and knew ten variants (v2, v2a to v2h, v2s). The consolidated line has one prompt: the text composed for `v2s` was **materialised** from the research build into `system-prompt.md`, and its hash is identical (`sha256 4db1f7a9582d`, 78,263 characters). `LlmProfile`, `LlmProfiles`, `LlmClients` and the catalog `llm-profiles.json` became `ModelSettings` (one model, its limits). `ProfileParser` now takes `--model`, `--max-seconds` and the quiet-stop options only; the flags `--mission`, `--request-clause`, `--time-awareness`, `--signal-values`, `--reflexes`, `--candidates`, `--bounded-flow`, `--llm-profile`, `--prompt-overlay` and `--observed-view` are gone, and with them `RequestClauses`.

## Log lines that changed

`*** VALIDATION ***`, `[tuple]`, `[WF]`, `[Coherence]`, `[REFLEX-TUPLE]` and the final predictive-sufficiency line are gone; `*** END OF CYCLE ***` is new; the several `[faber] ...` header lines (profile, clock, reflexes, duties, candidates, reasoning, manuals, observed view) are one line, `[faber] model: ...; system prompt: ...`. The research readers have not been run on clean logs (see `STATUS.md`).

## The entry points and the mission (batches 4 and 5)

* **The structured mission** (`MissionArtifact` 426 lines, now 90): purpose, serves, owner, scope, edges, duties, authority, escalation, priorities, service levels, versions, the operations `describe`, `duties`, `boundary`, `authority`, `escalation`, `priorities`, `service_levels`, `version`, `changes_since`, `propose`, the digest generated from it, the flat mode and the note mode. The consolidated mission is authored text: `version`, `mission`, optionally `digest` and `change_note`; an agent can read it and cannot change it.
* **The arms and specs of the inbox cases**: `--seed=job|missionref|missionflat|missionfocus|missionbare`, `--with-mission`, `--spec=lean|full|full2|text`, `--principal=none|identify|answer`, `--arm=` of the change session (jobseed, missionref, missionrefnote, missionflat, missionbare, missionfocus), `--check-only`, and the three seed texts and four mission files that only those arms used. What stays is the bare seed (`my-mission`), the text mission, and, in the change session, the principal that answers.
* **Tunables as properties**: `faber.change.timeoutMs`, `faber.change.graceMs`, `faber.change.cycles` (now constants), `faber.mission.note`.
* **Fifteen methods that nothing referenced**, in the clean tree and in every research source still to be ported: `Workspace.setLifePhase`, `Workspace.typeOf`, `NotebookArtifact.restoreNotes`, `Artifact.removeObsProperty`, `Intention.triggerSatisfiedBy`, `AgentArchitecture.seedGoalId`, `Agent.modelSettings`, `Agent.llmModelId`, `GoalLedger.allGoalIds`, `LlmClient.resolveModelId`, `LlmClient.settingsSummary`, `IntentionLedger.intentionOf`, `planOf`, `statusOf`, `ReflexEngine.onPercept`.
* **Log lines**: the inbox cases write `[inbox]` and `[inbox-change]` lines (the research tree wrote `[mission-use]` and `[mission-change]`).

## The example and the feature scenarios (batch 6)

Ported, not removed; what changed in them: the profile type (`LlmProfile` is `ModelSettings`, held by `RunArgs`), `RequestClauses.apply` (the request clause device is gone: the text stands as it is), `ProfileParser.hasFlag` (Scenario 07's own `--respond` is read by the scenario), the `Agent` constructors, the unused imports of the audit layer in the example, and `System.setOut` (done by `RunArgs.startLog`). Each main gained `run(args, client)` beside `main`. They run on the v2s prompt, the only one.

## Scenario 4 in real time (0.3.4)

The three mains of scenario 4 lost `alarm.setTimeScale(0.02)` (the 50x compression of alarm time) and say "within a minute" in the request where they said "soon": with the clock always on, a compressed alarm contradicted what the agent could see (Baseline B in STATUS.md). The time scale itself stays in `AlarmArtifact` (a scenario may still use it).

## The building case (0.4.0)

Ported, with this left behind: `DelibScenario` (the request variants T0 to T8 and its own command line: the case keeps the one request it uses, the T1 comparison with a 120 s deadline, extracted by running the research class), `ClockArtifact` (used only by those variants), the option board models `trivial`, `large` and `thinking` and their capacities, the withdrawal of an option and the signal it emits (the manual still declares the signal, as the research manual did, because the model sees it), the deadline and the choose gate, the `probes` flag, the panel's "routine" wording (`scenarios.alertpanel.wording`) and its burst-gap test hook, and the arguments `--observed-view`, `--check-only`, `--llm-profile` and `--prompt-overlay`. The seed goal of the inbox cases and of this case is one class, `faber.cases.MissionSeed`.

## The expense approver (0.5.0)

Ported, with this left behind: the whole development layer that the research expense case sat on (`DevlCase`, `CaseData`, `CaseWorld`, `WorkItem`, `Outcome`, `Projects`, `StageKey`, `Feedback` and the project folder `expense-approval` with its 10 KB rule model, 36 KB report fixtures, task library and rules reference); `ExpensePolicy` (the policy engine in its versions 1 and 2: what it contributed here is the expected decision of six claims, which are held with the claims, checked against it); the claims of the learning, assessment and operation queues (`ExpenseQueues` held 28; the six requests use six); the practice and audit feedback of the expense system and its queue-empty callback; every arm of `ExpenseSeedMain` but the consolidated one (`inline`, `model`, `norules`, `flatprop`, `flatop`, `textmission`, `textmissionbng`), `CuratedModelArtifact`, `ExpenseChangeMain`, `LivePolicyArtifact`, `PolicyPadding`, `ScalePolicy`, and the arguments `--arm`, `--observed-view`, `--llm-profile` and `--prompt-overlay`. Kept on purpose: the expense system's manual, word for word (including its sentence about stages and feedback).

## The pruning (0.6.0)

`LifePhase` (an enum that only a field and its accessor used, and the two blocks of `AgentArchitecture` that printed it); the goal statuses `DECLINED` and `DEFERRED`; the `reason`, `route` and `revisit` of an intention entry, the `Closure` class, `Intention.promoted`, the ledger's `promote`, `candidates()` and `deferredMirror`, and the lines that rendered the three fields; the orphan heading "Candidates". About 70 comments that cited the research numbering or told an earlier design were cleaned or rewritten.

## The expense manual (0.7.0)

The sentence of the expense system's manual that came from the development layer ("What a decision returns depends on the stage: ... 'practice feedback' ... 'flagged by audit' ... no feedback is given at this stage") and the words "and possibly feedback (see further information)" of the result description. The manual now says only that a decision returns 'recorded', which does not mean that the decision was right.

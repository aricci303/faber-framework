# The self-narrative and the mental flow across models: the old scenarios as a capability study

*A reflection of the researcher (23 October 2026): the scenarios used to develop and validate the Faber agent architecture, before and apart from the DevL process, could be re-run with Haiku and other smaller models, to see how the self-narrative approach (the state of mind, the intentions, the pending triggers, the notebook) behaves with models of different capability and size. This document says why that is worth doing, what exists, what the logs we already have say, what a comparison needs, and a staged way to do it. Costs are estimates; check your Console.*

---

## 1. Why it is worth doing, and what it is not

It is a different question from the DevL one. The DevL experiments ask *whether a process produces a good playbook, and whether it works with a cheaper model*. This asks about **the architecture itself**: which of its mechanisms are carried by the model's capability and which by the structure, and where a smaller model starts to lose the thread. It is the question the architecture was built to answer, and the scenarios were built to test it one property at a time.

Three reasons to do it now:

* **The instrument exists and needs no change.** Every scenario builds `new Agent("agent-0", seed)` with the default client, and the model is resolved in the client (R1.10): **`-Dfaber.llm.profile=haiku-5-5` (or `-Dfaber.llm.model=claude-haiku-5-5`) on the command line runs any of the 26 mains with another model today** (R1.17: profiles, `LLM-PROFILES.md`). The log says which model, profile and prompt it was (`[LLM] model in use: …`).
* **The DevL runs already point at it.** In stage 2 of the stalled run Haiku lost what stage 1 had taught it: it kept no note and read no playbook. The `ManualRetention*` scenarios record that **the model then in use** (the scenarios' comments do not name it) produced no notes about a manual in four consecutive runs when the task bundle was rich. It is plausibly the same phenomenon, which a smaller model makes visible earlier: a hypothesis a scenario can test directly (`ManualRetentionRetrieval*`), not a new failure.
* **It separates two things the DevL results mix**: the architecture's demands on its core model (the 68,000-character prompt, the three-block output, the state of mind carried from cycle to cycle) and the process's demands (a playbook, a library, a gate).

It is **not** a benchmark of models. The scenarios were designed on one model's behaviour, several of them as *verification of a fix* (the consistency self-check added after a real Scenario05 run produced a hotel check-in two days before the flight): for another model they test whether a prompt-level fix generalises, which is informative, and not whether the model is "good".

## 2. What exists: 26 mains, each a hypothesis about the mental flow

| property tested | scenarios | the question, in the scenarios' own words (shortened) |
|---|---|---|
| interacting with artifacts, creating artifacts | 01, 02, 03 | capabilities with the environment (03 reproduces ARE's events tutorial: several emails over time, one triggered by a condition) |
| time perceived only through an alarm; a race | 04 and two variants (Greg on time, Greg unresponsive) | two pending intentions live at once, the loser's condition satisfied after the race is decided |
| hierarchical subgoals with genuine failure recovery | 05 and two variants (no initial plan, ambiguous seed kind), 12 (the same in another domain: VM provisioning), 08 (objective against plan) | does a flat goal ledger suffice to track "subgoal 2 depends on subgoal 1 succeeding"? |
| the notebook exploited spontaneously | 06, 13 | does the system prompt's general description suffice for the agent to use it, with the task never mentioning it? 13: is "a standing preference" a maintenance or an achievement goal? |
| enumeration of simultaneous goals | 07 | does `additional_goals` stay complete as the count and variety grow past two? |
| the discipline of registering a trigger | 09 | does "register a pending trigger whenever committing to wait" hold across several sequential steps, or erode after one or two? |
| consistency of dependent values | 10, 11 | a downstream date must track an upstream one that is rebooked; 11 forces the reasoning to be exercised |
| retention, retrieval and retraction of a manual's shape | `ManualRetention*` (6 mains, one of them retired: the series that replaced the original single run) | does the agent write a note of a manual, find it again in a later separate need, retract it when done? (A long history of variants: zero notes in four runs, with the model of the time.) |
| a manual round-trip against the moment of focusing | `ManualDelay*` (2) | does the necessary `get_manual` delay focusing past the one-off signal's arrival? |
| output-format robustness | `QuoteEscapeStress` | a stray `goal_id` outside the object, seen twice in Scenario07: what provokes it? |

## 3. What the logs we already have say (a free first look)

The architecture checks itself every cycle: **well-formedness WF1–WF8** (mechanical, "independent of content quality") and **coherence C1–C4** (C1 and C3 simplified, C2 audit-only, C4 delta discipline real), printed as `[WF] pass=…` and `[Coherence] pass=…`. Over the 64 devl logs we have:

| group | logs | cycles | WF violations | per 100 cycles | coherence failures | `[RETRY]` lines |
|---|---|---|---|---|---|---|
| Sonnet 5 (assumed for logs made before the model was recorded) | 54 | 2,091 | 13 (all WF8) | 0.62 | 0 of 4,423 | 48 |
| Sonnet 5 (recorded) | 6 | 173 | 1 (WF8) | 0.58 | 0 of 459 | 6 |
| **Haiku 5.5** (recorded) | 4 | 185 | 2 (WF8) | 1.08 | 0 of 314 | **0** |

**Reading it honestly**: the built-in checks do not discriminate. Only WF8 ("an action cites no goal at all") ever fires; coherence never fails; Haiku's rate is twice Sonnet's on two events in 185 cycles, which is nothing. The retries are not a differentiator either (Sonnet's are mostly output-budget retries; Haiku needed none once the parser was tolerant). The tasks also differ (expense against toy), so this is a pilot of the *method*, not a result. What it does say: **the architecture's own checks cannot see what a smaller model loses** — that the narrative stopped carrying what matters. The scenarios' own questions are the measures.

## 4. What a comparison needs

1. **Protocol health**, already in every log: `[RETRY]` lines, ceiling hits, aborts, the parser's messages. (Done for Haiku on the toy: clean.)
2. **A score per scenario for its own hypothesis**, mostly mechanical from the log, because each scenario was built around something countable:
   * 09: pending triggers registered against waits committed, per step (does it erode?);
   * 07: goals enumerated of four, in the one message;
   * 06, 13 and `ManualRetention*`: notes written, read, retracted (`write_note`/`read_note`/`retract_note`), and when;
   * 10, 11: whether the dependent date ended consistent (the artifacts record their failure condition);
   * 05, 12, 08: whether the failed subgoal was recovered and the dependent one re-planned;
   * 04: which of the two pending intentions fired, and whether the loser was cleaned up.
   A small scorer (`tools/`) per scenario family, read by hand against a few logs first.
3. **Replicates**: three runs per cell (the same scenario and model do not always do the same thing: Scenario06 and 13 are the record of that).
4. **The same materials**: the system prompt has changed since several scenarios were run (fixes added after them), so Sonnet is re-run as the baseline; old transcripts are not the comparison.
5. **The model recorded** in every log (done).

## 5. Which models

* **The Anthropic family, today and at no cost in code**: Haiku 5.5 first; then Haiku 4.5 (an older, smaller model: the better test of "smaller" than of "newer"), Sonnet 5.5 and Opus 5.5 for the upward direction. A model id the SDK has no constant for works (`Model.Companion.of`).
* **Other vendors and local models** need an adapter implementing `LlmClient.plan(system, context)`, about a hundred lines for an OpenAI-compatible endpoint (which also covers Ollama and vLLM). Caveats that decide whether it is worth it: the system prompt is about 17,000 tokens before the first cycle, so the model needs a context of 32,000 tokens or more and good instruction-following; the three-block output with JSON inside is a demand a small model may fail at the protocol level, before any narrative behaviour shows — the tolerant parser of R1.13 and the three-attempt retry are what keep that from ending a run. I would do the Anthropic family first and decide on an adapter when its results are in.

## 6. A staged way

| stage | what | cost (estimate) |
|---|---|---|
| **P — pilot** | three scenarios, Haiku 5.5 and Sonnet 5, one run each, read by eye: **`ManualRetentionRetrievalMain`** (the link to the stalled DevL run), **`Scenario09Main`** (trigger discipline) and **`Scenario07Main`** (enumeration). Same command as always, plus `-Dfaber.llm.model=claude-haiku-5-5`. | Haiku cents; Sonnet under a dollar each |
| **S — scorers** | for the scenarios the pilot shows to differ, a scorer that counts what the scenario is about; checked by hand on the pilot logs | no model cost |
| **M — the matrix** | the chosen 6–8 scenarios × {Haiku 5.5, Sonnet 5} × 3 runs, then Haiku 4.5 and the upward models if the first rows are informative | about $10–15, mostly Sonnet |
| **X — other families** | an adapter and a first row, if the question has not been answered by the Anthropic family | the adapter, then cents |

## 6e. The instrument repaired (R1.21)

Two findings: the manual as the agent receives it omits a signal's values (Haiku's question was accurate; a decision for the researcher), and the scenario mains run with a different system prompt than the DevL runner (notebook safe mode off: 67,645 characters, not 68,233). The flight service, Scenario05's readiness and the drivers' notices are repaired, a forced-retrieval main and a responder added, and the first overlay (`act-and-observe`) written for the 2×2. `FINDINGS.md` R1.21.

## 6d. Haiku against Sonnet on the ten mains (24 October 2026, R1.20)

Same mechanisms, different policy under uncertainty: **Sonnet acts and observes, Haiku verifies and asks**; the scenarios (written around the first) run through for Sonnet and stall for Haiku. Notes of a manual are written and **never read by either** (0 of 20 logs): both re-fetch. Details and the fourth defect of the instrument: `FINDINGS.md` R1.20. `python3 tools/scenario_scorers.py --compare logs-haiku logs-sonnet HAIKU SONNET` reproduces the readings.

## 6c. First readings (24 October 2026, R1.19)

Ten of the Haiku logs were read against each scenario's own question (`FINDINGS.md` R1.19; `tools/scenario_scorers.py`): no trigger erosion, complete enumeration, honest reasoning across an interruption, notes written and never read, caution about gaps in manuals, and **three of five tests of cross-cycle persistence not reached** (the agent asked, or the instrument blocked: `list_available_dates` contradicts `book_flight`; drivers that wait for behaviour the agent does not show). Next: the same ten mains with Sonnet 5 under today's prompt.

## 6b. Status (23 October 2026, R1.18)

The researcher ran all 26 mains with Haiku 5.5 and reports brilliant behaviour; the logs have not been analysed. **How to read it** and what follows: `FINDINGS.md` R1.18 — in short, the scenarios may not be hard enough to discriminate, so the next step is **harder, parametrised variants and a weaker model**, and the comparison of **efficiency at equal behaviour**. `tools/agent_log_report.py` tabulates any log (`python3 tools/agent_log_report.py scenario-logs/*.log`); the per-scenario scorers wait for a few logs.

## 7. Decisions for the researcher

* Which scenarios matter most to the question (the pilot above is my guess from the descriptions, not from having re-read the earlier sessions).
* Whether "smaller" means smaller Anthropic models only for now, or an adapter early.
* Whether this runs before, or alongside, the toy reader experiments of `CHEAP-MODEL-EXPERIMENT.md`: they are independent, and this one is cheaper to start.

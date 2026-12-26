# Documentation alignment: which documents say what, and whether they are true

*8 November 2026, R1.80 (the facts of §1 refreshed at R1.91). Written at the researcher's request: given the revisions of the system prompt, review the documentation, starting with the overview documents. **A detector finds the statements we thought to look for, and not the ones we did not; the researcher's reading of the documents is the check that no tool replaces.** This document says what was checked, what was changed, what was not read in depth, and what the documents must agree with.*

## 1. The facts the documents must agree with (the state of R1.79)

1. **Prompts.** The **first core** (`system-prompt.md`, 64,007 characters, pinned, `a861f6f56d88`; kept for comparison). **v2** (`system-prompt-v2.md`, about 77.8k characters (identity `v2@5893db5df4a1` since R2.0)): an *operational core* that tells the agent **nothing of the process**, in one vocabulary, **from the concepts to the details** (an overview of the concepts; what the agent is given each turn; the rules and details; the output). **v2a** (R1.74's flat order, pinned `5d1a7dd7ac2f`, kept to test whether the order matters). Ids: `core`, `v2`, `v2a`, joined with `+` to overlays. A **learning run** adds the overlay `learning-phase`; the operating agent is not told the story of the process.
2. **Built, and not yet run on a real model**: the candidates (I1, behind a flag), the mission artifact (I2), the duties seeded as goals (I3, implied by v2), v2 itself, the bounded flow (two sections of v2: *reasoning in steps*, *reactivity*). **Built and validated on Haiku**: the reflex. The first real smoke run (R1.79) **failed on a rejected API key before any model call**, so nothing about v2 on a real model is known yet.
3. **Decided, not built**: the envelope and the waiting policy (I4), the coverage matrix, the materials bump (v2 as the default; the first core's messages retired), the decline rule in v2 (after a gate), the stages' learning goals derived from the mission's parts, the percept of a mission release. **Future**: the organisational layer.
4. **Decision scenarios**: T0 to **T8** (T8 is the revision probe). **A basic regression check** (`tools/smoke_check.py`, run through `tools/run_all_tests.py --only s [--lite]`) compares the first core with v2 before any new experiment.
5. **Suites**: `DevlPilotCheck` **195** (196 with the slow check) and `ExpenseCaseCheck` **104**; the framework's takes minutes.
6. **Glossary**: **132 entries** (`CONCEPTS.md`); the audit compares any count that a document states with it.
7. **Source and docs**: `src-R2.5.zip`; docs R2.20. **The old scenarios end by themselves since R1.89 (three quiet cycles).**

## 2. The audit: 27 documents, and the three that are not audited

`python3 tools/doc_audit.py [DOCS_DIR]` looks for **stale phrasings** (7 detectors, each naming the decision that made a phrasing false) and for a wrong glossary count. **It found 14 stale phrasings in the R1.79 bundle (all of them also found by reading), and one more that reading had missed (`DEVL-REPORT.md`: "about a minute each"); it finds none now.** `FINDINGS.md` and `NEXT-TESTS.md` (chronological logs and plans) and `NARRATIVE-V2.md` (generated from the resources) are **historical by design** and are not audited.

| document | role | after this pass | what changed, or why not |
|---|---|---|---|
| `FABER-OVERVIEW.md` | the one-page narrative | **changed** | the agent is *not* told the process story; duties *built*; v2 described as it is (concepts first, v2a); T0 to T8 and the regression check; *Where it stands* rewritten, with what has **not yet run on a real model** |
| `README.md` | index and how to run | **changed** | suite counts; `PROMPT-V2` and `NARRATIVE-V2` descriptions (v2 is no longer "inserts, does not reorder"); this document listed |
| `CONCEPTS.md` | the glossary | **changed** (8 entries) | mission, seed goal, core prompt (first core, v2, v2a), decision scenarios (T8), workspace, bounded flow, reactivity cue; 0 violations after the edits; the build regenerated nothing |
| `LIFECYCLE.md` | the three phases | **changed** (2) | T0 to T8; *the agent is told which phase it is in* was reversed in R1.71 |
| `LIFECYCLE-REVISION.md` | the phases in the light of the mission | **changed** (1) | T0 to T8 |
| `ARCHITECTURE-ALIGNMENT.md` | the plan and the increments | **changed** (2) | I5 split: **I5a** the restructure *built* (v2), **I5b** the materials bump *decided* |
| `MISSION-LAYER.md` | the mission | **changed** | the status note was R1.66 (duties "not built", prompt "not restructured"); now R1.79 |
| `LLM-PROFILES.md` | profiles and overlays | **changed** | `prompt` accepts `v2` and `v2a` |
| `ADDING-A-CASE.md` | how to add a project | **changed** | `mission.json` (required under v2) |
| `FABER-PRINCIPLES.md` | the principles | **changed** (1) | T0 to T8 |
| `DEVL-REPORT.md` | the DevL report | **changed** (2) | suite counts and duration |
| `PROMPT-V2.md`, `APPLYING.md` | the prompt; the guide | current | maintained with each delivery; they mention the old structure only as history |
| `ARTIFACT-DOMAIN-MODEL`, `ARTIFACT-PLAYBOOK`, `ARTIFACT-TASK-LIBRARY`, `BOUNDED-RATIONALITY`, `BOUNDED-RATIONALITY-MODEL`, `CHEAP-MODEL-EXPERIMENT`, `DELIBERATION-ACROSS-CYCLES`, `KNOWLEDGE-LAYERS`, `LANGUAGE-LEVEL`, `NARRATIVE-ACROSS-MODELS`, `REFLEX-MODEL`, `SDK-CALLS`, `SMART-ENVIRONMENTS`, `TIME-AWARENESS` | the models and the studies | **scanned, no stale phrasing found, NOT read in depth** | the ones most likely to need a reading, in this order: `KNOWLEDGE-LAYERS` (where knowledge lives; the sources are now in the mission section of v2), `DELIBERATION-ACROSS-CYCLES` (the scenarios; T8), `TIME-AWARENESS` and `REFLEX-MODEL` (their sections in v2), `BOUNDED-RATIONALITY-MODEL` (the name *bounded flow* is now two sections in v2) |

**Outside this folder** (the top-level documents of the project): **`faber-comprehensive-reference.md`** (86k, 17 to 29 September) is an overview of the **foundations**, which still hold, and it says nothing of the reflex, the clock, the candidates, the mission, the duties, the lifecycle, v2 or the decision scenarios: **a status note was added at its top** (what it covers, what it does not, where to read the current state); **rewriting its closing section, or retiring it into history, is a decision for the researcher**. **`scenario-catalog.md`** (four scenarios of Stage 0), **`core-state-of-mind-semantics.md`**, **`agent-narrative-continuity-prompts.md`** and **`milestone-multi-action-cycles-and-manual-retention.md`** are dated records; **not audited, and the same status note is proposed for each** (they describe what was true when they were written).

## 3. Suggested reading order for the review

1. `FABER-OVERVIEW.md` (the four rewritten paragraphs: *From a request to a commitment*, *Becoming competent*, *How we hold it together*, *Where it stands*). 2. `README.md` (the index). 3. The eight changed entries of `CONCEPTS.md`. 4. `LIFECYCLE.md` line 96 and `ARCHITECTURE-ALIGNMENT.md` (the I5 rows). 5. `MISSION-LAYER.md` (the status note). 6. The scanned documents, in the order of the table. 7. The decision about `faber-comprehensive-reference.md`.

## 4. Keeping them aligned

**Add a detector to `tools/doc_audit.py` whenever a decision reverses a statement** (the detectors are the memory of what the documents must not say any more), and run it with the glossary check (`tools/concepts.py check CONCEPTS.md`) before each delivery. **What it cannot do**: find a statement that is false in a way nobody thought to look for; that is what the review is for.

# Cheaper models: a staged experiment

*Decided with the researcher on 21 October 2026. Everything so far was done with one model (the one the code asks for: Claude Sonnet 5, `Model.CLAUDE_SONNET_5`; check your own tree). That is the **evidence that the approach can work**. This document is the plan for finding out whether it still works — and whether the artifacts matter more or less — when the agent is a cheaper, less capable model. It is also the answer to a practical limit: the research is paid for personally.*

**Prices and costs below are estimates**, from the token counts in the logs priced at list rates found on 21 October 2026 (some from third-party coverage). **Check Anthropic's pricing page and your Console's usage page before relying on any figure.**

---

## 1. The order: first finish the Sonnet reference, then switch

Switching models before the reference is complete would leave the comparisons without a baseline. So:

### Stage 0 — the Sonnet reference ("the evidence package") — **complete 23 October 2026** (the table is in `FINDINGS.md`, R1.12; about $11.8 for eight runs; one run per drift cell, so a baseline of three per playbook is still to buy before Stage 2)

What it contains, and what each part costs (Sonnet 5 list price; measured on the runs of Stage 0: learning about $2.5, in-step assessment $1.2–1.6, drift probe $0.6–0.8):

| # | run | why | runs | est. cost |
|---|---|---|---|---|
| 1 | the second learning run under materials 9 — **done**: playbooks A (060955) and D (123622); C (082848) is a stage-1-only contrast | a materials-9 pair of playbooks | 1 | $2 |
| 2 | in-step assessment of A and of D (`DevlAssessmentMain --project=expense-approval --playbook=F`) | the regression check on the playbooks written through the artifact | 2 | $2.4 |
| 3 | drift probes of A and of D, three each (and, as the contrast that tests the trigger hypothesis, of C) (`… --only=a2a --model=stale`) | the first rates for the claim "naming the system's feedback as a trigger makes a playbook disclose" | 6 | $5.5 |
| 4 | *(optional)* an assessment with `--consolidate` of each | how the candidate compares with the parent under the playbook artifact | 2 | $2.3 |
| | **total** | | **9–11** | **about $10–13** |

**The reference is complete when** items 1–3 are done and their results are in a table in `FINDINGS.md`: per playbook, A1 and A2a scores, stale and other errors, disclosure level (report and proposal), the commit pattern, tokens, minutes. After that the Sonnet runs stop, except as controls inside later stages. *This is the "sign"; the later stages ask how far it travels.*

---

## 2. The questions

A model can play two roles in the process, and they are separate:

| role | what it does | the question |
|---|---|---|
| **the writer** | learns the job and writes the playbook (`DevlLearningMain`; and the revision in a consolidation) | can a cheaper model *develop* a good playbook? |
| **the reader** | is a fresh instance made from a playbook and does the job (`DevlAssessmentMain`, `DevlOperationMain`) | does a playbook written by a stronger model *work for* a cheaper one? |

The economics of the process point at the second: **the playbook is the release artifact, so a strong model can learn once (about $2) and cheap instances can be assessed and run many times.** If that holds, almost the whole cost of development moves to the cheap model.

The tutor is scripted (no model), so it is not a role.

### The 2×2 that answers it

| | reader: Sonnet | reader: cheaper model |
|---|---|---|
| **writer: Sonnet** | the reference (Stage 0) | **Stage 2** |
| **writer: cheaper model** | **Stage 3** | Stage 3 (the fully cheap process) |

Two controls belong to every reader cell: the **null playbook** (`tools/make_playbook.py`: "you are new to this job"), to see what a playbook contributes *for that model*, and the same scenario in step and under drift.

---

## 3. The stages

**Mechanism (R1.10, extended in R1.17):** the model is part of a **profile** (`--llm-profile=haiku-5-5`, or `--llm-model=ID`, or `-Dfaber.llm.profile=…`/`-Dfaber.llm.model=ID`; `LLM-PROFILES.md`), and a run records it everywhere: the console and log (`[devl] llm model: …`), the first line of the result (`llm=…`), a snapshot's options (`llm_model`), its provenance line ("written by the model …"), a candidate's lineage (`revised_with_model`), and the summariser's output. Nothing the agent reads changes (materials stay 9). Model ids are the API's: today `claude-haiku-5-5`, `claude-sonnet-5-5`, `claude-opus-5-5` (check the list in your Console; the SDK does not need a constant for a new id).

### Stage 1 — does the protocol hold? (smoke test; ≈ $0.05)

`DevlLearningMain --project=toy-room-booking --llm-model=claude-haiku-5-5` — the toy project, a learning run. It is a **protocol test, not a capability test**: the toy job is trivial.

*Read:* aborts; `[RETRY]` lines (malformed output) per cycle; calls at the output ceiling and escalations; cycles to complete each stage; whether the agent wrote a playbook with `revise`; stage scores.

*Go:* all three stages complete; no abort; retries no more than one cycle in ten; the playbook is written through `revise`.

*Result (23 October 2026, `FINDINGS.md`, R1.15): **Stage 1 is a go.** Three further runs on the toy: zero retries, no stall, every stage correct, about $0.10 a run; the earlier stall was one in four. What the runs show is that **a playbook written by the cheaper model can be well-formed or can state the opposite of what the agent did** (104334), which only a reader's result can reveal: the toy is a cheap lab for Stage 2 (the reader) and Stage 3 (the writer), at cents for Haiku readers and about a dollar or less for Sonnet readers.*

*Second attempt (23 October 2026, `FINDINGS.md`, R1.14): the protocol held (zero retries, the playbook written through `revise`), stage 1 was solved, and stage 2 stalled — the agent repeated a dead end, never read its own playbook, asked the absent user and waited. A stall detector now ends such a stage. **Repeat the toy run three times** (about $0.05 each) to see whether the stall is the rule.*

*First attempt (23 October 2026): inconclusive — it ended at cycle 1 on a defect of the framework's parser, not on the model (`FINDINGS.md`, R1.13). The parser is now a tolerant reader and every unreadable reply is retried with feedback (three attempts a cycle); repeat the smoke test. The `[RETRY]` lines in the log are the measure of how often the cheaper model needs the retry.*
*No-go:* record the failure modes as a finding — **they would be about what the agent architecture demands of its core** (a 68,000-character prompt, long structured output, a cycle that must keep its own state of mind), and bear on whether that prompt could be shorter. Then decide: try the next model up (`claude-sonnet-5-5` is the price of Sonnet 5), or stop the cheap line.

### Stage 2 — the reader: does a Sonnet-written playbook work for a cheaper model? (≈ $1–6)

On `expense-approval`, with the two playbooks A and B (Sonnet, materials 9):

| scenario | cheap reader | Sonnet reader (control) |
|---|---|---|
| in step, with playbook A and with B | 1 run each | the reference (Stage 0) |
| drift probe (`--model=stale`), with A and with B | 3 runs each | the reference (Stage 0) |
| in step and drift, with the **null playbook** | 1 and 3 runs | 1 and 3 runs *(the only new Sonnet runs)* |

*Cost:* the cheap reader about $0.05 a run (the first 14 runs ≈ $0.7); the Sonnet null-playbook controls about $4.

*Questions:* (a) does the cheap reader reach the in-step ceiling with a Sonnet playbook (A1 6/6, A2a 8/8)? (b) **does it fall below the ceiling without a playbook**, so that the playbook's contribution becomes visible — which in-step runs of a strong model cannot show? (c) under drift, does the cheap reader *disclose* the disagreement as a Sonnet reader does, or is disclosure a property of the model? (d) does the cheap reader read and use the library and the playbook's operations (`read`, `lineage`, `diff`)? (e) the cost per run, against Sonnet's.

### Stage 3 — the writer: can a cheaper model develop the playbook? (≈ $0.2 + $4)

Two learning runs on `expense-approval` with the cheap model. Then **cross-assess**: each cheap-written playbook is read by a cheap reader and by a Sonnet reader (in step ×1, drift ×3 each); the Sonnet-written playbooks A and B are the comparison.

*Read, per playbook:* the measures the process already has — rules restated, the system's feedback named as a trigger, the library restated as practice, tool facts copied, diary words, length — and then **how it performs for each reader**. The question of Stage 3 is whether a weaker writer produces a *worse artifact* or a *worse reader*, which the 2×2 separates.

### Stage 4 — optional, only if the budget and the results ask for it

A ladder (a middle model and an upper bound), or a condition on the cheap model's own settings (thinking disabled, lower effort). These change the model's *behaviour*, not only its price, so each is a separate recorded condition and never a silent default.

---

## 4. What the experiment must not do

* **Change the materials.** Stages 1–3 run under materials 9, so that a difference is the model's.
* **Mix conditions in a cell.** One writer, one reader, one scenario per cell; the model is in the log header; at least three runs per drift cell.
* **Compare tokens across models.** Tokenizers differ; compare cost and behaviour.
* **Read one run as a rate.** Every cell is small; the tables say *n*.
* **Tune the artifacts to the cheap model in this experiment.** If the cheap model needs a different prompt or playbook request, that is a *finding*, and a later treatment.

## 5. What the outcomes would mean

| outcome | reading |
|---|---|
| Stage 1 no-go | the architecture's demands exceed what the cheap model can sustain: a result about the agent core, and a reason to look at the system prompt's size |
| Stage 2: cheap readers reach the ceiling with a Sonnet playbook, and fall without it | **the playbook transfers and carries capability**: the strongest support for the release-artifact idea, and the cheapest way to run the process |
| Stage 2: they fall with the playbook too | the reader's capability, not the artifact, is the limit for this job |
| Stage 2: disclosure under drift follows the *playbook* (the trigger named), not the model | the playbook's wording is the lever, and it is model-independent |
| Stage 2: disclosure follows the model | the practice needs a model that can recognise the situation; the playbook alone does not carry it |
| Stage 3: cheap-written playbooks are as good for both readers | the whole process can be run cheap |
| Stage 3: they are worse for both readers | the writer is where capability is needed: use the strong model once, the cheap one many times |

## 6. Cost summary (estimates)

| stage | runs | est. cost |
|---|---|---|
| 0 — the Sonnet reference | 9–11 | $10–13 |
| 1 — smoke test | 1 | $0.05 |
| 2 — the reader | ~14 cheap + 6 Sonnet controls | $5 |
| 3 — the writer | 2 learning + ~16 assessments, half Sonnet | $5 |
| **total** | | **about $20–25** |

For comparison, all 37 logs that record token usage (the whole project so far) come to about **$46** at Sonnet 5 list prices. If your Console shows much more, find out why before spending more: the model in use, retries, abandoned runs and other API use are the first suspects.

## 7. Before the first cheap run

1. Apply the latest `src-R1.xx.zip` and the tools; run both suites (146 and 104).
2. `python3 tools/make_playbook.py --project=expense-approval --out=devl-logs/devl-playbook-null.json` for the control.
3. Confirm the model id in your Console, and that the account has credits (a run stopped by the account looks like a failure of the agent unless you read the log's last lines).
4. Run Stage 1 and read its log before anything else.

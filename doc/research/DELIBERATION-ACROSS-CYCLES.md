# Deliberation across cycles: a working note

> **Terminology note (R1.53).** In this document "deliberation" is used for the multi-cycle working-out of a problem inside a plan. Since the principles of `FABER-PRINCIPLES.md`, **"deliberation" is reserved for the decision whether and which task to adopt**, and the multi-cycle working-out is called **reasoning** ("steps of reasoning"): the field is `reasoning`, the flag `-Dfaber.reasoning` (`--bounded-flow` is unchanged), the log line `[REASONING]`, the class `ReasoningMode`. The text below keeps its original wording.


*To be reasoned through together before any direction is taken (24 October 2026). It follows `BOUNDED-RATIONALITY.md` and the researcher's reply: the self-narrative is the right place for the deliberation to live; a deliberation is not in general an atomic step of the mental flow, and should be able to go on across cycles, be refined or interrupted by new percepts, without changing the model of plan and intention; the LLM's own loop and hidden thinking cannot be touched, so the question is whether **the system prompt can be refined so that the mental flow is preserved and deliberation can be developed step by step, reactive when that is useful**; and the experiments should be on simple toy scenarios, as in the earlier work. Nothing here is built. The draft paragraph in §5 is for discussion, not for shipping.*

---

## 0. Decided and built (25 October 2026)

**Decided with the researcher**: deliberation is a **goal** (the plan is its working record); the five toy scenarios T0–T4 as proposed, with **T1 and T2 as the first pair**; **CONTINUE is decided after the first results**; **Haiku first** to iterate the wording, Sonnet to confirm. **Built** (R1.25; the world, the drivers and the scorers are tested offline with a scripted model, **no real model has been run**; the draft overlay's wording is untested):

* **The world** — `OptionBoardArtifact` (rooms whose attributes are revealed one at a time with `inspect`, one final `choose`, a room that can be withdrawn) and `AlertPanelArtifact`, both with manuals that state every value; the logic in a plain `OptionBoardModel` (fixed data sets, so every model meets the same world: a trivial pair, six rooms with a decoy and a clear best, ten rooms with several good ones). The user's request gives the weights (price 40%, distance 30%, noise 20%, rating 10%), so the optimum is defined and the **regret** (the utility of the best room still *available* minus the chosen one) is measured by the world.
* **The scenarios** — `Delib0TrivialMain` … `Delib4DeadlineMain`, on `DelibScenario`. Drivers on **state, not on time**: in T2 the alert is raised after the agent's second inspection (once it is watching the panel); in T3 the best room is withdrawn once the agent has inspected it **and gone on to another**; the run ends when the choice is made and reported (and, in T2, the alert handled). T4's deadline is `--deadline=SECONDS` (default 120).
* **What the world writes** — `[WORLD] t=<epoch ms> …` lines: each inspection (and whether it repeats an earlier one), the withdrawal (and whether the room had been inspected, and whether the agent was observing the board), the alert and its acknowledgement with the latency, the choice with its utility, the best utility and the regret, the deadline.
* **The overlay** — `deliberate-stepwise` (the paragraph of §5, as a resource): `--prompt-overlay=deliberate-stepwise`.
* **The scorers** — `tools/scenario_scorers.py` reads the world's ground truth (regret; inspections and duplicates; the alert's reaction latency, and in cycles; the duplicates after an interruption; the choice after a withdrawal; the deadline) and the agent's side (cycles; the tokens of the largest cycle; whether it opened a goal for the decision, a sub-goal of the request; how often that goal's plan was revised and how many of the rooms it inspected the plan mentions). `tools/scenario_matrix.py --set delib` generates the runs.

**Added after the first step (R1.27): T5 and T6, the pure-thinking pair.** T1 and T2 did not stress boundedness for Haiku: every probe is an action, so the stepwise pattern is forced by the world and the baseline already follows it (`FINDINGS.md` R1.26). **T5** has all the data **in the request** (twelve rooms with a capacity, a hard constraint, a trap: room K, which holds 15 people, would be the best of all if the constraint were forgotten; among the rooms that fit B is the best, 0.719, D second, 0.635), and the board has **no `inspect`**: a step of deliberation cannot be an action in the world, and the integration (scale each criterion across the rooms that fit, weigh, compare) is the whole task. **T6** is T5 plus an alert raised `--alert-after=SECONDS` (default 8) **after the request**, with the panel observed by the agent **from the start** (R1.29: the first design raised it 20 s after the agent focused the panel, which was after the heavy cycle) — *time and not state, on purpose*, because the question is about real time — and what it measures is **the cycle the alert waited behind** (its output tokens), the price of deliberating inside one cycle. It is also where the overlay's "a step that is only thinking" has no external action to hang on, so it is where the case for CONTINUE would show.

**To run the rest of the family on Haiku** (T0, T3, T4: 18 runs, about $0.22; then T5 and T6: 12 runs, about $0.14 by the generator's estimate, more if the thinking is long), in a Maven project:
```
python3 tools/scenario_matrix.py --maven --set delib --profiles haiku-5-5 --mains Delib0TrivialMain,Delib3WithdrawnMain,Delib4DeadlineMain --reps 3 --resume > step2.sh
python3 tools/scenario_matrix.py --maven --set delib --profiles haiku-5-5 --mains Delib5ThinkingMain,Delib6ThinkingAlertMain --reps 3 --resume > step3.sh
python3 tools/scenario_scorers.py --summary logs/haiku-5-5 core "logs/haiku-5-5+deliberate-stepwise" stepwise
```
**What to look at in T5 and T6**: whether the chosen room fits the 30 people and the trap is avoided (K); whether the decision is made in one cycle or carried across several (cycles from the request to the choice, plan revisions, notes); the **largest cycle** and, in T6, how long the alert waited and **behind how many tokens**; and what a pure-thinking step looks like when it has no action (a note, a bare WAIT of up to 30 s, or nothing: the evidence for CONTINUE).

**To run the first step** (T1 and T2, the core prompt and the overlay, Haiku, three repetitions: 12 runs, about $0.14):
```
python3 tools/scenario_matrix.py --classpath "bin:lib/*" --set delib --profiles haiku-5-5 --mains Delib1ComparisonMain,Delib2InterruptMain --reps 3 --resume > step1.sh
python3 tools/scenario_scorers.py --summary logs/haiku-5-5 core "logs/haiku-5-5+deliberate-stepwise" stepwise
python3 tools/cycle_budget_report.py logs/haiku-5-5/*.log "logs/haiku-5-5+deliberate-stepwise"/*.log
```
**What to look at**: with the overlay, does the agent open a goal for the decision under the request goal and keep the record in its plan; does the **largest cycle** shrink; is the alert acknowledged within a cycle or two of being shown, and is the deliberation resumed with **no duplicate inspections**; does the regret stay as low as with the core prompt; and, in T0, does it stay light. A result in which the structure is stepwise and the cycles are not shorter says the model thinks long inside each step: that is the case for the thinking budget (M1), not for the paragraph.

---

## 1. Where the thinking stands

* **Agreed**: the deliberation lives in the narrative; it is a process in the mental flow, interruptible and refinable; plan and intention stay as they are.
* **Not within reach**: the content of the model's hidden thinking and its auto-regressive loop. What is within reach is **what each call is given and what it must leave behind** — which is exactly the self-narrative scaffolding — and, as a blunt outer limit, the API's budget for the call (a limit on how much, never on what).
* **The theory is on this side.** An intention is a *partial* plan, filled in and revised as things unfold (Bratman); *how often* to reconsider an intention is a design choice with a cost on both sides (Kinny and Georgeff's bold and cautious agents); the value of one more step of computation must be set against what it delays (Russell and Wefald); and an answer that improves with the time given is an *anytime* one (Zilberstein), with Simon's *satisficing* as the stopping rule. (Pointers from memory, to be checked before they are cited.) What the self-narrative adds is that the record of the process is in the agent's own words.

## 2. A way to model it that does not touch plan and intention: deliberation is a goal

A decision that needs more thought than one turn can hold is **an achievement goal of its own**, "decide X", under the goal it serves (the prompt already lets goals come "from yourself" when a large one is broken down). Then, with the machinery that exists:

* the **working record is the goal's plan**: options and criteria, what has been found, **what is assumed**, the current leaning, the one next step that would reduce the uncertainty most;
* it is **listed in full every turn** in ONGOING INTENTIONS, so it survives;
* its **terminal state is a decision**: `achieved` when made, with the decision and its reason carried into the plan of the parent;
* it can be **dropped** (the percept made it moot) or **revised** (a percept changed what is being decided) by the same rules as any intention;
* **reconsideration is checkable**, because the assumptions are written down: a percept that touches one is a reason to revise, and the prompt already asks to check "whatever else was written under an assumption the revision just changed".

So "deliberating" is first-class **at the level of the mental flow without a new kind of state**: it is a goal, and the ledger, the triggers and the coherence checks apply to it.

## 3. Facts of the harness that shape what a prompt can do (verified)

1. **A cycle sees only the state of mind from the previous turn**, delta-only ("the self-narration you wrote at the end of your previous turn"). **The only persistent store, echoed in full every turn, is the intentions.** A deliberation kept in the state of mind is lost one cycle later; **the record has to be in the deliberation goal's plan** (or in a note).
2. **Every turn ends in one action**: INVOKE, FOCUS, STOP_OBSERVING or WAIT, and WAIT is "for a specific pending operation or event". **A turn that only deliberates has no first-class form.**
3. **What starts the next cycle**: a percept. An INVOKE whose result returns at once (a read, an inspection, a note) gives one immediately. A bare WAIT blocks for up to 30 s (`PERCEPT_TIMEOUT`), and in the DevL runner six WAITs in a row with no percept are a stall.
4. **The reaction latency of an agent is the length of the step it is in**: a percept is seen at the next turn boundary. Short steps are the *payoff* of bounded rationality, not a side effect.
5. **A step whose action is a probe has a natural form**: *inspect one option, ask one question, check one assumption* is deliberation and action at once, and its result is the percept that starts the next step. Only a pure-thinking step lacks an action.

## 4. What a prompt can and cannot do

* **It cannot make the model stop thinking in a call.** A model that likes to think long will still think long inside a step; the structure of the process would be stepwise and the cycles would not be shorter. **Whether the pattern shortens cycles at all is an empirical question**, and `tools/cycle_budget_report.py` is the measure.
* **It can** (a) give the model a persistent external record, so that a call starts from a state instead of re-deriving it, which is what should make short calls possible; (b) give **permission and a pattern**: a good step is one that leaves the record better, and *you are not expected to finish the decision in one turn*; (c) state the **reconsideration rule** (percepts first, then the decision) and the **stopping rule** (the next step would not change the choice; a deadline; a self-set number of steps); (d) **limit the use** to decisions that need it, so that the trivial ones stay one turn.
* **The thinking budget of the API is the outer limit**, not a substitute: it bounds the cost of a call without making what was thought resumable.
* **A tension to handle**: "a plan exists from the moment you adopt one" and "say what you will do for each likely outcome". They do not forbid the pattern if a plan is allowed to say that *the next step is to decide* (which is itself a plan), but the wording needs to say so.

## 5. A draft paragraph (for discussion; an overlay to try, `deliberate-stepwise`)

> **Deliberating across turns.** A decision that needs more thought than one turn can hold — comparing several options against several criteria, say — is not made inside one turn. Make it a goal of its own: register "decide <what>" as an achievement goal under the goal it serves, and keep its working record in that goal's plan: the options and criteria, what you have found so far, what you are assuming, your current leaning, and the one next step that would most reduce your uncertainty. Each turn, take one step: look at one option, check one assumption, or fold a new percept into the record. Prefer a step that is itself an action in the world (inspect, ask, check) to a step that is only thinking. Then update the record and stop; the next turn picks it up.
>
> Every turn starts from what just arrived. If a percept bears on something at stake — a standing goal, an assumption in your record, a deadline — deal with that first and come back to the decision afterwards; if it changes what you are deciding, revise the record instead of starting again. Decide when the next step would no longer change your choice, when a deadline asks for an answer, or when you have taken the number of steps you set yourself; then act on the best option you have, mark the goal achieved, and carry the decision and its reason into the plan of the goal it served. A decision that one turn can hold is made in that turn: do not open a goal for it.

**Known gap, on purpose left open**: a step that is only thinking has no action. Today it would be a cheap recording step, a short alarm and a WAIT on it, or a bare WAIT (up to 30 s). If the toy scenarios show that pure-thinking steps are common and the idiom costs too much, a harness action that means *"no external action; run the next cycle at once"* (CONTINUE), with a cap on consecutive uses, is the clean answer (a kernel and prompt change, and a new materials version). It would not change plan and intention. **It should be decided on the evidence, not before.**

## 6. Toy scenarios

One small world, so that the family is cheap to build and the scenarios differ in one thing each: an **`OptionBoard`** artifact with N candidate options whose attributes are revealed one at a time (`inspect(option_id)`, one operation each: a natural probe), the user's request giving the criteria and their weights in words, a hidden utility that scores the final choice against the best (the **regret**), an **`Alert`** artifact for interruptions, and the user console. The agent sees a manual for each, as in the earlier scenarios.

| | situation | what it isolates | measured |
|---|---|---|---|
| **T0 trivial** | two options, one obvious | **over-deliberation**: the pattern must not make a simple decision heavy | cycles to decide (should be 1–2); whether a deliberation goal was opened (should not be) |
| **T1 comparison** | six options, four criteria: a good choice needs several inspections | the **stepwise process itself** | cycles; **tokens of the largest cycle**; regret; whether a deliberation goal exists and its plan holds the record (options inspected, assumptions, leaning) |
| **T2 unrelated interrupt** | at a known step an `Alert` needs a short action | **reactivity while deliberating** | latency to the action (cycles and seconds); whether the deliberation **resumed without loss** (duplicate inspections after the interruption) |
| **T3 relevant interrupt** | mid-deliberation one option becomes unavailable (or changes) | **refinement, not restart** | duplicates; regret; whether the record was revised or rewritten |
| **T4 deadline** | the answer is wanted before an alarm fires | **satisficing** | in time or not; regret of the best-so-far decision |

Conditions: **P0** the core prompt, **P1** the overlay of §5; later **B1**, a smaller thinking budget, as a second factor; with **Haiku** (to iterate the wording cheaply) and **Sonnet** (to confirm); three repetitions each. About 60 runs for the two prompts, two models and five scenarios: roughly **$10**, most of it Sonnet. The scenarios are scripted and seeded, so the models meet the same world.

**What a good result looks like**: with P1 the regret stays within the core's, the largest cycle and the tail shrink, the reaction latency is a step or two, the deliberation resumes without duplicates, and T0 does not grow. **What would tell us the prompt is not enough**: the same cycle sizes with a stepwise structure (the model thinks long inside each step); or pure-thinking steps that the idiom handles badly (the case for CONTINUE); or a drop in regret that is not paid back in reactivity.

## 7. For the researcher

1. **Deliberation as a goal** (my proposal) or as a section inside the plan of the parent? The goal inherits the ledger, the reconsideration and the checks, and costs entries; the section is lighter and invisible to the ledger.
2. **The first pair**: T1 with T2 (a comparison, with an unrelated interrupt) says most. And T0 as the control from the start?
3. **Probe-based steps first**: accept that the natural step is an inspection and measure the pure-thinking case separately, without a CONTINUE action yet?
4. **The wording**: Haiku to iterate it (cheap), Sonnet to confirm; and who rewrites the paragraph in the architecture's own voice, once the toy results show what it must say.

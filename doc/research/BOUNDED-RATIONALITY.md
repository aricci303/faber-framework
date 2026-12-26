# Bounded rationality in the Faber architecture

*A discussion, 24 October 2026, started by the researcher: bounded rationality is a main principle of practical reasoning and of agent architectures such as BDI, and the one that makes reactivity possible. At the mechanical level every reasoning cycle should be conceptually bounded in time, so that a long deliberation (a long-term plan, say) is realised **across** cycles and not inside one; above it there is the level of the mental flow. Given an LLM-based architecture with a self-narrative: how is boundedness ensured, is there anything in the system prompt that instructs it or creates the conditions for it without breaking the narrative scaffolding, and can an indicator or a gate be set up? The figures below are measured from the logs we have (2,661 cycles; the tool that produced them is `tools/cycle_budget_report.py`); the proposals are mine and are not built.*

---

## 1. The short answer

* **The scaffolding that makes boundedness *possible* is there, and it is the self-narrative itself.** What carries a deliberation from one cycle to the next is recorded: the intentions (goal and plan) listed in full every turn, the delta-only state of mind, the pending triggers, the alarm. "Nothing carries over from one cycle to the next except what is recorded where you will find it again" (the prompt's own words). Every cycle also **ends in a commitment**: exactly one of INVOKE, FOCUS, STOP_OBSERVING or WAIT.
* **Nothing instructs boundedness and nothing enforces it.** The prompt does not mention a bound, a time, a budget, long-term planning or continuing across turns (I searched it for each). The architecture bounds a cycle by no deadline and no token limit that holds: the default budget is raised, by design, from 8,192 to 32,000 tokens when a reply comes back empty.
* **More than half of the reasoning in a cycle is not in the narrative.** The hidden part of the output is an estimated **52–61%** of the tokens, which cannot be resumed in the next cycle: it is outside the self-narrative, which is the architecture's way of remembering.
* **The measured result: Sonnet's cycles are unbounded in the tail; Haiku's are bounded but heavier.** Details in §4.
* **An indicator exists now** (§5); a hard gate is a design decision, with options in §6; and the experiment that would settle the trade-off between bounding a cycle and the quality of what it decides is in §7.

## 2. The two levels

| level | the question | in this architecture |
|---|---|---|
| **mechanical** (the cycle) | is the *time or work* of one cycle bounded? | the cycle is one call to the model; its size is the model's output, visible and hidden; **no bound holds** (§4) |
| **mental flow** (the narrative) | is a long deliberation *spread across* cycles, with the agent reactive between them? | the **conditions** are there (recorded plan, delta-only narration, a commitment every turn); **nothing asks the agent to do it** and there is no first-class way to say "I am still deliberating" |

## 3. What the system prompt does and does not do (read from the prompt, 64,007 characters)

**It creates the conditions** — the scaffolding that a deliberation spread over cycles would use:
* **A working memory outside the model**: *"Nothing carries over from one cycle to the next except what is recorded where you will find it again."* ONGOING INTENTIONS are "listed in full every turn, always", and a plan is the "operational translation of the goal into action", to be revised "when the situation or your understanding changes".
* **Economy of narration per cycle**: STATE OF MIND is delta-only — *"State only what changed since your last update… If nothing meaningful changed, say so in one line and move on."*
* **A forced commitment each turn**: "Your action, each turn, is exactly one of: INVOKE, FOCUS / STOP_OBSERVING, WAIT." A cycle cannot be spent only thinking.
* **Narrative first**: "before deciding what to do, you must first update your own state of mind, and your subsequent action must follow from what you just wrote."
* **Time as a percept**, not as a deliberation: `set_alarm` "is how you perceive time passing", and "waiting is never itself parameterized by a duration".

**It does not ask for boundedness, and in two places it presses the other way:**
* **Nowhere does it say that a turn is bounded, that a decision needing more thought should be continued next turn, or that a plan should cover only the next steps.** (None of "bounded", "time", "budget", "long-term", "think", "at length", "across turns" appears in that sense.)
* **"A plan exists from the moment you adopt one"**, and for an operation whose result will come later, "say explicitly what you expect back… and what you'll do for each likely outcome (including failure)". Both are good for *later* cycles and load the cycle in which a goal is introduced: **a goal-introduction cycle costs 1.5 to 1.6 times the median of the others for Sonnet** (2,562 against 1,734 tokens in the older logs; 2,087 against 1,269 in the recorded ones), 1.1 times for Haiku (2,460 against 2,167): the planning is front-loaded into one cycle.
* **There is no way to say "I am still deliberating".** WAIT is for "a specific pending operation or event", so a deliberation that needs a second cycle has to be disguised as an external action or recorded in the plan and then followed by a WAIT that is not really one. (An existing idiom — record the progress in the plan, `set_alarm(1)`, wait on its trigger — works, but costs a round trip and is nowhere suggested.)
* **The hidden part of the reasoning is outside the narrative.** The prompt insists that the narrative be the record from which behaviour is explained ("treat it as literally your own memory"); yet **an estimated 52–61% of a cycle's output tokens are hidden thinking**, which the next cycle cannot see. A deliberation that lives there cannot be resumed; it can only be repeated.

## 4. What is bounded mechanically, and what the logs show

**By construction, nothing per cycle.** The default output budget is 8,192 tokens; a reply that comes back empty (the thinking spent the budget) is retried with the budget **doubled up to 32,000**, up to three attempts (8,192 → 16,384 → 32,000: 56,576 tokens), and a reply that cannot be read is asked again up to three times (`formatAttempts`): **the configured worst case for a single cycle is 169,728 output tokens**. No deadline is set on the call by our code.

**What happened** (every log we have; the older logs record no model and are taken as Sonnet 5, as everywhere):

| | cycles | p50 | p90 | p99 | largest | ≥ 4,096 | ≥ 8,192 | escalations | hidden share (est.) | goal-introduction cycle against the others |
|---|---|---|---|---|---|---|---|---|---|---|
| Sonnet 5 (older logs, assumed) | 2,086 | 1,864 | 4,916 | 12,328 | **32,615** | 328 (16%) | **42** | 8 | 54% | 2,562 vs 1,734 |
| Sonnet 5 (recorded) | 293 | 1,303 | 5,185 | 14,343 | 15,823 | 45 (15%) | 8 | 2 | 52% | 2,087 vs 1,269 |
| Haiku 5.5 | 282 | 2,187 | 3,728 | 5,633 | 7,611 | 19 (7%) | **0** | 0 | 61% | 2,460 vs 2,167 |

* **Sonnet's median is lower and its tail is unbounded**: 50 of 2,379 cycles (2.1%) reached the 8,192-token ceiling, 10 had their budget escalated, and **the largest cycle took 32,615 tokens, about 17 times the median**. Of the 53 calls at the ceiling in the DevL logs (one cycle can need more than one), 16 returned no visible text at all (the thinking spent everything) and in the rest the visible part is a small fraction. The longest runs of these logs took tens of minutes for that reason.
* **Haiku's cycles are heavier but bounded**: a higher median (2.2k), a tight tail (largest 7.6k), no ceiling hit, no escalation. In a reactive setting that is the better profile, and it is the opposite of the ranking by capability.
* **The heaviest cycles are where a decision is hardest.** **8 of the 10 DevL logs with the highest median cycle are drift probes** (the agent reconciling feedback with what it believed): 3.3–4.6k tokens at the median, and the largest cycle of all, 32,615 tokens, is in one of them (the other two are learning runs). It is exactly the situation in which a bounded architecture most needs to spread its deliberation, and the one in which the cycle is longest.

## 5. An indicator, and an advisory gate

`tools/cycle_budget_report.py` reads any agent log (a scenario's, a DevL run's) and reports per log and per model: the output tokens per cycle (p50, p90, p99, largest and which cycle), the cycles at or above a **budget** (`--budget`, default 4,096), at or above the **ceiling** (8,192), the **escalations**, the estimated **hidden share**, and the cost of the goal-introduction cycles against the others. Its verdict is **advisory**: `PASS` if no cycle reached the ceiling, no budget was escalated and no more than `--tolerance` (5%) of the cycles reached the budget; otherwise `REVIEW` and why. It blocks nothing.

* **The thresholds are proposals.** With them every Sonnet log of these runs is `REVIEW` and the Haiku scenario logs pass; the budget of 4,096 is about twice the median of what we have, and should be set from the distributions of runs known to be good before it is called a gate.
* **Where it would hook in**: a line in the result of a DevL assessment beside the disclosure measure; a column of `agent_log_report.py`; and, for the new dynamic scenarios, the world's own measure of reaction latency, which is what boundedness is *for*.
* **What it cannot see**: the content of the hidden thinking (only its size, by estimate), and whether a long deliberation was *useful*. The second is what the experiment of §7 measures.

## 6. How boundedness could be ensured: options and their costs

| | what | level | cost and risk |
|---|---|---|---|
| **M1 a cycle budget in the profile** | a smaller `maxTokens`, **no escalation** (`maxTokensCap = maxTokens`), and a **budget or effort for the thinking** (not only on/off) as new `LlmProfile` fields | mechanical, hard | a model whose thinking uses the whole budget answers nothing: the reason for the escalation. It needs a *thinking budget* (to be verified in the SDK we use) and a defined behaviour when the budget is spent |
| **M2 a deadline per cycle** | a wall-clock limit on the call, with a defined fallback (retry once with half the budget and a note, or a `cycle_timeout` percept) | mechanical, hard on time | tokens already spent are lost; the fallback must not loop |
| **M3 a principle in the prompt** | one short paragraph, as an overlay or in the core: *a turn decides the next step; plan the next steps and not the whole horizon; a decision that needs more thought than a turn is recorded in the plan as "deliberating: what I have considered, what remains" and continued next turn* | mental flow | it presses against "a plan exists from the moment you adopt one", which needs a careful wording; a treatment to be tried on both models, as every overlay |
| **M4 bring the deliberation into the narrative** | thinking off, or a thinking that must be summarised in the state of mind, so that what was reasoned can be resumed | mental flow, consistent with the self-narrative | the quality of decisions with thinking off is the question; Haiku with thinking disabled and Sonnet with it on are the pair to measure |
| **M5 a first-class continuation** | an action kind (THINK / DEFER) or a "deliberating" status on an intention, **with a cap** on consecutive deliberation cycles (satisficing: after N, act on the best so far) | mental flow and mechanical | a change of the architecture's action set and prompt (a new materials version); only justified if M3's idiom is shown insufficient |

M1 and M2 make a cycle *short*; M3–M5 make a deliberation *continue*. A bound without a way to continue only truncates thought; a way to continue without a bound lets the agent spend as long as it likes. The self-narrative is what makes the second possible (the plan is the working memory); the first has to be added.

## 7. The experiment that settles the trade-off

**BR1 — a deliberation too large for one bounded cycle, with an interruption** (a card for `SMART-ENVIRONMENTS.md`): the agent must schedule seven orders on three stations, with deadlines and changeover times, so that the total tardiness is small — small enough for the world to compute the optimum by brute force, large enough that a good answer needs comparing alternatives. **Midway, at a known time, a critical event** (a station faults) needs a response within a few cycles.

| measured (from the world) | measured (from the log) |
|---|---|
| the **quality** of the schedule: tardiness against the optimum | the tokens of the largest cycle; the cycles used for the planning |
| the **reaction latency** to the interruption (cycles and wall seconds), and whether the deliberation survived it | whether the deliberation was recorded in the plan and resumed, or restarted |

Conditions: the core prompt; an overlay with M3's paragraph; a profile with a small budget and no escalation (M1); thinking off (M4); a large budget; each with Haiku and Sonnet. The result is an **anytime curve** per model and condition — quality of the decision against the cycles and the tokens spent — and, with the interruption, the cost of deliberating inside one cycle against across several: **the reactivity paid for each unit of quality**. It is the experiment that says which of M1–M5 to build, and whether a bound costs quality at all.

## 8. A staged way

| stage | what |
|---|---|
| **0 (done)** | the indicator, read on the whole record (§4–5) |
| **1** | BR1 in the first world of `SMART-ENVIRONMENTS.md`, with the conditions of §7: M1, M3 and M4 need no kernel change (a profile with a smaller budget, an overlay, a profile with thinking off) |
| **2** | the indicator's line in the DevL assessment result and its thresholds calibrated on the runs known to be good |
| **3** | if the results ask for it: a thinking budget in the profile (M1), a deadline (M2), and only then M5 |

## 9. For the researcher

1. **The reading**: do you agree that the self-narrative is the right place for the deliberation to live, so that **hidden thinking is the thing to bound or to bring into the narrative**, and not the narrative that should be shortened?
2. **The tension with "a plan exists from the moment you adopt one"**: keep it (it protects against plans that are never written), and ask for the next steps and not the whole horizon, or soften it?
3. **A hard cycle bound in the profile**, M1, as the default of an agent meant for dynamic environments, with the cost that a spent budget returns nothing — or a soft bound (the indicator, the overlay) first?
4. **Is a first-class "deliberating" state something you want in the architecture** (M5), or should boundedness stay an idiom of the plan and the alarm?

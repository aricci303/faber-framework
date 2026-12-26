# Time awareness for the agent: a design note

*Updated 28 October 2026: the harness clock is built (§3c). Written 27 October 2026 after the researcher's two points: that bounded rationality needs the agent to have a **local clock** supplied by the harness cycle by cycle, with every percept stamped by the harness (a time that may differ from the one artifacts put in their own events), and possibly some perception of time even **inside the model's own generation**, so that it can realise when to finish an atomic piece of mental flow in order to be reactive again; and that **deliberate-stepwise** should be in the system prompt. Nothing in the harness is changed here: what is built is the **proxy** (a Clock artifact and a T7 scenario) and a separate overlay, to learn what models do with time before a kernel change is made.*

## 1. What the agent sees of time today (checked)

* **The MECHANICAL LOG carries timestamps** (the epoch milliseconds at which each pending operation was invoked), and the prompt calls them bookkeeping "not to narrate from". There is **no "now"** to compare them with.
* **Percepts carry no time.** Nothing says when something arrived, how long it waited, or how long the last cycle took.
* **The only perception of time is the Alarm artifact**, and it is **relative**: `set_alarm(seconds)` fires after that many seconds from the moment it is set.
* **What this cost, in the runs**: in T4 the alarms were set 17–21 s after the request (the agent could not see that time) and fired 108–137 s after it; once an alarm fired the choice took 17–24 s more (two cycles); in T6 the alert waited 36–46 s behind a long cycle; and a 4-minute and a 26-minute model call were invisible to the agent as well as to the scenario.

## 2. A harness clock: the design

* **Two clocks, labelled.** The harness stamps what *it* observes (the arrival of each percept in the agent's queue, the start of each cycle, the arrival of each `operation_completed`); artifacts keep their own times, which are *their* claims. Clock skew between the two is realistic in dynamic environments.
* **Relative ages and one absolute anchor.** Models do poorly with 13-digit epoch arithmetic. Render `[CLOCK] now 14:02:31 (local)`, each percept as "arrived 3.2 s ago", and the previous cycle's tempo ("began 22.4 s ago, took 21.9 s, 4,150 output tokens"). The absolute time serves clock times a user states.
* **Tempo feedback is the self-monitoring cue.** The agent that sees its last turn took 28 s knows what a long turn costs.
* **Outside the cached prefix.** It lives in the per-cycle context (assembled around lines 560–585 of `AgentArchitecture`), not in the system prompt, so the cache is not touched; the cost is a few tokens per percept. It needs a short prompt section saying what the lines mean, so it is a **materials change**.

## 3. Time inside the model's own loop: what is feasible

The model cannot sense wall time while generating; it knows tokens. In order of feasibility:
1. **A turn budget in the prompt, enforced by the API** (a time budget converted to tokens with the profile's measured speed, stated each cycle, backed by the output and thinking budgets). Testable now: do cycles shrink when told?
2. **A read-only `peek()` tool** called mid-thought (elapsed time, urgent percepts), if the provider lets tools be called during extended thinking. *Not verified for the SDK and models in use*; models may not poll.
3. **Preemption** (abort the call when an urgent percept arrives): it does not speed the reaction by itself, since the actions come at the end of the call; it helps only together with short cycles or a fast reflex layer.
4. **A fast reflex layer** (a second agent or call with no thinking, for urgent percepts): `SMART-ENVIRONMENTS.md` §7.

## 3b. What is built now: the proxy

* **`ClockArtifact`** (`clock-01`): `now()` returns the local time as HH:MM:SS and the same instant in epoch seconds. **No ticking property** (it would flood the percepts): reading it is an act, and the world logs every read.
* **T7 (`Delib7DeadlineClockMain`)**: T4's ten rooms and 120 s deadline, but the deadline is **a clock time** ("by 14:32:10; it is now 14:30:10, by the clock: clock-01"), and the clock can be read. T4 is the control: the same task with the deadline in seconds and no clock.
* **What to read** (`scenario_scorers.py`): was the clock read, how many times, when (once at the start sets a plan; reads along the way are *keeping track*); the alarm's firing time against the deadline; the decision latency after it; and whether the deadline was met, against T4's six runs of which all three that went room by room missed it.
* **The 2×2 (R1.33)**: T7's switches `--deadline-form=clock|seconds` and `--clock=on|off` separate the *phrasing* of the deadline from the *availability* of the clock, which the first T7 runs confounded (all nine met the deadline, eight by batching the probes, three reading the clock once). Seconds and off is T4's request exactly.
* **What the 2×2 showed (R1.34)**: either the clock-time form of the deadline or a readable clock raises the deadline met from 2 to 4 runs in six, both to 5; a clock-time deadline makes agents **not set alarms** (1 of 12, against 11 of 12 for "within N seconds"), and the alarms did not help; the clock is **read once, to choose a strategy** (batching the probes), and only twice in twelve runs repeatedly, one of them satisficing in time. So time in the context every cycle, and an alarm that fits a deadline, are the stronger candidates than a clock to read.
* **What would justify the kernel clock**: if models given a readable clock meet the deadline more often and re-read it as they go, a harness clock that does it *for* them (and needs no act) is worth building; if they read it once or never, the clock must be pushed into the context, not offered.

## 3c. The harness clock: built (R1.36)

Off by default: **`-Dfaber.clock=on`** (or `--time-awareness` on a scenario's main, which also adds the overlay `clock-lines`). Nothing changes with it off (checked: no block, no stamps, the prompt is the core). With it on, each cycle's context has, before the percepts:
```
[CLOCK]
now 09:27:41 (the local time of the harness that runs you); you have been running for 0.4 s
your previous turn began 0.4 s ago; its model call took 0.3 s and produced 100 output tokens
```
and each percept's line ends with `[at 09:27:41, 0.0 s ago]`: **the time at which it reached the agent (the harness's own stamp, `Percept.timestamp`, which existed and was never shown) and its age**. The first turn says it is the first turn. The log shows what the agent saw. The change to `AgentArchitecture.java` is five hunks, additive and behind the flag (`patches/AgentArchitecture.clock.patch`).

**To test it** (the hypotheses of R1.34: time in the context every cycle is stronger than a clock to read): T4 with `--time-awareness` against T4 without, and T6 with it against without (does an agent that sees its previous turn took 30 s notice its own deafness?). `APPLYING.md` §4.

## 4. The stepwise principle in the core, and a second factor

The first step found that `deliberate-stepwise` changed what plans say (assumptions) and **how often the agent asked for data it had already been given**, not the cycles' structure or size. What it protected was a **memory discipline**: a percept is visible for one cycle only. That is a different factor from stepwise deliberation, so it is tested **on its own**, as the overlay **`record-what-arrives`**: what arrives is recorded *that turn*, in the plan or a note, in the user's words when they matter; a derived result does not replace its source, and one that cannot be re-checked is used with what it rests on said, instead of asking again for what was given.

**A proposed order**: (1) read T7 against T4 and the new overlay on T5/T6 with Haiku (cents); (2) the same on Sonnet, whose cycle tail is where boundedness bites (about $5); (3) rewrite the stepwise principle to fit the plan/intention text and to use the clock; (4) bundle the prompt-level changes (the clock section, record-what-arrives, the stepwise principle, possibly the rendering of signal values, `FINDINGS.md` R1.21) into **one new materials version**, with a DevL regression, rather than three small ones.

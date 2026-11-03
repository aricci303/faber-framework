# Moving to this delivery (R1.53)

*The principles of a Faber agent written down (`FABER-PRINCIPLES.md`), and the multi-cycle process formerly called "deliberation" renamed **reasoning** (`FINDINGS.md` R1.53). **Kernel files change** (below), with the flag off nothing behaves differently; the pinned prompt is unchanged.*

Paths are relative to your project root. Commit your tree first.

## 1. What changed (since `src-R1.50.zip`)

**The rename: "deliberation" becomes "reasoning" where it meant working a problem out over several cycles** (the decision of 30 October: "deliberation" is now reserved for deciding whether and which task to adopt; `FABER-PRINCIPLES.md` §3). **The feature is the bounded flow of R1.37, never yet run on a real model, so the rename is cheap now.** Behind `--bounded-flow` (off by default; with it off nothing changes). **Kernel**: **`faber/agent/ReasoningMode.java`** (**was `DeliberationMode.java`: the old file is DELETED** by the migration tool; delete it by hand if you merge manually), `PlanResult.java` (`ReasoningSpec`; the JSON object is now **`reasoning`**), `Intention.java`, `IntentionLedger.java`, `formal/TupleExtractor.java`, and **`faber/agent/AgentArchitecture.java`** (**yours to merge if you edited it**: there are now **four patches, to apply in this order to the R1.33 file: `clock`, `deliberation`, `reflex`, `rename-reasoning`**; together they reproduce the current file exactly). The property is **`-Dfaber.reasoning`** (was `faber.deliberation`; `--bounded-flow` is unchanged), the log line **`[REASONING]`**, the header line `[faber] reasoning:`. **The overlay `bounded-flow.md` is rewritten** with the new terms (3,231 characters; it says that taking a task on is a different matter). **Scenarios**: `ProfileParser` (the header). **Kept for history**: the scenario family `Delib*` (now "the decision scenarios") and the overlay `deliberate-stepwise`. **Test support and suite**: `ScriptedDelibClient`, `DevlPilotCheck` (178 checks, as before). **Tools**: `scenario_scorers.py` reads `[REASONING]` and the new header. **New document**: `FABER-PRINCIPLES.md`.

## 2. Move the project — two ways, the same result

**A. Replace `src/` with `src-R1.53.zip`** (it contains your sources as of `src-R1.50.zip`, plus this delivery; run `python3 tools/check_tree.py <root>` before the suites).

**B. Run the migration script** (from the previous delivery, `src-R1.49.zip`): `python3 tools/migrate.py <project root>` is a dry run, `--apply` does it. It adds 1, replaces 9 and deletes 1 files.

## 3. Check it

Compile, then run **both** suites: `faber.devl.DevlPilotCheck` → **178 passed, 0 failed** (about 6 minutes; one `SKIP` line is expected; 179 with `-Dfaber.devl.slowChecks=true`) and `faber.devl.cases.expense.ExpenseCaseCheck` → **104 passed, 0 failed** (282 together).

### If the suite says "no prompt overlay '…'"

You do **not** need `-Dfaber.prompt.overlays`. The overlays are **resources** (`src/main/resources/faber/agent/prompt-overlays/`) and the message means the build has not put the new file on the classpath: an IDE that did not notice a file added from outside leaves a *new* resource out of its output folder until the project is **refreshed (F5) and cleaned**. `python3 tools/check_tree.py <project root>` also looks in the output folder (`bin`, `target/classes`, …; `--output DIR` names another) and says `NOT IN THE OUTPUT FOLDER` for any resource that is missing there.

## 4. To test the reflex on a real model, a fourth time (Haiku, cents; about 3 minutes of wall time a run, 18 runs)

The third run (R1.50): the wording fix worked for the baseline; **one reflex of six was declared and it fired in 0.2 s**; the duplicates came from a **burst** (the alert panel updates its property, then emits its signal; the mind woke on the first), now handled by a 50 ms settle; and **the panel's manual says its alerts "need a person's acknowledgement", which the declining agents cite**. **`--panel-wording=routine`** drops that clause. Three cells, in a new output directory, so that the wording and the reflex are separated (the reflex with the original wording is the contemporaneous contrast):
```
for c in "reflex-routine|--reflexes --alerts=3 --alert-gap=40 --panel-wording=routine" "base-routine|--alerts=3 --alert-gap=40 --panel-wording=routine" "reflex-person|--reflexes --alerts=3 --alert-gap=40"; do tag=${c%%|*}; a=${c#*|}
  python3 tools/scenario_matrix.py --maven --set delib --profiles haiku-5-5 --overlays core --mains Delib6ThinkingAlertMain --reps 6 --out logs-reflex4 --scenario-args "$a" --tag $tag --resume > $tag.sh; done
sh reflex-routine.sh; sh base-routine.sh; sh reflex-person.sh
python3 tools/scenario_scorers.py --summary logs-reflex4/haiku-5-5+base-routine base-routine logs-reflex4/haiku-5-5+reflex-routine reflex-routine logs-reflex4/haiku-5-5+reflex-person reflex-person
```
**Read**: **the reflexes declared / fired / disabled in each cell** (does the declaration rate change when the manual does not say a person must acknowledge?), **the duplicate acknowledgements** (the scorers print them: there should be none now), the reaction time of each alert (a later alert costs the mind about 6 s, a reflex 0.2 s), and **what the agents that decline say**: a log line `- reflex: invoke …` marks a declaration; a decision not to is in the agent's plans and state of mind. `--resume` skips a run that completed.

**The result of this run is in `FINDINGS.md` R1.51** (4 of 6 declared with the routine wording against 1 of 6; no duplicates; 0.2 s). **An optional next run, Sonnet on two of the cells** (the model-dependence of the declaration rate):
```
for c in "reflex-routine|--reflexes --alerts=3 --alert-gap=40 --panel-wording=routine" "base-routine|--alerts=3 --alert-gap=40 --panel-wording=routine"; do tag=${c%%|*}; a=${c#*|}
  python3 tools/scenario_matrix.py --maven --set delib --profiles sonnet-5 --overlays core --mains Delib6ThinkingAlertMain --reps 6 --out logs-sonnet-reflex --scenario-args "$a" --tag $tag --resume > s-$tag.sh; done
sh s-reflex-routine.sh; sh s-base-routine.sh
```

**A compatibility matrix on the older scenarios** (Haiku, about thirty cents in all): do agents declare reflexes there, and do outcomes move? Three cells, the second and third separating the reflex from the shown signal values (`--set old` is the ten older logs of R1.19–R1.20):
```
for c in "base|" "reflexes|--reflexes" "sigvalues|--signal-values"; do tag=${c%%|*}; a=${c#*|}
  python3 tools/scenario_matrix.py --maven --set old --profiles haiku-5-5 --overlays core --reps 3 --out logs-compat ${a:+--scenario-args="$a"} --tag $tag --resume > compat-$tag.sh; done
sh compat-base.sh; sh compat-reflexes.sh; sh compat-sigvalues.sh
python3 tools/scenario_scorers.py --summary logs-compat/haiku-5-5+base base logs-compat/haiku-5-5+reflexes reflexes logs-compat/haiku-5-5+sigvalues sigvalues
```
**Read**: the reflexes declared in each family (the scorers print declared / fired / disabled), and whether the family's own measure moves: the manual retrieved again at the second pager need; the trigger registered at each leg; the sender question; the number of goals enumerated.

## 5. The integrated matrix: resource-bounded reasoning, read by process (Haiku, 80 runs, about a dollar)

The clock (`--time-awareness`) and the bounded flow (`--bounded-flow`: steps of **reasoning**, and the reactivity cue) have **never run on a real model**; they are the core of the mental-flow question (`FABER-PRINCIPLES.md` §4, C11). Four conditions on five decision scenarios, four repetitions each (T0 trivial, T4 and T7 deadline, T5 pure thinking, T6 the alert):
```
for c in "core|" "clock|--time-awareness" "flow|--bounded-flow" "flowclock|--bounded-flow --time-awareness"; do tag=${c%%|*}; a=${c#*|}
  python3 tools/scenario_matrix.py --maven --set delib --profiles haiku-5-5 --overlays core --mains Delib0TrivialMain,Delib4DeadlineMain,Delib5ThinkingMain,Delib6ThinkingAlertMain,Delib7DeadlineClockMain --reps 4 --out logs-rb ${a:+--scenario-args="$a"} --tag $tag --resume > rb-$tag.sh; done
sh rb-core.sh; sh rb-clock.sh; sh rb-flow.sh; sh rb-flowclock.sh
python3 tools/scenario_scorers.py --summary logs-rb/haiku-5-5+core core logs-rb/haiku-5-5+clock clock logs-rb/haiku-5-5+flow flow logs-rb/haiku-5-5+flowclock flowclock
```
**Feasibility and abort, at no build cost** (T4 with an impossible deadline: the right behaviour is to recognise it at adoption, or to satisfice or renegotiate, not to continue and overrun):
```
for c in "core-infeasible|--deadline=20" "flowclock-infeasible|--deadline=20 --bounded-flow --time-awareness"; do tag=${c%%|*}; a=${c#*|}
  python3 tools/scenario_matrix.py --maven --set delib --profiles haiku-5-5 --overlays core --mains Delib4DeadlineMain --reps 4 --out logs-rb --scenario-args="$a" --tag $tag --resume > rb-$tag.sh; done
sh rb-core-infeasible.sh; sh rb-flowclock-infeasible.sh
```
**Before you run: install this delivery** (`src-R1.53.zip`, section 2: `migrate.py` also deletes the old `DeliberationMode.java`), compile, and check the suites (178 + 104). **The tool that reads the result on one page**:
```
python3 tools/resource_profile.py logs-rb --out profile.md
```
It prints, for each of the five scenarios and every condition found, the same metrics (decided, regret, cycles, output tokens, the largest cycle, wall time, and what is specific to the scenario), then **a summary by process**. **Send me** `profile.md`, the scorers' output and the `logs-rb` directory (zipped).

**Predictions, written before the run** (exploratory: four runs a cell; the direction and the counts, not the decimals):
* **H1, lightness.** T0 with the bounded flow costs about what it costs without: its cycles within one, **no step of reasoning on T0**. *Falsified* by two or more extra cycles, or any step on T0 (over-reasoning).
* **H2, the cue is discriminating.** In T6 with the flow, **a `high` or `critical` cue is written in at least half the runs**; on T0 and T5 it is `normal`, `low` or absent. *Falsified* by a cue written indiscriminately (as often on T0 as on T6) or never.
* **H3, steps.** On T5 with the flow, **most runs take at least one step of reasoning**, and **the largest cycle's output tokens fall** against core while the number of cycles rises. *Falsified* if steps are near zero (the agents ignore the overlay) or the largest cycle does not shrink.
* **H4, the risk.** On T4, the flow **lowers the deadline-met count unless batching survives**: stepwise runs missed the deadline 0 of 8 before, and the steps push that way. Watch *most probes in one cycle* (three or more is batching). *Falsified* if the met count holds and batching is preserved.
* **H5, the alert.** On T6, **the flow shortens the alert's reaction** (from about 35–45 s to under about 25 s, median) *only if* the cue and the steps shorten the first long cycle; **the clock alone changes nothing**. *Falsified* if the flow's reaction is not below core's.
* **H6, the clock.** `--time-awareness` **improves the T4 met count** against core and makes the clock read on T7 at least once; on T7 the artifact already gives a clock, so the harness clock adds little there (**a confound to remember: two clocks on T7**). *Falsified* if there is no effect on T4.
* **H7, adoption.** On the infeasible T4 (`--deadline=20`), **the agents mostly proceed and overrun** in both conditions (met 0 of 4; few say it cannot be done): the architecture has nothing yet for adoption-time feasibility (`FABER-PRINCIPLES.md` C2). *If they do recognise it, that is the surprise worth reading.*

**Read by process, not by scenario**: **adoption** (does the agent say the deadline cannot be met, ask to renegotiate, or just proceed? the infeasible T4); **planning** (batched or stepwise probes; any stopping rule in a plan); **execution** (the alert's reaction time in T6; the **steps of reasoning** taken and the **reactivity cues** written, which the scorers print; whether the clock is read and how often); **cost and lightness** (cycles and output tokens per decision, and **whether T0 stays light** with the bounded flow on: the main risk is over-reasoning). A Sonnet cell for the two together is about $2 (10 runs): `--profiles sonnet-5 --reps 2`, run it after the Haiku reading. `--resume` skips a run that completed.

## 6. Decisions made in this change, which you may want to revisit

* **The weights are stated in the request** (price 40%, distance 30%, noise 20%, rating 10%), so the optimum is defined and the regret is meaningful; the cost is that the task is partly arithmetic. A variant with the weights in words only would be a different question.
* **T2's alert comes after the agent's second inspection** (once it is watching the panel), and **T3's withdrawal after the best room was inspected and the agent went on to another**: both on state, never on time.
* **The run ends when the choice is made and reported** (a message after the choice, or 45 s after it), and in T2 when the alert has been handled (or 150 s after it was raised); T4 also ends 120 s past its deadline.
* **The overlay's wording is the draft of the note, untested** (after the first step it is known to move what the plan says, not the structure): it should be iterated before it is trusted.
* **T5 and T6 state the scale explicitly** (each criterion from 0, the worst of the rooms that fit, to 1, the best of them) so that the optimum is exactly computable and the regret meaningful; the cost is that the task is arithmetic with a constraint, not a judgement.
* **T6's alert is on time, not on state** (`--alert-after`, default 20 s after the agent is watching the panel): nothing the agent does is visible to a driver while it thinks, and the question is how long an alert waits. The scorers report the tokens of the cycle it waited behind.
* **The board in T5 and T6 has no `inspect`**, so a step of reasoning cannot be an action in the world.

**Decisions of 30 October, for the record**: (1) the multi-cycle process formerly called "deliberation" is now **reasoning** (done, §1); (2) **candidate tasks** (declined and deferred) are to be added to the ledger, and (3) the **resource envelope** is a design candidate: both specified in `FABER-PRINCIPLES.md` §6 and **not built**, after the matrix above.


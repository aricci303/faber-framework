> Superseded on 26 Dec 2026 by `../README.md`.

# faber-clean

The **consolidated line** of the Faber research, implemented on its own: no arms, no options, no legacy paths, no comparisons. It exists so that the code can be read, reasoned about and extended by people, and so that follow-up work starts from a small tree that does one thing.

It sits **beside** the research tree (`src-R2.40.zip`, with its arms, switches and the DevL layer), which is untouched and remains the reference for every result in `FINDINGS.md`.

## What the consolidated line is

* **One agent**, the BDI-and-artifacts agent with the v2s system prompt (one text, 78,263 characters, `sha256 4db1f7a9582d`), one model (`claude-haiku-5-5`, `--model=` names another).
* **The mission as authored text**: an artifact with the properties `version`, `mission` (prose), and optionally `digest` and `change_note`, always in view; no operations. The seed goal is only a pointer to it (`my-mission`).
* **The rules as one flat observed property** where a case has a rule set (the expense approver's policy).
* **The observed view `ids-first` with focus once**: the observed artifacts are listed first, one line each, the long properties after them; a second FOCUS on an observed artifact registers nothing and tells the agent.
* **Reflexes, the clock, steps of reasoning, notices and signal values, always on** (what the v2 core asks for).
* **Three cases**: the inbox assistant (five requests, and the change session with a scripted principal), the building-support assistant (choose, alert, scope), the expense approver.

## State: 0.41.0 (`front` is the default strategy: the agent has the Episodes artifact announced in the body of the prompt, prompt cf8c7f9b0b5a; `-Dfaber.episodes=off` is the control m3, d49cd38fb237, byte for byte; no prompt text changed). Before: 0.40.4 (scenario 15 states the departure airport explicitly; 0.40.1: scenarios 28 and 29 wait for the agent to settle before the answer to its own question; 0.40.0: scenarios 34 OwnOffersTaken and 35 SeatWish, the two classes of issues in dev/design/ISSUE-CLASSES.md; 0.39.0: scenario 33 OwnOffers, the agent's own offers observed; scenario 32 NoQuestions, the agent's own questions; battery S13; batteries RGA and RGB, quick regression of the re-paced drivers; all drivers, cases and examples paced by events except the time scenarios, see dev/design/SCENARIO-USER-AND-TIME-AUDIT.md; settled probe fixed, scenario 28 has the user answer the Berlin question, battery EV2; battery EVT added; stage 1 of the event-driven scenarios: probes, NotesScenario converted; standing principle 2 recorded: scenarios do not rely on the wall clock, except those about time; standing principle recorded: the core-feature scenarios assume a well-behaved user; robustness to user input is a later, separate theme; EXAMPLE-SPEECH-ACTS.md added; documents only). 0.36.1 (SAT scored: 18 acts x 6 runs handled as registered; the residue is the agent's own offers; scenario 31, the definition as an explicit convention; the battery `baseline.sh SAT`). 0.36.0 (SAT first run scored: 17 of 18 acts as registered, the definition read backwards; scenario 31, the speech acts with a user who takes turns, `baseline.sh SAT`; agent and prompts unchanged). 0.35.1 (SAF 0.35.1 scored: acts named 96/96, 3 of 6 runs end-to-end clean, 3 with over-asking deviations; scenario 30 with longer delays, for a clean demonstration; agent unchanged). 0.35.0 (SAF scored: 6/6 right on all the acts, the timing of the script needs longer delays; scenario 30, the demonstration of the speech acts, `baseline.sh SAF`, tools/memory/speechact_trace.py; prompts unchanged). 0.34.0 (SAQ scored: 42/42, the baseline of scenario 29 is at the ceiling; groundwork for speech acts: scenario 29, `baseline.sh SAQ`, tools/memory/speechact_read.py, dev/design/MESSAGES-AND-SPEECH-ACTS.md; prompts unchanged). 0.33.1 (the audit prints a NOTE, not a WARNING, when a message for another matter satisfies the trigger of a goal that waits for the user; prompts unchanged). 0.33.0 (`-Dfaber.episodes=front`: the episodes text announced in the body of the prompt, `baseline.sh FR`, predictions registered; `on` now `4daa9d324708`). 0.32.1 (m4 certified as an opt-in extension; the filter note in query_episodes results; `baseline.sh E23`). 0.32.0 (the goal filter of the Episodes artifact also returns the messages and signals that arrived while the goal was open; an advisory [TriggerFidelity][NOTE] line for a satisfied one-shot trigger settled by a plan revision; the lightweight certification of the milestone m4 is registered in STATUS, `baseline.sh M4`, tools/memory/m4_measure.py; episodes prompt `e1dbe723994b`). 0.31.2 (the expectation text of scenario 28 corrected after its first run). 0.31.1 (scenario 28, the episodic-memory demonstration with its own example page, EXAMPLE-EPISODES.md, `baseline.sh EPD`, and the viewer tools/memory/episode_trace.py; the agent is that of 0.31.0). 0.31.0 (the Episodes artifact, extension, off by default, `baseline.sh EPE` and `EPS`; the agent with the switch off is that of 0.30.4). 0.30.5 (scenarios 23 to 27 for the episodic-memory extension, `baseline.sh EPQ`, the readers episode_read.py and past_questions.py; the agent is that of 0.30.4). 0.30.4 (m3 certified; an empty or null group means no group; the audit counts a plan revision as handling a trigger). 0.30.3 (tools: the scenario scorer reads the list of triggers). 0.30.2 (baseline.sh: the ALERT case, default against "+single"). 0.30.1 (baseline.sh: SCW and SCR now run the default against "+single", the control). 0.30.0 (THE MILESTONE m3: the list of pending triggers is the default, -Dfaber.triggers=single gives m2 back; the audit also counts a standing trigger as addressed when an action cites another goal whose plan was revised). 0.29.2 (scenario 22: a 60 s window counted from the question; the first SCW/SCR batch is scored in STATUS). 0.29.1 (the first SCW/SCR batch showed the list arm never ran: a switch cannot be a program argument; baseline.sh now takes " +list"; scenarios 21 and 22 corrected). 0.29.0 (the list of pending triggers with ids and groups, opt-in `-Dfaber.triggers=list`, prompt `d49cd38fb237`; default unchanged: m2, `b76af0c655c8`). 0.28.1 (SCD added: scenario 20, a request withdrawn mid-way; the agent is that of 0.28.0). 0.28.0 (THE MILESTONE m2: the attention rule is the default; header `prompt=m2`, prompt `b76af0c655c8`; `-Dfaber.attention=off` gives m1 = 0.26.0, `-Dfaber.prompt=v0.23` the earlier ones) / 0.27.2 (SCX and SCY, two variants of scenario 14 Forget) / 0.27.0 (the attention rule, opt-in: -Dfaber.attention=event, on the milestone; the default is still the milestone 0.26.0) / 0.26.0 (the milestone, CERTIFIED: the new default prompt `7e732fe9f7e2`, with the closing reason, the turn with no action and the timed WAIT on; `-Dfaber.prompt=v0.23` is the previous prompt and harness, the control) / 0.25.0 (the timed WAIT, opt-in: -Dfaber.timedwait=on, with -Dfaber.idle=empty; the default is 0.23) / 0.24.0 (the turn with no action, opt-in: -Dfaber.idle=empty) / 0.23.1 (SCF read on four batches, the reader corrected, the certification of the closing reason registered in STATUS) / 0.23.0 (the reason of a closing, opt-in, built: -Dfaber.closereason=on; the default is 0.22) / 0.22.2 (SCF registered; reader and baseline only) / 0.22.1 (record of SCS and SCT; no code change) / 0.22.0 (the FOCUS confirmation held inside a batched WAIT, built, not yet certified: the rollback is 0.21.4) / 0.21.4 (SC-O2 run, see STATUS) / 0.21.3 (scenario 19 B, SC-O2, built) / 0.21.2 (0.21.0 plus scenario 19, run once on the real model: see STATUS, SC-O, the operations and rich-detail probe; the agent is unchanged): the flat notebook AND the gist of closed goals are the DEFAULTS and CERTIFIED (the controls and one-switch rollbacks: `-Dfaber.notebook=off`, `-Dfaber.resolved=ids`)

The agent core, the text-only mission artifact, the **inbox cases** (the assistant and the change session), the **example** and the **building-support case** (with a reflex reference), the **expense approver** and the **17 feature scenarios** (01 to 13 with their variants) are clean and **verified identical to the research build** on what the model is sent (below). The tools for the logs are in `tools/` (see `tools/README.md`): see `STATUS.md` for exactly what is done, what is not, and what is next.

## Build and check

```
LIBS=<jars, colon separated>  bash build.sh        # compiles src/main into target/classes (Java 17)
LIBS=<jars, colon separated>  bash verify/check.sh   # records what the build sends the model, compares it with the frozen reference
```

`LIBS` is the org.json jar and the Anthropic SDK with its dependencies (or write `target/classpath.txt` with `mvn dependency:build-classpath -Dmdep.outputFile=target/classpath.txt`). The check records two scripted sessions (the inbox assistant, and the change session with the mission amended in the middle) and prints, for each, `verify: system prompt IDENTICAL; contexts 16 of 16 are one of the contexts the reference produced at that call` (14 of 14 for the change session, whose reference is 17 recordings of the research build because six of its contexts depend on timing, and which the report names); it exits 0, or shows the first context that is none of the variants and exits 1.

The feature scenarios and the example have their own check: `LIBS=<jars> bash verify/check-features.sh` records a scripted run of each scenario (the agent focuses the artifacts it finds and reads every manual) and compares it with recordings of the research build; the example gets a smoke check.

## The baseline run of the example and the feature scenarios

`bash baseline.sh A`, then `B`, then `C` (or `all`): 18 runs in three batches, in the order in which each batch teaches the most before the next is paid for (STATUS.md). Each batch writes `logs/baseline-<batch>-<time>/` with every log, its `.err` and a `summary.txt`; zip the folder and send it. `python3 tools/features/scenario_scorers.py LOG ...` scores the logs of the scenarios (they must be named like `Scenario03Main-1.log`).

## Run with the real model

```
export ANTHROPIC_API_KEY=...
export FABER_CLASSPATH_FILE=/path/to/research-project/target/classpath.txt     # or LIBS=<jars, colon separated>
bash build.sh                       # once (run.sh builds if target/classes is missing)
bash run.sh inbox 2                 # the inbox assistant, request 2; the log goes to logs/inbox-2-<time>.log
bash run.sh change                  # the change session
bash run.sh building alert           # the building-support assistant (cells: choose, alert, scope)
bash run.sh expense 1                # the expense approver (requests 1 to 6)
bash run.sh tictactoe --games=3      # tic-tac-toe: the agent plays O on a shared board against a scripted person (a probe of an interactive application; --filter=echo|turn|model: event filters, set by the application or written by the agent)
bash run.sh example                 # the counter example
bash run.sh scenario 5 NoInitialPlan   # feature scenario 5, variant NoInitialPlan (the variant is optional; 04: GregOnTime, GregUnresponsive; 05: AmbiguousSeedKind, NoInitialPlan)
```

`classpath.txt` is written, in the research project, by `mvn dependency:build-classpath -Dmdep.outputFile=target/classpath.txt`; the clean tree has no `pom.xml` of its own yet, so it borrows the research project's jars.

## Layout

```
src/main/java/faber/agent        the agent: cycle, ledgers, plan parsing, reflexes, prompt, model settings and client
src/main/java/faber/environment  artifacts and the workspace: the base classes, the standard artifacts, the text-only MissionArtifact
src/main/java/faber/run          how a scenario is run: ScenarioDriver, QuietStop, RunArgs
src/main/java/faber/worlds       a simulated world that more than one scenario or case uses (EmailArtifact)
src/main/java/faber/example/tictactoe  the tic-tac-toe example: the shared board, the scripted people, the judging of the agent's moves
src/main/java/faber/cases/expense  ExpenseApprover (requests 1 to 6), the expense system, the flat policy and the six claims
src/main/java/faber/cases/building  BuildingSupport (cells choose, alert, scope) with its option board and alert panel; faber.cases.MissionSeed is the pointer seed the cases share
src/main/java/faber/cases/inbox  InboxAssistant (five requests) and InboxChange (the change session, with the scripted principal)
src/main/java/faber/example      the minimal example: Main and SimpleCounter
src/main/java/faber/features     feature scenarios Scenario01Main ... Scenario13Main with their variants; faber.features.worlds holds their small worlds
src/main/resources/faber/agent   system-prompt.md
tools/  the readers, the scorer, the narrator and the audit for the logs of the clean tree (tools/README.md)
src/main/resources/faber/cases/inbox  the mission, version 1 and version 2
verify/                          the proof of equivalence: the scripted agent, the reference transcripts, the scripts
dev/                             the editing tool, the dead-code scan and the patches that produced this tree (a record)
DESIGN.md  STATUS.md  REMOVED.md
```


Read `DESIGN.md` for the decisions, `REMOVED.md` for every legacy item that is gone and the evidence that it could go, `STATUS.md` for progress.

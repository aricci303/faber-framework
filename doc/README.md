# Faber: documentation

Faber is a framework for LLM-based agents: a BDI agent (goals, intentions, plans) that perceives and acts only through artifacts, and whose reasoning is carried from turn to turn as a *mental flow*. This folder describes the **current version** (see `STATUS.md`). Everything older is in `history/` and `research/`.

## Main documents, in reading order

| Document | What it answers |
|---|---|
| `STATUS.md` | Where are we? Version, what is established, what is open, what is next. Short, and rewritten at each version. |
| `DESIGN.md` | How does the agent work today, and which decisions stand behind it? With the glossary. |
| `ISSUES.md` | What are the known issues, with class, state and evidence? What does a label or a battery name mean? |
| `SPECIFICATION-PRINCIPLES.md` | How should requests, interaction protocols, tools and manuals be written for the agent? |
| `WAIT-and-pending-triggers.md` | Design note: waiting, triggers, what starts a turn. |
| `EPISODIC-MEMORY.md` | Design note: the record of the past (the artifact `episodes-01`). |
| `MESSAGES-AND-SPEECH-ACTS.md` | Design note: messages as acts. |
| `BELIEF-LEDGER.md` | What a belief is in Faber, the words of the prompt on beliefs (in the default since 0.53.0), and scenarios 39 to 42. |
| `FABER-AND-MINIMAL-HARNESSES.md` | Design note (draft): Faber against a minimal harness such as Freehand; the properties of an agent, the versions, the hypotheses. |
| `examples/` | Two sessions read step by step: remembering the past, and reading speech acts. |

## Subfolders

| Folder | Content |
|---|---|
| `history/` | The past of the current code: `STATUS-LOG.md` (the full log: every version, battery, registered prediction and correction), the earlier design and README, superseded notes. Append-only: never edited to look better. |
| `research/` | The earlier research line (August to November 2026), before the code was consolidated: concepts, principles, the developmental-learning (DevL) pilot, the findings, the evidence. It describes code that is **not** in this project any more. Read `research/CONCEPTS.md` and `research/FABER-PRINCIPLES.md` for the ideas, not for the present state. |

## Conventions

* **Labels** have a prefix and are never reused: `ISS-05` an issue, `SP-A4` a specification principle, `FR3/C5` prediction C5 of battery FR3. Bare labels in the log (`E4`, `C5`, `L16`) are translated in `ISSUES.md`.
* **A new result** goes to `history/STATUS-LOG.md` (appended), then changes the row of the issue in `ISSUES.md`, and `STATUS.md` if the picture changes.
* **Predictions** are registered in the log before the run and not edited after it; a mistake is corrected with a new, dated entry.

## Build, check, run

Java 17. The jars (org.json and the Anthropic SDK with its dependencies) are given by `LIBS` (colon separated), or by `target/classpath.txt`, written by `mvn dependency:build-classpath -Dmdep.outputFile=target/classpath.txt`; `run.sh` also accepts `FABER_CLASSPATH_FILE`.

```
bash build.sh                              # compile into target/classes
bash verify/check.sh                       # the full check, no model call (about 27 minutes)
export ANTHROPIC_API_KEY=...
bash run.sh inbox 2                        # a case: inbox 1-5, change, building choose|alert|scope, expense 1-6, tictactoe
bash run.sh scenario 28 EpisodicDemo       # a feature scenario, 1 to 39, with its variant if it has one
bash baseline.sh FR3                       # a battery of runs; logs and summary in logs/baseline-<name>-<date>-<time>/
```

The default agent is `front` with the list of beliefs; without the list: `-Dfaber.beliefs=off`, or ` +no-beliefs`. The control without the record of the past is m3: `JAVA_TOOL_OPTIONS=-Dfaber.episodes=off`, or a battery entry that ends in ` +m3`.

## Where things are

| Folder | Content |
|---|---|
| `src/` | the agent (`faber.agent`), the artifacts (`faber.environment`), how a scenario is run (`faber.run`), the cases, the feature scenarios, the examples |
| `verify/` | the full check: scripted agents, the reference recordings (`golden/`), the pinned prompt hashes, the kept logs of real runs (`real-model/`) |
| `tools/` | the readers of the logs (`tools/README.md`) |
| `dev/prompt/` | the earlier versions of the system prompt and their differences; `dev/archive/` the old patch scripts |
| `logs/` | the batteries; `logs/archive/` the older ones. Log files are **not** in git (`.gitignore`): keep a backup. |

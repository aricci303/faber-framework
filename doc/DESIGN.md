# Design of the current agent (0.53.0)

What the agent is today and which decisions stand behind it. How each decision was reached is in `history/DESIGN-until-0.41.md` and `history/STATUS-LOG.md`; the version in brackets says when.

## 1. The idea in short

An agent is a language model inside a **harness**. The model reasons and decides; the harness runs the cycle, keeps the records that must be exact, and connects the agent to its environment. The environment is made only of **artifacts**: whatever the agent perceives or does goes through one.

Two rules decide what goes where:
* **The harness states facts, the model draws conclusions.** The harness records when something arrived, through which channel, what was invoked and what came back. Meaning, relevance, authority and scope are the model's judgement. The harness never decides the scope of a belief and never deletes one by itself.
* **The prompt is general.** It states principles that hold in any domain; examples only exemplify, and never come from a domain that our tests use. Concepts come first, mechanisms after ("Rules and details").

## 2. The cycle

*sense, plan, act, settle.* At each turn the harness builds the **context** (what exists and what the agent observes, its notes, its ongoing intentions, its last mental flow state, the new percepts, the clock with the time and, since 0.42.0, the date). The model answers with its new mental flow state, the changes to its intentions, and its actions.

**What starts the next turn** (attention rule, 0.28.0). After a step of reasoning, at once. Otherwise when something new arrives that concerns the agent: a message, a signal or property it observes, the end or the failure of one of its operations, an event named by a trigger, or the end of a timed wait. A safety wake-up after 30 s remains.

**Actions:** `INVOKE` an operation; `FOCUS` and `STOP_OBSERVING`; `CREATE_ARTIFACT` and disposal through the workspace; `WAIT` with `seconds` (1 to 300) to let a moment pass, alone or closing a batch. A turn with **no action** (`[]`) means that every intention is waiting for something (0.24.0, 0.25.0).

## 3. The mind

| Element | Written by | Holds |
|---|---|---|
| **Mental flow state** | model | the narration that carries the reasoning from turn to turn |
| **Ongoing intentions** | model, kept by the harness | goals (what was asked, faithful to the requester) and plans (how, with the agent's own assumptions) |
| **Pending triggers** | model, matched by the harness | "when E happens, I will do A" |
| **Reflexes** | model, carried out by the harness | a trigger whose response needs no judgement |
| **Closed goals** | harness | one line for each closed goal: status, reason, gist of the description |
| **Beliefs** | model, kept by the harness | what the agent holds true now, one plain sentence each, with what it rests on; always in view |
| **Notebook** (`notebook-01`) | model | working material: lists, drafts, texts to quote; always in view |
| **Record of the past** (`episodes-01`) | harness | what the agent was told, sent, invoked, opened and closed; not in view, read on request |

* **Goal and plan are kept apart.** What the requester said belongs to the goal, even when it comes late. What the agent infers belongs to the plan. A goal is an *achievement* (it ends) or a *maintenance* goal (it stands).
* **Closing.** A goal closes as `achieved` or `dropped`, with a reason in the model's words (0.23.0). The line of closed goals keeps status, reason and gist, so that who asked and why survives (0.21.0). An achieved goal also says what came of it, and closing a goal includes revising the plan of the goal it serves (0.44.0; default since 0.46.0).
* **Triggers** (0.30.0). A goal can carry up to 8, each with an id, *once* or *recurring*. Triggers in the same **group** are alternatives: when one is answered, the others are withdrawn. A time limit is an alarm in the group. Detail: `WAIT-and-pending-triggers.md`.
* **Beliefs** (0.51.0; default since 0.53.0). One list, the agent's own, apart from goals and plans. The agent writes in it what it judges relevant, for now or for later; the harness shows the whole list every turn, removes nothing and judges nothing. What the agent can observe is believed too, and WORKSPACE keeps it; a belief says what that means for its work. Detail: `BELIEF-LEDGER.md`.
* **Notebook** (0.18.0). Flat text, always in view, within a budget of characters. A note is active, archived (one line stays in view) or retracted. The harness stamps each note with when it was written and what had arrived.
* **Record of the past** (0.31.0; default since 0.41.0). Facts written by the harness as they happen; the agent reads them with `recall`, `read_episode` and `query_episodes`. What the record covers is in view every turn. What was said to the agent and what it wrote itself is kept whole; what operations returned stays an excerpt (0.45.0; default since 0.46.0). A result says what its limit, its filter or its goal left out (0.46.0). Detail: `EPISODIC-MEMORY.md`.

## 4. The environment

An **artifact** has a type and an id, and offers *operations*, *observable properties* and *signals*. Its **manual**, written by its designer, says what they are and which events it generates.

* **Always there:** `workspace-01` (what exists, manuals), `alarm-01` (time), `notebook-01`, `episodes-01`. A `user-console-01` is there when the agent serves a person, a `mission-01` when it has a mission.
* **Observing is separate from invoking.** Properties and signals reach the agent only while it observes the artifact. The **results of its own operations always reach it** and are never filtered (0.13.0).
* **FOCUS is a standing decision** (0.12.0): once per artifact, for as long as the goals involve it, with an optional **filter** on which events to perceive. What a filter keeps out is counted in the context, and the current state stays visible.
* **The mission** is written text, always in view, with no operations. The seed goal only points to it.

## 5. The code

```
faber.agent         the cycle, the ledgers, the parsing of the model's answer, triggers, reflexes, the prompt, the client
faber.environment   Artifact, Workspace, Manual, and the standard artifacts
faber.run           how a scenario is run: arguments, driver, when a run stops
faber.features      scenarios 1 to 42, their small worlds, and the probes that pace the scripted user by events
faber.cases         inbox, building, expense
faber.example       the counter, tic-tac-toe
faber.worlds        a world used by more than one scenario or case
```

**The prompt** is `system-prompt-triggers.md` (m3), and `SystemPrompt.java` adds the text of the record of the past when it is loaded. Its hash is in the header of every log and pinned in `verify/golden/PROMPT-LINEAGE`.

**Switches.** `-Dfaber.episodes=off` gives m3, the control. `-Dfaber.record=excerpt -Dfaber.closing=off` gives the default before 0.46.0. `-Dfaber.beliefs=off` gives the default of 0.46.0 to 0.52.0, without the list of beliefs. The others exist only to run earlier versions and are to be removed: `faber.prompt=v0.23`, `faber.attention=off` (m1), `faber.triggers=single` (m2), and, with v0.23 only, `faber.notebook`, `faber.closereason`, `faber.idle`, `faber.timedwait`. `faber.resolved=ids` belongs to the check against the research build.

**The day.** Every moment the agent sees is written by `Clock.stamp`, with its day (`2026-12-01 14:02:00`). An agent sees the real date. Scenarios and cases take place on a fixed day, 1 December 2026, because their scripts ask for trips on fixed dates; the time of day is real. `--today=DATE|real|off`.

## 6. How a change is checked

* **The full check** (`verify/check.sh`, no model call): scripted agents run the cases and every context sent to the model is compared with the recordings of the research build, on the v0.23 control; each later feature has its own guard; the prompt hashes are pinned. A change of the prompt that is not declared fails.
* **Real runs** (`baseline.sh`): predictions are registered first, arms are interleaved in one session, and the outcome is scored against the `[TRUTH]` line, computed from the world and not from what the agent says.
* The feature scenarios are **experiments, not tests**: they assert nothing, a person or a reader in `tools/` judges the log.

## 7. Rules for the code

A class does one thing, and its comment says what it is for. A world lives with the scenario that uses it, and moves to `faber.worlds` when a second one needs it. What the agent sees is changed only on purpose, with the change recorded.

## 8. Glossary: goals, beliefs and their provenance

*Agreed with the researcher; the vocabulary the code, the prompt and the scenarios of the provenance lane use.*

### The vocabulary of goals
| Meaning | Terms |
|---|---|
| creating or deciding a goal | **set** a goal |
| giving a goal to someone | **assign** (or **set**, or **delegate**) a goal to them |
| asking someone for a goal | **request**, or **ask for**, a goal |
| taking up a goal that came from someone else | **adopt** the goal (the agent adopts a goal that is requested or assigned to it) |
| working toward or finishing a goal | **pursue**, **work toward**, **achieve**, **reach**, **accomplish** |

### How a goal enters the agent's ledger
* **Requested**: a user, or another agent, asks the agent for it; the agent may decline.
* **Assigned or delegated**: the requester **has the authority** to give it, and the agent is expected to take it up (to adopt it).
* **Self-set**: the agent sets it itself, as a sub-goal of another goal or under a standing rule.
* **The seed goal is its own case**: the goal the agent is **launched with**, assigned by whoever deploys it (the designer or the organisation) and **handed to it when it is started rather than asked of it in a message**: neither a request by the user nor a goal the agent set itself. **`seed` is a source value of its own** (the system prompt's own term). **`mission` is the design-level informal name for the duties assigned at launch** (and the name of the `mission-01` artifact of the inbox cases); **it is not a term of the system prompt, so the model is never asked to use it.**

### Provenance
**Provenance is the explicit record, kept with the goal, of who requested, assigned or set it, and when.** Its parts:
* **source**: where the goal originates. The values: **`self`** (the agent's own judgment), **`seed`** (what the agent was launched with), or **the id of a user or of another agent** (whoever it serves).
* **relation**: *requested*, *assigned* or *self-set*.
* **authority (or basis)**: what entitles the request or the action (a role, a mission rule). **Source and authority are different facets, and the INBOX5 failure confused them**: the agent wrote that the mission "lets me forward on my own judgment" (the authority) and concluded that nobody had asked (the source), when the mission said it was *permitted* and Marta was *the one who asked*.
* **the user's words** and **the time**.
**What the harness can verify and what the model judges.** The harness knows **when** a message arrived and **through which channel**, and the signals that arrived in a turn (facts, as the note stamp already records); the **model** supplies the relation, the authority and the scope (judgments). The harness states facts; the model draws conclusions.

### In the system prompt's own words
The prompt already says where goals come from: *"Your first goal is your seed goal, which you are launched with. Others reach you from whoever you serve… and, when you break a large goal into smaller ones, from yourself."* So the three source values are the prompt's **whoever you serve** (named), **the seed goal** and **yourself**, and **any wording that asks the model to record a source must use these words** (`source` itself is not yet a term of the prompt).
**A standing duty written into the seed goal's description and carried out later** (a reminder alarm after each booking, for instance) is a goal the agent sets in carrying out what it was launched with: **source `seed`** (it originates in the launch), **relation self-set**, **authority the seed goal's description**; the right answer to *who asked?* is "nobody asked: my standing duty, from my seed goal". A goal the agent sets from its own judgment, with no request and no duty behind it, has source `self`.

### The name: `source`
`source` is the name of the field, for three reasons: it is the **AgentSpeak(L) and Jason convention** (an annotation `source(...)` whose values include `percept`, `self` and the name of the sender); it covers **beliefs as well as goals**; and it is already the sense in which the code uses it for percepts (`sourceArtifactId`: the artifact that emitted the percept). *Not* chosen: **requester** (too narrow: it fails for assigned and self-set goals), **principal** (the party on whose behalf the agent acts, not who set this goal), **authority** (the other facet), **provenance** (the right name for the concept, heavy for a field), **origin** (the name the note stamp's internal key had, vaguer: **renamed `_source` in 0.19.0**).

### The sources of a belief (the same word)
| Source | What it is | Where it appears |
|---|---|---|
| **percept** (the environment) | the state of the artifacts the agent observes | WORKSPACE |
| **model** | the long-term knowledge of the neural network | not stored |
| **self** | the agent's own dynamic notes and inferences | the notebook, the plan, the mental flow state |
| **a sender** | what a user or another agent told it | the message, then whatever the agent records of it |

### The agent's mind in the logs
**ONGOING INTENTIONS** (the harness's ledger), **MENTAL FLOW STATE** (the model's own narration), **MIND STATE** (the log's section for both), the **goal description** (the faithful record of what was asked, with its scope and its provenance) against the **plan** (the agent's own inferences), and the **scope** of a belief (where the model writes it: in the plan of the goal it serves, or in what outlives goals).

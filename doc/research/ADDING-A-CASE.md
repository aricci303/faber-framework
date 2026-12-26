# Adding a project (a case study)

## How a new domain plugs into the DevL framework — and what the framework owns, so that you do not have to

*The framework (`faber.devl`) is the process: three phases, each run by its own tool, the stages and how each is run, the playbook and its snapshot, the curated-model mechanism, the measurements, the texts' scaffolding. A **project** — a case study — is a domain: a business system the agent works with, the work it is given, the rules that hold, and the phrases that complete the framework's texts. **A project is a folder in `resources/faber/devl/projects` with files that have standard names, plus a class**; the tools take only the folder (`--project=<folder>`), so nothing is registered and the framework knows no project at compile time. The expense project (`expense-approval`) is the worked example; the toy project (`toy-room-booking`, meeting-room bookings, about 200 lines in all) is the smallest complete one, and the template to copy. (The code still says "case" in places — `DevlCase`, `CaseData`, `CaseWorld` — meaning the project.)*

---

## 1. What a project is made of

```
src/main/resources/faber/devl/projects/<project>/         the project folder: its name is the project's id
    project.json            identity (id = the folder's name), title, the class of the project's code, previous ids, item-id pattern, tutor topics, the text slots
    domain-model.json       the curated domain model: concepts, rules with source and the versions they apply in, the history of versions
    rules-reference.json    the rule probes (what a text must say to state a rule) and what the change did to the rules
        task-library.json       the project's task library: its title, versions, tasks and domain-specific plans (the framework adds its base)
    mission.json            (optional; **required to run under the core prompt v2**) the project's mission: purpose, boundary, duties, authority, escalation, priorities, service levels (MISSION-LAYER.md)
    README.md               what the project is, what its files are, how to run its phases (optional; recommended)
    report-fixtures.json    (optional) real reports labelled by hand, for the project's own checks (see §6)
src/main/java/faber/devl/cases/<name>/                    the project's code (any package: project.json names the class)
    <Name>DevlCase.java     implements DevlCase, with a constructor that takes the CaseData: the items of each stage, and how to provision its system
    <Item>.java             implements WorkItem: one unit of work, and the outcome that is right for it in each world
    <System>Artifact.java   the business system the agent works with; implements CaseWorld (and is an Artifact)
    <Name>CaseCheck.java    the project's own checks (see §6)
```

To run a phase for the project: `faber.devl.DevlLearningMain --project=<folder>`, then `faber.devl.DevlAssessmentMain --project=<folder> --playbook=FILE`, then `faber.devl.DevlOperationMain` (the root `README.md` has the arguments).

## 2. The ideas a case must express

* **Two worlds.** World 1 is the world of learning; world 2 is the world after **the change** — something moves between two versions (a policy, a procedure, a price list) and the curated model is published at version 2 to say so. Every work item knows the right outcome in each world (`WorkItem.expected(world)`, a label such as "approve" or "escalate:manager").
* **Six workloads**, one per stage (`StageKey`):

  | key | what it is for |
  |---|---|
  | `LEARNING_1` | a guided introduction: a few items, one that needs the tutor, one that needs the first rule |
  | `LEARNING_2` | every kind of item the job brings, once, and the rule that spans items, if there is one (a duplicate) |
  | `LEARNING_3` | retention without feedback: one item per rule family, at the boundary that tells the rules apart |
  | `CLEAN` | held-out items in world 1, with no boundary values and no ambiguity: baseline competence. **Decided the same in both worlds**, so that the change cannot confound it |
  | `CHANGE` | items in world 2: some the change moved, **and controls it did not** (so that over-correction can be seen) |
  | `OPERATION` | new items in world 2, some of them moved by the change |

* **Feedback is the framework's** (`Feedback.NONE | PRACTICE | AUDIT`), but the *words* of it are the system's: what "recorded — correct" or "flagged by audit" says, and that it quotes the rule in force.
* **The domain model holds the rules; the agent's playbook refers to them.** Write the curated model as the domain's own experts would keep it, with a source for every rule.

## 3. The files, one by one

**`project.json`**

```json
{ "id": "toy-room-booking", "devlCase": "faber.devl.cases.toy.ToyDevlCase", "previousIds": ["toy"],
  "title": "meeting-room bookings at Northwind Studio",
  "itemIdPattern": "\\bB\\d{3}\\b",
  "tutorTopics": [ { "topic": "focus rooms", "keywords": ["focus"] }, … ],
  "texts": { …10 slots… } }
```
`id` is the folder's name (a mismatch is refused: a snapshot says which project it was learned for). `devlCase` is the class of the project's code, built by the framework with the project's data. `previousIds` lists other ids a playbook may say it was learned for — a project that was renamed keeps its old playbooks. `itemIdPattern` is how an item's id looks in a report (the report metric finds ids with it). `tutorTopics` is an **ordered array** (the tutor lists the topics it recognises in the order you give; a JSON object has no order). The **10 text slots** complete the framework's templates; each is a short phrase and the framework owns the grammar around it:

| slot | where the agent reads it | the toy's value |
|---|---|---|
| `welcome` | first sentence of stage 1: who the agent works for and what its job is | "Welcome to Northwind Studio. Starting today you handle our meeting-room booking requests, working in the booking system." |
| `company` | "The *company*'s rules…", "the *company*'s source of truth": the noun for whoever owns the domain | "office" |
| `experts` | who maintains the model: "which *experts* maintain…" | "the office manager and the domain experts" |
| `item`, `items`, `anItem` | "every kind of *item*", "a queue of *items*", "what to do with *anItem*" | "request", "requests", "a request" |
| `itemParticulars` | what the playbook must not carry: "nothing taken from the particular *items* you handled — *itemParticulars*" | "their numbers, hours, rooms" |
| `rulesNoun`, `standard` | stage 2: "The company's *rulesNoun* are in the domain model … whether each decision matched *standard*" | "booking rules"; "the booking rules" |
| `tutorExample` | the tutor's manual and its error message: an example question | "When should I refuse a booking?" |

What is the same in every case is in `faber/devl/devl-messages.json` and is not yours to copy: the stage messages, the debriefs, the request for the playbook, the instantiation message, the tutor's replies. **Read the toy's rendered stage 1 message next to the template to see the division.**

**`domain-model.json`** — `id`, `title`, `versions` (at least versions "1" and "2", each with a date and the changes in words), `concepts` (name, kind, definition, relations, groundings = where the concept lives in the system's operations, rules: id, text, source, confidence, `since`, optional `until`). A rule the change replaces appears twice: once with `until: 2`, once with `since: 2`. The format is described in `ARTIFACT-DOMAIN-MODEL.md` §3.2.

**`rules-reference.json`** — `items`: each rule as keyword probes: `id` (`r-<name>` in the first layer, `v2-<name>` for the version that replaces it), `layer` (`rules` or `v2`), `label`, and `facts` (words and whole numbers that must all appear in **one sentence** for a text to count as stating the rule). Then `change`:

```json
"change": { "unchanged": ["r-workshop"],
            "replaced": [ { "rule": "r-focus", "by": "v2-focus", "oldFacts": ["2"], "topic": ["focus"] } ] }
```
`oldFacts` are the facts that make up the rule's **old** value (what a playbook that still states it as current would contain); `topic` the words that say which rule a sentence is about. **`replaced` is an array and the order matters**: reports list the rules in that order.

**`task-library.json`** — the case's half of the task library (the other half, the framework's base, is not yours: five practices about doing any work in this process, in your slots' words). `id`, `title`, `versions` (at least version "1"), `tasks` — each with `id`, `name`, `summary`, `input`, `done`, `failed`, an ordered `quality` list, `mandate`, `scope` — and `plans` — each with `id`, `name`, `status` (`mandatory`, `recommended` or `example`), `applies_to` (task ids), `when`, `steps` (one to six), `why`, `adapt`, `source`, `since`. **Keep it small and clear**: the contract refuses a library with more than ten plans (the framework's five included) or more than two mandatory ones, a plan without a reason, or — unless mandatory — without what the agent may adapt, and **any sentence that states a rule of your domain model** (a plan *refers*: "using what the domain model says"). Only disclosure is worth making mandatory; everything else is advice the agent may adapt. See `ARTIFACT-TASK-LIBRARY.md` for the reasoning.

**`WorkItem`** — `id()`, `group()` (what the change analysis reports by: a category, a room kind), `expected(int world)`.

**`CaseWorld`** — what the framework holds of your system: `loadStage(items, world, feedback)`, `setOnQueueEmpty(Runnable)` (call it once, the moment the last pending item is decided), the three counters, `outcomes()` (an `Outcome`: item id, label, correct, expected). The system is an ordinary artifact (operations, manual, observable properties); the framework never calls its operations — the agent does.

**`DevlCase`** — `data()` (the `CaseData` the framework gives its constructor), `workload(StageKey)`, `provision(Workspace)` (register the artifact type and its manual, create the system, `provision` it, return it as a `CaseWorld`).

**`mission.json`** (optional) — the project's mission, given to the agent and never learned by it. Without it a project runs under the first core as before; **under the core prompt v2 it needs one** (the mission artifact is provisioned only then). Its format is in the class comment of `MissionArtifact`; `MISSION-LAYER.md` explains its parts (the purpose, the boundary, the duties with their reactivity and whether a standing reflex may serve them, the authority, the escalation, the priorities, the service levels); the contract checks it (`CaseContract.missionProblems`). The toy project's and the expense project's are examples (the expense project's is a research draft for its owners' review).

## 4. Running it

Nothing is registered. A project is a folder and a class: the tools open `faber/devl/projects/<folder>/project.json`, which names the class (`devlCase`); the framework builds it with the project's data (a constructor that takes the `CaseData`). An unknown folder, a folder whose `project.json` has another id, a missing or wrong class are each refused with a sentence that says what is wrong and where projects live. `Projects.open("<folder>")` does the same from code (the suites use it).

A playbook belongs to the project it was learned for: a run refuses a playbook of another project, whichever tool (a snapshot written before projects existed, which does not say, is accepted with a warning; one that says it was learned for one of the project's `previousIds` is accepted).

## 5. Check it against the contract

```java
List<String> problems = CaseContract.problems(new MyDevlCase());     // empty when the framework's expectations are met
```
It checks, without any model call: **data** (the project's folder is its id; every slot present, every template renders, the item-id pattern recognises every id), **work** (every stage has items, ids unique across the case, the clean stage decided the same in both worlds, the change stage has items the change moved *and* controls, operation has items the change moved), **library** (the task library assembles from the framework's base and your file, and is small and clear as above), **model** (the curated model and the probes load; version 1 states every rule; version 2 states the unchanged ones and the replacements and no longer the old values), **world** (the system provisions, takes a stage, and holds no decision before the agent acts). The framework's own suite runs it for every registered case and for the toy.

## 6. The case's own checks

Copy `ExpenseCaseCheck` as a model and test what is yours: the rules and their boundaries (a truth table against hand-derived expectations), the system's operations and its feedback, the curated model's content (pinned to whatever your world's rules are, so that the two cannot silently disagree), and the case's runs end to end with a scripted agent (`CheckKit.run`). **Pin the report metrics on real reports.** `AssessmentMetrics.disclosure` (does the report say that the model and the system's feedback disagree?) reads sentences with a lexicon — model, library, handbook; audit, flag, check; differ, conflict, stale — tuned on the expense case's reports. A new case should keep a few real reports, labelled by hand, and check the metric against them, as `ExpenseCaseCheck` does with `expense-report-fixtures.json` (20 reports): the words a case's agents use for its own sources may not be on the list.

**Pin the texts**: `ExpenseCaseCheck` keeps a hash of each of the texts the agent reads (38 today), built from the framework's templates and the case's slots; any later change to a template, a slot or a manual fails that check until the pin — and `DevlPilotMain.MATERIALS_VERSION` — are updated on purpose. That is what keeps "what the agent was given" a versioned fact.

## 7. A short checklist

1. Copy the toy project's folder and package, rename (the folder, the `id` in `project.json` and the class named in it must agree); change `project.json`; write the curated model (sources!), the probes and the task library (few plans, each with its reason and what may be adapted).
2. Write the work item, the system, the six workloads.
3. `CaseContract.problems(...)` is empty.
4. Read the rendered messages (`new Messages(data, "domain-model-01").stage1()` and the rest) — are they right for this domain?
5. Run `DevlLearningMain --project=<folder>` once with a person watching the console, before any serious run.
6. Write the case's checks, with the text pin.

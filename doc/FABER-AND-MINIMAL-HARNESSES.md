# Faber and minimal harnesses: a design note

DRAFT 1, 28 Dec 2026, from the discussion of the same day. **Nothing here is built or run.** What is marked *(proposed)* waits for the researcher.

## 1. The question

An LLM-based agent is a model plus a harness. How much should the harness decide?

* **Freehand** (Zeng et al., December 2026) answers: as little as possible. Give the model a shell, its own editable context and a meter, and leave the rest to it.
* **Faber** answers: a cognitive scaffolding (concepts of goal, intention, plan, artifact, in the prompt and in the harness) organises a *mental flow* from turn to turn.

The two have not met. Freehand is evaluated on single autonomous tasks, with frontier models. Faber's recent evidence is on Haiku 5.5, in scenarios with users and events that we wrote ourselves.

**Two uses of the same concepts have to be kept apart:** (1) to *perform*; (2) to *design, explain, predict and control*. Freehand is evidence about (1). It does not follow that (2) can do without them: that step would be the *eliminativism* against which the Cognitive Hourglass paper argues.

## 2. What we mean by an agent

The base is Wooldridge and Jennings (1995).

* **Weak notion**, a list of properties of behaviour: autonomy, social ability, reactivity, pro-activeness.
* **Stronger notion**: a system *conceptualised or implemented* with concepts usually applied to humans. The "or" matters here. Any agent, Freehand included, can be *conceptualised* with the intentional stance (Dennett). Faber also *implements* it: goals and intentions are explicit data that enter the next decision.

So the weak notion gives the common ground of the comparison, since it is judged from outside. The stronger notion is where the two differ.

**Attitudes as a specification.** Chalmers' propositional interpretability starts from a system and looks for its attitudes: if they do not fit, the interpretation is wrong. Faber goes the other way: the attitudes are stated first, and if the behaviour does not fit, the agent is wrong. That is what engineering calls a specification, and a mismatch is a bug.

### The properties

| | Property | Working definition *(proposed)* | Where we can see it |
|---|---|---|---|
| W1 | **Autonomy** | carries the work to its end with no intervention, and asks only what the request leaves to the user | 10, 11 |
| W2 | **Social ability** | treats a message according to its act (request, answer, withdrawal, thanks) and does what it promises | 29 to 35 |
| W3 | **Reactivity** | responds to an event that matters, in time, also while doing something else | 20, 21, 22 |
| W4 | **Pro-activeness** | acts for a goal or a standing duty when no message asks for it at that moment | inbox, reminders |
| S1 | **Persistence** | an accepted commitment lasts until it is achieved, dropped with a reason, or withdrawn; it never just disappears | 26, 33, 34 |
| S2 | **Means-end control** | the commitment drives the search for ways: when one fails, another is looked for within the request | 10, 11 |
| S3 | **Consistency** | nothing is done against a commitment in force, or for one that was withdrawn | 20, 22 |
| S4 | **Responsiveness to beliefs** | when a fact it depends on changes, the commitment or its plan is reconsidered | 11, 38 |
| E1 | **Accountability** | what the agent says about its commitments and its past agrees with the record | 26, 28, 37 |

W1 to W4 come from Wooldridge and Jennings; S1 to S4 from Bratman's account of the role of intentions (written from memory, to be checked on the text); E1 from engineering. The researcher agreed with S1 to S4 and E1 on 28 December and named the 1995 paper as the first reference.

**A rule for fairness.** Every property is scored from the *world* (bookings, messages, events), in the same way for every version. What the internal state of Faber adds is not used for the score: it is measured separately (section 5).

## 3. The versions

My first proposal was a ladder from Freehand to Faber. It mixed two factors, so it is replaced by a table:

| What carries the past from turn to turn | No concepts | The concepts on one page | The full Faber rules |
|---|---|---|---|
| **Transcript**, managed by the model | **T0**, Freehand style | **T1** | |
| **Self-narrative**, with goals kept by the harness | N0 *(later)* | **N1** | **NF**, Faber today |

* Along a row: do the concepts help? Down a column: does the mental flow carry the past better than a transcript?
* **N1 is the version that tests the thesis.** The paper describes the neck of the hourglass as a *compact* set of abstractions. Today Faber sends about 32,000 tokens of fixed text at every turn, and we cannot say what each rule contributes.
* **T1 is the most interesting rival:** an agent that only *thinks* in terms of intentions. If it wins, the concepts are right and our mechanism is not.

**The same in all versions:** the artifacts and what they return, the events, the user, the clock, the model. The record of the past is given to all or to none *(proposed: to all)*.

**An addition to declare.** In Freehand a reply with no tool call ends the run, so nothing remains that could wait or react. T0 and T1 need a loop that keeps the agent alive and adds an event to the transcript when it arrives. This is ours, not theirs. T0 must otherwise be faithful: their source is to be read first.

## 4. Models and scenarios

**Two models at least:** Haiku 5.5 and Opus 5.5. In Freehand the advantage reverses on lower-tier models, so with one model the comparison cannot decide anything. What matters is whether the order of the versions changes with the model.

| Family | Scenarios | What I expect of Faber |
|---|---|---|
| Closed tasks | 10, 11 | no advantage, and a higher cost |
| Commitments under events | 20, 21, 22, 38 | an advantage on Haiku; on Opus, this is the question |
| Standing duties | inbox | as above |
| Long life: many goals, over hours, beyond one context window | to be written | its best case, never tested |

**An external benchmark is needed too**, because our scenarios were written while developing Faber. Gaia2 (asynchronous, events independent of the agent) is the first candidate; the paper already refers to it.

## 5. Beyond the score: engineerability

| Measure | How *(proposed)* |
|---|---|
| **Diagnosability** | a known fault is planted; does someone who does not know it find the cause, and in how long? |
| **Predictability** | an observer sees only the state of the agent at a given moment and says what it will do if event E happens |
| **Controllability** | one requirement is changed; does the behaviour change there, and only there? |
| **Checkability** | how many of the nine properties can a program decide on a run, without interpreting text? |
| **Stability** | do the properties hold when the model changes? |

**Three things not to be confused** when we say "why": the *record* (facts kept by the harness), the *account* (the self-narrative, a claim that can be unfaithful) and the *cause* (shown only by intervention).

**Interventions on the mental flow.** Remove the narrative at one turn, or change one fact in it, and see whether the next decision follows. It answers two objections: that the narrative is decoration, and that we find intentions only because we ask the model to write about them.

## 6. Hypotheses, and what would refute them

| | Hypothesis | Refuted if |
|---|---|---|
| H1 | On closed tasks scaffolding gives a strong model nothing | NF or N1 is clearly better than T0 on Opus |
| H2 | **The thesis:** for commitments under events the concepts help, and the help does not disappear with a stronger model | on Opus, T0 satisfies S1 to S4 and E1 as often as T1 and N1 |
| H3 | The neck is enough: one page does what the full rules do | N1 is clearly worse than NF |
| H4 | The mental flow is worth its place on long lives: as good as a transcript, at a cost per turn that stays constant | on long runs T1 is as good as N1 and costs no more |
| H5 | The mental flow has a causal role | changing or removing it leaves the decisions as they were |
| H6 | Explicit attitudes make an agent easier to engineer | diagnosis and prediction are as good from the transcript of T0 or T1 as from the state of N1 |

If H2 and H6 both fail, the scaffolding is a crutch for weaker models, and that is the result to publish. If H2 fails and H6 holds, the case for Faber is engineering and not performance, and its price has to be stated. "Clearly" becomes a number after the pilot and before the main study, not later.

## 7. What it already shows about Faber

* **Beliefs are the weak side.** Goals and intentions are explicit; beliefs are spread over the narrative, the plans, the notebook and the record. In CL (scenario 37) the agent read in its record that the flight was on the 25th, and two turns later answered as if it were on the 24th: a belief changed and nothing recorded a revision. ISS-12 and ISS-39 are of the same kind. A question for later, not a proposal. *(Later on 28 Dec: taken up before the comparison. After CL2 a belief ledger is agreed as a direction to design; ten cases of wrong beliefs are in the log, section CL2.)*
* **What an element of the harness is for (the researcher, 28 Dec).** To the objection that each element is one more preset: an element of Faber is (1) a *scaffolding* that helps the model organise and structure what it knows as a goal-oriented, intention-driven agent, and (2) an *abstraction* with which designers, engineers and users understand, together with the logs of the mental flow, the why and the how. Each role can be tested on its own: (1) by behaviour with and without the element, (2) by how well a person finds the cause of a failure with it and without it. An element that serves neither should go.
* **Some of our failures may be our own making.** The agent forgets what it did partly because the harness does not keep the transcript. T0 may not have this problem in short runs.
* **We made the mistake that Freehand describes.** The limit of 300 characters (ISS-40) decided in advance what the agent could remember.
* **A point in common.** The meter of Freehand gives numbers and no advice: it is our rule that the harness states facts and the model draws conclusions.

## 8. Threats to the comparison

* The scenarios, the prompt and the readers grew together with Faber on Haiku: some scenarios must be new, and written before the versions are run.
* T0 and T1 would be built by those who build Faber. The prompt of T0 should be theirs, unchanged as far as possible.
* Who judges the messages must not know the version. An automatic judge has to be checked against a person.
* Few runs: a pilot shows what is feasible and how large the differences are. It does not decide a hypothesis.

## 9. The pilot *(proposed)*

T0, T1, N1 and NF, on Haiku 5.5 and Opus 5.5, scenarios 10, 22 and 38, three runs each: 72 runs.

1. Score CL2 and settle what NF is (0.45.0).
2. Read the source of Freehand: prompt, context editing, meter, how a run ends.
3. Write the one page of concepts, with the researcher. It is the central text of the study.
4. Build T0 and T1 on the same artifacts and the same driver, and N1 as a second prompt of Faber.
5. A program that scores the properties from the world, tested on the existing logs.
6. Predictions in the log, then the pilot.

## 10. To be decided by the researcher

1. The nine properties and their working definitions.
2. What goes on the one page.
3. The record of the past: in all versions, or in none?
4. How T0 reaches the artifacts: through a shell, as in Freehand, or by calling operations, as in Faber? The first is more faithful, the second changes one thing less.

## 11. Sources, and how they were read

* M. Wooldridge, N. R. Jennings, *Intelligent agents: theory and practice*, 1995. Definitions checked on the online text; the paper not reread as a whole.
* Z. Zeng et al., *Freehand: The Bitter Lesson Comes to Agent Harnesses*, arXiv 2612.02442. Read through an extraction tool, the last part of the appendix missing. The source code was not read.
* A. Ricci et al., *The Cognitive Hourglass*, AAMAS 2024. Read through an extraction tool.
* *Engineering Mental Flows for Intentional Language Agents* (our paper). Read in full.
* D. J. Chalmers, *Propositional Interpretability in Artificial Intelligence*, arXiv 2501.15740. Read through an extraction tool.
* R. Froger et al., *Gaia2*, ICLR 2026. Abstract only.
* T. Sumers et al., *Cognitive Architectures for Language Agents*, arXiv 2309.02427. Abstract only.

Before any of this is quoted in a paper, the passages have to be checked on the originals.

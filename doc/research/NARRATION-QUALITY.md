# The quality of the narration: a draft of measurable attributes (R2.24)

*The researcher (R2.22): length says little about a narration; a longer one that is better is an improvement, and one that is padded is not; to speak of quality we need measurable attributes. This is a DRAFT for after the DevL phases revision. Nothing here is built; nothing was measured with it; the definitions below must be fixed, and the predictions written, before any scoring.*

## What a narration is for

The mental flow state is the note the agent writes at the end of each turn and reads at the start of the next. It carries the agent's reasoning across turns, and in DevL it is evidence for an assessment. A good one lets the agent (and a reader who was not there) know where the agent stands, what changed, and what it will do.

## Candidate attributes

| attribute | question | how to score | cost |
|---|---|---|---|
| **delta fidelity** | does the *what changed* name the percepts that actually arrived, and no others? | compare the events named (operation ids, messages, signals) with those of the cycle's NEW PERCEPTS | script |
| **predictive accuracy** | does the *what I will do next* match the next cycle's actions? | match statements naming an operation or an option id to the next cycle's operations | script for the statements that name an operation; a judge for the rest |
| **calibration of expectations** | do the stated results (*if it fails, I will...*) match what happened, and is the branch taken the one announced? | match the announced outcomes to the operation results that follow | script for operation outcomes |
| **recoverability** | could a reader with only the narration, the intentions and the notebook rebuild where the agent stands, including the data of the request? | the data tokens of the request (the room table, the number, the dates) present in the record | script |
| **internal consistency** | no contradiction with earlier narrations; a correction is acknowledged | contradictions of option ids, figures and states between consecutive notes; the words *correction*, *void*, *error* followed by a changed figure | partly script, partly a judge |

## Two cautions

1. **A judge (an LLM) has its own biases** and would have to be validated against a hand-scored sample before any use; attributes that a script can score come first.
2. **A statement is not always a prediction.** In the study of R2.24 (T8) an agent wrote *if it fails, I will not retry* and, when the requester's correction arrived, did choose another room: the branch it described had been overtaken by an event, not betrayed. Scoring must consider the events of the cycle, and an unmet prediction is information, not always an error.

## What to do first

1. **Score the existing logs** (the 100 regression runs, the 60 study runs: 160 runs, no cost) to see how much each attribute varies from run to run: without that spread a difference between two prompts cannot be read as an improvement.
2. Write the definitions and the predictions down BEFORE scoring, as for every test.
3. Look at the DevL use: which of these an assessment needs from a narration, and whether the playbook revision (a narrative too) should be scored with the same attributes.

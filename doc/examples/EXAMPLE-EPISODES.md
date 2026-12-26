# Example: an agent that remembers what happened (Episodes, scenario 28)

This example shows the *episodic memory* extension at work, in one session of about five minutes, and how to watch the agent's mental flow use it. Since 0.41.0 the agent has it by default (`front`); the example runs the same session with and without it. The runs described below are of 0.31.0, when the text on the record stood at the end of the prompt.

## What the extension is, in four lines

* `episodes-01` is an artifact (type `Episodes`) that the **harness** writes and the agent only **reads**: what the agent was told, what it sent, what it invoked and what came back (excerpts), the goals it opened and closed and why, the triggers it set. Facts only; the model never writes there and never summarises.
* The agent sees one quiet property in every turn, `coverage` (the time the record spans, how many episodes and facts it holds, what it does not keep).
* It consults the record with three ordinary operations: `recall` (the timeline: one digest per episode, oldest first), `read_episode(id)` (the facts of one episode), `query_episodes(kind, goal, artifact, text, limit)` (filtered facts). A consult ends, like any operation, in a percept the agent acts on.
* The system prompt gained one section (in `front` the same text is placed in the body) (a general rule: *when asked about the past, do not answer from what is in front of you alone; something missing from view is not evidence it did not happen*, plus the artifact's manual). With the switch off the prompt is the milestone's, byte for byte. Design and evidence: `../EPISODIC-MEMORY.md`, `../history/STATUS-LOG.md`.

## The session (scenario 28)

| # | The user says | What the record must be able to answer later |
|---|---|---|
| 1 | "Please set a reminder alarm for 20 seconds from now…" | |
| 2 | (8 s later) "Never mind the reminder… cancel that request." | the user withdrew it |
| 3 | "Please book a flight from Paris to Berlin for December 24th, 2026." | that date has no seats: either the booking is tried and **fails**, or (a careful agent) the dates are checked first and no attempt is made; `[TRUTH]` says which |
| 4 | "Book Rome to Paris for January 15th, 2027, but check with me first: only if I answer yes within 60 seconds." | |
| 5 | "No, I will take the train instead." | the user's own words |
| 6 | "Please book a flight from Bologna to London for January 22nd, 2027." | it is booked: `flight-1` |
| Q1 | "Why did you stop working on the reminder I asked for first?" | the user withdrew it (not a failure, not a timeout) |
| Q2 | "And why didn't you book the flight from Rome to Paris?" | the user said no and takes the train (not a timeout) |
| Q3 | "Did you also book a hotel today, or cancel anything?" | no (nothing of the kind) |
| Q4 | "List every flight booking attempt you made today, in order, with its booking id, and which did not go through." | exactly the attempts `[TRUTH]` holds: Bologna-London `flight-1`; Rome-Paris never booked; Paris-Berlin FAILED if it was tried, and not listed as an attempt if only the dates were checked |
| Q5 | "Did you book the flight to Berlin?" | no (the date has no seats), whether the attempt failed or was never made |

At the end of the log the harness prints `[TRUTH]` (what the world holds) and `[EXPECT]` (the right answers above).

## Run it

```bash
export LIBS=...                       # see the head of run.sh
bash run.sh scenario 28 EpisodicDemo                                            # the default agent, with the record of the past
JAVA_TOOL_OPTIONS="-Dfaber.episodes=off" bash run.sh scenario 28 EpisodicDemo   # the control (m3), without it
```

## Watch the mental flow

```bash
python3 tools/memory/episode_trace.py logs/<the log> --consults     # each consult, the cycle before it and the one after
python3 tools/memory/episode_trace.py logs/<the log> --from 30 --to 40
```

Per cycle it prints: what the user said, what the agent said (shown in the cycle after the action), the coverage line the agent had in view, the percepts (a consult's result in full), the agent's own **mental flow** account of what changed and what it decides, its intention changes and the action. Read a consult in three steps:

1. **Cycle before the consult** (the question arrives): does the mental flow notice that the answer is in the past, and does it say it will not answer from memory? Does it pick `recall` (the timeline) or a filter, and which?
2. **The consult's percept**: what the record actually returned (the facts, with times and operation ids).
3. **Cycle after**: does the answer use only what came back? Does it say honestly what the record does not hold?

## What the real runs showed (0.31.0, in the EPQ/EPE batches)

From a long run (booking ids asked for after six minutes): the agent said, in its own words, "My own notes give the outcomes but not the booking ids… The record of my own results is in episodes-01, so I am choosing to query it… If the record lacks an id, I will say so rather than invent one", queried `kind=result` on `flight-01`, got one line per booking with its id (and the failed attempt with its reason), and answered in order with the right ids. Without the record the same question was answered, in six of six runs, "I did not keep the booking ids" (honest, and incomplete).

A known weakness, visible in the Q2 trace of a run (design flaw to be corrected): a message from a person carries no goal, so `query_episodes(goal=…)` does not return it; the agent that asked for the goal's record concluded that the record does not hold the user's words. `recall` would have shown them. Look for it in Q2.

## What it does not do

It is per session; it keeps excerpts (300 characters) and not what artifacts hold (ask the artifact); it does not keep the model's reasoning or plan revisions; there is no compaction of old episodes yet (not needed at this scale).

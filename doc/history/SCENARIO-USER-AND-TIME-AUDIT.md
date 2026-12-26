# Scenarios, examples and cases: audit of wall-clock reliance and of the quality of the user (18 Dec 2026)

Two standing principles (researcher): (1) core-feature scenarios assume a well-behaved user (clear, one request at a time, no ambiguity, answers the agent's questions); robustness to bad input is a separate, later theme. (2) No scenario paces the user, or a change in an artifact, by the wall clock, except when time is the subject; the driver waits for events (probes, `features/Probes.java`), the clock only as a safety net.

## Time
| Where | Before | Now |
|---|---|---|
| NotesScenario 14 to 21, 24 to 29, 31 | fixed delays | probes (0.37.0 to 0.37.2) |
| 22, 23 | 40 s / 60 s / 125 s | TIMED on purpose: the 60 s deadline is the subject |
| 30 | fixed delays | TIMED on purpose: documented stress case (overlap), to be re-expressed with probes in the "robustness" theme |
| 2 | 10 s, 10 s between the noise and the email | noise when the agent has taken up the request; email when it has dealt with the noise (settled) |
| 3 | 2 s, 150 ms, 2 s, 120 ms, 2 s | the emails are a causal chain (no pauses); the environment's condition and the final question come when the agent is idle |
| 6 | 100 ms, 4 s, 20 s | started, settled, quiet (the alarm has fired and been reported: the narrative distance counted in events) |
| 8 | 100 ms, 20 s | started, settled (the agent has met the failure and decided) |
| 4, 4 GregOnTime, 4 GregUnresponsive | scaled alarm time, replies relative to it | TIMED on purpose (time is the subject); only the 100 ms start-up became `started` |
| 5 (3 variants), 12, 13 | 2 s start-up; later waits already events | start-up is `started`; later waits unchanged (13 polls the alarm count; 120 s deadline only a safety net) |
| 7, 9, 10, 11 | 100 ms start-up | `started` (the agent has begun its first cycle) |
| 1 | no pause | unchanged |
| case expense | 1.5 s start-up | `started` |
| case inbox | 1.5 s start-up | `afterCycles(1)` (the logical clock: after the agent's first cycle); see the note on the golden transcripts below |
| case inbox change | 1.5 s start-up; GRACE/TIMEOUT stall guards | `started`; the guards stay (safety nets, they are logged as the reason the change fired) |
| case building | 100 ms start-up, 0.5 s after the second inspection | `started`; the alert is raised as soon as the agent's second inspection is recorded (the 0.5 s pause was dropped) |
| tic-tac-toe | 1.5 s start-up, 1 s between games; waits for the agent's move already an event | `started`; between games the agent is idle; the opponent's "think time" (`thinkF`) is the world's, not a pace of the user |
| worlds (`Thread.sleep(400)` in the artifacts) | simulated duration of an operation | unchanged: it is the world's own latency (what makes a WAIT meaningful), not scenario pacing |
| ClarificationResponder | 0.3 s, 3 s reading time after the question | unchanged: answers when asked (event); the 3 s is the person's reading time, a constant |
Logs say `[driver] events` or `[driver] timed ...` for the NotesScenario family; the hand-written drivers print the waits they make (`[SCENARIO DRIVER] ...`).
Consequence for comparisons: a 100 ms or 2 s start-up pause was replaced by "the agent has started" (the first message arrives while the agent is in its first cycle, which is what 100 ms to 2 s always meant with a real model, whose first call takes longer than that). Found by the full check: a first version waited for the first cycle to COMPLETE ("armed") and the golden transcripts of the cases (recorded from real runs) differed at call 2, because their messages arrive during the first cycle. Results of earlier batteries remain valid for what they measured; a comparison needs a rerun.

## Quality of the user (core-feature scenarios)
- Fine as they are (one clear request, answers when asked): 1, 2, 3, 5, 9, 10, 11, 12, 15 to 19, 20 to 27, 29, 31, cases (inbox, expense, building, tic-tac-toe).
- Fixed in 0.37.2: 28 left the agent's question about Berlin unanswered, so the later "No" had two possible referents; the user now answers it.
- Several things at once BY DESIGN (concurrency or load, not ambiguity): 7 (four duties in one message), 13 (a standing duty and a request), 21 (an alarm and a question in one request), 29 (two questions one cycle apart), 30 (overlapping requests). They stay, labelled as concurrency stress; their expected behaviour is stated in the scenario. 7 and 13 are clear in content, only dense.
- Minimal on purpose: 8 ("Any update?" tests what the agent says unprompted about its own failure; the user does not hide anything), 14 Forget/ForgetNoConfirm/ForgetAuthority (an instruction with or without confirmation or authority: the variants ARE the subject).
- Deliberately unreliable counterpart (the subject): 4 Greg unresponsive, 5 and 12 (a request that fails and then a revised one), 22 (the user's silence or a late answer).
- Belongs to the later theme "robustness to user input": 30; the double question in 29; the withdrawal in 20, 25, 28 (clear, but they test reaction to a change of mind: stays).

## Note on the golden transcripts (verify/golden)
The recorded reference contexts of the research build embed the order of two percepts of the start-up race (the person's message and the confirmation of the agent's own first focus), which a wall-clock pause of 1.5 s decided by luck of speed. With an event, the order is a real race of the scripted agent: expense, change, building-scope and building-alert reproduce the reference at every call with `started` (and no pause after the second inspection); the inbox case lands in either of two orders, so `verify/golden/inbox/r2.txt` records the second order from this build (README there) and the comparison accepts either at each call.

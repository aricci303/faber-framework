> Superseded on 26 Dec 2026 by `../ISSUES.md`.

# Classes of issues: the architecture, the specification, the model (19 Dec 2026)

Proposed by the researcher while reading the OO logs. Faber's evidence (the batteries) turns up problems of two kinds, and they call for different work.

(1) ARCHITECTURE: the harness+model lacks something that every agent needs, whatever the domain. The remedy is in the agent: the harness (what it states as fact, what it keeps for the agent), the prompt, the mental flow.

(2) SPECIFICATION: the problem lies in how the domain was specified for the agent: the manuals of the artifacts, the goal or mission, the quality of the user's (domain) requests. The remedy is the design-and-development stage (in the DevL sense, the learning stage that involves designers and developers who come to understand the problem better and to specify it for the agent), not the agent.

Test to sort an issue: would a better-written artifact, manual, mission or user request have prevented it? Yes: (2). No: (1). Both parts: mixed, recorded as two.

(3) MODEL: a disposition ("attitude") of the model in use (so far only claude-haiku-5-5), that the harness and the prompt do not cause and the specification does not explain: e.g. turning its own passing mention into a standing offer and repeating it, acknowledging before answering, being cautious before an irreversible step. Proposed by the researcher (19 Dec) after OO r6. It cannot be established from runs of one model: the test is the SAME scenario, harness and prompt with another model (`--model=ID`): if the behaviour changes, (3); if it stays, (1) or (2). Until that run is made an issue that looks like (3) is recorded as "(1) or (3), untested". Within one model the spread between runs (r1/r2 drop the offer, r6 keeps it) shows only that the disposition is not fixed, not that it is the model's. Remedies for (3): choose or calibrate the model, or make the harness/prompt robust to the disposition (which then is a (1) remedy).

A (2) issue is not ignored: it goes to a list of design guidelines (what a manual should say, what a request should contain). It does not produce harness work.

Applied so far (Dec 2026):
| issue | where seen | class | note |
| a reply to a direct question never sent (the commitment lived only in a sentence of the mental flow) | NQ r1 | 1 | 1 run of 8 |
| an offer that nothing retires; an open item carried to the end | OO r6, SAT r4, SAF 0.35.1 r2, EV2-31 r1 | 1 or 3, untested | the user asked a question, the agent made its own mention of two dates a task "awaiting the user's choice"; whether an unaccepted offer should lapse is also a design choice (2) 
| offers of operations the manual does not have (a different seat or class after the booking, a change) | OO r2, r4, r6; SAT; EV2-31 | mixed | a manual could say what is NOT supported (2); checking an offer against the manual is (1) |
| a manual fact dropped in the agent's own summary ("optional"), then a question to the user | OO r5 | mixed | the dropped word is (1); the user's unstated seat wish is (2); test: scenario 35 |
| what "decide yourself" covers when a date was specified but cannot be booked | NQ r1, r2 | 2 | the request does not say |
| a booking attempted with an invented argument ("no preference") | OO r6 | mixed | the value is the agent's own invention (1 or 3, untested); but the manual only says that the seat is optional and to pass a standing preference if there is one: it does not say to leave the argument out when there is none (2) (corrected 26 Dec 2026: this row said that the manual was explicit) |
| the script's user does not answer the agent's question | OO r5, scenario 13, EV2-31 | 2 (script) | standing principle 1 |
| asked for a full name and a confirmation before booking ("the booking cannot be undone") | RGA scenario 13 (1 of 5 runs; S13: 0 of 4) | 1 or 3, rare | a hesitation before an irreversible step; the same family as OO r5; not caused by the pacing |


See also `SPECIFICATION-PRINCIPLES.md` (work in progress): what a well-designed request, interaction protocol, tool and manual look like, with the cases that support each principle.

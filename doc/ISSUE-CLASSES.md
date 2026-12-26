# Two classes of issues: the architecture, and the specification (19 Dec 2026)

Proposed by the researcher while reading the OO logs. Faber's evidence (the batteries) turns up problems of two kinds, and they call for different work.

(1) ARCHITECTURE: the harness+model lacks something that every agent needs, whatever the domain. The remedy is in the agent: the harness (what it states as fact, what it keeps for the agent), the prompt, the mental flow.
(2) SPECIFICATION: the problem lies in how the domain was specified for the agent: the manuals of the artifacts, the goal or mission, the quality of the user's (domain) requests. The remedy is the design-and-development stage (in the DevL sense, the learning stage that involves designers and developers who come to understand the problem better and to specify it for the agent), not the agent.

Test to sort an issue: would a better-written artifact, manual, mission or user request have prevented it? Yes: (2). No: (1). Both parts: mixed, recorded as two.

A (2) issue is not ignored: it goes to a list of design guidelines (what a manual should say, what a request should contain). It does not produce harness work.

Applied so far (Dec 2026):
| issue | where seen | class | note |
| a reply to a direct question never sent (the commitment lived only in a sentence of the mental flow) | NQ r1 | 1 | 1 run of 8 |
| an offer that nothing retires; an open item carried to the end | OO r6, SAT r4, SAF 0.35.1 r2, EV2-31 r1 | 1 | the commitment lifecycle |
| offers of operations the manual does not have (a different seat or class after the booking, a change) | OO r2, r4, r6; SAT; EV2-31 | mixed | a manual could say what is NOT supported (2); checking an offer against the manual is (1) |
| a manual fact dropped in the agent's own summary ("optional"), then a question to the user | OO r5 | mixed | the dropped word is (1); the user's unstated seat wish is (2); test: scenario 35 |
| what "decide yourself" covers when a date was specified but cannot be booked | NQ r1, r2 | 2 | the request does not say |
| a booking attempted with an invented argument ("no preference") | OO r6 | mixed | the manual says to leave it out (explicit): (1); |
| the script's user does not answer the agent's question | OO r5, scenario 13, EV2-31 | 2 (script) | standing principle 1 |
| asked for a full name and a confirmation before booking | RGA scenario 13 | to check | probably (2): the manual does not say what a booking needs |

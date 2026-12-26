# The reference of the expense cases (`verify/golden/expense-N/`)

Recordings of the RESEARCH build (R2.40: `ExpenseSeedMain --request=N --arm=textmissionb`) **with the same change as the clean tree: the manual of the expense system without its leftover sentence about stages and feedback**
(0.7.0; `dev/patches/batch12-expense-manual-trim.py` makes the edit in both trees), answering the scripted agent's calls (`TranscriptRecorder expense-N`), one file per DISTINCT transcript. The clean build's context at each call
must be one of the contexts that these recordings contain at that call (`verify/compare.py`). Requests 1, 3, 4, 5 and 6 are scripted (request 2 differs from 1 only in the claim; they share every code path).
 * `plain-*`        recordings made with nothing special (4 per request; identical to each other).
 * `forced-late-*` recordings with the completion (or the failure) of one chosen operation delayed by 500 ms (a throwaway copy of `Artifact`: `dev/patches/batch11-forced-races.py`): the completion reaches the context one call later.
The race: an operation runs on a worker thread and its completion percept competes with the agent thread that senses the next cycle's context; both builds have the same code for it. With the UNTRIMMED manual (0.5.0 and 0.6.x) the
reference was 12 plain recordings per request, the odd natural run of request 1 and the forced-gap and forced-late recordings, and the clean build was identical to the research build in 55 of 55 forced-race pairs (STATUS.md); the trim
touches only the text of the manual, so this reference was re-recorded on the research build with the trim and the forced-late recordings were repeated; the forced pairs of the clean build were not repeated.

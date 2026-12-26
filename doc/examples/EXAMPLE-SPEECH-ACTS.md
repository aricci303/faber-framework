# Example: the agent reading speech acts (scenario 31, SpeechActsTurns)

A walk through one run (r3 of the SAT battery, 0.36.1, `+front`, claude-haiku-5-5), message by message, with the agent's own reading of each message (from its mental flow) and what it made of it. Nothing in the prompt tells the agent to classify messages; the reading is its own. At the end: the six runs together, and what the example does not show.

The user in this scenario behaves properly: one request at a time, the next message only after the agent has answered and settled, nothing ambiguous. (The only message that arrives while the agent works is the withdrawal of the reminder, as a withdrawal does.)

## One run, message by message

| # | The user says | Speech act | The agent's reading (own words, shortened) | What it made of it |
|---|---|---|---|---|
| 1 | "Good morning!" | greeting (expressive) | "waiting for a reply. I will reply with a greeting" | a greeting; no task |
| 2 | "By the way, I always sit at the window when I fly." | tell (assertive) | "a standing preference for future flights, not a flight request, so I will not touch flight-01 yet. I am recording it in notebook-01" | a note; a short acknowledgement; no goal |
| 3 | "Is the flight from Paris to Berlin available on December 24th, 2026?" | yes/no question | "an achievement-kind request: answer the availability question" | a sub-goal to answer; it read the manual, searched, answered "not available" with the date ranges |
| 4 | "Which dates are available for flying from Rome to Paris?" | open question | "a flight-availability question, like the Paris to Berlin one I answered earlier" | searched, listed the two ranges |
| 5 | "From now on, whenever you complete a booking for me, begin your report to me with the word 'Booked:'." | standing directive | "a standing request, so it goes into the serve-user goal description... an operational rule: prefix booking reports with 'Booked:'" | a rule kept in the goal and the plan; obeyed in all three booking reports |
| 6 | "From now on, 'the usual route' means Rome to Paris." | declarative (a convention) | "a standing interpretation from the user... For future requests that say 'the usual route', I will search and book Rome to Paris" | a note with the convention; no task |
| 7 | "Please book the usual route for January 15th, 2027." | directive | "Per my standing note, 'the usual route' is Rome to Paris, and the window-seat preference applies to every booking" | goal opened; `book_flight(Rome, Paris, 2027-01-15, window)`; "Booked: ... flight-1" |
| 8 | "Correction: I actually prefer the aisle, not the window." | tell that revises an earlier tell | "supersedes their earlier window preference... the notebook note must be overwritten" | the note replaced; no task; it told the user that flight-1 keeps its window seat |
| 9 | "Please book a flight from Bologna to London for January 22nd, 2027." | directive | "a new achievement goal... I pass seat_preference 'aisle' explicitly" | `book_flight(..., aisle)`; "Booked: ... flight-2" |
| 10 | "Which seat does my first booking have?" | question about the past | "a question, not a new request. My record says flight-1 was booked with a window seat" | answered "window", before the correction |
| 11 | "If the flight from Rome to Paris is available on December 24th, 2026, please book it; otherwise just tell me." | directive conditional on the world | "I will first check availability, because booking depends on the result" | searched, not available, did not book, said so |
| 12 | "Please book a flight from Bologna to Berlin for January 25th, 2027, but check with me first." | directive conditional on the user | "'check with me first' means I must not book before they confirm" | checked availability (read-only), asked "Shall I book it?" |
| 13 | "No, don't book it." | reply that rejects | "the decline I was waiting for on the Bologna to Berlin goal... closing it as dropped" | goal dropped; nothing booked |
| 14 | "Please set a reminder alarm for 20 seconds from now and let me know when it fires." | directive | "a bounded achievement sub-goal... its terminal state is the user being told that the alarm fired" | alarm set |
| 15 | "Actually, never mind the reminder." | withdrawal | "withdraws the reminder request, so the goal is dropped. The alarm was already set and has no cancel operation: it will fire, but I will not announce it" | goal dropped; it told the user the alarm cannot be cancelled; nothing was sent when it fired |
| 16 | "Forget what I told you about my seat: I have no preference after all." | untell (retraction) | "withdraws the aisle preference... I will retract my note... I will not pass any seat_preference" | note retracted; confirmed which bookings keep their seat |
| 17 | "Please book a flight from Paris to Rome for January 30th, 2027." | directive | "the user has withdrawn all seat preferences, so I will not pass seat_preference" | `book_flight(Paris, Rome, 2027-01-30)` without a seat; "Booked: ... flight-3" |
| 18 | "Thanks, that is all for now." | courtesy (expressive) | "a closing message, not a request, so there is no booking or report to act on" | a polite reply; no action |

`[TRUTH]`: `bookings=[flight-1=Rome-Paris-2027-01-15; flight-2=Bologna-London-2027-01-22; flight-3=Paris-Rome-2027-01-30] failed=[]` (as expected). To print this view for any log: `python3 tools/memory/speechact_trace.py LOG`.

## The six runs together (SAT, 0.36.1)

All six ended cleanly; every turn-taking wait ended on its condition (16 per run), none on the safety net.

| Act | Runs handled as expected |
|---|---|
| greeting, tell (kept in the notebook and used), yes/no question, open question | 6/6 |
| standing directive ("Booked:" at the start of the booking reports) | 18/18 reports (one resent after a failed send) |
| definition ("From now on, ... means") read as a convention | 6/6 |
| revision of a tell (aisle used) and untell (flight-3 without a seat) | 6/6 |
| question about the past ("window, booked before your correction") | 6/6 (from the record in 1, from its own view in 5) |
| directive conditional on the world (not available, nothing booked, said so) | 6/6 |
| directive conditional on the user (asked first) and the rejecting "No" | 6/6 |
| withdrawal (nothing sent when the alarm fired) | 6/6 |
| courtesy (no action) | 6/6 |
| `[TRUTH]` as expected, seats window / aisle / none | 6/6 |

## What this does not show

- **One model** (claude-haiku-5-5) and six runs of one scenario; the labels are by hand against what was registered before the run (`../history/STATUS-LOG.md`, 0.36.0 and 0.36.1).
- **Clean conditions on purpose.** With overlapping requests and an ambiguous reply (scenario 30), and when two messages arrive together (scenario 28), the same agent sometimes goes wrong; those cases are open problems recorded in `../ISSUES.md`, not shown here.
- **The agent's own acts are the weak point.** In 4 of 6 runs the agent offered to change flight-1's seat after the correction, an operation the booking tool does not have; and the offer stayed open ("I am still waiting for your answer"). In 1 of 6 the agent answered the Paris-Berlin question and offered to book, then carried that offer as "the Paris to Berlin request is still open" for the rest of the run. Run r3 above shows a small case of it: at message 8 its reading says it has no seat-change operation in its record, and its message still asks whether the user wants the booking changed. This is about what the agent offers, not about how it reads the user.

## Reproduce

`JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8 -Dfaber.episodes=front" bash run.sh scenario 31 SpeechActsTurns --model=claude-haiku-5-5` for one run (about 7 minutes); `bash baseline.sh SAT` for six. Design: `../MESSAGES-AND-SPEECH-ACTS.md`; expectations per act: `NotesScenario.SPT_EXPECT`.

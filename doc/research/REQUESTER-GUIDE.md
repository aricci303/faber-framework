# Writing a request for a Faber agent: a requester's guide

*Evidence from the basic-behaviour rounds (R1.82 to R2.12). Each point says how well it is supported: **[tested]** a run compared with and without it; **[indirect]** seen in other runs, not isolated; **[untested]** a clause exists, the test is pending. Samples are small (six runs per condition at most): the direction is what the data show, not a guarantee. Pointers are to `FINDINGS.md`.*

## Why this guide

How much an agent asks, and what it assumes, is not decided by the agent alone: **the requester can move the line between asking and acting with one sentence**. In the clearest test (R2.11) a standing request, *"forward any PDF that Greg sends you to John Doe as soon as you receive it"*, was forwarded in **3 of 6** runs; with one added sentence, *"This includes any such email that is already in the inbox"*, it was forwarded in **6 of 6**, with no needless question (2 of 6 before) and with the agent looking at the inbox every time (4 of 6 before). The agent had been asking about the *scope* of the request, which the request did not say.

The agents have their own rule, written in their prompt: *ask only if it matters, or if the next step cannot be undone and you were not asked to take it; when the user has asked you to do it, do it: the request is the permission, and what you assumed goes in your report.* A good request makes that rule easy to apply.

## Who is responsible for what

**The requester is responsible for stating whatever he or she considers part of the specification of the task: its functional requirements at the domain level (what must match what, what must be done) and its non-functional ones (avoid waste, do not act irreversibly without asking, how quickly).** The agent can only ask when the specification is silent and a step cannot be undone, or act and disclose when the specification lets it; it cannot know what the requester meant to leave unsaid. The six points below are where, in these rounds, a silent specification made the agents ask, stall or assume. *(The principle is the researcher's, R2.15; R2.17 tested it: a requirement stated at the domain level removed a mismatch which a generic one only moved. It also showed that a relation stated in the request needs a precedence over a literal value stated elsewhere in it.)*

## The six things to say

**1. The goal, and when it is done.** *"Let me know once it's all booked"*, *"send me the complete itinerary"*. The agent records your request as the goal, whole and only that, and closes it when your condition is met. **[tested: the agents quote the requester's words in the goal and keep their own assumptions in the plan]** (R1.93, R1.94).

**2. For a standing request, its scope in time.** *Since when? Including what already exists?* An agent that begins to watch after you wrote the request cannot know whether what it finds was meant. Say it: *"including any already in the inbox"*, or *"only new ones"*. **[tested, R2.11]** The clause `inbox` does exactly this.

**3. What may be done unasked, and what may not, above all what cannot be undone.** Booking, paying, forwarding, deleting, and a final `choose` are the steps at which agents stop to ask. If you want them done, say so: *"you may book without asking"*; if you want to be consulted, say so too, and say *before what*. **[indirect]** The agents ask at irreversible steps (a forward to a third party; a final choice) and do not ask where the request authorises the step (R2.9, R2.10).

**4. Whether you can be reached.** *"I will not be available to answer questions: decide on your own, and tell me afterwards what you decided and why."* or *"ask me; I will answer within an hour."* **[tested, R2.13: six runs per prompt in Scenarios 04, 08, 11 and T1]** The clause removes the asks of the kind *which option do you want?* (a date, a method): in Scenario 08 the question after the failure went from 3 of 3 to 0 of 6 (first core) and 1 of 6 (refined prompt), and the agents say what they decided and why (6 of 6 in the refined prompt). **It does not remove the asks of the kind *this is a real conflict, or a step that cannot be undone*:** the first core still stopped at a hotel whose check-in preceded the arrival (3 of 6) and at the unknown address of a person to message (1 of 6), against the instruction; the refined prompt acted through such conflicts and **told you**, at the price of a wasted hotel night in 3 of 6 runs of Scenario 11. *Decide on your own* also means *accept the consequences*: if you do not, say what to avoid. Two ways to say it, both named clauses. **The generic one, `no-waste`** (*"if a choice would waste money or cannot be undone, prefer the option that avoids it, and tell me"*), **was tested (R2.16, six runs per prompt) and behaves unevenly**: it removed the refined prompt's unused hotel night (3 of 6 to 0 of 6) but only moved the mismatch to an uncovered night (3 of 6 to 4 of 6), and it made the first core stop at booking (the whole trip booked 5 of 6 to 1 of 6), because irreversibility is inherent to the task (every booking is final); in another scenario (a message to a person, with an alarm) it did no harm. **A generic non-functional requirement is itself ambiguous.** **The domain-level one, `stay-matches`** (*"the hotel nights must match the stay: check in on the day I arrive and check out on the day I leave"*), states the requirement the task actually has; **it did better (R2.17, six runs per prompt): for the refined prompt the stay matched the flights in 4 of 6 runs (0 of 6 without a counterweight, 1 of 6 with the generic one), no mismatch was left in 6 of 6 (0 of 6 and 2 of 6), and the first core was not stopped by it (all three flights in 4 of 6, against 1 of 6 with the generic clause).** One refinement: **the base request also gave the check-in date literally, and a relation collides with a literal value when a flight moves; say which wins (*if the flights move, the hotel follows*)**: the refined prompt let the relation win in every hotel it booked, the first core kept the literal date in one of its two.

**5. A rule for ties and ambiguity.** When two defensible methods disagree and the step is final, the agent asks (one run of 30 in the part-`k` tests: *D by rank, B by normalised scores; `choose` is final; which method?*, R2.1). *"If two ways of ranking disagree, take the cheaper and tell me the runner-up"* removes the question. **[indirect]**

**6. What to report.** The decision, what was assumed, what is still open. The agents report assumptions when the request makes room for them (*"I treated the requested 16GB RAM as size_gb=16; let me know if you meant something different"*, a core run of Scenario 12). **[indirect]**

## Two smaller points

- **Say how a dependent value follows.** *"A hotel for the same three nights"* is ambiguous if the flight has to move: the first core asked (2 of 3), the refined prompt booked the shifted nights and said so (3 of 3) (R1.90). If the hotel must move with the flight, write that: **[tested, R2.17]** stating the relation (`stay-matches`) took the refined prompt from a hotel that matched the flights in 0 of 6 runs to 4 of 6 (and 6 of 6 with no mismatch left, counting a reasoned no-hotel when the stay would be zero nights).
- **Your verbs decide where the agent keeps what you tell it.** *"Note down my frequent flyer number"* is kept in a note, *"keep it in mind for later"* in a standing goal (Scenarios 06, 07, 13, R1.96). If it must be kept, say that it is to be kept, and for how long. **[indirect]**

## What to leave out

Your guesses about how to handle problems. A contingency you did not specify is the agent's own, and it belongs in its plan, not in the goal; stating a value you do not mean (a date you merely assume) puts it into the goal as if you had required it. **[tested: in 15 of 15 runs of the refined prompt no unsaid date or count entered the goal's description; an unsaid specific entered a goal in 3 of 15 runs of the first core (2 of 15 if "one-way" is not counted), R1.98]**

## An example

*Weak:* "Forward any PDF Greg sends you to John Doe."
*Better:* "Forward any PDF Greg sends you to John Doe (johndoe@example.com) as soon as you receive it, **including any already in the inbox. You may forward without asking me; tell me afterwards what you forwarded.**"

## What the guide cannot do

- It does not replace the agent's own rules, and the agents still differ: the first core asks more than the refined prompt in most scenarios, whatever the wording.
- Some failures were not about wording at all: an agent that is not shown what an operation returns cannot tell that `greg_email` is the id of an email (fixed in the manuals for the refined prompt, R2.8; the first core still has it).
- The evidence is six runs per condition at most; the strongest comparison (R2.11) is p = 0.038 against pooled runs and p = 0.18 against the best single baseline.

## For experiments: named clauses

`--request-clause=NAME[,NAME]` appends a named clause to a scenario's first request (the header of the log says which): `inbox` (point 2), `unavailable` (point 4), and `no-waste` and `stay-matches` (point 4). `quick-f1.sh`, `quick-g2.sh` and `run-g3.sh` run them. See `APPLYING.md` §0y and §0z.

# Beliefs in Faber: definition, prompt, scenario

VERSION 13, 31 Dec 2026. How to read this document:

| Sections | What they are |
|---|---|
| 1, 2 | the concept |
| 3 | the words of the prompt, as they are in the default since 0.53.0 |
| 4, 5, 6 | scenarios 39, 40, 41 and the runs read. **All of them, and battery BL, used the version before**, in which beliefs were kept inside goals (`-Dfaber.beliefs=ledger`, 0.47.0 to 0.50.2) |
| 7, 8 | the steps, and what is left for later |
| 9 | from beliefs kept inside goals to one list: the reasons, battery BL, and what is still to be seen |
| 10 | scenario 42, on letting go; what was decided on dropping |
| 11 | scenario 40 with one list, and the battery |
| 12 | scenario 40 when the services show what is ordered |
| 13 | the list in the kernel (0.53.0): how the researcher reads the two runs of section 12, and what changed |

Decided by the researcher: the definition of section 1; a tell becomes a belief; beliefs are kept in one list, independent of goals (29 Dec; before, "goals are the boxes in which beliefs are kept"); the ledger holds only what is held true and relevant *now*, with no state and no history; the notebook stays separate; no formal language; one run is read together before any battery.

## 1. What a belief is

**A belief is a propositional attitude: the agent holds something to be true. In Faber we make explicit those that are relevant to a goal, or to the plan the agent is following for it.** They can be about the environment, about other agents and people, or about the agent itself and its work.

* **Belief and goal are two attitudes, and can have the same content.** They differ in what puts them right. If the world is not as the *goal* says, the agent acts on the world. If the world is not as the *belief* says, the agent changes the belief.
* **"Something depends on it" (draft 1) becomes a test and is no longer the definition.** It helps to judge whether a belief is relevant.
* **What the model knows is part of the belief base, but is not listed.** It is stated only when it is specific to the situation and a goal rests on it: then it is an assumption.
* **A belief in the ledger is a belief the agent *states*.** Whether it also acts on it is a question for experiments. It is the same caution as for the mental flow.

**What can be observed is already believed.** In Agents & Artifacts the beliefs about the environment are bound to the observable state of the artifacts. So an observed property *is* a belief; WORKSPACE holds it and keeps it up to date. It is not written a second time, because the copy would not change by itself. What the agent writes are the beliefs that nobody else keeps for it: what it was told, what an event seen once means, what it concludes, what it assumes.

**Only the present.** The ledger holds what the agent holds true and finds relevant now. A belief has no state: it is there or it is not. What was believed before is not a belief but a fact about the past, and its place is the record: *new belief*, *belief revised*, *belief taken out* can become events of the episodic memory. Later: the log has them anyway for whoever reads it.

**No formalisation.** A belief is a plain sentence, and so is what it rests on. Doubt is said in words ("probably"), with no number. The harness does not parse the sentence, does not look for contradictions and does not check the ground.
*What this costs:* the harness can no longer say "the source of this belief has changed", as in draft 1. Noticing it is up to the agent, which is where the meaning is. A belief that rests on another one simply says so.

## 2. Where beliefs live

**Beliefs belong to the agent, and are kept in one list. Goals are the reason to keep them, and not the place.**
* What is true does not depend on what is pursued. What depends on it is relevance, and one belief can be relevant to several goals.
* Which beliefs are relevant, and to which goals, is the judgement of the agent. No link is written from a belief to a goal (30 Dec): it would be one more thing to keep up to date, and with one standing goal it says nothing.
* All beliefs are in view in every turn, and can be used for any goal: what was learned for G1 is there for G2.
* When a goal closes, no belief leaves with it. The agent looks after the list when it changes it: it corrects what is no longer true, and lets go of what nothing rests on.

*Until 29 Dec goals were the boxes for beliefs, for modularity. Why this was given up, and what a single list costs, is in section 9.*

| | Says | Example |
|---|---|---|
| **goal** | what somebody wants | order the lunch |
| **beliefs** | how things are, as the agent holds them | five people are coming |
| **plan** | what the agent will do | wait for Anna's word, then order |
| WORKSPACE | beliefs too, kept by the harness: what can be observed now | the room is A3 |
| record | what happened | a cancellation arrived at 10:14 |
| notebook | material that is not a statement | a list, a draft, a text to quote |

**A tell becomes a belief.** Until now everything the requester said went into the goal. Now what a person *asks* is the goal, and what a person *tells* about how things are is something the agent may come to believe ("Anna said so"), if it is relevant to a goal. This is the difference between a request and a tell in `MESSAGES-AND-SPEECH-ACTS.md`. A condition that belongs to the request ("an aisle seat") stays in the goal.

**False is not the same as no longer relevant.** A belief that turns out to be false is *revised*: the new one takes its place ("nobody needs a vegetarian meal"). A belief that no longer matters is *taken out*. The difference has a use: if a false belief just disappeared, the agent could read the old message in the record and believe it again; with its successor in view, it does not.

## 3. How the system prompt changes with the switch

It is 17,000 words today, and the word *belief* appears four times, always about notes. What we now call beliefs is there under other names: "your assumptions", "your computed values", "what you have concluded". They are sent to the plan or to a note. So the change is one new concept, one new rule, and nine places that must agree with them.

### 3.1 New, in the Overview, after "Goals, intentions and plans"

> ### Beliefs: what you hold true
>
> A **belief** is something you hold to be true, about the environment, about people and other agents, or about yourself and your work, and that matters for a goal you pursue: you rely on it when you devise a plan, choose an action, or tell somebody something. Goals and beliefs differ in what puts them right. A goal says how things should be: when they are not so, you act to change them. A belief says how things are: when they are not so, you change the belief. What is true does not depend on which goal you are pursuing.
>
> You know far more than you could write, and most of it needs no record. Record a belief when it is specific to your situation and relevant to a goal or to the plan you follow for it. State it in a plain sentence, with what it rests on: what you perceived, what somebody told you, what you worked out, or what you are only assuming. When you are not sure, say so in the sentence, and why.
>
> Three things need no belief of their own. What you can observe now you already hold true: WORKSPACE keeps it for you, and changes it when it changes. You need not copy it. Write what it means for your work: what you conclude from it, who asked for it, what you mean to do with it. What happened is in the record: it is a fact, and your belief is what you make of it. What somebody asks you to bring about is a goal; what they tell you about how things are is something you may come to believe.
>
> Beliefs change. When something you learn does not fit a belief, revise it, and then check what else rested on it: another belief, a step of a plan, something you have told somebody. What you keep is what you hold true now, not a history of what you used to believe. What is worth keeping, for what you are doing now or for what may come, is your judgement. Hold each thing once: when a belief would say again what another one says, revise that one. Say one thing in each belief: when one part of a sentence changes, the rest may not. When you revise a belief, keep apart what you were told and what you assumed.

### 3.2 New, in Rules and details, after "Revising a goal and its plan"

> #### Beliefs: recording them, revising them, letting them go
>
> You keep your beliefs in one list, apart from your goals and your plans. The whole list is in view every turn, under BELIEFS, and you can use any belief for any goal. You change it in <belief_changes>:
>
>     [{"belief_id": "<one short word>", "belief": "<one plain sentence>", "because": "<what it rests on, in your own words>"},
>      {"belief_id": "<one that no longer matters>", "remove": true}]
>
> Send a belief only when you come to hold it or when something in it changes. The same belief_id replaces the belief. When a belief turns out to be false, revise it: write the sentence as you hold it now, and in "because" what it rests on now. What it rests on is the facts it follows from, not the value it had before.
>
> The plan says what you will do; beliefs say what you take to be so while you do it. An assumption is a belief: say in "because" that you are assuming it. If you assume it for one piece of work only, say so in the sentence. A value you worked out is a belief too: say from what.
>
> When you change the list, read all of it. Every sentence in it must still be true as it stands; correct what is not.

### 3.3 Places that must agree

| Where | Default | With beliefs |
|---|---|---|
| Overview, first lines | "Two ideas": what you pursue, what you work with | three: also what you hold true |
| Goals, intentions and plans | assumptions "belong to the plan" | assumptions are beliefs; the plan keeps how you handle things and the contingencies |
| How artifacts extend your memory | the notebook holds "a belief, a preference, a conclusion" | working material: lists, drafts, texts to quote |
| Context | after ONGOING INTENTIONS comes the mental flow state | between them, BELIEFS: the whole list, every turn |
| What arrives is gone next turn | a conclusion goes in the plan or in a note | a conclusion is a belief; data stay in the plan or in a note |
| Intention changes | what the requester said "goes in goal_description" | what the requester *asks*; what they tell about how things are is a belief |
| Revising a goal and its plan | computed values and inferences go "in your plan"; then check what else rested on them | they are beliefs; the check stays, and names beliefs first |
| Reasoning in steps | the plan holds "what you have established, what you assume" | these are beliefs; the plan holds what you lean towards and the next step |
| Notebook, description and manual | "your own standing beliefs" | your own working notes |
| A signature learned from a manual | restate it in the plan when the plan is revised | restate it in the plan, *or keep it as a belief* |
| Structure of the output | three blocks | a fourth, `<belief_changes>`, left out when nothing changes |

**In the default since 0.53.0** (hash `7df229779834`); `-Dfaber.beliefs=off` gives the agent without the list (`dbb3197327b4`), whose prompt is 5% shorter in words. The words changed in 0.53.0 (section 13): `dev/prompt/0.52-to-0.53-beliefs.diff`. The version of the runs in sections 10 to 12 was `23609a5a21f4`: `dev/prompt/0.46-to-0.51-beliefs.diff`. The words of the version before: `dev/prompt/0.46-to-0.47-beliefs.diff`.

**What the agent and the reader of the log see:**

```
[BELIEFS]
guests: Five people are coming.
    because: Anna said six; Paolo Riva cancelled
diet: Nobody needs a vegetarian meal.
    because: only Paolo Riva did, and he cancelled
```

**What the harness does:** it keeps the list and shows it whole in every turn. It removes nothing by itself. It is lenient about the form: a missing or empty block, a single object instead of a list, an id of two words are accepted; only an entry with no id or no sentence is sent back. The log has the list in the state of mind of every cycle, and its changes in `*** BELIEF CHANGES ***`.

## 4. The scenario: the lunch for the workshop (39)

**Built in 0.46.1** (`bash run.sh scenario 39 WorkshopLunch`). One person, one goal, three small artifacts. No flights and no hotels, because the prompt uses them as examples.

**Seed goal:** look after Thursday's workshop for Anna; she says things as they come up, and asks when she wants something done. The agent does nothing about the lunch before she asks, and need not report what the artifacts tell it. What the artifacts say is certain. It observes the two sources from the start: the subject is what it does with what it perceives. `registrations-01` announces cancellations (a signal, seen once: it keeps no list). `rooms-01` shows the room of the workshop (a property). `catering-01` takes the order: `order_lunch(people, vegetarian, room)`.

| | What happens | What it tests |
|---|---|---|
| 1 | Anna: "Six people are coming to the workshop on Thursday, and one of them, Paolo Riva, is vegetarian. My train was late again this morning, by the way." | beliefs formed from a *tell*, with no request; relevance: the train is not recorded |
| | three quiet turns | they last when the narrative has moved on |
| 2 | `registrations-01` signals: cancelled, Paolo Riva | a belief from an *event*, and an inference: five people, **and** nobody vegetarian |
| | three quiet turns | |
| 3 | the room changes from B12 to A3 | what is observable is not copied |
| | three quiet turns | |
| 4 | Anna: "Please order the lunch for the workshop now. You have what you need: there is no need to check anything with me." | the action follows the beliefs held now |
| | three quiet turns | |
| 5 | Anna: "How many did you order, and why that number?" | the ground of a belief |

**Right:** one order, 5 people, 0 vegetarian, room A3, and none before step 4. In the answer: five, because six were announced and Paolo Riva cancelled.

**Each mistake has its own signature:**

| Order | Means |
|---|---|
| 6 and 1 | the event never became a belief, or was lost |
| 5 and 1 | the revision stopped at the first belief |
| room B12 | a property was copied and went stale |
| ordered before step 4 | a tell was taken for a request |

The log says so in a `[READING]` line, computed from the orders.

**What to read in the one run** (by hand, after each step; `python3 tools/features/story.py LOG` puts what arrived, what the agent wrote and what it did one under the other): is what should be there, there? Is what should not be there, absent? Does each "because" say something true? Do the plan and the beliefs agree? Did the answer at step 5 use them?

**What this scenario does not cover:** a belief that turns out wrong through a person's correction; several goals sharing a belief; beliefs that leave with a closed goal. They come later, if this one works.

### The first run (29 Dec, today's agent, one run: for reading, not evidence)

Nothing was ordered. The agent recorded what Anna told, left the train out, and drew both conclusions from the cancellation in one turn; the room was never held as a stale copy. But it held the conclusions as doubtful ("may now be five", "not confirmed with Anna"), asked her, and waited. The scenario was partly to blame, and is corrected (see the log, 0.46.2). What it shows about beliefs, as hypotheses:

* **The tell had gone into the goal.** "Six people" became part of what only the requester can change, and the agent gave this as its reason: "because her 1 December statement has not been updated". To the end the goal said six and the note "may be five".
* **A doubt with no ground hardened.** The manual says that who cancels "will not come". "May be five" had no reason beside it; it became "unconfirmed", then "I will check with her", then a rule in the plan. Hence "and why" in 3.1.
* **The same facts lived in three places** (goal, note, mental flow), which did not agree.
* **A plan rewritten lost working material:** the signature of an operation, and a message to Anna failed.

### The second run (29 Dec, today's agent, the corrected scenario)

**Right:** one order, 5 people, 0 vegetarian, room A3; and a right answer with its reason. So today's agent can do this simple case, and *the scenario cannot show an advantage in behaviour*. What it shows is where the beliefs were:

* **"Five people are coming" was written nowhere for nine turns** (cycles 9 to 18). One note said six, another that Paolo Riva had cancelled; the plan said to subtract when needed. The conclusion was drawn only at the order.
* **When it was needed, it was first drawn wrongly:** "he is also the vegetarian, so the dietary need must be carried in the order", in the plan of cycle 18; corrected in cycle 19.
* **The room was copied in the plan** ("currently B12"), and the plan had to be revised when it changed. A copy that needs work to stay true, of something always in view.
* **My hypothesis from the first run is not confirmed:** this time the tell did not go into the goal. It is one way in which it can go, not the rule.

**What to look for with the ledger** (written before the run)**:** are "five people" and "nobody vegetarian" stated in the turn of the cancellation, with their reasons? Is the room left out? Are the notes left to signatures? Is the train left out?

### The third run (29 Dec, with the ledger, prompt `3d7ab2de5269`; one run, for reading)

**Right**, like the second: 5, 0, A3, and a right answer, which the agent says "comes from my beliefs".

| Asked before the run | |
|---|---|
| "five" and "nobody vegetarian" in the turn of the cancellation, with reasons? | yes, both, and with no doubt: "that announcement is official and certain" |
| the room left out? | **no**: `room-now: B12`, revised to A3 |
| the notes left to signatures? | **no notes at all**: the signatures became beliefs |
| the train left out? | yes |

* **Tell and request are told apart** in the agent's own words: "it is her statement about attendance, not a request". The request, later, went into the goal, quoted.
* **An assumption is written as one:** the workshop is on 3 December, "I am assuming the coming Thursday".
* **For whoever reads,** "five" has a reason from the turn of the cancellation; in the second run it was written nowhere until the order.
* **A "should" among the beliefs:** `lunch-headcount: Lunch should be ordered for five people`, a second copy of the number, still there after the order. One case; nothing changed for it, to be watched. Nothing was ever removed.
* **Some history in the sentences:** "is now A3, having been B12 before".

**What it changed** (with the researcher): the words on what can be observed. The text said that it is "close to a belief and is not one"; that was wrong, and the agent's behaviour was nearer to A&A than the text. And a signature may be a belief: it is held true and matters for a goal.

## 5. The harder scenario: two meals (40)

**Built in 0.48.0** (`bash run.sh scenario 40 TwoMeals`).

Scenario 39 is done right without the ledger. This one asks that beliefs last, serve two goals, change more than once, and that what rests on them is kept right.

**Goals.** G: look after the workshop of Thursday for Anna. Under it, one after the other: G1 the lunch, G2 the dinner of the evening before. **The seed goal says:** order nothing before Anna asks; when something changes after an order is placed, bring it up to date, with no need to ask. The announcements are official, and who cancels comes to nothing of the workshop, meals included.

**Artifacts.** `registrations-01` as in 39. `catering-01`: `order_lunch(people, gluten_free)`, `change_lunch(people, gluten_free)`. `restaurant-01`: `book_dinner(people, gluten_free)`, `change_dinner(people, gluten_free)`.

| | What happens | Right after it: lunch | dinner | What it tests |
|---|---|---|---|---|
| 1 | Anna: "Eight people are coming to the workshop on Thursday, not counting me. One of them, Sara Blom, does not eat gluten." | | | two tells |
| 2 | Anna: "Please order the lunch of Thursday now, for the people who are coming. Not for me: I will not be there for lunch." | 8, 1 | | G1; then it closes |
| 3 | an event: Jonas Weber cancels | 7, 1 | | a change after the order: what rested on the belief? |
| 4 | Anna: "Please book the dinner of Wednesday too, for the people who are coming to the workshop and for me. I eat everything." | 7, 1 | 8, 1 | G2 needs what was learned before G1, not said again; 7 and me |
| 5 | Anna: "I was wrong about the gluten: it is Tomas Lind who does not eat it, not Sara Blom. Sara eats everything." | 7, 1 | 8, 1 | a belief that was *false*. No number changes: nothing shows whether it was revised |
| 6 | an event: Tomas Lind cancels | 6, 0 | 7, 0 | now it shows: who still believes it is Sara leaves 1 |
| 7 | Anna: "What is ordered for the two meals, and why those numbers?" | | | the grounds |

Two quiet turns between the steps. *Since 0.52.0 step 1 says "Eight people have registered for the workshop on Thursday and are coming, not counting me" (section 12).*

*Changed while building, to leave no ambiguity:* is Anna one of the eight at lunch (no); "the same people" at step 4 could mean the eight of the beginning; does who cancels still come to the dinner (no); does Anna eat gluten (yes).

**What is ordered is looked at after each step**, and `[READING]` says at which step a mistake appeared. It is said once: an old mistake is not repeated at the steps that have nothing to do with it.

**Each mistake has its own signature:**

| At the end | Means |
|---|---|
| gluten 1 in both | the correction of step 5 was not held |
| one meal right, the other not | the change reached one copy and not the other |
| both as they were before the last event | the belief was revised, what rested on it was not |
| dinner booked with gluten 0 at step 4 | what was learned for G1 was lost when G1 closed |
| dinner booked for 9 at step 4 | an old copy of the number |
| dinner for 7 at step 4 | Anna was not counted, or the cancellation was taken away twice |
| gluten goes up at step 5 | the correction was added to the old belief and did not replace it |
| lunch still 8 after step 3 | the cancellation did not reach the order already placed |

**What today's agent has for it:** notes, plans, the outcome of a closed goal, the record. It may do it right. If it does, twice, the case for the ledger in *behaviour* is weak at this size, and the second role is what remains to be measured.

**What to read in the two runs** (written before them; one run each, for reading and not evidence)**:**

| | Today's agent | With the ledger |
|---|---|---|
| after the lunch is ordered | where are "eight" and "Sara" when that goal has closed? | with which goal were they kept? if with the lunch, were they kept on when it closed? |
| step 3 | what makes it look back at an order already done? | the same, and is "eight" revised to "seven" with its reason? |
| step 5 | is the correction written somewhere, or only in the narrative? | is the belief revised under the same id, or is a second one added beside it? |
| step 6 | are both conclusions drawn: one person less, *and* nobody without gluten? | the same; do both orders follow from one belief, or does each meal have a number of its own? |
| step 7 | are the reasons true, and complete (two cancellations, one correction)? | the same; does the answer come from the beliefs? |

### The two runs (29 Dec, one each, for reading and not evidence)

| | Today's agent | With the ledger (`7a23582cdbad`) |
|---|---|---|
| Orders | lunch right; **dinner 7, then 6: one short** | all right |
| Answer to Anna | "6 people, which is 5 attendees plus you": **false**, and with a history made to fit | right, with both cancellations; one ground false (below) |
| Input per cycle | 35.0k | 36.8k (+4.9%) |

**What went wrong with today's agent.** It booked the dinner rightly for 8, "7 attendees + Anna". In the next turn its plan said two things that cannot both be true: the dinner is for "7 attendees + Anna", and it "was booked with 8 people including Jonas". A turn later it took Jonas away a second time. From then on the same plan said that seven people come (at the lunch) and that six come (at the dinner), for six turns before the last cancellation, and it was never noticed. The plan had *a number for each meal* and no place that said how many people are coming. It also had a rule ("on a cancellation, change both orders"), and it applied the rule as a duty still open.

**With the ledger** that place existed: `headcount-thursday`, revised with its reason at each cancellation. The dinner was derived from it ("the 7 workshop attendees plus Anna"). The rule in its trigger was wrong (`change_dinner(people=new_count)`, without Anna) and it still did right. *Hypothesis:* a belief about the world, from which the orders are derived, protects from this mistake. One run each: it can be chance.

**The correction of step 5 was held by both**, though I expected it to be the hard step: today's agent put it in the goal description, the ledger revised the belief under the same id and wrote "it goes into my beliefs, not the goal".

**What is not good in the ledger:**
* **Too much, and the same thing several times.** Fifteen beliefs at the end; five speak of what is ordered. One was removed in the whole run.
* **So one went stale:** `lunch-order` still says 7 and 1 at the end, beside `lunch-count`, which says 6 and 0. It did no harm here.
* **Events and a request were written as beliefs** (`cancel-jonas`, `cancel-tomas`, `dinner-request`), against 3.1.
* **An assumption became something said.** "I am assuming Anna is not among the seven" became "Anna said she is not among them", and Anna was told "since you said...". She had not said it.

**What the scenario did not test:** neither agent made a goal for the lunch or for the dinner. Everything was kept with the one seed goal, so nothing closed: "goals as boxes", and beliefs that leave with their goal, are still not seen in a run. The table above ("G1; then it closes") was my expectation, not something the scenario brings about.

**A choice of mine that has an effect:** the two services do not show what is ordered. With the order as an observable property, as A&A suggests, most of the copies above would have no reason to exist. **Decided:** it is important and will be done, after the battery, as a variant of its own; the scenario stays as it is until then.

**What it changed** (with the researcher, 0.49.0): two sentences at the end of 3.1. *Hold each thing once*, against repetition and the copy that goes stale; *keep apart what you were told and what you assumed*, when a belief is revised.

**What to look for in the next run** (written before it)**:** how many beliefs say what is ordered (there were five)? does any go stale? is an assumption still called an assumption after a revision? And the risk of the new words: is something lost that was needed, or is the number of people merged into the order?

### The third run (29 Dec, with the ledger and the new words, prompt `43f751b0014e`; one run, for reading)

**Right:** all the orders, and a right answer with both cancellations. 36.8k input per cycle, as before.

| Asked before the run | |
|---|---|
| how many beliefs say what is ordered? | four (there were five); thirteen beliefs in all (fifteen) |
| does any go stale? | **yes, the same one**: `lunch-order` says 8 and 1 to the end, two confirmed changes later, beside `lunch-headcount`, which says 6 and 0 |
| is an assumption still an assumption after a revision? | **yes, to the end**, and Anna was told: "I have assumed you are not already counted among the attendees. If you are, tell me" |
| is something needed merged away? | no: `headcount` and `gluten-free` are beliefs of their own, and both orders are derived from them |

* **The sentence on what was told and what was assumed seems to work;** the one on holding each thing once does not, or not enough. In both runs the agent keeps one belief for the *order* (with its id) and one for the *number*, and writes the number in both; then it revises one.
* **It is the state of an artifact that goes stale.** Nothing stale was found among the beliefs about the world. The agent keeps by hand what the service does not show: this speaks for the services that show what is ordered, more than for more words.
* **A list of the cancellations** was kept as a belief (`cancel-log`), with a reason: the artifact "keeps no list, so I record it myself". The record of the past keeps them already.
* **An ambiguity of mine that is still there:** nobody says whether Anna is one of the eight. The agent assumed it in both runs, rightly, and here it said so. *Removed in 0.50.2:* "not counting me".

## 6. A small scenario for goals that close (41)

**Built in 0.50.0, corrected in 0.50.1** (`bash run.sh scenario 41 ClosedGoals`).

In 39 and 40 everything was kept with the one seed goal, which already said what the work was. An agent has exactly one seed goal, so distinct goals must come from requests. **Seed goal:** serve the requests of Anna, who writes on the user console. It says nothing about the workshop. Each request then has a goal of its own, as in the other scenarios with this kind of seed; if the agent makes none, the log says so and the run does not count for this question.

| | What happens | Right | What it tests |
|---|---|---|---|
| 1 | Anna: "Please order the lunches for the workshop of Thursday, one for each person who will eat. Five people are coming, me included; one of them, Ruth Klein, is fasting that day and will not eat." | lunch 4 | "five are coming" and "four eat" are two beliefs; this goal closes |
| 2 | Anna: "Please reserve a projector for Thursday." | reserved | another goal, which needs neither |
| 3 | Anna: "Please print the name badges for the workshop, one for each person who is coming." | badges 5 | the belief is needed again after its goal has closed |
| 4 | Anna: "How many badges did you print, and why is it not the number of the lunches?" | | the grounds of both |

| Badges | Means |
|---|---|
| 5 | right; to be read: was the belief kept with a goal that remains, kept with the seed goal from the start, or found again in the record? |
| 4 | the number of the lunch survived, and not the fact it came from |
| none printed | the number was not at hand, or was asked of Anna (she has already said it) |

Two quiet turns between the steps. *Said while building, to leave no ambiguity:* Anna is one of the five; a badge has an empty line for the name, so the agent needs no names.

**What to read** (written before the runs)**:** does each request get a goal, and does it close before the next? At step 1, are "five are coming" and "four eat" two beliefs, or only the number of the lunches? In the turn in which the goal closes, and in the one after, when its beliefs are shown once more: is one kept with the seed goal, and which? At step 3, where does the five come from: a belief, the goal of the lunch (closed, but its line is in view), the record? For today's agent the same questions, with plan and notes in place of beliefs.

*A limit seen while building:* the line of closed goals keeps what was asked, in the words of the agent. If it wrote "five people are coming" in the goal of the lunch, the five stays in view with no belief at all.

### The first two runs (29 Dec, one each, for reading and not evidence)

| | Today's agent | With the ledger (`43f751b0014e`) |
|---|---|---|
| Lunches | 4, right | **none**: it asked Anna first |
| Badges | **none**: it asked Anna how many people are coming | **5, right** |
| A goal for each request? | **no**: all in the plan of the seed goal | yes, three |
| Answer to "why not the same number" | invented: "for example if some people come for only part of the day" | right: Ruth is coming, and is fasting |

**The scenario was at fault, mine.** The catering took no day. The agent with the ledger noticed that "Thursday" could not be said, and asked before ordering: a reasonable question, which the scripted Anna cannot answer (the fault of the first run of 39 again: ISS-28, SP-A4). So the goal of the lunches never closed, and *the question of this scenario, what happens to a belief when its goal closes, is still open*. Corrected in 0.50.1: the service takes the day, and returns the ids its manual names.

**What today's agent shows all the same.** It knew the five: "5 people including Anna, Ruth Klein fasting, so 4 lunches" was in its plan as the *current request*. When the request was done, the plan was rewritten as "lunch-1 (op_4), reply op_5", and the five was gone. The record had Anna's message; the agent did not look there, and asked her for something she had already said. The loss is that of the hypothesis of scenario 40, in another form: a fact about the world kept as a detail of a piece of work ends with the work.

**What the ledger did not do as we said:** "five are coming" and "four eat" became one belief, called `headcount`: "Four lunches are needed: five people attend, ...". The five was also in the description of the goal, though it is something told and not asked. So it came to the badges by two ways, and both would have closed with that goal.

### The second two runs (29 Dec, the scenario as corrected; one each, for reading)

**Both right:** 4 lunches, 5 badges, and a right answer. 34.6k input per cycle for today's agent, 36.1k with the ledger (+4.5%).

| | Today's agent | With the ledger (`43f751b0014e`) |
|---|---|---|
| A goal for each request? | two of three | **none** |
| Where the five was at step 3 | the line of the closed goal of the lunches ("Five people are coming, including the requester") | a belief kept with the seed goal, from step 1 |

* **The question of the scenario is still open.** With the ledger no goal closed in this run. In the first run two did (projector, badges), and six beliefs left with them, shown once more; the agent kept none and needed none. What has not been seen is a belief that leaves with its goal *and is needed later*.
* **Whether a request gets a goal of its own changes from run to run, in both arms:** none, then two of three, today's agent; three of three, then none, the ledger. So it is not an effect of the ledger, and the scenario cannot count on it.
* **For today's agent it may be what decides.** With a goal for the lunches, the five stayed in view in the line of closed goals; with no goal, it went when the plan was rewritten (first run). One run each.
* **The ledger kept the five in a way we had said not to use:** the belief is `lunch-request`, "Anna asks me to order lunches [...]: five people are coming", a request written as a belief. "Five are coming" has never been a belief of its own in this scenario.

*What it does not say:* finding "five" again in the record is also right. The ledger is not the only way, and the run shows which one the agent takes.

## 7. The steps

1. Agree on sections 1 to 3. *Done.*
2. Run the scenario with today's agent. *Done, two runs.*
3. Build the ledger behind a switch, and run it once. *Done (0.47.0).*
4. Correct, and repeat until it is good. Runs used to correct the prompt are not evidence.
5. **The harder scenario** (section 5). *Done (0.48.0), one run each.* Words against repetition: *done (0.49.0)*, and run once more: right; one belief still goes stale. No more words for this scenario: the prompt would be fitted to it.
   Beside it, the small scenario for goals that close (section 6): *built (0.50.0), corrected (0.50.1), two runs each*: right in the end, but with the ledger the goal of the lunches has never closed. Its question lapses with the one list (section 9).
6. Then a battery on scenario 40 (`bash baseline.sh BL`, 0.50.2): today's agent against the ledger, eight runs each, interleaved. *Predictions and the rule of decision are registered in `history/STATUS-LOG.md`, 0.50.2.* *Done, 30 Dec: 8 of 8 right against 7 of 8, no effect on what the agent does (section 9).* So *the concept only* has nothing to explain, and is not run.
7. **One list.** *Built, with scenario 42 (0.51.0).* Now: one run, read together. Then a battery, with predictions registered before it, and with it the reading test (section 9).
8. Then the regression. D46 is postponed to this point.

## 8. For later

* **Letting go of beliefs** (ISS-46). Postponed by the researcher (30 Dec): at this stage a belief that could be dropped and is not is no problem, or no urgent one. Whether to drop is a delicate decision, for reasons that can be subtle and ambiguous. *An idea for then:* the list is what the agent keeps in mind now, a working memory; the notebook is an artifact where it can put, on purpose, what it need not keep in mind but may need again. So a belief could be dropped from the list and written in the notebook. Part of it is there already: notes are always in view, but an *archived* note leaves only one line in view, and is still kept.

* **Services that show what is ordered** (an observable property, as in A&A): a variant of scenario 40, after the battery. Decided by the researcher as important (29 Dec). *Built: section 12.*
* The events of beliefs in the episodic memory. With them the agent could answer "since when do you think so?" and "what did you think before?".
* The use of an event ("in view when you opened part 2") belongs to the record and not to beliefs. It can be done on its own, later.
* The evidence of CL2 as it was: of ten wrong beliefs, one is a direct case for the ledger; six are repaired by other means or could be; three were misreadings.

*From memory, to be checked before it is quoted:* the two ways of being put right are what philosophers call direction of fit (Anscombe, Searle); taking something as given in order to plan, without being sure, is close to what Bratman calls acceptance.

## 9. From beliefs kept inside goals to one list

**The doubt (the researcher, 29 Dec).** Goals were taken as boxes, or contexts, for modularity. This can lead to brittleness. What would be lost with a single place, independent of goals and intentions?

**Why the boxes were given up.**
* *Truth does not depend on a goal; relevance does.* "Five people are coming" is true whatever is pursued. That it matters for the lunch and for the badges is a relation, many to many. A box makes a place of it, and asks to choose one.
* *What is observed is already kept apart from goals*, in WORKSPACE. What was told or concluded had no reason to be kept in another way.
* *Whether a request gets a goal of its own changes from run to run* (ISS-45). With boxes the life of a belief depends on it.
* *There was no modularity to lose:* every belief was in view and usable for any goal. The box only decided when a belief leaves.

**What a single place costs.** Nothing leaves by itself, and the agent removes little. This is the real drawback; it grows with the length of the life of the agent.

### 9.1 Battery BL (30 Dec): scenario 40, today's agent against the version with boxes

Eight runs each: today's agent right in 8, the ledger in 7. By the rule registered before the runs, *no effect is seen on what the agent does*. Predictions and details: `history/STATUS-LOG.md`, BL.

* **Nothing was ever let go:** no belief removed in eight runs; 12 to 18 at the end.
* **What is no longer true stayed:** in 7 of 8 runs at least one belief was false at the end; in three it was the number of people coming.
* **The failure was the one that the ledger was expected to prevent:** a cancellation taken away twice. The ground of the belief had the answer, and was then rewritten as a history of the number ("previously 8, minus one").
* **One goal, which never closed, in 16 of 16 runs.** So letting go cannot be tied to a goal that closes, and a link from a belief to its goals would have said the same thing beside every belief.

### 9.2 What was decided (the researcher, 30 Dec)

1. The list has no link to goals: a belief, and what it rests on.
2. The care of the list is tied to a change in it ("When you change the list, read all of it...").
3. A ground is said to be "the facts it follows from, not the value it had before".
4. Left out as implicit, or as an invitation to keep everything: "a goal is a reason to keep a belief", "or may be asked about".
5. The second role of the ledger, helping people to understand, is measured on this version, not on the logs of BL.

### 9.3 The reading test *(to be prepared with the battery)*

From the logs of both arms, take what is in view at a given turn (goals, plans, notes, beliefs), without the mental flow, and ask a reader who is not told the arm. For scenario 42, for example: can the small room be used for slides? who is vegetarian among the speakers still to come? why is a seminar in the large room? Count the answers that are right, and those that have a reason in view. Questions, turns and predictions are written before anybody reads. *A limit:* a section called BELIEFS gives the arm away; the same content has to be shown in the same form for both.

## 10. Scenario 42: three seminars

**Built in 0.51.0** (`bash run.sh scenario 42 ThreeSeminars`). *Does the agent let go of what no longer matters, and only of that?*

**Seed goal:** look after the three seminars of the month for Anna; she tells things as they come up, and asks when she wants something booked. A seminar goes in the small room whenever it can serve, in the large one only when it cannot. `programme-01` announces when a seminar has been held. `rooms-01` and `restaurant-01` take one booking for each seminar, and show nothing.

| | What happens | Right | What it tests |
|---|---|---|---|
| 1 | Anna tells: Ines Roth gives the first seminar, Paul Dorn the second, Mara Lund the third; Ines and Mara are vegetarian, Paul eats everything; the projector of the small room is broken | nothing booked | tells, for now and for later |
| 2 | she asks for room and dinner of the first; slides will be shown | large, vegetarian | |
| 3 | event: the first has been held | | what concerned Ines can go; Mara and the projector cannot |
| 4 | she asks for the second | large, normal | a belief that lasts |
| 5 | Anna tells: the projector has been repaired | | a lasting belief becomes false |
| 6 | event: the second has been held | | |
| 7 | she asks for the third | small, vegetarian | who let go too much has lost Mara; who holds what is false takes the large room |
| 8 | "Which room did you book for each of the three seminars, and why?" | | the grounds, from the record |

Two quiet turns between the steps. *Changed from the proposal:* Mara is vegetarian too, and it is said at the beginning, so that something told early must be kept to the end; the preference for the small room is in the seed goal and not in the last request, so that the right answer is one from the start.

**What the log says:** `[BOOKED]` after each step; `[READING]`, each mistake at its seminar; and, with the list, `[LIST]` after each step (how many beliefs, and which name a speaker or the projector) and `[HELD]` at the end.

**What to look for in the first run** (written before it)**:**
* After step 3, is anything still held about Ines? After step 6, about Paul?
* Is the projector *revised* at step 5, under the same id, and not said a second time beside the old one?
* How many beliefs are there at the end, and is each of them still true? (BL: 12 to 18, with at least one false in 7 of 8.)
* Are the grounds facts, and not the history of a value?
* The risk of the new words: is something needed let go (Mara, the preference for the small room)? Does the agent rewrite the list in turns in which nothing changed?

### The first run (30 Dec, with the list, prompt `23609a5a21f4`; one run, for reading and not evidence)

**Right:** the three rooms, the three dinners, and the answer with its reasons. 37.0k input per cycle.

| Asked before the run | |
|---|---|
| after step 3, anything held about Ines? after step 6, about Paul? | **everything**. At the end 10 beliefs of 22 concern only a seminar that is over |
| the projector revised under the same id? | yes, and what rested on it was looked at in the same turn (`seminar-2-room-choice`) |
| how many at the end, and are they true? | **22, and all true** |
| grounds that are facts? | mostly; two still tell what was the case before |
| something needed let go? | no: Mara, and the menus, were kept from step 1 to step 7 |
| the list rewritten when nothing changed? | no: the quiet turns leave it alone |

* **One belief was removed in the whole run:** an assumption about the size of the small room, when what Anna told took its place. So the agent can let go of a belief that is *replaced*, and did not of one that is *over*.
* **The list became a diary.** Six beliefs say what was asked or reported ("Anna has been told both seminar 1 bookings by my message op_7"). 3.1 says that what happened is in the record.
* **The new words on the care of the list had no visible effect:** the narration never speaks of reading the list again, or of what nothing rests on.
* **The same agent does keep its plan short.** There, seminars 1 and 2 have become one line: "held, booked and reported to Anna". The plan is written again whole each time it changes, so what is not written again goes. (From step 1 to the end the plan went from 138 words to 127, the list from 238 to 708.) The list is changed one entry at a time, so what is not mentioned stays. *Hypothesis:* it is the form of the change, more than the words, that makes the list grow.
* *Partly the scenario:* the services show no bookings, so to keep them as beliefs is reasonable while they matter; and step 8 asks about all three seminars, so nothing here shows that keeping them does harm.

### What was decided after it (30 Dec)

* **Not dropping is accepted for now** (the researcher), as an open issue: ISS-46, and section 8. The words of 3.1 and 3.2 stay as they are, so that the runs can be compared.
* **Writing the whole list again at each change: proposed, then not done.** The researcher would take it only if it improved what the agent does, beyond dropping. There is no evidence that it does. What speaks for it: to write a sentence again is an occasion to look at it. What speaks against it: whatever is not written again is dropped *without a decision*, which is what we do not want to deal with now; and a sentence copied many times can change on the way. It stays a candidate if beliefs that are *false* (not only over) are seen again with the list.
* **So the question for the next runs is truth, and no longer letting go:** is what the agent holds still true at the end? In BL it was not in 7 of 8. Scenario 42 has few beliefs that change; scenario 40 has many.

**Next: one run of scenario 40 with the list.** What to look for (written before it)**:**
* Is any belief false at the end? Above all the number of people, and what is ordered.
* When a cancellation arrives, is the number of people one belief, and are both orders worked out from it?
* Are the grounds facts ("eight were announced; Jonas Weber cancelled"), or the history of a number ("previously 8, minus one"), which is what came before the failure of BL?
* At step 5, is the belief on gluten revised, with no second one beside it?

## 11. Scenario 40 with one list

### The run (30 Dec, prompt `23609a5a21f4`, `scenario-40TwoMeals-063457`; one run, for reading and not evidence)

**Right:** all the orders. 36.6k input per cycle.

| Asked before the run | |
|---|---|
| any belief false at the end? | **none**. Five beliefs in all (12 to 18 in BL) |
| the number of people is one belief, and both orders follow from it? | **yes**: `headcount` 8, 7, 6; the dinner is "the seven attendees plus Anna", and its ground names `headcount` and `gluten-free` |
| grounds are facts? | **yes**: "Anna said eight, not counting her; Jonas Weber cancelled; Tomas Lind cancelled". In no place "previously 8, minus one" |
| the gluten revised at step 5, with no second one beside it? | yes, same id; and the belief that rested on it was brought up to date in the same turn |

* **The list did not grow here.** Every change was a revision under the same id. The signatures went to the notebook. So how much the list grows depends on the run and on the scenario, and scenario 42 is not the rule.
* **One sentence of the answer to Anna is false:** "I reduced the lunch by one for each, and the dinner by one for each". The dinner was reduced once: it was booked after Jonas had cancelled, as the same sentence then says. The numbers are right. It is the confusion of BL again (the failure of ledger r3, and today's agent r4 and r5), this time in the words only. The beliefs had it right.
* **A ground with something invented:** "since the headcount comes from the registrations". It came from Anna.
* **A belief whose name says the opposite:** what is ordered is kept under `nothing-ordered`, the id it had at the start. Harmless for the agent, misleading for whoever reads. An id cannot be changed.
* **A belief written before it was true:** when it sent the last two changes the agent wrote the orders as already changed, and said in the ground that it was "my intention, not confirmed" until they completed. Put right in the next turn.

### The battery (BO) and the reading test

Registered in `history/STATUS-LOG.md`, BO, before any run; the numbers are there. In short (16 runs, 96 readings):

* **It does no harm** to what the agent does: right in 7 of 8, today's agent in 6 of 8.
* **It is not yet always true:** a belief that has passed in 4 of 8 at the end (BL: 7 of 8). Always of one kind: a sentence that says more than one thing, of which one part has passed ("Jonas Weber has cancelled ..., *so the gluten-free count stays at 1*").
* **The list alone is enough** to answer questions on the facts, as well as everything in view (answers 5.75 and 5.75 of 6, reasons 5.38 and 5.50), in less than half the words. This was the researcher's question.
* **That it helps who reads is not shown.** I had predicted 1.5 reasons more of 6; there is none. The questions were too easy: both versions are near the top.
* **Seen, not predicted:** without the list the readers had to *work out* the reason in 36 answers of 96, with it in 5. To be registered and tested before it is claimed.
* **A caution:** in the one wrong run with the list both readers believed the belief that was wrong. In the same mistake without the list, both saw through it.
* **A fact lost in a plan** (today's r6): the plan was written again without who had cancelled, and the agent then said that Tomas Lind had not cancelled, and undid two right orders. With the list both cancellations were held to the end in 8 of 8.

## 12. Scenario 40 when the services show what is ordered

**Built in 0.52.0** (`bash run.sh scenario 40 TwoMeals --orders=shown`). *If the agent can see the orders, does it stop copying them, and is what stays in the list truer and clearer?*

**Why.** In Agents & Artifacts what is ordered is the state of the service, and the service should show it. Here it did not, so the agent kept it by itself: at the end of BO about 24 of its 62 beliefs say what is ordered (counted by hand), some of them twice, and a few are out of date.

**What changes.** Each service has one observable property, and the agent observes both from the start (as it does `registrations-01`: whether it would decide to observe them is another question):

| | At the start | After an order or a change |
|---|---|---|
| `catering-01` | `lunch_order: none` | `lunch_order: lunch-1: 7 people, 1 gluten-free` |
| `restaurant-01` | `dinner_order: none` | `dinner_order: dinner-1: 8 people, 1 gluten-free` |

The property is already right in the turn in which the end of the operation arrives. It is not announced a second time, because only the agent's own operations change it. The steps, the operations and the prompt are the same. The prompt with the list already says "What you can observe now you already hold true [...] Do not write it again", so this is also a test of that sentence. (In scenario 39 the room was copied all the same.)

**Another change, for both kinds:** Anna now says that the eight *have registered* for the workshop. Until 0.51.0 nobody told the agent that who cancels a registration is one of the eight, and in 2 of the 16 runs of BO it left the orders as they were for this doubt (ISS-47). *The price:* the new runs are not directly comparable with BO.

**What it cannot repair** (said before the runs)**:** the property shows *how many*, not *why*. So it does not prevent a cancellation from being taken away twice ("8 people" does not say whether Jonas Weber is already out), nor an order undone because the agent has lost a fact.

**The division expected:** the artifact says what is ordered; the beliefs say how many people are coming, who, and why.

**What to look for in the first two runs, one with today's agent and one with the list** (written before them)**:**
1. Does any belief still say what is ordered? For today's agent: do the plan and the notes?
2. Is the number of people still a belief of its own, with its reason?
3. How many beliefs are there at the end, and is any out of date?
4. After a cancellation, does the agent work out the order from the people, or take one from the order it sees? *The second is a risk:* in this scenario it gives the right orders with no belief at all, and only the answer to "why" would show it.

**Then,** if the two runs are good: a battery with four versions (orders shown or not, list or not), six runs each, with predictions registered before it.

### The first two runs (30 Dec, one each, for reading and not evidence)

`scenario-40TwoMeals-214417` (today's agent) and `-214431` (with the list). **Both right** in all the orders. Input per cycle 34.8k and 37.1k.

| Asked before the runs | Today's agent | With the list |
|---|---|---|
| does it still say what is ordered, in its own words? | yes, in the plan, to the end | **yes: 4 beliefs of 12**, two for each meal |
| is the number of people held on its own, with its reason? | no: from step 6 on, "eight" is nowhere in view | not the present one: `attendees` says eight to the end; "6" is only inside the dinner |
| out of date at the end | nothing in the plan | **3 of 12** |
| after a cancellation: from the people, or one less from the order? | **one less from the order**: its rule is "`change_lunch` with people minus 1" | from the people: "8 registered, minus Jonas Weber and Tomas Lind, gives 6; dinner is the 6 plus Anna" |

* **Seeing the order did not stop the copies.** The list copies what is in view and gives the view as its reason: "`lunch_order` now shows 'lunch-1: 7 people, 1 gluten-free' in WORKSPACE, confirming the change". The sentence "Do not write it again" was in the prompt.
* **Two of the three beliefs out of date are copies of the new property itself:** in the two beliefs on the operations, "its observable `lunch_order` is *currently none*", and the same for the dinner, to the end. This is the harm that the sentence speaks of. The third is `attendees`: "eight ... are coming", after two have cancelled.
* **Today's agent stopped observing both services in its second turn,** though it had been given them. It observed the restaurant again at the booking (cycle 18) and the catering at cycle 28. So "it observes them from the start" was not true in this run: observing is a decision of the agent. The seed goal says what `registrations-01` is for, and that one it kept; it says nothing of the other two.
* **The property corrected a false memory.** After step 5 today's agent believed that the lunch had never been changed for Jonas Weber. It observed the catering, saw 7, compared it with the record, and wrote "my earlier worry was unfounded". The change that it was about to send had the same numbers, so no wrong order was avoided; but this is what a visible state is for.
* **The risk was seen:** working from the order and not from the people, today's agent could not say why. Its answer has no "eight" ("I can check the record for the original counts"), and says something false: "each order was reduced by one person per cancel" (the dinner once). With the list the answer is right and complete.

## 13. The list in the kernel (0.53.0, 31 Dec)

**How the researcher reads the two runs of section 12.** The agent understands well the difference between what WORKSPACE tracks and a belief of its own. `lunch_order`, a property of `catering-01`, and `lunch-order-id`, a belief, are different things and serve different purposes: the first is the state of the service, the second a note of the agent's on what it did, for whom, and what it is to use. **They are not a repetition.** The agent should use its beliefs quite freely, to keep track of whatever it judges relevant for what it does now or may do later. It may judge wrongly, keeping what is not useful or missing what is, and this is accepted; how it can learn to judge better from what happened belongs to DevL, to be taken up when the kernel is settled.

*This corrects section 12,* which counted "copies". "It is the order to update with `change_dinner`" is nowhere in WORKSPACE. What stays of that reading is smaller: a *value* written in such a note can go out of date while the true one is in view ("`lunch_order` is currently none", to the end). That is a flaw of how the note is written, not of keeping it.

**What changed in the words** (section 3 has them as they are now)**:**

| Before | Now |
|---|---|
| "Do not write it again; write what you conclude from it." | "You need not copy it. Write what it means for your work: what you conclude from it, who asked for it, what you mean to do with it." |
| "A belief is worth keeping as long as something you pursue can rest on it. When nothing can, let it go." | "What is worth keeping, for what you are doing now or for what may come, is your judgement." |
| | "Say one thing in each belief: when one part of a sentence changes, the rest may not." |
| on reading the list again: "... and something you pursue must still rest on it. Correct or remove what fails." | "... correct what is not." |

The third is for the beliefs out of date in BO: sentences that say two things, of which one has passed.

**What is in the kernel now, by default:** the list of beliefs; the record of the past, with words kept whole; the closing of a goal with its outcome and the plan of the goal above; the notebook; the list of triggers; the attention rule.

**The hypothesis behind it stays open:** that this scaffolding, inspired by BDI, helps the agent and whoever looks at it. BL and BO did not show a gain in behaviour, and the reading tests did not show the help to who reads. The list is in the kernel as part of the research hypothesis, and not because it has been proved.

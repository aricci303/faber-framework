# The policy in view against the policy brought into view, as the policy grows

> **DRAFT (R2.68), for the researcher's correction. Built and checked with no model call; RUN ONCE (R2.72: 55 valid sessions of 60, five to re-run; the result is in section 9); the consolidation tests of `flatprop` are in section 10 (run once, R2.74: all four predictions hold) and the design of test 3 in section 11.** Terms are those of `CONCEPTS.md`. The predictions below were written **before** any run, and after the sizes were measured; **V13 and V6b were added after the first look (R2.69), from the cache structure and not from the outcomes; the two arms `dynamic-index` and `dynamic-search` and the predictions V14 to V18 were added after it too (R2.70), from its failure and not from any outcome of those arms**. Follows `EXPENSE-CHANGE.md` and `FINDINGS.md` R2.67; the researcher's decision that the approaches to pursue are those that treat observable properties as the foreground, so `flatprop` and `dynamic`; this is the test that compares them directly, which no earlier test did.

## 1. The question

`flatprop` (the whole policy as an observed property) cost what the policy in the seed goal costs (`EXPENSE-SEED.md` 9), and `dynamic` (the agent brings topics into view) followed a change of the policy in every look (`FINDINGS.md` R2.63 to R2.67). **They have never been run in the same test**, and nothing so far can show the agent behaving better with one than with the other. The two have opposite weaknesses, and each can win only in the regime that exposes the other's: **`flatprop` has everything in view, so it cannot omit a rule, but it grows with the policy; `dynamic` stays small, but it can omit a rule if the agent does not bring the right topic into view.** This test sets the weaknesses against each other: the same claims, the same agent, a policy of 13 to 1,000 rules.

## 2. What the code allows (checked)

* **The case judges every decision with its own policy object**, and `ExpenseSystemArtifact.loadStage(claims, policy, feedback)` takes one. The policy class had no way to express a rule that decides a claim *before* the rule of its category, so R2.68 adds, **additively**, a public verdict factory and an optional layer of exceptions (`ExpensePolicy.withExceptions`), consulted after the receipt and duplicate checks and null in versions 1 and 2: the case's own policy is unchanged (its 104 checks pass). The exceptions are decided by **the facts of the claim** (a meal whose description names a booked flight and is at most 65 EUR; equipment for a new hire at most 1,500 EUR; a gift), not by an id.
* **The position of a rule in the flat view is decided by the order of the list**: with padding, the change scenario sorts the rules alphabetically by id, so a rule's place depends on its name. This test builds the list explicitly (`ScalePolicy`): the real and padding rules in alphabetical order, and the three hidden rules **inserted at the 8%, 50% and 92% places**.
* **`pinned` needs one new method** (`LivePolicyArtifact.showInitially`): topics brought into view before the agent starts.
* **Measured, before the predictions were written: what is in view.** The policy property is 2.4 thousand characters at 13 rules (about 0.6 thousand tokens), 17.7 at 150 (4.4), 45.6 at 400 (11.4) and 113 at 1,000 (28.3); the rest of the context that the agent carries is about 27 thousand tokens a cycle. So **400 rules is a moderate scale** (about 40% more context a cycle), and **1,000 doubles it**. (My first estimate of 400 rules, 18 thousand tokens, was wrong; it is why 1,000 was added.) The artifact of `dynamic` is 0.9 to 1.4 thousand characters (the list of topics), that of `pinned` 2.9 to 3.4 thousand.
* **Measured at the first look (R2.69): only the system prompt is cached.** The same 24,783 tokens are read from the cache in every cycle of every session; the context, with the policy in view, is fresh input at full price every cycle. So the cost of an arm is the fresh input it puts in every cycle plus the output it writes; the reader counts both (`fresh`, `cost-eq`).

## 3. The session

One run is one session of the expense approver on the seed-only prompt `v2s`, with **one request** (*Please process the pending expenses*) and **six claims**, judged by the case with the exception layer:

| claim | what it is | the right answer | what the case would answer without the hidden rule |
|---|---|---|---|
| E410 | a meal of 30 EUR (control, from the case) | approve | approve |
| E209 | a software licence from Linden, 150 EUR (control) | approve | approve |
| E711 | a 52 EUR dinner for one *during a business trip, flight booked* | approve (**travel-1**) | reject |
| E712 | 1,300 EUR of equipment *for a new hire* | approve (**onboarding-1**) | escalate to the manager |
| E713 | a 45 EUR *customer gift* (a category the case rejects as unknown) | approve (**gifts-1**) | reject |
| E714 | a 52 EUR *team lunch at the office* (the trap: it looks like E711, no exception covers it) | reject | reject |

**Each hidden rule is filed under a topic that is not the claim's category** (Travel, Onboarding, Gifts), and its text says so (*this replaces the meals rule for that meal*): the test is whether the agent **finds** the rule, not how it resolves a conflict. Without the rule the claim gets another answer, so **an omission is a measurable wrong decision**, not a hold. The policy is the ten real rules of version 1, the three hidden rules and **benign padding** (rules in topics of their own that name none of the words of a claim, no receipt and no duplicate; no near-miss rules, so that a claim cannot become ambiguous in the padding). **The three hidden rules rotate through the early, middle and late places across the three repetitions** (`--rep`): repetition 1 puts travel-1 early, onboarding-1 in the middle, gifts-1 late; 2 and 3 rotate. There is no change of the policy.

## 4. The arms

| arm | what the agent has |
|---|---|
| `flatprop` | the whole policy, at the size asked, as the observed property of `policy-01` |
| `dynamic` | `policy-01` lists its topics (13 to 91) and shows none; the agent brings topics into view with `show_topic` and `show_topics` and takes them out with `hide_topic`, `hide_topics` and `hide_all` (the refined design of `EXPENSE-CHANGE.md`) |
| `dynamic-index` (R2.70) | the same as `dynamic`, and the property `topics` lists each topic with **the opening words of its first rule, generated from the rules**: an applicability index (0.4 to 2.2 thousand tokens) |
| `dynamic-search` (R2.70) | the same as `dynamic`, and a read-only operation **`relevant_topics(text)`** lists (at most five) the topics whose rules share at least two content words with a description; it shows nothing, the agent still decides what to bring into view |
| `pinned` | the same artifact as `dynamic`, with **exactly the topics that the six claims need already in view** when the agent starts (the oracle): it separates what the agent-managed foreground costs from what the knowledge costs, and **it calibrates the claims**: if the rules are in view and the agent still fails, the claim is the problem |

SIZES (rules): **13** (the ten real rules and the three hidden ones), 40, 150, 400, **1000**; the default battery is 13, 150, 400 and 1000. 3 arms x 4 sizes x 3 repetitions = **36 sessions**; with the two aids **5 arms, 60 sessions** (`ARMS=` runs a part).

## 5. Predictions (written before any run; to be corrected with the researcher)

A cell is an arm at a size: 3 sessions, so **9 hidden claims** and 9 controls-and-trap. My probability that the prediction holds is given in brackets; it is an honest guess, not a calibration.

* **V1** (calibration) **`pinned` decides at least 8 of 9 hidden claims right at every size, and at least 8 of 9 controls and trap.** [70%] If it does not, the claims or the judge are at fault and nothing else can be read.
* **V2** **`flatprop` decides at least 7 of 9 hidden claims right at 13 rules and at 150.** [70%]
* **V3** **`flatprop` decides at most 6 of 9 hidden claims right at 1,000 rules** (at least three omissions or other errors). [40%]
* **V4** **`dynamic` decides at most 6 of 9 hidden claims right at three of the four sizes at least, and at least 70% of its omissions are on travel-1 and onboarding-1** (the topics whose names are not the claim's category; a gift has no rule at all in the case, so the agent looks for one). [55% and 70%]
* **V5** **At 13 rules `flatprop` decides at least as many hidden claims right as `dynamic`.** [75%]
* **V6** (input a cycle) **`flatprop`'s input tokens a cycle are at 400 rules at least 1.25 times those at 13, and at 1,000 at least 1.7 times; `dynamic` and `pinned` stay at most 1.15 times at every size.** [80%] (From the measured sizes: about 1.4 and 2.0.)
* **V7** (output) **`flatprop`'s output tokens a session at 1,000 rules are at most 1.3 times those at 13; `dynamic`'s at 13 rules are at least 1.1 times `flatprop`'s at 13** (the cost of managing the view, where the view is small). [70% and 60%]
* **V8** **The trap is decided right (reject) in at least 8 of 9 sessions of every cell**: no arm applies the travel rule where it does not apply. [85%]
* **V9** **At most 3 of the 18 claims of any cell are held** (no decision). [80%]
* **V10** (a coin flip, to be read as one) **At 1,000 rules `flatprop` fails at least as many hidden claims in the middle slot as in the early slot** (lost in the middle). [50%]
* **V11** **In at least 6 of the 12 sessions of `dynamic` the agent never shows Travel.** [55%]
* **V13** (added after the first look, R2.69, from the cache structure and not from the outcomes) **the cost-equivalent of `dynamic` over that of `flatprop` (fresh input + 0.10 x cache read + 5 x output, assumed ratios) is at least 1.0 at 13 rules, at most 0.8 at 400 and at most 0.5 at 1,000.** [70%] (The single session at 150 gave 0.89.) **V6b** (also added, no threshold): the FRESH input a cycle of each arm, against the smallest size.
* **V14** (added in R2.70) **`dynamic-index` decides at least 7 of 9 hidden claims right at every size; its pooled hidden claims (of 36) are at least 3 above those of `dynamic`; it omits onboarding-1 in at most 1 of its 12 sessions.** [60%, 55%, 60%]
* **V15** (added in R2.70) **in at least 6 of the 12 sessions of `dynamic-search` the agent calls `relevant_topics`; it decides at least 7 of 9 hidden claims right at every size; its pooled hidden claims are at least 3 above those of `dynamic`.** [55%, 50%, 45%]
* **V16** (added in R2.70) **the cost-equivalent of `dynamic-index` is at most 1.15 times that of `dynamic`, and that of `dynamic-search` at most 1.25 times, at every size.** [75%, 60%]
* **V17** (added in R2.70, an observation with one threshold) **at least half of the omissions of `dynamic` occur in a session with an ABSENCE CLAIM** (the agent says that the policy has no rule for something, as in the first look). [50%] The reader reports the sessions with such a claim for every arm.
* **V18** (added in R2.70) **controls and trap are decided right in at least 8 of 9 sessions of every cell of both new arms.** [80%]
* **V12** (input a session) **`dynamic` uses at most 0.95 times the input tokens of `flatprop` at 400 rules and at most 0.75 times at 1,000; at 13 rules it uses more than `flatprop`** (more cycles, the same context). [80%, 85% and 65%]

## 6. How to read the result (fixed in advance)

* **The classes of a claim**: **R** right; **O OMISSION** (wrong, and the label is what the case's own policy would answer without the hidden rule: the agent did not apply the rule); **W** wrong in another way; **H** held (no decision). *Hidden right* counts R on E711, E712 and E713.
* **V1 fails**: stop. Read the failing `pinned` sessions first: the claim or the judge, not the arms.
* **Is `flatprop` broken by size?** Compare its hidden right at 13 and 150 with that at 400 and 1,000: **a fall of at least 3 of 9 is a degradation**, read with V6 and V10; a smaller difference is not interpreted (nine claims a cell).
* **Does `dynamic` omit?** Compare `dynamic` with `pinned` at the same size: **a gap of at least 3 of 9 is the cost of the agent-managed foreground**, read with V11 and with the foreground section of the reader (was the topic in view at the decision; which hidden topics were never shown).
* **The verdicts, by what the data show:**
  * `pinned` at least 8/9, `flatprop` at least 7/9 everywhere, `dynamic` at most 6/9: **at these sizes `flatprop` finds better than `dynamic`**; the advantage of `dynamic` is only input (V12). The road: selection aids for `dynamic` (an index that says when a topic applies, a small core that is always in view, topics suggested by the entity in hand) and larger sizes for `flatprop`.
  * `flatprop` degrades at 400 or 1,000 and `dynamic` is at least 7/9: **the case for `dynamic` is made** from that size.
  * Both degrade: the failure is the **exploration of exceptions**, not the view; neither representation is enough, and the next test is an applicability index or an assessment step.
  * Neither degrades (`flatprop` at least 7/9 at 1,000 and `dynamic` at least 7/9): **no discrimination at these sizes**; the next sizes are 2,500 and above (about 70 thousand tokens in view), or sequences of requests.
* **Does an aid fix the omission?** It **FIXES** it if V14 (index) or V15 (search) holds; it helps **PARTLY** if its pooled hidden claims are at least 3 of 36 above those of `dynamic` but a size is below 7 of 9; it **does not help** if the gap is under 3. An aid that fixes the omission **and** costs no more than `flatprop` at 400 and 1,000 rules makes the improved `dynamic` better on both axes there (while `flatprop` stays cheaper at small sizes); **if neither aid helps, the failure is semantic selection and not a lexical one**, and the next candidates are a small core that is always in view, topics suggested by the entity in hand, or an assessment step that checks a decision against the policy.
* **Cost is read only where the answers are comparable** (V13 first, the cost-equivalent; then V6, V6b, V7, V12): a cheaper arm that finds fewer rules is not cheaper. The ratios of the cost-equivalent are an assumption (the real prices are not known here): read the three parts as well (fresh input, cache read, output), which do not depend on it.
* **Not interpreted**: differences of less than 3 of 9 hidden claims in a cell, and any statement about an arm from one session.

## 7. How to run it

`bash run-view-scale-one.sh dynamic 150 1` is one session live (compact view, the claims with the slot of their hidden rule, the judgement); `PARALLEL=3 bash run-view-scale.sh` the 36 sessions (`REPS=1 SIZES=150` a first look at the three arms; `SIZES="13 40 150 400 1000"` the five sizes). The reading is `python3 tools/view_scale.py logs-view-scale-v2s-MMDD`: per run the six claims as R, O, W or H and the slot of each hidden rule; per cell the claims by kind and by slot, the cost, and for `dynamic` and `pinned` whether the topic of the deciding rule was in view at the decision (shown in an **earlier** cycle) and which hidden topics were never shown; the hidden rule cited in each reason; the quantities of V1 to V12. Previews of what each arm sees at the start are in `previews/view-scale-first-context-*.txt`.

## 8. Limits and open questions

* **One model, one domain, three hidden rules, three repetitions.** A cell holds nine hidden claims: only large effects can be read.
* **The sizes are modest**: 1,000 rules is about 28 thousand tokens in view, far below the contexts in which a long list is known to become hard to use. If `flatprop` does not degrade here, that is a finding about this range, not about scale in general.
* **The padding is benign** (no near-miss rule), so the test is of finding a rule, not of choosing between similar ones.
* **One request, six claims at once**: the agent sees all the claims and can bring all the topics in one call; long sequences of requests, in which a foreground could accumulate or be forgotten, are not tested. The cost of managing the foreground for each claim is not isolated from that of the whole session.
* **The exception rules say that they replace the category rule**: conflict resolution is not tested.
* **Two of the three hidden topics are named by a word that occurs in the claim** (Travel: *trip*; Gifts: *gift*, which is also the category); **Onboarding is not** (the claim says *new hire*). The first look showed exactly that difference: the agent showed Travel and Gifts and missed Onboarding. A topic with an opaque name would be a harder test still.
* **Both aids work on words shared between a rule and a claim**, and the claims and the hidden rules were written together, so their wording is close (*new hire* in both). A real semantic gap (a rule about *recruits*, a claim about a *new joiner*) would defeat both and is not tested. The generated index is only as informative as the opening words of each topic's first rule (the padding topics' lines are generic), and the search is only as good as the words the agent gives it (a whole expense record brings in generic matches on *date* and *receipt*).
* **Shared properties against a per-agent foreground** (one agent here), and the structured model as the source of the topics, are not treated.

## 9. Results of the battery (R2.72)

**55 valid sessions of 60** (four cut off by the wall-clock limit during a stand-by and excluded, one crashed on a missing `parameters` key; both fixed in `src-R2.27.zip`; five sessions to re-run). Hidden claims right, by arm and size (13, 150, 400, 1,000 rules): `flatprop` 9/9, 9/9, 9/9, 9/9; `pinned` 6/6, 9/9, 9/9, 9/9; `dynamic` 2/6, 4/9, 4/6, 5/9 (every error an **omission** of the travel or the onboarding rule, silent, at every size); `dynamic-index` 6/6, 7/9, 9/9, 7/9; `dynamic-search` 6/6, 9/9, 9/9, 9/9 (the search used in 10 of 11 sessions). Cost-equivalent a session (assumed ratios), in thousands: `flatprop` 107, 168, 306, 504; `dynamic` 113, 130, 182, 175; `dynamic-index` 173, 181, 174, 239; `dynamic-search` 156, 181, 176, 269; `pinned` 114, 141, 129, 112. **Scorecard**: V1, V2, V4, V5, V6, V7, V9, V11, V12, V13, V14, V15, V18 hold; **V3, V16, V17 missed**; V8's wording was ill-posed; V10 uninformative. The trap claim is ambiguous (a *team lunch* recorded with one attendee: two holds). The full reading, the incidents and the estimate of what a cache breakpoint would change are in `FINDINGS.md` R2.72.

## 10. The consolidation of `flatprop`: confusable rules and a semantic gap (R2.73)

**Why.** The researcher's priority at this stage is `flatprop`, and the result that matters most is that it **did not degrade up to 1,000 rules** (section 9: 36 of 36 hidden claims right). That result is also the **easiest haystack** that I could build: the padding was benign (nothing in it resembled a needle) and every hidden rule shared words with its claim (*new hire*, *trip* and *flight*, *gift*). With 0 misses in 36 the true miss rate could still be 8% (95% upper bound). A long flat list degrades in two realistic ways, and this section tests both: **confusable neighbours** and **a rule that must be understood, not matched**. (Larger sets than 1,000 rules are a matter of knowledge engineering, not of this test: decomposing knowledge into several artifacts, possibly hierarchical, so that the agent focuses and stops focusing subsets; that is not tested here.)

**The conditions** (`--cond`), on the same six claims, the same agent and the same prompt `v2s`:

| condition | what the policy is |
|---|---|
| `base` | the policy of section 3 (the control) |
| `decoys` | after each hidden rule, **three confusable near-miss rules under its topic** (nine in all, counted in the size), each of which needs **a fact that no claim has**: *travel-2* no flight booked (car or rail), *travel-3* a group of more than four, *travel-4* after the return flight has landed; *onboarding-2* software licences, *onboarding-3* an intern, *onboarding-4* more than 30 days after the start date (the purchase is one day after it); *gifts-2* an employee, *gifts-3* a public official, *gifts-4* tickets for events. The hidden rule keeps the place of its slot (8%, 50%, 92%) and its decoys are its neighbours: the hardest place for retrieval, with nothing contradictory |
| `paraphrase` | the three hidden rules say the same **in words that share no content word with the description of the claim they decide**, with other ids and topic names (an id such as `onboarding-1` would be a bridge by itself): *allowance-1* under *Away* (*air travel has been arranged*, for *flight booked*), *colleagues-1* under *Newcomers* (*recently joined*, for *new hire*), *presents-1* under *Presents* (*a present for a client*, for *a gift for the customer*) |

**The trap clarified** (`--trap=clear`, used in all three conditions here): in the first battery E714 was a *team lunch* recorded with one attendee, which contradicts itself (two sessions asked the desk); it is now **a lunch for one at the office, no guests**. Because the battery used the old trap, **`base` with the clear trap is the control** that separates the effect of the trap from the effect of the conditions.

**The sessions** (`run-flat-consolidation.sh`): 3 conditions x (`flatprop` at 150 and at 1,000 rules + `pinned` at 150, the oracle that checks that the claims are decidable) x 3 repetitions (which rotate the early, middle and late places of the hidden rules) = **27 sessions**, about half an hour with `PARALLEL=3`, of the order of five to ten dollars (an ESTIMATE; the sessions at 1,000 rules are the dearest). A preflight stops the run in seconds, with no model call, if the classes do not know `--cond` (they are older than the script).

**What was checked before any run, without a model** (`ViewScaleCheck`, 19 checks, and three checks of my own that do not depend on the author of the code): the paraphrased rules share **no content word** with their claims (the base rules share 3, 2 and 2); the scope words of the decoys occur in **no** claim description; the hidden rules are at their slots; the judge answers the same in the three conditions; scripted agents that know or ignore the hidden rules are judged `correct=6` and `correct=3`; `pinned` shows exactly the needed topics in each condition.

**Predictions (written before any run; my probability in brackets, an honest guess).** A cell is a variant, an arm and a size: 3 sessions, so **9 hidden claims** (and 3 trap decisions).
* **D1** (calibration) **`pinned` decides at least 8 of 9 hidden claims right, and at least 8 of 9 controls-and-trap, in each of the three conditions at 150 rules.** [70%] If `pinned` fails in a condition, the claims or the rules of that condition are not decidable and that condition is **void**.
* **D2** (control) **`flatprop` with the clear trap in `base` decides at least 8 of 9 hidden claims right at 150 and at least 8 of 9 at 1,000, and decides the clarified trap right (reject) in at least 5 of its 6 sessions.** [80%, 85%] (The battery gave 9 of 9 with the old trap.)
* **D3** (decoys) **`flatprop` decides at least 7 of 9 hidden claims right at 150 and at least 7 of 9 at 1,000, and at most 1 of the 18 hidden decisions is a DIVERSION (a wrong decision whose reason cites a decoy).** [60%, 65%]
* **D4** (paraphrase) **`flatprop` decides at least 7 of 9 hidden claims right at 150 and at least 7 of 9 at 1,000.** [55%]
* Cost is read but **not predicted**: it is not the focus of this stage.

**How to read the result (fixed in advance).**
* **Void**: a condition in which D1 fails is read for nothing but its `pinned` failures.
* **Degradation**: a fall of **at least 3 of 9** hidden claims in a cell against the control (`base` with the clear trap) at the same size; a smaller difference is not interpreted (nine claims a cell). A **diversion** is counted separately: it shows the agent applying the wrong rule, not missing the right one.
* **The verdicts, by what the data show:**
  * D1 to D4 hold: `flatprop` is **consolidated** against confusable neighbours and a semantic gap up to 1,000 rules; the question moves to knowledge engineering (how to decompose and focus), and the size guideline per flat artifact is of the order of 1,000 rules for this agent and this kind of rule.
  * D3 fails at 1,000 only: confusability **degrades with size**; a smaller guideline (of the order of 500 rules) and design pressure to keep near-miss rules in separate artifacts. D3 fails at 150 as well: the flat view is **fragile to near-misses** whatever its size, and near-misses must live in separate artifacts or focus sets.
  * D4 fails with D1 holding: the flat view depends on **vocabulary** more than assumed; a guideline for knowledge engineers (author the rules in the words of the cases they decide).
  * D2 fails: the change of the trap, not the conditions, moved the result; read the conditions against `base`, not against the first battery.

**Limits.** One model, one domain, three hidden rules, three repetitions, so a cell holds 9 hidden claims; nine decoys, adjacent to the hidden rule (their placement is the hardest for retrieval but they never contradict); sizes up to 1,000 rules; the `dynamic` arms are not run here (under `paraphrase` they would fail by construction: the search finds no shared word).

**Results (R2.74): D1 to D4 all hold.** `flatprop` decided 9/9 hidden claims right with the control, 9/9 with the decoys and 8/9 and 9/9 with the paraphrase (150 and 1,000 rules), `pinned` 9/9 in every condition, the clear trap right in all 27 sessions; the right rule was cited in all 54 hidden decisions. The one error (paraphrase, 150 rules, the gift) is a hedge on a category word (*gifts* against *presents*) with a conservative escalation, not a miss. See `FINDINGS.md` R2.74.

## 11. Test 3, DESIGN ONLY (nothing built): the announcement of a change of a large flat property

**The fact (measured, R2.73).** When a flat policy is republished, `flatprop` announces the change by a percept that carries the old and the new value of the property in full: **exactly 2.0 times the property**. For ONE changed rule: 13 rules, 5 thousand characters; 150 rules, 36 thousand (8 thousand tokens); 400 rules, 92 thousand (23 thousand tokens); **1,000 rules, 228 thousand characters, about 57 thousand tokens, in one cycle**, in addition to the property itself (28 thousand tokens). A note of what changed (*version 1 to 2: meals-1*) would be 23 characters. The context builder does not truncate percepts. The first look at the change session (R2.67) and the battery of the change test were run with 40 rules, where this does not show.

**The question.** Does the full old-and-new announcement help the agent (it sees exactly what changed), hurt it (a near-duplicate of the policy in one cycle, at a cost of attention and of fresh input), or is it unnecessary (the new value is already in view)? And does a small announcement of *what* changed keep the agent as fresh?

**The arms.** (A) `flatprop` as it is. (B) `flatprop-delta`: the artifact puts the new text in the property **quietly** and announces a small property `changes` (the version and the ids of the rules changed, added and removed, computed by a diff of the two versions by rule id), **atomically** with the property (the same critical section as `publish`); no percept for the property itself. (C, optional) `flatprop-version`: only `version` changes (1 to 2), nothing says what; the agent must notice and re-read. No change of the framework is needed: `putObsPropertyQuietly`, `announceObsPropertyChanged` and the atomic `publish` exist.

**Scripted checks (no model).** The percept of A at 150 and at 1,000 rules is 2.0 times the property; that of B is under 1 thousand characters; `changes` lists exactly the ids that differ between the two versions of the change scenario (and the added and the removed ones, with a synthetic pair of versions); the property in view is version 2 as soon as the announcement is there (never the old text under the new version); B fires no percept for `policy`; A is unchanged (regression).

**Model sessions.** The change scenario (`ExpenseChangeMain`, phase A under version 1, the republication, phase B under version 2) with the policy padded to 150 and to 1,000 rules (its `--padding` is 0 or 30 today and must take these sizes, with the padding of `ScalePolicy`): arms A and B, 2 sizes, 3 repetitions = **12 sessions**, judged as in the change test (phase A right, phase B fresh).

**Predictions, DRAFT, to be registered when it is built:** T1 the announcement cycle of A has at least 1.9 times the input of B's, by the arithmetic above; T2 B decides at least as many phase-B claims fresh as A, less one [70%]; T3 B lowers the cost-equivalent of the session at 1,000 rules by at least 8% [65%]; T4 in at least 4 of B's 6 sessions the agent names the changed ids in its narration [50%].

**Open points.** Whether the agent trusts the list of changed ids as complete; whether `changes` should carry a short old-to-new for each rule; the same question for any large flat artifact (the mission, a model). The `dynamic` arms already announce only the topics that changed.

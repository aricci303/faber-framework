# The Faber Agent Architecture

### A Comprehensive Reference — Design Principles, Mechanisms, and Rationale

Alessandro & Claude
September 17, 2026 — updated September 29, 2026

> **Status note (8 November 2026).** This edition (September 2026) describes **the foundations** of Faber: the cycle as a sequence of tuples, the five blocks of the context, goals and intentions, pending triggers, artifacts and manuals, and the engineering discipline. **Those foundations still hold.** What it does **not** cover is what was built after it: the reflex and the clock, the reasoning steps and the reactivity cue, the candidates (declined and deferred tasks), the mission and the duties, the lifecycle of DevL (learning, assessment, operation), the core prompt v2 and the decision scenarios. **For the current state read `FABER-OVERVIEW.md`** (one page, every term linked to `CONCEPTS.md`), then `PROMPT-V2.md` for the system prompt. Where this document speaks of "the system prompt" or "the job", it describes the first core, which is kept pinned for comparison.

---

## How to read this document

This is a reference, not a narrative — it is written so that a fresh reader, with no memory of
how any of this was built, can understand what Faber is, why it is built the way it is, and what
state it is currently in. Every design choice recorded here was earned the same way: proposed,
implemented, and then verified empirically — usually by writing a small scripted mock that
exercises the exact mechanism in question and checking its output directly, sometimes by running
the real system against a live model and reading the resulting log line by line, occasionally by a
targeted concurrency stress test where a real run alone could not isolate a mechanism. Where a
choice exists specifically because an earlier, simpler version failed in a real run, that failure is
described alongside the fix, since the reasoning only fully makes sense with the failure in view —
this project's own history is part of its documentation.

This edition supersedes the September 17–22 version in place, not alongside it. Three
substantial extensions were added since that edition and are integrated directly into the parts
they belong to, rather than appended as an addendum: **multi-action cycles** (a cycle may now
commit to more than one genuinely independent action at once — Part I §3.4, Part II §8), **dynamic
manual and fact retention** (a discipline ensuring a durable fact survives the plan-text rewrites
that happen every time an intention is revised — Part II §7.1), and **artifacts as monitors** (every
artifact instance now serializes its own operation execution, matching real A&A/CArtAgO
semantics — Part IV §16.1). A fourth, smaller but genuine extension predates all three and is
folded in the same way: the achievement/maintenance refinement of the formal core's relation
type, and the three well-formedness conditions (WF6–WF8) that came with it.

Two continuing collaborators: an agent-oriented-programming researcher (designer, domain
authority, and the one who runs real scenarios against real models) and Claude (co-designer,
implementer, and the one who insists on verifying every claim rather than asserting it).

---

# Part I — Foundations

## 1. What Faber is

Faber — from *agens faber*, "agent as maker" — is a cognitive agent architecture combining an
LLM core with the A&A (Agents & Artifacts) model from agent-oriented programming,
specifically its CArtAgO implementation lineage (Ricci et al.). The name deliberately echoes the
idea that this agent's most characteristic behavior is building and exploiting its own tools —
creating a Notebook to hold beliefs it decided were worth keeping, focusing an Alarm to perceive
time, deciding for itself which artifacts its situation calls for, and — as of this edition — deciding
for itself which of several things it can safely do *at once* — rather than being handed a fixed
toolset or a fixed rhythm of one decision per turn.

Concretely: one LLM (Claude) plays the role of the agent's cognitive core. It is invoked once per
cycle with a fresh, stateless API call — there is no conversation history, no KV-cache carried
between calls, nothing remembered from one cycle to the next except what a harness (ordinary
Java code, not the model) explicitly re-assembles into that cycle's context. This single fact —
genuinely no persistent memory across cycles, only what the harness chooses to re-show — is the
foundational constraint behind nearly every non-obvious design choice in this document. A model
that appears to "forget" something is almost never actually forgetting; it is being shown a context
that does not contain it, and the fix is always to ask whether that content belongs in a
harness-guaranteed part of the context, not to hope the model tries harder to remember. This
edition's own dynamic-retention discipline (§7.1) is a direct, later instance of applying exactly this
diagnostic to a case that had escaped it until a real run forced the question.

The environment the agent acts in is modeled as a workspace of artifacts — the A&A/CArtAgO
unit of environment abstraction: observable, operable, situated resources the agent perceives and
acts on through a fixed, uniform protocol, described precisely in Part IV.

## 2. Theoretical grounding

Faber's design deliberately stays close to established vocabulary from agent-oriented programming
and the philosophy of practical reasoning, rather than inventing new terms where existing ones
already say what is meant precisely — partly for clarity, partly so the architecture has a citable,
peer-reviewed vocabulary behind it rather than an ad hoc one:

- **BDI (Belief-Desire-Intention) architectures**, and specifically Michael Bratman's theory
  of practical reasoning and planning: goals (desires adopted as ends) are conceptually distinct
  from intentions (goals paired with the plans devised to achieve them), and intentions are
  revisable without being silently abandoned. This distinction is load-bearing in Faber's
  goal/intention model (Part III) — not just descriptive vocabulary, but the actual test used
  to decide which of two fields a piece of content belongs in — and, since goal *kind* (§10.1)
  was added, extends to a second BDI distinction this architecture now also makes first-class:
  achievement goals with a terminal, satisfiable state, versus maintenance goals sustained
  indefinitely with no terminal state at all.
- **Rao & Georgeff's BDI formalization**, for the general shape of the belief/goal/intention
  split and the idea that beliefs need not be perfectly accurate, only actionable.
- **CArtAgO / A&A** (Ricci, Piunti, Viroli and colleagues): artifacts as first-class environment
  resources with observable properties and operations, usable and even creatable by agents at
  runtime — the direct model behind Part IV's artifact system, including the specific idea of a
  belief-mapped observable property (an artifact's own authoritative account of its current
  state, always current regardless of when an agent starts observing it), and — as of this
  edition — the specific idea that an artifact instance is itself a monitor: only one operation
  may execute against a given instance at a time, a guarantee this architecture now enforces
  mechanically rather than assumed (Part IV §16.1).
- **Kirsh & Maglio's distinction between pragmatic and epistemic action** — actions taken
  to change the world versus actions taken to change what is easier to know or reason about —
  the direct motivation for the Notebook artifact (Part IV §15): writing a note is an epistemic
  action, not a pragmatic one, and deserves its own tool for exactly that reason.
- **Newell's rationality principle** and the general vocabulary of cognitive architectures, for
  naming the top-level formal tuple's components (§3) in terms with an existing home in the
  literature rather than inventing bespoke ones.

## 3. The formal core: a cycle as a sequence of tuples

Every action a cycle commits to is checked, after the fact, against a small formal object:

$$
\langle W, G, A, J \rangle
$$

- **W** — the percepts genuinely available this cycle (what was actually perceived, not what the
  agent claims to have perceived).
- **G** — the goal id the action is justified in terms of, or ⊥ (bottom) if the action cites no goal
  at all.
- **A** — the kind of action taken: `INVOKE`, `WAIT`, `FOCUS`, `STOP_OBSERVING`.
- **J** — the relation by which A is justified given W and G, represented as a pair (relation type
  $r$, $W'$ — the subset of $W$ actually cited).

### 3.1 The relation type: ACHIEVEMENT, MAINTENANCE, REACTIVE

The original design used a single, undifferentiated `MEANS_END` value for "this action serves goal
G, given what was perceived," alongside `REACTIVE` for a bare response with no specific goal
behind it. This was refined once every action reliably cited *some* goal (§10.1's deepest-node
citation discipline) and `MEANS_END` stopped discriminating between cases: it applied to
essentially every action, correctly, and had nothing left to say. It is now split into `ACHIEVEMENT`
(the action advances a goal's own plan toward a terminal, satisfiable state) and `MAINTENANCE`
(the action sustains a goal that is a standing condition with no terminal state at all) — the same
achievement/maintenance distinction BDI and agent-oriented programming already use for goal
*kinds* generally, now read through directly to $J$: an action citing an ACHIEVEMENT-kind goal
is itself Relation.ACHIEVEMENT; a MAINTENANCE-kind goal, the same way (§10.1).

`REACTIVE` remains a real enum value the type system can represent, but is no longer a
tolerated possibility (WF8, below): every agent is seeded with a goal before its first cycle even
runs, so there is no genuinely reactive moment left for it to legitimately describe. Its occurrence is
now always a missed citation, confirmed directly on a real run: a recurring trigger fired exactly as
registered, the model sent precisely the right response, and still cited nothing — as though the
action had no goal behind it, when its own watch's standing goal was what was genuinely being
fulfilled.

This is a closed enumeration (`Relation`), extended by widening it rather than by adding
unconstrained new slots — three further values (`CONSTRAINT_DRIVEN`, `TRUST_BASED` /
`DELEGATED`, `PREFERENCE_DRIVEN`) exist so a `StageProfile` has something concrete to gate,
corresponding to three not-yet-built extension layers (Normative, Social, Quantitative
respectively); citing one without its stage active is itself a detectable violation, not a silently
accepted value. Only the Core stage — `ACHIEVEMENT`, `MAINTENANCE`, `REACTIVE` — is currently
active.

### 3.2 Well-formedness (WF1–WF8) — mechanically checkable, independent of content quality

Each condition's real status, checked directly rather than assumed from its specification:

- **WF1 (groundedness)** and **WF4 (citation validity)** — check that cited beliefs trace to
  genuinely available sources. As currently wired, both are structurally guaranteed to hold
  and cannot fail — not a bug, but a direct consequence of the extractor's own deliberately
  non-generative design: $W$, $W'$, and the grounded source set are all built mechanically
  from the same percepts list, with zero influence from anything the model outputs. Real
  safeguards against a future, less conservative extractor — not currently-active checks
  against this one.
- **WF2 (goal validity)** — genuinely active: an action citing a goal id no `intention_changes`
  entry has ever registered is caught, confirmed directly.
- **WF3 (action closure)** — trivially satisfied by the Java type system; kept as an explicit,
  honestly-documented check anyway, since a weaker action format would need it checked for
  real.
- **WF5 (goal hierarchy validity)** — genuinely active: every declared `parent_goal_id`
  must itself be a registered goal, and the parent chain must never cycle back on itself. Both
  halves confirmed directly against real violations.
- **WF6 (goal-kind/status consistency)** — genuinely active, added alongside the
  achievement/maintenance refinement above: a MAINTENANCE-kind goal — a standing
  condition with no terminal state, by definition — must never reach `GoalStatus.ACHIEVED`.
  `ONGOING` and `DROPPED` both remain legitimate (a standing watch can always be explicitly
  called off); only `ACHIEVED` is a genuine contradiction for a kind with no terminal state to
  reach.
- **WF7 (kind classification currency)** — genuinely active, added alongside
  `GoalKind.TO_BE_DECIDED`: the goal actually cited as $G$ this cycle must have a genuinely
  declared kind, not be riding the extractor's own `ACHIEVEMENT` fallback for a goal nobody
  has classified yet. An earlier version defaulted an unclassified goal's kind to `ACHIEVEMENT`
  outright, reasoned as the "safer wrong guess"; the problem that reasoning missed was
  representational rather than consequential — `ACHIEVEMENT`-by-default is indistinguishable,
  to anyone reading `ONGOING INTENTIONS` including the model itself, from `ACHIEVEMENT`
  genuinely decided. `TO_BE_DECIDED` makes "nobody has classified this yet" an honestly-absent
  value instead of a plausible-looking stand-in for one; $J$ still needs a concrete relation the
  cycle such a goal is actually cited (the fallback itself is unavoidable — some value must be
  computed), but WF7 now catches and surfaces exactly that moment rather than letting it
  pass silently.
- **WF8 (goal presence)** — genuinely active: an action citing no goal at all (G=⊥, J=REACTIVE)
  is never a genuine category of action, given every agent is seeded with a standing goal from
  before its very first cycle. Confirmed on the same real run cited in §3.1.

### 3.3 Coherence (C1–C4) — deliberately allowed to need simplifying assumptions, unlike WF

- **C1 (goal-directed coherence)**, covering both ACHIEVEMENT and MAINTENANCE relations
  — genuinely active, confirmed both ways: an action wholly unrelated to its cited goal correctly
  fails, but a demonstrably wrong action — invoking an entirely different operation than the
  goal calls for — was confirmed to pass C1 anyway, purely because a shared parameter (a city
  name) happened to overlap with the goal's own text. The crude keyword-overlap heuristic
  checks whether any word co-occurs, never whether the word that co-occurs is the operative
  one — a known, now concretely demonstrated blind spot, not a hidden one. An empty citation
  set ($W'$ empty — nothing cited at all, as on a genuinely idle cycle with zero new percepts) is
  a qualitatively different situation from something cited and failing to overlap, and C1 treats
  it that way, vacuously passing rather than failing by construction — this mattered once, and
  only once, another fix changed what could reach this code path at all (an idle WAIT correctly
  citing the standing goal, rather than defaulting to REACTIVE, surfaced a second, previously
  dormant bug the moment the first fix started working).
- **C2 (non-vacuous citation)** — not checked online at all, by explicit design: defined as an
  offline perturb-and-replay audit procedure in the Core semantics note, deliberately left out
  of the online check as expensive and audit-only. Confirmed directly that no such offline
  procedure exists anywhere in the codebase either — a disclosed gap, not a hidden one, and
  every scenario log's own footer says so.
- **C3 (consistency — a satisfied goal isn't re-targeted)** — was found, via direct code
  reading rather than a scenario run, permanently disabled: its one call site passed a
  hardcoded `false` for whether the goal was already satisfied, meaning the check could never
  fire regardless of what the model did. Fixed to capture the goal's real pre-cycle status before
  the same cycle's own `intention_changes` can overwrite it — the identical ordering discipline
  TriggerFidelity's own fix needed (§12). A second, later refinement: `STOP_OBSERVING` is now
  exempted from this check specifically. Unlike every other action kind, `STOP_OBSERVING`
  can never represent *continuing* to pursue a goal — it is structurally the act of ceasing to,
  never continuing. Citing an already-resolved goal on a `STOP_OBSERVING` is not "a called-off
  watch kept anyway"; it is the literal calling-off, completed — confirmed as the single most
  common legitimate reason to cite a resolved goal at all, across four separate real cycles, every
  one a genuine cleanup, none a goal kept alive past its own closure. The exemption is scoped
  to this one action kind only; an `INVOKE`, `FOCUS`, or `WAIT` citing an already-resolved goal
  remains exactly the inconsistency this check exists to catch, confirmed directly still failing
  for `INVOKE`.
- **C4 (delta discipline — the tuple must genuinely change unless the action is
  WAIT)** — genuinely active. With multi-action cycles (§3.4), this check needed a further
  refinement of its own, described there rather than duplicated here.

A **predictive sufficiency protocol** runs at the end of a scenario, as a research instrument
rather than an online check: given the recorded trace of tuples, can a trivial predictor guess the
next action from $\langle W, G \rangle$ alone, and how often is it right? This measures whether the
tuple actually captures enough of what's driving the agent's behavior to be a sufficient formal
summary of it — a diagnostic about the formalism's adequacy, not a check on any particular cycle.

### 3.4 Multi-action cycles: extending the tuple sequence, and the two bugs this exposed

Every check above concerns one tuple. Nothing in the original design prevented a cycle from
producing more than one — the one-action-per-cycle assumption reflected a deliberateness
constraint on the agent's own deliberation, not an environmental one: `INVOKE` was always
non-blocking, and `operation_started`/`operation_completed` were always separate percepts,
arriving whenever they arrived, regardless of how many actions preceded them. The restriction
was lifted directly: a cycle's raw output now parses to a JSON array, `<actions>`, of one or more
entries (a single-entry array remains the ordinary, default case). The extraction function is
correspondingly extended from mapping one cycle to one tuple, to mapping one cycle to a
**sequence** of tuples, one per action in the batch:

$$
\alpha(\text{cycle}) = \langle t_1, t_2, \ldots, t_n \rangle, \quad t_i = \langle W, G_i, A_i, J_i \rangle
$$

All $t_i$ share the same $W$ — the cycle's perceived context is a single fact, common to
whichever action is being evaluated. $G_i$, $A_i$, and $J_i$ — including, within $J_i$, each action's
own $W'$ — are each computed independently per action, exactly as a lone action's tuple always
was. **WF1–WF8 and C1–C4 are unchanged and unaware anything is batched**: each runs once
per $t_i$, the identical call it always made against a single tuple, now issued once per element of
the sequence rather than once per cycle. This was the actual design goal — extending the
extractor's output arity rather than renegotiating what any individual tuple means or how it is
checked.

Two structural invariants are enforced directly against the raw `<actions>` array, at parse time,
the same way malformed JSON already was (feeding the existing retry-with-feedback loop, not a
new failure path): `WAIT` can never appear in a batch alongside anything else (a decision to do
nothing this cycle cannot coexist with also committing to something else), and `FOCUS`/
`STOP_OBSERVING` may never both target the same artifact within one batch (the second could
only ever contradict or duplicate the first).

The model is given a specific, deliberately non-superficial test for when batching is safe:
*does one action need another's output, or does one change a condition another assumes still
holds?* — never "same goal" or "arrived together," both surface properties that neither guarantee
nor rule out safety. Two worked cases anchor this directly in the prompt: creating an artifact and
invoking an operation on it in the same batch (disqualifying — the artifact does not exist yet at
dispatch time) against setting an unrelated reminder and separately noting an unrelated fact
(qualifying — genuinely independent). Across every validated scenario run, the model correctly
generalized this test to cases well outside either literal example, including a data-value
dependency distinct from the prompt's own existence-dependency example (a hotel booking's
check-out needing to track a flight's *actual* confirmed date, not the originally-requested one, under
a real rebooking sequence) and, in one run, a genuine logical contradiction between two
independently correct rebooking decisions, recognized and escalated to the user rather than silently
resolved.

Extending $\alpha$'s arity exposed two latent assumptions in the existing checks that had never
been exercised before, both found via real scenario runs, both fixed at the general mechanism
rather than patched per instance:

- **$W'$ relevance, narrowed for batches of more than one.** The single-action heuristic —
  a percept is relevant to $W'$ if it matches the action's own target, *or* if it carries any
  correlation id at all — was sound when there was only one action to attribute a
  correlation-bearing percept to. With more than one action sharing a cycle, the same
  catch-all pulled an unrelated percept into *every* action's $W'$, erasing the one thing that
  should have distinguished two same-goal, same-kind actions taken together — confirmed on
  a real run, where this produced a false C4 violation between two genuinely different,
  correctly-batched actions. Fixed by scoping the catch-all to the single-action case only,
  falling back to pure target-matching once a batch has more than one action, leaving the
  proven single-action behavior unchanged.
- **C4's reference point, for a batch rather than a cycle.** C4 exists to catch genuine
  stalling: repeating an action across *different* cycles with nothing new having arrived. An
  early version of the multi-tuple check advanced the "previous tuple" reference after each
  tuple *within* a batch, meaning sibling actions in the same batch — which legitimately share
  $W$, and may legitimately share $G$, $A$, and $r$ too — were compared against each other and
  flagged as a false violation. Fixed by holding the reference point fixed at the last tuple of the
  *previous cycle* for every tuple in the current batch, advancing it only once, after the whole
  batch — so C4 never compares a tuple against a sibling, only against a genuinely separate
  cycle's last action, the concept it was always meant to capture.

Both fixes were confirmed against the exact real-log conditions that exposed them, not only
synthetic tests, once a second live run independently recreated each condition.

---

# Part II — The Cognitive Cycle

## 4. One stateless call per cycle

Each cycle follows a strict sense-plan-act loop: the harness senses new percepts (draining an
event queue — blocking with a real timeout if the previous cycle ended in WAIT, non-blocking
otherwise), assembles a complete context string, sends it as the sole user message alongside the
(large, mostly static) system prompt, receives one model response, parses it, acts on it (now
potentially several actions in sequence — §8), and checks it (now potentially several tuples —
§3.4). Nothing about this call is stateful — the model genuinely cannot recall anything from a
previous cycle except by re-reading it in the freshly-assembled context. Prompt caching
(Anthropic's own mechanism, correctly wired to the system prompt's own content block — see Part
V for the bug this took two attempts to fix) makes repeated calls with an unchanged system
prompt cheap, but this is a cost optimization, not a source of memory: it changes what the
provider has to reprocess, not what the model can recall unprompted.

## 5. Narrative continuity and functional unity

The context blocks introduced in §6 split into two tiers with a specific priority relationship
between them, first proposed explicitly in the very first working session on this architecture — the
conversation that originally worked out the LLM's own autoregressive attention as a kind of
momentary "mental workspace" (drawing on Global Workspace Theory, and referred to in that
original discussion as J-space) and asked what an agent architecture built on top of it should
actually try to preserve across cycles.

The narrative tier — STATE OF MIND — is meant to be primary, not incidental. At the end of
each cycle, the model does not just commit an action; it authors, in its own voice, a first-person
account of what it is doing and why — "I'm restructuring the report per the user's last request; I've
asked the file tool to reformat section 3 and am waiting on that before I check consistency with
section 2." This is deliberately not a third-person log entry the model reads about itself — it is
meant to be its own prior thought, resumed. The mechanical tier — MECHANICAL LOG,
WORKSPACE, PENDING INTENTIONS, NEW PERCEPTS — sits underneath: correlation ids, timestamps,
structured facts, guaranteeing correctness (the agent will not lose track of which operation resolved
to what) but giving the model nothing, on its own, to recognize as its own thought continuing. The
original discussion put this precisely: persistence without narrative continuity gives correctness,
not a self. This is also why so much of this project's engineering effort went into making the
mechanical tier reliable (Part V's entire bug catalog is, in a sense, about earning the right to treat it
as trustworthy background) without ever treating the narrative tier's own coherence as a mere
by-product of that reliability.

The relevant theoretical grounding is Searle's account of the unity of consciousness, which
distinguishes synchronic unity — binding many contents into one experience at a single moment
— from diachronic unity — continuity of a self across time. The architecture does something
functionally analogous to both: the context assembled within a single cycle gives something like
synchronic unity (many percepts and pending commitments bound into one coherent workspace
the model reasons over as a whole, now potentially resolved into several coordinated actions rather
than one — a stronger instance of synchronic binding than existed before multi-action cycles); the
self-narrated STATE OF MIND, re-read and re-inhabited each cycle, gives something like
diachronic unity across cycles — not via any persistent underlying state (there is none — §4), but
via the model, each time, re-reading and continuing an account it wrote about itself. This is closer
to what Ricoeur or Dennett would call narrative identity than to literal phenomenal continuity, and
the distinction is worth naming explicitly rather than blurring.

An honest complication, stated plainly rather than smoothed over: Searle is not a natural ally
for this move. He is the author of the Chinese Room argument, aimed precisely at architectures like
this one — the claim that manipulating symbols according to rules (which is, mechanically, exactly
what an autoregressive token loop does) produces syntax without semantics, however sophisticated
the functional organization looks from outside. Global Workspace Theory itself — the theory this
project's own "J-space" framing draws on — is explicitly functionalist, and Searle's biological
naturalism was constructed largely in opposition to functionalism's central claim: that the right
causal-functional organization is sufficient for consciousness regardless of substrate. Invoking
Searle's own concept of unity to motivate a functionalist architecture is therefore a genuine tension,
not a clean fit — a strict Searlean reading would say this architecture has built an excellent
simulation of narrative selfhood, while the further question — is there anything it is like to be this
system — remains exactly as open as before, unmoved by how well the architecture mimics the
functional signature.

Given that, the design goal actually adopted here — and the one worth stating as the honest
target rather than the stronger, unresolved one — is not to manufacture Searlean unity (nobody
knows how to do that, or whether it is even the kind of thing engineering token flow could
produce), but to design an architecture that captures the functional benefits of unity: coherence,
robustness of intention across interruptions, resistance to the kind of fragmentation that would
make a long-running agent behave like a sequence of unrelated strangers taking turns — while
remaining explicit that the metaphysical question underneath is untouched either way. This is a
narrower, more defensible goal than the stronger one, and it is fully compatible with everything
else in this document: the self-narrated STATE OF MIND's job is not to be consciousness, it is to
be the one channel in this architecture that lets whatever emergent capabilities the underlying
model has act on a continuous object, rather than starting cold every cycle.

One concrete, practical consequence follows directly from taking this seriously: STATE OF MIND
should not be an afterthought item produced by rote at the end of a cycle — it deserves the same
status as the action itself, something the model is invited to produce with genuine reflective effort,
because it is the load-bearing structure the whole claim of a coherent mental flow rests on. If it
degrades into perfunctory boilerplate, the functional unity degrades with it — which is precisely
why this document's own account of STATE OF MIND (§6) treats its delta-only economy as a
discipline meant to protect its salience (say only what newly matters, so that what is said carries
real weight), not as a mere token-cost optimization that happens to look similar on the surface.

## 6. Context assembly — five blocks, every cycle

- **[MECHANICAL LOG]** — harness-authored, correlation-id bookkeeping for in-flight
  operations (`pending_ops`, each with a target and an invocation timestamp). Exists so the
  agent can distinguish "I invoked this and I'm still waiting" from "I never invoked this."
- **[WORKSPACE]** — every artifact currently available, every artifact currently observed
  with its current belief-mapped properties (§14), and, per §13's own three-tier discipline, a
  one-line function blurb for every non-standard type (whether instantiated or only creatable)
  — never the standard quartet's own manuals, which are baked once into the system prompt
  instead, and never a non-standard type's *full* manual, which is fetched on demand rather
  than shown here at all.
- **[PENDING INTENTIONS]** — every intention currently held (Part III), rendered in full
  from the harness's own GoalLedger, never subject to any delta-compression.
- **[STATE OF MIND]** — the agent's own free narrative, and the only delta-only part of the
  context: the model is asked to state only what changed or newly matters this cycle, not to
  repeat standing context that other blocks already guarantee. This economy is precisely why
  nothing that must survive many cycles can be entrusted to this block alone — a model
  correctly following "say only what's new" will, just as correctly, stop repeating something
  after a few cycles, and if that something lived only here, it is gone. §7.1 documents a real
  instance of exactly this failure mode found in a place not originally anticipated: not
  STATE OF MIND itself, but the *plan* field of an intention, which is subject to the same
  underlying pressure for a related but distinct reason.
- **[NEW PERCEPTS]** — whatever entered the event queue since the last cycle, each one
  exactly one of six fixed types: `artifact_obs_prop_updated`, `artifact_signal`,
  `operation_started`, `operation_completed`, `operation_failed`, `focus_changed`.
  Operation-lifecycle percepts (started/completed/failed) carry only a correlation id — no
  artifact id, no signal or property name of their own (confirmed directly against the Percept
  class's own factory methods) — a fact that mattered a great deal later (Part III §11).

## 7. The persistence principle

The single idea that ties together most of this project's real, hard-won fixes: **whatever must
survive an unpredictable number of cycles cannot live in the agent's own narrative
memory, because there is no such memory** — it needs a harness-guaranteed home instead.
Four such homes currently exist, each earning its place by fixing a specific, real failure observed in
an actual run rather than by speculative design:

- **Commitments** — what the agent is pursuing and how — live in GoalLedger and
  IntentionLedger (Part III).
- **World facts an artifact itself owns** live in belief-mapped observable properties (§14)
  — recovered instantly by WORKSPACE even if the agent starts observing late or missed the
  signal that changed them.
- **The agent's own beliefs and conclusions** — genuinely its own, freely revisable, not
  derived from any single artifact's ground truth — live in the Notebook artifact (§15).
- **Static reference material** — an artifact type's own manual, what its operations mean
  and what parameters they take — was originally shown in full for every present type,
  unconditionally, every cycle, once an earlier caching version (assuming the model would
  remember a manual shown once) produced a real, reproducible instance of exactly the failure
  this whole principle warns against. That fix genuinely solved the persistence problem —
  nothing about a manual was ever lost again — but at a real, separate cost: repeating every
  present type's full content every cycle grows expensive as a scenario accumulates more
  task-specific artifact types. The current design keeps the persistence guarantee while
  addressing that cost, via a tiered split (§13): the four standard artifacts' manuals are baked
  once into the (cached) system prompt, since they are identical across every scenario; every
  other type gets a cheap, one-line function blurb every cycle, with its full manual fetched on
  demand via `get_manual`, exactly when a goal needs it, rather than repeated automatically.

### 7.1 A fifth pressure point: durable facts within a revisable field

A goal's `plan` field is deliberately rewritten at each revision to describe where things
currently stand — this is by design, and distinct from the write-once bug already documented
(§10.1): both fields have long been genuinely revisable. The gap found later, and distinct in kind
from that earlier one, is this: a **durable** fact — most commonly an operation's real signature,
learned once via `get_manual` and true for the rest of the session — is not itself a step in the plan
and has no natural place to persist once the plan's own narrative moves past the step that
produced it. Two independent runs of the same scenario showed the identical failure: a manual
fetched and correctly used in one cycle, its signature explicitly confirmed at the time, was gone
from the plan text several revisions later — at which point the model stated, incorrectly but
sincerely, that it did not have the manual, and re-fetched it.

An earlier, related line of investigation — whether the model would spontaneously persist such
facts to the Notebook artifact instead — was run to conclusion across eight separate scenarios
and closed as genuinely stochastic, not reliably reproducible from any tested condition. The fix
adopted here does not depend on that mechanism at all. It is prompt guidance operating directly on
the field observed dropping the fact: when revising `plan`, restate a durable fact explicitly if it will
matter again, even once the step that produced it is done and the narrative has moved on to what
happens next. This is a more constrained, mechanical ask than "decide to persist something" — it
reuses a lever (plan-text discipline) the prompt already had substantial, working precedent for, via
the downstream-consistency instruction documented in Part V.

Confirmed, twice, at the exact prior failure point: both scenarios that originally exposed the gap
were rerun after the fix, with the artifact behavior otherwise identical, isolating the prompt change
as the only variable. In both reruns, the manual's signature survived verbatim through every
subsequent plan revision — including, in the harder of the two, through a genuine failure-and-rebook
branch — and the exact cycle that previously produced a redundant `get_manual` call instead went
straight to the real operation, saving one full cycle in both cases. A further, unplanned
confirmation arose in a later, unrelated run of the scenario that had originally motivated the
eight-scenario Notebook investigation: this time, the model *did* spontaneously persist the manual to
the Notebook, using language closely echoing the new guidance's own phrasing — suggestive of a
secondary effect of the same fix, not conclusive on one instance, and a specific thing to watch for in
future runs rather than something to treat as settled.

## 8. Output structure

Every cycle's model response is three required top-level blocks, parsed via anchored regular
expressions (each opening tag must start its own line — Part V §18 explains why this anchoring,
not just a first-match search, turned out to matter):

```
<state_of_mind>
[delta-only narrative]
</state_of_mind>

<intention_changes>
[a JSON array — every intention newly adopted or revised this
cycle; [] if none; see Part III]
</intention_changes>

<actions>
[a JSON array — one or more entries, each: kind, parameters, and a
bare goal_id reference; a single-entry array is the ordinary case,
more than one only when every entry is genuinely independent of
every other (§3.4)]
</actions>
```

The third block was originally `<action>`, a single JSON object. It is now `<actions>`, a JSON
array of one or more such objects, per §3.4's extension — the only change to this section since the
prior edition; `<state_of_mind>` and `<intention_changes>` are unchanged in every respect.

If any block is missing, or a block's content fails to parse as valid JSON, or the `<actions>`
array violates one of §3.4's two structural invariants, the harness retries the LLM call itself (not the
whole cycle — the same percepts are reused, since a parse failure must not cost the agent the very
percepts that triggered it) up to three attempts, appending the specific parse error to the retry's
context so the model has a genuine chance to self-correct. Only after exhausting retries does the
harness fail loudly. Token costs across all attempts are summed honestly into the cycle's reported
total, since a failed attempt still cost real tokens.

One real failure mode observed post-extension, characterized but not fully resolved: a batch
entry occasionally places `goal_id` as a bare sibling element of the array rather than as a field
inside its own action object — `[{...action...}, "goal_id": "..."]` rather than the correct
`[{...action..., "goal_id": "..."}]`. A negative example illustrating exactly this malformed
shape, alongside the correct one, was added directly to the wire-protocol documentation. Traced
across three observed instances, all shared one feature — nested, nontrivially escaped quotation
marks within the same action's own text parameter (most often relaying a quoted message back to
the user) — but a dedicated stress scenario built specifically to test this (§Part VI, auxiliary
scenarios) showed the condition necessary but not sufficient: nested quotes were present every time
the malformation occurred, but did not reliably trigger it across otherwise-identical trials.
Recovery via the existing retry mechanism was clean in every observed instance, at a real but
modest token cost (roughly double the ordinary per-cycle cost for the one retried cycle); given the
low frequency and low cost of recovery, this is tracked as an open item (Closing) rather than
pursued to a further fix.

---

# Part III — Goals and Intentions

## 9. The goal/intention distinction

Faber's most heavily-iterated design decision: a **goal** is the state of affairs being pursued —
genuinely owned by whoever assigned it (a user, another agent in a future multi-agent extension,
or the agent itself when decomposing a complex goal into subgoals) — and an **intention** pairs a
goal with the plan devised to achieve it. The goal is the WHAT; the intention is the HOW.

This is not a cosmetic naming choice; it is an operational test applied to every piece of content
the agent writes: **whose understanding is doing the work, not what kind of detail it is or
which cycle it arrives in.** Content reflecting the requester's own understanding resolving or
changing — what they said at the start, a later reply, another agent delegating a goal to the agent
— belongs to the goal, even when it only arrives once an earlier ambiguity is resolved, and even
when it is concrete, like a specific date. Content reflecting the agent's own understanding
improving — a better grasp of how to pursue a goal that has not itself changed — belongs to the
plan instead, however well-justified that improved grasp is. This test was refined several times
against real logs before landing here:

- An earlier, simpler version ("content the user explicitly wrote down belongs to the goal")
  wrongly flagged a case where the user's own message happened to include a contingency
  instruction verbatim as if it were agent invention.
- A still-earlier version treated a reasonable inference as automatically goal-level content
  because it was "a claim about what's being pursued."
- The test's current, more general phrasing — *whose understanding*, not *who specified it* —
  was itself a later refinement, prompted by a real gap: a requester's chosen value went
  correctly unrecorded in the goal when it arrived as an answer to a question the agent's own
  plan had already anticipated asking, rather than as an unprompted statement. The underlying
  rule was already correct; its one worked example illustrated only the spontaneous case, and
  the model did not reliably generalize to the anticipated-question case by analogy alone —
  anticipating that a question might get asked, and planning what to do once it is answered,
  does not change who owns the answer itself.
- A related, narrower finding about how a revision should read, not only whether one should
  happen: a real run correctly triggered a goal revision but left the superseded detail as the
  sentence's own main clause, appending the correction afterward rather than rewriting the
  sentence to lead with what is now true — a reader scanning only the opening would still come
  away with the wrong, superseded fact. Confirmed, once fixed, to generalize cleanly to a
  second domain sharing no vocabulary with the one the fix was drawn from, built specifically
  to test whether it would (§Part VI, Scenario 12).

## 10. GoalLedger, IntentionLedger, and the goal hierarchy

The goal/intention split above is not only a wire-protocol distinction; it is a code-level one too.
GoalLedger holds only the WHAT — a goal id, its `goal_description`, an optional
`parent_goal_id`, and, as of this edition, its **kind** (below). IntentionLedger holds only the
HOW — an Intention object per goal id, bundling `plan`, `GoalStatus`, and any pending trigger.
Neither ledger holds a reference to the other; keeping a goal and its intention in step is the caller's
responsibility (the tuple extractor, updating both from the same `intention_changes` entry), not
something either ledger enforces on the other's behalf.

- **`goal_description` and `plan`** — independently optional, independently revisable
  strings. Neither is write-once: resupplying either updates the stored value; omitting it leaves
  the existing value untouched. This was a real fix, not a design default — an earlier write-once
  version caused a documented failure where a flight was rescheduled, the hotel booking was
  correctly adjusted to match, and then reverted a cycle later because the goal's own stored
  text still described the original, now-stale plan and there was no way to bring it up to date.
- **`GoalStatus`** — an explicit three-value enum (`ONGOING`, `ACHIEVED`, `DROPPED`), always
  defined the instant a goal is registered, replacing an earlier design where "ongoing" was only
  ever an implicit fact inferred from a goal id's absence from a separate resolutions map. The
  wire format stays asymmetric on purpose: the model only ever writes `"achieved"` or
  `"dropped"` when explicitly closing a goal out; there is no well-formed way to say "still
  ongoing" each cycle, and requiring one would trade real, recurring output cost for
  information PENDING INTENTIONS already reliably shows.
- Resolution is always explicit and agent-initiated, never inferred from behavior. A goal
  correctly resolved and dropped from PENDING INTENTIONS is, on real evidence, occasionally
  still misread by the model in a later cycle as never having been registered at all rather than as
  already resolved — a real, observed, low-priority pattern, harmless in effect and
  self-correcting within a cycle or two on every run seen so far, parked rather than chased
  further.

### 10.1 Goal kind: achievement versus maintenance

Every goal now carries an explicit **kind**, set once at first registration and never revised
afterward — like `parent_goal_id`, and for the same reason: this is a classification of what kind of
thing is being pursued, not a claim that can legitimately change without the goal itself having
become a different goal. An achievement goal does not turn into a maintenance goal because
circumstances changed; if that distinction ever seems to be shifting, it is a new goal, not a
reclassification of the old one.

Three values exist: `ACHIEVEMENT` (a terminal, satisfiable state — booking a flight, answering a
question), `MAINTENANCE` (a standing condition sustained indefinitely, with no terminal state at
all — a recurring watch, a standing user preference to apply to every future booking), and
`TO_BE_DECIDED` — the honest default for a goal nobody has classified yet, replacing an earlier
version that silently defaulted to `ACHIEVEMENT` as the "safer wrong guess" (§3.1 explains why
that reasoning missed the actual problem). `TO_BE_DECIDED` is never a value the model itself
sends; it is the ledger's own internal default for an unclassified goal, and WF7 (§3.2) catches the
moment such a goal is actually cited while still unclassified.

This is read through directly to $J$ (§3.1): the relation type is not a separate judgment call each
cycle, it is a direct function of which kind of goal is cited. Confirmed across a wide range of real
scenarios that the model correctly classifies durative, no-terminal-state requests ("always request
an aisle seat," "flag every message from Marco, indefinitely," "keep this alarm cycle going until I
say stop") as `MAINTENANCE`, and one-off requests with a clear completion condition as
`ACHIEVEMENT` — including running both kinds concurrently, over many cycles, without
cross-contamination, and correctly applying WF6's own constraint (a `MAINTENANCE` goal never
reaching `ACHIEVED`) throughout.

### 10.2 Goal hierarchy

A goal may optionally declare `parent_goal_id` — the goal it exists in service of — set once, at
first registration, and never revised afterward; unlike a description, there is no legitimate case for
"the assigner changed which larger goal this serves." This exists to make a specific philosophical
position practically usable: that under a strict, uniform goal-oriented reading, every action an
autonomous agent takes — including a seemingly bare reaction — is ultimately traceable to some
committed goal, even an implicit, standing one, echoing the encapsulation move in Ricci's own
prior work extending AgentSpeak(L) with encapsulated reactivity. Taken naively, though, this risks
the opposite failure: if every action traces to the same generic standing goal, the citation becomes
a rubber stamp, adding a reference without adding anything a reader could not already tell for
themselves. The resolution settled on, after several rounds of dialectic refinement: cite the
deepest node in the hierarchy genuinely being served this cycle — a specific task-level goal when
one applies, the standing goal itself only when nothing more specific does.

Concretely: one goal, `serve-user`, is registered directly by the harness at initialization — not
through the model's own `intention_changes`, since it must exist before any model output has
happened at all — with both a GoalLedger entry and a matching IntentionLedger one; omitting the
latter was a real, caught bug, since PENDING INTENTIONS renders from the intention side, and a
goal registered without a corresponding intention is invisible to it regardless of how real its
registration is underneath. Every other goal can cite `serve-user`, or an intermediate goal, as its
parent. WF5 (§3.2) checks that every declared parent is itself registered, and that the parent chain
never cycles back on itself.

This remains a first, deliberately minimal step toward a real goal hierarchy, not a claim of having
built one: a goal may name a single parent, but there is no OR-branching between alternative plans
for the same goal, nor AND-branching within a plan's own subgoal sequence — the actual
machinery of a Goal-Plan Tree in the sense the intention-progression literature uses the term
(Logan, Thangarajah, Yorke-Smith and colleagues). Whether that fuller structure is needed, and
what it would cost the current flatness to acquire, remains open (Closing).

## 11. Pending triggers — structural, not textual, matching

A pending trigger commits now to a specific response once some future condition is met. Early
versions matched a trigger's free-text condition against incoming percepts by keyword heuristics —
both of which produced real false positives in real runs. The current design abandons text
heuristics entirely in favor of structural fields, each checked directly against the real Percept
object's own fields:

- `signal_artifact_id`, `signal_name` — required; a trigger with neither can never be
  mechanically confirmed as satisfied.
- `signal_name_alternatives` — other acceptable signal names, for triggers genuinely
  watching for either of two outcomes (most commonly an operation resolving one way or the
  other).
- `operation_name` — disambiguates which operation on a multi-operation artifact a
  trigger actually means. Needed because operation lifecycle percepts carry no artifact id or
  signal name of their own at all — resolved instead via MechanicalLog, which does track
  which artifact and operation a given correlation id belongs to. Without it, a trigger
  registered for "the book_flight call resolves" was once observed to fire falsely when an
  unrelated `list_available_dates` call on the same artifact happened to complete first.
- `signal_value_contains` — an explicit, narrowly-scoped value filter (e.g. a sender's
  name) for triggers that need more than "this signal happened."
- `recurring` — distinguishes a maintenance-style standing watch from an achievement-style
  one-shot trigger, mapping directly onto the goal-kind split above.
- Like `goal_description` and `plan`, a trigger is not write-once: resupplying the whole spec
  revises it. `resolveGoal` additionally clears any lingering trigger when a goal is closed out
  via status.

## 12. TriggerFidelity — an audit, not a gate

Every cycle, each pending trigger's condition is checked against that cycle's real percepts. If
satisfied, the harness checks whether this cycle's action addresses it — either by an action's own
`goal_id` citing it directly, or (a second, independently-necessary path) by checking whether that
same cycle's `intention_changes` array marked the goal achieved or dropped. As of multi-action
cycles (§3.4), "addressed by an action" checks whether *any* of the cycle's possibly-several actions
cites the trigger's goal — a batch resolving several distinct pending triggers at once is recognized
as legitimate, not flagged just because it was not the cycle's only action. A satisfied-but-unaddressed
trigger produces a warning, never a block: Bratman's own account of intentions holds they may be
revised, just not silently abandoned, and adjudicating a genuine reconsideration from a real miss is
left to a human or later audit process, not enforced online.

Two real findings sit underneath this check's current form. The first is mechanical:
`checkTriggerFidelity` must run against the pre-cycle IntentionLedger, before that same cycle's
own extraction mutates it — the identical ordering constraint C3 needed (§3.3), since both checks
are asking "was this true before the model's own output this cycle." This ordering held through the
multi-action extension without needing to change — extraction (and its mutation of the ledger) still
runs as one step, after which every tuple in the batch is checked, so the same discipline continues
to apply uniformly across however many actions the cycle produced. The second is behavioral, not
mechanical: across a sequence of several consecutive legs sharing the same overall shape, a real run
showed the model's own trigger discipline erode after the third or fourth repetition — dropping the
explicit pending trigger entirely, apparently on the implicit judgment that restating it had become
redundant. The fix was a direct system-prompt instruction naming the pattern explicitly, since no
mechanical safeguard can supply a trigger the model itself declines to state.

---

# Part IV — The Artifact Model

## 13. Artifacts, the workspace, and manuals

Following A&A/CArtAgO, the environment is a workspace of artifacts — situated, observable,
operable resources, each with a type-level manual describing its operations, observable properties,
and signals. WORKSPACE shows, every cycle, every artifact currently available (regardless of
whether it's observed) and every currently-observed artifact's current belief-mapped properties
(§14). Manual content itself follows a deliberate three-tier discipline, refined once from an
earlier, working-but-expensive design:

- **The four standard artifacts' full manuals are baked once into the system prompt
  itself**, never repeated in per-cycle context at all — since they are identical across every
  scenario, and the system prompt is already the cached, standing part of context, this is
  strictly cheaper than showing them per cycle while losing nothing: WORKSPACE lists a
  standard artifact's id and type only, explicitly without even a one-line function summary,
  since that is already fully known from the system prompt.
- **Every other type — instantiated or merely creatable — gets a one-line function
  blurb every cycle**, in WORKSPACE, cheap enough to repeat unconditionally: enough for the
  agent to judge whether a type is worth pursuing at all, without the cost of its full content.
- **A type's full manual is never shown automatically at all.** It is fetched via
  `workspace-01`'s `get_manual(type)` — an ordinary `INVOKE` like any other, citing whichever
  goal actually needs it — exactly when the agent decides that type is worth pursuing, arriving
  as a percept that same cycle.

This design directly supersedes an earlier one, itself already the fix to a real, prior failure: an
original version showed a type's manual once and assumed it would be remembered, which — since
each cycle is a stateless call with no memory of any kind (§4) — was a category error, not a memory
lapse on the model's part; the fix was to show every present type's full manual, unconditionally,
every cycle. That genuinely solved the persistence problem (Part II §7), but at a real, separate cost:
repeating every present type's full content every cycle grows expensive as a scenario accumulates
more task-specific artifact types. The current tiered design keeps the persistence guarantee — a
type's manual is always retrievable, on demand, the moment it's needed — while addressing that
cost directly, and is the mechanism Part II §7.1's own plan-retention discipline was later built to
complement: fetching on demand only helps if the fetched result then survives the plan-text
revisions that follow, which is exactly the gap §7.1 closes.

## 14. Belief-mapped observable properties

An artifact maintains certain property values unconditionally, regardless of whether anyone is
observing it — the CArtAgO semantics this project calls "belief-mapped." The critical behavior this
produces: an agent that starts observing an artifact late sees its true current state immediately,
not only future changes from that point on. This is the artifact-owned counterpart to the
Notebook's agent-owned beliefs (§15) — both solve the same underlying problem (something needs
to survive across an unpredictable gap) but for different owners of the fact in question. Concrete
instances in current scenarios: `Counter.count`, `EmailArtifact.inbox_count`,
`AlarmArtifact.fired_alarms`, and `FlightBookingArtifact.last_request` — the last of these
added specifically after a real run showed an agent losing track of a flight's origin/destination
across the many cycles between a booking failure and a much-later user reply, because that
information had previously existed only as a single cycle's transient percept.

## 15. Standard artifacts

Four artifacts are always provisioned, forming a deliberate quartet — communication, lifecycle,
time, and memory:

- **`user-console-01` (UserConsole)** — `send_msg_to_user`, `message_from_user` signal.
  The one artifact that is always observed by default, a deliberate, narrow exception to
  ordinary FOCUS-gating: missing the user's first message has no fallback recovery path the
  way a missed workspace signal does, so this is a genuine bootstrapping problem, not a
  convenience.
- **`workspace-01` (Workspace)** — `create_artifact`, `dispose_artifact`; ordinary
  FOCUS-gating applies.
- **`alarm-01` (Alarm)** — `set_alarm(seconds)` is the only channel for perceiving time
  passing at all, deliberately: `WAIT` itself takes no duration parameter. `fired_alarms`
  (belief-mapped) and `alarm_fired` (signal) give both the recoverable-if-missed and the
  immediate-if-watching paths. A `timeScale` factor exists purely for scenario testing —
  compressing real wall-clock delay for a scripted scenario driver without changing anything
  the agent itself perceives — and defaults to 1.0 (no change) otherwise.
- **`notebook-01` (Notebook)** — the only one of the four whose content is genuinely
  agent-owned rather than owned by the artifact's own internal logic. Directly motivated by
  Kirsh & Maglio's epistemic/pragmatic action distinction: writing a note is an epistemic act,
  not a pragmatic one, and BDI's own belief-base concept has no home elsewhere in this
  architecture. `write_note`, `retract_note`, and `read_note` give the agent the first
  genuinely agent-initiated "forget this" operation anywhere in the architecture. The `notes`
  observable property deliberately shows only the current set of keys, not full content — enough
  to guarantee the agent never loses track of having a relevant note, without unconditionally
  repeating potentially large note content every cycle regardless of relevance.

Beyond this core quartet, a growing library of scenario-specific artifact types has been built as
needed: `Counter`, `EmailArtifact`, `FlightBookingArtifact`, `HotelBookingArtifact`,
`MessagingArtifact`, `PagerArtifact`, `ProvisioningArtifact`, `MonitoringArtifact`. None of
these is architecturally special — each is an ordinary artifact conforming to the same manual/
operation/signal contract as the core quartet, existing purely to give real scenarios enough domain
variety to test whether a mechanism generalizes past the specific vocabulary it was originally built
against (a recurring, explicit concern across this whole document — see, for one direct instance,
Scenario 12 in Part VI).

## 16. Action vocabulary — four kinds, uniformly

`INVOKE`, `WAIT`, `FOCUS`, `STOP_OBSERVING` — and nothing else. Earlier designs had
special-cased action kinds for replying to the user, creating an artifact, and disposing one; all three
were retired in favor of ordinary `INVOKE` calls on `user-console-01` and `workspace-01`
respectively, on the principle that a reply or a lifecycle change is not architecturally different from
any other artifact operation and deserved no special-cased schema of its own. All JSON keys are
`snake_case` throughout, including `artifact_id` — deliberately the same key name percepts
already use for it, so there is one consistent name for "which artifact" across the whole vocabulary
rather than a different one on the action side. As of multi-action cycles (§3.4, Part II §8), a cycle
may commit to more than one action drawn from this same, unchanged four-kind vocabulary at
once; the vocabulary itself did not grow, only how many instances of it a cycle may commit to.

### 16.1 Artifacts as monitors

A&A/CArtAgO defines an artifact instance as a monitor: only one operation can be in execution
against a given instance at a time. This matters for the classical multi-agent coordination case (a
shared blackboard, a bounded buffer, several agents acting on one artifact concurrently) — a case
this framework has not yet built a dedicated scenario for — but multi-action cycles (§3.4) make it
matter for the single-agent case too, for the same underlying reason: batching lets one cycle submit
more than one operation against the *same* artifact instance, close enough together that they can
genuinely execute concurrently on the harness's own worker-thread pool.

`Artifact.invoke()` dispatches every operation's execution onto exactly such a shared,
multi-threaded pool. Before multi-action cycles, no single cycle ever submitted two operations
against the same instance close enough together to collide. A real scenario run surfaced the first
concrete instance: two `write_note` calls batched into the same cycle, both targeting the same
Notebook instance, corrupted its internal (plain, unsynchronized) map — reproduced directly via a
targeted concurrency stress test, at a roughly 1-in-100 rate consistent with its rarity in practice.

The first fix attempted was local to the one artifact that happened to be hit (synchronizing
Notebook's own internal map). This was superseded by, and then reverted in favor of, a fix at the
base Artifact class: the actual execution of an operation is now synchronized on the artifact
instance itself, inside the already-asynchronous dispatch path — one operation body executes at a
time, per instance, uniformly, for every artifact. Two operations on the *same* instance now
genuinely serialize; two operations on *different* instances are completely unaffected, preserving
full cross-artifact parallelism. Any artifact whose operations touch its own mutable state gets the
guarantee for free, without needing to defend itself individually — confirmed removed at zero
failures across several thousand subsequent concurrency-stress trials, and confirmed a second time
by natural reproduction, when a later, unrelated scenario run happened to batch two `write_note`
calls against the same Notebook instance in the ordinary course of a task, and both landed correctly.

What remains untested: every confirmation above involves one agent batching its own actions.
The classical multi-agent coordination case this fix is equally meant to serve — several distinct
agents acting concurrently on one shared artifact — has not yet been exercised by any scenario. This
is a natural, low-effort next scenario to build, given the fix is already in place and needs no further
change to be ready for it.

---

# Part V — Engineering Discipline

## 17. Empirical verification methodology

A consistent discipline runs through this whole project's history: a claim is not considered true
until it has been checked directly, not asserted from reasoning alone. Concretely, this means:
reading the actual source file before describing what it does, rather than recalling it from
memory; writing a small scripted-mock mechanical check that exercises the exact mechanism in
question whenever a fix is made, rather than trusting that a plausible-looking fix works; for
anything that depends on a real model's judgment rather than mechanical correctness, running the
real scenario and reading the resulting log line by line rather than skimming for the expected
outcome; and, for a concurrency-sensitive fix specifically, writing a direct stress test that
reproduces the exact real-log failure before the fix and confirms its absence afterward, rather than
trusting a plausible-looking synchronization change on inspection alone. Several real findings in
this document exist specifically because a check was run that didn't need to be — a test that came
back negative was investigated rather than accepted, and the negative turned out to be the test's
own bug, not the code's.

## 18. A catalog of real bugs and their lessons

Each entry below was a genuine, observed failure — not a hypothetical concern — and each fix is
still in the current architecture for the reason stated.

- **Manual caching.** Manuals were shown once per artifact type and assumed remembered
  thereafter. Since each cycle is a stateless call with no memory of prior cycles, this was a
  category error, not a memory lapse on the model's part. Fix: show every present type's
  manual, in full, unconditionally, every cycle. A later refinement of this same fix, addressing
  the real cost of that unconditional repetition rather than a further persistence failure, is
  documented in Part IV §13.
- **Transient percept loss (origin tracking).** A flight's origin/destination existed only
  in the single cycle's percept that first reported it; many cycles later, after a booking failure
  and a much-later user reply, the agent had no way to recall it. Fix: a belief-mapped
  `last_request` observable property recording the full request, always current regardless
  of observation timing.
- **Single-goal-per-cycle limitation.** The action schema originally allowed exactly one
  goal reference per cycle, tied to the one action taken. When a single cycle's perception
  implied several distinct commitments (e.g. two user messages arriving together), only one
  could be registered; the other was stated only in narrative, with no guarantee of surviving to
  be acted on. Fix: generalized to a homogeneous array, `intention_changes`, letting a cycle
  register as many intentions as it actually perceives — a fix later extended in the same spirit,
  but at the action side rather than the intention side, by multi-action cycles (§3.4).
- **Write-once goal and trigger content.** Both were originally fixed the instant they
  were first registered, silently discarding any later resupply. A real run rescheduled a flight,
  correctly adjusted a dependent hotel booking, then reverted that correct adjustment a cycle
  later because the goal's own stored text still described the original, stale plan. Fix: both are
  now genuinely revisable — resupplying updates the stored value; omitting leaves it untouched.
  (A related, later-discovered failure mode within this same revisable field — a durable fact
  dropped across successive revisions rather than reverted to a stale one — is documented
  separately in Part II §7.1, since the mechanism and fix differ.)
- **Operation-lifecycle percepts carry no artifact or signal identity.** These percepts
  carry only a correlation id — confirmed directly against Percept's own factory methods —
  meaning no trigger keyed to any of the three could ever have been mechanically matched; the
  architecture had been silently relying on the model happening to also cite the right goal id
  whenever addressing them. Fix: resolve the implied artifact and operation name via
  MechanicalLog, which does track this information against each correlation id.
- **Multiple operations on one artifact.** Even after the above fix, matching by artifact
  and signal name alone could not distinguish which operation on a multi-operation artifact a
  trigger meant. Fix: the optional `operation_name` field (Part III §11).
- **Literal tag syntax echoing into context.** An exception message once read
  `"malformed <goals>"`; on retry, the model reasonably referenced that exact phrasing while
  acknowledging the correction, and a first-match regex latched onto that incidental mid-prose
  mention as if it were the real opening tag, garbling the parse. Fix: removed all literal
  angle-bracket tag syntax from any message fed back into context, and anchored every
  block-extraction regex to require the opening tag at the start of a line, as defense in depth.
- **Goal/plan conflation.** A single undifferentiated content field gave the model no way to
  signal whether it was restating what was being pursued or describing its own approach to it,
  and in practice always ended up carrying operational detail from the very first cycle. Fix: the
  goal/intention split (Part III §9).
- **Prompt caching misconfigured.** `cacheControl` was applied to the top-level request
  builder rather than to the system prompt's own content block, which does not actually mark
  that block as the cached prefix. Every cycle showed a fresh cache creation and zero cache
  reads. Fix: attach `cache_control` directly to the system prompt's own text block.
- **Multi-agent bugs in the Java harness itself**, found via direct code review and
  confirmed empirically: a second agent observing an already-observed artifact was silently
  dropped (a global observed-set check rather than a per-agent one); disposing an artifact
  fired its departure signal once per joined agent rather than once total; string escaping was
  applied twice on the way to the API, corrupting any literal quote or newline in context; a
  jitter calculation's integer cast zeroed out retry backoff entirely. All four are fixed and were
  each confirmed via a standalone test exercising exactly the failing path.
- **Version-sync drift.** On at least two occasions, edits layered onto an outdated local
  snapshot silently reverted an already-fixed bug. Neither was a design flaw — both were caught
  by cross-referencing a real log's actual behavior against the uploaded source directly.
- **C3 (consistency) permanently disabled.** Found by direct code reading, not a scenario
  run: its one call site passed a hardcoded `false` for whether the cited goal was already
  satisfied before this cycle, meaning the check could never fire no matter what the model did.
  Fix: capture the goal's real pre-cycle status before that same cycle's own extraction can
  overwrite it. A later, second refinement of the same check — exempting `STOP_OBSERVING`
  specifically — is documented in §3.3.
- **Shared ordering fix for C3 and TriggerFidelity.** Both checks need to know a fact
  about the ledger before the current cycle's own `intention_changes` mutates it. Both were
  found, independently, computing that answer from already-mutated state. Fix: capture the
  pre-cycle fact first, then run extraction, then run both checks against the captured value —
  one ordering discipline, needed twice, and confirmed to hold unchanged once extraction itself
  began producing a sequence of tuples rather than one (§12).
- **Trigger-discipline erosion under repetition.** Not a mechanical bug — nothing to
  reorder or reread. Across a sequence of several consecutive, structurally similar legs, a real
  run showed the model's own trigger discipline erode after the third or fourth repetition,
  dropping the explicit pending trigger entirely once restating it started to feel redundant. Fix:
  a direct system-prompt instruction naming the pattern explicitly, since no mechanical
  safeguard can supply a trigger the model itself declines to state.
- **Downstream consistency when revising one field of an intention.** Distinct from
  the earlier write-once bug above: even with both fields genuinely revisable, a real run
  rescheduled a flight, correctly updated the flight-specific parts of its own plan, and left a
  different, only indirectly related detail — a hotel check-in date phrased relative to the flight
  — silently stale, producing a hotel booking that checked in before the flight it depended on
  landed. Fix: a system-prompt instruction naming the pattern directly — revising one part of
  a plan is a cue to check what else was written under an assumption that revision just changed
  — confirmed afterward to hold under repeated stress across several later scenarios, including,
  in one run, the model proactively applying the same discipline *before* committing to a
  rebooking decision rather than only catching a contradiction after the fact.
- **Wording alone did not move wait-citation; placement did.** The deepest-node
  citation principle (Part III §10.2) was first added as prose deep in the JSON schema section,
  well after `WAIT` is itself introduced, and made no measurable difference across two
  consecutive real runs. Fix: the same instruction, restated directly at `WAIT`'s first
  introduction, with a concrete, literal JSON contrast rather than prose alone.
- **C1 failing an empty citation by construction.** A genuinely idle cycle with zero new
  percepts could not be distinguished from something cited and failing to overlap, since the
  keyword-overlap loop fell through to an unconditional fail with nothing to iterate over. This
  could not surface until a separate fix (the goal hierarchy) started letting an idle `WAIT`
  correctly cite the standing goal rather than default to a bare reaction. Fix: an empty citation
  set now vacuously passes C1.
- **The standing goal invisible without a matching intention entry.** Registering the
  harness-seeded standing goal only in GoalLedger left it invisible in PENDING INTENTIONS,
  which renders from IntentionLedger's own active set. Fix: seed both ledgers at initialization.
- **$W'$ over-attribution once a cycle could batch more than one action.** Described
  in full in §3.4; noted here for completeness of this catalog. A single-action heuristic (any
  correlation-bearing percept counts as relevant) stopped being safe once more than one action
  could share a cycle's percepts, silently erasing the distinction between two batched actions'
  own justifications. Fix: scoped to the single-action case only.
- **C4 comparing batch siblings against each other.** Also described in full in §3.4. An
  early multi-tuple implementation advanced C4's reference point after every tuple within a
  batch, not just once per cycle, producing false violations between two genuinely independent,
  correctly-batched siblings. Fix: the reference point advances once per cycle, after the whole
  batch, never mid-batch.
- **A concurrency race exposed by multi-action cycles.** Described in full in §16.1;
  noted here for completeness. Two operations batched against the same artifact instance could
  execute concurrently on the harness's own thread pool, corrupting an artifact's internal state
  the first time this was actually exercised. Fix: every artifact instance is now a monitor,
  serializing its own operation execution, at the base `Artifact` class rather than patched
  per-instance.
- **A stale phrase in a well-formedness violation message.** WF2's own reported
  message once referenced "no inline content" — wording left over from an earlier version of the
  check it no longer described. Fix: the message rewritten to match what the check actually
  verifies.
- **A race condition in a scenario's own test harness, not the agent.** A scripted
  follow-up message was timed with a fixed sleep, intended to arrive only after the agent had
  already asked a specific question. Real LLM call latency varies cycle to cycle; the fixed delay
  could not actually guarantee that ordering. Fix: a minimal, thread-safe counter added to the
  console artifact, incremented exactly where a message is actually sent, polled by the driver
  instead of a fixed sleep — a pattern later reused for condition-based scenario timing generally
  (e.g. polling an artifact's own `isCurrentlyObserved()` state rather than guessing how many
  cycles a FOCUS will take to land).

---

# Part VI — Scenario Catalog

Thirteen numbered scenarios currently exist, each built to answer a specific, previously-open
question rather than as generic demonstrations, plus a family of auxiliary, unnumbered scenarios
built to isolate one specific hypothesis each.

| # | Name | Tests |
|---|------|-------|
| 01 | Counter baseline | Full action vocabulary; WF/Coherence; predictive sufficiency; artifact creation |
| 02 | ARE tutorial reproduction | FOCUS-gating (noise never perceived while unobserved); email forwarding |
| 03 | ARE events reproduction | Belief-mapped properties recovering true state after late-arriving focus |
| 04 | Deadline race (three variants: on-time, out-of-time, unresponsive) | Time-as-artifact; two simultaneous pending triggers; a dangling-trigger warning that doesn't block; confirmed, once multi-action cycles existed, that a four-action batch (invoke, two FOCUS calls, set_alarm) closes exactly the observation-window gap the original variants were built to expose |
| 05 | Hierarchical booking with failure | Subgoal dependency across a genuine failure/rebooking cycle; the primary testbed for the goal/plan split, trigger disambiguation, and the whose-understanding test |
| 06 | Notebook spontaneous use | Whether the agent reaches for Notebook unprompted for a standing preference with no active goal, and reads it back later across an unrelated intervening task; also the origin of an open, not-fully-reproducible plan-execution gap (Closing) |
| 07 | Multi-goal enumeration | Whether one message implying several distinct commitments gets all of them registered, not just one; the primary testbed for the eight-run Notebook-persistence investigation (closed as stochastic) and, later, for the plan-retention fix and the nested-quotes wire-format question |
| 08 | Clean goal/plan test | Scenario05 without Scenario05's own confound — isolates genuinely agent-invented plan content |
| 09 | Trigger-discipline under repetition | Whether an explicit pending trigger survives being restated across several consecutive, structurally similar legs; re-used post-fix as the exact rerun target confirming the plan-retention discipline (§7.1) |
| 10 | Consistency-check stress test | Whether revising one part of a plan (a rebooked flight) leaves other, only indirectly related details — a relative-phrased hotel date, a stated seat preference — correctly updated or preserved; re-used, as with 09, to confirm §7.1 under a harder branching case |
| 11 | Both-legs-fail variant | Forces the check-in-date consistency case to actually fire; two independently observed resolutions across separate runs — one escalating a genuine hotel check-in/check-out contradiction to the user, one resolving it autonomously via a floor computed from both constraints — both defensible, illustrating a genuinely underspecified point in the scenario's own instruction rather than a bug in either run |
| 12 | Cross-domain generalization (cloud provisioning) | A structural mirror of Scenario05 sharing no vocabulary with it at all — whether the goal/plan split, the whose-understanding test, wait-citation, and the goal hierarchy generalize past the travel domain every other worked example uses; also the first scenario to correctly distinguish an "escalate to the user" fallback instruction from a "resolve autonomously" one purely from wording, without defaulting to whichever pattern is more common elsewhere in the catalog |
| 13 | Indefinite maintenance loop alongside an unrelated achievement goal | A genuinely never-terminating `MAINTENANCE` goal (a repeating alarm reminder, continuing until explicitly told to stop) running across many cycles concurrently with an unrelated `ACHIEVEMENT` goal and a dormant standing preference; tests WF6 and multi-action batching under sustained, real interleaving rather than a single bundled request |

### Auxiliary scenarios

- **`ManualDelayBaseMain` / `ManualDelayFairTimingMain`** — concurrency-robustness
  variants distinguishing a genuine race (a reply lost because it arrived before the agent could
  possibly have been ready) from a fair one (the same reply, correctly caught once timing is
  made condition-based rather than a fixed guess).
- **`ManualRetentionRetrieval` / `-Retraction` / `-NotebookFirst` / `-Uncontested` /
  `-Solo`** — a five-variant family testing every plausible condition under which the model
  might spontaneously persist a manual to the Notebook artifact (goal-count pressure, recency
  of prior Notebook use, absence of contention, a completely solo watch with zero competing
  goals). Closed, across all variants, as genuinely stochastic — not reliably reproducible from
  any tested condition — motivating the plan-text fix in §7.1 as a mechanism-level alternative
  rather than a further attempt at reproducing the spontaneous behavior itself.
- **`QuoteEscapeStressMain`** — deliberately elicits nested, escaped quotation marks in a
  batched action's own text parameter, to test the wire-format hypothesis described in Part II
  §8. Confirmed the condition necessary but not sufficient across three trials of exact-wording
  quoting.

---

# Closing — current state and open threads

As of this edition, the architecture handles hierarchical, multi-goal, failure-and-recovery
scenarios reliably across real model runs, now including cycles that batch several genuinely
independent actions at once and goals that persist indefinitely alongside unrelated ones: goals and
plans stay correctly distinguished under real pressure, goal kind correctly drives the relation type
it's read through to, triggers correctly disambiguate concurrent operations on shared artifacts, the
retry mechanism absorbs the model's own occasional malformed output without losing session
state, and every artifact instance now enforces the same monitor semantics the underlying formal
model has always assumed. Every goal traces to some committed goal under a uniform
goal-oriented reading, down to a harness-seeded standing goal at the root, with a deepest-node
citation discipline confirmed to avoid both directions of failure. A structural cross-check
specifically built to test whether any of this was secretly travel-domain-shaped (Scenario 12) found
that it was not, and a second, later cross-domain scenario (13) confirmed the same for the newer
multi-action and maintenance-goal machinery specifically.

Genuinely open, not yet built or resolved:

- **Full Goal-Plan Tree structure.** The single-parent link and the standing-goal root
  (§10.2) are a first, deliberately minimal step, not a claim of completeness. GoalLedger still
  has no OR-branching between alternative plans for the same goal, nor AND-branching within
  a plan's own subgoal sequence.
- **Multi-agent extension, and the concurrent-artifact-access scenario it needs.** The
  goal/intention model's own framing already anticipates a goal being delegated by another
  agent, not only a human user, but no such mechanism exists yet. The artifact-as-monitor
  guarantee (§16.1) is specifically built with this case in mind and is ready for it; no scenario
  yet exercises several distinct agents acting concurrently on one shared artifact.
- **A richer trigger-condition language.** Three successive disambiguating fields have each
  been added after a specific real failure exposed the previous design's limit. Whether a fourth
  such case appears, and if so whether the right response is another narrow field or a more
  structural rethink of what a trigger needs to specify, remains to be seen.
- **Cost at scale, partially addressed.** Manual content specifically is no longer shown in
  full, unconditionally, every cycle — the tiered discipline in Part IV §13 (standard artifacts'
  manuals baked once into the system prompt; every other type reduced to a one-line blurb
  until its full content is actually fetched) already addresses the bulk of this cost, and this
  session's own plan-retention discipline (Part II §7.1) closes the specific gap of a fetched
  manual then needing to be re-fetched once its signature drops out of a revised plan. What
  remains genuinely unaddressed: PENDING INTENTIONS still grows to hold every unresolved
  commitment indefinitely if the agent never explicitly closes one out, and the system
  prompt's own growth — several targeted additions, each earning its place against a specific
  real failure rather than speculatively — is itself a small instance of the same concern one
  level up, not yet weighed as a total against a long-running session with many simultaneous
  standing goals.
- **A minor, low-priority behavioral quirk, parked rather than chased.** A goal
  correctly resolved and removed from PENDING INTENTIONS is occasionally still misread by
  the model, one or two cycles later, as never having been registered rather than as already
  resolved, producing a harmless, idempotent re-registration.
- **A plan-execution gap, self-correcting so far but not reliably reproducible.** A
  goal's own narrated intent to take a specific next action has, on at least two separate
  occasions in two different scenarios (Notebook spontaneous use; the indefinite maintenance
  loop of Scenario 13), not matched the actual action list committed that cycle — the intended
  action arriving only the following cycle, at no observed cost only when an unrelated request
  happened to arrive in the interim to carry it along. Not yet a candidate for a targeted fix,
  given its rarity and self-correcting pattern so far.
- **A wire-format parse failure, characterized but not resolved.** Nested, escaped
  quotation marks within a batched action's own text parameter have preceded every observed
  instance of a specific malformation (`goal_id` misplaced outside its action object), but a
  dedicated stress scenario confirmed the condition necessary without being sufficient. Given
  the existing retry mechanism's low cost of recovery and the failure's low frequency, this is
  tracked rather than pursued further for now.

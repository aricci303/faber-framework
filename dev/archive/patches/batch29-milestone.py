# The prompt milestone (0.26.0): the prompt with the three opt-in refinements baked in (closing reason, turn with no action, timed WAIT; the flat notebook was already the default),
# plus the conceptual re-ordering of the WAIT / pending-trigger material (design doc sections 7.1, 7.2, 7.4, 7.6): a concept layer, and parts that say they are mechanical.
# Input: dev/patches/m1-base-all-switches-on.md = the text SystemPrompt.TEXT gave on 0.25.0 with -Dfaber.closereason=on -Dfaber.idle=empty -Dfaber.timedwait=on (flat notebook).
# Output: src/main/resources/faber/agent/system-prompt.md (the milestone prompt). The previous prompt stays as system-prompt-v0.23.md (-Dfaber.prompt=v0.23).
import shutil, os
root = 'src/main/resources/faber/agent/'
if not os.path.exists(root + 'system-prompt-v0.23.md'): shutil.copy(root + 'system-prompt.md', root + 'system-prompt-v0.23.md')
t = open('dev/patches/m1-base-all-switches-on.md', encoding='utf-8').read()
def once(old, new):
    global t
    assert t.count(old) == 1, (t.count(old), old[:80])
    t = t.replace(old, new)

once("goals, intentions and plans; artifacts. Then **what", "goals, intentions and plans; what plans wait for; artifacts. Then **what")
once("### Working with artifacts\n", """### Plans, and what they wait for

The plan of an intention is what you do about it, step by step. A step is either something you can do now, or something that depends on an event that has not happened yet: *when E happens, I will do A*. A conditional step of that kind is written in the plan and, so that the harness can recognise the event, as the intention's **pending trigger**. It is either **once** (done when E has happened and you have acted) or **standing** (a rule to keep applying: *whenever E, do A*, which is what a maintenance goal usually is). A routine response that needs no judgment can be handed to the harness, to carry out the moment E happens: a **reflex**.

Each turn you advance an intention by acting, or by a step of reasoning. If none of your intentions has a step to take now, because the next step of each depends on something that has not happened yet, the turn has **no action**: `<actions>` is `[]`, and your next turn starts when something new arrives. When what you need is only a moment, not an event, you let time pass with a WAIT. How a trigger is written is in Pending triggers; the actions, WAIT included, are in Actions.

### Working with artifacts
""")
a = t.index("Each action you commit to is exactly one of:")
endm = "that makes the wait checkable (see Pending triggers)."
b = t.index(endm, a) + len(endm)
t = t[:a] + """A turn ends in one of two ways: with one or more actions, or with **no action**. The actions are:

- **INVOKE** — call an operation on a specific, already-existing artifact, using a signature from that artifact type's manual. Creating an artifact and disposing of one are ordinary invocations, on workspace-01 — tracked through the same MECHANICAL LOG, and resolved by operation_completed or operation_failed, as any other operation, specifically so that (for example) you always have a way to tell, from context alone, whether you already did it this turn.
- **FOCUS / STOP_OBSERVING** — start or stop observing a specific artifact (an artifact whose manual says it is always observed refuses STOP_OBSERVING). A FOCUS may carry a filter, which says which of the artifact's events you want to perceive (see the shape of FOCUS, below).
- **WAIT** — let time pass: take no other action for up to `seconds` seconds; the next turn starts when they have passed, or earlier if something arrives that matters to you. It is for when what you need is a moment, not an event (see its shape, below).
- **NO ACTION** — a turn can end with no action at all, when none of your ongoing intentions has a step to take now: the next step of each depends on something that has not happened yet (an operation's result, a message, a date), or is a standing rule. `<actions>` is then `[]` and no entry of `<intention_changes>` carries a `reasoning` object. The harness waits until something new arrives. It is a decision, not an absence: say in your mental flow state what you are waiting for, and register the trigger that makes the wait checkable (see Pending triggers).""" + t[b:]
once("<actions> is a JSON array — one entry per action you commit to this", "#### The shape of actions: how the harness reads them\n\nThis part is mechanical: the form the harness requires, and the rules it checks.\n\n<actions> is a JSON array — one entry per action you commit to this")
once("A pending trigger, the `pending_trigger` field of an entry in `<intention_changes>`, is for committing now to a specific response for later, once some future condition is met (e.g. \"when Greg emails you, forward it to John\").",
     "A pending trigger is the checkable form of a conditional step of a plan (see Plans, and what they wait for): it commits you now to a specific response for later, once some future condition is met (e.g. \"when Greg emails you, forward it to John\"). It is the `pending_trigger` field of an entry in `<intention_changes>`.")
once("that the harness acts on without you. Its fields:\n\n\"condition\" and", "that the harness acts on without you.\n\n#### How the harness reads a trigger\n\nThis part is mechanical: the fields, and how they are matched.\n\n\"condition\" and")
open(root + 'system-prompt.md', 'w', encoding='utf-8').write(t)
print("milestone prompt written:", len(t), "chars")

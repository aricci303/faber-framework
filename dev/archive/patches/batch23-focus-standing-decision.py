import re,os,shutil
P='/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
shutil.copy(D+'src/main/resources/faber/agent/system-prompt.md',D+'dev/prompt/system-prompt-0.11.md')     # the prompt that is delivered now, kept
t=rd(P)
OLD_SENT='''A filter on an artifact you do not otherwise
observe makes you an observer of it, but only of what the filter lets
through: {"include": [{"kind": "operation_failed"}]} keeps only the
failures of what you invoke there. A FOCUS with a filter on an artifact'''
NEW_SENT='''A filter on an artifact you do not otherwise
observe makes you an observer of it, but only of what the filter lets
through. A FOCUS with a filter on an artifact'''
t=one(t,OLD_SENT,NEW_SENT,'sentence')
a=t.index('**Choosing what to perceive.** Every event that reaches you makes you')
b=t.index('Dropping an event does not lose what it announced,')
NEW_PARA='''**Choosing what to perceive.** Every event that reaches you makes you
take a turn, and each turn costs time and tokens: perceive what your work
needs, and no more. A FOCUS is a **standing decision about an artifact**,
for as long as your goals involve it; it is not a way to see the result
of your next action, which reaches you anyway. The question to ask, once,
when you decide to observe an artifact: **which of its observable
properties and signals do I need to be aware of, over the whole time my
goals involve it, in order to use it properly?** Its manual says what it
generates and when, including the changes that your own operations cause.
For each, decide whether you must be woken by it, whether it only matters
as state (the current state of everything you observe is in WORKSPACE
every turn anyway), or whether it is irrelevant. **If you know in advance
that you need only some of its events, use a filter that lets through just
those; use no filter only when every event of the artifact serves you.**
When you wait for a property to reach a value, filter on that value
(name and value), not on every change of the property.

The results of your own operations reach you by default (completed and
failed), whether or not you observe the artifact: **do not FOCUS an
artifact that you only invoke in order to get an outcome.** Leave that
default as it is, unless a frequent operation's completion only makes you
take turns that decide nothing because the result is visible in the
state; then drop it by operation name, in the same filter, once. Failures
matter: keep operation_failed of what you invoke. Keep operation_completed
for an operation whose output you need (list_emails returns data that is
nowhere in the state).

**Typically a single FOCUS per artifact is enough; do not repeat it.** A
second FOCUS with the same filter changes nothing. Write the filter once,
for all the goals of that artifact that you can foresee; change it only if
your goals change or its manual tells you something you did not know, or
if turns of yours keep ending in a WAIT because nothing that matters
happened: never action by action.

**When you FOCUS an artifact, write one short line starting with
"Perception:" in the plan of the goal that the FOCUS serves**, once per
artifact: the properties and signals you need, the operations whose output
you need, what you drop and why (if you use no filter, say that every
event serves you). If you decide to narrow your perception, do it in that
same turn, in that same FOCUS; do not postpone it. Example, for a board
that announces its own changes as events: Perception of board-01, for the
game: I need the turn becoming mine, the end of a game and any failure; I
drop the echo of my own move and operation_completed, since the board
shows the result. The filter: {"include": [{"kind": "property_changed",
"name": "turn", "value": "O"}, {"kind": "property_changed", "name":
"status", "value": "draw"}, {"kind": "operation_failed"}]}.
'''
t=t[:a]+NEW_PARA+t[b:]
wr(P,t)
# the audit: how many artifacts are FOCUSed more than once (the researcher's rule: typically a single FOCUS per artifact)
q=D+'tools/audit/view_audit.py'; s=rd(q)
s=one(s,'"replaced_identical": 0, "redundant_with_default": 0}\n    last = {}','"replaced_identical": 0, "redundant_with_default": 0, "focus_repeats": 0, "artifacts_refocused": 0}\n    last = {}; per = collections.Counter()','init')
s=one(s,'            c["focus_total"] += 1\n','            c["focus_total"] += 1; per[m.group(1)] += 1\n','count')
s=one(s,'    return c\n\n\ndef read_run(path):','    c["focus_repeats"] = sum(max(0, v - 1) for v in per.values()); c["artifacts_refocused"] = sum(1 for v in per.values() if v > 1)\n    return c\n\n\ndef read_run(path):','return')
s=one(s,"; after cycle 3: {sum(r['replaced_late'] for r in runs)}; filters that equal the DEFAULT","; artifacts FOCUSed more than once {sum(r['artifacts_refocused'] for r in runs)} (the extra FOCUS: {sum(r['focus_repeats'] for r in runs)}; the researcher's rule: typically a single FOCUS per artifact); after cycle 3: {sum(r['replaced_late'] for r in runs)}; filters that equal the DEFAULT",'report')
s=one(s,'(R["churn2.log"]["redundant_with_default"], R["churn2.log"]["replaced_identical"], R["churn.log"]["replaced_identical"]), (1, 1, 0))','(R["churn2.log"]["redundant_with_default"], R["churn2.log"]["replaced_identical"], R["churn.log"]["replaced_identical"]), (1, 1, 0))\n    want("artifacts FOCUSed more than once, and the extra FOCUS", (R["churn.log"]["artifacts_refocused"], R["churn.log"]["focus_repeats"], R["churn2.log"]["focus_repeats"]), (1, 2, 1))','selftest')
wr(q,s)
print("prompt refined; audit counts the artifacts focused more than once")

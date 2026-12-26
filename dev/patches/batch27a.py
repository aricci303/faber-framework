# 0.24.0 (opt-in): the turn with no action (-Dfaber.idle=empty). Generates IdleTurn.java from the exact sentences of the base prompt.
import re
base=open('src/main/resources/faber/agent/system-prompt.md',encoding='utf-8').read()
def span(a,b):
    assert base.count(a)==1, a
    i=base.index(a); j=base.index(b,i)+len(b); return base[i:j]
pairs=[]
pairs.append((span("- WAIT — take no external action this turn, having","already-registered plan's own next step."),
"- NO ACTION — a turn can end with no action at all, when none of your\nongoing intentions has anything to do now: each is waiting for something\nspecific (an operation's result, the condition of a pending trigger, an\nanswer) or is a standing disposition. `<actions>` is then `[]` and no\nentry of `<intention_changes>` carries a `reasoning` object. The harness\nwaits until something new arrives. It is a decision, not an absence: say\nin your mental flow state what you are waiting for, and register the\ntrigger that makes the wait checkable (see Pending triggers)."))
pairs.append(("A turn can also carry no action at all, when it is a step of reasoning on one of your goals: `<actions>` is then `[]` (see Reasoning in steps).",
"The `reasoning` object is what tells the two turns with no action apart: with it the turn is a step of reasoning (see Reasoning in steps) and the next turn starts at once; without it the turn is idle and the next one starts when something arrives."))
pairs.append((span('  {"kind": "WAIT", "goal_id": "<the already-registered goal this wait serves — never omit, see above>"}','commitment you make before waiting on it.'),
'  {"kind": "WAIT"}     (only as the LAST entry of a batch, below: it takes no parameters and no goal_id)\n\nA turn with no action is not a WAIT: leave <actions> empty. Waiting is\nnever itself parameterized by a duration: if you need to be woken by a\ndeadline rather than only by whatever arrives next, that is what alarm-01\nis for: set_alarm before you end a turn with no action, exactly like any\nother commitment you make before waiting on it.'))
pairs.append(("A WAIT can never come\nbefore another action: if another action is genuinely ready, take it\ninstead of WAIT, and if none is, WAIT alone.",
"A WAIT can never come\nbefore another action: if another action is genuinely ready, take it\ninstead of WAIT, and if none is, end the turn with no action."))
pairs.append(("See WAIT above for the single\nmost common way this gets missed in practice, and the fuller treatment\nbelow for why it holds without exception.","See the fuller treatment\nbelow for why it holds without exception."))
pairs.append(("This applies to every action kind, not only the idle ones WAIT already\ncovers.","This applies to every action kind."))
pairs.append(("if turns of yours keep ending in a WAIT because nothing that matters","if turns of yours keep ending with no action because nothing that matters"))
pairs.append(("by waiting for something specific (WAIT), or by a **step of reasoning**.","by waiting for something specific (a turn with no action), or by a **step of reasoning**."))
pairs.append(("It is also what makes a WAIT something the harness can check (see WAIT, in Actions)","It is also what makes a wait something the harness can check (see the turn with no action, in Actions)"))
pairs.append(("waiting is never itself parameterized by a duration (see WAIT, in Actions).","waiting is never itself parameterized by a duration (see the shape of WAIT, in Actions)."))
def lit(s): return '"' + s.replace('\\','\\\\').replace('"','\\"').replace('\n','\\n') + '"'
rows=",\n        ".join("{" + lit(a) + ",\n         " + lit(b) + "}" for a,b in pairs)
java='''package faber.agent;

/**
 * The TURN WITH NO ACTION (0.24.0, opt-in: -Dfaber.idle=empty). Today the model says "I have nothing to do until something arrives" with a WAIT, an action that is not one: idleness is not something the agent does but
 * the state of its intentions, each waiting for something specific (an operation's result, a pending trigger, an answer) or standing. With the switch on, a turn whose <actions> is [] and whose entries carry no "reasoning"
 * object is that idle turn: the harness waits until something new arrives, exactly as it does for a lone WAIT. With the "reasoning" object the empty array is, as before, a step of reasoning (the next turn starts at once).
 * A lone WAIT is still accepted (an alias: a slip must not cost a turn), and WAIT stays, for now, the closing entry of a batch (the batched WAIT: the results of the batch's own operations are held). The prompt in force says so
 * (a load-time variant, like the flat notebook and the closing reason): the sentences below replace, each exactly once, the ones of the base prompt that speak of a lone WAIT. Off (the default), nothing changes.
 */
public final class IdleTurn {
    private IdleTurn() {}
    public static boolean on() { return "empty".equals(System.getProperty("faber.idle")); }
    /** What the log says of an idle turn that was written as an empty array (and of the alias: "wait"). */
    public static final String LOG_IDLE = "no action (idle)";

    private static final String[][] EDITS = {
        ''' + rows + '''
    };

    /** The prompt with the sentences about a lone WAIT replaced; every one of them must be found exactly once. */
    public static String apply(String t) {
        if (!on()) return t;
        for (String[] e : EDITS) {
            int i = t.indexOf(e[0]);
            if (i < 0 || i != t.lastIndexOf(e[0])) throw new IllegalStateException("the idle-turn variant: a sentence of the base prompt was not found exactly once: " + e[0].substring(0, Math.min(60, e[0].length())));
            t = t.replace(e[0], e[1]);
        }
        return t;
    }
}
'''
open('src/main/java/faber/agent/IdleTurn.java','w',encoding='utf-8').write(java)
print(len(pairs),"edits")

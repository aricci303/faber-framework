package faber.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * BELIEFS (the default since 0.53.0; doc/BELIEF-LEDGER.md). A belief is something the agent holds to be true and that matters for a goal: a plain sentence, with what it rests on in the agent's own words. Beliefs belong to the agent and are kept in one list, apart from goals and plans (0.51.0;
 * from 0.47.0 to 0.50.2 they were kept inside goals, -Dfaber.beliefs=ledger, and left with them: battery BL). The list holds only what is held true now: there is no state and no history. The model writes its changes in a block of their own, belief_changes, which it leaves out when nothing changes; the harness keeps
 * the list and shows it whole in every turn, under BELIEFS. It does not read the sentences, check the ground or look for contradictions, it removes nothing by itself, and it is lenient about the form: only an entry that says nothing is sent back.
 * With -Dfaber.beliefs=off the prompt, the context and the parsing are those of 0.46.0. A run that asks for an earlier part (another prompt or record, words cut, a closing not in full) is an earlier agent, and has no list unless it asks for it.
 */
public final class Beliefs {
    /** One belief as it is held now. */
    public record Belief(String id, String text, String because) {
        String lines() { return id + ": " + text + (because == null ? "" : "\n    because: " + because); }
    }
    /** One change of the list: the belief as it is held now, or that it is taken out. */
    public record Change(String id, String text, String because, boolean remove) {
        String line() { return "- " + id + ": " + (remove ? "removed" : text + (because == null ? "" : " [because: " + because + "]")); }
    }

    /** A limit against a runaway text, not a rule about style. */
    static final int CAP = 1500;

    private final Map<String, Belief> held = new LinkedHashMap<>();

    private static String value() { String v = System.getProperty("faber.beliefs"); return v != null ? v : byDefault() ? "list" : "off"; }
    private static boolean byDefault() { return faber.environment.EpisodesArtifact.front() && Triggers.on() && faber.environment.EpisodesArtifact.whole() && Closing.above(); }
    public static boolean on() { return value().equals("list"); }
    /** For the header of the log. */
    public static String label() { return on() ? "+belief-list" : ""; }
    static void refuse() {
        if (value().equals("ledger")) throw new IllegalStateException("-Dfaber.beliefs=ledger, the beliefs kept inside goals, ended with 0.50.2 (battery BL); the beliefs in one list are -Dfaber.beliefs=list");
        if (!value().equals("off") && !on()) throw new IllegalStateException("-Dfaber.beliefs=" + value() + " is not a value: list (the default), or off");
        if (on() && !(faber.environment.EpisodesArtifact.front() && Triggers.on())) throw new IllegalStateException("-Dfaber.beliefs=list is built on the default strategy (the record announced in the body of the prompt, the list of triggers): it cannot be run with an earlier prompt or with -Dfaber.episodes=off");
    }

    // ---- what the model writes

    private static final Pattern BLOCK = Pattern.compile("^\\s*<belief_changes>(.*?)</belief_changes>", Pattern.DOTALL | Pattern.MULTILINE);          // at the start of a line, as the other blocks (see PlanResult)

    /** The changes of a reply: none if the block is not there or is empty; a list, or a single object. The same id twice: the last one counts. */
    static List<Change> parse(String reply) {
        if (!on()) return List.of();
        Matcher m = BLOCK.matcher(reply); if (!m.find()) return List.of();
        String t = m.group(1).strip(); if (t.isEmpty() || t.equals("null")) return List.of();
        JSONArray arr;
        try { arr = t.startsWith("{") ? new JSONArray("[" + t + "]") : new JSONArray(t); }
        catch (RuntimeException e) { throw new IllegalStateException("Model output's belief_changes section is malformed (not a valid JSON array): " + t); }
        Map<String, Change> out = new LinkedHashMap<>();
        for (int i = 0; i < arr.length(); i++) {
            if (!(arr.get(i) instanceof JSONObject o)) throw new IllegalStateException("each entry of belief_changes must be an object with a \"belief_id\" and a \"belief\", but it is: " + arr.get(i));
            String id = ClosingReason.clean(PlanResult.optStr(o, "belief_id"), 60), text = ClosingReason.clean(PlanResult.optStr(o, "belief"), CAP), because = ClosingReason.clean(PlanResult.optStr(o, "because"), CAP);
            boolean remove = o.optBoolean("remove", false);
            if (id == null) throw new IllegalStateException("an entry of belief_changes needs a \"belief_id\", one short word: " + o);
            if (!remove && text == null) throw new IllegalStateException("the belief \"" + id + "\" needs its \"belief\", a plain sentence, or \"remove\": true to take it out: " + o);
            out.remove(id); out.put(id, new Change(id, text, because, remove));
        }
        return new ArrayList<>(out.values());
    }

    // ---- what the harness keeps

    /** One turn's changes. The same id replaces the belief, which keeps its place in the list. */
    synchronized void apply(List<Change> changes) {
        for (Change c : changes) if (c.remove()) held.remove(c.id()); else held.put(c.id(), new Belief(c.id(), c.text(), c.because()));
    }
    /** The list, as a section of the context and of the log; nothing without the switch. */
    synchronized String block() {
        if (!on()) return "";
        StringBuilder sb = new StringBuilder("[BELIEFS]\n");
        if (held.isEmpty()) sb.append("(none)\n");
        for (Belief b : held.values()) sb.append(b.lines()).append('\n');
        return sb.toString();
    }
    /** The section of the log that says what changed, or nothing. */
    static String logged(List<Change> changes) {
        if (changes.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("*** BELIEF CHANGES ***\n");
        for (Change c : changes) sb.append(c.line()).append('\n');
        return sb.toString();
    }
    public synchronized List<Belief> held() { return new ArrayList<>(held.values()); }

    // ---- the prompt

    private static String once(String t, String a, String b) {
        int i = t.indexOf(a);
        if (i < 0 || t.indexOf(a, i + 1) >= 0) throw new IllegalStateException("no unique anchor for -Dfaber.beliefs: " + a.strip().substring(0, Math.min(60, a.strip().length())));
        return t.substring(0, i) + b + t.substring(i + a.length());
    }
    /** The complete prompt, with the concept, the rules, and the places that must agree with them. */
    static String prompt(String t) {
        if (!on()) return t;
        for (String[] e : EDITS) t = once(t, e[0], e[1]);
        return t;
    }

    /** The words agreed with the researcher on 29 and 30 Dec 2026 (doc/BELIEF-LEDGER.md, 3.1 and 3.2). */
    private static final String CONCEPT = """
### Beliefs: what you hold true

A **belief** is something you hold to be true, about the environment, about people and other agents, or about yourself and your work, and that matters for a goal you pursue: you rely on it when you devise a plan, choose an action, or tell somebody something. Goals and beliefs differ in what puts them right. A goal says how things should be: when they are not so, you act to change them. A belief says how things are: when they are not so, you change the belief. What is true does not depend on which goal you are pursuing.

You know far more than you could write, and most of it needs no record. Record a belief when it is specific to your situation and relevant to a goal or to the plan you follow for it. State it in a plain sentence, with what it rests on: what you perceived, what somebody told you, what you worked out, or what you are only assuming. When you are not sure, say so in the sentence, and why.

Three things need no belief of their own. What you can observe now you already hold true: WORKSPACE keeps it for you, and changes it when it changes. You need not copy it. Write what it means for your work: what you conclude from it, who asked for it, what you mean to do with it. What happened is in the record: it is a fact, and your belief is what you make of it. What somebody asks you to bring about is a goal; what they tell you about how things are is something you may come to believe.

Beliefs change. When something you learn does not fit a belief, revise it, and then check what else rested on it: another belief, a step of a plan, something you have told somebody. What you keep is what you hold true now, not a history of what you used to believe. What is worth keeping, for what you are doing now or for what may come, is your judgement. Hold each thing once: when a belief would say again what another one says, revise that one. Say one thing in each belief: when one part of a sentence changes, the rest may not. When you revise a belief, keep apart what you were told and what you assumed.""";
    private static final String RULES = """
#### Beliefs: recording them, revising them, letting them go

You keep your beliefs in one list, apart from your goals and your plans. The whole list is in view every turn, under BELIEFS, and you can use any belief for any goal. You change it in <belief_changes>:

    [{"belief_id": "<one short word>", "belief": "<one plain sentence>", "because": "<what it rests on, in your own words>"},
     {"belief_id": "<one that no longer matters>", "remove": true}]

Send a belief only when you come to hold it or when something in it changes. The same belief_id replaces the belief. When a belief turns out to be false, revise it: write the sentence as you hold it now, and in "because" what it rests on now. What it rests on is the facts it follows from, not the value it had before.

The plan says what you will do; beliefs say what you take to be so while you do it. An assumption is a belief: say in "because" that you are assuming it. If you assume it for one piece of work only, say so in the sentence. A value you worked out is a belief too: say from what.

When you change the list, read all of it. Every sentence in it must still be true as it stands; correct what is not.""";

    /** Where the prompt speaks of the same things under other names. */
    private static final String[][] EDITS = {
        {"Two ideas, in this order: what you pursue (goals, intentions and plans),\nand what you work with (artifacts). Their technical details come later.",
         "Three ideas, in this order: what you pursue (goals, intentions and plans),\nwhat you hold true (beliefs), and what you work with (artifacts). Their technical details come later."},
        {"goals, intentions and plans; what plans wait for; artifacts, and how they extend your memory.",
         "goals, intentions and plans; beliefs; what plans wait for; artifacts, and how they extend your memory."},
        {"how you record what you pursue, and when to revise it; the actions you",
         "how you record what you pursue and what you hold true, and when to revise them; the actions you"},
        {"The requester's own understanding resolving or changing (what they said",
         "The requester's own understanding of what they want, resolving or changing (what they said"},
        {"How you intend to handle things, including the assumptions you had to make and the contingencies you anticipate, belongs to the plan from the first turn: a plan exists",
         "What the requester tells you about how things are, and not about what they want, is not part of the goal either: it is something you may come to believe. How you intend to handle things, including the contingencies you anticipate, belongs to the plan from the first turn; what you take to be so, including the assumptions you had to make, belongs to your beliefs, described next. A plan exists"},
        {"### Plans, and what they wait for\n",
         CONCEPT + "\n\n### Plans, and what they wait for\n"},
        {"your mental flow state and your intentions say where you are now. Two of",
         "your mental flow state, your intentions and your beliefs say where you are now. Two of"},
        {"holds what you decide to keep: a belief, a preference, a conclusion, anything that should outlive the goal that produced it. You write it,",
         "holds your working material: a list, a draft, a text to quote, anything you want at hand that is not a statement you hold true. What you hold true is not kept there but in your beliefs. You write it,"},
        {"When something you have concluded should outlive the work that produced it, write a note.",
         "When you will need some material again, write a note. When something you have concluded should outlive the work that produced it, keep it as a belief."},
        {"Work that lasts asks for both: notes for what you will need again,",
         "Work that lasts asks for all of them: beliefs for what you hold true, notes for the material you will need again,"},
        {"your mental flow state, your intentions, your notebook, and the record",
         "your mental flow state, your intentions, your beliefs, your notebook, and the record"},
        {"will need beyond the next turn has to be recorded where it persists, in a goal's plan or in a note",
         "will need beyond the next turn has to be recorded where it persists, in a belief, in a goal's plan or in a note"},
        {"Your intentions are the exception: the next block lists them in full every turn.",
         "Your intentions and your beliefs are the exception: the next two blocks list them in full every turn."},
        {"intention may be revised, but not silently abandoned by falling out of\nview.\n",
         "intention may be revised, but not silently abandoned by falling out of\nview.\n\nRight after your intentions comes **BELIEFS**: what you hold true now, each\nbelief with what it rests on (see Beliefs: what you hold true). Like your\nintentions, the whole list is there every turn, so you do not restate it in\nyour MENTAL FLOW STATE. You change it in <belief_changes>.\n"},
        {"turn only. The next turn you have only what you recorded: the\nintentions, the notebook,",
         "turn only. The next turn you have only what you recorded: the\nintentions, your beliefs, the notebook,"},
        {"in the requester's\nown words when their wording matters. A conclusion you derived from it\nis worth recording too, but it does not replace what it came from.",
         "in the requester's\nown words when their wording matters. What it tells you about how things\nare, and what you conclude from it, are beliefs; a conclusion does not\nreplace the data it came from."},
        {"the requester's own understanding (what they said at the start, a later reply, another agent delegating to you, even a concrete date that arrives late) goes in \"goal_description\"",
         "the requester's own understanding of what they want (what they said at the start, a later reply, another agent delegating to you, even a concrete date that arrives late) goes in \"goal_description\""},
        {"and nothing more; your own (how you intend to handle things, your interpretive assumptions, the contingencies you anticipate) goes in \"plan\"",
         "and nothing more; what they tell you about how things are goes in your beliefs; your own (how you intend to handle things, the contingencies you anticipate) goes in \"plan\", and what you assume or work out in your beliefs"},
        {"your computed values go in your plan and in your report.",
         "your computed values are beliefs of yours, and go in your report."},
        {"explain it in \"plan,\" not \"goal_description,\"",
         "record it as a belief, not in \"goal_description,\""},
        {"it resolves, what parameters you're using, and any assumptions you're\nmaking about details the requester left unstated. Resupply \"plan\"",
         "it resolves, what parameters you're using; the assumptions you're\nmaking about details the requester left unstated are beliefs. Resupply \"plan\""},
        {"Whenever you\nrevise \"goal_description\" or \"plan\" for a reason, treat that as a\ndeliberate cue to also check whatever else in the current intention\nwas written",
         "Whenever you\nrevise \"goal_description\", \"plan\" or a belief for a reason, treat that as a\ndeliberate cue to also check whatever else, among your beliefs first and\nthen in the plan, was written"},
        {"itinerary before sending it, and it belongs in \"plan,\" updated\n",
         "itinerary before sending it, and it belongs in your beliefs and in \"plan,\" updated\n"},
        {"restate it explicitly in the new plan text, even once the step that",
         "restate it explicitly in the new plan text, or keep it as a belief, even once the step that"},
        {"### Actions: what you do each turn\n",
         RULES + "\n\n### Actions: what you do each turn\n"},
        {"\"plan\": \"<the working record: what you have established, what you assume, what you lean towards, the next step>\",",
         "\"plan\": \"<the working record: what you lean towards, the next step>\","},
        {"The plan of that goal is the working record, and it is all a later step will see of this one besides your mental flow state: write into it what you will need.",
         "What you establish and what you assume on the way are beliefs. The plan of that goal and your beliefs are the working record, and they are all a later step will see of this one besides your mental flow state: write there what you will need."},
        {"your notes: standing beliefs, something you\n  have concluded or derived that is worth keeping independent of any\n  goal or plan you are pursuing, and independent",
         "your notes: working material that you\n  want at hand (a list, a draft, a text to quote), independent of any\n  goal or plan you are pursuing, and independent"},
        {"drops a note you no longer consider\n  true or useful. Use it",
         "drops a note you no longer consider\n  useful. What you hold true goes in your beliefs. Use it"},
        {"worth doing the same way you would any other standing belief, so",
         "worth doing, so"},
        {"[every goal recognized or updated this turn, [] if none — see above]\n</intention_changes>\n",
         "[every goal recognized or updated this turn, [] if none — see above]\n</intention_changes>\n\n<belief_changes>\n[every belief recorded, revised or removed this turn; leave the whole block out if there is none]\n</belief_changes>\n"},
        {"record, retrieve, and drop your own standing beliefs — content you have concluded or derived that is worth keeping independent of any specific goal or plan",
         "record, retrieve, and drop your own working notes — material you want at hand, independent of any specific goal or plan"}
    };
}

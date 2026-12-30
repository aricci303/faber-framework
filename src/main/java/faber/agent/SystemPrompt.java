package faber.agent;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** The system prompt of every agent: one text, a resource of the code (system-prompt.md), with ONE declared variant: the flat notebook, which is the DEFAULT and replaces the paragraphs that describe the Notebook. With -Dfaber.notebook=off the text is the resource, byte for byte (the control). */
public final class SystemPrompt {
    private SystemPrompt() {}

    public static final String TEXT = text();

    /** The milestone prompt as it is (its refinements are built in); with -Dfaber.prompt=v0.23 the previous prompt, with the load-time variants of its switches. */
    private static String text() {
        Milestone.refuseSwitchesAgainstTheMilestone();
        String t = Milestone.legacy() ? variant(load("/faber/agent/system-prompt-v0.23.md")) : load(Triggers.on() ? "/faber/agent/system-prompt-triggers.md" : Attention.on() ? "/faber/agent/system-prompt.md" : "/faber/agent/system-prompt-m1.md");
        t = Closing.apply(t);          // 0.44.0, opt-in: with the switch off nothing changes
        return Beliefs.prompt(faber.environment.EpisodesArtifact.front() ? front(t) : faber.environment.EpisodesArtifact.on() ? t + episodes() : t);          // the extension: with the switch off the prompt is byte for byte the milestone's
    }

    private static String once(String t, String a, String b) {
        int i = t.indexOf(a);
        if (i < 0 || t.indexOf(a, i + 1) >= 0) throw new IllegalStateException("the prompt of the milestone has no unique anchor for -Dfaber.episodes=front: " + a.strip().substring(0, Math.min(60, a.strip().length())));
        return t.substring(0, i) + b + t.substring(i + a.length());
    }

    /** The extension announced in the body (-Dfaber.episodes=front): the same artifact and the same rule as `episodes()`, but the prompt says "four" where it said "three", the record is among the standing equipment, a conceptual subsection on memory follows "Working with artifacts", the mechanism is in Rules and details, and the manual joins the others at the end. */
    private static String front(String t) {
        t = once(t, "technical detail: goals, intentions and plans; what plans wait for; artifacts. Then **what", "technical detail: goals, intentions and plans; what plans wait for; artifacts, and how they extend your memory. Then **what");
        t = once(t, "how you keep your mental flow state and what to record of what arrives;", "how you keep your mental flow state, what to record of what arrives and how to read the record of the past;");
        t = once(t, "manuals of your three standard artifacts close the prompt.", "manuals of your four standard artifacts close the prompt.");
        t = once(t, "see below for how to get the rest when you actually need it. The three\nstandard types", "see below for how to get the rest when you actually need it. The four\nstandard types");
        t = once(t, "Three artifacts are always there, your standing equipment:\n", "Four artifacts are always there, your standing equipment:\n");
        t = once(t, "observing it); and\n**notebook-01**", "observing it);\n**notebook-01**");
        t = once(t, "**notebook-01**, your notes (part of your mind, always in view in WORKSPACE). Their manuals close this prompt.",
                "**notebook-01**, your notes (part of your mind, always in view in WORKSPACE); and **episodes-01**, the record of what happened to you, kept by the harness (you read it and never write it; what it covers is in view in WORKSPACE). Their manuals close this prompt. How notebook-01 and episodes-01 extend your memory is the next subsection.");
        t = once(t, "### Your seed goal, and where what you need comes from\n", MEMORY_CONCEPT + "### Your seed goal, and where what you need comes from\n");
        t = once(t, "- **Your own record**: your mental flow state, your intentions, your notebook\n  (a fresh instance of you starts with an empty notebook).",
                "- **Your own record**: your mental flow state, your intentions, your notebook, and the record of what happened to you (episodes-01)\n  (a fresh instance of you starts with an empty notebook and an empty record).");
        t = once(t, "### Intention changes: recording what you pursue\n", (faber.environment.EpisodesArtifact.whole() ? once(once(MEMORY_RULES, "It keeps excerpts of at most 300 characters, not what artifacts hold, and none of your reasoning.", WHOLE_WORDS), "it also lists the messages and signals that arrived while the goal was open (", "it also lists the messages and signals that were in view when the goal was opened, and those that arrived while it was open (") : MEMORY_RULES) + "### Intention changes: recording what you pursue\n");
        t = once(t, "The three artifacts you are always spawned with — workspace-01,\nalarm-01, notebook-01 — work differently", "The four artifacts you are always spawned with — workspace-01,\nalarm-01, notebook-01, episodes-01 — work differently");
        t = once(t, "says so, and you cannot stop observing it). The three:", "says so, and you cannot stop observing it). The four:");
        t = once(t, "everything else — not as a place to log what you are currently doing.\n",
                "everything else — not as a place to log what you are currently doing.\n- episodes-01 (Episodes) — the record of what happened to you, written by the harness: you read it\n  with its operations and never write it. It is part of what you are, not of the environment: you do not FOCUS it, and its coverage\n  is in view in every turn, in WORKSPACE, as the property coverage. How to use it is in How artifacts extend your memory and in Reading the record of the past.\n");
        t = once(t, "Below: the manuals for the three artifacts you are always spawned with — workspace-01, alarm-01, notebook-01 — given", "Below: the manuals for the four artifacts you are always spawned with — workspace-01, alarm-01, notebook-01, episodes-01 — given");
        return t + "\n" + faber.environment.EpisodesArtifact.manual().toJson() + "\n";
    }

    private static final String MEMORY_CONCEPT = """
### How artifacts extend your memory

What you carry from turn to turn is limited: your mental flow state and your intentions say where you are now. Two of your standing artifacts extend what you can remember, each for a different kind of knowledge.

- **notebook-01** holds what you decide to keep: a belief, a preference, a conclusion, anything that should outlive the goal that produced it. You write it, you can correct or retract it, and its notes are in view every turn.
- **episodes-01** holds what happened to you: what you were told and when, what you sent, which operations you invoked and what came back, the goals you opened and closed and why, the triggers you set. The harness writes it, from facts, as things happen; you cannot write or change it, and it holds none of your own reasoning. It is not in view: you read it by invoking its operations. What it spans, and what it does not keep, is in view every turn as its coverage.
- **The other artifacts** hold their own current state. For what an artifact holds now, ask that artifact: the record keeps excerpts of what it returned, not what it holds.

Use each for what it is for. When something you have concluded should outlive the work that produced it, write a note. When you are asked about the past, or need to know what you did, what you were told, why you closed something or in what order things happened, read the record. Do not answer from what is in front of you alone, and do not answer from your sense of what must have happened: your memory of why or when something happened is not the record, and a question about why, when or what exactly was said is a reason to read it even when you think you remember. Something missing from what you see now is not evidence that it did not happen. Inside the coverage of the record, a fact that is not in it did not happen through your own channels; outside the coverage the record cannot say, and you say so. Reading it is an ordinary operation: it ends in a percept you act on.

Work that lasts asks for both: notes for what you will need again, the record for what you will be asked about. The record reaches back only as far as its coverage says; do not assume it goes further.

""";

    private static final String MEMORY_RULES = """
### Reading the record of the past

episodes-01 keeps, as facts the harness wrote, what you were told (with when), what you sent, the operations you invoked and what came back, the goals you opened and closed with their reasons, and the triggers you set. It keeps excerpts of at most 300 characters, not what artifacts hold, and none of your reasoning. It is grouped in episodes: one for each goal, and one for a message or signal that opened none. You do not FOCUS it: you invoke its operations like any other, and the result arrives as a percept (its manual closes this prompt).

- `recall`: the timeline, one digest line per episode, oldest first, with the day and time of each and how long ago. Start here when you do not yet know which part of the past matters.
- `read_episode(id)`: the facts of one episode, in order; for the episode of a goal it also lists the messages and signals that arrived while the goal was open (they belong to other episodes).
- `query_episodes(kind, goal, artifact, text, limit)`: the facts that match, newest first. Use it when you know what you look for.

Two cautions. A result narrowed by kind or text shows only what matched, and says which facts of the same scope it left out: a result with no message from the person in it, because you asked for the kind said (your own messages), does not mean there was none; ask for the other kind, or read the episode. And what you were told and what you did are different facts: to answer why something was or was not done, read the words of the person and the closing of the goal, not only what you sent.

""";

    private static final String WHOLE_WORDS = "It keeps whole what was said to you and what you said or wrote yourself: messages, the arguments of your operations, what your goals say and how they closed. Of what came back from an operation it keeps the first 300 characters; it does not keep what artifacts hold, nor your reasoning. A long list shows long texts cut: the cut is only in what is shown, it says so, and says which episode to read for the whole text.";

    /** The extension (-Dfaber.episodes=on): one general rule and the manual of the record, appended; nothing of the milestone prompt changes. Draft wording (design note, section 6). */
    private static String episodes() {
        return """


# The record of the past

episodes-01 (Episodes) is the record of what happened to you, kept by the harness and not by you: what you were told, what you sent, what you invoked and what came back, the goals you opened and closed and why, the triggers you set. You can read it and never write it, and its coverage (what time it spans, how many episodes it holds, what it does not keep) is in view in WORKSPACE in every turn, as the property coverage. You do not FOCUS it.

When you are asked about the past, or you need to know what you did, what you were told or why you closed something, do not answer from what is in front of you alone: recall the timeline, read the episode that matters, or look at the artifact that holds the fact. Something missing from what you see now is not evidence that it did not happen; inside the coverage of the record, something that is not in it did not happen through your own channels. A question about the past is an ordinary reason to invoke an operation: it ends, like any operation, in a percept you act on.

Its manual:

""" + faber.environment.EpisodesArtifact.manual().toJson() + "\n";
    }

    private static final String FLAT_NOTEBOOK_ENTRY = """
- notebook-01 (Notebook) — your notes: standing beliefs, something you
  have concluded or derived that is worth keeping independent of any
  goal or plan you are pursuing, and independent of your own narration
  of what you are doing right now — that is what MENTAL FLOW STATE is
  for, and it does not persist the way a note does. The notebook is part
  of your mind, not of the environment: you do not FOCUS it, and its
  notes are in view in every turn, in WORKSPACE, as one text (the
  property notes): the active notes in full, with when each was written
  and what arrived in that turn, the characters used of a budget, and a
  one-line gist of each archived note. write_note(key, content, gist)
  records a note or replaces the one under that key (the gist is
  optional there). When the budget is full, archive_note(key, gist)
  takes a note out of view and keeps its gist as the cue to recall it (a
  gist is required if the note has none), and recall_note(key) brings it
  back. read_note(key) returns a note's content without changing what is
  in view, and retract_note(key) drops a note you no longer consider
  true or useful. Use it for content you want to survive independent of
  everything else — not as a place to log what you are currently doing.""";

    private static final String CLOSING_REASON_PARAGRAPH = """

When you close a goal as "dropped", add a "reason" to the same entry, in
a short phrase of your own: why it is dropped (the person withdrew it,
it can no longer be achieved, something else replaced it). The reason is
what a later turn needs to know whether what the goal said still holds.
The harness keeps it with the goal's record: in the turn after you close
a goal, ONGOING INTENTIONS says that it was closed and why ("Closed in
your last turn"), and the "Already resolved this session" line keeps the
status and the reason beside the goal.""";

    private static String closingReason(String t) {
        if (!ClosingReason.on()) return t;
        String a = "A maintenance goal has no terminal state to reach, so \"achieved\" is never a legitimate way to close one: only \"dropped\", when a standing watch is genuinely called off.";
        if (t.indexOf(a) < 0 || t.indexOf(a) != t.lastIndexOf(a)) throw new IllegalStateException("the closing reason variant: the paragraph on maintenance goals was not found exactly once");
        return t.replace(a, a + CLOSING_REASON_PARAGRAPH);
    }

    private static String variant(String t) { return faber.agent.TimedWait.apply(faber.agent.IdleTurn.apply(closingReason(notebookVariant(t)))); }

    private static String notebookVariant(String t) {
        if (!faber.environment.NotebookArtifact.flat()) return t;
        String a1 = "**notebook-01**, your notes. Their manuals close this prompt.";
        if (t.indexOf(a1) < 0 || t.indexOf(a1) != t.lastIndexOf(a1)) throw new IllegalStateException("the flat notebook variant: the sentence on the standing artifacts was not found exactly once");
        t = t.replace(a1, "**notebook-01**, your notes (part of your mind, always in view in WORKSPACE). Their manuals close this prompt.");
        String start = "- notebook-01 (Notebook) — write_note(key, content) and retract_note(key)", end = "Like workspace-01 and alarm-01, this follows the ordinary FOCUS rule.";
        int i = t.indexOf(start), j = t.indexOf(end);
        if (i < 0 || j < i || i != t.lastIndexOf(start) || j != t.lastIndexOf(end)) throw new IllegalStateException("the flat notebook variant: the notebook entry was not found exactly once");
        return t.substring(0, i) + FLAT_NOTEBOOK_ENTRY + t.substring(j + end.length());
    }

    /** The artifact types that are the agent's standing equipment: the prompt teaches what they are for, so the context does not repeat their function. */
    public static final java.util.Set<String> STANDARD_TYPES = java.util.Set.of("Alarm", "Notebook", "Workspace", "Episodes");

    /** For the log: the size of the prompt and the first bytes of its SHA-256, which name it. */
    public static String fingerprint() {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(TEXT.getBytes(StandardCharsets.UTF_8)); StringBuilder b = new StringBuilder();
            for (int i = 0; i < 6; i++) b.append(String.format("%02x", d[i]));
            return TEXT.length() + " chars, sha256 " + b;
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static String load(String resource) {
        try (var in = SystemPrompt.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("the system prompt resource " + resource + " is missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
}

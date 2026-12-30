package faber.environment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * A general-purpose belief store — the fourth standard artifact,
 * completing a natural quartet alongside UserConsole (communication),
 * WorkspaceArtifact (lifecycle), and Alarm (time): this one is memory.
 *
 * None of the three existing persistence mechanisms fit this role.
 * GoalLedger and ONGOING INTENTIONS are both tied to the goal-commitment
 * structure — desires and plans, not beliefs. Belief-mapped observable
 * properties elsewhere (inbox_count, fired_alarms, last_request) are
 * all artifact-owned: the artifact's own logic decides the true value,
 * and the agent can only read it. A mental note is the opposite —
 * agent-declared, agent-owned, and — crucially — agent-retractable.
 * Nothing else in this architecture currently lets an agent deliberately
 * say "this no longer applies, drop it"; retract_note is the first
 * place that becomes possible.
 *
 * Follows the same lightweight-property/full-detail-operation split
 * already used for EmailArtifact.inbox_count/list_emails and
 * AlarmArtifact.fired_alarms/list_fired_alarms: the "notes" property
 * shows only the current set of keys, cheaply, always current, so an
 * agent never loses track of *having* notes even across a long gap —
 * exactly the manuals/last_request lesson applied here. Full content
 * is deliberately not always shown in full, unlike a manual: unlike an
 * operation signature, a note's relevance genuinely varies by cycle,
 * and read_note(key) is a legitimate deliberate epistemic act, not
 * something an agent needs unconditionally to be able to act at all.
 */
public final class NotebookArtifact extends Artifact {

	public static final String type = "Notebook";

    // Artifact.invoke() now guarantees doOperation() is never called concurrently for a given
    // instance — every artifact is a monitor, matching real A&A/CArtAgO semantics — so a plain,
    // unsynchronized map here is genuinely safe: no artifact-specific locking is needed, or should
    // be added, since the guarantee already comes from the base class, uniformly, for every artifact.
    private final Map<String, String> notes = new LinkedHashMap<>();

    public static boolean safeMode() { return Boolean.getBoolean("faber.notebook.safe"); }

    private final Map<String, String> previous = new LinkedHashMap<>();   // one level of history per key, for restore_note (safe mode)


    public NotebookArtifact(String id, Workspace workspace) {
        super(id, type, workspace);
        if (flat()) putObsPropertyQuietly("notes", renderNotes());
    }

    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    // The FLAT notebook (-Dfaber.notebook=flat). The notes are the agent's own mind, not the environment: ONE flat text property, `notes`, is in view in every turn (the agent always observes its notebook, with no
    // percept: only the agent changes its notes, so announcing the change would only wake it), the way flat text in an observable property was found to be read at any size where retrieval on demand was not.
    // Three tiers: ACTIVE (in full, in view, within a budget of characters), ARCHIVED (out of view, but a one-line GIST stays in view as the cue to recall it), and retracted (gone).
    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    /** The flat notebook is the DEFAULT (0.18.0); -Dfaber.notebook=off gives the current notebook back: the control, the one the references of the research build are checked with. */
    public static boolean flat() { return !"off".equals(System.getProperty("faber.notebook")); }
    public static int budget() { return Integer.getInteger("faber.notebook.budget", 4000); }
    public static final int GIST_MAX = 140;

    private static final class Note { String content, gist = "", writtenAt, origin = "", archivedAt; boolean archived; }
    private final Map<String, Note> flatNotes = new LinkedHashMap<>();

    private static String stamp() { return faber.agent.Clock.stamp(java.time.Instant.now()); }

    private int activeChars() { int n = 0; for (Note x : flatNotes.values()) if (!x.archived) n += x.content.length(); return n; }

    /** The flat text of the `notes` property: the active notes in full, a gist of each archived one. */
    public synchronized String renderNotes() {
        if (flatNotes.isEmpty()) return "no notes yet (0 of " + budget() + " characters used)";
        int active = 0, archived = 0; for (Note x : flatNotes.values()) if (x.archived) archived++; else active++;
        StringBuilder sb = new StringBuilder("ACTIVE: " + active + (active == 1 ? " note, " : " notes, ") + activeChars() + " of " + budget() + " characters used");
        for (var e : flatNotes.entrySet()) {
            Note x = e.getValue(); if (x.archived) continue;
            sb.append("\n[").append(e.getKey()).append("] (written ").append(x.writtenAt).append(x.origin.isEmpty() ? "" : ", in the turn " + x.origin).append(") ").append(x.content);
        }
        if (archived > 0) {
            sb.append("\nARCHIVED (out of view; recall_note(key) brings one back, read_note(key) reads it):");
            for (var e : flatNotes.entrySet()) { Note x = e.getValue(); if (x.archived) sb.append("\n[").append(e.getKey()).append("] ").append(x.gist).append(" (archived ").append(x.archivedAt).append(")"); }
        }
        return sb.toString();
    }

    private List<Object> flatOperation(String op, JSONObject params) {
        List<Object> result = List.of();
        switch (op) {
            case "write_note": {
                String key = params.getString("key").trim(), content = params.getString("content"), gist = params.optString("gist", "").trim();
                if (key.isEmpty()) throw new IllegalArgumentException("a note needs a key");
                if (gist.length() > GIST_MAX) throw new IllegalArgumentException("the gist is one line of at most " + GIST_MAX + " characters (yours has " + gist.length() + ")");
                Note old = flatNotes.get(key);
                int used = activeChars() - (old != null && !old.archived ? old.content.length() : 0) + content.length();
                if (used > budget()) throw new IllegalArgumentException("the active notes would use " + used + " of " + budget() + " characters (this note is " + content.length() + "): archive_note(key, gist) or retract_note(key) something first");
                Note n = new Note(); n.content = content; n.gist = gist.isEmpty() ? (old != null ? old.gist : "") : gist; n.writtenAt = stamp(); n.origin = params.optString("_source", "");
                flatNotes.put(key, n);
                break;
            }
            case "archive_note": {
                String key = params.getString("key").trim(); Note n = flatNotes.get(key);
                if (n == null) throw new IllegalArgumentException("no such note: " + key);
                if (n.archived) throw new IllegalArgumentException("already archived: " + key);
                String gist = params.optString("gist", "").trim(); if (gist.isEmpty()) gist = n.gist;
                if (gist.isEmpty()) throw new IllegalArgumentException("an archived note keeps a one-line gist in view as the cue to recall it: give gist (at most " + GIST_MAX + " characters)");
                if (gist.length() > GIST_MAX) throw new IllegalArgumentException("the gist is one line of at most " + GIST_MAX + " characters (yours has " + gist.length() + ")");
                n.gist = gist; n.archived = true; n.archivedAt = stamp();
                break;
            }
            case "recall_note": {
                String key = params.getString("key").trim(); Note n = flatNotes.get(key);
                if (n == null) throw new IllegalArgumentException("no such note: " + key);
                if (n.archived) {
                    if (activeChars() + n.content.length() > budget()) throw new IllegalArgumentException("the active notes would use " + (activeChars() + n.content.length()) + " of " + budget() + " characters: archive_note(key, gist) or retract_note(key) something else first");
                    n.archived = false; n.archivedAt = null;
                }
                result = List.of(n.content);
                break;
            }
            case "read_note": {
                String key = params.getString("key").trim(); Note n = flatNotes.get(key);
                if (n == null) throw new IllegalArgumentException("no such note: " + key);
                result = List.of(n.content);
                break;
            }
            case "retract_note": {
                String key = params.getString("key").trim();
                if (flatNotes.remove(key) == null) throw new IllegalArgumentException("no such note: " + key);
                break;
            }
            default: throw new IllegalArgumentException("unknown operation: " + op);
        }
        putObsPropertyQuietly("notes", renderNotes());          // in view in the next turn: no percept, no echo of what the agent did itself
        return result;
    }

    private static Manual flatManual() {
        List<Manual.Operation> ops = new java.util.ArrayList<>();
        ops.add(new Manual.Operation("write_note(key, content, gist)",
                "record a note under the key and put it in view: it creates the note or REPLACES the one under that key, so include everything you want to keep. The gist is optional here: one line of at most " + GIST_MAX
                + " characters, the cue that stays in view if the note is archived. Fails if the active notes would exceed the budget of characters", List.of()));
        ops.add(new Manual.Operation("archive_note(key, gist)",
                "take an active note out of view, keeping its gist in view as the cue to recall it; the gist is required if the note has none (at most " + GIST_MAX + " characters). The note is not lost: recall_note or read_note brings it back", List.of()));
        ops.add(new Manual.Operation("recall_note(key)", "bring an archived note back into view; fails if the active notes would exceed the budget",
                List.of(new Manual.Param("content", "the note's full content"))));
        ops.add(new Manual.Operation("read_note(key)", "retrieve a note's full content, active or archived, without changing what is in view; fails if the key doesn't exist",
                List.of(new Manual.Param("content", "the note's full content"))));
        ops.add(new Manual.Operation("retract_note(key)", "drop a note you no longer consider true or useful, active or archived; fails if the key doesn't exist", List.of()));
        return new Manual(NotebookArtifact.type,
                faber.agent.Beliefs.on() ? "your own working notes, in view in every turn — material you want at hand, independent of any specific goal or plan" : "your own standing beliefs, in view in every turn — content you have concluded or derived that is worth keeping independent of any specific goal or plan",
                null, null,
                List.of(new Manual.Param("notes", "ONE flat text, always in view in your WORKSPACE: the active notes in full (each with when it was written and, if something arrived in that turn, what), "
                        + "the characters used of the budget, and a one-line gist of each archived note")),
                List.of(), ops, null);
    }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        if (flat()) return flatOperation(operationName, params);
        switch (operationName) {
            case "write_note": {
                String key = params.getString("key");
                String content = params.getString("content");
                JSONArray oldKeys = currentKeys();
                String replaced = notes.put(key, content);
                notifyObsPropertyChanged("notes", oldKeys, currentKeys());
                if (!safeMode()) return List.of();
                if (replaced == null) return List.of("created '" + key + "' (" + content.length() + " chars)");
                previous.put(key, replaced);
                String msg = "replaced '" + key + "': " + replaced.length() + " chars -> " + content.length() + " chars";
                if (content.length() < replaced.length() / 2)
                    msg += ". WARNING: the new content is less than half the length of what it replaced. If you meant to ADD to the note, use append_note; "
                         + "restore_note('" + key + "') brings the previous version back";
                return List.of(msg);
            }
            case "append_note": {
                if (!safeMode()) throw new IllegalArgumentException("unknown operation: append_note");
                String key = params.getString("key");
                String content = params.getString("content");
                JSONArray oldKeys = currentKeys();
                String old = notes.get(key);
                if (old != null) previous.put(key, old);
                notes.put(key, old == null ? content : old + "\n" + content);
                notifyObsPropertyChanged("notes", oldKeys, currentKeys());
                return List.of((old == null ? "created '" : "appended to '") + key + "' (now " + notes.get(key).length() + " chars)");
            }
            case "restore_note": {
                if (!safeMode()) throw new IllegalArgumentException("unknown operation: restore_note");
                String key = params.getString("key");
                String prev = previous.get(key);
                if (prev == null) throw new IllegalArgumentException("no previous version of: " + key);
                JSONArray oldKeys = currentKeys();
                String current = notes.put(key, prev);
                if (current != null) previous.put(key, current); else previous.remove(key);   // restoring twice swaps back
                notifyObsPropertyChanged("notes", oldKeys, currentKeys());
                return List.of("restored '" + key + "' (" + prev.length() + " chars)");
            }
            case "retract_note": {
                String key = params.getString("key");
                if (!notes.containsKey(key)) {
                    throw new IllegalArgumentException("no such note: " + key);
                }
                JSONArray oldKeys = currentKeys();
                String removed = notes.remove(key);
                if (safeMode() && removed != null) previous.put(key, removed);   // a retracted note can be restored
                notifyObsPropertyChanged("notes", oldKeys, currentKeys());
                return List.of();
            }
            case "read_note": {
                String key = params.getString("key");
                if (!notes.containsKey(key)) {
                    throw new IllegalArgumentException("no such note: " + key);
                }
                return List.of(notes.get(key));
            }
            default:
                throw new IllegalArgumentException("unknown operation: " + operationName);
        }
    }

    /** Read-only snapshot for scenario drivers and result dumps; not an agent operation. */
    public synchronized Map<String, String> dump() {
        if (!flat()) return new LinkedHashMap<>(notes);
        Map<String, String> m = new LinkedHashMap<>(); for (var e : flatNotes.entrySet()) m.put(e.getKey(), e.getValue().content); return m;
    }

    private JSONArray currentKeys() {
        return new JSONArray(List.copyOf(notes.keySet()));
    }

    public static Manual manual() {
        if (flat()) return flatManual();
        boolean safe = safeMode();
        List<Manual.Operation> ops = new java.util.ArrayList<>();
        ops.add(new Manual.Operation("write_note(key, content)",
                safe ? "record a note under the given key. If the key already exists its content is REPLACED, not added to: include everything you want to keep. "
                       + "The result says what was replaced, and warns if the new content is much shorter"
                     : "record a note under the given key, creating it or overwriting an existing one",
                safe ? List.of(new Manual.Param("result", "what was created or replaced, with sizes")) : List.of()));
        if (safe) {
            ops.add(new Manual.Operation("append_note(key, content)", "add content to the end of an existing note (or create it), keeping what is already there",
                    List.of(new Manual.Param("result", "the note's new size"))));
            ops.add(new Manual.Operation("restore_note(key)", "bring back the previous version of a note that was replaced or retracted (restoring twice swaps back)",
                    List.of(new Manual.Param("result", "confirmation"))));
        }
        ops.add(new Manual.Operation("retract_note(key)",
                safe ? "drop a note you no longer consider useful or true; fails if the key doesn't exist. It can still be brought back with restore_note"
                     : "drop a note you no longer consider useful or true; fails if the key doesn't exist",
                List.of()));
        ops.add(new Manual.Operation("read_note(key)",
                "retrieve the full content of a specific note; fails if the key doesn't exist",
                List.of(new Manual.Param("content", "the note's full content"))));
        return new Manual(
                NotebookArtifact.type,
                "record, retrieve, and drop your own standing beliefs — content you have "
                + "concluded or derived that is worth keeping independent of any specific goal or plan",
                null, null,
                List.of(new Manual.Param("notes",
                        "the current set of keys you hold a note under — not their content; "
                        + "use read_note to retrieve a specific one")),
                List.of(),
                ops,
                null
        );
    }
}

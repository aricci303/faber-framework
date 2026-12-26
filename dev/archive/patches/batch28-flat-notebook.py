"""0.16.0: the flat notebook behind -Dfaber.notebook=flat. stageN1 (NotebookArtifact: tiers, budget, gist rule, flat text property, manual), stageN2 (Agent observes the notebook at init; the architecture stamps what arrived in the turn of a write_note in a COPY of the parameters and refuses to stop observing the notebook; SystemPrompt: the one declared variant), stageN4 (the [notebook] guard, the SC6 batch). The golden checks NotebookFlatCheck and NotebookScenario6Check are in verify/src/golden."""

# ---- stageN1
J='/home/claude/work/clean/src/main/java/faber/environment/NotebookArtifact.java'
t=open(J,encoding='utf-8').read()
def one(old,new,l):
    global t; assert t.count(old)==1,(l,t.count(old)); t=t.replace(old,new)
one('''    public NotebookArtifact(String id, Workspace workspace) {
        super(id, type, workspace);
    }
''','''    public NotebookArtifact(String id, Workspace workspace) {
        super(id, type, workspace);
        if (flat()) putObsPropertyQuietly("notes", renderNotes());
    }

    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    // The FLAT notebook (-Dfaber.notebook=flat). The notes are the agent's own mind, not the environment: ONE flat text property, `notes`, is in view in every turn (the agent always observes its notebook, with no
    // percept: only the agent changes its notes, so announcing the change would only wake it), the way flat text in an observable property was found to be read at any size where retrieval on demand was not.
    // Three tiers: ACTIVE (in full, in view, within a budget of characters), ARCHIVED (out of view, but a one-line GIST stays in view as the cue to recall it), and retracted (gone).
    // ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
    public static boolean flat() { return "flat".equals(System.getProperty("faber.notebook")); }
    public static int budget() { return Integer.getInteger("faber.notebook.budget", 4000); }
    public static final int GIST_MAX = 140;

    private static final class Note { String content, gist = "", writtenAt, origin = "", archivedAt; boolean archived; }
    private final Map<String, Note> flatNotes = new LinkedHashMap<>();

    private static String hms() { return java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss").withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.now()); }

    private int activeChars() { int n = 0; for (Note x : flatNotes.values()) if (!x.archived) n += x.content.length(); return n; }

    /** The flat text of the `notes` property: the active notes in full, a gist of each archived one. */
    public synchronized String renderNotes() {
        if (flatNotes.isEmpty()) return "no notes yet (0 of " + budget() + " characters used)";
        int active = 0, archived = 0; for (Note x : flatNotes.values()) if (x.archived) archived++; else active++;
        StringBuilder sb = new StringBuilder("ACTIVE: " + active + (active == 1 ? " note, " : " notes, ") + activeChars() + " of " + budget() + " characters used");
        for (var e : flatNotes.entrySet()) {
            Note x = e.getValue(); if (x.archived) continue;
            sb.append("\\n[").append(e.getKey()).append("] (written ").append(x.writtenAt).append(x.origin.isEmpty() ? "" : ", in the turn " + x.origin).append(") ").append(x.content);
        }
        if (archived > 0) {
            sb.append("\\nARCHIVED (out of view; recall_note(key) brings one back, read_note(key) reads it):");
            for (var e : flatNotes.entrySet()) { Note x = e.getValue(); if (x.archived) sb.append("\\n[").append(e.getKey()).append("] ").append(x.gist).append(" (archived ").append(x.archivedAt).append(")"); }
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
                Note n = new Note(); n.content = content; n.gist = gist.isEmpty() ? (old != null ? old.gist : "") : gist; n.writtenAt = hms(); n.origin = params.optString("_origin", "");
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
                n.gist = gist; n.archived = true; n.archivedAt = hms();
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
                "your own standing beliefs, in view in every turn — content you have concluded or derived that is worth keeping independent of any specific goal or plan",
                null, null,
                List.of(new Manual.Param("notes", "ONE flat text, always in view in your WORKSPACE: the active notes in full (each with when it was written and, if something arrived in that turn, what), "
                        + "the characters used of the budget, and a one-line gist of each archived note")),
                List.of(), ops, null);
    }
''','ctor and flat tier')
one('''    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        switch (operationName) {''','''    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        if (flat()) return flatOperation(operationName, params);
        switch (operationName) {''','dispatch')
one('''    public synchronized Map<String, String> dump() { return new LinkedHashMap<>(notes); }''','''    public synchronized Map<String, String> dump() {
        if (!flat()) return new LinkedHashMap<>(notes);
        Map<String, String> m = new LinkedHashMap<>(); for (var e : flatNotes.entrySet()) m.put(e.getKey(), e.getValue().content); return m;
    }''','dump')
one('''    public static Manual manual() {
        boolean safe = safeMode();''','''    public static Manual manual() {
        if (flat()) return flatManual();
        boolean safe = safeMode();''','manual')
open(J,'w',encoding='utf-8').write(t)
print("the flat notebook written")


# ---- stageN2
J='/home/claude/work/clean/src/main/java/faber/agent/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# ---- Agent: the flat notebook is always observed (it is the agent's own mind), with no percept
a=rd(J+'Agent.java')
a=one(a,"\t\tagentArch.init(workspace);\n\t\tworkspace.join(this);\n\t}","\t\tagentArch.init(workspace);\n\t\tworkspace.join(this);\n\t\t// The flat notebook is the agent's own mind, not the environment: always in view (WORKSPACE shows its `notes` property in every turn). Observing it publishes nothing, and the notebook changes its property quietly.\n\t\tif (faber.environment.NotebookArtifact.flat() && workspace.instanceOf(\"notebook-01\") != null) workspace.startObserving(this, \"notebook-01\");\n\t}",'init')
wr(J+'Agent.java',a)
# ---- the architecture: the origin stamp, the refusal to stop observing the notebook
b=rd(J+'AgentArchitecture.java')
b=one(b,"\t\t\t\ttarget.invoke(agent, operation, args, correlationId); // publishes operation_started itself, synchronously","\t\t\t\ttarget.invoke(agent, operation, stamped(target, operation, args), correlationId); // publishes operation_started itself, synchronously",'invoke')
b=one(b,"\t\t\tcase STOP_OBSERVING: {\n\t\t\t\tString artifactId = content.getString(\"artifact_id\");\n","\t\t\tcase STOP_OBSERVING: {\n\t\t\t\tString artifactId = content.getString(\"artifact_id\");\n\t\t\t\tif (faber.environment.NotebookArtifact.flat() && \"notebook-01\".equals(artifactId)) { actDescriptions.add(\"stop_observing notebook-01 refused - reason: your notebook is part of your mind: it is always in view\"); break; }\n",'stop')
b=one(b,"\t/** A held start or completion that a PENDING TRIGGER of the agent is waiting for","""\t/** What the harness KNOWS of where a note comes from: the signals that arrived in the turn in which the agent wrote it (a fact, not an inference of the agent's). Only for the flat notebook's write_note, and only in a COPY of the
\t *  parameters, so that the agent never sees a harness key in its own record. */
\tprivate JSONObject stamped(Artifact target, String operation, JSONObject args) {
\t\tif (!(faber.environment.NotebookArtifact.flat() && target instanceof faber.environment.NotebookArtifact && operation.equals("write_note"))) return args;
\t\tList<String> parts = new java.util.ArrayList<>();
\t\tfor (Percept p : currentPercepts) if (p.signalName != null && p.artifactId != null && parts.size() < 2) parts.add("a " + p.signalName + " signal from " + p.artifactId + " arrived (" + Clock.time(p.timestamp) + ")");
\t\tif (parts.isEmpty()) return args;
\t\tJSONObject copy = new JSONObject(args.toString()); copy.put("_origin", String.join("; ", parts)); return copy;
\t}

\t/** A held start or completion that a PENDING TRIGGER of the agent is waiting for""",'stamped')
wr(J+'AgentArchitecture.java',b)
# ---- the prompt: one declared variant (the flat notebook), byte-identical to the text when the switch is off
s=rd(J+'SystemPrompt.java')
s=one(s,"/** The system prompt of every agent: one text, a resource of the code (system-prompt.md), with no overlays and no variants. */","/** The system prompt of every agent: one text, a resource of the code (system-prompt.md), with ONE declared variant: the flat notebook (-Dfaber.notebook=flat), which replaces the paragraphs that describe the Notebook. With the switch off the text is the resource, byte for byte. */",'doc')
s=one(s,'    public static final String TEXT = load("/faber/agent/system-prompt.md");','''    public static final String TEXT = variant(load("/faber/agent/system-prompt.md"));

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

    private static String variant(String t) {
        if (!faber.environment.NotebookArtifact.flat()) return t;
        String a1 = "**notebook-01**, your notes. Their manuals close this prompt.";
        if (t.indexOf(a1) < 0 || t.indexOf(a1) != t.lastIndexOf(a1)) throw new IllegalStateException("the flat notebook variant: the sentence on the standing artifacts was not found exactly once");
        t = t.replace(a1, "**notebook-01**, your notes (part of your mind, always in view in WORKSPACE). Their manuals close this prompt.");
        String start = "- notebook-01 (Notebook) — write_note(key, content) and retract_note(key)", end = "Like workspace-01 and alarm-01, this follows the ordinary FOCUS rule.";
        int i = t.indexOf(start), j = t.indexOf(end);
        if (i < 0 || j < i || i != t.lastIndexOf(start) || j != t.lastIndexOf(end)) throw new IllegalStateException("the flat notebook variant: the notebook entry was not found exactly once");
        return t.substring(0, i) + FLAT_NOTEBOOK_ENTRY + t.substring(j + end.length());
    }''','variant')
wr(J+'SystemPrompt.java',s)
print("agent side and prompt variant written")


# ---- stageN4
import re,os,shutil
D='/mnt/user-data/outputs/faber-clean/'; W='/home/claude/work/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# 1. the debug line out of the end-to-end check
p=W+'ttt/src/golden/NotebookScenario6Check.java'; s=rd(p)
s2=re.sub(r'        if \(calls <= 2 && System\.getProperty\("nbdebug"\).*?\n','',s,count=1); assert s2!=s; wr(p,s2)
for f in ('NotebookFlatCheck.java','NotebookScenario6Check.java'): shutil.copy(W+'ttt/src/golden/'+f,D+'verify/src/golden/'+f)
# 2. the guard in check.sh
c=rd(D+'verify/check.sh')
c=one(c,'exit $rc\n','''echo -n "[notebook] "
nbu=$(java -cp "target/verify-classes:target/classes:$LIBS" golden.NotebookFlatCheck 2>&1 | grep "^notebook-flat:" | head -1)
mkdir -p target/nb6 && nb6=$( (cd target/nb6 && java -Dfaber.notebook=flat -cp "../verify-classes:../classes:$LIBS" golden.NotebookScenario6Check 2>&1 | grep "^notebook-scenario6:" | head -1) )
case "$nbu|$nb6" in
  "notebook-flat: OK|notebook-scenario6: OK"*) echo "the flat notebook (-Dfaber.notebook=flat): its tiers, budget, gist rule and rendering hold, and nothing changes with the switch off; end to end, an agent with no memory of its own applied the preference in scenario 6 by reading it in WORKSPACE, then archived and recalled the note (${nb6#*(})" ;;
  *) echo "FAILED: $nbu | $nb6"; rc=1 ;;
esac
exit $rc
''','check')
wr(D+'verify/check.sh',c)
# 3. baseline.sh: SC6
b=rd(D+'baseline.sh')
b=one(b,'#   bash baseline.sh CHANGE4 ','#   bash baseline.sh SC6 scenario 6 (the stored preference) four times: the A/B of the flat notebook (run it with and without JAVA_TOOL_OPTIONS=-Dfaber.notebook=flat)   (4 runs)\\n#   bash baseline.sh CHANGE4 ','usage')
b=one(b,'  CHANGE4) specs=("change" "change" "change" "change") ;;\n','  CHANGE4) specs=("change" "change" "change" "change") ;;\n  SC6) specs=("scenario 6" "scenario 6" "scenario 6" "scenario 6") ;;\n','spec')
wr(D+'baseline.sh',b)
print("guard, SC6 and golden sources written")

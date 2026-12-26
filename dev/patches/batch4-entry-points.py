import sys,re,os,shutil; sys.path.insert(0,'/home/claude/work')
import jedit as J
R='/home/claude/work/clean/src/main/'; JV=R+'java/'; RS=R+'resources/faber/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t):
    os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w',encoding='utf-8').write(t)
# ---------------------------------------------------------------- the mission artifact: text only
old=rd(JV+'faber/environment/MissionArtifact.java')
m=re.search(r'public static Manual manualText\(Spec s\) \{(.*?)\n    \}\n',old,re.S); assert m
manual_body=m.group(1)
manual_body=manual_body.replace('s.digestText','text.digest()').replace('s.noteText','text.changeNote()')
wr(JV+'faber/environment/MissionArtifact.java','''package faber.environment;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.json.JSONObject;

/**
 * The mission of an agent, as its owners wrote it: prose, always in view as the observed property "mission". The artifact has no operations: an agent reads the properties and cannot change them.
 * Its properties are "version", "mission" and, only if the owners wrote them, "digest" (a short summary) and "change_note" (what changed in this version). A new version replaces the old one atomically.
 */
public final class MissionArtifact extends Artifact {
    public static final String type = "Mission";
    /** The most characters of a mission that can be always in view, and of a digest. */
    public static final int MISSION_LIMIT = 10000, DIGEST_LIMIT = 800;

    /** What the owners wrote: the id, the version (a whole number), the mission, and optionally a digest and a note on the change. */
    public record Text(String id, int version, String mission, String digest, String changeNote) {}

    private static final Set<String> KEYS = Set.of("id", "version", "mission", "digest", "change_note");

    private volatile Text text;

    public MissionArtifact(String id, Workspace workspace, Text text) {
        super(id, type, workspace);
        this.text = text;
        currentObsProperties().put("version", String.valueOf(text.version()));
        currentObsProperties().put("mission", text.mission());
        if (text.digest() != null) currentObsProperties().put("digest", text.digest());
        if (text.changeNote() != null) currentObsProperties().put("change_note", text.changeNote());
    }

    public static MissionArtifact load(String artifactId, Workspace workspace, String resource) { return new MissionArtifact(artifactId, workspace, parse(resource)); }

    public static Text parse(String resource) {
        try (InputStream in = MissionArtifact.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("resource not found: " + resource);
            return parse(new JSONObject(new String(in.readAllBytes(), StandardCharsets.UTF_8)), resource.substring(resource.lastIndexOf('/') + 1));
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    static Text parse(JSONObject j, String file) {
        for (String k : j.keySet()) if (!KEYS.contains(k)) throw new IllegalArgumentException("mission " + file + ": a mission has only id, version, mission and, optionally, digest and change_note; it also has '" + k + "'");
        String id = j.optString("id", "").trim(), mission = j.optString("mission", "");
        if (id.isEmpty()) throw new IllegalArgumentException("mission " + file + ": the mission needs an 'id'");
        if (mission.isBlank()) throw new IllegalArgumentException("mission " + file + ": the mission text is empty");
        if (!j.has("version")) throw new IllegalArgumentException("mission " + file + ": the mission needs a version (a whole number)");
        int version;
        try { version = Integer.parseInt(String.valueOf(j.get("version")).trim()); } catch (NumberFormatException e) { throw new IllegalArgumentException("mission " + file + ": the version must be a whole number, not " + j.get("version")); }
        String digest = j.has("digest") ? j.getString("digest") : null, note = j.has("change_note") ? j.getString("change_note") : null;
        if (mission.length() > MISSION_LIMIT) throw new IllegalArgumentException("mission " + file + ": the mission is " + mission.length() + " characters, and the limit of what is always in view is " + MISSION_LIMIT);
        if (digest != null && digest.length() > DIGEST_LIMIT) throw new IllegalArgumentException("mission " + file + ": the digest is " + digest.length() + " characters, and the limit is " + DIGEST_LIMIT);
        return new Text(id, version, mission, digest, note);
    }

    public Text content() { return text; }

    /** Replaces the mission by a later version that has the same optional properties; the properties change together, and each change is announced to the observers. */
    public void amend(Text next) {
        List<Object[]> updates = new ArrayList<>();
        synchronized (this) {
            if (next.version() <= text.version()) throw new IllegalArgumentException("the new version (" + next.version() + ") must be later than the version in force (" + text.version() + ")");
            if ((next.digest() == null) != (text.digest() == null) || (next.changeNote() == null) != (text.changeNote() == null)) throw new IllegalArgumentException("both versions must have the same optional properties (digest, change_note)");
            synchronized (currentObsProperties()) {
                Object oldVersion = currentObsProperties().get("version"), oldMission = currentObsProperties().get("mission"), oldDigest = currentObsProperties().get("digest"), oldNote = currentObsProperties().get("change_note");
                this.text = next;
                currentObsProperties().put("version", String.valueOf(next.version())); currentObsProperties().put("mission", next.mission());
                updates.add(new Object[] { "version", oldVersion, String.valueOf(next.version()) }); updates.add(new Object[] { "mission", oldMission, next.mission() });
                if (next.digest() != null) { currentObsProperties().put("digest", next.digest()); updates.add(new Object[] { "digest", oldDigest, next.digest() }); }
                if (next.changeNote() != null) { currentObsProperties().put("change_note", next.changeNote()); updates.add(new Object[] { "change_note", oldNote, next.changeNote() }); }
            }
        }
        for (Object[] u : updates) announceObsPropertyChanged((String) u[0], u[1], u[2]);
    }

    @Override
    public synchronized List<Object> doOperation(String op, JSONObject p) {
        throw new IllegalArgumentException("this mission has no operations: its content is in its observed properties (mission, version" + (text.digest() != null ? ", digest" : "") + (text.changeNote() != null ? ", change_note" : "") + ")");
    }

    public static Manual manual(Text text) {'''+manual_body+'''
    }
}
''')
# ---------------------------------------------------------------- faber.run and faber.worlds
os.makedirs(JV+'faber/run',exist_ok=True); os.makedirs(JV+'faber/worlds',exist_ok=True); os.makedirs(JV+'faber/cases/inbox',exist_ok=True)
for f in ('ScenarioDriver','QuietStop'):
    t=rd(JV+'scenarios/'+f+'.java').replace('package scenarios;','package faber.run;'); wr(JV+'faber/run/'+f+'.java',t); os.remove(JV+'scenarios/'+f+'.java')
t=rd(JV+'scenarios/EmailArtifact.java').replace('package scenarios;','package faber.worlds;'); wr(JV+'faber/worlds/EmailArtifact.java',t); os.remove(JV+'scenarios/EmailArtifact.java')
wr(JV+'faber/run/RunArgs.java','''package faber.run;

import faber.agent.ModelSettings;
import faber.agent.SystemPrompt;
import java.io.IOException;

/** The arguments every scenario takes besides its own: the model, a file to copy the log to, and when a run ends. A scenario takes its own arguments out first. */
public record RunArgs(ModelSettings settings, String tee, String[] driverArgs) {
    public static final String USAGE = "[--model=ID] [--tee=FILE] [--max-seconds=N] [--quiet-stop=off] [--quiet-cycles=N] [--quiet-seconds=N]";

    public static RunArgs parse(String[] args) {
        String model = null, tee = null;
        for (String a : args) {
            if (a.startsWith("--model=")) { model = a.substring("--model=".length()).trim(); if (model.isEmpty()) throw new IllegalArgumentException("--model takes the id of a model (e.g. claude-haiku-5-5)"); }
            else if (a.startsWith("--tee=")) { tee = a.substring("--tee=".length()).trim(); if (tee.isEmpty()) throw new IllegalArgumentException("--tee takes the name of a file to write the log to as well"); }
            else if (a.startsWith("--max-seconds=") || a.startsWith("--quiet-stop=") || a.startsWith("--quiet-cycles=") || a.startsWith("--quiet-seconds=")) continue;       // read by ScenarioDriver.quietStop
            else throw new IllegalArgumentException("a scenario does not take '" + a + "'; its other arguments are " + USAGE + ", all optional");
        }
        return new RunArgs(model == null ? ModelSettings.DEFAULT : ModelSettings.DEFAULT.withModel(model), tee, args);
    }

    /** The console in UTF-8, and, with --tee, the same lines written to a file as they go (for a watcher in another window). */
    public void startLog() throws IOException {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        if (tee == null) return;
        java.nio.file.Path tp = java.nio.file.Path.of(tee); if (tp.getParent() != null) java.nio.file.Files.createDirectories(tp.getParent());
        final java.io.PrintStream console = System.out, file = new java.io.PrintStream(new java.io.FileOutputStream(tp.toFile()), true, "UTF-8");
        System.setOut(new java.io.PrintStream(new java.io.OutputStream() {
            @Override public void write(int b) { console.write(b); file.write(b); }
            @Override public void write(byte[] b, int off, int len) { console.write(b, off, len); file.write(b, off, len); }
            @Override public void flush() { console.flush(); file.flush(); } }, true, "UTF-8"));
    }

    /** The first line of a run's log. */
    public void announce() { System.out.println("[faber] model: " + settings.modelId + " (" + settings.describe() + "); system prompt: " + SystemPrompt.fingerprint()); }
}
''')
# ---------------------------------------------------------------- the inbox case
old=rd(JV+'scenarios/MissionInboxMain.java')
def decl(name):
    i=old.index(name); j=old.index('};',i)+2; return old[i:j]
inbox=decl('public static final String[][] INBOX = {'); requests=decl('public static final String[] REQUESTS = {')
seed_id=re.search(r'MISSIONBARE_SEED_ID = "(.*?)";',old).group(1); seed=re.search(r'MISSIONBARE_SEED = "(.*?)";',old).group(1)
wr(JV+'faber/cases/inbox/InboxAssistant.java','''package faber.cases.inbox;

import faber.agent.Agent;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.environment.MissionArtifact;
import faber.environment.Workspace;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;
import faber.worlds.EmailArtifact;
import java.util.ArrayList;
import java.util.List;

/**
 * THE INBOX ASSISTANT. The workspace holds Marta Rossi's inbox (email-01: six emails, already there) and the mission of her assistant (mission-01, as authored text, always in view).
 * The agent's seed goal is only a pointer to the mission: all it knows of its job is what it reads there and in the manuals. Marta sends ONE request (1 to 5, the simplest first) and does not answer.
 *
 *   InboxAssistant --request=N [--model=ID] [--tee=FILE] [--max-seconds=N] [--quiet-stop=off] ...
 *
 * The log goes to the standard output as the run goes; --tee=FILE writes the same lines to a file, for tools/mission_watch.py --follow.
 */
public final class InboxAssistant {
    private InboxAssistant() {}

    public static final String MISSION_RESOURCE = "/faber/cases/inbox/mission.json";
    public static final String SEED_ID = "'''+seed_id+'''";
    public static final String SEED = "'''+seed+'''";
    public static final int CYCLES = 16;
    public static final String USAGE = "--request=1..5 " + RunArgs.USAGE;

    /** The inbox: id, sender, subject, content. What tells the mission's categories apart is the sender (inside halden.example or not; HR) and the subject (CONFIDENTIAL). */
    '''+inbox+'''

    /** The requests, simplest first. Marta writes them. */
    '''+requests+'''

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        int request = 0; List<String> rest = new ArrayList<>();
        for (String a : args) {
            if (a.startsWith("--request=")) { try { request = Integer.parseInt(a.substring("--request=".length()).trim()); } catch (NumberFormatException e) { request = 0; } }
            else rest.add(a);
        }
        if (request < 1 || request > REQUESTS.length) throw new IllegalArgumentException("--request takes a number from 1 to " + REQUESTS.length + "; arguments: " + USAGE);
        RunArgs run = RunArgs.parse(rest.toArray(new String[0]));
        run.startLog();
        final String text = REQUESTS[request - 1];

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(EmailArtifact.manual(), null);
        EmailArtifact email = new EmailArtifact("email-01", workspace);
        workspace.provision("email-01", EmailArtifact.type, email);
        for (String[] m : INBOX) email.simulateIncomingEmail(m[0], m[1], m[2], m[3], null);          // already in the inbox when the agent starts
        MissionArtifact mission = MissionArtifact.load("mission-01", workspace, MISSION_RESOURCE);
        workspace.registerType(MissionArtifact.manual(mission.content()), null);
        workspace.provision("mission-01", MissionArtifact.type, mission);

        run.announce();
        System.out.println("[inbox] request=" + request + "; mission " + MISSION_RESOURCE + " (" + mission.content().mission().length() + " characters); the seed goal is only a pointer to it (" + SEED_ID + ")");
        System.out.println("[inbox] marta: " + text);
        SeedGoal seed = new SeedGoal(SEED_ID, SEED);
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        agent.forceObserving(mission.id());                                          // the mission is in view from the first cycle
        Thread marta = new Thread(() -> {
            try { Thread.sleep(1500); userConsole.simulateIncomingMessage(text); } catch (InterruptedException ignored) { }
        });
        marta.setDaemon(true);
        marta.start();
        agent.doYourJobAndSelfEvaluate(CYCLES, ScenarioDriver.quietStop(agent, run.driverArgs()));
        workspace.shutdown();
    }
}
''')
# resources: the inbox mission text moves to its case; the other mission files wait for their cases
os.makedirs(RS+'cases/inbox',exist_ok=True); shutil.copy(RS+'missions/inbox-mission-text.json',RS+'cases/inbox/mission.json'); shutil.rmtree(RS+'missions')
shutil.rmtree(JV+'scenarios')
print("batch 4 applied")

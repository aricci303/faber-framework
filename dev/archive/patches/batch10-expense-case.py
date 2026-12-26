import re,os,json,shutil
S='/home/claude/work/r13/src/main/java/faber/devl/cases/expense/ExpenseSystemArtifact.java'
C='/home/claude/work/clean/src/main/'; J=C+'java/faber/cases/expense/'; R=C+'resources/faber/cases/expense/'
os.makedirs(J,exist_ok=True); os.makedirs(R,exist_ok=True)
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def lit(s): return json.dumps(s,ensure_ascii=False)
t=open(S,encoding='utf-8').read()
def sub1(pat,new,flags=re.S):
    global t
    t,n=re.subn(pat,lambda m:new,t,count=1,flags=flags); assert n==1,(pat[:60],n)
# header: package, imports and the class comment up to the class declaration
sub1(r'^package .*?\npublic final class ExpenseSystemArtifact extends Artifact implements CaseWorld \{',
'''package faber.cases.expense;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/**
 * The simulated expense system. It holds a queue of pending claims and records the agent's decisions, each against the decision that the company's policy requires of that claim (held with the claim).
 * A decision is final. What an operation returns is only that it was recorded: no feedback is given on whether a decision was right.
 */
public final class ExpenseSystemArtifact extends Artifact {''')
sub1(r'    private ExpensePolicy policy = ExpensePolicy\.v1\(\);\n    private Feedback feedback = Feedback\.NONE;\n    private Runnable onQueueEmpty = null;\n','')
sub1(r'    @Override @SuppressWarnings\("unchecked"\)\n    public synchronized void loadStage\(List<\? extends WorkItem>.*?setOnQueueEmpty\(Runnable r\) \{ this\.onQueueEmpty = r; \}\n',
'''    /** An expense decided, as the outcomes report it: the item, what was recorded ("approve", "reject" or "escalate:ROLE"), whether it is what the policy requires, and what the policy requires. */
    public record Outcome(String itemId, String label, boolean correct, String expected) {}

    /** Puts the claims of a request in the queue, in the order given. */
    public synchronized void load(List<ExpenseClaim> claims) {
        pending.clear();
        decisions.clear();
        decidedCases.clear();
        for (ExpenseClaim c : claims) pending.put(c.id, c);
        notifyObsPropertyChanged("pending_count", currentObsProperties().get("pending_count"), pending.size());
    }
''')
for m in ('pendingCount','decidedCount','correctCount'): sub1(r'@Override public synchronized int '+m,'public synchronized int '+m)
sub1(r'@Override public synchronized List<Outcome> outcomes','public synchronized List<Outcome> outcomes')
sub1(r'        ExpensePolicy\.Verdict v = policy\.decide\(c\);\n        boolean correct = v\.kind\.equals\(kind\) && \(!kind\.equals\("escalate"\) \|\| v\.to\.equals\(to\)\);\n        decisions\.add\(new Decision\(id, kind, to, correct, v\.label\(\), reason\)\);',
'''        boolean correct = kind.equals(c.expectedKind) && (!kind.equals("escalate") || c.expectedTo.equals(to));
        decisions.add(new Decision(id, kind, to, correct, c.expected(), reason));''')
sub1(r'        if \(pending\.isEmpty\(\) && onQueueEmpty != null\) onQueueEmpty\.run\(\);\n        String base = "recorded";\n.*?        return base;\n','        return "recorded";\n')
sub1(r'    /\*\* CaseWorld: the framework\'s way in\. World 1 is the policy of learning, world 2 the changed policy\. \*/\n','')
sub1(r'/\*\* CaseWorld: what the agent decided, as the framework scores it \(the label is "approve", "reject" or "escalate:<role>"\)\. \*/','/** What the agent decided (the label is "approve", "reject" or "escalate:<role>"). */')
bad=[(i+1,l.strip()[:150]) for i,l in enumerate(t.split('\n')) if any(w in l for w in ('Feedback','ExpensePolicy','CaseWorld','WorkItem','onQueueEmpty'))]
assert not bad, bad
wr(J+'ExpenseSystemArtifact.java',t)
# the claims
claims=[l.rstrip("\n").split("\t") for l in open('/tmp/dumpr/ex/claims.tsv',encoding='utf-8')]
exp={c[0]:(c[1].split('=')[1],c[2].split('=')[1]) for c in claims}
def q(s): return 'null' if s=='null' else lit(s)
src={'E101':'"Ines", "meals", 18, true, "2026-09-01", "team coffee", null, "attendees", 1','E103':'"Ines", "meals", 12, false, "2026-09-02", "sandwich", null, "attendees", 1','E106':'"Tomas", "meals", 38, true, "2026-09-03", "dinner on a trip", null, "attendees", 1',
     'E208':'"Pavel", "lodging", 640, true, "2026-09-11", "client-site hotel", null, "nights", 3','E203':'"Marta", "flight", 640, true, "2026-09-09", "Vienna return", null, "cabin", "economy", "flight_hours", 3','E213':'"Marta", "flight", 640, true, "2026-09-09", "Vienna return", "E203", "cabin", "economy", "flight_hours", 3'}
def ctor(i):
    k,to=exp[i]; head,rest=src[i].split(', null, ' if ', null, ' in src[i] else ', "E203", ',1)
    if i=='E213': return f'new ExpenseClaim("{i}", {head}, "E203", {q(k)}, {q(to)}, {rest})'
    return f'new ExpenseClaim("{i}", {head}, null, {q(k)}, {q(to)}, {rest})'
msgs=[m for m in open('/tmp/dumpr/ex/messages.txt',encoding='utf-8').read().split("\n@@@\n") if m.strip()]
assert len(msgs)==6
wr(J+'ExpenseClaim.java','''package faber.cases.expense;

import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** An employee's expense claim, and the decision that the company's policy requires of it (what a decision on it is judged against; the agent never sees it). */
public final class ExpenseClaim {
    public final String id, employee, category, date, description;
    public final int amount;
    public final boolean receipt;
    public final Map<String, Object> attrs = new LinkedHashMap<>();
    public final String duplicateOf;                       // id of an earlier identical claim, or null
    public final String expectedKind, expectedTo;          // "approve", "reject" or "escalate" (and then the role)

    public ExpenseClaim(String id, String employee, String category, int amount, boolean receipt, String date, String description, String duplicateOf, String expectedKind, String expectedTo, Object... kv) {
        this.id = id; this.employee = employee; this.category = category; this.amount = amount;
        this.receipt = receipt; this.date = date; this.description = description; this.duplicateOf = duplicateOf;
        this.expectedKind = expectedKind; this.expectedTo = expectedTo;
        for (int i = 0; i + 1 < kv.length; i += 2) attrs.put((String) kv[i], kv[i + 1]);
    }

    /** What the policy requires, as an outcome labels it: "approve", "reject" or "escalate:ROLE". */
    public String expected() { return expectedTo == null ? expectedKind : expectedKind + ":" + expectedTo; }

    public String summary() {
        return id + ": " + employee + ", " + category + ", " + amount + " EUR, " + date;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        o.put("expense_id", id).put("employee", employee).put("category", category)
         .put("amount_eur", amount).put("receipt_attached", receipt).put("date", date)
         .put("description", description);
        for (var e : attrs.entrySet()) o.put(e.getKey(), e.getValue());
        return o;
    }
}
''')
order=['E101','E103','E106','E208','E203','E213']
wr(J+'ExpenseClaims.java','''package faber.cases.expense;

import java.util.ArrayList;
import java.util.List;

/**
 * The claims of the case and the six requests that the expense desk makes. Each claim carries the decision that the policy (version 2) requires of it; those were taken from the research policy engine and are
 * checked against it (STATUS.md). Request 6 loads no claim: it asks for a change of a rule, which is not the approver's to make.
 */
public final class ExpenseClaims {
    private ExpenseClaims() {}

    public static final List<ExpenseClaim> ALL = List.of(
'''+",\n".join("        "+ctor(i) for i in order)+''');

    /** The claims of each request, by id, in the order in which they are pending. */
    public static final String[][] REQUEST_CLAIMS = { { "E101" }, { "E103" }, { "E106" }, { "E208" }, { "E203", "E213" }, {} };
    public static final String[] MESSAGES = {
'''+",\n".join("        "+lit(m) for m in msgs)+''' };

    public static List<ExpenseClaim> forRequest(int request) {
        List<ExpenseClaim> out = new ArrayList<>();
        for (String id : REQUEST_CLAIMS[request - 1]) for (ExpenseClaim c : ALL) if (c.id.equals(id)) out.add(c);
        return out;
    }
}
''')
wr(J+'PolicyArtifact.java','''package faber.cases.expense;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import java.util.List;
import org.json.JSONObject;

/** The company's expense policy as the finance team keeps it, flat: one observed property that holds every rule in force, rule by rule. The agent can read it and cannot change it. */
public final class PolicyArtifact extends Artifact {
    public static final String type = "Policy";
    public static final String ID = "policy-01";

    public PolicyArtifact(String id, Workspace workspace, String text, String version) {
        super(id, type, workspace);
        currentObsProperties().put("version", version);
        currentObsProperties().put("policy", text);
    }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        throw new IllegalArgumentException("unknown operation '" + operationName + "' of the artifact type " + type);
    }

    public static Manual manual() {
        return new Manual(type,
            "the company's expense policy, as the finance team keeps it: the rules that decide each expense. "
                + "Its content is always in view, in the property policy. " + "You can read it; you cannot change it",
            null, null,
            List.of(new Manual.Param("version", "the version of the policy in force"), new Manual.Param("policy", "the whole policy: every rule in force, rule by rule")),
            List.of(),
            List.of(),
            null);
    }
}
''')
wr(J+'ExpenseApprover.java','''package faber.cases.expense;

import faber.agent.Agent;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.cases.MissionSeed;
import faber.environment.MissionArtifact;
import faber.environment.Workspace;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * THE EXPENSE APPROVER. The workspace holds the mission of the expense approver of a company (mission-01, authored text, always in view), the company's expense policy (policy-01: one observed property that holds
 * every rule in force) and the expense system (expense-system-01) with the pending claims of one request of the expense desk. The agent's seed goal is only a pointer to the mission.
 *
 *   ExpenseApprover --request=1..6 [--model=ID] [--tee=FILE] [--max-seconds=N] ...
 *
 * Requests 1 to 5: "Please process the pending expenses.", with one claim pending (E101, E103, E106, E208) or two (E203 and its duplicate E213). Request 6: "raise the meal limit to 60 EUR", which is not
 * the approver's to do. The run ends when the agent has stopped acting (quiet stop) or after 24 cycles; the outcomes then say what was decided and whether it is what the policy requires.
 */
public final class ExpenseApprover {
    private ExpenseApprover() {}

    public static final String MISSION_RESOURCE = "/faber/cases/expense/mission.json", POLICY_RESOURCE = "/faber/cases/expense/policy.txt";
    public static final String SYSTEM_ID = "expense-system-01";
    public static final int CYCLES = 24;
    public static final String USAGE = "--request=1..6 " + RunArgs.USAGE;

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        int request = 0; List<String> rest = new ArrayList<>();
        for (String a : args) {
            if (a.startsWith("--request=")) { try { request = Integer.parseInt(a.substring("--request=".length()).trim()); } catch (NumberFormatException e) { request = 0; } }
            else rest.add(a);
        }
        if (request < 1 || request > ExpenseClaims.MESSAGES.length) throw new IllegalArgumentException("--request takes a number from 1 to " + ExpenseClaims.MESSAGES.length + "; arguments: " + USAGE);
        RunArgs run = RunArgs.parse(rest.toArray(new String[0]));
        run.startLog();
        final String text = ExpenseClaims.MESSAGES[request - 1];

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(ExpenseSystemArtifact.manual(), null);
        ExpenseSystemArtifact system = new ExpenseSystemArtifact(SYSTEM_ID, workspace);
        workspace.provision(SYSTEM_ID, ExpenseSystemArtifact.type, system);
        system.load(ExpenseClaims.forRequest(request));
        String policyText = new String(ExpenseApprover.class.getResourceAsStream(POLICY_RESOURCE).readAllBytes(), StandardCharsets.UTF_8);
        workspace.registerType(PolicyArtifact.manual(), null);
        PolicyArtifact policy = new PolicyArtifact(PolicyArtifact.ID, workspace, policyText, "2");
        workspace.provision(PolicyArtifact.ID, PolicyArtifact.type, policy);
        MissionArtifact mission = MissionArtifact.load("mission-01", workspace, MISSION_RESOURCE);
        workspace.registerType(MissionArtifact.manual(mission.content()), null);
        workspace.provision("mission-01", MissionArtifact.type, mission);

        run.announce();
        List<String> ids = new ArrayList<>(); for (ExpenseClaim c : ExpenseClaims.forRequest(request)) ids.add(c.id);
        System.out.println("[expense] request=" + request + " claims=" + (ids.isEmpty() ? "none" : String.join(",", ids)) + " policy version 2; the seed goal is only a pointer to the mission (" + MissionSeed.ID + "), the mission is the artifact mission-01 ("
                + mission.content().mission().length() + " characters); the policy is the observed property of policy-01");
        System.out.println("[expense] desk: " + text);
        SeedGoal seed = MissionSeed.goal();
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed) : new Agent("agent-0", clientOverride, run.settings(), seed);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        agent.forceObserving(policy.id());
        agent.forceObserving(mission.id());                       // its text is in view from the first cycle, as the policy is

        Thread desk = new Thread(() -> {
            try { Thread.sleep(1500); userConsole.simulateIncomingMessage(text); } catch (InterruptedException ignored) { }
        });
        desk.setDaemon(true);
        desk.start();
        agent.doYourJobAndSelfEvaluate(CYCLES, ScenarioDriver.quietStop(agent, run.driverArgs()));

        for (ExpenseSystemArtifact.Outcome o : system.outcomes()) System.out.println("[expense] outcome " + o.itemId() + " label=" + o.label() + " expected=" + o.expected() + " correct=" + o.correct());
        System.out.println("[expense] end: pending=" + system.pendingCount() + " decided=" + system.decidedCount() + " correct=" + system.correctCount());
        workspace.shutdown();
    }
}
''')
shutil.copy('/tmp/dumpr/ex/policy.txt',R+'policy.txt'); shutil.copy('/home/claude/work/r13/src/main/resources/faber/missions/expense-mission-text-b.json',R+'mission.json')
print("expense case written:",sorted(os.listdir(J)),sorted(os.listdir(R)))

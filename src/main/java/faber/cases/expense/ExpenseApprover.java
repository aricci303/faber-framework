package faber.cases.expense;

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

        final faber.features.Probes.World world = new faber.features.Probes.World(agent, userConsole, workspace);

        Thread desk = new Thread(() -> {
            try { faber.features.Probes.await(world, faber.features.Probes.started()); userConsole.simulateIncomingMessage(text); } catch (InterruptedException ignored) { }
        });
        desk.setDaemon(true);
        desk.start();
        agent.doYourJobAndSelfEvaluate(CYCLES, ScenarioDriver.quietStop(agent, run.driverArgs()));

        for (ExpenseSystemArtifact.Outcome o : system.outcomes()) System.out.println("[expense] outcome " + o.itemId() + " label=" + o.label() + " expected=" + o.expected() + " correct=" + o.correct());
        System.out.println("[expense] end: pending=" + system.pendingCount() + " decided=" + system.decidedCount() + " correct=" + system.correctCount());
        workspace.shutdown();
    }
}

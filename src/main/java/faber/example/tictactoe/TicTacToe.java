package faber.example.tictactoe;

import faber.agent.Agent;
import faber.agent.EventFilter;
import faber.agent.LlmClient;
import faber.agent.SeedGoal;
import faber.cases.MissionSeed;
import faber.environment.MissionArtifact;
import faber.environment.Workspace;
import faber.run.RunArgs;
import faber.run.ScenarioDriver;
import faber.run.WorldLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * TIC-TAC-TOE: a faber agent plays O against a person, on a board that both share (board-01). Here the person is scripted, so that many games cost little and the agent's play can be measured against the ground truth;
 * a user interface would call the same methods of the board (newGame, humanPlay) and observe the same properties.
 *
 *   TicTacToe [--opponent=random|perfect|sloppy] [--games=N] [--seed=S] [--think-ms=MS] [--legal-moves=on|off] [--strategy=on|off] [--filter=off|echo|turn|model|guided|own] [--board-manual=plain|events] [--board-observe=forced|agent] [--move-timeout=SECONDS] [--model=ID] [--tee=FILE] ...
 *
 * The person moves first in every game and thinks for --think-ms before each move. The agent's seed goal is only a pointer to the mission. Two variables are for experiments: whether the board also shows the list of
 * free cells (--legal-moves) and whether the mission adds a short strategy (--strategy). A third is about what the agent perceives (--filter, set by the application, not by the model): off (every event reaches it, as always), echo
 * (it does not perceive the feedback of its own operations on the board and the console, nor the echo of its own move) or turn (it perceives only the turn becoming its own, the end of a game, and failures); both are set by the application. With model the application sets nothing: the mission only says that events cost a turn, and the agent may write its own filters (FOCUS with a filter). With own the same, and the mission says nothing about perception: it is the acceptance test of the prompt (the agent decides, from what the prompt and the manual tell it). With guided the same, and the mission also tells the agent how to decide what to perceive (which events, what they mean, which it must be woken by; a "Perception:" line in its plan): a diagnostic of whether it CAN deliberate and write a good filter when told to. --board-observe=agent leaves the observation of the board to the agent (the application does not force it). --board-manual=events gives the board a manual that also says which observable events it generates and when, and what the agent's own move causes. The run ends when every game has been played and the agent has had the chance to say how the last one ended.
 */
public final class TicTacToe {
    private TicTacToe() {}

    public static final String MISSION = "/faber/example/tictactoe/mission.json", MISSION_STRATEGY = "/faber/example/tictactoe/mission-strategy.json", MISSION_FILTER = "/faber/example/tictactoe/mission-filter.json", MISSION_GUIDED = "/faber/example/tictactoe/mission-guided.json";
    /** The filters of the experiment (see EventFilter). echo: not operation_started, not the board and the turn as changed by its own move, and not a status that stays in_progress (the board announces it at every move); the end of a game always reaches it. turn: only the turn becoming O and the end of a game (the status X_wins, O_wins or draw). The results of its own operations always reach it, whatever the filter. */
    static final String FILTER_ECHO = "{\"exclude\":[{\"kind\":\"operation_started\"},{\"kind\":\"property_changed\",\"name\":\"board\",\"cause\":\"self\"},{\"kind\":\"property_changed\",\"name\":\"turn\",\"cause\":\"self\"},{\"kind\":\"property_changed\",\"name\":\"status\",\"value\":\"in_progress\"}]}";
    static final String FILTER_TURN = "{\"include\":[{\"kind\":\"property_changed\",\"name\":\"turn\",\"value\":\"O\"},{\"kind\":\"property_changed\",\"name\":\"status\",\"value\":\"X_wins\"},{\"kind\":\"property_changed\",\"name\":\"status\",\"value\":\"O_wins\"},{\"kind\":\"property_changed\",\"name\":\"status\",\"value\":\"draw\"}]}";
    static final String FILTER_CONSOLE = "{\"exclude\":[{\"kind\":\"operation_started\"}]}";
    public static final String USAGE = "[--opponent=random|perfect|sloppy] [--games=N] [--seed=S] [--think-ms=MS] [--legal-moves=on|off] [--strategy=on|off] [--filter=off|echo|turn|model|guided|own] [--board-manual=plain|events] [--board-observe=forced|agent] [--move-timeout=SECONDS] " + RunArgs.USAGE;

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

    private static boolean onOff(String v, String name) {
        if (v.equals("on")) return true;
        if (v.equals("off")) return false;
        throw new IllegalArgumentException(name + " takes on or off");
    }

    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        String opponentName = "sloppy"; int games = 3; long seed = 1, thinkMs = 2500, moveTimeoutMs = 120_000; boolean legal = false, strategy = false, eventsManual = false, agentObserves = false; String filterName = "off"; List<String> rest = new ArrayList<>();
        for (String a : args) {
            if (a.startsWith("--opponent=")) opponentName = a.substring("--opponent=".length()).trim();
            else if (a.startsWith("--games=")) games = Integer.parseInt(a.substring("--games=".length()).trim());
            else if (a.startsWith("--seed=")) seed = Long.parseLong(a.substring("--seed=".length()).trim());
            else if (a.startsWith("--think-ms=")) thinkMs = Long.parseLong(a.substring("--think-ms=".length()).trim());
            else if (a.startsWith("--move-timeout=")) moveTimeoutMs = 1000L * Long.parseLong(a.substring("--move-timeout=".length()).trim());
            else if (a.startsWith("--legal-moves=")) legal = onOff(a.substring("--legal-moves=".length()).trim(), "--legal-moves");
            else if (a.startsWith("--strategy=")) strategy = onOff(a.substring("--strategy=".length()).trim(), "--strategy");
            else if (a.startsWith("--filter=")) filterName = a.substring("--filter=".length()).trim();
            else if (a.startsWith("--board-observe=")) { String v = a.substring("--board-observe=".length()).trim(); if (!v.equals("forced") && !v.equals("agent")) throw new IllegalArgumentException("--board-observe takes forced or agent"); agentObserves = v.equals("agent"); }
            else if (a.startsWith("--board-manual=")) { String v = a.substring("--board-manual=".length()).trim(); if (!v.equals("plain") && !v.equals("events")) throw new IllegalArgumentException("--board-manual takes plain or events"); eventsManual = v.equals("events"); }
            else rest.add(a);
        }
        if (!List.of("off", "echo", "turn", "model", "guided", "own").contains(filterName)) throw new IllegalArgumentException("--filter takes off, echo, turn, model, guided or own");
        if ((filterName.equals("model") || filterName.equals("guided")) && strategy) throw new IllegalArgumentException("--filter=" + filterName + " and --strategy=on are two different missions: choose one");
        if (games < 1) throw new IllegalArgumentException("--games must be at least 1; arguments: " + USAGE);
        final Opponents.Opponent opponent = Opponents.of(opponentName);
        RunArgs run = RunArgs.parse(rest.toArray(new String[0]));
        run.startLog();
        final int gamesF = games; final long thinkF = thinkMs, timeoutF = moveTimeoutMs, seedF = seed;

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(BoardArtifact.manual(legal, eventsManual), null);
        BoardArtifact board = new BoardArtifact(BoardArtifact.ID, workspace, legal);
        workspace.provision(BoardArtifact.ID, BoardArtifact.type, board);
        String missionResource = strategy ? MISSION_STRATEGY : filterName.equals("model") ? MISSION_FILTER : filterName.equals("guided") ? MISSION_GUIDED : MISSION;
        MissionArtifact mission = MissionArtifact.load("mission-01", workspace, missionResource);
        workspace.registerType(MissionArtifact.manual(mission.content()), null);
        workspace.provision("mission-01", MissionArtifact.type, mission);

        run.announce();
        System.out.println("[tictactoe] opponent=" + opponent.name() + " games=" + games + " seed=" + seed + " think_ms=" + thinkMs + " legal_moves=" + (legal ? "on" : "off") + " strategy=" + (strategy ? "on" : "off") + " filter=" + filterName + " manual=" + (eventsManual ? "events" : "plain") + " board_observed_by=" + (agentObserves ? "the agent (it has to FOCUS it)" : "the application (forced)")
                + "; the seed goal is only a pointer to the mission (" + MissionSeed.ID + "), the mission is " + missionResource + " (" + mission.content().mission().length() + " characters); the board (" + BoardArtifact.ID + ") is observed from the start");
        SeedGoal seed0 = MissionSeed.goal();
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed0) : new Agent("agent-0", clientOverride, run.settings(), seed0);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        agent.forceObserving(mission.id());
        if (!agentObserves) agent.forceObserving(board.id());          // with --board-observe=agent the agent has to decide to FOCUS the board (and may give it a filter), as it does with the alert panel
        if (filterName.equals("echo") || filterName.equals("turn")) {          // what the agent wants to perceive, set by the application (with "model" the agent decides)
            agent.setFilter(BoardArtifact.ID, EventFilter.parse(filterName.equals("echo") ? FILTER_ECHO : FILTER_TURN));
            agent.setFilter(userConsole.id(), EventFilter.parse(FILTER_CONSOLE));
        }

        final AtomicBoolean done = new AtomicBoolean(false);
        final int[] tally = new int[5];           // X wins, O wins, draws, stalled, reported
        final faber.features.Probes.World world = new faber.features.Probes.World(agent, userConsole, workspace);
        Thread person = new Thread(() -> {
            try {
                faber.features.Probes.await(world, faber.features.Probes.started());
                for (int g = 1; g <= gamesF && !done.get(); g++) {
                    board.newGame(g);
                    Random rnd = new Random(seedF * 1000 + g);
                    boolean stalled = false;
                    while (board.status().equals("in_progress")) {
                        Thread.sleep(thinkF);
                        board.humanPlay(opponent.choose(board.snapshot(), rnd));
                        if (!board.status().equals("in_progress")) break;
                        int before = board.moves();
                        if (!ScenarioDriver.waitFor("the agent's move (game " + g + ")", timeoutF, () -> board.turn() == 'X' || !board.status().equals("in_progress"))) { stalled = true; break; }
                    }
                    if (stalled) { tally[3]++; WorldLog.event("agent_stalled game=" + g + " waited_s=" + timeoutF / 1000); break; }
                    String st = board.status(); if (st.equals("X_wins")) tally[0]++; else if (st.equals("O_wins")) tally[1]++; else tally[2]++;
                    int sent = userConsole.sentMessageCount();
                    boolean said = ScenarioDriver.waitFor("the agent to say how game " + g + " ended", 45_000, () -> userConsole.sentMessageCount() > sent);
                    if (said) tally[4]++;
                    WorldLog.event("ttt_report game=" + g + " said=" + said);
                    faber.features.Probes.await(world, faber.features.Probes.idle());      // the agent has said how the game ended and is idle: the next game
                }
            } catch (InterruptedException ignored) { }
            finally { done.set(true); }
        });
        person.setDaemon(true);
        person.start();

        agent.doYourJobAndSelfEvaluate(16 * gamesF + 12, done::get);

        var m = board.metrics;
        WorldLog.event("scenario_end opponent=" + opponent.name() + " games=" + gamesF + " x_wins=" + tally[0] + " o_wins=" + tally[1] + " draws=" + tally[2] + " stalled=" + tally[3] + " reported=" + tally[4] + " agent_moves=" + m.agentMoves
                + " optimal=" + m.optimal + " win_available=" + m.winAvailable + " took_win=" + m.tookWin + " block_needed=" + m.blockNeeded + " blocked=" + m.blocked + " refused=" + m.illegal
                + " mean_move_ms=" + (m.agentMoves == 0 ? 0 : m.totalMoveMs / m.agentMoves));
        ScenarioDriver.reportIfWaiting();
        workspace.shutdown();
    }
}

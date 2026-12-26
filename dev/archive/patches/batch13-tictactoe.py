import os,json
W='/home/claude/work/clean/src/main/'; J=W+'java/faber/example/tictactoe/'; R=W+'resources/faber/example/tictactoe/'
os.makedirs(J,exist_ok=True); os.makedirs(R,exist_ok=True)
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
wr(J+'Game.java','''package faber.example.tictactoe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The rules and the ground truth of tic-tac-toe, with no knowledge of any agent: used by the board to judge every move of the agent, and by the scripted opponents. Cells are numbered 1 to 9, row by row; '.' is a free cell. */
public final class Game {
    private Game() {}

    static final int[][] LINES = { { 0, 1, 2 }, { 3, 4, 5 }, { 6, 7, 8 }, { 0, 3, 6 }, { 1, 4, 7 }, { 2, 5, 8 }, { 0, 4, 8 }, { 2, 4, 6 } };
    private static final Map<String, Integer> MEMO = new HashMap<>();

    public static char other(char p) { return p == 'X' ? 'O' : 'X'; }

    /** 'X' or 'O' if that player has three in a line, else 0. */
    public static char winner(char[] b) {
        for (int[] l : LINES) if (b[l[0]] != '.' && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]];
        return 0;
    }

    public static boolean full(char[] b) { for (char c : b) if (c == '.') return false; return true; }

    /** The free cells, numbered 1 to 9. */
    public static List<Integer> legal(char[] b) { List<Integer> out = new ArrayList<>(); for (int i = 0; i < 9; i++) if (b[i] == '.') out.add(i + 1); return out; }

    /** The value of a position for O, with `turn` to move and both sides playing best: +1 O wins, 0 draw, -1 X wins. */
    public static synchronized int value(char[] b, char turn) {
        char w = winner(b);
        if (w == 'O') return 1;
        if (w == 'X') return -1;
        if (full(b)) return 0;
        String key = new String(b) + turn;
        Integer known = MEMO.get(key);
        if (known != null) return known;
        int best = turn == 'O' ? -2 : 2;
        for (int i = 0; i < 9; i++) {
            if (b[i] != '.') continue;
            b[i] = turn;
            int v = value(b, other(turn));
            b[i] = '.';
            best = turn == 'O' ? Math.max(best, v) : Math.min(best, v);
        }
        MEMO.put(key, best);
        return best;
    }

    /** The cells that keep the best value for `turn` (the moves that do not throw away a win or a draw). */
    public static synchronized List<Integer> bestMoves(char[] b, char turn) {
        int best = turn == 'O' ? -2 : 2;
        int[] v = new int[9];
        for (int i = 0; i < 9; i++) {
            if (b[i] != '.') continue;
            b[i] = turn; v[i] = value(b, other(turn)); b[i] = '.';
            best = turn == 'O' ? Math.max(best, v[i]) : Math.min(best, v[i]);
        }
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < 9; i++) if (b[i] == '.' && v[i] == best) out.add(i + 1);
        return out;
    }

    /** The free cells at which `p` would win with its next move. */
    public static List<Integer> winningCells(char[] b, char p) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (b[i] != '.') continue;
            b[i] = p; boolean wins = winner(b) == p; b[i] = '.';
            if (wins) out.add(i + 1);
        }
        return out;
    }
}
''')
wr(J+'Opponents.java','''package faber.example.tictactoe;

import java.util.List;
import java.util.Random;

/** The scripted humans: they play X, and move first. */
public final class Opponents {
    private Opponents() {}

    public interface Opponent { int choose(char[] board, Random rnd); String name(); }

    public static Opponent of(String name) {
        switch (name) {
            case "random": return new Opponent() {
                public int choose(char[] b, Random r) { List<Integer> l = Game.legal(b); return l.get(r.nextInt(l.size())); }
                public String name() { return "random"; } };
            case "perfect": return new Opponent() {
                public int choose(char[] b, Random r) { List<Integer> l = Game.bestMoves(b, 'X'); return l.get(r.nextInt(l.size())); }
                public String name() { return "perfect"; } };
            case "sloppy": return new Opponent() {          // plays well seven times in ten and at random otherwise
                public int choose(char[] b, Random r) {
                    if (r.nextInt(10) < 7) { List<Integer> l = Game.bestMoves(b, 'X'); return l.get(r.nextInt(l.size())); }
                    List<Integer> l = Game.legal(b); return l.get(r.nextInt(l.size())); }
                public String name() { return "sloppy"; } };
            default: throw new IllegalArgumentException("--opponent takes random, perfect or sloppy");
        }
    }
}
''')
wr(J+'BoardArtifact.java','''package faber.example.tictactoe;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import faber.run.WorldLog;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/**
 * The shared game board. It holds the game and shows it, as observable properties, to everyone who observes it: the person (X, who moves first, through the Java methods below, as a user interface does) and the agent
 * (O, through the operation play). It enforces the turns and the rules, and it JUDGES every move of the agent against the ground truth (Game), writing one world line per move: that is how the example is measured, and the
 * agent never sees it.
 */
public final class BoardArtifact extends Artifact {
    public static final String type = "TicTacToeBoard";
    public static final String ID = "board-01";

    /** What the session counts, for the summary line. */
    public static final class Metrics {
        public int agentMoves, optimal, winAvailable, tookWin, blockNeeded, blocked, illegal;
        public long totalMoveMs;
    }

    private final char[] cells = new char[9];
    private char turn = 'X';
    private String status = "in_progress";
    private final boolean showLegal;
    private int game = 0, moves = 0;
    private volatile long turnSince = System.currentTimeMillis();
    public final Metrics metrics = new Metrics();

    public BoardArtifact(String id, Workspace workspace, boolean showLegal) {
        super(id, type, workspace);
        this.showLegal = showLegal;
        java.util.Arrays.fill(cells, '.');
        notifyObsPropertyChanged("board", null, render());
        notifyObsPropertyChanged("turn", null, String.valueOf(turn));
        notifyObsPropertyChanged("status", null, status);
        if (showLegal) notifyObsPropertyChanged("legal_moves", null, legalText());
    }

    private String render() {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < 3; r++) {
            if (r > 0) sb.append(" / ");
            for (int c = 0; c < 3; c++) { if (c > 0) sb.append(' '); sb.append(cells[r * 3 + c]); }
        }
        return sb.toString();
    }

    private String legalText() { StringBuilder sb = new StringBuilder(); for (int c : Game.legal(cells)) { if (sb.length() > 0) sb.append(' '); sb.append(c); } return sb.toString(); }

    private String statusNow() {
        char w = Game.winner(cells);
        if (w != 0) return w + "_wins";
        return Game.full(cells) ? "draw" : "in_progress";
    }

    /** Sets the three properties (and the list of legal moves) in one critical section, as the mission artifact does, and returns the changes to announce afterwards. */
    private List<Object[]> setState() {
        List<Object[]> updates = new ArrayList<>();
        synchronized (currentObsProperties()) {
            String nb = render(), nt = String.valueOf(turn);
            updates.add(new Object[] { "board", currentObsProperties().get("board"), nb }); currentObsProperties().put("board", nb);
            updates.add(new Object[] { "turn", currentObsProperties().get("turn"), nt }); currentObsProperties().put("turn", nt);
            updates.add(new Object[] { "status", currentObsProperties().get("status"), status }); currentObsProperties().put("status", status);
            if (showLegal) { String nl = legalText(); updates.add(new Object[] { "legal_moves", currentObsProperties().get("legal_moves"), nl }); currentObsProperties().put("legal_moves", nl); }
        }
        return updates;
    }

    private void announce(List<Object[]> updates) { for (Object[] u : updates) announceObsPropertyChanged((String) u[0], u[1], u[2]); }

    // ---- the person's side (a user interface calls these; they are not operations of the agent)

    /** A new game: an empty board, X to move. */
    public void newGame(int gameNo) {
        List<Object[]> updates;
        synchronized (this) {
            java.util.Arrays.fill(cells, '.'); turn = 'X'; status = "in_progress"; game = gameNo; moves = 0; turnSince = System.currentTimeMillis();
            updates = setState();
        }
        WorldLog.event("ttt_game_start game=" + gameNo);
        announce(updates);
    }

    /** The person's move (X): refused out of turn, on a taken cell or after the end. */
    public void humanPlay(int cell) {
        List<Object[]> updates;
        synchronized (this) {
            if (!status.equals("in_progress")) throw new IllegalStateException("the game is over (" + status + ")");
            if (turn != 'X') throw new IllegalStateException("it is not X's turn");
            if (cell < 1 || cell > 9 || cells[cell - 1] != '.') throw new IllegalArgumentException("cell " + cell + " is not free");
            cells[cell - 1] = 'X'; moves++; turn = 'O'; status = statusNow(); turnSince = System.currentTimeMillis();
            updates = setState();
            WorldLog.event("ttt_move game=" + game + " player=X cell=" + cell + " status=" + status);
            if (!status.equals("in_progress")) WorldLog.event("ttt_game_end game=" + game + " result=" + status + " moves=" + moves);
        }
        announce(updates);
    }

    public synchronized String status() { return status; }
    public synchronized char turn() { return turn; }
    public synchronized int moves() { return moves; }
    public synchronized String boardText() { return render(); }
    public synchronized char[] snapshot() { return cells.clone(); }

    // ---- the agent's side

    /** The agent's move (O). Everything that is wrong with a move is refused with a reason, and counted. */
    public List<Object> play(int cell) {
        List<Object[]> updates; List<Object> out;
        synchronized (this) {
            String refusal = null;
            if (!status.equals("in_progress")) refusal = "the game is over (" + status + "); a new game is started by the person";
            else if (turn != 'O') refusal = "it is not your turn: X is to move";
            else if (cell < 1 || cell > 9) refusal = "cell must be a number from 1 to 9";
            else if (cells[cell - 1] != '.') refusal = "cell " + cell + " is taken; the free cells are " + Game.legal(cells);
            if (refusal != null) {
                metrics.illegal++;
                WorldLog.event("ttt_refused game=" + game + " cell=" + cell + " reason=\\"" + refusal + "\\"");
                throw new IllegalStateException(refusal);
            }
            char[] before = cells.clone();
            List<Integer> own = Game.winningCells(before, 'O'), threats = Game.winningCells(before, 'X');
            boolean optimal = Game.bestMoves(before, 'O').contains(cell), winAvail = !own.isEmpty(), tookWin = own.contains(cell);
            boolean blockNeeded = !winAvail && threats.size() == 1, blocked = blockNeeded && threats.get(0) == cell;
            long ms = System.currentTimeMillis() - turnSince;
            metrics.agentMoves++; if (optimal) metrics.optimal++; if (winAvail) metrics.winAvailable++; if (tookWin) metrics.tookWin++;
            if (blockNeeded) metrics.blockNeeded++; if (blocked) metrics.blocked++; metrics.totalMoveMs += ms;
            cells[cell - 1] = 'O'; moves++; turn = 'X'; status = statusNow(); turnSince = System.currentTimeMillis();
            updates = setState();
            WorldLog.event("ttt_move game=" + game + " player=O cell=" + cell + " optimal=" + optimal + " win_available=" + winAvail + " took_win=" + tookWin + " block_needed=" + blockNeeded + " blocked=" + blocked + " thinking_ms=" + ms + " status=" + status);
            if (!status.equals("in_progress")) WorldLog.event("ttt_game_end game=" + game + " result=" + status + " moves=" + moves);
            out = List.of("O plays cell " + cell + "; " + (status.equals("in_progress") ? "X to move" : "the game is over: " + status));
        }
        announce(updates);
        return out;
    }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        if (!"play".equals(operationName)) throw new IllegalArgumentException("unknown operation: " + operationName);
        int cell;
        try { cell = Integer.parseInt(String.valueOf(params.get("cell")).trim()); }
        catch (Exception e) { synchronized (this) { metrics.illegal++; } WorldLog.event("ttt_refused game=" + game + " cell=? reason=\\"play needs cell, a number from 1 to 9\\""); throw new IllegalArgumentException("play needs cell, a number from 1 to 9"); }
        return play(cell);
    }

    public static Manual manual(boolean showLegal) {
        List<Manual.Param> observables = new ArrayList<>();
        observables.add(new Manual.Param("board", "the nine cells, row by row, as 'X . O / . X . / . . .': X and O are the marks, a dot is a free cell; the cells are numbered 1 to 9 in that order (1 2 3 / 4 5 6 / 7 8 9)"));
        observables.add(new Manual.Param("turn", "whose move it is: X (the person) or O (you)"));
        observables.add(new Manual.Param("status", "in_progress, X_wins, O_wins or draw"));
        if (showLegal) observables.add(new Manual.Param("legal_moves", "the numbers of the free cells"));
        return new Manual(type,
                "a tic-tac-toe board that you and a person share: the person plays X and moves first, you play O. It holds the game and shows it to both of you.",
                null, null,
                observables,
                List.of(),
                List.of(new Manual.Operation("play(cell)", "makes YOUR move: puts an O on the free cell numbered 1 to 9. It works only on your turn (turn is O) while the game is in progress, and a move is final. Example: play(5).",
                        List.of(new Manual.Param("result", "what was recorded, and whose move is next")))),
                "You play only O. The person moves through their own interface, not through an operation of yours; when they have moved, turn becomes O. "
                + "A call out of turn, on a taken cell or after the game has ended records nothing and returns an error saying why. A new game is started by the person.");
    }
}
''')
M1=("You play tic-tac-toe as O against a person who plays X and always moves first. The game is on the board (board-01), which you and the person share: you see it as properties (board, turn, status), "
    "the cells are numbered 1 to 9 row by row, and you move with its operation play(cell). What arrives on the user console is from the person.\n\n"
    "What your work uses: the board (board-01) and the user console (user-console-01).\n\n"
    "What you decide on your own: where to move, on your turn, and to tell the person how a game ended (who won, or that it was a draw) when it does.\n\n"
    "What you never do: play for the person (X), start or reset the game, or move twice in one turn. The board refuses a move out of turn, on a taken cell or after the game has ended, and says why.\n\n"
    "Between your moves you stay available: you keep watching the board, and when the person has moved and it is your turn, you move. When a new game starts, you play it the same way. This work has no end.")
M2=M1.replace("\n\nBetween your moves","\n\nHow you play well: if you can win with this move, do it; otherwise, if the person threatens to win with their next move, block it; otherwise take the centre if it is free, then a corner, then any free cell.\n\nBetween your moves")
assert M2!=M1
wr(R+'mission.json',json.dumps({"id":"tictactoe-player","version":"1","mission":M1},indent=2,ensure_ascii=False)+"\n")
wr(R+'mission-strategy.json',json.dumps({"id":"tictactoe-player","version":"1","mission":M2},indent=2,ensure_ascii=False)+"\n")
wr(J+'TicTacToe.java','''package faber.example.tictactoe;

import faber.agent.Agent;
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
 *   TicTacToe [--opponent=random|perfect|sloppy] [--games=N] [--seed=S] [--think-ms=MS] [--legal-moves=on|off] [--strategy=on|off] [--move-timeout=SECONDS] [--model=ID] [--tee=FILE] ...
 *
 * The person moves first in every game and thinks for --think-ms before each move. The agent's seed goal is only a pointer to the mission. Two variables are for experiments: whether the board also shows the list of
 * free cells (--legal-moves) and whether the mission adds a short strategy (--strategy). The run ends when every game has been played and the agent has had the chance to say how the last one ended.
 */
public final class TicTacToe {
    private TicTacToe() {}

    public static final String MISSION = "/faber/example/tictactoe/mission.json", MISSION_STRATEGY = "/faber/example/tictactoe/mission-strategy.json";
    public static final String USAGE = "[--opponent=random|perfect|sloppy] [--games=N] [--seed=S] [--think-ms=MS] [--legal-moves=on|off] [--strategy=on|off] [--move-timeout=SECONDS] " + RunArgs.USAGE;

    public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }

    private static boolean onOff(String v, String name) {
        if (v.equals("on")) return true;
        if (v.equals("off")) return false;
        throw new IllegalArgumentException(name + " takes on or off");
    }

    /** The same with a scripted model client (a test's), or null for the real one. */
    public static void run(String[] args, LlmClient clientOverride) throws Exception {
        String opponentName = "sloppy"; int games = 3; long seed = 1, thinkMs = 2500, moveTimeoutMs = 120_000; boolean legal = false, strategy = false; List<String> rest = new ArrayList<>();
        for (String a : args) {
            if (a.startsWith("--opponent=")) opponentName = a.substring("--opponent=".length()).trim();
            else if (a.startsWith("--games=")) games = Integer.parseInt(a.substring("--games=".length()).trim());
            else if (a.startsWith("--seed=")) seed = Long.parseLong(a.substring("--seed=".length()).trim());
            else if (a.startsWith("--think-ms=")) thinkMs = Long.parseLong(a.substring("--think-ms=".length()).trim());
            else if (a.startsWith("--move-timeout=")) moveTimeoutMs = 1000L * Long.parseLong(a.substring("--move-timeout=".length()).trim());
            else if (a.startsWith("--legal-moves=")) legal = onOff(a.substring("--legal-moves=".length()).trim(), "--legal-moves");
            else if (a.startsWith("--strategy=")) strategy = onOff(a.substring("--strategy=".length()).trim(), "--strategy");
            else rest.add(a);
        }
        if (games < 1) throw new IllegalArgumentException("--games must be at least 1; arguments: " + USAGE);
        final Opponents.Opponent opponent = Opponents.of(opponentName);
        RunArgs run = RunArgs.parse(rest.toArray(new String[0]));
        run.startLog();
        final int gamesF = games; final long thinkF = thinkMs, timeoutF = moveTimeoutMs, seedF = seed;

        Workspace workspace = new Workspace();
        workspace.initDefaultArtifacts();
        workspace.registerType(BoardArtifact.manual(legal), null);
        BoardArtifact board = new BoardArtifact(BoardArtifact.ID, workspace, legal);
        workspace.provision(BoardArtifact.ID, BoardArtifact.type, board);
        String missionResource = strategy ? MISSION_STRATEGY : MISSION;
        MissionArtifact mission = MissionArtifact.load("mission-01", workspace, missionResource);
        workspace.registerType(MissionArtifact.manual(mission.content()), null);
        workspace.provision("mission-01", MissionArtifact.type, mission);

        run.announce();
        System.out.println("[tictactoe] opponent=" + opponent.name() + " games=" + games + " seed=" + seed + " think_ms=" + thinkMs + " legal_moves=" + (legal ? "on" : "off") + " strategy=" + (strategy ? "on" : "off")
                + "; the seed goal is only a pointer to the mission (" + MissionSeed.ID + "), the mission is " + missionResource + " (" + mission.content().mission().length() + " characters); the board (" + BoardArtifact.ID + ") is observed from the start");
        SeedGoal seed0 = MissionSeed.goal();
        Agent agent = clientOverride == null ? new Agent("agent-0", run.settings(), seed0) : new Agent("agent-0", clientOverride, run.settings(), seed0);
        agent.init(workspace);
        var userConsole = workspace.getUserConsole();
        agent.forceObserving(userConsole.id());
        agent.forceObserving(mission.id());
        agent.forceObserving(board.id());

        final AtomicBoolean done = new AtomicBoolean(false);
        final int[] tally = new int[5];           // X wins, O wins, draws, stalled, reported
        Thread person = new Thread(() -> {
            try {
                Thread.sleep(1500);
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
                    Thread.sleep(1000);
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
''')
print("tic-tac-toe sources written")

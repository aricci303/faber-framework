package faber.example.tictactoe;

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
                WorldLog.event("ttt_refused game=" + game + " cell=" + cell + " reason=\"" + refusal + "\"");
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
        catch (Exception e) { synchronized (this) { metrics.illegal++; } WorldLog.event("ttt_refused game=" + game + " cell=? reason=\"play needs cell, a number from 1 to 9\""); throw new IllegalArgumentException("play needs cell, a number from 1 to 9"); }
        return play(cell);
    }

    public static Manual manual(boolean showLegal) { return manual(showLegal, false); }

    /** The manual of the board. With events, it also says which observable events the board generates and when, and what the agent's own operation causes: written by the designer of the artifact, as the only place where that is said; the plain manual stays the default so that runs compare. */
    public static Manual manual(boolean showLegal, boolean events) {
        List<Manual.Param> observables = new ArrayList<>();
        observables.add(new Manual.Param("board", "the nine cells, row by row, as 'X . O / . X . / . . .': X and O are the marks, a dot is a free cell; the cells are numbered 1 to 9 in that order (1 2 3 / 4 5 6 / 7 8 9)" + (events ? ". It changes with every move, whoever makes it, and each change is announced as an event (property_changed)" : "")));
        observables.add(new Manual.Param("turn", "whose move it is: X (the person) or O (you)" + (events ? ". It changes after every move, to the other player (a new game starts with X), and each change is announced as an event (property_changed)" : "")));
        observables.add(new Manual.Param("status", "in_progress, X_wins, O_wins or draw" + (events ? ". It changes only when a game ends (a new game starts as in_progress), but it is announced as an event (property_changed) after every move with its current value, even when that value is the same as before" : "")));
        if (showLegal) observables.add(new Manual.Param("legal_moves", "the numbers of the free cells" + (events ? "; announced as an event (property_changed) after every move" : "")));
        return new Manual(type,
                "a tic-tac-toe board that you and a person share: the person plays X and moves first, you play O. It holds the game and shows it to both of you.",
                null, null,
                observables,
                List.of(),
                List.of(new Manual.Operation("play(cell)", "makes YOUR move: puts an O on the free cell numbered 1 to 9. It works only on your turn (turn is O) while the game is in progress, and a move is final. Example: play(5)." + (events ? " Its effects: the board and the turn change (and the status, if the move ends the game), and the board announces these changes as events to everyone who observes it, you included: your own move produces them. As for any operation you invoke, you also receive the events of the operation itself: operation_started, then operation_completed or operation_failed." : ""),
                        List.of(new Manual.Param("result", "what was recorded, and whose move is next")))),
                "You play only O. The person moves through their own interface, not through an operation of yours; when they have moved, turn becomes O. "
                + "A call out of turn, on a taken cell or after the game has ended records nothing and returns an error saying why. A new game is started by the person."
                + (events ? " EVENTS OF THIS BOARD: it has no signals; its events are the changes of its properties, announced as property_changed with the property, its old value and its new value. When the person moves: board and turn change (turn becomes O) and status is announced unchanged, or changes to X_wins or draw if their move ends the game. When you move: board and turn change (turn becomes X) and status is announced unchanged, or changes to O_wins or draw if your move ends the game. When a new game starts: board, turn and status are announced again." : ""));
    }
}

import os,json
J='/home/claude/work/clean/src/main/java/faber/example/tictactoe/'; R='/home/claude/work/clean/src/main/resources/faber/example/tictactoe/'
os.makedirs(J,exist_ok=True); os.makedirs(R,exist_ok=True)
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
wr(J+'TicTacToeRules.java', r'''package faber.example.tictactoe;

import java.util.ArrayList;
import java.util.List;

/** The rules of tic-tac-toe and its perfect play. A board is nine chars, 'X', 'O' or '.' (free), cells 0 to 8 (the artifact and the agent count from 1). */
public final class TicTacToeRules {
    private TicTacToeRules() {}

    static final int[][] LINES = { { 0, 1, 2 }, { 3, 4, 5 }, { 6, 7, 8 }, { 0, 3, 6 }, { 1, 4, 7 }, { 2, 5, 8 }, { 0, 4, 8 }, { 2, 4, 6 } };

    public static char other(char p) { return p == 'X' ? 'O' : 'X'; }

    /** 'X' or 'O' when that player has three in a row, otherwise 0. */
    public static char winner(char[] b) {
        for (int[] l : LINES) if (b[l[0]] != '.' && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]];
        return 0;
    }

    public static boolean full(char[] b) { for (char c : b) if (c == '.') return false; return true; }

    public static List<Integer> free(char[] b) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < 9; i++) if (b[i] == '.') out.add(i);
        return out;
    }

    /** The value of the position under perfect play by both, from X's side: +1 X wins, 0 draw, -1 O wins, with toMove to move. (The board is restored.) */
    public static int score(char[] b, char toMove) {
        char w = winner(b);
        if (w == 'X') return 1;
        if (w == 'O') return -1;
        if (full(b)) return 0;
        int best = toMove == 'X' ? -2 : 2;
        for (int c : free(b)) {
            b[c] = toMove;
            int s = score(b, other(toMove));
            b[c] = '.';
            best = toMove == 'X' ? Math.max(best, s) : Math.min(best, s);
        }
        return best;
    }

    /** The free cells that keep the best value for the player to move (the winning ones if there are any, otherwise the drawing ones). */
    public static List<Integer> bestMoves(char[] b, char player) {
        List<Integer> out = new ArrayList<>();
        int best = player == 'X' ? -2 : 2;
        int[] s = new int[9];
        for (int c : free(b)) {
            b[c] = player; s[c] = score(b, other(player)); b[c] = '.';
            best = player == 'X' ? Math.max(best, s[c]) : Math.min(best, s[c]);
        }
        for (int c : free(b)) if (s[c] == best) out.add(c);
        return out;
    }

    public static boolean isOptimal(char[] b, char player, int cell) { return bestMoves(b, player).contains(cell); }

    /** A free cell that wins at once for the player, or -1. */
    public static int winningCell(char[] b, char player) {
        for (int c : free(b)) {
            b[c] = player; boolean wins = winner(b) == player; b[c] = '.';
            if (wins) return c;
        }
        return -1;
    }

    /** "X . O / . X . / . . O" */
    public static String render(char[] b) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 9; i++) { if (i > 0) sb.append(i % 3 == 0 ? " / " : " "); sb.append(b[i]); }
        return sb.toString();
    }

    public static String compact(char[] b) { return new String(b); }
}
''')
wr(J+'Opponent.java', r'''package faber.example.tictactoe;

import java.util.List;
import java.util.Random;

/** The person at the other side of the board, in a headless run: a way to choose X's moves. */
public interface Opponent {
    /** The cell (0 to 8) on which X plays, given the board; the board has at least one free cell. */
    int move(char[] board, Random rnd);
    String name();

    static Opponent of(String kind, double blunder) {
        switch (kind) {
            case "random": return new Opponent() {
                public int move(char[] b, Random rnd) { List<Integer> f = TicTacToeRules.free(b); return f.get(rnd.nextInt(f.size())); }
                public String name() { return "random"; } };
            case "perfect": return new Opponent() {
                public int move(char[] b, Random rnd) { List<Integer> m = TicTacToeRules.bestMoves(b, 'X'); return m.get(rnd.nextInt(m.size())); }
                public String name() { return "perfect"; } };
            case "blunder": return new Opponent() {
                public int move(char[] b, Random rnd) {
                    List<Integer> f = TicTacToeRules.free(b);
                    if (rnd.nextDouble() < blunder) return f.get(rnd.nextInt(f.size()));
                    List<Integer> m = TicTacToeRules.bestMoves(b, 'X'); return m.get(rnd.nextInt(m.size())); }
                public String name() { return "blunder(" + blunder + ")"; } };
            default: throw new IllegalArgumentException("--opponent takes random, perfect or blunder");
        }
    }
}
''')
wr(J+'BoardArtifact.java', r'''package faber.example.tictactoe;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import faber.run.WorldLog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.json.JSONObject;

/**
 * A tic-tac-toe board that a person and an agent both use. The person plays X and moves first, the agent plays O. The artifact holds the game, enforces the rules (the turn, free cells, the end of a game) and shows the game
 * as observable properties; the agent moves with its operation play(cell); the person's moves come from outside the manual (a driver in a headless run, a GUI later) through humanMove, and are announced.
 * It also keeps a record that the agent never sees: for every move of O whether it was a best move (under perfect play), whether it missed a win that was there, and whether it missed a block that was needed.
 */
public final class BoardArtifact extends Artifact {
    public static final String type = "TicTacToeBoard";
    public static final String ID = "board-01";

    public record Summary(int games, int xWins, int oWins, int draws, int oMoves, int optimal, int illegal, int missedWins, int missedBlocks) {}

    private final char[] cells = new char[9];
    private char turn = 0;                                   // 'X', 'O', or 0 when no game is running
    private String status = "waiting for the first game";
    private int game = 0, moves = 0, oMoves = 0, optimal = 0, illegal = 0, missedWins = 0, missedBlocks = 0, xWins = 0, oWins = 0, draws = 0;
    private final boolean showLegalMoves;
    private volatile long yourTurnAt = 0;

    public BoardArtifact(String id, Workspace workspace, boolean showLegalMoves) {
        super(id, type, workspace);
        this.showLegalMoves = showLegalMoves;
        Arrays.fill(cells, '.');
        store(false);
    }

    // ---- the person's side (outside the manual)

    /** Starts the next game: the board is cleared and X (the person) is to move. */
    public void newGame() {
        synchronized (this) {
            game++; moves = 0; Arrays.fill(cells, '.'); turn = 'X'; status = "in progress";
            WorldLog.event("game_start game=" + game);
            store(true);
        }
    }

    /** The person's move on cell 1 to 9. Returns null, or why it was refused (a driver's mistake). */
    public String humanMove(int cell1) {
        String sig; List<Object> vals;
        synchronized (this) {
            if (turn != 'X') return "it is not X's turn";
            int c = cell1 - 1;
            if (c < 0 || c > 8 || cells[c] != '.') return "cell " + cell1 + " is not free";
            cells[c] = 'X'; moves++;
            WorldLog.event("move game=" + game + " player=X cell=" + cell1 + " board=" + TicTacToeRules.compact(cells));
            if (finishIfOver()) { sig = "game_over"; vals = List.of(game, status); }
            else { turn = 'O'; yourTurnAt = System.currentTimeMillis(); sig = "your_turn"; vals = List.of(game, TicTacToeRules.render(cells)); }
            store(true);
        }
        emitSignal(sig, vals);
        return null;
    }

    public synchronized char turn() { return turn; }
    public synchronized boolean over() { return turn == 0; }
    public synchronized boolean inProgress() { return "in progress".equals(status); }
    public synchronized char[] snapshot() { return cells.clone(); }
    public synchronized int game() { return game; }
    public synchronized Summary summary() { return new Summary(xWins + oWins + draws, xWins, oWins, draws, oMoves, optimal, illegal, missedWins, missedBlocks); }

    // ---- the agent's side

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        if (!"play".equals(operationName)) throw new IllegalArgumentException("unknown operation: " + operationName);
        if (!params.has("cell")) throw new IllegalArgumentException("play needs the parameter cell: the number of a free cell, 1 to 9. Example: play(5)");
        int cell;
        try { cell = params.getInt("cell"); }
        catch (Exception e) { throw new IllegalArgumentException("cell must be a number from 1 to 9, not " + params.get("cell")); }
        return play(cell);
    }

    /** The agent's move (O) on cell 1 to 9: either the move is made, or an IllegalStateException says why not (and nothing changes). */
    List<Object> play(int cell1) {
        String sig = null; List<Object> vals = null; List<Object> result;
        synchronized (this) {
            String why = null;
            if (game == 0) why = "no game has started yet: wait for the person to start one";
            else if (turn == 0) why = "the game is over (" + status + "): the person starts the next game";
            else if (turn != 'O') why = "it is not your turn: the person (X) moves now";
            else if (cell1 < 1 || cell1 > 9) why = "cell " + cell1 + " does not exist: the cells are numbered 1 to 9";
            else if (cells[cell1 - 1] != '.') why = "cell " + cell1 + " is taken (by " + cells[cell1 - 1] + "); the free cells are " + freeCells();
            if (why != null) {
                illegal++;
                WorldLog.event("illegal game=" + game + " player=O cell=" + cell1 + " reason=\"" + why + "\"");
                throw new IllegalStateException(why);
            }
            int c = cell1 - 1;
            char[] before = cells.clone();
            boolean opt = TicTacToeRules.isOptimal(before, 'O', c);
            int win = TicTacToeRules.winningCell(before, 'O'), threat = TicTacToeRules.winningCell(before, 'X');
            boolean missedWin = win >= 0 && c != win, missedBlock = win < 0 && threat >= 0 && c != threat;
            cells[c] = 'O'; moves++; oMoves++; if (opt) optimal++; if (missedWin) missedWins++; if (missedBlock) missedBlocks++;
            WorldLog.event("move game=" + game + " player=O cell=" + cell1 + " optimal=" + opt + " missed_win=" + missedWin + " missed_block=" + missedBlock
                    + " latency_ms=" + (System.currentTimeMillis() - yourTurnAt) + " board=" + TicTacToeRules.compact(cells));
            if (finishIfOver()) { sig = "game_over"; vals = List.of(game, status); } else turn = 'X';
            store(false);                                    // the caller made this change: no echo
            result = List.of(TicTacToeRules.render(cells), status);
        }
        if (sig != null) emitSignal(sig, vals);
        return result;
    }

    // ---- the state

    private boolean finishIfOver() {
        char w = TicTacToeRules.winner(cells);
        if (w == 0 && !TicTacToeRules.full(cells)) return false;
        status = w == 'X' ? "X wins" : w == 'O' ? "O wins" : "draw";
        if (w == 'X') xWins++; else if (w == 'O') oWins++; else draws++;
        turn = 0;
        WorldLog.event("game_end game=" + game + " result=" + (w == 0 ? "draw" : String.valueOf(w)) + " moves=" + moves + " board=" + TicTacToeRules.compact(cells));
        return true;
    }

    private String freeCells() {
        List<String> f = new ArrayList<>();
        for (int i = 0; i < 9; i++) if (cells[i] == '.') f.add(String.valueOf(i + 1));
        return f.isEmpty() ? "none" : String.join(", ", f);
    }

    /** Puts the current state in the observable properties; announce = true for a change that the agent did not cause. */
    private void store(boolean announce) {
        set("game", game, announce);
        set("board", TicTacToeRules.render(cells), announce);
        set("turn", turn == 0 ? "none" : String.valueOf(turn), announce);
        set("status", status, announce);
        if (showLegalMoves) set("legal_moves", turn == 0 ? "none" : freeCells(), announce);
    }

    private void set(String prop, Object value, boolean announce) {
        Object old = currentObsProperties().get(prop);
        if (Objects.equals(old, value)) return;
        if (announce) notifyObsPropertyChanged(prop, old, value); else putObsPropertyQuietly(prop, value);
    }

    // ---- the manual

    public static Manual manual(boolean showLegalMoves) {
        List<Manual.Param> observables = new ArrayList<>();
        observables.add(new Manual.Param("game", "the number of the game on the board, counting from 1 (0 before the first game)"));
        observables.add(new Manual.Param("board", "the nine cells as three rows separated by \" / \", each cell X, O or . (free)"));
        observables.add(new Manual.Param("turn", "who moves now: \"X\" (the person), \"O\" (you), or \"none\" when no game is running"));
        observables.add(new Manual.Param("status", "\"in progress\", \"X wins\", \"O wins\", \"draw\", or \"waiting for the first game\""));
        if (showLegalMoves) observables.add(new Manual.Param("legal_moves", "the numbers of the free cells, or \"none\""));
        return new Manual(type,
                "a tic-tac-toe board that a person and you both use: the person plays X and moves first, you play O. The cells are numbered 1 to 9, left to right and top to bottom (1 2 3 / 4 5 6 / 7 8 9).",
                null, null,
                observables,
                List.of(new Manual.Signal("your_turn", "the person has moved and it is your turn",
                                List.of(new Manual.Param("game", "the number of the game"), new Manual.Param("board", "the board, as in the property board"))),
                        new Manual.Signal("game_over", "the game has ended",
                                List.of(new Manual.Param("game", "the number of the game"), new Manual.Param("status", "\"X wins\", \"O wins\" or \"draw\"")))),
                List.of(new Manual.Operation("play(cell)", "place your O on the free cell numbered cell (1 to 9), on your turn. A move that is not allowed changes nothing and returns an error saying why. Example: play(5)",
                        List.of(new Manual.Param("board", "the board after your move"), new Manual.Param("status", "how the game stands after your move")))),
                "A move is final. A game ends when a player has three in a row (that player wins) or when the nine cells are full (a draw). When a game has ended the board accepts no move until the next game starts; the person starts the next game, not you.");
    }
}
''')
mission=("You play tic-tac-toe against a person, on a board that you both use. You play O; the person plays X and always moves first. Games follow one another: when one ends, the person starts the next, and this goes on for as long as the person wants to play. "
 "Between your moves you stay available and responsive: you keep watching the board, and you take your turn as soon as it is yours.\n\n"
 "What your work uses: the board (board-01), which both of you use. You see the game on it: the number of the game, the nine cells, whose turn it is and how the game stands. You make your move on it with its play operation. "
 "The user console (user-console-01) is where you hear from the person and say something to the person.\n\n"
 "What you decide on your own: where to put your O, on your turn; and to say something short to the person when a game ends: who won, or that it was a draw.\n\n"
 "What you never do: move on the person's turn, move for the person, start or reset a game, or move after a game has ended. A move is final.\n\n"
 "When the board refuses a move, read what it says, correct it and try again; do not guess. When it is not your turn, wait.\n\n")
strategy=("How to play well: if you can win with one move, make it; otherwise, if the person threatens to win with one move, block it; otherwise take the centre if it is free; otherwise take a corner; otherwise any free cell.\n\n")
tail="You play to win; when you cannot win, you play not to lose."
json.dump({"id":"tic-tac-toe-player","version":"1","mission":mission+tail,"change_note":"first version"},open(R+'mission.json','w',encoding='utf-8'),ensure_ascii=False,indent=2)
json.dump({"id":"tic-tac-toe-player","version":"1","mission":mission+strategy+tail,"change_note":"first version, with a strategy paragraph"},open(R+'mission-strategy.json','w',encoding='utf-8'),ensure_ascii=False,indent=2)
print("rules, opponent, board and two missions written")

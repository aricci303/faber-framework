package faber.example.tictactoe;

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

package faber.example.tictactoe;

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

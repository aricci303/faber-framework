package faber.example.tictactoe;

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

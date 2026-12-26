package faber.example.tictactoe;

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

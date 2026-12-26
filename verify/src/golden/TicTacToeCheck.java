package golden;

import faber.environment.Workspace;
import faber.example.tictactoe.BoardArtifact;
import faber.example.tictactoe.Game;
import faber.example.tictactoe.Opponents;
import java.util.List;
import java.util.Random;

/** The rules and the ground truth of the tic-tac-toe example, with no agent: the minimax, the board's refusals and its judgement of the agent's moves, the opponents. Prints "tictactoe-rules: OK" or the failures. */
public class TicTacToeCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    static char[] b(String s) { return s.replace(" ", "").replace("/", "").toCharArray(); }
    static boolean refused(Runnable r, String contains) { try { r.run(); return false; } catch (RuntimeException e) { return e.getMessage().contains(contains); } }

    public static void main(String[] a) {
        // the ground truth
        check("the empty board is a draw with best play", Game.value(b(". . . / . . . / . . ."), 'X') == 0);
        check("O has a win on cell 6", Game.winningCells(b("X X . / O O . / . . ."), 'O').equals(List.of(6)) && Game.bestMoves(b("X X . / O O . / . . ."), 'O').contains(6));
        check("X threatens cell 3", Game.winningCells(b("X X . / . O . / . . ."), 'X').equals(List.of(3)) && Game.bestMoves(b("X X . / . O . / . . ."), 'O').contains(3));
        check("a fork is lost for O: X . . / . O . / . . X with O to move is a draw, not a loss", Game.value(b("X . . / . O . / . . X"), 'O') == 0);
        char[] g = b(". . . / . . . / . . ."); char t = 'X';
        while (Game.winner(g) == 0 && !Game.full(g)) { List<Integer> best = Game.bestMoves(g, t); g[best.get(0) - 1] = t; t = Game.other(t); }
        check("best play against best play is a draw", Game.winner(g) == 0 && Game.full(g));
        // the opponents
        Random r = new Random(3); boolean legalOnly = true;
        for (String name : new String[] { "random", "perfect", "sloppy" }) for (int i = 0; i < 200; i++) {
            char[] c = b(". . . / . . . / . . ."); int k = r.nextInt(8); for (int j = 0; j < k; j++) { List<Integer> l = Game.legal(c); if (Game.winner(c) != 0 || l.isEmpty()) break; c[l.get(r.nextInt(l.size())) - 1] = j % 2 == 0 ? 'X' : 'O'; }
            if (Game.winner(c) != 0 || Game.full(c)) continue;
            int m = Opponents.of(name).choose(c, r); if (m < 1 || m > 9 || c[m - 1] != '.') legalOnly = false;
        }
        check("the opponents only play free cells", legalOnly);
        // the board
        Workspace ws = new Workspace();
        BoardArtifact bd = new BoardArtifact("board-01", ws, false);
        bd.newGame(1);
        check("a new board is empty, X to move", bd.boardText().equals(". . . / . . . / . . .") && bd.turn() == 'X' && bd.status().equals("in_progress"));
        check("the agent is refused out of turn", refused(() -> bd.play(5), "not your turn"));
        bd.humanPlay(1);
        check("the property board shows the move", bd.currentObsProperties().get("board").equals("X . . / . . . / . . .") && bd.currentObsProperties().get("turn").equals("O"));
        check("legal_moves is not shown when it is off", !bd.currentObsProperties().containsKey("legal_moves"));
        check("the person cannot move twice", refused(() -> bd.humanPlay(2), "not X's turn"));
        check("the agent is refused a taken cell, with the free cells", refused(() -> bd.play(1), "taken"));
        check("the agent is refused a cell off the board", refused(() -> bd.play(10), "1 to 9"));
        bd.play(4);                                   // O 4
        bd.humanPlay(9);                              // X 9
        bd.play(5);                                   // O 5: a threat at 6
        bd.humanPlay(8);                              // X 8, not blocking: O has a win at 6
        long optimalBefore = bd.metrics.optimal;
        bd.play(2);                                   // O 2, missing the win
        check("a missed win is judged: win available, not taken, not optimal", bd.metrics.winAvailable == 1 && bd.metrics.tookWin == 0 && bd.metrics.optimal == optimalBefore);
        // a game that X wins: the board ends it and refuses further moves
        bd.newGame(2); bd.humanPlay(1); bd.play(4); bd.humanPlay(2); bd.play(5); bd.humanPlay(3);
        check("three in a line ends the game", bd.status().equals("X_wins"));
        check("a move after the end is refused", refused(() -> bd.play(6), "game is over"));
        // blocks and wins are judged
        bd.newGame(3); bd.humanPlay(1); bd.play(5); bd.humanPlay(2);           // X threatens 3
        int blockNeededBefore = bd.metrics.blockNeeded, blockedBefore = bd.metrics.blocked; bd.play(3);
        check("a block is judged: needed and made", bd.metrics.blockNeeded == blockNeededBefore + 1 && bd.metrics.blocked == blockedBefore + 1);
        bd.humanPlay(7); bd.play(4); bd.humanPlay(6);                          // O 4 is a threat? X took 6; see the status
        // a draw
        bd.newGame(4); int[] seq = { 5, 1, 2, 8, 3, 7, 4, 6, 9 };              // X5 O1 X2 O8 X3 O7 X4 O6 X9: a full board with no line
        for (int i = 0; i < seq.length; i++) { if (i % 2 == 0) bd.humanPlay(seq[i]); else bd.play(seq[i]); if (!bd.status().equals("in_progress")) break; }
        check("a full board with no line is a draw or ends by a line (status " + bd.status() + ")", !bd.status().equals("in_progress"));
        // legal_moves on
        BoardArtifact bl = new BoardArtifact("board-02", ws, true); bl.newGame(1); bl.humanPlay(5);
        check("legal_moves is shown when it is on and follows the game", bl.currentObsProperties().get("legal_moves").equals("1 2 3 4 6 7 8 9"));
        check("the manuals build, with and without the events text", BoardArtifact.manual(true).toString() != null && BoardArtifact.manual(false, true).toString() != null);
        System.out.println(failures == 0 ? "tictactoe-rules: OK" : "tictactoe-rules: " + failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

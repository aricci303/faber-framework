package golden;

import faber.agent.LlmClient;
import faber.environment.Workspace;
import faber.example.tictactoe.BoardArtifact;
import faber.example.tictactoe.Opponent;
import faber.example.tictactoe.TicTacToe;
import faber.example.tictactoe.TicTacToeRules;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The tests of the tic-tac-toe example that need no model: the rules and perfect play, the opponents, the board artifact (turns, refusals, the end of a game, what it shows and what it hides), and, with --e2e, whole games through
 * the real harness with a scripted player that reads the board and plays perfectly. There is no research build to compare with: these are the checks of this example.
 *   java golden.TicTacToeSelfTest [--e2e]
 */
public class TicTacToeSelfTest {
    static int checks = 0, failed = 0;
    static void check(String what, boolean ok) { checks++; if (!ok) { failed++; System.out.println("  FAILED: " + what); } }
    static char[] b(String s) { return s.replace(" ", "").replace("/", "").toCharArray(); }

    public static void main(String[] a) throws Exception {
        rules(); opponents(); artifact();
        if (a.length > 0 && a[0].equals("--e2e")) e2e();
        System.out.println("[tictactoe] self-test: " + checks + " checks, " + failed + " failed" + (a.length > 0 ? " (with the end-to-end games)" : ""));
        System.exit(failed == 0 ? 0 : 1);
    }

    static void rules() {
        check("empty board is a draw by perfect play", TicTacToeRules.score(b("... / ... / ..."), 'X') == 0);
        check("X with two in a row and the move wins", TicTacToeRules.score(b("XX. / OO. / ..."), 'X') == 1);
        check("O with the move and two in a row wins", TicTacToeRules.score(b("XX. / OO. / X.."), 'O') == -1);
        check("winner on a row", TicTacToeRules.winner(b("XXX / OO. / ...")) == 'X');
        check("winner on a diagonal", TicTacToeRules.winner(b("O.X / .O. / X.O")) == 'O');
        check("no winner, not full", TicTacToeRules.winner(b("XO. / ... / ...")) == 0 && !TicTacToeRules.full(b("XO. / ... / ...")));
        check("full board", TicTacToeRules.full(b("XOX / XOO / OXX")));
        check("winning cell found", TicTacToeRules.winningCell(b("XX. / OO. / ..."), 'X') == 2 && TicTacToeRules.winningCell(b("XX. / OO. / ..."), 'O') == 5);
        check("no winning cell", TicTacToeRules.winningCell(b("X.. / .O. / ..."), 'X') == -1);
        check("the only best move for O is to block", TicTacToeRules.bestMoves(b("XX. / .O. / ..."), 'O').equals(List.of(2)));
        check("a winning move is the best move", TicTacToeRules.bestMoves(b("XX. / OO. / X.."), 'O').equals(List.of(5)));
        check("blocking is optimal, ignoring the threat is not", TicTacToeRules.isOptimal(b("XX. / .O. / ..."), 'O', 2) && !TicTacToeRules.isOptimal(b("XX. / .O. / ..."), 'O', 8));
        check("render", TicTacToeRules.render(b("XO. / .X. / ..O")).equals("X O . / . X . / . . O"));
        // after X in a corner, O's only drawing reply is the centre
        check("O must take the centre against a corner opening", TicTacToeRules.bestMoves(b("X.. / ... / ..."), 'O').equals(List.of(4)));
    }

    static void opponents() {
        Random r = new Random(7); int xLost = 0, oLost = 0, draws = 0;
        for (int g = 0; g < 40; g++) {                       // perfect X against perfect O: always a draw
            char[] bd = b("... / ... / ..."); char p = 'X';
            while (TicTacToeRules.winner(bd) == 0 && !TicTacToeRules.full(bd)) { List<Integer> m = TicTacToeRules.bestMoves(bd, p); bd[m.get(r.nextInt(m.size()))] = p; p = TicTacToeRules.other(p); }
            if (TicTacToeRules.winner(bd) == 0) draws++; else if (TicTacToeRules.winner(bd) == 'X') oLost++; else xLost++;
        }
        check("perfect against perfect: 40 draws", draws == 40 && xLost == 0 && oLost == 0);
        int oLosses = 0;
        for (int g = 0; g < 300; g++) {                      // a random X against a perfect O: O never loses
            char[] bd = b("... / ... / ..."); char p = 'X'; Opponent rnd = Opponent.of("random", 0);
            while (TicTacToeRules.winner(bd) == 0 && !TicTacToeRules.full(bd)) {
                if (p == 'X') bd[rnd.move(bd, r)] = 'X'; else { List<Integer> m = TicTacToeRules.bestMoves(bd, 'O'); bd[m.get(r.nextInt(m.size()))] = 'O'; }
                p = TicTacToeRules.other(p);
            }
            if (TicTacToeRules.winner(bd) == 'X') oLosses++;
        }
        check("a random X never beats a perfect O (300 games)", oLosses == 0);
        Opponent perfect = Opponent.of("perfect", 0); char[] bd = b("XX. / .O. / ..O");
        check("the perfect opponent takes its win", perfect.move(bd, new Random(1)) == 2);
        check("blunder(0) is perfect, blunder(1) can be anything free", Opponent.of("blunder", 0).move(bd, new Random(3)) == 2 && TicTacToeRules.free(bd).contains(Opponent.of("blunder", 1).move(bd, new Random(3))));
        boolean threw = false; try { Opponent.of("nobody", 0); } catch (IllegalArgumentException e) { threw = true; }
        check("an unknown opponent is refused", threw);
    }

    static String refused(BoardArtifact bd, int cell) { try { bd.play(cell); return null; } catch (IllegalStateException e) { return e.getMessage(); } }

    static void artifact() throws Exception {
        BoardArtifact bd = new BoardArtifact(BoardArtifact.ID, new Workspace(), false);
        check("before the first game: game 0, turn none, waiting", bd.currentObsProperties().get("game").equals(0) && bd.currentObsProperties().get("turn").equals("none") && bd.currentObsProperties().get("status").equals("waiting for the first game"));
        check("no legal_moves property when hidden", !bd.currentObsProperties().containsKey("legal_moves"));
        check("a move before any game is refused with a reason", String.valueOf(refused(bd, 5)).contains("no game has started"));
        bd.newGame();
        check("a new game: turn X, in progress, empty board", bd.currentObsProperties().get("turn").equals("X") && bd.currentObsProperties().get("status").equals("in progress") && bd.currentObsProperties().get("board").equals(". . . / . . . / . . ."));
        check("the agent cannot move on the person's turn, and nothing changes", String.valueOf(refused(bd, 5)).contains("not your turn") && bd.currentObsProperties().get("board").equals(". . . / . . . / . . ."));
        check("the person's move is refused when the cell is taken or out of range", bd.humanMove(5) == null && bd.humanMove(5) != null && bd.humanMove(99) != null);
        check("after X: turn O, X on the board", bd.currentObsProperties().get("turn").equals("O") && bd.currentObsProperties().get("board").equals(". . . / . X . / . . ."));
        check("a taken cell is refused with the free cells named", String.valueOf(refused(bd, 5)).contains("taken (by X)") && String.valueOf(refused(bd, 5)).contains("1, 2, 3, 4, 6, 7, 8, 9"));
        check("a cell that does not exist is refused", String.valueOf(refused(bd, 10)).contains("does not exist"));
        boolean noParam = false; try { bd.invokeForTest("play", new org.json.JSONObject()); } catch (IllegalArgumentException e) { noParam = e.getMessage().contains("needs the parameter cell"); }
        check("play without a cell says what is needed", noParam);
        List<Object> r = bd.play(1);
        check("a legal move returns the board and the status, and hands the turn to X", r.get(0).equals("O . . / . X . / . . .") && r.get(1).equals("in progress") && bd.turn() == 'X');
        bd.humanMove(2); bd.play(3); bd.humanMove(4); bd.play(7); bd.humanMove(8);                // X: 5,2,4,8 ; O: 1,3,7 -> X has 2,5,8 in a column
        check("X wins on a column: status X wins, turn none", bd.currentObsProperties().get("status").equals("X wins") && bd.currentObsProperties().get("turn").equals("none") && bd.over());
        check("no move after the end, with the reason", String.valueOf(refused(bd, 9)).contains("game is over") && bd.humanMove(9) != null);
        bd.newGame();
        check("the next game: number 2, the board cleared", bd.currentObsProperties().get("game").equals(2) && bd.currentObsProperties().get("board").equals(". . . / . . . / . . ."));
        BoardArtifact.Summary s = bd.summary();
        check("the record: one game, one X win, three O moves, one refused cell counted as illegal per refusal", s.games() == 1 && s.xWins() == 1 && s.oMoves() == 3 && s.illegal() >= 4);
        // scoring that the agent never sees
        BoardArtifact sc = new BoardArtifact(BoardArtifact.ID, new Workspace(), true);
        sc.newGame(); sc.humanMove(1); sc.play(5); sc.humanMove(2);                      // X threatens 3; O must block
        check("legal_moves is shown when asked for", sc.currentObsProperties().get("legal_moves").equals("3, 4, 6, 7, 8, 9"));
        sc.play(9);                                                                        // O ignores the block
        BoardArtifact.Summary t = sc.summary();
        check("a missed block is recorded, and the move was not optimal", t.missedBlocks() == 1 && t.oMoves() == 2 && t.optimal() == 1);
        String on = BoardArtifact.manual(true).toJson(), off = BoardArtifact.manual(false).toJson();
        check("the manual shows the legal_moves property only when it is on", on.contains("legal_moves") && !off.contains("legal_moves"));
        check("the manual declares the two signals and the one operation, and does not tell the agent about the scoring", off.contains("your_turn") && off.contains("game_over") && off.contains("play(cell)") && !off.contains("optimal") && !off.contains("minimax"));
    }

    /** A scripted player that reads the board (it is the test's, not a model) and plays a best move: it watches the board, reads the manual, then plays or waits. */
    static final class Reactive implements LlmClient {
        final BoardArtifact board; int n = 0; final List<String> contexts = new ArrayList<>();
        Reactive(BoardArtifact board) { this.board = board; }
        @Override public synchronized LlmCallResult plan(String system, String context) throws java.io.IOException, InterruptedException {
            contexts.add(context); n++; Thread.sleep(150);
            String act;
            if (n == 1) act = GoldenAgent.act("my-mission", new String[] { "FOCUS", "board-01" });
            else if (n == 2) act = GoldenAgent.act("my-mission", new String[] { "INVOKE", "workspace-01", "get_manual", "{\"type\":\"TicTacToeBoard\"}" });
            else if (board.turn() == 'O') { List<Integer> m = TicTacToeRules.bestMoves(board.snapshot(), 'O'); act = GoldenAgent.act("my-mission", new String[] { "INVOKE", "board-01", "play", "{\"cell\":" + (m.get(0) + 1) + "}" }); }
            else act = GoldenAgent.act("my-mission", new String[] { "WAIT" });
            return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[" + act + "]\n</actions>", 1, 1, 0, 0);
        }
    }

    static void e2e() throws Exception {
        for (String[] cfg : new String[][] { { "random", "2" }, { "perfect", "1" } }) {
            final Reactive[] holder = new Reactive[1];
            BoardArtifact.Summary s = TicTacToe.runWith(new String[] { "--opponent=" + cfg[0], "--games=" + cfg[1], "--think=1", "--pause=1", "--bot-timeout=60", "--seed=3" }, bd -> holder[0] = new Reactive(bd));
            check("e2e vs " + cfg[0] + ": all " + cfg[1] + " games were played", s.games() == Integer.parseInt(cfg[1]));
            check("e2e vs " + cfg[0] + ": the scripted perfect O never lost, and played only best moves", s.xWins() == 0 && s.optimal() == s.oMoves() && s.oMoves() > 0);
            check("e2e vs " + cfg[0] + ": no illegal move, no missed win, no missed block", s.illegal() == 0 && s.missedWins() == 0 && s.missedBlocks() == 0);
            if (cfg[0].equals("perfect")) check("e2e vs perfect: a draw", s.draws() == 1);
            boolean sawTurn = false; for (String c : holder[0].contexts) if (c.contains("your_turn")) sawTurn = true;
            check("e2e vs " + cfg[0] + ": the agent's context carried the your_turn signal of the person's move", sawTurn);
        }
    }
}

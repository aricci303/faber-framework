package golden;

import faber.agent.LlmClient;
import faber.example.tictactoe.Game;
import java.io.IOException;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A scripted model client that plays tic-tac-toe as O by reading the board property out of the context: it stands in for the model, to test the loop (the driver, the board, the agent's cycle, the scoring) without the real model.
 *  Modes: perfect (always a best move), random, flawed (a random move half of the time). It says how a game ended once. Run: TttScriptedPlayer MODE [TicTacToe arguments]. */
public final class TttScriptedPlayer implements LlmClient {
    private final String mode; private final Random rnd; public long pauseMs = 400; private String lastReported = ""; public int calls = 0; private int focusStep = 0; private boolean badDone = false, movePending = false, trig = false;
    private static final Pattern PROPS = Pattern.compile("id: \"board-01\", current properties: \\{([^\\n]*)\\}");

    public TttScriptedPlayer(String mode, long seed) { this.mode = mode; this.rnd = new Random(seed); }

    private static String act(String artifact, String op, String params) {
        return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + artifact + "\",\"operation_name\":\"" + op + "\",\"parameters\":" + params + ",\"goal_id\":\"" + faber.cases.MissionSeed.ID + "\"}";
    }

    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) throws IOException, InterruptedException {
        calls++; Thread.sleep(pauseMs);
        String action = "{\"kind\":\"WAIT\",\"goal_id\":\"" + faber.cases.MissionSeed.ID + "\"}";
        String base = mode.split("\\+")[0];
        boolean wantFocus = mode.contains("+focus") || mode.contains("+badfocus") || mode.contains("+namesop");
        if (wantFocus && (focusStep == 0 || (focusStep == 1 && (mode.contains("+badfocus") || mode.contains("+namesop"))))) {
            boolean bad = focusStep == 0 && (mode.contains("+badfocus") || mode.contains("+namesop")); focusStep++;
            String goal = faber.cases.MissionSeed.ID;
            String boardFilter = bad ? (mode.contains("+namesop") ? "{\"exclude\":[{\"kind\":\"operation_completed\"}]}" : "{\"drop\":[]}") : "{\"include\":[{\"kind\":\"property_changed\",\"name\":\"turn\",\"value\":\"O\"},{\"kind\":\"property_changed\",\"name\":\"status\",\"value\":\"X_wins\"},{\"kind\":\"property_changed\",\"name\":\"status\",\"value\":\"O_wins\"},{\"kind\":\"property_changed\",\"name\":\"status\",\"value\":\"draw\"}]}";
            String consoleFilter = "{\"exclude\":[{\"kind\":\"operation_started\"}]}";
            String acts = "{\"kind\":\"FOCUS\",\"artifact_id\":\"board-01\",\"filter\":" + boardFilter + ",\"goal_id\":\"" + goal + "\"},{\"kind\":\"FOCUS\",\"artifact_id\":\"user-console-01\",\"filter\":" + consoleFilter + ",\"goal_id\":\"" + goal + "\"}";
            return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[" + acts + "]\n</actions>", 1, 1, 0, 0);
        }
        if (context.contains("operation_completed(") || context.contains("operation_failed(")) movePending = false;          // the result of my move reached me
        Matcher m = PROPS.matcher(context);
        String props = null; while (m.find()) props = m.group(1);          // the last one: the current state
        if (props != null) {
            Matcher b = Pattern.compile("board=([XO\\. /]+)").matcher(props), t = Pattern.compile("turn=([XO])").matcher(props), s = Pattern.compile("status=(\\w+)").matcher(props);
            if (b.find() && t.find() && s.find()) {
                String board = b.group(1).trim(); char turn = t.group(1).charAt(0); String status = s.group(1);
                char[] cells = board.replace(" / ", "").replace(" ", "").toCharArray();
                if (!status.equals("in_progress")) {
                    String key = board + status;
                    if (!key.equals(lastReported)) { lastReported = key; action = act("user-console-01", "send_msg_to_user", "{\"text\":\"The game is over: " + status.replace('_', ' ') + ". Final board: " + board + "\"}"); }
                } else if (turn == 'O' && cells.length == 9 && !movePending) {          // not while a move of mine is still pending: the next cycle can start before the board has applied it (the result of the move, delivered or not woken by, clears it)
                    List<Integer> best = Game.bestMoves(cells, 'O'), legal = Game.legal(cells);
                    int cell = base.equals("perfect") ? best.get(0) : base.equals("flawed") && rnd.nextBoolean() ? best.get(0) : legal.get(rnd.nextInt(legal.size()));
                    if (mode.contains("+batchbad") && !badDone) { for (int i = 0; i < 9; i++) if (cells[i] != '.') { cell = i + 1; break; } badDone = true; }          // a move that the board will refuse
                    movePending = true;
                    action = act("board-01", "play", "{\"cell\":" + cell + "}");
                    trig = mode.contains("+batchtrigger");          // I declare that I wait for the completion of this move: it must wake me even inside the batch
                    if (mode.contains("+batch")) action += ",{\"kind\":\"WAIT\",\"goal_id\":\"" + faber.cases.MissionSeed.ID + "\"}";          // [INVOKE, WAIT]: nothing to do until something new arrives
                }
            }
        }
        String intent = trig ? "[{\"goal_id\":\"" + faber.cases.MissionSeed.ID + "\",\"pending_trigger\":{\"condition\":\"my move has completed\",\"signal_artifact_id\":\"board-01\",\"signal_name\":\"operation_completed\",\"operation_name\":\"play\",\"planned_action\":\"read the result of my move\"}}]" : "[]";
        trig = false;
        return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n" + intent + "\n</intention_changes>\n<actions>\n[" + action + "]\n</actions>", 1, 1, 0, 0);
    }

    public static void main(String[] a) throws Exception {
        String[] rest = java.util.Arrays.copyOfRange(a, 1, a.length);
        TttScriptedPlayer p = new TttScriptedPlayer(a[0], 7);
        faber.example.tictactoe.TicTacToe.run(rest, p);
        System.out.println("[scripted] model_calls=" + p.calls);
    }
}

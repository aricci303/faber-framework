package golden;

import faber.agent.EventFilter;
import faber.agent.Percept;
import java.util.List;

/** The filter language and the kinds of the observable events, with no agent: what a pattern matches, what include and exclude do together, what cause means, and the refusals of a badly written filter. Prints "events: OK" or the failures. */
public class EventFilterCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    static boolean refused(String json, String contains) { try { EventFilter.parse(json); return false; } catch (RuntimeException e) { return e.getMessage() != null && e.getMessage().contains(contains); } }
    static Percept prop(String name, Object val, String cause) { return Percept.obsPropUpdated("board-01", name, null, val).from("board-01", cause, name); }

    public static void main(String[] a) {
        String me = "agent-0";
        Percept started = Percept.operationStarted("op_1", "board-01.play({})").from("board-01", me, "play"), completed = Percept.operationCompleted("op_1", List.of()).from("board-01", me, "play"),
                failed = Percept.operationFailed("op_1", "no").from("board-01", me, "play"), sig = Percept.signal("board-01", "ping", List.of()).from("board-01", null, "ping");
        check("the kinds of the events", started.kind().equals("operation_started") && completed.kind().equals("operation_completed") && failed.kind().equals("operation_failed") && prop("turn", "O", null).kind().equals("property_changed") && sig.kind().equals("signal")
                && Percept.focusChanged("board-01", true).kind() == null);
        EventFilter none = EventFilter.parse("{}");
        check("an empty filter lets everything through", none.passes(started, me) && none.passes(prop("turn", "O", null), me) && none.passes(sig, me));
        EventFilter ex = EventFilter.parse("{\"exclude\":[{\"kind\":\"operation_started\"}]}");
        check("exclude: operation_started is kept out, a property is not, and the results of operations always pass", !ex.passes(started, me) && ex.passes(completed, me) && ex.passes(failed, me) && ex.passes(prop("board", "X", null), me));
        EventFilter inc = EventFilter.parse("{\"include\":[{\"kind\":\"property_changed\",\"name\":\"turn\",\"value\":\"O\"}]}");
        check("include: only what it names (a name and a value)", inc.passes(prop("turn", "O", null), me) && !inc.passes(prop("turn", "X", null), me) && !inc.passes(prop("board", "X", null), me) && inc.passes(failed, me) && inc.passes(completed, me) && !inc.passes(started, me) && !inc.passes(sig, me));
        EventFilter cause = EventFilter.parse("{\"exclude\":[{\"kind\":\"property_changed\",\"cause\":\"self\"}]}");
        check("cause self: its own change is kept out, another agent's and a person's are not", !cause.passes(prop("board", "X", me), me) && cause.passes(prop("board", "X", "agent-1"), me) && cause.passes(prop("board", "X", null), me));
        EventFilter other = EventFilter.parse("{\"include\":[{\"cause\":\"other\"}]}"), nobody = EventFilter.parse("{\"include\":[{\"cause\":\"none\"}]}");
        check("cause other and none", other.passes(prop("board", "X", "agent-1"), me) && !other.passes(prop("board", "X", me), me) && !other.passes(prop("board", "X", null), me) && nobody.passes(prop("board", "X", null), me) && !nobody.passes(prop("board", "X", me), me));
        EventFilter both = EventFilter.parse("{\"include\":[{\"kind\":\"property_changed\"}],\"exclude\":[{\"name\":\"board\"}]}");
        check("include and exclude together: in the include, and not in the exclude", both.passes(prop("turn", "O", null), me) && !both.passes(prop("board", "X", null), me) && !both.passes(started, me));
        check("the same name, another kind, does not match", !EventFilter.parse("{\"exclude\":[{\"kind\":\"signal\",\"name\":\"turn\"}]}").passes(prop("turn", "O", null), me) == false);
        check("a badly written filter is refused with the reason: an unknown key", refused("{\"exclude\":[{\"knid\":\"signal\"}]}", "a pattern has the keys"));
        check("... an unknown kind", refused("{\"exclude\":[{\"kind\":\"started\"}]}", "kind is one of"));
        check("a result cannot be named in a filter: operation_completed in an exclude", refused("{\"exclude\":[{\"kind\":\"operation_completed\"}]}", "always reach you"));
        check("... operation_failed in an include", refused("{\"include\":[{\"kind\":\"operation_failed\",\"name\":\"play\"}]}", "always reach you"));
        EventFilter nothing = EventFilter.parse("{\"include\":[{\"kind\":\"signal\",\"name\":\"never\"}]}");
        check("whatever the filter, the results of the agent's operations pass (a filter that lets nothing else through)", nothing.passes(completed, me) && nothing.passes(failed, me) && !nothing.passes(prop("turn", "O", null), me));
        check("... an unknown cause", refused("{\"exclude\":[{\"cause\":\"me\"}]}", "cause is one of"));
        check("... an unknown top-level key", refused("{\"drop\":[]}", "a filter has the keys include and exclude"));
        // the worked example of the prompt must be a valid filter, and not a domain of our tests (it would leak: the agents would match it, and the tests would no longer be independent of it)
        EventFilter example = EventFilter.parse("{\"include\":[{\"kind\":\"signal\",\"name\":\"job_failed\"},{\"kind\":\"property_changed\",\"name\":\"queue\",\"value\":\"idle\"}]}");
        check("the example filter of the prompt is valid and lets through what it names", example.passes(Percept.signal("printer-01", "job_failed", List.of()).from("printer-01", null, "job_failed"), me) && example.passes(prop("queue", "idle", null), me) && !example.passes(prop("queue", "busy", null), me));
        try {
            String prompt = new String(EventFilterCheck.class.getResourceAsStream("/faber/agent/system-prompt.md").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            check("the prompt's worked example is the printer queue (valid filter), not the tic-tac-toe board of our tests", prompt.contains("\"name\": \"job_failed\"") && !prompt.contains("Perception of board-01") && !prompt.contains("for the game: I need the turn"));
            check("the prompt's batched WAIT is stated as a criterion, not as a list of domain operations", prompt.contains("will\nanything I do or say next depend on how they turned out") && !prompt.contains("a booking whose confirmation you will see anyway") && !prompt.contains("(list_emails, inspect, any read)"));
            check("the prompt says what a batched WAIT does not mean, and the catch-up practice, in general terms", prompt.contains("does not wait for these results") && prompt.contains("Observation starts now") && prompt.contains("a pending trigger of yours"));
        } catch (Exception e) { failures++; System.out.println("FAILED: the prompt could not be read: " + e); }
        System.out.println(failures == 0 ? "events: OK" : "events: " + failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

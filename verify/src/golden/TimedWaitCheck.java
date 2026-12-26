package golden;

import faber.agent.PlanResult;
import faber.agent.SystemPrompt;
import faber.agent.TimedWait;

/** The timed WAIT (0.25.0, opt-in): the parse of the seconds (whole number 1 to 300), the aliases that stay, the refusals, and the prompt variant (every sentence found exactly once, the need for the idle variant). */
public final class TimedWaitCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    static String out(String actions) { return "<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n" + actions + "\n</actions>"; }
    static String parseError(String o) { try { PlanResult.parse(o); return null; } catch (IllegalStateException e) { return e.getMessage(); } }
    static final String INV = "{\"kind\":\"INVOKE\",\"artifact_id\":\"a\",\"operation_name\":\"o\",\"parameters\":{},\"goal_id\":\"g\"}";
    static String w(String secs) { return "{\"kind\":\"WAIT\"" + (secs == null ? "" : ",\"seconds\":" + secs) + "}"; }
    public static void main(String[] args) {
        System.clearProperty("faber.idle"); System.clearProperty("faber.timedwait");
        final String base = SystemPrompt.TEXT;          // the prompt text is read once at class load, with no switch on
        System.setProperty("faber.idle", "empty"); System.setProperty("faber.timedwait", "on");
        try {
            check("a lone timed WAIT is accepted", parseError(out("[" + w("10") + "]")) == null);
            check("a timed WAIT closing a batch is accepted", parseError(out("[" + INV + "," + w("30") + "]")) == null);
            check("the limits 1 and 300 are accepted", parseError(out("[" + w("1") + "]")) == null && parseError(out("[" + w("300") + "]")) == null);
            check("seconds as the text \"10\" is accepted (a model's slip)", parseError(out("[" + w("\"10\"") + "]")) == null);
            for (String bad : new String[]{"0", "301", "-5", "2.5", "\"soon\"", "1000"}) {
                String e = parseError(out("[" + w(bad) + "]"));
                check("seconds " + bad + " is refused with the reason", e != null && e.contains("whole number from 1 to 300") && e.contains("alarm"));
            }
            check("a bare WAIT alone is still accepted (alias of the turn with no action)", parseError(out("[" + w(null) + "]")) == null);
            check("a bare WAIT closing a batch is still accepted (the alias)", parseError(out("[" + INV + "," + w(null) + "]")) == null);
            String order = parseError(out("[" + w("5") + "," + INV + "]"));
            check("a timed WAIT before another action is refused, as the WAIT is", order != null && order.contains("LAST action"));
            check("an empty array is still the turn with no action", PlanResult.parse(out("[]")).getActions().size() == 1);
            check("seconds() of a WAIT without them is -1", TimedWait.seconds(new org.json.JSONObject("{\"kind\":\"WAIT\"}")) == -1);
            String v = TimedWait.apply(faber.agent.IdleTurn.apply(base));
            check("the prompt names the shape with seconds, the limits, the alarm and the turn with no action", v.contains("{\"kind\": \"WAIT\", \"seconds\": <a whole number from 1 to 300>}") && v.contains("a pause of at most 300 seconds") && v.contains("- NO ACTION"));
            check("the prompt no longer says that waiting is never parameterized by a duration, nor that WAIT takes no parameters", !v.contains("never itself parameterized by a duration") && !v.contains("it takes no parameters and no goal_id"));
            check("the batched form is still described, with the seconds", v.contains("WAIT can follow other actions in one way only") && v.contains("nothing to do for up to `seconds` seconds"));
        } finally { System.clearProperty("faber.idle"); System.clearProperty("faber.timedwait"); }
        System.clearProperty("faber.idle"); System.setProperty("faber.timedwait", "on");
        try { TimedWait.apply("x"); check("without the idle variant the timed WAIT refuses to load", false); }
        catch (IllegalStateException e) { check("without the idle variant the timed WAIT refuses to load, saying why", e.getMessage().contains("needs -Dfaber.idle=empty")); }
        finally { System.clearProperty("faber.timedwait"); }
        check("off: the text is unchanged and seconds are not parsed", TimedWait.apply("abc").equals("abc") && parseError(out("[" + w("9999") + "]")) == null);
        System.out.println(failures == 0 ? "timed-wait: OK" : "timed-wait: FAILED (" + failures + ")");
        System.exit(failures == 0 ? 0 : 1);
    }
}

package golden;

import faber.agent.Attention;
import faber.agent.EventQueue;
import faber.agent.Percept;
import faber.agent.SystemPrompt;
import java.util.List;
import java.util.Set;

/** What starts the next turn (0.27.0 opt-in; the DEFAULT since 0.28.0): the wait of a turn that acted and took no WAIT, tested on a real EventQueue with short timeouts, and the prompt variant (each passage found exactly once, nothing changed when off). */
public final class AttentionCheck {
    static int failures = 0;
    static void check(String what, boolean ok) { if (!ok) { failures++; System.out.println("FAILED: " + what); } }
    static final Set<String> OPS = Set.of("c1"), FOC = Set.of("alarm-01");
    static long ms(long t0) { return (System.nanoTime() - t0) / 1_000_000; }
    static void later(EventQueue q, long delay, Percept... ps) { new Thread(() -> { try { Thread.sleep(delay); } catch (InterruptedException e) { return; } for (Percept p : ps) q.publish(p); }).start(); }
    public static void main(String[] args) throws Exception {
        final String base = SystemPrompt.TEXT;
        // 1. the own start is held; the own completion, arriving later, wakes: the next turn starts then, with both
        EventQueue q = new EventQueue(); q.publish(Percept.operationStarted("c1", "a.o()")); later(q, 300, Percept.operationCompleted("c1", List.of()));
        long t = System.nanoTime(); List<Percept> r = Attention.await(q, 5000, OPS, FOC, p -> false);
        check("the own completion wakes, after its start was held (waited " + ms(t) + " ms, got " + r.size() + ")", ms(t) >= 250 && ms(t) < 3000 && r.size() == 2 && r.get(0).type == Percept.Type.OPERATION_STARTED && r.get(1).type == Percept.Type.OPERATION_COMPLETED);
        // 2. a failure wakes, and one already queued (a refusal) wakes at once
        q = new EventQueue(); q.publish(Percept.operationFailed("c1", "refused")); t = System.nanoTime(); r = Attention.await(q, 5000, OPS, FOC, p -> false);
        check("a failure already queued starts the turn at once", ms(t) < 500 && r.size() == 1);
        q = new EventQueue(); q.publish(Percept.operationStarted("c1", "a.o()")); later(q, 300, Percept.operationFailed("c1", "boom")); t = System.nanoTime(); r = Attention.await(q, 5000, OPS, FOC, p -> false);
        check("a failure arriving later wakes", ms(t) >= 250 && ms(t) < 3000 && r.size() == 2);
        // 3. anything else that is new starts the turn at once (what is queued already counts)
        q = new EventQueue(); q.publish(Percept.operationStarted("c1", "a.o()")); q.publish(Percept.signal("art", "message_from_user", List.of("hi"))); t = System.nanoTime(); r = Attention.await(q, 5000, OPS, FOC, p -> false);
        check("a message already queued starts the turn at once, with the held start", ms(t) < 500 && r.size() == 2);
        // 4. only the own start: nothing new, the safety timeout ends the wait and the start is delivered
        q = new EventQueue(); q.publish(Percept.operationStarted("c1", "a.o()")); t = System.nanoTime(); r = Attention.await(q, 400, OPS, FOC, p -> false);
        check("the own start alone does not start the turn: the timeout does (waited " + ms(t) + " ms)", ms(t) >= 350 && r.size() == 1);
        // 5. the confirmation of the own FOCUS does not wake; that of another artifact does
        q = new EventQueue(); q.publish(Percept.focusChanged("alarm-01", true)); t = System.nanoTime(); r = Attention.await(q, 400, OPS, FOC, p -> false);
        check("the confirmation of the own FOCUS does not start the turn", ms(t) >= 350 && r.size() == 1);
        q = new EventQueue(); q.publish(Percept.focusChanged("other-01", true)); t = System.nanoTime(); r = Attention.await(q, 5000, OPS, FOC, p -> false);
        check("a focus change of an artifact the agent did not touch is new", ms(t) < 500 && r.size() == 1);
        // 6. a start that a pending trigger names wakes
        q = new EventQueue(); q.publish(Percept.operationStarted("c1", "a.o()")); t = System.nanoTime(); r = Attention.await(q, 5000, OPS, FOC, p -> true);
        check("a start that a pending trigger names starts the turn at once", ms(t) < 500 && r.size() == 1);
        // 7. the start of an operation that is not of this turn is new
        q = new EventQueue(); q.publish(Percept.operationStarted("zz", "a.o()")); t = System.nanoTime(); r = Attention.await(q, 5000, OPS, FOC, p -> false);
        check("the start of an operation of another turn is new", ms(t) < 500 && r.size() == 1);
        // 8. the prompt (the default is m2; with -Dfaber.attention=off the same JVM would read m1: the pin of that one is checked by check.sh with the fingerprint)
        check("default: the attention rule is on and the prompt carries the paragraph once, before the rule on goal_id", Attention.on() && base.indexOf("**What starts your next turn.**") > 0 && base.indexOf("**What starts your next turn.**") == base.lastIndexOf("**What starts your next turn.**") && base.indexOf("**What starts your next turn.**") < base.indexOf("\"goal_id\" is a bare string"));
        check("default: the overview points to it", base.contains("and what starts your next turn are in Actions."));
        check("default: it says that a reasoning step is followed at once, and the result of an INVOKE is what starts the next turn", base.contains("the next turn starts at once: you have said that you are not finished") && base.contains("your next turn starts when its result arrives"));
        System.out.println(failures == 0 ? "attention: OK" : "attention: FAILED (" + failures + ")");
        System.exit(failures == 0 ? 0 : 1);
    }
}

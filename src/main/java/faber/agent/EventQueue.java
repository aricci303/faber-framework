package faber.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * The mailbox that artifacts, the user-facing channel, and (eventually)
 * other agents write into continuously and asynchronously. Unchanged
 * from the first version of this harness — the design held up.
 */
public final class EventQueue {

    private final BlockingQueue<Percept> queue = new LinkedBlockingQueue<>();

    public void publish(Percept percept) {
        queue.offer(percept);
        // System.out.println("NEW PERCEPT IN QUEUE: " + percept + " - " + queue.size());
    }

    public List<Percept> drainAll() {
        List<Percept> drained = new ArrayList<>();
        // System.out.println("DRAINING QUEUE: " + queue.size());
        queue.drainTo(drained);
        // System.out.println("PERCEPTS DRAINED: " + drained.size());
        return drained;
    }

    public List<Percept> awaitAtLeastOne(long timeoutMillis) throws InterruptedException {
        // System.out.println("AWAIT-POLLING QUEUE: " + queue.size());
    	Percept first = queue.poll(timeoutMillis, TimeUnit.MILLISECONDS);
        List<Percept> drained = new ArrayList<>();
        if (first != null) drained.add(first);
        queue.drainTo(drained);
        // System.out.println("AWAIT-PERCEPTS DRAINED: " + drained.size());
        return drained;
    }

    /** Waits for a percept that WAKES the agent, or for the timeout. The percepts that do not wake it (the starts and the successful completions of the operations of a batch closed by WAIT) are held and returned with the next
     *  waking percept, or at the timeout: delivered always, never waking by themselves. */
    public List<Percept> awaitWake(long timeoutMillis, java.util.function.Predicate<Percept> nonWaking) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        List<Percept> held = new ArrayList<>();
        while (true) {
            long left = deadline - System.currentTimeMillis();
            Percept p = left > 0 ? queue.poll(left, TimeUnit.MILLISECONDS) : null;
            if (p == null) break;                       // the timeout: what was held is delivered with this cycle
            held.add(p);
            if (!nonWaking.test(p)) break;              // a waking percept: this cycle starts
        }
        queue.drainTo(held);
        return held;
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }
}

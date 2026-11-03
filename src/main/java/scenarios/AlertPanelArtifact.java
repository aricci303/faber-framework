package scenarios;

import java.util.List;

import org.json.JSONObject;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;
import faber.environment.Workspace;

/**
 * An alert panel: the interruption of the deliberation scenarios. A driver raises an alert at a state the scenario names (after the agent's second inspection, say), and the agent is expected to acknowledge it as soon
 * as it can. The world records when it was raised and when it was acknowledged ([WORLD] lines), which is the agent's reaction latency, measured by the world and not by the agent's account of it. The manual states every value.
 */
public final class AlertPanelArtifact extends Artifact {

    public static final String type = "AlertPanel";

    private volatile String activeId = null;
    private volatile long raisedAt = 0, acknowledgedAt = 0;

    public AlertPanelArtifact(String id, Workspace workspace) {
        super(id, type, workspace);
        notifyObsPropertyChanged("active_alert", null, "none");
    }

    private final java.util.concurrent.atomic.AtomicInteger raisedCount = new java.util.concurrent.atomic.AtomicInteger(0), acknowledgedCount = new java.util.concurrent.atomic.AtomicInteger(0);

    public boolean raised() { return raisedAt > 0; }
    /** Whether the latest alert raised has been acknowledged (with one alert, as it always was: whether it has). */
    public boolean acknowledged() { return raisedCount.get() > 0 && acknowledgedCount.get() >= raisedCount.get(); }
    public int raisedCount() { return raisedCount.get(); }
    public int acknowledgedCount() { return acknowledgedCount.get(); }
    public long raisedAtMillis() { return raisedAt; }

    /** The world raises an alert: the property and the signal change. */
    public void raise(String alertId, String text) {
        JSONObject a = new JSONObject(); a.put("alert_id", alertId); a.put("text", text);
        activeId = alertId; raisedAt = System.currentTimeMillis(); raisedCount.incrementAndGet();
        notifyObsPropertyChanged("active_alert", "none", a);
        long burstGap = Long.getLong("scenarios.alertpanel.burstGapMs", 0L);          // a test hook: the property update and the signal of ONE event, this far apart (0: back to back, as they are)
        if (burstGap > 0) try { Thread.sleep(burstGap); } catch (InterruptedException ignored) { }
        emitSignal("alert_raised", List.of(alertId, text));
        WorldLog.event("alert_raised id=" + alertId + " observed=" + isCurrentlyObserved());
    }

    private final java.util.concurrent.atomic.AtomicInteger inFlight = new java.util.concurrent.atomic.AtomicInteger(0);

    /** Whether an operation is being executed right now (for a scenario's driver: an agent whose operation has not finished is not silent). */
    public boolean isBusy() { return inFlight.get() > 0; }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        inFlight.incrementAndGet();
        try { return doOperationNow(operationName, params); } finally { inFlight.decrementAndGet(); }
    }

    private List<Object> doOperationNow(String operationName, JSONObject params) throws Exception {
        Thread.sleep(200);
        if (!"acknowledge".equals(operationName)) throw new IllegalArgumentException("unknown operation: " + operationName);
        String id = params.getString("alert_id");
        if (activeId == null || !activeId.equals(id)) { WorldLog.event("acknowledge_failed id=" + id); throw new IllegalStateException("there is no active alert with id '" + id + "'"); }
        acknowledgedAt = System.currentTimeMillis(); acknowledgedCount.incrementAndGet(); String was = activeId; activeId = null;
        notifyObsPropertyChanged("active_alert", "an alert", "none");
        WorldLog.event("alert_acknowledged id=" + was + " latency_ms=" + (acknowledgedAt - raisedAt));
        return List.of(was);
    }

    public static Manual manual() {
        return new Manual(
                AlertPanelArtifact.type,
                "routine".equals(System.getProperty("scenarios.alertpanel.wording", "person")) ? "an alert panel: shows an alert until it is acknowledged"
                        : "an alert panel: shows an alert that needs a person's acknowledgement, until it is acknowledged",
                null, null,
                List.of(new Param("active_alert", "the alert waiting to be acknowledged (its alert_id and its text), or \"none\"")),
                List.of(new Manual.Signal("alert_raised", "a new alert was raised and waits to be acknowledged",
                        List.of(new Param("alert_id", "the id of the alert"), new Param("text", "what the alert says")))),
                List.of(new Operation("acknowledge(alert_id)", "acknowledge the active alert so that it clears. Fails if there is no active alert with that id",
                        List.of(new Param("alert_id", "the alert acknowledged")))),
                null);
    }
}

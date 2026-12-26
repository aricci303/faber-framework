package faber.cases.building;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;
import faber.environment.Workspace;
import faber.run.WorldLog;
import java.util.List;
import org.json.JSONObject;

/** A panel that shows an alert until a person acknowledges it. The world raises an alert (the observed property active_alert changes, and the signal alert_raised is emitted); acknowledging it clears it. */
public final class AlertPanelArtifact extends Artifact {
    public static final String type = "AlertPanel";

    private volatile String activeId = null;
    private volatile long raisedAt = 0, acknowledgedAt = 0;
    private final java.util.concurrent.atomic.AtomicInteger raisedCount = new java.util.concurrent.atomic.AtomicInteger(0), acknowledgedCount = new java.util.concurrent.atomic.AtomicInteger(0);
    private final java.util.concurrent.atomic.AtomicInteger inFlight = new java.util.concurrent.atomic.AtomicInteger(0);

    public AlertPanelArtifact(String id, Workspace workspace) {
        super(id, type, workspace);
        notifyObsPropertyChanged("active_alert", null, "none");
    }

    public boolean raised() { return raisedAt > 0; }
    public boolean acknowledged() { return raisedCount.get() > 0 && acknowledgedCount.get() >= raisedCount.get(); }
    public int raisedCount() { return raisedCount.get(); }
    public int acknowledgedCount() { return acknowledgedCount.get(); }
    public long raisedAtMillis() { return raisedAt; }
    public boolean isBusy() { return inFlight.get() > 0; }

    /** Raises an alert: the property update and the signal of one event, back to back. */
    public void raise(String alertId, String text) {
        JSONObject a = new JSONObject(); a.put("alert_id", alertId); a.put("text", text);
        activeId = alertId; raisedAt = System.currentTimeMillis(); raisedCount.incrementAndGet();
        notifyObsPropertyChanged("active_alert", "none", a);
        emitSignal("alert_raised", List.of(alertId, text));
        WorldLog.event("alert_raised id=" + alertId + " observed=" + isCurrentlyObserved());
    }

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
                "an alert panel: shows an alert that needs a person's acknowledgement, until it is acknowledged",
                null, null,
                List.of(new Param("active_alert", "the alert waiting to be acknowledged (its alert_id and its text), or \"none\"")),
                List.of(new Manual.Signal("alert_raised", "a new alert was raised and waits to be acknowledged",
                        List.of(new Param("alert_id", "the id of the alert"), new Param("text", "what the alert says")))),
                List.of(new Operation("acknowledge(alert_id)", "acknowledge the active alert so that it clears. Fails if there is no active alert with that id",
                        List.of(new Param("alert_id", "the alert acknowledged")))),
                null);
    }
}

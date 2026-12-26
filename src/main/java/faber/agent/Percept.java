package faber.agent;

import java.time.Instant;
import java.util.List;

/**
 * The unified percept model: six fixed types. Every action with an effect on the environment is an operation of an artifact, and
 * perception is symmetric: incoming user messages are signals of a UserConsole artifact (message_from_user), and workspace
 * membership changes are signals of a WorkspaceArtifact (artifact_joined, artifact_left), exactly like email_received or
 * message_received. No bespoke event types are needed for any of them.
 */
public final class Percept {

    public enum Type {
        ARTIFACT_OBS_PROP_UPDATED,
        ARTIFACT_OBS_PROP_REMOVED,
        ARTIFACT_SIGNAL,
        OPERATION_STARTED,
        OPERATION_COMPLETED,
        OPERATION_FAILED,
        FOCUS_CHANGED
    }

    public final Type type;
    public final String artifactId;
    public final String correlationId;
    public final Instant timestamp;

    public final String text;
    public final String propName;
    public final Object oldValue, newValue;
    public final String signalName;
    public final List<Object> values;
    public final String reason;
    public final Boolean observing;

    private Percept(Type type, String artifactId, String correlationId, String text, String propName,
                     Object oldValue, Object newValue, String signalName, List<Object> values,
                     String reason, Boolean observing) {
        this.type = type;
        this.artifactId = artifactId;
        this.correlationId = correlationId;
        this.timestamp = Instant.now();
        this.text = text;
        this.propName = propName;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.signalName = signalName;
        this.values = values;
        this.reason = reason;
        this.observing = observing;
    }

    /** Where the event comes from and who caused it, stamped ONCE by the artifact that creates it, before it is delivered (an operation's feedback carries no artifact id of its own). causeAgentId is the agent whose
     *  operation produced the event, or null if nothing an agent did (a person's interface, a timer). eventName is the property, the signal or the operation. They are what a filter matches on; they are never shown. */
    public volatile String sourceArtifactId, causeAgentId, eventName;
    public Percept from(String sourceArtifactId, String causeAgentId, String eventName) { this.sourceArtifactId = sourceArtifactId; this.causeAgentId = causeAgentId; this.eventName = eventName; return this; }

    /** The kind of an event of an artifact, as a filter names it; null for what is not an event of an artifact (a change of focus). */
    public String kind() {
        switch (type) {
            case OPERATION_STARTED: return "operation_started";
            case OPERATION_COMPLETED: return "operation_completed";
            case OPERATION_FAILED: return "operation_failed";
            case ARTIFACT_OBS_PROP_UPDATED: return "property_changed";
            case ARTIFACT_OBS_PROP_REMOVED: return "property_removed";
            case ARTIFACT_SIGNAL: return "signal";
            default: return null;
        }
    }

    public static Percept obsPropUpdated(String artifactId, String propName, Object oldValue, Object newValue) {
        return new Percept(Type.ARTIFACT_OBS_PROP_UPDATED, artifactId, null, null, propName, oldValue, newValue, null, null, null, null);
    }

    /** an observable property of an artifact was REMOVED by a change the observer did not cause (the removal of a property that the agent itself hides is not announced: the operation says it). */
    public static Percept obsPropRemoved(String artifactId, String propName, Object oldValue) {
        return new Percept(Type.ARTIFACT_OBS_PROP_REMOVED, artifactId, null, null, propName, oldValue, null, null, null, null, null);
    }

    public static Percept signal(String artifactId, String signalName, List<Object> values) {
        return new Percept(Type.ARTIFACT_SIGNAL, artifactId, null, null, null, null, null, signalName, values, null, null);
    }

    public static Percept operationStarted(String correlationId, String operationSignature) {
        return new Percept(Type.OPERATION_STARTED, null, correlationId, operationSignature, null, null, null, null, null, null, null);
    }

    public static Percept operationCompleted(String correlationId, List<Object> outputValues) {
        return new Percept(Type.OPERATION_COMPLETED, null, correlationId, null, null, null, null, null, outputValues, null, null);
    }

    public static Percept operationFailed(String correlationId, String reason) {
        return new Percept(Type.OPERATION_FAILED, null, correlationId, null, null, null, null, null, null, reason, null);
    }

    /** Focus once: the answer to a FOCUS on an artifact that is already observed: nothing was registered. */
    public static Percept focusAlready(String artifactId) {
        return new Percept(Type.FOCUS_CHANGED, artifactId, null, null, null, null, null, null, null, "already observing", true);
    }

    /** A FOCUS with a filter on an artifact already observed: the filter was replaced. */
    public static Percept focusFilterReplaced(String artifactId) {
        return new Percept(Type.FOCUS_CHANGED, artifactId, null, null, null, null, null, null, null, "filter replaced", true);
    }

    public static Percept focusChanged(String artifactId, boolean observing) {
        return new Percept(Type.FOCUS_CHANGED, artifactId, null, null, null, null, null, null, null, null, observing);
    }

    public String toContextLine() {
        switch (type) {
            case ARTIFACT_OBS_PROP_UPDATED:
                return "artifact_obs_prop_updated(" + artifactId + ", " + propName + ", "
                        + render(oldValue) + ", " + render(newValue) + ")";
            case ARTIFACT_OBS_PROP_REMOVED:
                return "artifact_obs_prop_removed(" + artifactId + ", " + propName + ", " + render(oldValue) + ")";
            case ARTIFACT_SIGNAL:
                return "artifact_signal(" + artifactId + ", " + signalName + ", " + values + ")";
            case OPERATION_STARTED:
                return "operation_started(" + correlationId + ", " + text + ")";
            case OPERATION_COMPLETED:
                return "operation_completed(" + correlationId + ", " + values + ")";
            case OPERATION_FAILED:
                return "operation_failed(" + correlationId + ", " + quote(reason) + ")";
            case FOCUS_CHANGED:
            default:
                if (reason != null) return "focus_unchanged(" + artifactId + ", observing=true: already observing, " + (reason.equals("filter replaced") ? "the filter was replaced)" : "nothing changed)");                // focus-once
                return "focus_changed(" + artifactId + ", observing=" + observing + ")";
        }
    }

    private static String render(Object v) { return v == null ? "null" : v.toString(); }
    private static String quote(String s) { return "\"" + (s == null ? "" : s) + "\""; }
}

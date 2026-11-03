package scenarios;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.json.JSONObject;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;
import faber.environment.Workspace;

/**
 * A clock the agent can READ: the proxy, in the world and without touching the harness, for the clock that the architecture itself might one day give the agent (TIME-AWARENESS.md). The question it answers first is
 * whether models USE time when they have it: do they read it, when, and does it change how they handle a deadline given as a clock time. now() returns the local time of the environment and the same instant in
 * epoch seconds. There is deliberately no observable property that ticks (it would flood the percepts), so reading the clock is an act, and the world records every read ([WORLD] clock_read).
 */
public final class ClockArtifact extends Artifact {

    public static final String type = "Clock";
    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");

    public ClockArtifact(String id, Workspace workspace) { super(id, type, workspace); }

    public static String localTime() { return LocalTime.now().format(HMS); }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        if (!"now".equals(operationName)) throw new IllegalArgumentException("unknown operation: " + operationName);
        String local = localTime(); long epoch = System.currentTimeMillis() / 1000;
        WorldLog.event("clock_read local_time=" + local);
        return List.of(local, epoch);
    }

    public static Manual manual() {
        return new Manual(
                ClockArtifact.type,
                "tells the local time of the environment",
                null, null,
                List.of(),
                List.of(),
                List.of(new Operation("now()", "read the clock: the local time of the environment, now, and the same instant as seconds since 1970. The time does not stand still: read it again to know how much time has passed",
                        List.of(new Param("local_time", "the local time as HH:MM:SS, 24 hours"), new Param("epoch_seconds", "seconds since 1 January 1970 UTC, now")))),
                null);
    }
}

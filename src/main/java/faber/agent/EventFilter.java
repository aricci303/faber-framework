package faber.agent;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * What an agent wants to perceive from an artifact (and what not): a filter over the observable events of that artifact, which are of one kind of thing: the feedback of the agent's own operations (operation_started,
 * operation_completed, operation_failed), the changes of the observable properties (property_changed, property_removed) and the signals. It is a small declarative language, not code:
 *
 *   {"include": [PATTERN, ...], "exclude": [PATTERN, ...]}        either list may be absent
 *   PATTERN = {"kind": K, "name": N, "cause": C, "value": V}       every key is optional; a pattern matches an event if all the keys it has match
 *     kind   operation_started | property_changed | property_removed | signal      (operation_completed and operation_failed are NOT filterable: they always reach the agent that executed the operation)
 *     name   the property, the signal or the operation
 *     cause  self (an operation of this agent produced the event) | other (an operation of another agent) | none (nothing an agent did: a person's interface, a timer)
 *     value  the new value of a property (as text)
 *
 * An event passes if the include list is empty or matches it, and the exclude list does not. A filter decides which of the artifact's observable events reach the agent that observes it. The results of the agent's own operations
 * (operation_completed, operation_failed) are not events of that kind: they always reach the agent that executed the operation, whatever it observes and whatever its filters say. An event that does not pass neither wakes the agent's cycle nor appears among its percepts; what it announced is not lost (the context shows the current
 * state of the artifacts that the agent observes), and the agent is told how many events its filters kept from it.
 */
public final class EventFilter {
    private static final List<String> KINDS = List.of("operation_started", "operation_completed", "operation_failed", "property_changed", "property_removed", "signal");
    private static final List<String> FILTERABLE = List.of("operation_started", "property_changed", "property_removed", "signal");
    private static final List<String> CAUSES = List.of("self", "other", "none");

    public static final class Pattern {
        final String kind, name, cause, value;
        Pattern(String kind, String name, String cause, String value) { this.kind = kind; this.name = name; this.cause = cause; this.value = value; }

        static Pattern parse(JSONObject o) {
            for (String k : o.keySet()) if (!List.of("kind", "name", "cause", "value").contains(k)) throw new IllegalArgumentException("a pattern has the keys kind, name, cause and value; not '" + k + "'");
            String kind = o.has("kind") ? o.getString("kind") : null, cause = o.has("cause") ? o.getString("cause") : null;
            if ("operation_completed".equals(kind) || "operation_failed".equals(kind)) throw new IllegalArgumentException("operation_completed and operation_failed always reach you, whatever your filter says (only you receive them): do not name them in a filter. A filter is about the observable events of the artifact: " + FILTERABLE);
            if (kind != null && !KINDS.contains(kind)) throw new IllegalArgumentException("kind is one of " + FILTERABLE + ", not '" + kind + "'");
            if (cause != null && !CAUSES.contains(cause)) throw new IllegalArgumentException("cause is one of " + CAUSES + ", not '" + cause + "'");
            return new Pattern(kind, o.has("name") ? o.getString("name") : null, cause, o.has("value") ? String.valueOf(o.get("value")) : null);
        }

        boolean matches(Percept p, String agentId) {
            if (kind != null && !kind.equals(p.kind())) return false;
            if (name != null && !name.equals(p.eventName)) return false;
            if (cause != null) {
                String c = p.causeAgentId;
                if (cause.equals("self") && !agentId.equals(c)) return false;
                if (cause.equals("other") && (c == null || agentId.equals(c))) return false;
                if (cause.equals("none") && c != null) return false;
            }
            if (value != null && !value.equals(String.valueOf(p.newValue))) return false;
            return true;
        }
    }

    private final List<Pattern> include = new ArrayList<>(), exclude = new ArrayList<>();
    private final String source;

    private EventFilter(String source) { this.source = source; }

    public static EventFilter parse(String json) {
        JSONObject o = new JSONObject(json);
        for (String k : o.keySet()) if (!k.equals("include") && !k.equals("exclude")) throw new IllegalArgumentException("a filter has the keys include and exclude; not '" + k + "'");
        EventFilter f = new EventFilter(json);
        if (o.has("include")) { JSONArray a = o.getJSONArray("include"); for (int i = 0; i < a.length(); i++) f.include.add(Pattern.parse(a.getJSONObject(i))); }
        if (o.has("exclude")) { JSONArray a = o.getJSONArray("exclude"); for (int i = 0; i < a.length(); i++) f.exclude.add(Pattern.parse(a.getJSONObject(i))); }
        return f;
    }

    public boolean passes(Percept p, String agentId) {
        if ("operation_completed".equals(p.kind()) || "operation_failed".equals(p.kind())) return true;          // never filtered
        if (!include.isEmpty()) {
            boolean any = false;
            for (Pattern x : include) if (x.matches(p, agentId)) { any = true; break; }
            if (!any) return false;
        }
        for (Pattern x : exclude) if (x.matches(p, agentId)) return false;
        return true;
    }

    @Override public String toString() { return source; }
}

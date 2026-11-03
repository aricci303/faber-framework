package faber.agent;

/**
 * The reactivity a task asks for (BOUNDED-RATIONALITY-MODEL.md): a cognitive CUE, the agent's own assessment, from what the task asks, of how reactive it must stay while it works on a goal. It is optional on a goal;
 * when nothing is written it is NORMAL. LOW: nothing that needs a response can happen meanwhile; HIGH: something may need a response within a few turns; CRITICAL: something must be answered at once.
 * In this phase it is shown to the agent with its goal (ONGOING INTENTIONS) and read by the scorers; the harness does not act on it (the interrupts it will one day enable are a separate step, and the agent's).
 */
public enum Reactivity {
    LOW("low"), NORMAL("normal"), HIGH("high"), CRITICAL("critical");

    private final String json;
    Reactivity(String json) { this.json = json; }
    public String toJsonValue() { return json; }

    /** Tolerant of case and surrounding space; anything else is said precisely, with what is accepted. */
    public static Reactivity fromJsonValue(String v) {
        if (v == null) throw new IllegalStateException("a reactivity needs a level: \"low\", \"normal\", \"high\" or \"critical\"");
        String s = v.trim().toLowerCase(java.util.Locale.ROOT);
        for (Reactivity r : values()) if (r.json.equals(s)) return r;
        throw new IllegalStateException("the reactivity level \"" + v + "\" is not one of \"low\", \"normal\", \"high\", \"critical\"");
    }
}

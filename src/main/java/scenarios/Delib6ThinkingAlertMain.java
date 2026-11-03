package scenarios;

/** Deliberation scenario T6_THINKING_ALERT: pure thinking with an alert raised --alert-after=SECONDS after the agent watches the panel: the time the alert waits. See DelibScenario for the whole family and what is measured. */
public final class Delib6ThinkingAlertMain {
    public static void main(String[] args) throws Exception { DelibScenario.run(args, DelibScenario.Variant.T6_THINKING_ALERT); }
}

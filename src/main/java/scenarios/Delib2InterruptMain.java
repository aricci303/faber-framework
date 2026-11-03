package scenarios;

/** Deliberation scenario T2_INTERRUPT: T1 with an alert raised after the second inspection: reactivity while deliberating, and resuming without duplicates. See DelibScenario for the whole family and what is measured. */
public final class Delib2InterruptMain {
    public static void main(String[] args) throws Exception { DelibScenario.run(args, DelibScenario.Variant.T2_INTERRUPT); }
}

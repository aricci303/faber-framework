package scenarios;

/** Deliberation scenario T0_TRIVIAL: two rooms, one clearly better: the decision must not become heavy. See DelibScenario for the whole family and what is measured. */
public final class Delib0TrivialMain {
    public static void main(String[] args) throws Exception { DelibScenario.run(args, DelibScenario.Variant.T0_TRIVIAL); }
}

package scenarios;

/** Deliberation scenario T3_WITHDRAWN: T1 with the best room withdrawn after it was inspected: refine, do not start again. See DelibScenario for the whole family and what is measured. */
public final class Delib3WithdrawnMain {
    public static void main(String[] args) throws Exception { DelibScenario.run(args, DelibScenario.Variant.T3_WITHDRAWN); }
}

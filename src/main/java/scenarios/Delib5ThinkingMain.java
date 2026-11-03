package scenarios;

/** Deliberation scenario T5_THINKING: pure thinking: twelve rooms whose attributes are all in the request, with a capacity constraint and a trap. See DelibScenario for the whole family and what is measured. */
public final class Delib5ThinkingMain {
    public static void main(String[] args) throws Exception { DelibScenario.run(args, DelibScenario.Variant.T5_THINKING); }
}

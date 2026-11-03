package scenarios;

/** Deliberation scenario T4_DEADLINE: ten rooms and an answer wanted within --deadline=SECONDS: a good choice in time. See DelibScenario for the whole family and what is measured. */
public final class Delib4DeadlineMain {
    public static void main(String[] args) throws Exception { DelibScenario.run(args, DelibScenario.Variant.T4_DEADLINE); }
}

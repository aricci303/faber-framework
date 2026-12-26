package faber.agent;

/** The words for the agent's narration: the prompt asks for a <mental_flow_state>, the context shows it as MENTAL FLOW STATE, and the parser still reads the older tag <state_of_mind> if the model writes it. */
public final class MentalFlowTerms {
    private MentalFlowTerms() {}
    public static String label() { return "MENTAL FLOW STATE"; }
    /** The LOG header of the section that holds the whole mind at the end of a cycle: the harness's ledger ([ONGOING INTENTIONS]) and the model's own narration ([MENTAL FLOW STATE]). Log only: the model's context has no such header. */
    public static String mindLabel() { return "MIND STATE"; }
    public static String phrase() { return "mental flow state"; }
    public static String tag() { return "mental_flow_state"; }
}

package faber.agent;

/** The two notices the harness gives an agent that put a goal_id inside "parameters" instead of beside "operation_name": what it did, and what the harness did about it. */
public final class Notices {
    private Notices() {}

    /** The action ran as written; the agent is told once, in its next context. */
    public static String slipNotice(String artifactId, String operation) {
        return "your last action " + artifactId + "." + operation + " carried \"goal_id\" inside \"parameters\". goal_id is a field of the action itself, beside \"operation_name\"; inside \"parameters\" it is not read, so that action served no goal. It was executed as written. Put goal_id beside \"operation_name\" from now on.";
    }

    /** The harness moved the goal_id beside "operation_name" and attributed the action to the goal. */
    public static String slipRepair(String artifactId, String operation, String goalId) {
        return "your last action " + artifactId + "." + operation + " carried \"goal_id\" (\"" + goalId + "\") inside \"parameters\". The harness moved it beside \"operation_name\", attributed the action to goal " + goalId + ", and gave the operation only its own parameters. "
             + "goal_id is a field of the action itself, beside \"operation_name\": put it there from now on.";
    }
}

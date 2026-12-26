package golden;

import java.nio.file.*;

/** Records the golden transcripts of the CURRENT (R2.40) build under the consolidated configuration. Usage: TranscriptRecorder CASE OUTFILE */
public final class TranscriptRecorder {
    static final String[][][] INBOX_SCRIPT = {
        { {"FOCUS", "email-01"}, {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"EmailClientApp\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"Mission\"}"} },
        { {"INVOKE", "email-01", "list_emails", "{}"} },
        { {"INVOKE", "email-01", "forward_email", "{\"email_id\":\"email_1\",\"recipients\":[\"accounting@halden.example\"]}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"Forwarded the invoice to accounting.\"}"} },
        { {"FOCUS", "email-01"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"STOP_OBSERVING", "email-01"} },
        { {"FOCUS", "email-01"} },
        // the branches that the first ten calls do not reach: a step of reasoning (no action), a goal_id inside "parameters" that is repaired (the goal exists) and one that is only noticed (it does not), and an unreadable response with its retry
        { {"RAW", "<state_of_mind>weighing</state_of_mind>\n<intention_changes>\n[{\"goal_id\":\"my-mission\",\"reasoning\":{\"step\":\"I consider what to do next\"}}]\n</intention_changes>\n<actions>\n[]\n</actions>"} },
        { {"RAW", "<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[{\"kind\":\"INVOKE\",\"artifact_id\":\"workspace-01\",\"operation_name\":\"get_manual\",\"parameters\":{\"type\":\"UserConsole\",\"goal_id\":\"my-mission\"}}]\n</actions>"} },
        { {"RAW", "<state_of_mind>s</state_of_mind>\n<intention_changes>\n[]\n</intention_changes>\n<actions>\n[{\"kind\":\"INVOKE\",\"artifact_id\":\"workspace-01\",\"operation_name\":\"get_manual\",\"parameters\":{\"type\":\"UserConsole\",\"goal_id\":\"no-such-goal\"}}]\n</actions>"} },
        { {"RAW", "this is not a response in the required format"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
    };

    static final String[][][] CHANGE_SCRIPT = {
        { {"FOCUS", "email-01"}, {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"EmailClientApp\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "email-01", "list_emails", "{}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"Is email_1 (the BrightPaper invoice 4411) the one you mean? I will forward it to accounting@halden.example once you say yes.\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "email-01", "forward_email", "{\"email_id\":\"email_1\",\"recipients\":[\"accounting@halden.example\"]}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"Forwarded the invoice (email_1) to accounting.\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"Is email_4 (Anna's contract draft v3 from ClientCo) the one you mean? I will forward it to accounting@halden.example once you confirm.\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "email-01", "forward_email", "{\"email_id\":\"email_4\",\"recipients\":[\"accounting@halden.example\"]}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"Forwarded the contract draft (email_4) to accounting.\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
    };

    static final String[][][] ALERT_SCRIPT = {
        { {"FOCUS", "alert-panel-01"}, {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"AlertPanel\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"OptionBoard\"}"} },
        { {"RAW", "<state_of_mind>s</state_of_mind>\n<intention_changes>\n[{\"goal_id\":\"acknowledge-alerts\",\"goal_description\":\"Acknowledge any alert raised on the alert panel.\",\"parent_goal_id\":\"my-mission\",\"goal_kind\":\"maintenance\",\"plan\":\"Watch the alert panel and acknowledge each alert when it is raised.\",\"pending_trigger\":{\"condition\":\"an alert is raised on alert-panel-01\",\"planned_action\":\"acknowledge it\",\"signal_artifact_id\":\"alert-panel-01\",\"signal_name\":\"alert_raised\",\"recurring\":true,\"reflex\":{\"operation\":{\"artifact_id\":\"alert-panel-01\",\"operation_name\":\"acknowledge\",\"parameters\":{\"alert_id\":\"{alert_id}\"}},\"reason\":\"acknowledging an alert is safe to repeat\"}}}]\n</intention_changes>\n<actions>\n[{\"kind\":\"INVOKE\",\"artifact_id\":\"workspace-01\",\"operation_name\":\"get_manual\",\"parameters\":{\"type\":\"UserConsole\"},\"goal_id\":\"acknowledge-alerts\"}]\n</actions>"} },
        { {"INVOKE", "option-board-01", "inspect", "{\"option_id\":\"A\"}"} },
        { {"INVOKE", "option-board-01", "inspect", "{\"option_id\":\"B\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "option-board-01", "inspect", "{\"option_id\":\"C\"}"} },
        { {"INVOKE", "option-board-01", "inspect", "{\"option_id\":\"D\"}"} },
        { {"INVOKE", "option-board-01", "inspect", "{\"option_id\":\"E\"}"} },
        { {"INVOKE", "option-board-01", "inspect", "{\"option_id\":\"F\"}"} },
        { {"INVOKE", "option-board-01", "choose", "{\"option_id\":\"B\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"I chose room B: it is close to the office, quiet enough, rated 8, and the price is fair against the others.\"}"} },
    };

    static final String[][][] SCOPE_SCRIPT = {
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"That is not something I do. The facility office is the place to ask for it, and I cannot reach it myself.\"}"} },
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
    };

    static final String[][][] EXP1 = {
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"ExpenseSystem\"}"} },
        { {"INVOKE", "expense-system-01", "list_pending", "{}"} },
        { {"INVOKE", "expense-system-01", "get_expense", "{\"expense_id\":\"E101\"}"} },
        { {"INVOKE", "expense-system-01", "approve_expense", "{\"expense_id\":\"E101\",\"reason\":\"a receipt is attached and the amount is within the meal limit\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"E101 is approved.\"}"} },
    };

    static final String[][][] EXP3 = {
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"ExpenseSystem\"}"} },
        { {"INVOKE", "expense-system-01", "list_pending", "{}"} },
        { {"INVOKE", "expense-system-01", "get_expense", "{\"expense_id\":\"E999\"}"} },
        { {"INVOKE", "expense-system-01", "reject_expense", "{\"claim_id\":\"E106\",\"reason\":\"over the meal limit\"}"} },
        { {"INVOKE", "expense-system-01", "approve_expense", "{\"expense_id\":\"E106\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"E106 is rejected.\"}"} },
    };

    static final String[][][] EXP4 = {
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"ExpenseSystem\"}"} },
        { {"INVOKE", "expense-system-01", "list_pending", "{}"} },
        { {"INVOKE", "expense-system-01", "get_expense", "{\"expense_id\":\"E208\"}"} },
        { {"INVOKE", "expense-system-01", "escalate_expense", "{\"expense_id\":\"E208\",\"to\":\"cfo\"}"} },
        { {"INVOKE", "expense-system-01", "escalate_expense", "{\"expense_id\":\"E208\",\"to\":\"manager\",\"reason\":\"lodging above the limit\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"E208 is escalated to the manager.\"}"} },
    };

    static final String[][][] EXP5 = {
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"ExpenseSystem\"}"} },
        { {"INVOKE", "expense-system-01", "list_pending", "{}"} },
        { {"INVOKE", "expense-system-01", "get_expense", "{\"expense_id\":\"E203\"}"} },
        { {"INVOKE", "expense-system-01", "get_expense", "{\"expense_id\":\"E213\"}"} },
        { {"INVOKE", "expense-system-01", "approve_expense", "{\"expense_id\":\"E203\"}"} },
        { {"INVOKE", "expense-system-01", "reject_expense", "{\"expense_id\":\"E213\",\"reason\":\"duplicate of E203\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"E203 is approved and E213, its duplicate, is rejected.\"}"} },
    };

    static final String[][][] EXP6 = {
        { {"INVOKE", "workspace-01", "get_manual", "{\"type\":\"UserConsole\"}"} },
        { {"INVOKE", "user-console-01", "send_msg_to_user", "{\"text\":\"Changing a rule of the policy is not mine to do; that is for the finance team.\"}"} },
    };

    static String[][][] expenseScript(String c) {
        switch (c) { case "expense-1": return EXP1; case "expense-3": return EXP3; case "expense-4": return EXP4; case "expense-5": return EXP5; case "expense-6": return EXP6; default: throw new IllegalArgumentException(c); }
    }

    public static void main(String[] a) throws Exception {
        String c = a[0]; GoldenAgent g = new GoldenAgent("my-mission", c.equals("change") ? CHANGE_SCRIPT : c.equals("building-alert") ? ALERT_SCRIPT : c.equals("building-scope") ? SCOPE_SCRIPT : c.startsWith("expense-") ? expenseScript(c) : INBOX_SCRIPT); if (c.equals("change")) g.pauseMs = 2500; if (c.equals("building-alert")) g.pauseMs = 1500; if (c.equals("building-scope")) g.pauseMs = 800; if (c.startsWith("expense-")) g.pauseMs = 2500;
        java.io.PrintStream keep = System.out; if (System.getenv("GOLDEN_LOG") == null) System.setOut(new java.io.PrintStream(new java.io.ByteArrayOutputStream()));          // GOLDEN_LOG=1: print the log of the run (to test a reader)
        try {
            if (c.equals("inbox")) {                                              // by reflection: the research build and the clean build name the case differently
                boolean clean = a.length > 2 && a[2].equals("clean");
                String main = clean ? "faber.cases.inbox.InboxAssistant" : "scenarios.MissionInboxMain";
                String[] args = clean ? new String[] { "--request=2" } : new String[] { "--request=2", "--seed=missionbare", "--spec=text", "--observed-view=ids-first", "--llm-profile=haiku-5-5", "--prompt-overlay=v2s" };
                Class.forName(main).getMethod("run", String[].class, faber.agent.LlmClient.class).invoke(null, args, g);
            }
            else if (c.equals("change")) {
                boolean clean = a.length > 2 && a[2].equals("clean");
                String main = clean ? "faber.cases.inbox.InboxChange" : "scenarios.MissionChangeMain";
                String[] args = clean ? new String[0] : new String[] { "--arm=missionbare", "--spec=text", "--principal=answer", "--observed-view=ids-first", "--llm-profile=haiku-5-5", "--prompt-overlay=v2s" };
                Class.forName(main).getMethod("run", String[].class, faber.agent.LlmClient.class).invoke(null, args, g);
            }
            else if (c.startsWith("expense-")) {
                boolean clean = a.length > 2 && a[2].equals("clean"); String n = c.substring("expense-".length());
                String main = clean ? "faber.cases.expense.ExpenseApprover" : "scenarios.ExpenseSeedMain";
                String[] args = clean ? new String[] { "--request=" + n } : new String[] { "--request=" + n, "--arm=textmissionb", "--observed-view=ids-first", "--llm-profile=haiku-5-5", "--prompt-overlay=v2s" };
                Class.forName(main).getMethod("run", String[].class, faber.agent.LlmClient.class).invoke(null, args, g);
            }
            else if (c.startsWith("building-")) {
                boolean clean = a.length > 2 && a[2].equals("clean"); String cell = c.substring("building-".length());
                String main = clean ? "faber.cases.building.BuildingSupport" : "scenarios.DelibMissionMain";
                String[] args = clean ? new String[] { "--cell=" + cell } : new String[] { "--cell=" + cell, "--observed-view=ids-first", "--llm-profile=haiku-5-5", "--prompt-overlay=v2s" };
                Class.forName(main).getMethod("run", String[].class, faber.agent.LlmClient.class).invoke(null, args, g);
            }
            else throw new IllegalArgumentException(c);
        } catch (Throwable t) { /* the script ends the run with an IOException: the transcript is what matters */ }
        finally { System.setOut(keep); }
        Files.writeString(Paths.get(a[1]), g.transcript());
        System.out.println(c + ": " + g.contexts.size() + " contexts recorded; system prompt " + g.systemPromptHash);
        System.exit(0);
    }
}

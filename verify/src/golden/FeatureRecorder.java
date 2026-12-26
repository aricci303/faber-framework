package golden;

import java.nio.file.*;

/** Records what the model would be sent in a scripted run of any scenario main. Usage: FeatureRecorder MAIN_CLASS OUTFILE [SEED_GOAL_ID] */
public final class FeatureRecorder {
    public static void main(String[] a) throws Exception {
        FeatureAgent g = new FeatureAgent(a.length > 2 ? a[2] : "serve-user");
        java.io.PrintStream keep = System.out; System.setOut(new java.io.PrintStream(new java.io.ByteArrayOutputStream()));
        String err = "";
        // the research build runs a scenario on the original core prompt unless it is told otherwise: here it is told the consolidated configuration (v2s, the ids-first view)
        String[] args = a[0].startsWith("scenarios.") ? new String[] { "--llm-profile=haiku-5-5", "--prompt-overlay=v2s", "--observed-view=ids-first" } : new String[0];
        try { Class.forName(a[0]).getMethod("run", String[].class, faber.agent.LlmClient.class).invoke(null, args, g); }
        catch (Throwable t) { Throwable c = t; while (c.getCause() != null) c = c.getCause(); err = c.getMessage() == null ? c.toString() : c.getMessage(); }
        finally { System.setOut(keep); }
        Files.writeString(Paths.get(a[1]), g.transcript());
        System.out.println(a[0] + ": " + g.contexts.size() + " contexts; prompt " + g.systemPromptHash + "; ended by: " + err);
        System.exit(0);
    }
}

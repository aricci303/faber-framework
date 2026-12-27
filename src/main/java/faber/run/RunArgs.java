package faber.run;

import faber.agent.ModelSettings;
import faber.agent.SystemPrompt;
import java.io.IOException;

/** The arguments every scenario takes besides its own: the model, a file to copy the log to, and when a run ends. A scenario takes its own arguments out first. */
public record RunArgs(ModelSettings settings, String tee, String[] driverArgs) {
    public static final String USAGE = "[--model=ID] [--tee=FILE] [--max-seconds=N] [--quiet-stop=off] [--quiet-cycles=N] [--quiet-seconds=N] [--today=YYYY-MM-DD|real|off]";

    /** The day on which every scenario and case takes place unless --today says otherwise: before every trip that the scripts ask for (the first is 20 December 2026), and the same whenever a run is made. */
    public static final String SCENARIO_TODAY = "2026-12-01";

    public static RunArgs parse(String[] args) {
        String model = null, tee = null, today = SCENARIO_TODAY;
        for (String a : args) {
            if (a.startsWith("--model=")) { model = a.substring("--model=".length()).trim(); if (model.isEmpty()) throw new IllegalArgumentException("--model takes the id of a model (e.g. claude-haiku-5-5)"); }
            else if (a.startsWith("--tee=")) { tee = a.substring("--tee=".length()).trim(); if (tee.isEmpty()) throw new IllegalArgumentException("--tee takes the name of a file to write the log to as well"); }
            else if (a.startsWith("--today=")) today = a.substring("--today=".length()).trim();
            else if (a.startsWith("--max-seconds=") || a.startsWith("--quiet-stop=") || a.startsWith("--quiet-cycles=") || a.startsWith("--quiet-seconds=")) continue;       // read by ScenarioDriver.quietStop
            else throw new IllegalArgumentException("a scenario does not take '" + a + "'" + (a.startsWith("-D") ? " (a switch is set through the environment: JAVA_TOOL_OPTIONS=\"" + a + "\" bash run.sh ...)" : "") + "; its other arguments are " + USAGE + ", all optional");
        }
        if (today.equals("off")) faber.agent.Clock.hideDate();
        else if (today.equals("real")) faber.agent.Clock.useRealDate();
        else try { faber.agent.Clock.useDate(java.time.LocalDate.parse(today)); } catch (java.time.format.DateTimeParseException e) { throw new IllegalArgumentException("--today takes a date (2026-12-01), real (the date of the machine) or off (no date, only the time)"); }
        return new RunArgs(model == null ? ModelSettings.DEFAULT : ModelSettings.DEFAULT.withModel(model), tee, args);
    }

    /** The console in UTF-8, and, with --tee, the same lines written to a file as they go (for a watcher in another window). */
    public void startLog() throws IOException {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        if (tee == null) return;
        java.nio.file.Path tp = java.nio.file.Path.of(tee); if (tp.getParent() != null) java.nio.file.Files.createDirectories(tp.getParent());
        final java.io.PrintStream console = System.out, file = new java.io.PrintStream(new java.io.FileOutputStream(tp.toFile()), true, "UTF-8");
        System.setOut(new java.io.PrintStream(new java.io.OutputStream() {
            @Override public void write(int b) { console.write(b); file.write(b); }
            @Override public void write(byte[] b, int off, int len) { console.write(b, off, len); file.write(b, off, len); }
            @Override public void flush() { console.flush(); file.flush(); } }, true, "UTF-8"));
    }

    /** The first line of a run's log. */
    public void announce() { System.out.println("[faber] model: " + settings.modelId + " (" + settings.describe() + "); system prompt: " + SystemPrompt.fingerprint() + "; harness switches: notebook=" + (faber.environment.NotebookArtifact.flat() ? "flat" : "off") + ", resolved=" + (faber.agent.ResolvedLine.gistOn() ? "gist" : "ids") + ", closereason=" + (faber.agent.ClosingReason.on() ? "on" : "off") + ", idle=" + (faber.agent.IdleTurn.on() ? "empty" : "wait") + ", timedwait=" + (faber.agent.TimedWait.on() ? "on" : "off") + ", prompt=" + faber.agent.Milestone.name() + ", today=" + faber.agent.Clock.describeToday()); }
}

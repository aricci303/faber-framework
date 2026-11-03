package scenarios;

import faber.agent.LlmProfile;
import faber.agent.LlmProfiles;

/**
 * The agent profile of a scenario, from the arguments of its main — the same ones the DevL tools take, all optional and in any order:
 *
 *   --llm-profile=NAME     a profile of the catalog (faber/agent/llm-profiles.json), e.g. haiku-5-5; default: the catalog's default (sonnet-5)
 *   --llm-model=ID         another model id for the profile
 *   --prompt-overlay=ID    a named overlay on the core system prompt
 *   --time-awareness       the agent's local clock: the harness shows the time in every cycle's context (-Dfaber.clock=on) and the overlay clock-lines explains it (added to any other overlay: a+clock-lines)
 *   --bounded-flow         a reasoning may span turns, and a goal may carry a reactivity cue: the harness accepts a cycle with no action that advances a reasoning (-Dfaber.reasoning=on) and the overlay
 *                          bounded-flow teaches it (added to any other overlay: a+bounded-flow)
 *   --signal-values        the manuals show the values each signal carries, by name (-Dfaber.manual.signalValues=on): what an agent needs to bind a parameter from a signal. It changes the default manuals in the system prompt.
 *   --reflexes             reflexes: the agent may pre-commit a reaction the harness performs when a signal arrives, with no model call (-Dfaber.reflex=on); it also shows the manuals' signal values (--signal-values), which a reflex
 *                          binds from, and adds the overlay reflex (to any other overlay: a+reflex)
 *   --respond              (scenarios with a sender to recognise) answer the agent's one question about it; read with hasFlag, ignored here
 *
 * With no argument the profile is LlmProfiles.defaultProfile(), which also honours -Dfaber.llm.profile, -Dfaber.llm.model and the other process-wide properties. An argument that is not one of these, or has no value,
 * is an error that says so (a typo must not become a silent default, and an overlay that was asked for must not be ignored while the run records "prompt core").
 */
public class ProfileParser {

	public static final String USAGE = "[--llm-profile=NAME] [--llm-model=ID] [--prompt-overlay=ID] [--time-awareness] [--bounded-flow] [--signal-values] [--reflexes] [--respond]";

	/** Whether a flag such as --respond is among the arguments. */
	public static boolean hasFlag(String[] args, String flag) { for (String a : args) if (a.equals(flag)) return true; return false; }

	public static LlmProfile fetchProfile(String[] args) {
		String profile = null, model = null, overlay = null;
		for (String a : args) {
			if (a.startsWith("--llm-profile=")) profile = value(a, "--llm-profile", "the name of a profile of the catalog (faber/agent/llm-profiles.json)");
			else if (a.startsWith("--llm-model=")) model = value(a, "--llm-model", "the id of a model (e.g. claude-haiku-5-5)");
			else if (a.startsWith("--prompt-overlay=")) overlay = value(a, "--prompt-overlay", "the id of a prompt overlay");
			else if (a.equals("--respond") || a.equals("--time-awareness") || a.equals("--bounded-flow") || a.equals("--signal-values") || a.equals("--reflexes")) continue;                              // read by the scenarios that have a sender to recognise
			else throw new IllegalArgumentException("a scenario does not take '" + a + "'; its arguments are " + USAGE + ", all optional");
		}
		if (hasFlag(args, "--time-awareness")) { System.setProperty("faber.clock", "on"); overlay = overlay == null ? "clock-lines" : overlay + "+clock-lines"; }
		if (hasFlag(args, "--signal-values") || hasFlag(args, "--reflexes")) System.setProperty("faber.manual.signalValues", "on");
		if (hasFlag(args, "--reflexes")) { System.setProperty("faber.reflex", "on"); overlay = overlay == null ? "reflex" : overlay + "+reflex"; }
		if (hasFlag(args, "--bounded-flow")) { System.setProperty("faber.reasoning", "on"); overlay = overlay == null ? "bounded-flow" : overlay + "+bounded-flow"; }
		return LlmProfiles.resolve(profile, model, overlay);     // an unknown profile or overlay fails here, as a launch error that names what exists
	}

	private static String value(String arg, String name, String what) {
		String v = arg.substring(name.length() + 1).trim();
		if (v.isEmpty()) throw new IllegalArgumentException(name + " takes " + what);
		return v;
	}

	/** What a scenario prints first, so that its log says which agent it was (the same words the DevL tools use). */
	public static void announce(LlmProfile profile) {
		System.out.println("[faber] llm profile: " + profile.name + " (" + profile.provider + ", model " + profile.modelId + "), prompt " + profile.promptId());
		System.out.println("[faber] llm: " + profile.describeSettings());
		System.out.println("[faber] clock: " + (faber.agent.ClockMode.enabled() ? "on (the agent sees the time)" : "off"));
		System.out.println("[faber] manuals: " + (faber.environment.Manual.signalValuesShown() ? "show the values each signal carries" : "signals by name and description only"));
		System.out.println("[faber] reflexes: " + (faber.agent.ReflexMode.enabled() ? "the agent may pre-commit a reaction the harness performs when a signal arrives (cooldown " + faber.agent.ReflexMode.cooldownMillis() + " ms, at most " + faber.agent.ReflexMode.maxActive() + " active, " + faber.agent.ReflexMode.maxFires() + " firings for a recurring one)" : "off"));
		System.out.println("[faber] reasoning: " + (faber.agent.ReasoningMode.enabled() ? "may span turns (a cycle with no action that advances a reasoning is accepted; at most " + faber.agent.ReasoningMode.bound() + " in a row)" : "off (every cycle commits to an action)"));
		// the text the agent reads, and the notebook mode that is part of it: the DevL runner switches the notebook's safe mode on (68,233 characters, a861f6f56d88), a scenario's main leaves it off (67,645, 1444f6d7f450),
		// so a log of one is not a log of the other unless it says which it was
		System.out.println("[faber] system prompt: " + faber.agent.SystemPrompt.fingerprint(profile.systemPrompt()) + " (notebook safe mode: " + (faber.environment.NotebookArtifact.safeMode() ? "on" : "off") + ")");
	}
}

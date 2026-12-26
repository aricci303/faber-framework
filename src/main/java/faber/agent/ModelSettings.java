package faber.agent;

/** How an agent talks to its model: which one, with what limits. The consolidated line runs one model with these settings; --model=ID names another. */
public final class ModelSettings {
    public static final ModelSettings DEFAULT = new ModelSettings("claude-haiku-5-5", 8192, 32000, false, 3);

    public final String modelId;
    /** The output budget of a call, and the ceiling to which it is raised for a call that returns no text. */
    public final long maxTokens, maxTokensCap;
    public final boolean thinkingDisabled;
    /** How many times a response that cannot be read is asked for again, with the reason, before the run gives up. */
    public final int formatAttempts;

    public ModelSettings(String modelId, long maxTokens, long maxTokensCap, boolean thinkingDisabled, int formatAttempts) {
        if (modelId == null || modelId.isBlank()) throw new IllegalArgumentException("no model id");
        if (maxTokens < 1) throw new IllegalArgumentException("maxTokens must be at least 1 (got " + maxTokens + ")");
        if (formatAttempts < 1 || formatAttempts > 20) throw new IllegalArgumentException("formatAttempts must be between 1 and 20 (got " + formatAttempts + ")");
        this.modelId = modelId.trim(); this.maxTokens = maxTokens; this.maxTokensCap = maxTokensCap; this.thinkingDisabled = thinkingDisabled; this.formatAttempts = formatAttempts;
    }

    public ModelSettings withModel(String id) { return new ModelSettings(id, maxTokens, maxTokensCap, thinkingDisabled, formatAttempts); }

    public LlmClient newClient() { return new LlmClient.AnthropicLlmClient(this); }

    public String describe() {
        return "maxTokens=" + maxTokens + (maxTokensCap > maxTokens ? " (raised up to " + maxTokensCap + " for a call that returns no text)" : "") + ", thinking=" + (thinkingDisabled ? "disabled" : "default") + ", " + formatAttempts + " attempts per unreadable response";
    }
}

package faber.run;

/** Prints the fingerprint of the system prompt that this JVM loads (the size and the first bytes of its SHA-256), with the classpath it is started with: how a batch and the control script know WHICH prompt they are about to run. */
public final class PromptFingerprint {
    private PromptFingerprint() {}

    public static void main(String[] args) { System.out.println("[prompt] " + faber.agent.SystemPrompt.fingerprint()); }
}

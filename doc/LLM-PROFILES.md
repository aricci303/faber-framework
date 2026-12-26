# LLM profiles and prompt overlays

*How an agent talks to its language model is a value, not a line of code (R1.17). The agent and its architecture name no model and no provider; a **profile** says which model, with what limits, reading which system prompt. Different agents of one run may have different profiles. The default profile is the behaviour the framework has always had.*

## 1. The profile

An immutable `faber.agent.LlmProfile`:

| field | meaning | default (profile `sonnet-5`) |
|---|---|---|
| `name` | what a record says the agent was | `sonnet-5` |
| `provider` | whose client talks to the model (`LlmClients`) | `anthropic` |
| `modelId` | the model, as the provider knows it | `claude-sonnet-5` |
| `maxTokens`, `maxTokensCap` | output tokens per call, and how far a call that returned no text (hidden thinking spent the budget) may be raised | 8192, 32000 |
| `thinkingDisabled` | `thinking: "disabled"` turns the model's thinking off explicitly; anything else leaves the model's own default | no |
| `formatAttempts` | how many times the architecture asks again when a reply cannot be read, with a note saying what was wrong (was a constant, 3) | 3 |
| `prompt` | the system prompt: `core` (the first core), `v2` or `v2a` (the second core, concepts first, or its flat order kept as a baseline; each implies the features it describes), or the id of an overlay; ids are joined with `+` (`v2+candidates`) | `core` |

`Agent(id, profile, seed)` builds an agent for a profile. `Agent(id, seed)` uses the default profile; `Agent(id, client, seed)` and `Agent(id, client, profile, seed)` take a client of their own (a scripted one in tests) and read the profile's system prompt.

## 2. The catalog and how a launch chooses

The catalog is `src/main/resources/faber/agent/llm-profiles.json`: `sonnet-5` (the default), `sonnet-5-5`, `haiku-5-5`, `opus-5-5`. To add a model, add an entry; the ids are the provider's (check your Console).

A launch picks a profile by name and adjusts it. In order of precedence:

1. **what the launch names**: a tool's `--llm-profile=NAME`, `--llm-model=ID`, `--prompt-overlay=ID`;
2. **the process-wide properties**: `-Dfaber.llm.profile=NAME`, `-Dfaber.llm.model=ID`, `-Dfaber.llm.maxTokens=N`, `-Dfaber.llm.maxTokensCap=N`, `-Dfaber.llm.thinking=disabled`, `-Dfaber.prompt.overlay=ID`;
3. **the catalog**.

The scenario mains take the same arguments through `scenarios.ProfileParser` — `--llm-profile=NAME`, `--llm-model=ID`, `--prompt-overlay=ID`, all optional and in any order, an unknown or empty one is an error — and the properties work for them too: `java -Dfaber.llm.profile=haiku-5-5 scenarios.Scenario09Main`.

A model named alone makes an *ad hoc* profile whose name says so (`ad hoc (claude-haiku-4-5)`); a catalog profile with another model says so in its name (`haiku-5-5+model=…`); a profile with an overlay likewise (`…+prompt=<id>`). An unknown profile is a launch error that lists the ones that exist.

## 3. What a run records

* the console and the log: `[devl] llm profile: haiku-5-5 (anthropic, model claude-haiku-5-5), prompt core`, `[devl] system prompt: N chars, sha256 …` (the hash of the exact text the agent reads) and, once the agent exists, `[devl] llm model: …`;
* the first line of the result: `llm=… profile=… prompt=…`;
* a learning snapshot's options (`llm_model`, `llm_profile`, `prompt`) and its provenance line; a consolidation candidate's lineage (`revised_with_model`, `…_profile`, `…_prompt`);
* the summariser (`tools/summarize_run.py`): `llm=… profile=… prompt=…` and a comparison row; the rebuild tool writes the same fields from a log.

## 4. Prompt overlays

**The system prompt is one core for every model.** The core is the architecture's text; it is what "the architecture works with this model" is a claim about. A model that needs something said that the core does not say gets an **overlay**: a short, additive text, named by the profile and composed *between the core text and the manuals* (`SystemPrompt.compose`). With no overlay the prompt is the constant it has always been, byte for byte (hash `a861f6f56d88`).

An overlay is a file `<id>.md`: the resource `faber/agent/prompt-overlays/<id>.md`, or, for an experiment without a rebuild, a file in the directory named by `-Dfaber.prompt.overlays=DIR`. It is identified in every record by its id and the first 12 hex digits of its hash (`haiku-hint@3fa9…`). One that cannot be found says where it looked; one named like a path or left empty is refused. An overlay is read once per id in a JVM, and `LlmProfiles.resolve` checks it at once, so that one that does not exist is a launch error.

**One overlay ships: `act-and-observe`** (R1.21), written for a measured failure — Haiku asks where Sonnet observes, and the scenarios stall — to be tried on both models as a recorded 2×2 (`--prompt-overlay=act-and-observe`; `FINDINGS.md` R1.21 has its text and its reasons). Any further one is to be written only when a measured failure asks for it. The rules for using one:

* **It is a treatment, not a default.** Measure the model with the core first (that tells what the architecture asks of a model by itself); then the overlay, as a recorded condition.
* **Test it on every model that matters, not only the one it was written for**: a 2×2 of model by prompt. An overlay that helps Haiku and does nothing to Sonnet was model-specific; one that helps both was a general improvement the core lacked, and belongs in the core (a new materials version).
* **Each overlay's reason is recorded in `FINDINGS.md`**, with the run that showed the failure; not in the overlay file, because everything in that file is read by the agent.
* **Keep it short.** A long overlay is a fork of the prompt.

## 5. Providers

A provider is a way to make the client of a profile: `LlmClients.register("name", profile -> client)`. `anthropic` is registered; another (an OpenAI-compatible endpoint, a local model) is one more registration and a profile that names it. Nothing in the agent changes. Its demands are the architecture's: a system prompt of about 17,000 tokens before the first cycle, and a reply in three blocks with JSON inside, which the tolerant parser and the retry (`formatAttempts`) are there to make survivable.

## 6. What this does not do

* The real Anthropic client path is as before, with its settings from the profile; it could not be run in the sandbox where this was built (no SDK): **check the first launch's header and the `[LLM] model in use: …` line.**
* `AnthropicLlmClient` is still a nested class of `LlmClient.java`; moving it to its own package would make the interface file provider-free, and was left for a step of its own.
* Agent-visible texts other than the system prompt (the DevL stage messages, requests, manuals of the DevL artifacts) have no variants. The same question arises for them, and the same rules would apply.

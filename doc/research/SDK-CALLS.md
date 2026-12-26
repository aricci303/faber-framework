# What the SDK lets us do with a model call

*Written 28 October 2026, for the interrupt of `BOUNDED-RATIONALITY-MODEL.md` §2.1, which needs to be able to **abandon a model call that is in flight**. Sources: the official Java SDK page (platform.claude.com, "Java SDK": client configuration, retries, timeouts, long requests, streaming, async, error handling) and the SDK middleware page, read in full; the project's own code and logs. **Everything about the real SDK's behaviour is from the documentation and is unverified here**: the sandbox this work is done in has only a stub of the SDK. The probe at the end exists to verify it.*

## 1. How the project calls the model today

* The client is `AnthropicOkHttpClient.fromEnv()`: **no timeout and no retries set by us**, so the SDK's defaults apply.
* The call is the **blocking** `client.messages().create(params)`.
* Around it, **our own loop retries `InternalServerException` forever** ("Claude is overloaded… retrying in few sec", 3–6 s apart): a deliberate earlier choice ("as before"). `callWithRetries` then handles an empty or truncated response (more output budget, up to the ceiling).
* Nothing else is caught: any other exception ends the run ("Model cannot be accessed").

## 2. What the SDK documentation says

| topic | what it says |
|---|---|
| **retries** | 2 by default, with a short exponential backoff, **silent**; only connection errors, 408, 409, 429 and 5xx are retried; `maxRetries(n)` on the client builder (`0` disables them). |
| **timeout** | **10 minutes by default.** For a streamed request the default is computed from `maxTokens` (10 minutes up to 1 hour); for a non-streamed one it "scales from a 30-second minimum up to a 10-minute maximum based on `maxTokens`" (the formula is not given). Per request: `RequestOptions.builder().timeout(Duration)`; per client: `.timeout(Duration)` on the builder. |
| **long requests** | the SDK **throws** if a non-streamed request is expected to take more than 10 minutes, unless streaming is used or the timeout is overridden; it pings periodically to keep idle connections alive. |
| **streaming (sync)** | `client.messages().createStreaming(params)` returns a `StreamResponse`, used in a try-with-resources: leaving the block **closes** it. |
| **streaming (async)** | `client.async().messages().createStreaming(params).subscribe(...)` returns an `AsyncStreamResponse` (with `onCompleteFuture()`); `client.async().messages().create(params)` returns a `CompletableFuture<Message>`. The page does not say what cancelling either does. |
| **accumulation** | `MessageAccumulator` rebuilds the full `Message` from the stream's events, as the non-streaming call would have returned it. |
| **observability** | `ANTHROPIC_LOG=info` or `debug` enables OkHttp logging; an interceptor (`Interceptor.syncOnly(...)`, the SDK's middleware) can see each HTTP attempt. |
| **errors** | `AnthropicIoException` for network errors, `RateLimitException` (429), `InternalServerException` (5xx), `SseException` for an error after a stream has started, among others. |

## 3. What our logs say about the 26-minute call

**No log of the three archives I have contains a line from our overload loop** (0 occurrences of "overloaded" or "retrying in", in the 26-minute run and in all the others): **the time was spent inside the SDK's call**. With the defaults a single call can last up to **three attempts of up to 10 minutes** (the first try and two silent retries), which makes about **30 minutes** the worst case, and the observed 1,581 s (26 minutes) fits. It is **not proven** (the SDK does not log its retries), and `[LLM] call took X s` (R1.30) will show it next time; `ANTHROPIC_LOG=info` would show the attempts.

## 3b. What the probe found (SDK `anthropic-java-core` 2.53.0, Java 25, Haiku 5.5 and Sonnet 5, 28 October 2026)

| question | answer |
|---|---|
| Does the project compile and run against the real SDK with the documented builder chain? | **Yes** (`.builder().fromEnv().timeout(…).maxRetries(…).build()` and the streaming types). |
| What does a call that exceeds its timeout throw? | **`com.anthropic.errors.AnthropicIoException`, message "Request failed", caused by `java.io.InterruptedIOException` ← `okhttp3.internal.http2.StreamResetException`**. It is **not a distinct timeout class**: a timeout is recognised by the `InterruptedIOException` in the cause chain (which is also what our own thread being interrupted looks like). |
| Does the SDK repeat a timed-out call silently? | **Yes, confirmed**: with a 1 s limit and the default retries the call failed after **4.2 s (Sonnet) and 4.4 s (Haiku)**; with `--retries=0` after **1.4 s and 1.5 s**: three attempts against one. With the default 10-minute timeout that is **up to about 30 minutes** for one call, which fits the 26-minute call of R1.30. |
| How soon does streamed text arrive? | The first text after **0.9–1.15 s** on both models, then incrementally (at the cut, 20 chunks on Sonnet and 44 on Haiku in the second after the first text; the full 1,091 characters in 76 chunks: **3.8 s on Sonnet, 1.6 s on Haiku after the first text, about 165 and 420 output tokens a second**). |
| Can a stream be closed before it is finished? | **Yes: the close took 0.7–0.8 ms**, raised nothing, and the loop ended at 2.0 s as asked; what had arrived (222 and 583 characters) was in hand. |
| What is billed for a cancelled stream, and does the server stop generating? | **Not known**: the Console's usage for the three requests was not in the first report. |
| Do events arrive while the model thinks? | **No.** On the T5 room-choice request with the default thinking, **Haiku** sent `message_start` at 2.9 s and opened its thinking block at 2.9 s, then **nothing until one single `thinking_delta` at 10.3 s** (a silence of **7.4 s**), then a signature, then the text, 171 deltas from 10.3 to 13.2 s (about 59 a second). **Sonnet**: thinking block at 1.35 s, **one `thinking_delta` at 16.4 s (a silence of 15.1 s)**, then 144 text deltas from 16.5 to 23.5 s (about 20 a second). **No heartbeat or ping events** in either. So **a stream says nothing about the model's thinking until it is over**: its length can only be measured as elapsed time. |
| What is billed for a cancelled stream? | **Still not measured** (the Console figures were not in the report). Secondary sources (blogs and gateway documentation, **not Anthropic's**) say that tokens generated before the abort are billed, with some more generated after it, and that Anthropic has **no server-side cancel primitive** (closing the connection is the only signal). Consistent with the expectation; unverified. |

## 4. What follows for the design

1. **Call limits (built, off unless named).** `-Dfaber.llm.timeoutSeconds=N` and `-Dfaber.llm.maxRetries=N` are given to the client's builder; a run's `[LLM] model in use` line says which limits it has. **A caveat that makes the choice of N important**: with a blocking call one cannot tell *slow generation* from *a hung call*. A Sonnet cycle that legitimately reaches the output ceiling (32,000 tokens) takes minutes; a timeout short enough to cut a hang would cut it too. So **a timeout should scale with the output budget** (a rough rule: at least `maxTokens / 50` seconds), or, better, be an **idle** timeout, which needs streaming.
2. **A timeout is an exception we do not handle.** Only `InternalServerException` is retried by our loop; a timeout would end the run. What is thrown, and how soon, is the first thing the probe measures. The silent SDK retries and our own loops **multiply** (SDK × our overload loop × the output-budget escalation): I would set the SDK's retries low (0 or 1) and put the retrying in our own, **logged** code.
3. **Streaming is the common base of four things we want**, and none of them is possible with a blocking call: **stall detection** (an idle timeout: no event for N seconds), a **turn budget** (elapsed time and tokens, counted live from the stream), **interrupts** (closing the stream when an event the agent enabled arrives) and a **live tempo** (the tokens and seconds of the step in progress). The cost is a more complex client (accumulating the events, the thinking blocks) that cannot be tested against the real SDK in the sandbox.
4. **Cancelling.** Synchronous: close the `StreamResponse`. The documentation does not say what the server does after the close or **what is billed** for the tokens already generated; that is measured, not assumed. Asynchronous: unspecified on the page.

## 4a. What the events probe means for the design (R1.40)

* **A live tempo of the thinking is impossible.** The stream carries nothing while the model thinks; only the text phase can be followed (tokens as they come). A **turn budget in tokens cannot be enforced live**; one in **seconds** can (close the stream after T seconds), at the cost of losing the thinking done.
* **An idle timeout is safe only in three phases**: (0) before `message_start` (connection and queue: 30 s is generous, since it came after 1.3–2.9 s); (1) while a thinking block is open and no text has come: **the thinking allowance** (the scaled limit of `auto`: a silence of 7–15 s here is ordinary, and longer is possible); (2) once text is flowing, a **short idle timeout** (15–20 s: deltas come 20 to 60 times a second). The gain over a plain call timeout is catching a hang **before the first event** and **in mid-text** quickly; a hang inside thinking cannot be told from long thinking.
* **An interrupt can be estimated, not yet measured**: in T6 the alert arrives at 8 s, inside the first long cycle; today it waits for that cycle to end and then for one more (reaction 36–46 s); with an interrupt the abandoned cycle is closed at once and a new one, which sees the alert, takes one cycle (about 10–25 s on these models), so **about two to three times faster**, at the price of the thinking done and lost (and billed).

## 4b. What was built from the findings (R1.39)

* **Our own bounded, logged retry on an I/O failure** (`-Dfaber.llm.ioRetries=N`, 2 by default, 0 to fail at the first): each failure is logged with the attempt, the cause chain and "most likely the call timeout" when an `InterruptedIOException` is in it; the end, when the retries are used up, is an `IllegalStateException` that says why and which settings to look at. **This changes the default only in the failure path**: until now an `AnthropicIoException` ended the run.
* **`-Dfaber.llm.timeoutSeconds=auto`**: each call gets a timeout **of its own**, `30 s + 1 s per 80 output tokens` (132 s at 8,192 tokens, 234 s at 16,384, 430 s at 32,000), about 2.5 times what the budget could take at the speeds measured, applied **per call** (`RequestOptions`, documented) so that the escalation to a larger output budget gets a larger limit; a number is still the client's own.
* **The recommended setting for real runs**: `-Dfaber.llm.timeoutSeconds=auto -Dfaber.llm.maxRetries=0`: a hung call at 8,192 tokens then costs at most 3 × 132 s (about 7 minutes, every attempt logged) instead of about 30 minutes in silence. The defaults are unchanged otherwise.

## 5. The probe (run it once; a few cents)

`faber.devl.LlmProbeMain` runs against the real SDK and prints a block of facts (`=== PROBE RESULT ===`) to send back. From a project with `ANTHROPIC_API_KEY` set, as any other main (for example `java -cp target/classes:$(cat target/classpath.txt) faber.devl.LlmProbeMain --mode=all`):

* **`call`**: one ordinary call through the project's own client (the call limits apply if given): the time, the tokens.
* **`timeout`**: the same call with a timeout of 1 s (`--timeout=N`) and the SDK's retries as they are (`--retries=N` to set them): **what is thrown, and after how long** (a total near `(retries + 1) × timeout` means the SDK repeated the call silently). Run it twice, with and without `--retries=0`, to see the difference.
* **`events`** (new, not part of `all`): the T5 room-choice request streamed with the project's thinking settings, and the **events counted by kind** (text, thinking, signature, start, stop…), with the **longest silence** between two events and what it was between: do events arrive while the model thinks?
* **`quick`** (new, not part of `all`): what a **short** call costs with **thinking off** and with the profile's default, on three judgments (an alert to acknowledge or ignore; which of two rooms fits, where one fails a capacity constraint; and **the T5 room choice**, 12 rooms with a capacity constraint and a trap, which needs reasoning), each `--repeats=5` times: the **median, fastest and slowest** time to the first text and in all, and the **answers given** (are the quick ones right?). The measure of an *intuitive step* (`REFLEX-MODEL.md` §8).
* **`stream`**: the same request streamed and **closed after 2 s** (`--cancel-after-ms=N`), then streamed again to the end for comparison: the **time to the first text**, **what had arrived when it was closed**, **how long the close took**, and the full one's length and time.
* It also prints the **SDK's location** (which shows its version), the Java version, and the limits in force.

**What each answer decides**: the exception class and the time of a timeout → how the client handles it (retry N times, logged, then fail with a message); the time to the first text and the chunks at the close → whether a live tempo and an interrupt are viable (a close that takes milliseconds and text that arrives incrementally); **the Console's usage for the last three requests** (the output tokens of the cancelled stream against the full one) → what an interrupt costs.

## 6. The staging

0. **Done**: the call limits, the probe (R1.38) and the explicit handling of a timeout, with the automatic timeout (R1.39). 1. **Next**: `--mode=events` on both models (does anything arrive during hidden thinking?) and the Console's usage for a cancelled stream. 2. **A streaming client** behind `-Dfaber.llm.streaming=on`, returning the same `LlmCallResult`, with an idle timeout and the turn budget; it is verified by the probe's findings and a smoke test on the real SDK before any real run. 3. **The interrupt** of `BOUNDED-RATIONALITY-MODEL.md` §2.1: the agent enables it on a trigger; the harness closes the stream when the trigger's event arrives, redelivers the percepts the abandoned cycle had been given, and tells the agent what was lost.

# Messages and speech acts (design note, 0.34.0, 15 Dec 2026)

Status: groundwork. Scenario 29 (SpeechActs) and its reader exist; the prompt is NOT changed yet. The first prompt step will be a short "reading a message" rule, kept deliberately light.

## 1. Why
Every message that reaches the agent is an act, not just text: a request to do something, a question, an information to take into account, an answer to a question the agent asked, the withdrawal of an earlier request, or a courtesy. Several problems seen so far are one problem seen from different sides: E4 (a question gets no answer when it arrives while a consult is pending), G3 (a "tell" handled as a directive: the preference lands in the goal text), SCD (withdrawal), G2 (asking instead of acting), scenario 28 Q2 (an ambiguous "No").

## 2. Acts and the BDI objects they produce
Framework: Austin/Searle; KQML and Jason performatives (tell -> +belief, achieve -> +!goal, ask, untell, unachieve).

| Act | Consequence in the agent | Obligation |
|---|---|---|
| directive (request to do) | a goal, recording the message it came from (goal origin, L9) | report the outcome |
| question | a goal of answering (or an immediate reply) | answer |
| tell (new information) | a belief; into the notebook if it must outlive the session | none, but it must be used when relevant |
| response to the agent's own question | resolves the pending wait; it must be matched to the right open question | continue the waiting goal |
| withdrawal of a directive | changes the status of that goal (dropped, with reason) | confirm only if useful |
| acknowledgement / courtesy | nothing | none |

The model classifies (interpretation); the consequence is a BDI object the harness can see. "Unanswered messages" is derivable: open goals whose origin is a message with no answer. Three ways to use it, in increasing strength: (1) strengthen prospective memory; (2) a harness agenda line; (3) a prompt rule. We go with (3), short, first.

## 3. Cautions
- A rule too rigid ("classify every message as one of N types") would make the mental flow brittle in communication. The rule stays short and descriptive.
- Messages from other agents (later) add sender, authority and provenance: a `tell` from an agent is a belief with a source, not a command.

## 4. Memory taxonomy: what the harness encodes (offered, not confirmed)
A "harness fact" is provenance (written by the architecture's automatic processes), not a memory type.

| Cognitive notion | In Faber |
|---|---|
| perception / sensory buffer | percepts |
| working memory, perceptual part | WORKSPACE (with the coverage line) |
| working memory, deliberative part | mental-flow state, intentions, plans, triggers |
| prospective memory | pending triggers |
| procedural | reflexes |
| semantic (deliberate encoding) | notebook |
| episodic (automatic encoding, cue-driven retrieval) | Episodes artifact |
| metamemory | coverage line, line of closed goals |

## 5. Evidence plan
Baseline first: `baseline.sh SAQ` (scenario 29, `+front`, 6 runs), read with `tools/memory/speechact_read.py` and labelled by hand against SA_EXPECT. Only then the rule, and the same batch again.

## 6. Evidence so far (17 Dec 2026; one model, claude-haiku-5-5, prompts unchanged)
- Scenario 29 (7 acts, isolated clean messages), 6 runs: all acts handled as expected, 42/42. No prompt rule is needed for that.
- Scenario 30 (16 acts, fixed delays, user may overlap): the act was named in the agent's own words in 192/192 messages (two batteries); where it went wrong the consequence was wrong (over-asking, a tell held back for consent, a question turned into an open item), not the reading; part of it was the script (messages that arrived before the agent had answered).
- Scenario 31 (18 acts, a user who TAKES TURNS and says nothing ambiguous), 6 runs: every act handled as registered, including the definition as a convention, a question about the past (from the record or from its own view), a directive conditional on the world, a conditional directive and its rejection, a withdrawal and an untell.
- Claim: the agent reads each message as a speech act without being told, and the reading is visible in its mental flow; clean conditions, one model.
- Residue: the agent's own acts. An offer or question of its own becomes an obligation it carries ("the Paris to Berlin request is still open", 1/6), and in 4/6 it offered a seat change the tool cannot do. A message-reading rule would not touch this; it concerns commissives (the agent's offers) and the memory of what is owed by the user.

## 7. Assumption on the user's input (researcher's principle, 18 Dec 2026)
The scenarios that investigate and show the core features of the agent assume a well-behaved user: clear requests and information, one request at a time, the next message after the agent has answered, nothing ambiguous, contradictory or irrational. Reason: the quality of the user's language and conduct decides a good part of what any agent can do, and mixing the two questions blurs both. How the agent copes with ambiguous, low-quality or irrational input is a separate theme, to be tackled later, with its own taxonomy of input faults (ambiguity, overlap, contradiction, wrong premise, irrelevance, adversarial). Results are stated "with a well-behaved user". Scenario 30 (fixed delays, overlap) stays as the first stress case of that later theme; scenario 31 (turn-taking) is the demonstration.

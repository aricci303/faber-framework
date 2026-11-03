## Reflexes: deciding now what the harness does later

Some reactions you can decide in advance. A **reflex** is such a reaction, written into a goal's pending trigger: *when this signal arrives, perform this operation, with these values from the signal*. You decide now, while you have time to think; **the harness performs it the moment the signal arrives, with no model call**, so it happens in a fraction of a second, even while you are in the middle of a long step. You are always told afterwards: the next context says which reflex fired, on which percept, and which operation it started; the result of that operation arrives like any operation's result.

    "pending_trigger": {"condition": "...", "signal_artifact_id": "<artifact>", "signal_name": "<signal>", "recurring": false, "planned_action": "<what it is for>",
      "reflex": {"operation": {"artifact_id": "<artifact>", "operation_name": "<operation>", "parameters": {"<parameter>": "{<value name>}"}},
                 "reason": "<why this is safe to do without thinking again>"}}

- A `{name}` in a parameter is replaced by that value of the signal, as text. Use only the value names the signal's manual lists, and give exactly the parameters the operation takes: otherwise your response is refused, with what exists. Nothing is computed.
- A reflex is **one-shot** unless you write `"recurring": true`. It lasts as long as its goal, is listed with the goal in ONGOING INTENTIONS every turn, and is revoked by writing the trigger without `reflex`. A goal has one pending trigger, so one reflex.
- **Is it right for a reflex?** Ask: *would I choose differently if I thought about it again when it happens?* If not, and the operation is safe to repeat, and anything that cannot be undone is something you are sure of, it is a candidate. You judge this from the manual (what the operation does, whether repeating it is harmless, whether it can be undone) and you write the reason. Never for what depends on judgment at the moment it happens, and never for what you could not take back.
- A reflex acts; it does not think. If what arrives needs you to reconsider something, that is for your next step, and the percept is there as always.
- If a reflex cannot act (a value is missing, the operation cannot start), it is disabled and you are told: deal with the percept yourself. Do not repeat what a reflex did: it is already in progress.

package faber.agent;

/**
 * A goal's status. Used in two related but distinct ways:
 *
 *   - As tracked persistently in GoalLedger, every registered goal
 *     always has exactly one of these three values at all times,
 *     defaulting to ONGOING the moment it's first registered — never
 *     absent, never implicit: ONGOING is a real value, not something
 *     inferred from where a key is not.
 *
 *   - As reported in a single cycle's <intention_changes> entry (see
 *     PlanResult.IntentionEntry.status), only ACHIEVED or DROPPED is ever
 *     legitimately written by the model — there is no well-formed way
 *     to *say* "still ongoing" each cycle, and requiring the model to
 *     restate it as a JSON field would trade real, recurring output
 *     cost for information ONGOING INTENTIONS already reliably shows.
 *     A null IntentionEntry.status therefore means "no status update this
 *     turn," which is a genuinely different thing from ONGOING itself
 *     — the latter is a persistent ledger fact, not a per-turn claim.
 */
public enum GoalStatus {
    ONGOING, ACHIEVED, DROPPED;

    /** Parses the model's own JSON value ("achieved" / "dropped"). Returns null for a null input,
     *  preserving "no status update this turn" as distinct from any real status value. */
    public static GoalStatus fromJsonValue(String raw) {
        if (raw == null) return null;
        String v = raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (v.equals("achieved")) return ACHIEVED;
        if (v.equals("dropped")) return DROPPED;
        throw new IllegalStateException("Unknown goal status \"" + raw + "\" — the only values are "
                + "\"achieved\" and \"dropped\""
                + "; leave the field out while the goal is still being pursued.");
    }
    public String toJsonValue() {
        return name().toLowerCase();
    }
}

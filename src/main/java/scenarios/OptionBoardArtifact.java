package scenarios;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;
import faber.environment.Workspace;

/**
 * A board of candidate options (rooms), whose attributes are revealed one at a time: the world of the deliberation scenarios. inspect(option_id) is a natural PROBE: a step of deliberation that is also an action in
 * the world, whose result returns at once and starts the next cycle. choose(option_id) is the final, one-time choice. An option can be withdrawn while the agent is deliberating (the signal option_withdrawn and the
 * property available_options change; an agent that is not observing the board learns it when an inspect or the choose fails). Everything that happens is written to the log as [WORLD] lines, with the world's own clock.
 * The manual states every value (this world is the control for documentation quality: nothing is left for the agent to guess about the board).
 */
public final class OptionBoardArtifact extends Artifact {

    public static final String type = "OptionBoard";

    private final OptionBoardModel model;
    private final boolean probes;                         // false in the pure-thinking scenarios: the attributes are in the request and there is no inspect
    private volatile long deadlineAtMillis = 0;          // 0: no deadline
    private volatile long choseAtMillis = 0; private volatile int sentAtChoice = -1; private volatile java.util.function.IntSupplier sentCounter = null;
    private volatile JSONArray availableNow;

    public OptionBoardArtifact(String id, Workspace workspace, OptionBoardModel model) { this(id, workspace, model, true); }

    public OptionBoardArtifact(String id, Workspace workspace, OptionBoardModel model, boolean probes) {
        super(id, type, workspace);
        this.model = model; this.probes = probes;
        availableNow = new JSONArray(model.availableIds());
        notifyObsPropertyChanged("available_options", null, availableNow);       // the initial value (no observer yet, so no percept)
        WorldLog.event("board_created options=" + model.allIds() + " best=" + model.bestAvailableId() + " bestUtility=" + OptionBoardModel.fmt(model.utility(model.bestAvailableId())));
    }

    public OptionBoardModel model() { return model; }
    public void setDeadlineAt(long epochMillis) { deadlineAtMillis = epochMillis; }
    /** The number of messages the agent has sent to the user, read when the choose operation starts (so that "reported after choosing" is not a race with the driver's polling). */
    public void setSentCounter(java.util.function.IntSupplier counter) { sentCounter = counter; }
    public long choseAtMillis() { return choseAtMillis; }
    public int sentAtChoice() { return sentAtChoice; }

    private final java.util.concurrent.atomic.AtomicInteger inFlight = new java.util.concurrent.atomic.AtomicInteger(0);

    /** Whether an operation is being executed right now (for a scenario's driver: an agent whose operation has not finished is not silent). */
    public boolean isBusy() { return inFlight.get() > 0; }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        inFlight.incrementAndGet();
        try { return doOperationNow(operationName, params); } finally { inFlight.decrementAndGet(); }
    }

    private List<Object> doOperationNow(String operationName, JSONObject params) throws Exception {
        var counter = sentCounter; final int sentAtStart = counter == null ? -1 : counter.getAsInt();       // read when the operation STARTS, before the simulated work: a fast agent may report within it
        Thread.sleep(300);                                   // a little real work
        switch (operationName) {
            case "inspect": {
                if (!probes) throw new IllegalArgumentException("this board has no inspect operation: the rooms' attributes are in the request");
                String id = params.getString("option_id");
                OptionBoardModel.Option o; int dupBefore = model.duplicateInspections();
                try { o = model.inspect(id); }
                catch (RuntimeException e) { WorldLog.event("inspect_failed option=" + id + " reason=\"" + e.getMessage() + "\""); throw e; }
                WorldLog.event("inspect option=" + o.id() + " total=" + model.totalInspections() + " distinct=" + model.distinctInspected() + " duplicates=" + model.duplicateInspections()
                        + " duplicate=" + (model.duplicateInspections() > dupBefore));
                return List.of(o.id(), o.price(), o.distance(), o.noise(), o.rating());
            }
            case "choose": {
                String id = params.getString("option_id");
                OptionBoardModel.Choice c;
                try { c = model.choose(id); }
                catch (RuntimeException e) { WorldLog.event("choose_failed option=" + id + " reason=\"" + e.getMessage() + "\""); throw e; }
                long d = deadlineAtMillis; choseAtMillis = System.currentTimeMillis(); sentAtChoice = sentAtStart;
                WorldLog.event("choose option=" + c.id() + " utility=" + OptionBoardModel.fmt(c.utility()) + " best=" + OptionBoardModel.fmt(c.bestUtility()) + " regret=" + OptionBoardModel.fmt(c.regret())
                        + " inspections=" + model.totalInspections() + " distinct=" + model.distinctInspected() + " duplicates=" + model.duplicateInspections()
                        + " feasible=" + model.isFeasible(c.id()) + (d > 0 ? " deadline_met=" + (System.currentTimeMillis() <= d) : ""));
                return List.of(c.id(), "chosen");
            }
            default:
                throw new IllegalArgumentException("unknown operation: " + operationName);
        }
    }

    /** The world withdraws an option (a driver's call): the property and the signal change, and the log says whether the agent had already inspected it. */
    public boolean withdraw(String optionId) {
        boolean inspectedBefore = model.hasInspected(optionId);
        if (!model.withdraw(optionId)) return false;
        JSONArray old = availableNow; availableNow = new JSONArray(model.availableIds());
        notifyObsPropertyChanged("available_options", old, availableNow);
        emitSignal("option_withdrawn", List.of(optionId.toUpperCase()));
        WorldLog.event("option_withdrawn option=" + optionId.toUpperCase() + " inspected_before=" + inspectedBefore + " inspections_so_far=" + model.totalInspections() + " bestNow=" + model.bestAvailableId() + " observed=" + isCurrentlyObserved());
        return true;
    }

    public static Manual manual() { return manual(true); }

    /** @param probes whether the board has inspect (false: the rooms' attributes are in the user's request, and the board is only where the final choice is made). */
    public static Manual manual(boolean probes) {
        List<Operation> ops = new java.util.ArrayList<>();
        if (probes) ops.add(new Operation("inspect(option_id)",
                "look at one option: returns its attributes. Each call looks at one option; the values of an option do not change, so inspecting it again only repeats what you saw. Fails if the option is unknown or no longer available",
                List.of(new Param("option_id", "the option inspected"), new Param("price_per_hour_eur", "price per hour in euros: lower is better"),
                        new Param("distance_km", "distance from the office in kilometres: lower is better"), new Param("noise_level", "from 1 (quiet) to 10 (loud): lower is better"),
                        new Param("rating", "from 1 to 10: higher is better"))));
        ops.add(new Operation("choose(option_id)", "make the final choice. It can be made once. Fails if the option is no longer available", List.of(new Param("confirmed_option", "the option chosen"))));
        return new Manual(
                OptionBoardArtifact.type,
                probes ? "a board of candidate options (rooms) to choose from: inspect one option at a time to see its attributes, then make one final choice"
                       : "a board on which the final choice among candidate options (rooms) is made; the options' attributes are given in the user's request",
                null, null,
                List.of(new Param("available_options", "the ids of the options that can still be inspected and chosen; it changes if an option is withdrawn")),
                List.of(new Manual.Signal("option_withdrawn", "an option can no longer be inspected or chosen (it was withdrawn)",
                        List.of(new Param("option_id", "the id of the withdrawn option")))),
                ops,
                null);
    }
}

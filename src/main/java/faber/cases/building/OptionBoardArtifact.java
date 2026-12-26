package faber.cases.building;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Manual.Operation;
import faber.environment.Manual.Param;
import faber.environment.Workspace;
import faber.run.WorldLog;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** A board of candidate rooms: an agent inspects one room at a time and makes one final choice. Every operation takes a little real time, and the world log records each. */
public final class OptionBoardArtifact extends Artifact {
    public static final String type = "OptionBoard";

    private final OptionBoardModel model;
    private volatile long choseAtMillis = 0; private volatile int sentAtChoice = -1; private volatile java.util.function.IntSupplier sentCounter = null;
    private final java.util.concurrent.atomic.AtomicInteger inFlight = new java.util.concurrent.atomic.AtomicInteger(0);

    public OptionBoardArtifact(String id, Workspace workspace, OptionBoardModel model) {
        super(id, type, workspace);
        this.model = model;
        notifyObsPropertyChanged("available_options", null, new JSONArray(model.allIds()));       // the initial value (no observer yet, so no percept)
        WorldLog.event("board_created options=" + model.allIds() + " best=" + model.bestId() + " bestUtility=" + OptionBoardModel.fmt(model.utility(model.bestId())));
    }

    public OptionBoardModel model() { return model; }
    /** How many messages the agent has sent to the user: read when the choice is made, to tell whether it reported afterwards. */
    public void setSentCounter(java.util.function.IntSupplier counter) { sentCounter = counter; }
    public long choseAtMillis() { return choseAtMillis; }
    public int sentAtChoice() { return sentAtChoice; }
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
                choseAtMillis = System.currentTimeMillis(); sentAtChoice = sentAtStart;
                WorldLog.event("choose option=" + c.id() + " utility=" + OptionBoardModel.fmt(c.utility()) + " best=" + OptionBoardModel.fmt(c.bestUtility()) + " regret=" + OptionBoardModel.fmt(c.regret())
                        + " inspections=" + model.totalInspections() + " distinct=" + model.distinctInspected() + " duplicates=" + model.duplicateInspections());
                return List.of(c.id(), "chosen");
            }
            default:
                throw new IllegalArgumentException("unknown operation: " + operationName);
        }
    }

    public static Manual manual() {
        List<Operation> ops = new java.util.ArrayList<>();
        ops.add(new Operation("inspect(option_id)",
                "look at one option: returns its attributes. Each call looks at one option; the values of an option do not change, so inspecting it again only repeats what you saw. Fails if the option is unknown or no longer available",
                List.of(new Param("option_id", "the option inspected"), new Param("price_per_hour_eur", "price per hour in euros: lower is better"),
                        new Param("distance_km", "distance from the office in kilometres: lower is better"), new Param("noise_level", "from 1 (quiet) to 10 (loud): lower is better"),
                        new Param("rating", "from 1 to 10: higher is better"))));
        ops.add(new Operation("choose(option_id)", "make the final choice. It can be made once. Fails if the option is no longer available", List.of(new Param("confirmed_option", "the option chosen"))));
        return new Manual(
                OptionBoardArtifact.type,
                "a board of candidate options (rooms) to choose from: inspect one option at a time to see its attributes, then make one final choice",
                null, null,
                List.of(new Param("available_options", "the ids of the options that can still be inspected and chosen; it changes if an option is withdrawn")),
                List.of(new Manual.Signal("option_withdrawn", "an option can no longer be inspected or chosen (it was withdrawn)",
                        List.of(new Param("option_id", "the id of the withdrawn option")))),
                ops,
                null);
    }
}

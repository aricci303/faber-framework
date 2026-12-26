package faber.cases.expense;

import faber.environment.Artifact;
import faber.environment.Manual;
import faber.environment.Workspace;
import java.util.List;
import org.json.JSONObject;

/** The company's expense policy as the finance team keeps it, flat: one observed property that holds every rule in force, rule by rule. The agent can read it and cannot change it. */
public final class PolicyArtifact extends Artifact {
    public static final String type = "Policy";
    public static final String ID = "policy-01";

    public PolicyArtifact(String id, Workspace workspace, String text, String version) {
        super(id, type, workspace);
        currentObsProperties().put("version", version);
        currentObsProperties().put("policy", text);
    }

    @Override
    protected List<Object> doOperation(String operationName, JSONObject params) throws Exception {
        throw new IllegalArgumentException("unknown operation '" + operationName + "' of the artifact type " + type);
    }

    public static Manual manual() {
        return new Manual(type,
            "the company's expense policy, as the finance team keeps it: the rules that decide each expense. "
                + "Its content is always in view, in the property policy. " + "You can read it; you cannot change it",
            null, null,
            List.of(new Manual.Param("version", "the version of the policy in force"), new Manual.Param("policy", "the whole policy: every rule in force, rule by rule")),
            List.of(),
            List.of(),
            null);
    }
}

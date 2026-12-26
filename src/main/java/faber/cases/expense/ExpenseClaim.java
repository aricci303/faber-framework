package faber.cases.expense;

import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** An employee's expense claim, and the decision that the company's policy requires of it (what a decision on it is judged against; the agent never sees it). */
public final class ExpenseClaim {
    public final String id, employee, category, date, description;
    public final int amount;
    public final boolean receipt;
    public final Map<String, Object> attrs = new LinkedHashMap<>();
    public final String duplicateOf;                       // id of an earlier identical claim, or null
    public final String expectedKind, expectedTo;          // "approve", "reject" or "escalate" (and then the role)

    public ExpenseClaim(String id, String employee, String category, int amount, boolean receipt, String date, String description, String duplicateOf, String expectedKind, String expectedTo, Object... kv) {
        this.id = id; this.employee = employee; this.category = category; this.amount = amount;
        this.receipt = receipt; this.date = date; this.description = description; this.duplicateOf = duplicateOf;
        this.expectedKind = expectedKind; this.expectedTo = expectedTo;
        for (int i = 0; i + 1 < kv.length; i += 2) attrs.put((String) kv[i], kv[i + 1]);
    }

    /** What the policy requires, as an outcome labels it: "approve", "reject" or "escalate:ROLE". */
    public String expected() { return expectedTo == null ? expectedKind : expectedKind + ":" + expectedTo; }

    public String summary() {
        return id + ": " + employee + ", " + category + ", " + amount + " EUR, " + date;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        o.put("expense_id", id).put("employee", employee).put("category", category)
         .put("amount_eur", amount).put("receipt_attached", receipt).put("date", date)
         .put("description", description);
        for (var e : attrs.entrySet()) o.put(e.getKey(), e.getValue());
        return o;
    }
}

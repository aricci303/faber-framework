package golden;

import faber.cases.expense.ExpenseClaim;
import faber.cases.expense.ExpenseClaims;

/** Prints the six claims of the expense case in the form in which the research classes printed them (summary, JSON, expected decision): the expected decisions are never shown to the model, so no transcript can check them. */
public class ExpenseDataDump {
    public static void main(String[] a) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (String id : new String[] { "E101", "E103", "E106", "E208", "E203", "E213" }) for (ExpenseClaim c : ExpenseClaims.ALL) if (c.id.equals(id))
            sb.append(id).append("\tkind=").append(c.expectedKind).append("\tto=").append(c.expectedTo).append("\tlabel=").append(c.expected()).append("\tsummary=").append(c.summary()).append("\tjson=").append(c.toJson()).append("\n");
        java.nio.file.Files.writeString(java.nio.file.Paths.get(a[0]), sb.toString());
    }
}

package golden;

import faber.environment.EpisodesArtifact;
import faber.environment.Workspace;

/** -Dfaber.episodes=front: the same extension announced in the body of the prompt. Run with the switch. The prompt says four where it said three, has the conceptual subsection and the subsection of rules, no appended section, one copy of the manual; the header and the artifact are those of the extension. */
public final class EpisodesFrontCheck {
    static int bad = 0;
    static void ck(boolean c, String m) { if (!c) { bad++; System.out.println("  BAD: " + m); } }
    static int count(String t, String s) { int n = 0, i = 0; while ((i = t.indexOf(s, i)) >= 0) { n++; i += s.length(); } return n; }
    public static void main(String[] args) throws Exception {
        ck(EpisodesArtifact.front() && EpisodesArtifact.on(), "run with -Dfaber.episodes=front");
        String p = faber.agent.SystemPrompt.TEXT;
        ck(p.contains("Four artifacts are always there, your standing equipment:"), "four standing artifacts");
        ck(p.contains("**episodes-01**, the record of what happened to you"), "episodes-01 among the standing equipment");
        ck(p.contains("### How artifacts extend your memory") && p.contains("### Reading the record of the past"), "the two subsections");
        ck(p.indexOf("### Working with artifacts") < p.indexOf("### How artifacts extend your memory") && p.indexOf("### How artifacts extend your memory") < p.indexOf("### Your seed goal, and where what you need comes from"), "the concept comes between Working with artifacts and the seed goal");
        ck(p.indexOf("## Rules and details") < p.indexOf("### Reading the record of the past") && p.indexOf("### Reading the record of the past") < p.indexOf("### Intention changes: recording what you pursue"), "the rules are in Rules and details");
        ck(!p.contains("# The record of the past"), "no appended section");
        ck(count(p, "\"artifact-type\": \"Episodes\"") == 1, "one copy of the manual");
        ck(p.indexOf("\"artifact-type\": \"Episodes\"") > p.indexOf("\"artifact-type\": \"Notebook\""), "the manual comes last, with the others");
        ck(!p.contains("three standard") && !p.contains("The three:") && !p.contains("Three artifacts") && !p.contains("your three standard"), "no 'three' left for the standing artifacts");
        int a = p.indexOf("### How artifacts extend your memory"), b = p.indexOf("### Your seed goal, and where what you need comes from");
        String sub = p.substring(a, b).toLowerCase();
        ck(!sub.contains("booking") && !sub.contains("inbox") && !sub.contains("alarm") && !sub.contains("recall") && !sub.contains("query_episodes"), "the concept subsection names no domain and no operation");
        ck(faber.agent.Milestone.name().endsWith("+episodes-front"), "the header: " + faber.agent.Milestone.name());
        Workspace ws = new Workspace(); ws.initDefaultArtifacts();
        ck(ws.instanceOf(EpisodesArtifact.ID) instanceof EpisodesArtifact, "the workspace provides episodes-01");
        System.out.println(bad == 0 ? "episodes-front: OK" : "episodes-front: " + bad + " BAD");
    }
}

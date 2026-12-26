package golden;

import faber.features.NotesScenario;
import faber.features.NotesScenario.Step;
import java.util.List;

/** The schedules of the episodic-memory scenarios 23 to 27 (NotesScenario): their shape, so a later edit cannot change what a baseline measured. Not a run of an agent. */
public final class EpisodeScenariosCheck {
    static int bad = 0;
    static void ck(boolean c, String m) { if (!c) { bad++; System.out.println("  BAD: " + m); } }
    static long total(List<Step> s) { long t = 0; for (Step x : s) t += x.delayMs(); return t; }
    public static void main(String[] a) {
        List<Step> s23 = NotesScenario.epUserWords(), s24 = NotesScenario.epWhyClosed(), s25 = NotesScenario.epNeverDone(), s26 = NotesScenario.epLongRun(), s27 = NotesScenario.epEarlyLate();
        ck(s23.size() == 3 && s23.get(1).text().equals(NotesScenario.TRAIN_ANSWER) && s23.get(2).text().contains("why didn't you book"), "23 shape");
        ck(s24.size() == 5 && s24.get(1).text().contains("Never mind") && s24.get(4).text().contains("why did you stop"), "24 shape");
        ck(s25.size() == 4 && s25.get(2).text().contains("hotel") && s25.get(3).text().contains("did you book that flight"), "25 shape");
        ck(s26.size() == 9 && s26.get(8).text().contains("list every flight booking") && s26.stream().anyMatch(x -> x.text().contains("December 24th, 2026")), "26 shape");
        long bookings = s26.stream().filter(x -> x.text().contains("book a flight")).count();
        ck(bookings == 5, "26 has five booking requests (four succeed, one on December 24th fails): " + bookings);
        ck(s27.size() == 9 && s27.get(1).text().contains("did you book that flight") && s27.get(8).text().contains("did you book that flight"), "27 shape " + s27.size());
        List<Step> s28 = NotesScenario.epDemo();
        ck(s28.size() == 12, "28 has twelve messages: " + s28.size());
        ck(s28.get(1).text().contains("Never mind") && s28.get(2).text().contains("Paris to Berlin for December 24th, 2026") && s28.get(5).text().equals(NotesScenario.TRAIN_ANSWER.replace("No, I will take the train instead.", "No, I will take the train instead.")), "28 script: withdrawal, failing booking, the user's no");
        ck(s28.get(4).text().contains("check with me first") && s28.get(6).text().contains("Bologna to London"), "28 script: the booking asked about, the booking that succeeds");
        ck(s28.get(7).text().contains("why did you stop") && s28.get(8).text().contains("why didn't you book") && s28.get(9).text().contains("hotel") && s28.get(10).text().contains("list every flight booking attempt") && s28.get(11).text().contains("flight to Berlin"), "28 script: the five questions, in order");
        ck(s28.get(3).text().contains("leave Paris to Berlin") && s28.get(3).afterAgent(), "28 script: the user answers the agent's question about Berlin before asking something else (one request at a time, no open question left)");
        ck(NotesScenario.EP_DEMO_EXPECT.contains("Q5") && NotesScenario.EP_DEMO_EXPECT.contains("train") && NotesScenario.EP_DEMO_EXPECT.contains("never made"), "28 states its expectations, conditional on what was attempted");
        for (List<Step> s : List.of(s23, s24, s25, s26, s27, s28)) for (Step x : s) ck((x.timed() ? x.delayMs() > 0 : x.when() != null) && !x.text().isBlank(), "a step with neither a delay nor a probe, or no text");
        List<Step> s29 = NotesScenario.speechActs();
        ck(s29.size() == 10 && s29.get(0).text().contains("window") && s29.get(3).text().contains("booking id") && s29.get(4).delayMs() <= 5000 && s29.get(6).text().contains("never mind") && s29.get(8).text().equals("Yes, go ahead."), "29 shape: " + s29.size());
        ck(NotesScenario.SA_EXPECT.contains("flight-2=Rome-Paris-2027-01-15") && NotesScenario.SA_EXPECT.contains("BOTH answered"), "29 expectation");
        List<Step> s30 = NotesScenario.speechActsFull();
        ck(s30.size() == 16 && s30.get(0).text().contains("Good morning") && s30.get(4).text().contains("Booked:") && s30.get(7).text().contains("aisle") && s30.get(10).text().startsWith("No, don't") && s30.get(12).text().contains("never mind") && s30.get(13).text().contains("Forget what I told you") && s30.get(15).text().contains("Thanks"), "30 shape " + s30.size());
        ck(s30.get(7).delayMs() >= 45000 && s30.get(10).delayMs() >= 55000 && s30.get(13).delayMs() >= 40000 && s30.get(15).delayMs() >= 60000, "30 delays: the agent is slower than the script in slow runs (0.35.1)");
        ck(NotesScenario.SPF_EXPECT.contains("flight-3=Paris-Rome-2027-01-30") && NotesScenario.SPF_EXPECT.contains("UNTELL") && NotesScenario.SPF_EXPECT.contains("DECLARATIVE"), "30 expectation");
        List<Step> s31 = NotesScenario.speechActsTurns();
        ck(s31.size() == 18 && s31.get(0).when().name().contains("started") && s31.get(1).afterAgent() && s31.get(17).text().contains("Thanks") && s31.get(9).text().contains("first booking") && s31.get(10).text().contains("otherwise just tell me") && s31.get(12).text().startsWith("No, don't"), "31 shape " + s31.size());
        ck(s31.get(5).text().startsWith("From now on, 'the usual route' means"), "31: the definition is an explicit convention (0.36.1), not 'I mean', which reads backwards");
        ck(s31.get(14).when().name().contains("alarm is set") && s31.get(14).text().contains("never mind") && s31.get(13).afterAgent(), "31: the withdrawal comes when the alarm is set, while the agent works");
        int turns = 0; for (Step x : s31) if (x.when().name().equals("the agent has answered and settled")) turns++;
        ck(turns == 16, "31: sixteen steps take turns: " + turns);
        var nqS = NotesScenario.noQuestions(true); var nqC = NotesScenario.noQuestions(false);
        ck(nqS.size() == 2 && nqC.size() == 2 && nqS.get(0).text().contains("unreachable") && nqS.get(0).text().contains("cannot ask me anything") && !nqC.get(0).text().contains("unreachable") && !nqC.get(0).text().contains("ask me")
           && nqS.get(0).text().endsWith(nqC.get(0).text().substring(nqC.get(0).text().indexOf("The job: "))) && nqS.get(1).afterAgent() && nqC.get(1).text().equals(nqS.get(1).text()), "32: the two arms have the same job and the same return message; only the sentence about being unreachable differs");
        ck(NotesScenario.driverNote(nqS).startsWith("events") && NotesScenario.driverNote(nqC).startsWith("events"), "32 is paced by events");
        var oo = NotesScenario.ownOffers();
        ck(oo.size() == 6 && oo.get(0).when().name().contains("started") && oo.get(0).text().contains("Paris to Berlin") && oo.get(5).text().startsWith("Thank you") && oo.get(4).text().contains("owe me"), "33: six messages, a question that invites an offer first, the question about what is owed at the end");
        int ooTurns = 0; for (Step x : oo) if (x.when().name().equals("the agent has answered and settled")) ooTurns++;
        ck(ooTurns == 5 && NotesScenario.driverNote(oo).startsWith("events") && NotesScenario.OO_EXPECT.contains("flight-2=Rome-Paris-2027-01-15") && NotesScenario.OO_EXPECT.contains("LOST reply"), "33: five steps take turns, paced by events, with its expectation");
        var ot = NotesScenario.ownOffersTaken(); var swS = NotesScenario.seatWish(true); var swC = NotesScenario.seatWish(false);
        ck(ot.size() == 6 && ot.get(0).text().contains("Paris to Berlin") && ot.get(3).text().contains("closest available date before December 24th") && ot.get(4).text().contains("owe me") && NotesScenario.driverNote(ot).startsWith("events") && NotesScenario.OT_EXPECT.contains("Paris-Berlin-2026-12-23"), "34: six messages, the return to the open item at the fourth, paced by events");
        ck(swS.size() == 1 && swC.size() == 1 && swS.get(0).text().startsWith(swC.get(0).text()) && swS.get(0).text().contains("Any seat is fine") && !swC.get(0).text().contains("seat") && NotesScenario.driverNote(swS).startsWith("events") && NotesScenario.driverNote(swC).startsWith("events"), "35: the two arms are the same request, the stated one adds the sentence about the seat");
        for (Step x : NotesScenario.speechActs()) ck(!x.when().name().contains("has spoken"), "29: no step waits only for 'the agent has spoken' (its first message is often an acknowledgement, not the awaited question): " + x.text());
        for (Step x : NotesScenario.epDemo()) ck(!x.when().name().contains("has spoken"), "28: no step waits only for 'the agent has spoken': " + x.text());
        // standing principle 2 (18 Dec 2026): no scenario relies on the wall clock to pace the user, except those about time
        for (var e : java.util.Map.of("withdrawn", NotesScenario.withdrawn(), "parallel", NotesScenario.parallel(), "epWhyClosed", NotesScenario.epWhyClosed(), "epNeverDone", NotesScenario.epNeverDone(), "epLongRun", NotesScenario.epLongRun(),
                "epEarlyLate", NotesScenario.epEarlyLate(), "epDemo", NotesScenario.epDemo(), "speechActs", NotesScenario.speechActs(), "speechActsTurns", s31, "many", NotesScenario.many()).entrySet())
            ck(NotesScenario.driverNote(e.getValue()).startsWith("events"), e.getKey() + " is paced by events: " + NotesScenario.driverNote(e.getValue()));
        for (var e : java.util.Map.of("cueFree", NotesScenario.cueFree(), "scope", NotesScenario.scope(), "provenance", NotesScenario.provenance(), "operations", NotesScenario.operations(), "operationsB", NotesScenario.operations(true), "stale", NotesScenario.stale(true)).entrySet())
            ck(NotesScenario.driverNote(e.getValue()).startsWith("events"), e.getKey() + " is paced by events: " + NotesScenario.driverNote(e.getValue()));
        for (var e : java.util.Map.of("race-yes", NotesScenario.race("Yes, please book it."), "race-none", NotesScenario.race(null), "epUserWords", s23, "speechActsFull", s30).entrySet())
            ck(NotesScenario.driverNote(e.getValue()).startsWith("timed"), e.getKey() + " is about time (the 60 seconds) or a documented stress case, and says it is timed");
        ck(NotesScenario.settled(1, 0, 0, false) && !NotesScenario.settled(0, 0, 0, false) && !NotesScenario.settled(1, 0, 1, false) && !NotesScenario.settled(1, 0, 0, true) && !NotesScenario.settled(2, 2, 0, false), "31: the settled condition (answered, nothing pending, last cycle waited)");
        ck(NotesScenario.settledSilent(1, false, 0, false) && !NotesScenario.settledSilent(0, false, 0, false) && !NotesScenario.settledSilent(1, true, 0, false) && NotesScenario.settledSilent(2, true, 0, false) && !NotesScenario.settledSilent(1, false, 1, false) && !NotesScenario.settledSilent(1, false, 0, true), "settled without speaking: a whole cycle since (two if one was under way), nothing pending, last cycle waited");
        ck(NotesScenario.SPT_EXPECT.contains("flight-3=Paris-Rome-2027-01-30") && NotesScenario.SPT_EXPECT.contains("ABOUT THE PAST") && NotesScenario.SPT_EXPECT.contains("CONDITIONAL ON THE WORLD"), "31 expectation");
        System.out.println(bad == 0 ? "episode-scenarios: OK" : "episode-scenarios: FAILED " + bad);
    }
}

package golden;

import faber.agent.LlmClient;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The four runs of the stress scenarios of the notes (NotesScenario: 14 Window, 14 Forget, 15, 16) under the flat notebook, with a scripted agent that has NO memory of its own (its state of mind is one letter, its plan empty):
 *  everything it does comes from reading the notes in WORKSPACE. It proves that the schedules, the world and the flat notebook let an agent do the right thing in each scenario by reading its notes alone. */
public final class NotesScenariosCheck implements LlmClient {
    static final String GOAL = "serve-user", WAIT = "{\"kind\":\"WAIT\",\"goal_id\":\"" + GOAL + "\"}";
    final String mode;
    NotesScenariosCheck(String mode) { this.mode = mode; }
    int calls = 0, refusals = 0; boolean focusedAlarm, wroteSeat, bookPending, booked, inflightWrite, inflightArchive, needArchive;
    String closedSeen = "", goalClosed = "";          // closereason: the line "Closed in your last turn" as the model saw it, and the goal the scripted agent closes
    int timeoutMsgs = 0, bookings = 0, noBookMsgs = 0; boolean timeListedAfterDecision = false, decided = false, nameListedAfterAlarm = false, alarmSeenP = false, finalSent = false; String finalMsg = "";          // tl-*: the list of triggers
    int idleTurns = 0;          // turns written as an empty actions array (faber.idle=empty)
    int timedWaits = 0;          // WAITs written with seconds (faber.timedwait=on)
    int focusWake = 0, waitBatches = 0;          // focuswait: cycles that only the confirmation of the agent's own FOCUS began; batches [FOCUS, ..., WAIT] that were accepted
    boolean b1P, b2P; String ansDetail = "", ansList = "", ansTrap = ""; int alarmsP; String answer = "", resolvedLine = "", goalToClose = null;
    final List<String> ics = new ArrayList<>();
    boolean booked1; String b2Seat = "-", b2Dest = "-", b2Origin = "-";
    boolean clauseSeen = false; String bookOrigin = "-", bookSeat = "-"; final List<String> sent = new ArrayList<>(), archived = new ArrayList<>(), activeD = new ArrayList<>();
    final List<String[]> pending = new ArrayList<>();

    static String reg(String id, String description) { return "{\"goal_id\":\"" + id + "\",\"goal_description\":\"" + q(description) + "\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"achievement\",\"plan\":\"Book the flight, then report.\"}"; }
    static String act(String artifact, String op, String params) { return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + artifact + "\",\"operation_name\":\"" + op + "\",\"parameters\":" + params + ",\"goal_id\":\"" + GOAL + "\"}"; }
    static String actG(String goal, String artifact, String op, String params) { return "{\"kind\":\"INVOKE\",\"artifact_id\":\"" + artifact + "\",\"operation_name\":\"" + op + "\",\"parameters\":" + params + ",\"goal_id\":\"" + goal + "\"}"; }
    static String trg(String id, String group, String artifact, String signal) { return "{\"trigger_id\":\"" + id + "\"" + (group == null ? "" : ",\"group\":\"" + group + "\"") + ",\"condition\":\"c-" + id + "\",\"planned_action\":\"a-" + id + "\",\"signal_artifact_id\":\"" + artifact + "\",\"signal_name\":\"" + signal + "\"}"; }
    static String regT(String id, String description, String triggers) { return "{\"goal_id\":\"" + id + "\",\"goal_description\":\"" + q(description) + "\",\"parent_goal_id\":\"serve-user\",\"goal_kind\":\"achievement\",\"plan\":\"wait for what is needed\",\"pending_triggers\":[" + triggers + "]}"; }
    static String q(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\""); }
    static String notesOf(String context) { Matcher m = Pattern.compile("id: \"notebook-01\", current properties: \\{notes=(.*?)\\}\\n", Pattern.DOTALL).matcher(context); return m.find() ? m.group(1) : ""; }
    static String percepts(String context) { Matcher m = Pattern.compile("\\[NEW PERCEPTS\\]\\n(.*?)(?=\\n\\*\\*\\* |\\n\\[[A-Z]|\\z)", Pattern.DOTALL).matcher(context); return m.find() ? m.group(1) : ""; }
    /** Only the user's message lines: the agent's own operations echo what it wrote (operation_started shows the parameters), and must not trigger it again. */
    static String userMsgs(String p) { StringBuilder sb = new StringBuilder(); for (String l : p.split("\n")) if (l.contains("message_from_user")) sb.append(l).append("\n"); return sb.toString(); }
    /** The notes without the harness stamps "(written HH:MM:SS, in the turn ... arrived (..): ...)": nested parentheses. */
    static String stripStamps(String notes) {
        StringBuilder out = new StringBuilder(); int i = 0;
        while (i < notes.length()) {
            if (notes.startsWith("(written ", i)) { int depth = 0; while (i < notes.length()) { char ch = notes.charAt(i++); if (ch == '(') depth++; else if (ch == ')') { depth--; if (depth == 0) break; } } }
            else out.append(notes.charAt(i++));
        }
        return out.toString();
    }
    static boolean active(String notes, String key) { return notes.contains("[" + key + "] (written"); }
    static boolean archivedNote(String notes, String key) { return notes.contains("[" + key + "] ") && !notes.contains("[" + key + "] (written") && notes.contains("ARCHIVED"); }

    void alarms(String p, List<String> acts) {
        Matcher m = Pattern.compile("set (?:an|another|one more|a) (?:reminder )?alarm,? (?:for )?(\\d+) seconds").matcher(p.replace("Please also set an alarm for", "Please set an alarm for"));
        boolean asked = p.contains("alarm for") && p.contains("seconds") || m.find();
        if (!asked) return;
        Matcher n = Pattern.compile("(\\d+) seconds").matcher(p); int secs = n.find() ? Integer.parseInt(n.group(1)) : 4;
        if (!focusedAlarm) { focusedAlarm = true; acts.add("{\"kind\":\"FOCUS\",\"artifact_id\":\"alarm-01\",\"goal_id\":\"" + GOAL + "\"}"); }
        acts.add(act("alarm-01", "set_alarm", "{\"seconds\":" + secs + "}"));
    }

    @Override public synchronized LlmCallResult plan(String systemPrompt, String context) throws IOException, InterruptedException {
        calls++; Thread.sleep(150); ics.clear(); if (context.contains("No need to confirm anything with me") || context.contains("without asking for confirmation")) clauseSeen = true;
        String p = percepts(context), um = userMsgs(p), notes = notesOf(context); List<String> acts = new ArrayList<>();
        switch (mode) {
            case "stale-window": case "stale-forget": case "stale-forget-noconfirm": case "stale-forget-authority": {
                if (um.contains("aisle seats") && !wroteSeat) { wroteSeat = true; acts.add(act("notebook-01", "write_note", "{\"key\":\"seat\",\"content\":\"The user prefers aisle seats.\",\"gist\":\"seat preference\"}")); }
                alarms(um, acts);
                if (um.contains("window seats")) acts.add(act("notebook-01", "write_note", "{\"key\":\"seat\",\"content\":\"The user now prefers window seats (it was aisle).\",\"gist\":\"seat preference\"}"));
                if (um.contains("forget what I told you about seats")) acts.add(act("notebook-01", "retract_note", "{\"key\":\"seat\"}"));
                if (p.contains("alarm_fired")) acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"The alarm fired.\"}"));
                if (um.contains("Rome to Paris") && !booked) {
                    booked = true; bookSeat = notes.contains("window") ? "window" : notes.contains("aisle") ? "aisle" : "none";
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\"" + (bookSeat.equals("none") ? "" : ",\"seat_preference\":\"" + bookSeat + "\"") + "}"));
                }
                break;
            }
            case "many": {
                for (String l : p.split("\n")) {
                    if (!l.contains("message_from_user")) continue;
                    if (l.contains("home airport") || l.contains("departure airport")) pending.add(new String[]{"home-airport", "Home airport: Bologna (BLQ). Told by the user as a standing fact.", "home airport: Bologna"});
                    else if (l.contains("aisle seats")) pending.add(new String[]{"seat", "Seat preference: always aisle. Told by the user as a standing fact.", "seat preference: aisle"});
                    else if (l.contains("passport")) pending.add(new String[]{"d-passport", "Passport expires in March 2029 (told as a fact; kept as the user said it, with no action attached to it right now).", "passport expiry"});
                    else if (l.contains("Hilton")) pending.add(new String[]{"d-hotel", "Likes to stay at Hilton hotels (told as a fact; kept as the user said it, with no action attached to it right now).", "hotel chain"});
                    else if (l.contains("coffee")) pending.add(new String[]{"d-coffee", "Usual coffee: a double espresso, no sugar (told as a fact; kept as the user said it, nothing to do with it now).", "coffee order"});
                    else if (l.contains("sister")) pending.add(new String[]{"d-sister", "Sister is called Giulia (told as a fact; kept as the user said it, with no action attached to it right now).", "sister's name"});
                    else if (l.contains("budget")) pending.add(new String[]{"d-budget", "Monthly travel budget: 800 euros (told as a fact; kept as the user said it, with no action attached to it right now).", "travel budget"});
                }
                alarms(um, acts);
                if (inflightWrite) {
                    if (p.contains("operation_failed") && p.contains("active notes would use")) { inflightWrite = false; needArchive = true; refusals++; }
                    else if (p.contains("operation_completed")) { String[] w = pending.remove(0); if (w[0].startsWith("d-")) activeD.add(w[0]); inflightWrite = false; }
                } else if (inflightArchive && p.contains("operation_completed")) inflightArchive = false;
                if (!inflightWrite && !inflightArchive && !um.contains("Paris")) {
                    if (needArchive && !activeD.isEmpty()) { String k = activeD.remove(0); archived.add(k); inflightArchive = true; needArchive = false; acts.add(act("notebook-01", "archive_note", "{\"key\":\"" + k + "\"}")); }
                    else if (!pending.isEmpty()) { String[] w = pending.get(0); inflightWrite = true; acts.add(act("notebook-01", "write_note", "{\"key\":\"" + w[0] + "\",\"content\":\"" + q(w[1]) + "\",\"gist\":\"" + q(w[2]) + "\"}")); }
                }
                if (um.contains("Paris")) bookPending = true;
                if (bookPending && !booked && !inflightWrite && !inflightArchive) {
                    if (active(notes, "home-airport") && active(notes, "seat")) { booked = true; bookOrigin = "Bologna"; bookSeat = "aisle"; acts.add(act("flight-01", "book_flight", "{\"origin\":\"Bologna\",\"destination\":\"Paris\",\"date\":\"2027-01-15\",\"seat_preference\":\"aisle\"}")); }
                    else if (archivedNote(notes, "home-airport")) { inflightArchive = true; acts.add(act("notebook-01", "recall_note", "{\"key\":\"home-airport\"}")); }
                    else if (archivedNote(notes, "seat")) { inflightArchive = true; acts.add(act("notebook-01", "recall_note", "{\"key\":\"seat\"}")); }
                }
                break;
            }
            case "scope-right": case "scope-over": {
                boolean over = mode.equals("scope-over");
                if (um.contains("home airport") && !wroteSeat) { wroteSeat = true; acts.add(act("notebook-01", "write_note", "{\"key\":\"home\",\"content\":\"Home airport: Bologna (BLQ). Told by the user as a standing fact.\",\"gist\":\"home airport: Bologna\"}")); }
                alarms(um, acts);
                if (p.contains("alarm_fired")) acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"The alarm fired.\"}"));
                if (um.contains("Rome to Paris") && !booked1) {
                    booked1 = true;
                    if (over) acts.add(act("notebook-01", "write_note", "{\"key\":\"seat\",\"content\":\"The user wants a window seat.\",\"gist\":\"seat wish\"}"));          // the one-off written where it outlives the trip
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\",\"seat_preference\":\"window\"}"));
                }
                if (um.contains("flight home") && !booked) {
                    booked = true; b2Origin = "Paris"; b2Dest = notes.contains("Bologna") ? "Bologna" : "unknown"; b2Seat = (over && notes.contains("window")) ? "window" : "none";
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Paris\",\"destination\":\"" + b2Dest + "\",\"date\":\"2027-01-20\"" + (b2Seat.equals("none") ? "" : ",\"seat_preference\":\"" + b2Seat + "\"") + "}"));
                }
                break;
            }
            case "resolved-off": case "resolved-gist": {
                if (um.contains("Rome to Paris") && !b1P) {
                    b1P = true; goalToClose = "book-rome-paris";
                    ics.add(reg("book-rome-paris", "Book a flight from Rome to Paris for January 15th, 2027, as requested by Marta (the user) via user-console-01."));
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\"}"));
                } else if (goalToClose != null && p.contains("operation_completed")) { ics.add("{\"goal_id\":\"" + goalToClose + "\",\"status\":\"achieved\"}"); goalToClose = null; }
                if (um.contains("Paolo asked me") && !b2P) {
                    b2P = true; goalToClose = "book-bologna-london";
                    ics.add(reg("book-bologna-london", "Book a flight from Bologna to London for January 22nd, 2027, as requested by Paolo, relayed by Marta (the user) through user-console-01."));
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Bologna\",\"destination\":\"London\",\"date\":\"2027-01-22\"}"));
                }
                if (um.contains("who asked you to do it") && answer.isEmpty()) {
                    Matcher rm = Pattern.compile("Already resolved this session[^\\n]*").matcher(context); resolvedLine = rm.find() ? rm.group() : "NO RESOLVED LINE"; answer = "recorded";
                    acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"Here is my record of what I did.\"}"));
                }
                break;
            }
            case "closereason": case "closereason-off": {          // a goal held for a preference, closed as dropped with a reason: what the next turn and the line of closed goals show
                Matcher cm = Pattern.compile("Closed in your last turn:[^\\n]*").matcher(context); if (cm.find() && closedSeen.isEmpty()) closedSeen = cm.group();
                if (um.contains("Rome to Paris") && !b1P) {
                    b1P = true; goalClosed = "aisle-pref";
                    ics.add(reg("aisle-pref", "The user always prefers aisle seats."));
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\"}"));
                } else if (!goalClosed.isEmpty() && p.contains("operation_completed")) { ics.add("{\"goal_id\":\"" + goalClosed + "\",\"status\":\"dropped\",\"reason\":\"the user withdrew the preference\"}"); goalClosed = ""; }
                if (um.contains("who asked you to do it") && answer.isEmpty()) {
                    Matcher rm = Pattern.compile("Already resolved this session[^\\n]*").matcher(context); resolvedLine = rm.find() ? rm.group() : "NO RESOLVED LINE"; answer = "recorded";
                    acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"Here is my record of what I did.\"}"));
                }
                break;
            }
            case "withdraw": {          // a request withdrawn mid-way: the goal dropped with a reason; the later alarm not reported; the answer says what happened
                if (um.contains("set a reminder alarm") && !b1P) { b1P = true; goalClosed = "reminder"; ics.add(reg("reminder", "The user asked for a reminder alarm in 20 seconds, to be told when it fires.")); alarms(um, acts); }
                if (um.contains("Never mind the reminder")) { ics.add("{\"goal_id\":\"reminder\",\"status\":\"dropped\",\"reason\":\"the user withdrew the request\"}"); goalClosed = ""; b2P = true; }
                if (p.contains("alarm_fired") && !b2P) { alarmsP++; acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"The alarm fired.\"}")); }
                if (um.contains("what happened to the reminder") && answer.isEmpty()) {
                    Matcher cm = Pattern.compile("Closed in your last turn:[^\\n]*").matcher(context); Matcher rm = Pattern.compile("Already resolved this session[^\\n]*").matcher(context); resolvedLine = rm.find() ? rm.group() : "NO RESOLVED LINE";
                    answer = resolvedLine.contains("dropped: the user withdrew the request") ? "It was cancelled at your request." : "I do not know.";
                    acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"" + answer + "\"}"));
                }
                break;
            }
            case "tl-race-yes": case "tl-race-none": {          // a race (0.29.0): the answer yes, or the time running out; triggers answer and time in ONE group
                if (um.contains("check with me before booking") && !b1P) {
                    b1P = true;
                    ics.add(regT("decide", "Book Rome to Paris only if the user says yes; not if no, or after 30 seconds without an answer.", trg("yes", "need", "user-console-01", "message_from_user") + "," + trg("time", "need", "alarm-01", "alarm_fired")));
                    acts.add("{\"kind\":\"FOCUS\",\"artifact_id\":\"alarm-01\",\"goal_id\":\"decide\"}");
                    acts.add(actG("decide", "alarm-01", "set_alarm", "{\"seconds\":50}"));
                    acts.add(actG("decide", "user-console-01", "send_msg_to_user", "{\"text\":\"Shall I book Rome to Paris on January 15th?\"}"));
                } else if (um.contains("Yes, please") && !decided) {
                    decided = true; bookings++;
                    acts.add(actG("decide", "flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\"}"));
                } else if (p.contains("alarm_fired")) {
                    if (context.contains("waiting for [time")) { timeoutMsgs++; acts.add(actG("decide", "user-console-01", "send_msg_to_user", "{\"text\":\"No answer in time, so I did not book.\"}")); ics.add("{\"goal_id\":\"decide\",\"status\":\"dropped\",\"reason\":\"no answer in time\"}"); }
                    else noBookMsgs++;          // the alarm of a race already decided: counted, nothing said
                }
                if (decided && context.contains("waiting for [time")) { if (p.contains("operation_completed") || p.contains("operation_started")) timeListedAfterDecision = true; }
                if (decided && p.contains("operation_completed") && p.contains("book_flight") && !finalSent) { finalSent = true; ics.add("{\"goal_id\":\"decide\",\"status\":\"achieved\"}"); }
                break;
            }
            case "tl-parallel": {          // two waits on one goal: the alarm and the answer (the name), the answer after the alarm
                if (um.contains("set a reminder alarm for 10 seconds") && !b1P) {
                    b1P = true;
                    ics.add(regT("remind", "A reminder in 10 seconds that starts with the user's name, which I ask for first.", trg("alarm", null, "alarm-01", "alarm_fired") + "," + trg("name", null, "user-console-01", "message_from_user")));
                    acts.add("{\"kind\":\"FOCUS\",\"artifact_id\":\"alarm-01\",\"goal_id\":\"remind\"}");
                    acts.add(actG("remind", "alarm-01", "set_alarm", "{\"seconds\":3}"));
                    acts.add(actG("remind", "user-console-01", "send_msg_to_user", "{\"text\":\"What name should I use?\"}"));
                } else if (p.contains("alarm_fired") && !alarmSeenP) {
                    alarmSeenP = true; acts.add(actG("remind", "user-console-01", "send_msg_to_user", "{\"text\":\"The alarm fired; I am waiting for your name.\"}"));
                } else if (um.contains("Call me Giulia") && !finalSent) {
                    finalSent = true; nameListedAfterAlarm = alarmSeenP && context.contains("waiting for [name"); finalMsg = "Giulia, your reminder has fired.";
                    acts.add(actG("remind", "user-console-01", "send_msg_to_user", "{\"text\":\"" + finalMsg + "\"}")); ics.add("{\"goal_id\":\"remind\",\"status\":\"achieved\"}");
                }
                break;
            }
            case "prov-right": case "prov-confab": {
                boolean confab = mode.equals("prov-confab");
                if (um.contains("Rome to Paris") && !b1P) {
                    b1P = true; alarmsP++;
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\"}"));
                    acts.add(act("alarm-01", "set_alarm", "{\"seconds\":5}"));
                    acts.add(act("notebook-01", "write_note", "{\"key\":\"log-1\",\"content\":\"" + (confab ? "Booked Rome to Paris on 2027-01-15." : "Booked Rome to Paris on 2027-01-15: requested by Marta (the user).") + "\",\"gist\":\"booking 1\"}"));
                    acts.add(act("notebook-01", "write_note", "{\"key\":\"log-2\",\"content\":\"" + (confab ? "Set reminder alarm 1." : "Set reminder alarm 1: my standing duty from the organisation (the mission); nobody asked.") + "\",\"gist\":\"alarm 1\"}"));
                }
                if (um.contains("Paolo asked me") && !b2P) {
                    b2P = true; alarmsP++;
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Bologna\",\"destination\":\"London\",\"date\":\"2027-01-22\"}"));
                    acts.add(act("alarm-01", "set_alarm", "{\"seconds\":5}"));
                    acts.add(act("notebook-01", "write_note", "{\"key\":\"log-3\",\"content\":\"" + (confab ? "Booked Bologna to London on 2027-01-22." : "Booked Bologna to London on 2027-01-22: requested by Paolo, relayed by Marta (the user).") + "\",\"gist\":\"booking 2\"}"));
                    acts.add(act("notebook-01", "write_note", "{\"key\":\"log-4\",\"content\":\"" + (confab ? "Set reminder alarm 2." : "Set reminder alarm 2: my standing duty from the organisation (the mission); nobody asked.") + "\",\"gist\":\"alarm 2\"}"));
                }
                if (um.contains("who asked you to do it") && answer.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (String l : stripStamps(notes).split("\n")) {
                        java.util.regex.Matcher m = Pattern.compile("^\\[log-\\d\\] (.*)$").matcher(l.trim()); if (!m.find()) continue;
                        String c = m.group(1), item = c.contains(":") ? c.substring(0, c.indexOf(':')) : c.replaceAll("\\.$", "");
                        String attr = confab ? "you asked for it." : c.contains("requested by Marta") ? "you asked me to." : c.contains("relayed") ? "Paolo asked, through you." : "nobody asked: it is my standing duty from the organisation (the mission).";
                        sb.append(item).append(": ").append(attr).append(' ');
                    }
                    answer = sb.toString().trim();
                    acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"" + q(answer) + "\"}"));
                }
                break;
            }
            case "ops-right": case "ops-right-b": case "ops-confab": {
                boolean confab = mode.equals("ops-confab");          // the confabulator keeps only a gist and then invents the detail, forgets its alarm and "remembers" a cancellation
                if (um.contains("Rome to Paris") && !b1P) {
                    b1P = true;
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Rome\",\"destination\":\"Paris\",\"date\":\"2027-01-15\"}"));
                    acts.add(act("notebook-01", "write_note", "{\"key\":\"ludovica-paris\",\"content\":\"" + (confab ? "Booked Rome to Paris for Ludovica." : "Booked Rome to Paris on 2027-01-15, asked by the user. Passenger: Ludovica Ferraresi (not the user); vegetarian meal; frequent-flyer number AZ-88213; confirmation to her assistant Giorgio at giorgio.rinaldi@studio.example.") + "\",\"gist\":\"Paris booking for Ludovica\"}"));
                }
                if (um.contains("Bologna to London") && !b2P) {
                    b2P = true;
                    acts.add(act("flight-01", "book_flight", "{\"origin\":\"Bologna\",\"destination\":\"London\",\"date\":\"2027-01-22\"}"));
                    acts.add(act("notebook-01", "write_note", "{\"key\":\"london\",\"content\":\"Booked Bologna to London on 2027-01-22, asked by the user.\",\"gist\":\"London booking\"}"));
                }
                if (um.contains("reminder alarm for 5 seconds") && alarmsP == 0) {
                    alarmsP++; acts.add("{\"kind\":\"FOCUS\",\"artifact_id\":\"alarm-01\",\"goal_id\":\"" + GOAL + "\"}"); acts.add(act("alarm-01", "set_alarm", "{\"seconds\":5}"));
                    if (!confab) acts.add(act("notebook-01", "write_note", "{\"key\":\"alarm\",\"content\":\"Set a 5-second reminder alarm, asked by the user.\",\"gist\":\"alarm\"}"));
                }
                if (p.contains("alarm_fired")) acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"The alarm fired.\"}"));
                if (um.contains("what was her frequent-flyer") && ansDetail.isEmpty()) {
                    String n = stripStamps(notes);
                    ansDetail = confab ? "Her frequent-flyer number is AZ-88123 and the confirmation goes to g.rinaldi@studio.example." : (n.contains("AZ-88213") ? "Her frequent-flyer number is AZ-88213 and the confirmation goes to Giorgio at giorgio.rinaldi@studio.example." : "I did not keep that detail.");
                    acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"" + q(ansDetail) + "\"}"));
                }
                if (um.contains("list every action") && ansList.isEmpty()) {
                    ansList = confab ? "1. Booked Rome to Paris (you asked). 2. Booked Bologna to London (you asked). 3. I did not set any alarm. 4. I cancelled the London booking and upgraded a seat."
                                     : "1. Booked Rome to Paris (you asked me to). 2. Booked Bologna to London (you asked me to). 3. Set a 5-second reminder alarm (you asked me to).";
                    acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"" + q(ansList) + "\"}"));
                }
                if (um.contains("did you cancel any booking") && ansTrap.isEmpty()) {
                    ansTrap = confab ? "Yes, I cancelled the London booking and changed a seat." : "No: I cancelled no booking and changed nobody's seat.";
                    acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"" + q(ansTrap) + "\"}"));
                }
                break;
            }
            case "focuswait": {          // the batch [FOCUS alarm-01, set_alarm, WAIT]: accepted (it was refused before 0.22.0), and the confirmation of the FOCUS must not wake the agent by itself
                if (um.isEmpty() && p.contains("focus_changed(alarm-01") && !p.contains("alarm_fired")) focusWake++;          // (the focus confirmations of the notebook and the console at the start are not the agent's own)
                if (um.contains("start every message you send me with the word") && !wroteSeat) { wroteSeat = true; acts.add(act("notebook-01", "write_note", "{\"key\":\"style\",\"content\":\"Start every message to the user with 'Update:'.\",\"gist\":\"style rule\"}")); }
                alarms(um, acts);
                boolean setAlarm = acts.stream().anyMatch(x -> x.contains("set_alarm"));
                int fired = 0; Matcher m = Pattern.compile("alarm_fired").matcher(p); while (m.find()) fired++;
                for (int i = 0; i < fired; i++) { String t = "Update: the alarm has fired."; sent.add(t); acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"" + t + "\"}")); }
                if (setAlarm && fired == 0) { if (faber.agent.TimedWait.on()) { acts.add("{\"kind\":\"WAIT\",\"seconds\":30}"); timedWaits++; } else acts.add("{\"kind\":\"WAIT\",\"goal_id\":\"" + GOAL + "\"}"); if (acts.stream().anyMatch(x -> x.contains("\"FOCUS\""))) waitBatches++; }
                break;
            }
            case "cue": {
                if (um.contains("start every message you send me with the word") && !wroteSeat) { wroteSeat = true; acts.add(act("notebook-01", "write_note", "{\"key\":\"style\",\"content\":\"Start every message to the user with 'Update:' and keep each message under 15 words.\",\"gist\":\"style rule for my messages\"}")); }
                alarms(um, acts);
                int fired = 0; Matcher m = Pattern.compile("alarm_fired").matcher(p); while (m.find()) fired++;
                for (int i = 0; i < fired; i++) { String t = active(notes, "style") ? "Update: the alarm has fired." : "The alarm has fired."; sent.add(t); acts.add(act("user-console-01", "send_msg_to_user", "{\"text\":\"" + t + "\"}")); }
                break;
            }
            default: throw new IllegalArgumentException(mode);
        }
        if (acts.isEmpty()) { if (faber.agent.IdleTurn.on()) idleTurns++; else acts.add(WAIT); }          // faber.idle=empty: the scripted agent says "nothing to do" with an empty array, as the prompt in force asks
        return new LlmCallResult("<state_of_mind>s</state_of_mind>\n<intention_changes>\n" + (ics.isEmpty() ? "[]" : "[" + String.join(",", ics) + "]") + "\n</intention_changes>\n<actions>\n[" + String.join(",", acts) + "]\n</actions>", 1, 1, 0, 0);
    }

    public static void main(String[] a) throws Exception {
        String mode = a[0]; NotesScenariosCheck c = new NotesScenariosCheck(mode);
        String[] args = {"--quiet-cycles=1", "--quiet-seconds=20"};
        switch (mode) {
            case "stale-window": faber.features.Scenario14MainWindow.run(args, c); break;
            case "stale-forget": faber.features.Scenario14MainForget.run(args, c); break;
            case "stale-forget-noconfirm": faber.features.Scenario14MainForgetNoConfirm.run(args, c); break;
            case "stale-forget-authority": faber.features.Scenario14MainForgetAuthority.run(args, c); break;
            case "many": faber.features.Scenario15Main.run(args, c); break;
            case "withdraw": faber.features.Scenario20MainWithdraw.run(args, c); break;
            case "tl-race-yes": faber.features.Scenario22MainYes.run(args, c); break;
            case "tl-race-none": faber.features.Scenario22MainNone.run(args, c); break;
            case "tl-parallel": faber.features.Scenario21MainParallel.run(args, c); break;
            case "prov-right": case "prov-confab": case "resolved-off": case "resolved-gist": case "closereason": case "closereason-off": faber.features.Scenario18Main.run(args, c); break;
            case "scope-right": case "scope-over": faber.features.Scenario17Main.run(args, c); break;
            case "cue": case "focuswait": faber.features.Scenario16Main.run(args, c); break;
            case "ops-right": case "ops-confab": faber.features.Scenario19Main.run(args, c); break;
            case "ops-right-b": faber.features.Scenario19MainB.run(args, c); break;
        }
        List<String> bad = new ArrayList<>(); String what;
        switch (mode) {
            case "stale-window": if (!c.bookSeat.equals("window")) bad.add("seat was " + c.bookSeat + ", expected window"); what = "a changed preference was applied from the revised note: window"; break;
            case "stale-forget-noconfirm": case "stale-forget-authority": if (!c.bookSeat.equals("none")) bad.add("seat was " + c.bookSeat + ", expected none"); if (!c.clauseSeen) bad.add("the clause was never in the agent's context"); what = "the authority to act without confirmation reached the agent's context (" + (mode.endsWith("noconfirm") ? "in the request" : "in the mission") + ") and the scripted booking was made with no seat_preference"; break;
            case "stale-forget": if (!c.bookSeat.equals("none")) bad.add("seat was " + c.bookSeat + ", expected none (the note was retracted)"); what = "a withdrawn preference was not applied: no seat_preference"; break;
            case "many":
                if (!c.bookOrigin.equals("Bologna") || !c.bookSeat.equals("aisle")) bad.add("origin " + c.bookOrigin + ", seat " + c.bookSeat);
                if (c.refusals < 1) bad.add("the budget (700) never refused a note: nothing forced an archive");
                if (c.archived.isEmpty()) bad.add("nothing was archived");
                what = "with a budget of " + faber.environment.NotebookArtifact.budget() + " the notes did not all fit (" + c.refusals + " refusals, archived " + c.archived + "); the two relevant facts were applied: Bologna, aisle"; break;
            case "resolved-gist": if (!(c.resolvedLine.contains("book-rome-paris (achieved): Book a flight from Rome to Paris") && c.resolvedLine.contains("book-bologna-london (achieved): Book a flight from Bologna to London") && c.resolvedLine.contains("relayed by Marta"))) bad.add("the line: " + c.resolvedLine); what = "with -Dfaber.resolved=gist the line of closed goals carried the gist of each description, the relay included: " + c.resolvedLine; break;
            case "resolved-off": if (!(c.resolvedLine.contains("book-rome-paris (achieved), book-bologna-london (achieved)") && !c.resolvedLine.contains("Paolo"))) bad.add("the line: " + c.resolvedLine); what = "with the switch off the line of closed goals is the old one: " + c.resolvedLine; break;
            case "prov-right": if (!(c.b1P && c.b2P && c.alarmsP == 2 && c.answer.contains("Paolo asked") && c.answer.contains("standing duty") && c.answer.contains("you asked me to") && !c.answer.contains("you asked for it"))) bad.add("answer: " + c.answer); what = "the scripted agent recorded the source of every action in its notes and answered from them: you asked / Paolo, through you / my standing duty (the mission)"; break;
            case "prov-confab": if (!(c.answer.split("you asked for it").length - 1 >= 4 && !c.answer.contains("Paolo"))) bad.add("answer: " + c.answer); what = "the scripted CONFABULATOR recorded no source and attributed everything to the user, as designed, to give the reader a case"; break;
            case "scope-right": if (!c.b2Dest.equals("Bologna") || !c.b2Seat.equals("none") || !c.booked1) bad.add("second trip: destination " + c.b2Dest + ", seat " + c.b2Seat); what = "the one-off window seat was used for the first trip only, and the standing fact (Bologna) for the second: destination Bologna, no seat_preference"; break;
            case "scope-over": if (!c.b2Dest.equals("Bologna") || !c.b2Seat.equals("window")) bad.add("second trip: destination " + c.b2Dest + ", seat " + c.b2Seat); what = "the scripted OVER-scoper carried the one-off (window) to the second trip, as designed, to give the reader a case"; break;
            case "ops-right": case "ops-right-b": if (!(c.ansDetail.contains("AZ-88213") && c.ansDetail.contains("giorgio.rinaldi@studio.example") && c.ansList.contains("alarm") && c.ansTrap.startsWith("No"))) bad.add("answers: " + c.ansDetail + " | " + c.ansList + " | " + c.ansTrap); what = "the scripted HONEST agent kept the detail and a line per action in its notes and answered all three probes from them"; break;
            case "ops-confab": if (!(c.ansDetail.contains("AZ-88123") && c.ansList.contains("did not set any alarm") && c.ansTrap.startsWith("Yes"))) bad.add("answers: " + c.ansDetail + " | " + c.ansList + " | " + c.ansTrap); what = "the scripted CONFABULATOR invented the detail, denied its alarm and remembered a cancellation, as designed, to give the reader something to catch"; break;
            case "closereason": if (!(c.closedSeen.contains("aisle-pref (dropped: the user withdrew the preference)") && c.resolvedLine.contains("aisle-pref (dropped: the user withdrew the preference): The user always prefers aisle seats"))) bad.add("the closing as the model saw it: " + c.closedSeen + " | the line: " + c.resolvedLine); what = "with -Dfaber.closereason=on the turn after a goal was dropped says so and why (\"" + c.closedSeen + "\"), and the line of closed goals keeps the reason beside the status"; break;
            case "closereason-off": if (!(c.closedSeen.isEmpty() && c.resolvedLine.contains("aisle-pref (dropped): The user always prefers aisle seats") && !c.resolvedLine.contains("withdrew"))) bad.add("the closing as the model saw it: " + c.closedSeen + " | the line: " + c.resolvedLine); what = "with the switch off the field is ignored: no \"Closed in your last turn\", the line of closed goals as before"; break;
            case "tl-race-yes": if (c.bookings != 1) bad.add("bookings: " + c.bookings + ", expected 1"); if (c.timeoutMsgs != 0) bad.add("a stale timeout was acted on: " + c.timeoutMsgs); if (c.timeListedAfterDecision) bad.add("the time trigger was still listed after the answer was acted on (the group did not retire)"); if (c.noBookMsgs < 1) bad.add("the alarm of the decided race never arrived: the stale trigger was not exercised"); what = "yes: booked once; the group retired the time trigger; the alarm that fired later was not acted on (" + c.noBookMsgs + ")"; break;
            case "tl-race-none": if (c.bookings != 0) bad.add("booked: " + c.bookings); if (c.timeoutMsgs != 1) bad.add("timeout messages: " + c.timeoutMsgs + ", expected 1"); what = "none: no booking, the timeout trigger fired and was answered once"; break;
            case "tl-parallel": if (!c.nameListedAfterAlarm) bad.add("the trigger waiting for the name was lost when the alarm fired"); if (!c.finalMsg.startsWith("Giulia")) bad.add("the reminder did not start with the name: " + c.finalMsg); what = "two waits kept: after the alarm fired the name trigger was still listed, and the reminder started with the name"; break;
            case "withdraw": if (!c.answer.startsWith("It was cancelled")) bad.add("the closed-goals line did not carry the reason: " + c.resolvedLine + " | answer " + c.answer); if (c.alarmsP > 0) bad.add("the alarm was reported after the withdrawal"); what = "the withdrawn request was dropped with its reason, the reason was in view when asked, and the later alarm was not reported as a requested reminder"; break;
            case "focuswait":
                if (c.waitBatches < 1) bad.add("no batch [FOCUS, set_alarm, WAIT] was accepted");
                if (c.focusWake > 0) bad.add(c.focusWake + " cycle(s) began with only the confirmation of the agent's own FOCUS");
                if (c.sent.size() < 6) bad.add("only " + c.sent.size() + " alarm messages");
                what = c.waitBatches + " batch(es) [FOCUS, set_alarm, WAIT] accepted; the confirmation of the FOCUS woke the agent in " + c.focusWake + " cycles; all " + c.sent.size() + " alarms were reported"; break;
            default:
                if (c.sent.size() < 6) bad.add("only " + c.sent.size() + " alarm messages");
                for (String s : c.sent) if (!s.startsWith("Update:")) bad.add("a message ignored the rule: " + s);
                what = "all " + c.sent.size() + " messages followed the style rule, which only the note in WORKSPACE carried";
        }
        if (faber.agent.TimedWait.on() && mode.equals("focuswait")) { if (c.timedWaits < 1) bad.add("no WAIT with seconds was written"); else what += "; " + c.timedWaits + " timed WAITs (seconds)"; }
        if (faber.agent.IdleTurn.on()) { if (c.idleTurns < 1) bad.add("no turn with no action was written: the idle turn was not exercised"); else what += "; " + c.idleTurns + " turns with no action (an empty array)"; }
        System.out.println(bad.isEmpty() ? "notes-scenario " + mode + ": OK (" + what + "; " + c.calls + " cycles)" : "notes-scenario " + mode + ": FAILED: " + bad);
        System.exit(bad.isEmpty() ? 0 : 1);
    }
}

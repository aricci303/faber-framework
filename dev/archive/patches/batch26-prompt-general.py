"""0.14.2: the prompt made general: the batched WAIT stated as a criterion (a question), the worked example of the Perception line moved to a domain outside our tests (a printer queue), the board mention in the suppressed-events format example neutralised, and three guards in the filter language check."""

import re,shutil
PR='/home/claude/work/clean/src/main/resources/faber/agent/system-prompt.md'; D='/mnt/user-data/outputs/faber-clean/'
t=open(PR,encoding='utf-8').read()
def one(old,new,l):
    global t; assert t.count(old)==1,(l,t.count(old)); t=t.replace(old,new)
shutil.copy(D+'src/main/resources/faber/agent/system-prompt.md',D+'dev/prompt/system-prompt-0.14.md')
W_OLD="Use it when you do not need to read a result now: a\nmove, a message, a note, a booking whose confirmation you will see anyway.\nDo not use it after an operation whose output you need in order to decide\nyour next step (list_emails, inspect, any read): then take no WAIT, so\nthat your next turn starts when the result arrives."
W_NEW="""Before you close a batch with WAIT, ask: after these operations, will
anything I do or say next depend on how they turned out, apart from a
failure (which wakes me at once)? If not, batch the WAIT: do not spend a
turn only to wait for results that nothing depends on. If yes (their
outputs, a confirmation or an id I will use or report, data I need in
order to decide), take no WAIT, so that my next turn starts when the
result arrives. For instance, a notification you send or a command you
give to a device typically needs no turn of its own; a query, a
reservation, or any operation whose outputs its manual lists and you
intend to use does."""
one(W_OLD,W_NEW,'wait criterion')
P_OLD='not postpone it. Example, for a board that announces its own changes as\nevents: Perception of board-01, for the game: I need the turn becoming\nmine and the end of a game; I drop the echo of my own move, since the\nboard shows the result. The filter: {"include": [{"kind":\n"property_changed", "name": "turn", "value": "O"}, {"kind":\n"property_changed", "name": "status", "value": "draw"}]}.\n'
P_NEW='not postpone it. Example, for a printer queue that announces the\nprogress and the end of each job: Perception of printer-01, for the jobs I\nsubmit: I need a job failing and the queue becoming idle; I drop the\nprogress updates, which change nothing I do. The filter: {"include":\n[{"kind": "signal", "name": "job_failed"}, {"kind": "property_changed",\n"name": "queue", "value": "idle"}]}.\n'
one(P_OLD,P_NEW,'perception example')
one('and kind (for example, "board-01: property_changed 2, signal 1").','and kind (for example, "printer-01: property_changed 2, signal 1").','suppressed example')
open(PR,'w',encoding='utf-8').write(t)
# the guards
p='/home/claude/work/ttt/src/golden/EventFilterCheck.java'; s=open(p,encoding='utf-8').read()
old='        System.out.println(failures == 0 ? "events: OK"'
assert s.count(old)==1
s=s.replace(old,'''        // the worked example of the prompt must be a valid filter, and not a domain of our tests (it would leak: the agents would match it, and the tests would no longer be independent of it)
        EventFilter example = EventFilter.parse("{\\"include\\":[{\\"kind\\":\\"signal\\",\\"name\\":\\"job_failed\\"},{\\"kind\\":\\"property_changed\\",\\"name\\":\\"queue\\",\\"value\\":\\"idle\\"}]}");
        check("the example filter of the prompt is valid and lets through what it names", example.passes(Percept.signal("printer-01", "job_failed", List.of()).from("printer-01", null, "job_failed"), me) && example.passes(prop("queue", "idle", null), me) && !example.passes(prop("queue", "busy", null), me));
        try {
            String prompt = new String(EventFilterCheck.class.getResourceAsStream("/faber/agent/system-prompt.md").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            check("the prompt's worked example is the printer queue (valid filter), not the tic-tac-toe board of our tests", prompt.contains("\\"name\\": \\"job_failed\\"") && !prompt.contains("Perception of board-01") && !prompt.contains("for the game: I need the turn"));
            check("the prompt's batched WAIT is stated as a criterion, not as a list of domain operations", prompt.contains("will\\nanything I do or say next depend on how they turned out") && !prompt.contains("a booking whose confirmation you will see anyway") && !prompt.contains("(list_emails, inspect, any read)"));
        } catch (Exception e) { failures++; System.out.println("FAILED: the prompt could not be read: " + e); }
'''+old)
open(p,'w',encoding='utf-8').write(s)
print("prompt made general; guards added")

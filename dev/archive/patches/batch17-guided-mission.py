import json,re
W='/home/claude/work/'; J=W+'clean/src/main/java/faber/'; R=W+'clean/src/main/resources/faber/example/tictactoe/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# the mission: the deliberation, to be done and written down before the first move (a diagnostic: can the agent deliberate and write a good filter when it is told to?)
M=json.loads(rd(R+'mission.json'))['mission']
GUIDE=("How you perceive: every event that reaches you makes you take a turn, and each turn costs time and tokens: perceive what your work needs and no more. The board and the user console are already observed, "
 "and you can change what you perceive from an artifact you already observe by observing it again with a filter (FOCUS). Before your first move, decide for each of them: which events it can generate, including those that your own operations cause (read its manual); "
 "what each one means; and, for each, whether you must be woken by it, whether it only matters as state (the current state of what you observe is shown in every turn anyway), or whether it is irrelevant. "
 "Then write a line starting with 'Perception:' in your plan, saying which events you need and which you drop, and why, and observe each artifact again with a filter that lets through only what you must be woken by (or leave it as it is if every event serves you). "
 "A filter also changes what you receive about your own operations: do not blind yourself to their results, failures included.")
M2=one(M,"\n\nBetween your moves","\n\n"+GUIDE+"\n\nBetween your moves",'mission')
wr(R+'mission-guided.json',json.dumps({"id":"tictactoe-player","version":"1","mission":M2},indent=2,ensure_ascii=False)+"\n")
# the driver
t=rd(J+'example/tictactoe/TicTacToe.java')
t=one(t,'MISSION_FILTER = "/faber/example/tictactoe/mission-filter.json";','MISSION_FILTER = "/faber/example/tictactoe/mission-filter.json", MISSION_GUIDED = "/faber/example/tictactoe/mission-guided.json";','const')
t=one(t,'[--filter=off|echo|turn|model] [--board-manual=plain|events] [--move-timeout=SECONDS] [--model=ID]','[--filter=off|echo|turn|model|guided] [--board-manual=plain|events] [--move-timeout=SECONDS] [--model=ID]','doc usage')
t=one(t,'[--filter=off|echo|turn|model] [--board-manual=plain|events] [--move-timeout=SECONDS] " + RunArgs.USAGE;','[--filter=off|echo|turn|model|guided] [--board-manual=plain|events] [--move-timeout=SECONDS] " + RunArgs.USAGE;','USAGE')
t=one(t,'if (!List.of("off", "echo", "turn", "model").contains(filterName)) throw new IllegalArgumentException("--filter takes off, echo, turn or model");\n        if (filterName.equals("model") && strategy) throw new IllegalArgumentException("--filter=model and --strategy=on are two different missions: choose one");','if (!List.of("off", "echo", "turn", "model", "guided").contains(filterName)) throw new IllegalArgumentException("--filter takes off, echo, turn, model or guided");\n        if ((filterName.equals("model") || filterName.equals("guided")) && strategy) throw new IllegalArgumentException("--filter=" + filterName + " and --strategy=on are two different missions: choose one");','validate')
t=one(t,'String missionResource = strategy ? MISSION_STRATEGY : filterName.equals("model") ? MISSION_FILTER : MISSION;','String missionResource = strategy ? MISSION_STRATEGY : filterName.equals("model") ? MISSION_FILTER : filterName.equals("guided") ? MISSION_GUIDED : MISSION;','mission pick')
t=one(t,'--board-manual=events gives the board a manual','With guided the same, and the mission also tells the agent how to decide what to perceive (which events, what they mean, which it must be woken by; a "Perception:" line in its plan): a diagnostic of whether it CAN deliberate and write a good filter when told to. --board-manual=events gives the board a manual','doc')
wr(J+'example/tictactoe/TicTacToe.java',t)
# the log says what the filter is
a=rd(J+'agent/AgentArchitecture.java')
a=one(a,'actDescriptions.add("focus " + artifactId + " (already observing: the filter was replaced)");','actDescriptions.add("focus " + artifactId + " (already observing: the filter was replaced) " + focusFilter);','replaced log')
a=one(a,'actDescriptions.add("focus " + artifactId + (focusFilter != null ? " (with a filter)" : ""));','actDescriptions.add("focus " + artifactId + (focusFilter != null ? " (with a filter) " + focusFilter : ""));','fresh log')
wr(J+'agent/AgentArchitecture.java',a)
# the reader: what filters it wrote, and the Perception note
p=D+'tools/tictactoe/ttt_read.py'; r=rd(p)
r=one(r,'    tok = re.findall(','''    filters_text = []
    for m in re.finditer(r"(?m)^focus (\\S+) \\((?:with a filter|already observing: the filter was replaced)\\) (\\{.*\\})$", t):
        if (m.group(1), m.group(2)) not in filters_text: filters_text.append((m.group(1), m.group(2)))
    perception = []
    for m in re.finditer(r"Perception:[^\\n]*", t):
        s = m.group(0)[:700]
        if not any(s[:120] == x[:120] for x in perception): perception.append(s)
    tok = re.findall(''','collect')
r=one(r,'"sup_ctx": sup_ctx,','"sup_ctx": sup_ctx, "filters_text": filters_text, "perception": perception,','dict')
r=one(r,"of {r['cycles']}\")","of {r['cycles']}\")\n        for art, f in r['filters_text']: out.append(f\"   the filter it wrote on {art}: {f}\")\n        for pl in r['perception'][:2]: out.append(f\"   a Perception line of its plan ({len(r['perception'])} distinct): {pl}\")",'report')
wr(p,r)
# the batch
b=rd(D+'baseline.sh')
b=one(b,'#   bash baseline.sh all    A, B and C','#   bash baseline.sh TTTG   tic-tac-toe, the diagnostic: the mission tells the agent how to decide what to perceive; events manual (2 runs)\n#   bash baseline.sh all    A, B and C','h')
b=one(b,'  all) specs=','  TTTG) specs=("tictactoe --games=3 --filter=guided --board-manual=events" "tictactoe --games=3 --filter=guided --board-manual=events") ;;\n  all) specs=','case')
lines=b.split("\n"); n=1
while n<len(lines) and lines[n].startswith('#'): n+=1
b=re.sub(r"sed -n '2,\d+p'",f"sed -n '2,{n}p'",b,count=1); wr(D+'baseline.sh',b)
print("guided variant written")

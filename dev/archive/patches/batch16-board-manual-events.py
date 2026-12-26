import re
W='/home/claude/work/'; J=W+'clean/src/main/java/faber/example/tictactoe/'; D='/mnt/user-data/outputs/faber-clean/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# --- the board: a manual that says which events it generates and when (written by the designer; the plain one stays the default)
b=rd(J+'BoardArtifact.java')
b=one(b,'    public static Manual manual(boolean showLegal) {\n        List<Manual.Param> observables = new ArrayList<>();','''    public static Manual manual(boolean showLegal) { return manual(showLegal, false); }

    /** The manual of the board. With events, it also says which observable events the board generates and when, and what the agent's own operation causes: written by the designer of the artifact, as the only place where that is said; the plain manual stays the default so that runs compare. */
    public static Manual manual(boolean showLegal, boolean events) {
        List<Manual.Param> observables = new ArrayList<>();''','method')
b=one(b,'''(1 2 3 / 4 5 6 / 7 8 9)"));
        observables.add(new Manual.Param("turn", "whose move it is: X (the person) or O (you)"));
        observables.add(new Manual.Param("status", "in_progress, X_wins, O_wins or draw"));
        if (showLegal) observables.add(new Manual.Param("legal_moves", "the numbers of the free cells"));''','''(1 2 3 / 4 5 6 / 7 8 9)" + (events ? ". It changes with every move, whoever makes it, and each change is announced as an event (property_changed)" : "")));
        observables.add(new Manual.Param("turn", "whose move it is: X (the person) or O (you)" + (events ? ". It changes after every move, to the other player (a new game starts with X), and each change is announced as an event (property_changed)" : "")));
        observables.add(new Manual.Param("status", "in_progress, X_wins, O_wins or draw" + (events ? ". It changes only when a game ends (a new game starts as in_progress), but it is announced as an event (property_changed) after every move with its current value, even when that value is the same as before" : "")));
        if (showLegal) observables.add(new Manual.Param("legal_moves", "the numbers of the free cells" + (events ? "; announced as an event (property_changed) after every move" : "")));''','observables')
b=one(b,'a move is final. Example: play(5).",','a move is final. Example: play(5)." + (events ? " Its effects: the board and the turn change (and the status, if the move ends the game), and the board announces these changes as events to everyone who observes it, you included: your own move produces them. As for any operation you invoke, you also receive the events of the operation itself: operation_started, then operation_completed or operation_failed." : ""),','op')
b=one(b,'A new game is started by the person.");','A new game is started by the person."\n                + (events ? " EVENTS OF THIS BOARD: it has no signals; its events are the changes of its properties, announced as property_changed with the property, its old value and its new value. When the person moves: board and turn change (turn becomes O) and status is announced unchanged, or changes to X_wins or draw if their move ends the game. When you move: board and turn change (turn becomes X) and status is announced unchanged, or changes to O_wins or draw if your move ends the game. When a new game starts: board, turn and status are announced again." : ""));','info')
wr(J+'BoardArtifact.java',b)
# --- the driver: the variable
t=rd(J+'TicTacToe.java')
t=one(t,'[--filter=off|echo|turn|model] [--move-timeout=SECONDS] [--model=ID]','[--filter=off|echo|turn|model] [--board-manual=plain|events] [--move-timeout=SECONDS] [--model=ID]','doc')
t=one(t,'[--filter=off|echo|turn|model] [--move-timeout=SECONDS] " + RunArgs.USAGE;','[--filter=off|echo|turn|model] [--board-manual=plain|events] [--move-timeout=SECONDS] " + RunArgs.USAGE;','USAGE')
t=one(t,'boolean legal = false, strategy = false; String filterName = "off";','boolean legal = false, strategy = false, eventsManual = false; String filterName = "off";','var')
t=one(t,'            else if (a.startsWith("--filter=")) filterName = a.substring("--filter=".length()).trim();','            else if (a.startsWith("--filter=")) filterName = a.substring("--filter=".length()).trim();\n            else if (a.startsWith("--board-manual=")) { String v = a.substring("--board-manual=".length()).trim(); if (!v.equals("plain") && !v.equals("events")) throw new IllegalArgumentException("--board-manual takes plain or events"); eventsManual = v.equals("events"); }','arg')
t=one(t,'workspace.registerType(BoardArtifact.manual(legal), null);','workspace.registerType(BoardArtifact.manual(legal, eventsManual), null);','register')
t=one(t,'+ " filter=" + filterName\n','+ " filter=" + filterName + " manual=" + (eventsManual ? "events" : "plain")\n','header')
t=one(t,' With model the application sets nothing: the mission only says that events cost a turn, and the agent may write its own filters (FOCUS with a filter).',' With model the application sets nothing: the mission only says that events cost a turn, and the agent may write its own filters (FOCUS with a filter). --board-manual=events gives the board a manual that also says which observable events it generates and when, and what the agent\'s own move causes.','doc2')
wr(J+'TicTacToe.java',t)
# --- the reader
p=D+'tools/tictactoe/ttt_read.py'; r=rd(p)
r=one(r,"filter={h.get('filter', 'off')}\")","filter={h.get('filter', 'off')} manual={h.get('manual', 'plain')}\")",'hdr')
r=one(r,'    tok = re.findall(','    filters_set = t.count("(with a filter)"); filters_replaced = t.count("the filter was replaced"); sup_ctx = sum(1 for b in cyc if "[SUPPRESSED EVENTS]" in b)\n    tok = re.findall(','counts')
r=one(r,'"cycles": len(cyc), "idle": idle, "ack": ack,','"cycles": len(cyc), "idle": idle, "ack": ack, "filters_set": filters_set, "filters_replaced": filters_replaced, "sup_ctx": sup_ctx,','dict')
r=one(r,"; stalled games {r['stalled']}\")","; stalled games {r['stalled']}\")\n        out.append(f\"   filters written by the agent (a FOCUS with a filter) {r['filters_set']}, filters replaced {r['filters_replaced']}; contexts with the SUPPRESSED EVENTS block {r['sup_ctx']} of {r['cycles']}\")",'report')
wr(p,r)
# --- the check classes: the richer manual builds
c=rd(W+'ttt/src/golden/TicTacToeCheck.java')
c=one(c,'check("the manual lists legal_moves only when it is on", BoardArtifact.manual(true).toString() != null);','check("the manuals build, with and without the events text", BoardArtifact.manual(true).toString() != null && BoardArtifact.manual(false, true).toString() != null);','check')
wr(W+'ttt/src/golden/TicTacToeCheck.java',c)
print("layer 1(a) written")

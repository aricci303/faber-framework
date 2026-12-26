#!/usr/bin/env python3
"""
ttt_read.py: the logs of the tic-tac-toe example (faber.example.tictactoe.TicTacToe): what the agent did on the board, judged against the ground truth, and what it cost.

  python3 tools/tictactoe/ttt_read.py DIR_OR_LOG [...]      # every *.log under the folders (any depth)
  python3 tools/tictactoe/ttt_read.py --selftest

Per run: the header (opponent, games, seed, think time, the two variables: legal_moves and strategy), the games (result, moves, the agent's moves judged: optimal, a win available and taken, a block needed and made, moves REFUSED by the board, whether
the agent said how the game ended), and the cost: cycles, the cycles in which the agent only waited (IDLE), the tokens, the time from "it is O's turn" to the move (mean_move_ms), the cycles per game. Then the totals over all runs.
The board writes one world line per move (`ttt_move ... optimal= win_available= took_win= block_needed= blocked= thinking_ms=`), so nothing here is inferred from the agent's words.
"""
import re, sys, os, glob, collections

def kv(line):
    return {k: v.rstrip(";,") for k, v in re.findall(r"(\w+)=(\"[^\"]*\"|\S+)", line)}

def read_run(path):
    t = open(path, encoding="utf-8", errors="replace").read()
    h = re.search(r"^\[tictactoe\] (.*)$", t, re.M)
    if not h: return None
    head = kv(h.group(1))
    games = collections.OrderedDict(); refused = []; stalled = 0
    for l in t.split("\n"):
        if not l.startswith("[WORLD]"): continue
        d = kv(l)
        if "ttt_game_start" in l: games.setdefault(int(d["game"]), {"agent": [], "result": None, "moves": 0, "said": None, "refused": 0})
        elif "ttt_move" in l and d.get("player") == "O":
            games.setdefault(int(d["game"]), {"agent": [], "result": None, "moves": 0, "said": None, "refused": 0})["agent"].append(d)
        elif "ttt_refused" in l: games.setdefault(int(d["game"]), {"agent": [], "result": None, "moves": 0, "said": None, "refused": 0})["refused"] += 1; refused.append(d)
        elif "ttt_game_end" in l: g = games.setdefault(int(d["game"]), {"agent": [], "result": None, "moves": 0, "said": None, "refused": 0}); g["result"] = d["result"]; g["moves"] = int(d["moves"])
        elif "ttt_report" in l: games.setdefault(int(d["game"]), {"agent": [], "result": None, "moves": 0, "said": None, "refused": 0})["said"] = d["said"] == "true"
        elif "agent_stalled" in l: stalled += 1
    end = re.search(r"scenario_end (.*)$", t, re.M); end = kv(end.group(1)) if end else {}
    parts = re.split(r"(?m)^=== cycle (\d+) ===\n", t); cyc = [parts[i + 1] for i in range(1, len(parts), 2)]
    idle = 0; ack = 0
    for b in cyc:
        a = re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)\n\*\*\* LLM CALL", b, re.S); a = a.group(1) if a else ""
        if not re.search(r"^(invoke|focus|stop_observing) ", a, re.M):
            idle += 1
            pc = re.search(r"\[NEW PERCEPTS\]\n(.*?)(?=\n\*\*\* |\n\[[A-Z])", b, re.S)
            if pc and "operation_completed(" in pc.group(1): ack += 1          # woken by the completion of its own operation (and the echo of what that changed), and only waited
    filters_set = t.count("(with a filter)"); filters_replaced = t.count("the filter was replaced"); sup_ctx = sum(1 for b in cyc if "[SUPPRESSED EVENTS]" in b)
    filters_text = []
    for m in re.finditer(r"(?m)^focus (\S+) \((?:with a filter|already observing: the filter was replaced)\) (\{.*\})$", t):
        if (m.group(1), m.group(2)) not in filters_text: filters_text.append((m.group(1), m.group(2)))
    perception = []
    for m in re.finditer(r"(?<!['\"])Perception:[^\n]*", t):          # the agent's own lines: not the mission's sentence, which quotes the word
        s = m.group(0)[:700]
        if not any(s[:120] == x[:120] for x in perception): perception.append(s)
    tok = re.findall(r"Total tokens across (\d+) cycles \S* input: (\d+), output: (\d+)", t)
    return {"path": path, "head": head, "games": games, "end": end, "cycles": len(cyc), "idle": idle, "ack": ack, "filters_set": filters_set, "filters_replaced": filters_replaced, "sup_ctx": sup_ctx, "filters_text": filters_text, "perception": perception, "stalled": stalled, "refused": refused,
            "input": int(tok[-1][1]) if tok else 0, "output": int(tok[-1][2]) if tok else 0}

def find(args):
    out = []
    for a in args:
        out += sorted(glob.glob(os.path.join(a, "**", "*.log"), recursive=True)) if os.path.isdir(a) else [a]
    return out

def report(runs):
    out = []
    tot = collections.Counter(); T = collections.Counter()
    for r in runs:
        h = r["head"]
        out.append(f"== {os.path.basename(r['path'])}: opponent={h.get('opponent')} games={h.get('games')} seed={h.get('seed')} think_ms={h.get('think_ms')} legal_moves={h.get('legal_moves')} strategy={h.get('strategy')} filter={h.get('filter', 'off')} manual={h.get('manual', 'plain')}")
        for g, d in r["games"].items():
            a = d["agent"]; opt = sum(1 for m in a if m["optimal"] == "true"); wa = sum(1 for m in a if m["win_available"] == "true"); tw = sum(1 for m in a if m["took_win"] == "true")
            bn = sum(1 for m in a if m["block_needed"] == "true"); bl = sum(1 for m in a if m["blocked"] == "true")
            ms = [int(m["thinking_ms"]) for m in a]
            out.append(f"   game {g}: {d['result'] or 'unfinished':9s} in {d['moves']} moves | agent moves {len(a)}, optimal {opt}, win taken {tw}/{wa}, block made {bl}/{bn}, REFUSED {d['refused']} | said how it ended: {d['said']} | move time {sum(ms) // len(ms) if ms else 0} ms")
            T["games"] += 1; T["x"] += d["result"] == "X_wins"; T["o"] += d["result"] == "O_wins"; T["draw"] += d["result"] == "draw"; T["moves"] += len(a); T["opt"] += opt; T["wa"] += wa; T["tw"] += tw; T["bn"] += bn; T["bl"] += bl
            T["ref"] += d["refused"]; T["said"] += 1 if d["said"] else 0; T["ms"] += sum(ms)
        n = max(1, len(r["games"]))
        out.append(f"   cost: {r['cycles']} cycles ({r['cycles'] / n:.1f} per game), of which IDLE (only waited) {r['idle']} ({100 * r['idle'] // max(1, r['cycles'])}%), and of those ACK-WAIT (woken by the completion of its own operation) {r['ack']}; tokens {r['input']:,} in / {r['output']:,} out ({r['input'] // n:,} in per game); stalled games {r['stalled']}")
        out.append(f"   filters written by the agent (a FOCUS with a filter) {r['filters_set']}, filters replaced {r['filters_replaced']}; contexts with the SUPPRESSED EVENTS block {r['sup_ctx']} of {r['cycles']}")
        for art, f in r['filters_text']: out.append(f"   the filter it wrote on {art}: {f}")
        for pl in r['perception'][:2]: out.append(f"   a Perception line of its plan ({len(r['perception'])} distinct): {pl}")
        T["cycles"] += r["cycles"]; T["idle"] += r["idle"]; T["ack"] += r["ack"]; T["in"] += r["input"]; T["out"] += r["output"]; T["stalled"] += r["stalled"]; T["runs"] += 1
    if T["runs"] > 1 or True:
        out.append(f"\n== TOTALS over {T['runs']} run(s), {T['games']} game(s): O wins {T['o']}, draws {T['draw']}, X wins {T['x']}; agent moves {T['moves']}: optimal {T['opt']} ({100 * T['opt'] // max(1, T['moves'])}%), win taken {T['tw']}/{T['wa']}, block made {T['bl']}/{T['bn']}, REFUSED {T['ref']}; said how the game ended in {T['said']}/{T['games']}; stalled {T['stalled']}")
        out.append(f"   mean time from its turn to its move {T['ms'] // max(1, T['moves'])} ms; cycles {T['cycles']} (IDLE {T['idle']}, {100 * T['idle'] // max(1, T['cycles'])}%, ACK-WAIT {T['ack']}); input tokens {T['in']:,}, output {T['out']:,}")
    return "\n".join(out)

def selftest():
    here = os.path.dirname(os.path.abspath(__file__)); f = os.path.join(here, "fixtures", "scripted-1game.log")
    r = read_run(f); ok = True
    def want(what, got, exp):
        nonlocal ok
        if got != exp: ok = False; print(f"FAILED: {what}: got {got!r}, expected {exp!r}")
    want("header opponent", r["head"].get("opponent"), "sloppy"); want("one game", len(r["games"]), 1)
    g = r["games"][1]; want("the game ended", g["result"] is not None, True); want("the agent moved", len(g["agent"]) > 0, True); want("nothing refused", g["refused"], 0); want("the agent said how it ended", g["said"], True)
    want("summary line", r["end"].get("games"), "1"); want("cycles counted", r["cycles"] > 3, True); want("idle counted", 0 < r["idle"] < r["cycles"], True); want("ack-wait counted", 0 < r["ack"] <= r["idle"], True)
    rep = report([r]); want("the report has the totals", "== TOTALS over 1 run(s), 1 game(s)" in rep, True)
    print("selftest:", "OK" if ok else "FAILED"); return 0 if ok else 1

if __name__ == "__main__":
    a = sys.argv[1:]
    if "--selftest" in a: sys.exit(selftest())
    runs = [x for x in (read_run(p) for p in find(a)) if x]
    print(report(runs) if runs else "no tic-tac-toe logs found")

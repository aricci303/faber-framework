#!/usr/bin/env python3
"""
ttt_minimax.py: were the agent's moves in the tic-tac-toe logs OPTIMAL? Every game is rebuilt from the board's own world lines (`ttt_move game=G player=P cell=C`: the board's record, not the agent's words) and each move of O is judged by a minimax
(a move is optimal if it keeps the game-theoretic value: a draw stays a draw, a win stays a win). It lists the moves that were not, with the position, the cell played, the best cells and the value lost, and says whether they are the known
PITFALL: X on cells 3 and 7 (opposite corners) with O in the centre, where any edge draws and a corner loses to a fork.

  python3 tools/tictactoe/ttt_minimax.py DIR_OR_LOG [...]      # every *.log under the folders (any depth)
  python3 tools/tictactoe/ttt_minimax.py --selftest
"""
import re, sys, glob, os, functools

LINES = [(0, 1, 2), (3, 4, 5), (6, 7, 8), (0, 3, 6), (1, 4, 7), (2, 5, 8), (0, 4, 8), (2, 4, 6)]

def winner(b):
    for a, c, d in LINES:
        if b[a] != '.' and b[a] == b[c] == b[d]: return b[a]
    return None

@functools.lru_cache(None)
def value(b, turn):          # for O: +1 O wins, 0 draw, -1 X wins, with best play from `turn`
    w = winner(b)
    if w == 'O': return 1
    if w == 'X': return -1
    if '.' not in b: return 0
    vs = [value(b[:i] + turn + b[i + 1:], 'X' if turn == 'O' else 'O') for i in range(9) if b[i] == '.']
    return max(vs) if turn == 'O' else min(vs)

def best(b):
    res = {i + 1: value(b[:i] + 'O' + b[i + 1:], 'X') for i in range(9) if b[i] == '.'}
    m = max(res.values()); return [c for c, v in res.items() if v == m], res

def show(b): return " / ".join(b[i:i + 3] for i in (0, 3, 6)).replace('.', '·')

def judge(text):
    """[(game, board before, cell, best cells, value played, value best, is the pitfall)] for the moves of O that were not optimal, and the number of moves of O."""
    games = {}
    for m in re.finditer(r"\[WORLD\] t=\d+ ttt_move game=(\d+) player=(\w) cell=(\d+)", text): games.setdefault(int(m.group(1)), []).append((m.group(2), int(m.group(3))))
    bad = []; total = 0
    for g, moves in games.items():
        b = '.' * 9
        for p, c in moves:
            if p == 'O':
                total += 1; bs, res = best(b)
                if c not in bs:
                    pit = b[2] == 'X' and b[6] == 'X' and b[4] == 'O' and b.count('X') == 2 and b.count('O') == 1
                    bad.append((g, b, c, bs, res[c], max(res.values()), pit))
            b = b[:c - 1] + p + b[c:]
    return bad, total

def selftest():
    # X 3, O 5, X 7: an edge draws, a corner loses; and a game with only optimal moves
    log = "\n".join(f"[WORLD] t=0 ttt_move game=1 player={p} cell={c}" for p, c in (('X', 3), ('O', 5), ('X', 7), ('O', 1)))
    bad, total = judge(log); ok = True
    if total != 2 or len(bad) != 1 or not bad[0][6] or bad[0][4] != -1 or bad[0][5] != 0: ok = False; print("FAILED: the corner pitfall:", bad, total)
    log2 = "\n".join(f"[WORLD] t=0 ttt_move game=1 player={p} cell={c}" for p, c in (('X', 3), ('O', 5), ('X', 7), ('O', 2)))
    bad2, total2 = judge(log2)
    if bad2 or total2 != 2: ok = False; print("FAILED: an edge is optimal:", bad2)
    print("selftest:", "OK" if ok else "FAILED"); return 0 if ok else 1

if __name__ == "__main__":
    a = sys.argv[1:]
    if "--selftest" in a: sys.exit(selftest())
    files = []
    for x in a: files += sorted(glob.glob(os.path.join(x, "**", "*.log"), recursive=True)) if os.path.isdir(x) else [x]
    tot = nbad = pit = 0
    for f in files:
        if not os.path.basename(f).startswith("tictactoe"): continue
        bad, total = judge(open(f, encoding="utf-8", errors="replace").read()); tot += total; nbad += len(bad); pit += sum(1 for x in bad if x[6])
        for g, b, c, bs, v, vb, p in bad: print(f"  {os.path.basename(f)[:40]:40s} game {g}: {show(b)} | O played {c} (value {v:+d}), best {bs} (value {vb:+d}){'  [the pitfall]' if p else ''}")
    print(f"O moves {tot}; not optimal {nbad} ({100 * (tot - nbad) // max(1, tot)}% optimal); the opposite-corners pitfall {pit}")

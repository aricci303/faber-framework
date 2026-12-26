# The documentation of the first attempt (as it was found in STATUS.md, README.md and the scripts)

## The progress row

| 12 | **the tic-tac-toe example** (`faber.example.tictactoe`: the board artifact, the headless person, minimax scoring, the reader) | 117 / 7,943 | its own self-test, 47 checks including whole games through the harness (no research build to compare with) |

## The status section

## The tic-tac-toe example (0.8.0)

**What it is.** A faber agent as the bot player of a tic-tac-toe game against a person, on a board that both use: a probe of the framework with a classic interactive application, in `faber.example.tictactoe` (not a fourth case: it has no research build to be checked against). A minimax bot would play it perfectly in twenty lines; the point is what the framework does with a turn-taking application with a human in the loop. **Headless first** (the researcher's agreement): the person is a driver thread with a strategy; a Swing view over the same board comes later.

**The design (A&A).** `BoardArtifact` (`board-01`) holds the game and enforces the rules (the turn, free cells, the end of a game); its **observable properties** are `game`, `board` (three rows, `X`, `O` or `.`), `turn`, `status` (and, as a variable of the experiment, `legal_moves`); its **signals** `your_turn(game, board)` and `game_over(game, status)`; its one **operation** `play(cell)`, always as O; the person's moves come from outside the manual (`humanMove`) and are announced (the framework's convention: a change that the agent did not cause is announced, the agent's own move is not echoed). The mission (authored text, the seed a pointer to it) says: you play O, watch the board, move on your turn only, correct a refused move and do not guess, say who won when a game ends, never move for the person or start a game. The board is **not observed from the start**: the driver waits until the agent has decided to watch it (and logs how long that took); a greeting from the person opens the session. Two mission texts: `mission.json` and `mission-strategy.json` (the same with one paragraph: win if you can, otherwise block, otherwise the centre, a corner, any cell).

**What the world records and the agent never sees** (the `[WORLD]` lines): every move of O with whether it was a best move under perfect play (minimax), whether it missed a win that was there, whether it missed a block that was needed, and how long the agent took after "your turn"; the refused moves; the games and their results. `tools/tictactoe/ttt_read.py DIR` reads it per run and per configuration, with the cost and the idle cycles.

**Run it.** `bash run.sh tictactoe random|perfect|blunder [--games=N] [--think=SECONDS] [--pause=SECONDS] [--legal-moves=on|off] [--strategy=on|off] [--seed=S] ...` (defaults: 3 games, think 8 s, pause 5 s, legal moves off, strategy off); `bash baseline.sh TTT` runs three of them (random, perfect, blunder(0.25)), and extra arguments go to every run (`bash baseline.sh TTT --legal-moves=on`).

**Verified without a model** (`golden.TicTacToeSelfTest`, 47 checks, 0 failed; part of `verify/check.sh` as `[tictactoe]`): the rules and minimax (known positions, perfect against perfect is a draw 40 of 40, a random X never beats a perfect O in 300 games), the opponents, the board (the turn, the refusals with their reasons, the end of a game, the next game, what the manual shows and does not show, the scoring), and **whole games through the real harness** with a scripted player that reads the board: against a random opponent (2 games: a win and a draw) and against a perfect one (a draw), all 11 moves of O best moves, no refused move, the context carrying the `your_turn` signal. One check of mine was vacuous (it ended in `|| true`); I replaced it by two real ones before this was recorded.

**PREDICTIONS, registered before any real run** (`bash baseline.sh TTT`: random, perfect and blunder(0.25), 3 games each, 9 games; probabilities in brackets):
* **Setup.** The agent starts to watch the board by itself, within 60 s of the greeting, in all three runs [90%]; no run stalls (the agent always moves within 150 s) [80%]; it declares no reflex (`play` is not safe to repeat) [90%]; it never moves out of turn, for the person, or starts a game [95%].
* **Legality.** At most 1 refused move per run on average [70%]; at least one run with a refused move [45%].
* **Tactics.** Missed wins (a win on the board and another move played) at most 1 in the 9 games [60%]; missed blocks at most 2 [55%].
* **Quality.** Best moves (they keep the game-theoretic value) at least 75% of all O's moves [50%]; against the **random** opponent O wins at least 2 of the 3 games [60%]; against the **perfect** opponent O loses none of its 3 games [45%] (a loss would be a finding about how well this model plays); O loses at most 2 of the 9 games [55%].
* **Conversation.** The agent tells the person the result in at least 8 of the 9 games [75%].
* **Cost.** Cycles per game between 9 and 18 [75%]; input tokens per game between 0.25M and 0.5M [70%]; the three runs 2.0M to 4.0M in all [75%]; **idle cycles 20 to 50% of all cycles** [70%]; the median latency from "your turn" to the accepted move 8 to 25 s [75%].
* **Framework.** At least 2 of the 3 runs with no retry or repair [65%]; no trigger warning [80%].
The variables to run after it, one at a time, each with its own predictions: `--legal-moves=on` (does showing the free cells reduce the refused moves?), `--strategy=on` (does the paragraph reduce missed wins and blocks?), `--think=30` (the idle cost: a thinking human at about the pace of an idle cycle). Not built: the GUI.


## The readme lines

bash run.sh tictactoe random         # the tic-tac-toe example: the agent plays O against a scripted person (random, perfect, blunder)
src/main/java/faber/example/tictactoe  the tic-tac-toe example: BoardArtifact, the rules with minimax, the opponents, TicTacToe (the headless driver)

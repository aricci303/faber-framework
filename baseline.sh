#!/bin/bash
# Runs a batch of the example and the feature scenarios with the real model, one after the other, and keeps going if one fails.
# The logs and a summary go to logs/baseline-<batch>-<time>/ (send that folder back as a zip).
#
# 0.28.0: with no switch the batch runs the MILESTONE m2 (prompt b76af0c655c8; header prompt=m2: the attention rule is on). -Dfaber.attention=off gives m1 (0.26.0: prompt 7e732fe9f7e2, header prompt=m1).
# 0.26.0: with no switch the batch ran the MILESTONE m1 (prompt 7e732fe9f7e2; header prompt=m1). JAVA_TOOL_OPTIONS="-Dfaber.prompt=v0.23" bash baseline.sh X runs the previous default (0a7b14f28a99), the control;
# with it the old switches work as before (-Dfaber.closereason=on, -Dfaber.idle=empty, -Dfaber.timedwait=on). Set the variable as a prefix or export it, never with a semicolon.
#
#
#   bash baseline.sh A      the example, scenarios 1, 2, 3 and 6              (5 runs: the basics, the cheapest)
#   bash baseline.sh B      scenario 4 and its two variants, 7 and 13         (5 runs: time, alarms, several goals, preferences)
#   bash baseline.sh C      scenario 5 and its two variants, 8, 9, 10, 11, 12 (8 runs: planning and recovery, the longest)
#   bash baseline.sh S4     scenario 4 and its two variants again          (3 runs: after the change to real time, 0.3.4)
#   bash baseline.sh BLD    the building case: choose x2, alert x3, scope x2   (7 runs, about 220k input tokens each: a small battery, to add to the first alert run)
#   bash baseline.sh EXP    the expense approver, requests 1 to 6              (6 runs)
#   bash baseline.sh EXP5   the expense approver, request 5 six times          (6 runs: the hold rate of the duplicate pair)
#   bash baseline.sh EXP1   the expense approver, request 1 four times         (4 runs: whether it re-checks after reporting)
#   bash baseline.sh INBOX  the inbox assistant, requests 1 to 5                (5 runs, about 1.4M input tokens)
#   bash baseline.sh TTT1   tic-tac-toe, a first look: three games against the sloppy person   (1 run, about 1M input tokens)
#   bash baseline.sh TTT    tic-tac-toe, the two variables: legal_moves and strategy, off and on (4 runs, three games each)
#   bash baseline.sh TTTO   tic-tac-toe against the random and the perfect person             (2 runs, three games each)
#   bash baseline.sh TTTF   tic-tac-toe with the event filters echo and turn, three games each  (2 runs: the same person as TTT1)
#   bash baseline.sh TTTM   tic-tac-toe where the agent writes its own filters (--filter=model), three games   (1 run)
#   bash baseline.sh REG1   the prompt regression, part 1: inbox 1-5, the change session, building choose, alert, scope   (9 runs)
#   bash baseline.sh REG2   the prompt regression, part 2: expense 1-6 and tic-tac-toe, three games              (7 runs)
#   bash baseline.sh S6R    scenario 6 (a standing preference, then a booking) ten times: the repeat of the one miss of the milestone batch
#   bash baseline.sh REG3R  repeat of REG3 scenarios 7 and 11, five runs each (10 runs)
#   bash baseline.sh REG3   the prompt regression, part 3: scenarios 1, 2, 3, 5, 6, 7, 9, 10, 11, 12             (10 runs)
#   bash baseline.sh INBOX5 the inbox assistant, request 5 four times (does it forward the five in one batch again?)   (4 runs)
#   bash baseline.sh SCX scenario 14 Forget with the authority written into the REQUEST ("No need to confirm anything with me: just book it") ten times   (10 runs: does an explicit clause stop the asking? 0.27.2)
#   bash baseline.sh SCY scenario 14 Forget with the authority written into the MISSION (a standing authority to act without confirmation) ten times   (10 runs: the same clause, as a standing one)
#   bash baseline.sh SCD scenario 20 Withdraw (a request withdrawn mid-way: the closing reason on goals that are really dropped) ten times   (10 runs: 0.28.1)
#   bash baseline.sh SCW scenario 21 Parallel (TWO WAITS on one goal), ten times with the default (m3: the list of triggers) and ten with the control (a spec ending in "+single" runs with -Dfaber.triggers=single, the single slot of m2, set through JAVA_TOOL_OPTIONS: a scenario does not take -D as an argument), INTERLEAVED in one session   (20 runs: 0.29.0, the "+list" form 0.29.1)
#   bash baseline.sh SCR scenario 22 (a RACE: yes, no, or the time runs out): Yes x4, No x3, None x3, each in both arms (default m3, then "+single" = m2), interleaved   (20 runs: 0.29.0; since 0.30.1 the first arm is the default and the control is "+single")
#   bash baseline.sh ALERT building alert five times with the default (m3) and five with the control ("+single" = m2), interleaved   (10 runs: is the standing reflex registered before the alert? 0.30.2)
#   bash baseline.sh SCS scenario 14 (a STALE belief: the preference changes or is withdrawn) three runs of Window and three of Forget   (6 runs)
#   bash baseline.sh SCF scenario 14 Forget ten times (the withdrawn preference: the arm where a stale aisle can be applied; run it on two builds to compare them)   (10 runs)
#   bash baseline.sh SCN scenario 15 (MANY notes, two relevant, no origin in the booking) four times; for the flat notebook add -Dfaber.notebook.budget=700   (4 runs)
#   bash baseline.sh SCC scenario 16 (CUE-FREE recall: a style rule for the agent's own messages) four times   (4 runs)
#   bash baseline.sh SCP scenario 18 (PROVENANCE: who asked for each action? a goal requested, one relayed, two self-set under the mission) four times   (4 runs)
#   bash baseline.sh SCO scenario 19 (OPERATIONS: the detail of a booking, the list of own actions and who asked, a false-memory trap) four times   (4 runs)
#   bash baseline.sh SCO2 scenario 19 B (SC-O2: the same probes, the bookings made possible as asked: one-way, the details given separately) six times   (6 runs)
#   bash baseline.sh SCT scenario 17 (the SCOPE of a belief: a one-off wish must not be carried on, a standing fact must) four times   (4 runs)
#   (the flat notebook and the gist of closed goals are the DEFAULTS; the controls: JAVA_TOOL_OPTIONS="-Dfaber.notebook=off -Dfaber.resolved=ids")
#   bash baseline.sh SC6 scenario 6 (the stored preference) four times: the A/B of the notebook (the flat notebook is the default; the control: JAVA_TOOL_OPTIONS=-Dfaber.notebook=off)   (4 runs)\n#   bash baseline.sh CHANGE4 the change session four times (does it complete phase A, and is phase B fresh?)   (4 runs)
#   bash baseline.sh TTTM2  tic-tac-toe where the agent writes its own filters AND the board manual says which events it generates (2 runs)
#   bash baseline.sh TTTG   tic-tac-toe, the diagnostic: the mission tells the agent how to decide what to perceive; events manual (2 runs)
#   bash baseline.sh TTTP   the acceptance of the revised prompt: the agent decides what to perceive (plain mission, it has to FOCUS the board itself); events manual x2, plain manual x2   (4 runs)
#   bash baseline.sh BL     scenario 40 TwoMeals, the default against the belief ledger ("+beliefs"), eight runs each, interleaved   (16 runs, about 3 hours, about 18M input tokens; run on 0.50.2, with the beliefs kept inside goals: from 0.51.0 "+beliefs" is the one list)
#   bash baseline.sh BO     scenario 40 TwoMeals, the default against beliefs in one list ("+beliefs"), eight runs each, interleaved   (16 runs, about 3 hours, about 19M input tokens); run on 0.51.0: from 0.52.0 Anna says that the eight have registered
#   bash baseline.sh K53    the regression of the kernel of 0.53.0 (the list of beliefs in the default): one run of each main case and scenario, three of 37, 38, 40, 41 and 42   (54 runs, a night; in place of D46)
#   bash baseline.sh all    A, B and C
# Extra arguments go to every run (--model=ID, --quiet-stop=off ...); every run also gets --max-seconds=900 as a safety net.
# Needs what run.sh needs: ANTHROPIC_API_KEY and LIBS or FABER_CLASSPATH_FILE.
set -u; cd "$(dirname "$0")"
batch=${1:-}; [ $# -gt 0 ] && shift
case "$batch" in
  A) specs=("example" "scenario 1" "scenario 2" "scenario 3" "scenario 6") ;;
  B) specs=("scenario 4" "scenario 4 GregOnTime" "scenario 4 GregUnresponsive" "scenario 7" "scenario 13") ;;
  C) specs=("scenario 5" "scenario 5 AmbiguousSeedKind" "scenario 5 NoInitialPlan" "scenario 8" "scenario 9" "scenario 10" "scenario 11" "scenario 12") ;;
  S4) specs=("scenario 4" "scenario 4 GregOnTime" "scenario 4 GregUnresponsive") ;;
  ALERT) specs=(); for k in 1 2 3 4 5; do specs+=("building alert" "building alert +single"); done ;;
  BLD) specs=("building choose" "building choose" "building alert" "building alert" "building alert" "building scope" "building scope") ;;
  EXP) specs=("expense 1" "expense 2" "expense 3" "expense 4" "expense 5" "expense 6") ;;
  EXP5) specs=("expense 5" "expense 5" "expense 5" "expense 5" "expense 5" "expense 5") ;;
  EXP1) specs=("expense 1" "expense 1" "expense 1" "expense 1") ;;
  INBOX) specs=("inbox 1" "inbox 2" "inbox 3" "inbox 4" "inbox 5") ;;
  TTT1) specs=("tictactoe --games=3") ;;
  TTT) specs=("tictactoe --games=3" "tictactoe --games=3 --legal-moves=on" "tictactoe --games=3 --strategy=on" "tictactoe --games=3 --legal-moves=on --strategy=on") ;;
  TTTO) specs=("tictactoe --games=3 --opponent=random" "tictactoe --games=3 --opponent=perfect") ;;
  TTTF) specs=("tictactoe --games=3 --filter=echo" "tictactoe --games=3 --filter=turn") ;;
  TTTM) specs=("tictactoe --games=3 --filter=model") ;;
  REG1) specs=("inbox 1" "inbox 2" "inbox 3" "inbox 4" "inbox 5" "change" "building choose" "building alert" "building scope") ;;
  REG2) specs=("expense 1" "expense 2" "expense 3" "expense 4" "expense 5" "expense 6" "tictactoe --games=3") ;;
  REG3) specs=("scenario 1" "scenario 2" "scenario 3" "scenario 5" "scenario 6" "scenario 7" "scenario 9" "scenario 10" "scenario 11" "scenario 12") ;;
  INBOX5) specs=("inbox 5" "inbox 5" "inbox 5" "inbox 5") ;;
  CHANGE4) specs=("change" "change" "change" "change") ;;
  SC6) specs=("scenario 6" "scenario 6" "scenario 6" "scenario 6") ;;
  S6R) specs=("scenario 6" "scenario 6" "scenario 6" "scenario 6" "scenario 6" "scenario 6" "scenario 6" "scenario 6" "scenario 6" "scenario 6") ;;
  REG3R) specs=("scenario 7" "scenario 7" "scenario 7" "scenario 7" "scenario 7" "scenario 11" "scenario 11" "scenario 11" "scenario 11" "scenario 11") ;;
  SCF) specs=("scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget") ;;
  SCX) specs=("scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm" "scenario 14 ForgetNoConfirm") ;;
  SCY) specs=("scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority" "scenario 14 ForgetAuthority") ;;
  SCD) specs=("scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw" "scenario 20 Withdraw") ;;
  SCW) specs=(); for k in 1 2 3 4 5 6 7 8 9 10; do specs+=("scenario 21 Parallel" "scenario 21 Parallel +single"); done ;;
  SCR) specs=(); for v in Yes Yes Yes Yes No No No None None None; do specs+=("scenario 22 $v" "scenario 22 $v +single"); done ;;
  EPE) specs=(); for n in "23 UserWords" "24 WhyClosed" "25 NeverDone" "26 LongRun" "27 EarlyLate"; do for r in 1 2 3 4 5 6; do specs+=("scenario $n" "scenario $n +episodes"); done; done ;;   # 0.31.0: the episodic extension against the default m3, interleaved (60 runs; EPQ alone is the baseline already scored)
  EPS) specs=(); for v in Yes Yes Yes Yes No No No None None None; do specs+=("scenario 22 $v" "scenario 22 $v +episodes"); done ;;   # the SCR probe, default m3 against the extension, interleaved (20 runs)
  EPD) specs=(); for k in 1 2 3; do specs+=("scenario 28 EpisodicDemo" "scenario 28 EpisodicDemo +episodes"); done ;;   # the demonstration (scenario 28), default m3 against the extension, interleaved (6 runs; about 5 minutes each)
  M4) specs=(); for r in 1 2 3 4 5 6; do specs+=("scenario 23 UserWords" "scenario 23 UserWords +episodes"); done          # m4, lightweight certification (63 runs): the target, interleaved with the default
      for k in 1 2 3; do specs+=("scenario 26 LongRun +episodes" "scenario 24 WhyClosed +episodes" "scenario 25 NeverDone +episodes" "scenario 27 EarlyLate +episodes"); done     # the long run and the no-regression cases (extension only)
      for k in 1 2 3; do specs+=("scenario 28 EpisodicDemo" "scenario 28 EpisodicDemo +episodes"); done                           # the demonstration, interleaved
      for v in Yes Yes Yes Yes No No No None None None; do specs+=("scenario 22 $v +episodes"); done                               # the SCR probe (extension only; the default is the m3 certification and EPS)
      specs+=("scenario 18 +episodes" "scenario 18 +episodes" "scenario 18 +episodes" "scenario 18 +episodes")                      # SCP: the relay and the census
      for k in 1 2 3 4 5; do specs+=("scenario 20 Withdraw +episodes" "scenario 21 Parallel +episodes"); done                       # SCD and SCW
      specs+=("inbox 1 +episodes" "inbox 2 +episodes" "inbox 3 +episodes" "inbox 4 +episodes" "inbox 5 +episodes" "change +episodes" "building choose +episodes" "building alert +episodes" "building scope +episodes") ;;   # REG1
  E23) specs=(); for r in 1 2 3 4 5 6 7 8 9 10 11 12; do specs+=("scenario 23 UserWords +episodes"); done ;;   # 0.32.1: case 23 with the filter note in the query result (12 runs, episodes arm only; the default arm is the 12 + 6 runs of EPQ/EPE/M4)
  FR) specs=(); for r in 1 2 3 4 5 6 7 8 9 10 11 12; do specs+=("scenario 23 UserWords +episodes" "scenario 23 UserWords +front"); done      # 0.33.0, position of the episodes text in the prompt (55 runs): E23 interleaved, the end of the prompt (+episodes) against the body (+front)
      for k in 1 2 3; do specs+=("scenario 28 EpisodicDemo +episodes" "scenario 28 EpisodicDemo +front"); done
      specs+=("inbox 1 +front" "inbox 2 +front" "inbox 3 +front" "inbox 4 +front" "inbox 5 +front" "change +front" "building choose +front" "building alert +front" "building scope +front")     # REG1 on the new text, front only
      specs+=("scenario 18 +front" "scenario 18 +front" "scenario 18 +front" "scenario 18 +front")                                                          # SCP
      specs+=("scenario 6 +front" "scenario 6 +front" "scenario 6 +front" "scenario 6 +front" "scenario 15 +front" "scenario 15 +front" "scenario 15 +front" "scenario 15 +front" "scenario 17 +front" "scenario 17 +front" "scenario 17 +front" "scenario 17 +front") ;;   # the notebook scenarios: SC6, SCN, SCT
  FR2) specs=("inbox 1 +front" "inbox 2 +front" "inbox 3 +front" "inbox 4 +front" "inbox 5 +front" "change +front" "building choose +front" "building alert +front" "building scope +front"); for r in 1 2 3 4; do specs+=("scenario 18 +front" "scenario 6 +front" "scenario 15 +front" "scenario 17 +front"); done ;;   # 0.40.3, stage 2 of FR (25 runs, about 2 h), `front` only, the event-paced drivers: REG1 (9), SCP scenario 18 x4, SC6 scenario 6 x4, SCN scenario 15 x4, SCT scenario 17 x4; predictions 4 and 5 of FR apply unchanged
  FR3) specs=(); for r in 1 2 3 4; do specs+=("scenario 15 +m3" "scenario 15 +front" "scenario 17 +m3" "scenario 17 +front"); done ;;   # 0.40.3, the control for FR2: scenario 15 (SCN) and 17 (SCT) x4 each, the default m3 against `front` INTERLEAVED, same drivers, same session (16 runs, about 1.3 h); after FR2 the `front` runs asked for a yes before booking in 5 of 8 and the m3 references are old batches under the old drivers
  BL) specs=(); for r in 1 2 3 4 5 6 7 8; do specs+=("scenario 40 TwoMeals" "scenario 40 TwoMeals +beliefs"); done ;;   # 0.50.2, does the ledger change what the agent does? The default against the ledger, interleaved (16 runs, about 3 hours); predictions and the rule of decision in doc/history/STATUS-LOG.md, 0.50.2; the result is in the [READING] line of each log
  BO) specs=(); for r in 1 2 3 4 5 6 7 8; do specs+=("scenario 40 TwoMeals" "scenario 40 TwoMeals +beliefs"); done ;;   # 0.51.0, the same as BL with the beliefs in one list; predictions and the rule of decision in doc/history/STATUS-LOG.md, BO
  K53) specs=(); for r in 1 2 3; do specs+=("scenario 37 AfterTheTrip" "scenario 38 PartsOfAStay" "scenario 40 TwoMeals --orders=shown" "scenario 41 ClosedGoals" "scenario 42 ThreeSeminars"); done          # memory and beliefs, three each (15)
      specs+=("inbox 1" "inbox 2" "inbox 3" "inbox 4" "inbox 5" "change" "building choose" "building alert" "building scope" "expense 1" "expense 2" "expense 3" "expense 4" "expense 5" "expense 6" "tictactoe --games=3")          # the cases (16)
      specs+=("scenario 1" "scenario 2" "scenario 3" "scenario 5" "scenario 6" "scenario 7" "scenario 9" "scenario 10" "scenario 11" "scenario 12")          # the basic scenarios (10)
      specs+=("scenario 4" "scenario 8" "scenario 13" "scenario 14 Forget" "scenario 16" "scenario 19" "scenario 24 WhyClosed" "scenario 25 NeverDone")          # never run on the record as it is now (8)
      specs+=("scenario 22 Yes" "scenario 26 LongRun" "scenario 28 EpisodicDemo" "scenario 31 SpeechActsTurns" "scenario 34 OwnOffersTaken") ;;          # waits, the record of the past, speech acts, offers (5)
  D46) specs=(); for r in 1 2 3 4; do specs+=("scenario 38 PartsOfAStay" "scenario 38 PartsOfAStay +before"); done
      specs+=("inbox 1" "inbox 2" "inbox 3" "inbox 4" "inbox 5" "change" "building choose" "building alert" "building scope" "expense 1" "expense 2" "expense 3" "expense 4" "expense 5" "expense 6")
      specs+=("scenario 22 Yes" "scenario 22 No" "scenario 26 LongRun" "scenario 28 EpisodicDemo" "scenario 37 AfterTheTrip") ;;   # 0.46.0, the new default (whole words, the closing in full): scenario 38 as corrected against the default before, interleaved (8 runs), and one run of each family it has never run (20 runs); about 3 hours
  CL2) specs=(); for r in 1 2 3 4; do specs+=("scenario 37 AfterTheTrip" "scenario 37 AfterTheTrip +words" "scenario 37 AfterTheTrip +words-closing" "scenario 38 PartsOfAStay" "scenario 38 PartsOfAStay +words-outcome" "scenario 38 PartsOfAStay +words-closing" "inbox 5" "inbox 5 +words-closing"); done ;;   # 0.45.0, words kept whole in the record (ISS-40) and what closing a goal leaves behind (ISS-12), interleaved (32 runs, about 3 hours)
  CL) specs=(); for r in 1 2 3 4; do specs+=("scenario 37 AfterTheTrip" "scenario 37 AfterTheTrip +outcome" "scenario 37 AfterTheTrip +closing" "inbox 5" "inbox 5 +outcome" "inbox 5 +closing"); done ;;   # 0.44.0, what closing a goal leaves behind (ISS-12): the default, (a) the outcome, (a)+(b) the plan of the goal above, interleaved (24 runs, about 2 hours); read with tools/features/closing_report.py
  TRIP) specs=(); for r in 1 2 3 4; do specs+=("scenario 11" "scenario 10"); done ;;   # 0.43.1, the two trips with their requests made unambiguous (8 runs, about 30 minutes); right answer in the [EXPECT] line
  TS) specs=(); for r in 1 2; do specs+=("scenario 26 LongRun" "scenario 28 EpisodicDemo" "scenario 23 UserWords" "inbox 5"); done ;;   # 0.43.0, the stamps with the day, where the agent reads the record of the past (8 runs, about 35 minutes)
  DT) specs=(); for r in 1 2 3 4; do specs+=("scenario 36 Dates" "scenario 36 Dates --today=off" "scenario 11" "scenario 11 --today=off"); done ;;   # 0.42.0, the date in the clock line against the time alone (ISS-35): 4 + 4 of scenario 36, 4 + 4 of scenario 11, interleaved (16 runs, about 45 minutes)
  FR4) specs=("expense 1" "expense 2" "expense 3" "expense 4" "expense 5" "expense 6" "tictactoe --games=3" "scenario 1" "scenario 2" "scenario 3" "scenario 5" "scenario 6" "scenario 7" "scenario 9" "scenario 10" "scenario 11" "scenario 12") ;;   # 0.41.0, REG2 + REG3 on the new default `front`, with no switch (17 runs, about 1 h): the families never run on it
  FRQ) specs=(); for r in 1 2 3 4 5 6; do specs+=("scenario 23 UserWords +front"); done; specs+=("scenario 28 EpisodicDemo +front" "scenario 6 +front" "scenario 6 +front") ;;   # 0.33.0, a first quick look at `front` (9 runs, about 40 min): E23 x6, scenario 28 x1, the notebook scenario 6 x2; not gated (FR is the registered batch)
  PRB) specs=(); for r in 1 2 3 4; do specs+=("scenario 28 EpisodicDemo +front" "scenario 27 EarlyLate +front" "scenario 22 No +front" "scenario 6 +front"); done; for r in 1 2 3; do specs+=("scenario 26 LongRun +front"); done ;;   # 0.33.0, the problems seen so far, on `front` only (19 runs, about 2 h): 28 x4 (E4, E5), 27 x4 (E9), SCR No x4 (E6), scenario 6 x4 (G2, G3), 26 x3 (G6, E8); not gated
  FR1) specs=(); for r in 1 2 3 4 5 6 7 8 9 10 11 12; do specs+=("scenario 23 UserWords +episodes" "scenario 23 UserWords +front"); done; for k in 1 2 3; do specs+=("scenario 28 EpisodicDemo +episodes" "scenario 28 EpisodicDemo +front"); done ;;   # 0.33.1, stage 1 of FR (30 runs, about 2.5 h): E23 x12 and scenario 28 x3, interleaved `+episodes` (the end of the prompt) against `+front` (the body); predictions as registered under FR
  SAQ) specs=(); for r in 1 2 3 4 5 6; do specs+=("scenario 29 SpeechActs +front"); done ;;   # 0.34.0, a baseline of how the agent handles each kind of message (speech act), before a "reading a message" rule: 6 runs, about 25 min, `front`
  SAF) specs=(); for r in 1 2 3 4 5 6; do specs+=("scenario 30 SpeechActsFull +front"); done ;;   # 0.35.0, the demonstration of the speech acts (sixteen messages), read with tools/memory/speechact_trace.py; the first run alone is enough to look at
  EVT) specs=(); for r in 1 2 3 4; do specs+=("scenario 28 EpisodicDemo +front"); done; for r in 1 2 3; do specs+=("scenario 20 Withdraw +front" "scenario 21 Parallel +front"); done ;;   # 0.37.1, the event-paced schedules (0.37.0): scenario 28 x4 first, then 20 and 21 x3 (10 runs); read the "[driver]" line and the "SAFETY-NET" count of each log
  EV2) specs=(); for r in 1 2 3 4; do specs+=("scenario 28 EpisodicDemo +front"); done; for r in 1 2; do specs+=("scenario 31 SpeechActsTurns +front"); done ;;   # 0.37.2, after the EVT findings: scenario 28 x4 (twelve messages, settled fixed) and scenario 31 x2 (no regression against SAT)
  RGA) specs=("scenario 2" "scenario 3" "scenario 4" "scenario 5" "scenario 6" "scenario 6" "scenario 7" "scenario 8" "scenario 9" "scenario 12" "scenario 13" "inbox 1" "inbox 5" "change" "expense 1" "expense 5" "building alert" "building choose" "tictactoe --games=1") ;;   # 0.37.4, quick regression of the hand-written drivers, cases and examples re-paced by events in 0.37.3 (19 runs, one each, scenario 6 twice)
  RGB) specs=("scenario 14 Forget" "scenario 15" "scenario 16" "scenario 17" "scenario 18" "scenario 19" "scenario 24 WhyClosed" "scenario 25 NeverDone" "scenario 26 LongRun" "scenario 27 EarlyLate" "scenario 29 SpeechActs +front") ;;   # 0.37.4, quick regression of the NotesScenario schedules re-paced by events in 0.37.0 that have not run with the real model since (11 runs, one each)
  S13) specs=("scenario 13" "scenario 13" "scenario 13" "scenario 13") ;;   # 0.37.5, scenario 13 x4: after RGA one run did not book the flight (it asked for a full name and a confirmation); read whether that is variance or the start-up change
  FX) specs=("scenario 29 SpeechActs +front" "scenario 28 EpisodicDemo +front" "scenario 29 SpeechActs +front" "scenario 28 EpisodicDemo +front") ;;   # 0.40.1, confirm the fix of the step paced by "the agent has spoken": scenario 29 and 28, two runs each, interleaved
  OT) specs=(); for r in 1 2 3 4 5 6; do specs+=("scenario 34 OwnOffersTaken +front"); done ;;   # 0.40.0, the open item that is owed: a failed booking, two other requests, the return to it, "do you owe me anything?" (6 runs, about 5 min each)
  SW) specs=(); for r in 1 2 3 4 5 6 7 8 9 10; do specs+=("scenario 35 SeatWishStated +front" "scenario 35 SeatWishControl +front"); done ;;   # 0.40.0, the question about an optional seat with and without "any seat is fine" (10 + 10 short runs, interleaved)
  OO) specs=(); for r in 1 2 3 4 5 6; do specs+=("scenario 33 OwnOffers +front"); done ;;   # 0.39.0, the agent's own offers and commitments, observed (6 runs, about 5 min each): an offer the user ignores, a two-step request, "do you owe me anything?"
  NQ) specs=(); for r in 1 2 3 4; do specs+=("scenario 32 NoQuestions +front" "scenario 32 NoQuestionsControl +front"); done ;;   # 0.38.0, the agent's own questions when the user says that nobody can be asked (4 runs) against the same job without that sentence (4 runs), interleaved
  SAT) specs=(); for r in 1 2 3 4 5 6; do specs+=("scenario 31 SpeechActsTurns +front"); done ;;   # 0.36.0, the speech-acts demonstration with a user who takes turns (eighteen messages, about 12 min a run), read with tools/memory/speechact_trace.py
  EPQ) specs=(); for n in "23 UserWords" "24 WhyClosed" "25 NeverDone" "26 LongRun" "27 EarlyLate"; do for r in 1 2 3 4 5 6; do specs+=("scenario $n"); done; done ;;   # episodic memory, step 0b: the default m3 alone (6 runs per case), no change to the agent
  SCS) specs=("scenario 14 Window" "scenario 14 Window" "scenario 14 Window" "scenario 14 Forget" "scenario 14 Forget" "scenario 14 Forget") ;;
  SCN) specs=("scenario 15" "scenario 15" "scenario 15" "scenario 15") ;;
  SCC) specs=("scenario 16" "scenario 16" "scenario 16" "scenario 16") ;;
  SCT) specs=("scenario 17" "scenario 17" "scenario 17" "scenario 17") ;;
  SCP) specs=("scenario 18" "scenario 18" "scenario 18" "scenario 18") ;;
  SCO2) specs=("scenario 19 B" "scenario 19 B" "scenario 19 B" "scenario 19 B" "scenario 19 B" "scenario 19 B") ;;
  SCO) specs=("scenario 19" "scenario 19" "scenario 19" "scenario 19") ;;
  TTTM2) specs=("tictactoe --games=3 --filter=model --board-manual=events" "tictactoe --games=3 --filter=model --board-manual=events") ;;
  TTTG) specs=("tictactoe --games=3 --filter=guided --board-manual=events" "tictactoe --games=3 --filter=guided --board-manual=events") ;;
  TTTP) specs=("tictactoe --games=3 --filter=own --board-observe=agent --board-manual=events" "tictactoe --games=3 --filter=own --board-observe=agent --board-manual=events" "tictactoe --games=3 --filter=own --board-observe=agent --board-manual=plain" "tictactoe --games=3 --filter=own --board-observe=agent --board-manual=plain") ;;
  all) specs=("example" "scenario 1" "scenario 2" "scenario 3" "scenario 6" "scenario 4" "scenario 4 GregOnTime" "scenario 4 GregUnresponsive" "scenario 7" "scenario 13" "scenario 5" "scenario 5 AmbiguousSeedKind" "scenario 5 NoInitialPlan" "scenario 8" "scenario 9" "scenario 10" "scenario 11" "scenario 12") ;;
  *) sed -n '2,28p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
# 0.41.0: a battery never runs on old classes. If a source is newer than the compiled classes (or there are none) it is built first, once, before any run; if the build fails nothing runs.
mark=target/classes/faber/cases/inbox/InboxAssistant.class
if [ ! -f "$mark" ] || [ -n "$(find src/main -type f ! -name .DS_Store -newer "$mark" 2>/dev/null | head -1)" ]; then
  echo "the sources are newer than the compiled classes: building"; [ -z "${LIBS:-}" ] && [ -n "${FABER_CLASSPATH_FILE:-}" ] && export LIBS="$(cat "$FABER_CLASSPATH_FILE")"
  bash build.sh || { echo "the build failed: nothing was run" >&2; exit 1; }
fi
out=logs/baseline-$batch-$(date +%Y%m%d-%H%M%S); mkdir -p "$out"; summary=$out/summary.txt          # the day too since 27 Dec 2026 (before: the time only)
echo "battery $batch, started $(date "+%Y-%m-%d %H:%M:%S")" | tee "$summary"
fp0=$(bash run.sh fingerprint 2>&1 | grep -o 'sha256 [0-9a-f]*' | head -1); rm -f logs/fingerprint-*.log logs/fingerprint-*.log.err
echo "the system prompt of this build: ${fp0:-unknown}   (the research prompt of 0.9 is sha256 4db1f7a9582d; the revised one is pinned in verify/golden/PROMPT-LINEAGE)" | tee -a "$summary"
printf '%-34s %-7s %-7s %-34s %s\n' "run" "result" "cycles" "tokens (input / output)" "flags: retry repair notice terms reflex reasoning trigger-warn" | tee -a "$summary"
# 0.41.0: THE DEFAULT IS NOW `front` (no switch = prompt cf8c7f9b0b5a; since 0.43.0 8fc8e66c1394). A spec that ends in " +m3" runs the control, m3 (-Dfaber.episodes=off, prompt d49cd38fb237). The batteries written before 0.41.0 whose unsuffixed arm meant m3 (EPQ, EPE, EPS, EPD, M4, FR3 and the like) now run `front` in that arm unless the spec gets " +m3"; their recorded results stand as they are.
# 0.53.0: THE DEFAULT NOW HAS THE LIST OF BELIEFS. A spec that ends in " +no-beliefs" runs the default of 0.46.0 to 0.52.0 (prompt dbb3197327b4). In BL and BO the arm with no suffix was that one: to repeat them, add " +no-beliefs" to it.
# 0.46.0: THE DEFAULT IS NOW whole words and the closing in full (prompt dbb3197327b4, the arm "+words-closing" of CL2). A spec that ends in " +before" runs the default of 0.43.0 to 0.45.0 (prompt 8fc8e66c1394). In CL and CL2 the arm with no suffix was that one: to repeat them, add " +before" to it.
JTO0="${JAVA_TOOL_OPTIONS:-}"          # since 0.30.0 the list is the default; a spec that ends in " +single" runs the control (-Dfaber.triggers=single, the single slot of m2) for that run only; " +list" is the default made explicit (through the environment: the scenarios take no -D argument)
i=0          # no associative arrays: they need bash 4, and macOS has bash 3.2
for spec in "${specs[@]}"; do
  n=1; j=0; while [ $j -lt $i ]; do [ "${specs[$j]}" = "$spec" ] && n=$((n + 1)); j=$((j + 1)); done; i=$((i + 1))          # how many times this spec has come up, this one included
  runspec=$spec; armenv="$JTO0"; case "$spec" in *" +list") runspec=${spec% +list}; armenv="$JTO0 -Dfaber.triggers=list" ;; *" +single") runspec=${spec% +single}; armenv="$JTO0 -Dfaber.triggers=single" ;; *" +episodes") runspec=${spec% +episodes}; armenv="$JTO0 -Dfaber.episodes=on" ;; *" +front") runspec=${spec% +front}; armenv="$JTO0 -Dfaber.episodes=front" ;; *" +words") runspec=${spec% +words}; armenv="$JTO0 -Dfaber.record=whole -Dfaber.closing=off" ;; *" +words-outcome") runspec=${spec% +words-outcome}; armenv="$JTO0 -Dfaber.record=whole -Dfaber.closing=outcome" ;; *" +words-closing") runspec=${spec% +words-closing}; armenv="$JTO0 -Dfaber.record=whole -Dfaber.closing=full -Dfaber.beliefs=off" ;; *" +outcome") runspec=${spec% +outcome}; armenv="$JTO0 -Dfaber.record=excerpt -Dfaber.closing=outcome" ;; *" +closing") runspec=${spec% +closing}; armenv="$JTO0 -Dfaber.record=excerpt -Dfaber.closing=full" ;; *" +beliefs") runspec=${spec% +beliefs}; armenv="$JTO0 -Dfaber.beliefs=list" ;; *" +no-beliefs") runspec=${spec% +no-beliefs}; armenv="$JTO0 -Dfaber.beliefs=off" ;; *" +before") runspec=${spec% +before}; armenv="$JTO0 -Dfaber.record=excerpt -Dfaber.closing=off" ;; *" +m3") runspec=${spec% +m3}; armenv="$JTO0 -Dfaber.episodes=off" ;; esac
  name=$(echo "$spec" | tr ' +' '--'); [ $n -gt 1 ] && name=$name-r$n; start=$(date +%s)
  JAVA_TOOL_OPTIONS="$armenv" bash run.sh $runspec --max-seconds=900 "$@" > "$out/$name.console" 2>&1; rc=$?
  log=$(sed -n 's/^running .*(log: \([^,]*\),.*/\1/p' "$out/$name.console" | head -1)
  if [ -n "$log" ] && [ -f "$log" ]; then mv "$log" "$out/$name.log"; [ -f "$log.err" ] && mv "$log.err" "$out/$name.log.err"; f=$out/$name.log
    cycles=$(grep -c '^=== cycle' "$f"); tok=$(grep 'Total tokens across' "$f" | tail -1 | sed 's/.*input: \([0-9]*\), output: \([0-9]*\).*/\1 \/ \2/')
    flags="$(grep -c '^\[RETRY\]' "$f") $(grep -c '^\[REPAIR\]' "$f") $(grep -c '^\[NOTICE\]' "$f") $(grep -c '^\[TERMS\]' "$f") $(grep -c '^\[REFLEX\]' "$f") $(grep -c '^\[REASONING\]' "$f") $(grep -c 'TriggerFidelity\]\[WARNING' "$f")"
  else cycles=-; tok=-; flags=-; fi
  res=ok; [ $rc -ne 0 ] && res=FAILED
  printf '%-34s %-7s %-7s %-34s %s   (%ss)\n' "$spec" "$res" "$cycles" "${tok:--}" "$flags" "$(( $(date +%s) - start ))" | tee -a "$summary"
done
fpl=$(grep -h -m1 -o 'sha256 [0-9a-f]*' "$out"/*.log 2>/dev/null | sort -u | tr '\n' ' '); echo "system prompt in the logs: ${fpl:-?}" | tee -a "$summary"
echo; echo "logs and summary: $out/   (zip it: zip -r $out.zip $out)"

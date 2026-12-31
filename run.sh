#!/bin/bash
# Runs a case with the real model. The dependency jars (org.json, the Anthropic SDK and what it needs) are found, in this order, in:
#   LIBS                        the jars, colon separated
#   FABER_CLASSPATH_FILE        a file that holds them (e.g. the research project's target/classpath.txt)
#   target/classpath.txt        a file that holds them
# The key is the one the SDK reads (ANTHROPIC_API_KEY). The log goes to the console, to logs/<case>-<time>.log and the errors to logs/<case>-<time>.log.err.
#
#   bash run.sh inbox N [more arguments]     the inbox assistant, request N (1 to 5)
#   bash run.sh change [more arguments]      the change session
#   bash run.sh expense N [more arguments]   the expense approver; N is the request of the expense desk, 1 to 6
#   bash run.sh building CELL [more arguments]   the building-support assistant; CELL is choose, alert or scope
#   bash run.sh example [more arguments]     the counter example
#   bash run.sh tictactoe [arguments]        tic-tac-toe: the agent plays O against a scripted person, on a shared board (--games=3 --opponent=sloppy ...)
#   bash run.sh scenario N [variant] [more arguments]   feature scenario N (1 to 42; 14 to 28 are the stress tests of the notes and of provenance: see NotesScenario), e.g.  scenario 5 NoInitialPlan
#   (scenario 40 TwoMeals also takes --orders=shown: the two services show what is ordered)
# more arguments (all optional): --model=ID --max-seconds=N --quiet-stop=off --quiet-cycles=N --quiet-seconds=N
set -e; cd "$(dirname "$0")"
usage() { sed -n '2,16p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
case "${1:-}" in
  inbox)  case "${2:-}" in 1|2|3|4|5) ;; *) echo "inbox takes a request number from 1 to 5" >&2; usage ;; esac; req=$2; shift 2; main=faber.cases.inbox.InboxAssistant; name=inbox-$req; set -- --request=$req "$@" ;;
  change) shift; main=faber.cases.inbox.InboxChange; name=change ;;
  example) shift; main=faber.example.Main; name=example ;;
  fingerprint) shift; main=faber.run.PromptFingerprint; name=fingerprint ;;
  tictactoe) shift; main=faber.example.tictactoe.TicTacToe; name=tictactoe ;;
  expense) case "${2:-}" in 1|2|3|4|5|6) ;; *) echo "expense takes the number of a request: 1 to 6" >&2; usage ;; esac
           req=$2; shift 2; main=faber.cases.expense.ExpenseApprover; name=expense-$req; set -- --request=$req "$@" ;;
  building) case "${2:-}" in choose|alert|scope) ;; *) echo "building takes a cell: choose, alert or scope" >&2; usage ;; esac
            cell=$2; shift 2; main=faber.cases.building.BuildingSupport; name=building-$cell; set -- --cell=$cell "$@" ;;
  scenario) case "${2:-}" in [0-9]|0[0-9]|1[0-9]|2[0-9]|3[0-9]|4[0-2]) ;; *) echo "scenario takes a number from 1 to 42, and optionally a variant (04: GregOnTime GregUnresponsive; 05: AmbiguousSeedKind NoInitialPlan; 14, which needs one: Window Forget; 19: B; 20: Withdraw; 21: Parallel; 22: Yes No None; 23: UserWords; 24: WhyClosed; 25: NeverDone; 26: LongRun; 27: EarlyLate; 28: EpisodicDemo; 29: SpeechActs; 30: SpeechActsFull; 31: SpeechActsTurns; 32: NoQuestions NoQuestionsControl; 33: OwnOffers; 34: OwnOffersTaken; 35: SeatWishStated SeatWishControl; 36: Dates; 37: AfterTheTrip; 38: PartsOfAStay; 39: WorkshopLunch; 40: TwoMeals; 41: ClosedGoals; 42: ThreeSeminars)" >&2; usage ;; esac
            num=$(printf %02d "$((10#$2))"); shift 2; variant=""; case "${1:-}" in ""|--*) ;; *) variant=$1; shift ;; esac
            main=faber.features.Scenario${num}Main${variant}; name=scenario-$num$variant
            [ -f target/classes/$(echo $main | tr . /).class ] || { echo "no such scenario: $main" >&2; usage; } ;;
  *) usage ;;
esac
if [ -z "${LIBS:-}" ]; then
  f=${FABER_CLASSPATH_FILE:-target/classpath.txt}
  [ -f "$f" ] && LIBS=$(cat "$f")
fi
[ -z "${LIBS:-}" ] && { echo "set LIBS (the dependency jars, colon separated) or FABER_CLASSPATH_FILE (a file that holds them): see the head of run.sh" >&2; exit 1; }
export LIBS
[ -f target/classes/faber/cases/inbox/InboxAssistant.class ] || bash build.sh
[ -n "$(find src/main -type f ! -name .DS_Store -newer target/classes/faber/cases/inbox/InboxAssistant.class 2>/dev/null | head -1)" ] && echo "WARNING: the sources are newer than the compiled classes; run  bash build.sh  first to run the current version" >&2
mkdir -p logs; log=logs/$name-$(date +%H%M%S).log
echo "running $main $* (log: $log, errors: $log.err)"
java -cp "target/classes:$LIBS" $main "$@" --tee="$log" 2> "$log.err" || { echo "the run failed; the end of $log.err:" >&2; grep -v "^Picked up" "$log.err" | tail -6 >&2; exit 1; }
echo "done: $log"

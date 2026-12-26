import sys; sys.path.insert(0,'/home/claude/work')
import jedit as J, re
B='/home/claude/work/clean/src/main/java/faber/agent/'
# ============================== AgentArchitecture
p=B+'AgentArchitecture.java'; t=open(p,encoding='utf-8').read()
# 1. the audit layer's state
for needle in ('private CoreTuple previousTuple;','private List<CoreTuple> currentCoreTuples;','private List<WellFormedness.Result> currentWFs;','private List<Coherence.Result> currentCoherences;','private TupleExtractor extractor;','private StageProfile stageProfile;','private List<CoreTuple> tupleTrace;',
               'stageProfile = StageProfile.stage0();','extractor = new TupleExtractor.HeuristicTupleExtractor();','tupleTrace = new ArrayList<>();','previousTuple = null;'):
    t=J.remove_line_containing(t,needle)
t=re.sub(r"\t// One entry per action this cycle committed to \(length 1 for an ordinary single-action cycle\) —\n\t// see PlanResult's and TupleExtractor's own doc comments for why a cycle is no longer\n\t// necessarily one tuple.\n","",t)
# 2. the cycle result without the audit fields
t=J.replace_once(t,'''			List<CoreTuple> coreTuples,
			List<WellFormedness.Result> wfs,
			List<Coherence.Result> coherences,
''','','cycleresult')
t=J.replace_once(t,'currentPlanResult, currentActResult,  currentCoreTuples, currentWFs, currentCoherences, currentLLMCallResult);','currentPlanResult, currentActResult, currentLLMCallResult);','lastcycle')
# 3. doChecks becomes settle(): the essential half of what the extractor did, and nothing else
s,e=J.method_span(t,'doChecks')
settle='''	/**
	 * After the actions: the pending triggers that this cycle's percepts satisfied are resolved, the model's intention changes are applied to the ledgers, and the reflexes are synchronised.
	 * The triggers are checked BEFORE the changes are applied: a trigger must be seen as it stood before this cycle's own update, which usually replaces or closes it.
	 */
	private void settle() {
		checkTriggerFidelity();
		applyIntentionChanges();
		for (PlanResult.IntentionEntry e : currentPlanResult.getIntentionChanges())
			if (e.reasoning != null) intentionLedger.recordReasoning(e.goalId, e.reasoning, reasoningStreak.getOrDefault(e.goalId, 0));
		syncReflexRules();
	}

	/** Every entry of the model's <intention_changes> is adopted or revised in both ledgers, once per cycle, whether or not an action of this cycle cites it. */
	private void applyIntentionChanges() {
		for (PlanResult.IntentionEntry g : currentPlanResult.getIntentionChanges()) {
			if (g.goalId == null) continue;
			goalLedger.registerOrUpdate(g.goalId, g.goalDescription, g.parentGoalId, g.goalKind);
			intentionLedger.registerOrUpdate(g.goalId, g.plan);
			intentionLedger.registerTrigger(g.goalId, g.trigger);
			if (g.status == GoalStatus.ONGOING) intentionLedger.promote(g.goalId, g.plan);
			else intentionLedger.resolveGoal(g.goalId, g.status, g.reason, g.route, g.revisit);
			intentionLedger.setReactivity(g.goalId, g.reactivity);
		}
	}

'''
t=t[:s]+settle+t[e:]
t=J.replace_once(t,'		doChecks();\t\t\n','		settle();\n','call')
# 4. the audit methods
for m in ('checkWellformedness','checkCoherence','trace','combineGoalDescriptionAndPlan','validateCandidates','candidatesBlock','warnUntoldDeclines'): t=J.remove_method(t,m)
# 5. the reflex firing no longer writes an audit tuple
for needle in ('// the firing is an action of the agent, in the trace that the checks','java.util.Set<String> w = new java.util.LinkedHashSet<>(); w.add(r.perceptLine);','tupleTrace.add(new CoreTuple(','[REFLEX-TUPLE]'): t=J.remove_line_containing(t,needle)
# 6. candidates are off in the consolidated line
t=J.remove_line_containing(t,'private final boolean candidatesOn = CandidatesMode.enabled();')
t=J.remove_line_containing(t,'validateCandidates(currentPlanResult);')
t=J.remove_line_containing(t,'if (candidatesOn) { String cb = candidatesBlock();',count=2)
open(p,'w',encoding='utf-8').write(t); print("AgentArchitecture patched")
# ============================== Agent
p=B+'Agent.java'; t=open(p,encoding='utf-8').read()
t=J.remove_line_containing(t,'import faber.agent.formal.PredictiveSufficiencyProtocol;')
s=t.index('\t            System.out.println("*** VALIDATION ***");'); e=t.index('         \t}\n\t\t\tcyclesRun++;',s)
t=t[:s]+'\t            System.out.println("*** END OF CYCLE ***");\n'+t[e:]
s=t.index('        PredictiveSufficiencyProtocol.Score score'); e=t.index('        System.out.println("Total tokens across " + cyclesRun',s)
t=t[:s]+t[e:]
t=J.remove_method(t,'trivialPredictor')
open(p,'w',encoding='utf-8').write(t); print("Agent patched")

import sys,re,os; sys.path.insert(0,'/home/claude/work')
import jedit as J
R='/home/claude/work/clean/src/main/java/'; A=R+'faber/agent/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
# ---- new small classes replacing the mode classes
clock=rd(A+'ClockMode.java').replace('public final class ClockMode','public final class Clock').replace('private ClockMode()','private Clock()')
clock=re.sub(r'\n[^\n]*public static boolean enabled\(\)[^\n]*\n','\n',clock); assert 'enabled' not in clock
wr(A+'Clock.java',clock)
sn=rd(A+'SlipNoticeMode.java'); sr=rd(A+'SlipRepairMode.java')
def body(t,name):
    m=re.search(r'public static String notice\((.*?)\) \{(.*?)\n    \}\n',t,re.S); assert m,name; return m.group(1),m.group(2)
a1,b1=body(sn,'slipNotice'); a2,b2=body(sr,'slipRepair')
wr(A+'Notices.java','''package faber.agent;

/** The two notices the harness gives an agent that put a goal_id inside "parameters" instead of beside "operation_name": what it did, and what the harness did about it. */
public final class Notices {
    private Notices() {}

    /** The action ran as written; the agent is told once, in its next context. */
    public static String slipNotice(%s) {%s
    }

    /** The harness moved the goal_id beside "operation_name" and attributed the action to the goal. */
    public static String slipRepair(%s) {%s
    }
}
'''%(a1,b1,a2,b2))
# ---- AgentArchitecture
p=A+'AgentArchitecture.java'; t=rd(p)
for pat in (r'^\tprivate final boolean (clockOn|reasoningOn|reflexOn|slipRepairOn|slipNoticeOn) = .*\n', r'^\t// The agent\'s local clock \(ClockMode;.*\n', r'^\t// Reasoning may span turns \(ReasoningMode;.*\n', r'^\t// Reflexes \(ReflexMode;.*\n', r'^\t// Duties \(DutiesMode\):.*\n'):
    t,n=re.subn(pat,'',t,flags=re.M); assert n>=1,(pat,n)
t,n=re.subn(r'^\t// Candidates \(CandidatesMode;.*\n','\t// The goals whose reflex fired in the last cycle: the trigger-fidelity check treats their triggers as addressed.\n',t,flags=re.M); assert n==1
for needle in ('private final java.util.Map<String, faber.environment.MissionArtifact.Duty> duties','private final java.util.Set<String> dutyWarned','private int dutyChecks = 0;'): t=J.remove_line_containing(t,needle)
for m in ('seedDuties','checkDutyCoverage'): t=J.remove_method(t,m)
t=re.sub(r'\n\t// ---- Duties\n','\n',t)
t=J.replace_once(t,'if (reflexOn && !currentPercepts.isEmpty() && ReflexMode.settleMillis() > 0) {','if (!currentPercepts.isEmpty()) {','sense')
t=J.replace_once(t,'Thread.sleep(ReflexMode.settleMillis());','Thread.sleep(REFLEX_SETTLE_MS);','sleep')
t=J.unwrap_block(t,'if (slipRepairOn) {')
t=J.replace_once(t,'if (slipNoticeOn && (actTodo.goalId() == null','if ((actTodo.goalId() == null','slipnotice')
t=J.replace_once(t,'if (slipNoticeOn) pendingNotices.add(text);','pendingNotices.add(text);','slipnotice2')
t=J.replace_once(t,'if (!slipNoticeOn || pendingNotices.isEmpty()) return;','if (pendingNotices.isEmpty()) return;','collect')
t=J.replace_once(t,'if (reflexOn && i.trigger != null && i.trigger.reflex != null) {','if (i.trigger != null && i.trigger.reflex != null) {','ongoing')
t=J.unwrap_block(t,'if (reasoningOn) {')
t=J.unwrap_block(t,'if (clockOn) {')
t=J.replace_once(t,"if (clockOn) sb.append(currentClockBlock).append('\\n');","sb.append(currentClockBlock).append('\\n');",'clock1')
t=J.replace_once(t,'if (clockOn) sb.append(currentClockBlock);','sb.append(currentClockBlock);','clock2')
t=J.replace_once(t,'append(clockOn ? stamps.get(pi) : "")','append(stamps.get(pi))','stamps')
t=J.replace_once(t,'append(clockOn && pi < currentPerceptStamps.size() ? currentPerceptStamps.get(pi) : "")','append(pi < currentPerceptStamps.size() ? currentPerceptStamps.get(pi) : "")','stamps2')
t=J.replace_once(t,'if (!reasoningOn || !plan.getActions().isEmpty()) return;','if (!plan.getActions().isEmpty()) return;','valreasoning')
t=J.replace_once(t,'return reflexOn ? reflexEngine().beforePublish(p) : java.util.List.of();','return reflexEngine().beforePublish(p);','reflexesFor')
t=J.remove_line_containing(t,'if (!reflexOn) return;',count=3)
t=t.replace('ReasoningMode.bound()','MAX_REASONING_STEPS').replace('ReflexMode.maxActive()','ReflexEngine.MAX_ACTIVE').replace('SlipRepairMode.notice(','Notices.slipRepair(').replace('SlipNoticeMode.notice(','Notices.slipNotice(').replace('ClockMode.','Clock.')
assert 'Mode.' not in re.sub(r'ObservedViewMode\.','',t), [l for l in t.split('\n') if 'Mode.' in l and 'ObservedViewMode' not in l][:5]
t=J.replace_once(t,'	void init(Workspace workspace) {','	/** The bound of consecutive cycles without an action (steps of reasoning) that a goal accepts. */\n	private static final int MAX_REASONING_STEPS = 8;\n	/** How long the harness waits for the rest of the burst that a percept began (a property update, then a signal), so that a reflex and its notice arrive in one context. */\n	private static final long REFLEX_SETTLE_MS = 50;\n\n	void init(Workspace workspace) {','consts')
wr(p,t)
# ---- ReflexEngine
p=A+'ReflexEngine.java'; t=rd(p)
t=t.replace('ReflexMode.maxActive()','MAX_ACTIVE').replace('ReflexMode.maxFires()','MAX_FIRES').replace('ReflexMode.cooldownMillis()','COOLDOWN_MS')
m=re.search(r'^(public )?(final )?class ReflexEngine[^\n]*\{\n',t,re.M); assert m
t=t[:m.end()]+'    /** At most this many reflexes are active at once, a reflex fires at most MAX_FIRES times in a goal\'s lifetime, and not twice within COOLDOWN_MS. */\n    public static final int MAX_ACTIVE = 8, MAX_FIRES = 20;\n    public static final long COOLDOWN_MS = 1000;\n\n'+t[m.end():]
wr(p,t)
# ---- PlanResult
p=A+'PlanResult.java'; t=rd(p)
t=J.replace_once(t,'ReflexMode.enabled() && t.has("reflex")','t.has("reflex")','reflexparse')
t=J.unwrap_block(t,'if (ReasoningMode.enabled()) {',nth=0)
t=J.unwrap_block(t,'if (ReasoningMode.enabled()) {',nth=0)
t=J.remove_line_containing(t,'if (CandidatesMode.enabled()) { reason = optStr(g, "reason");')
t=J.replace_once(t,'(MentalFlowTerms.on() ? "mental-flow-state" : "state-of-mind")','"mental-flow-state"','termsmsg')
t=re.sub(r'\t\t\t// Only read when a reasoning may span turns: with the mode off.*\n','',t)
t=re.sub(r'\t\t\t// A cycle with no action is allowed in exactly one case: a reasoning may span turns \(ReasoningMode\).*\n','\t\t\t// A cycle with no action is allowed in exactly one case: it advances a step of a reasoning, said on the goal it advances.\n',t)
wr(p,t)
# ---- GoalStatus: the consolidated line has no declined/deferred goals
p=A+'GoalStatus.java'; t=rd(p)
t=J.unwrap_block(t,'if (CandidatesMode.enabled()) {') if False else t
s=t.index('        if (CandidatesMode.enabled()) {'); e=t.index('        throw new IllegalStateException("Unknown goal status',s)
t=t[:s]+t[e:]
t=J.replace_once(t,'(CandidatesMode.enabled() ? "\\"achieved\\", \\"dropped\\", \\"declined\\", \\"deferred\\", and \\"ongoing\\" only to promote a deferred goal" : "\\"achieved\\" and \\"dropped\\"")','"\\"achieved\\" and \\"dropped\\""','gsmsg')
wr(p,t)
# ---- MentalFlowTerms: the consolidated prompt names the state "mental flow state"
wr(A+'MentalFlowTerms.java','''package faber.agent;

/** The words for the agent's narration: the prompt asks for a <mental_flow_state>, the context shows it as MENTAL FLOW STATE, and the parser still reads the older tag <state_of_mind> if the model writes it. */
public final class MentalFlowTerms {
    private MentalFlowTerms() {}
    public static String label() { return "MENTAL FLOW STATE"; }
    public static String phrase() { return "mental flow state"; }
    public static String tag() { return "mental_flow_state"; }
}
''')
# ---- LlmProfiles, SystemPrompt: the v2 implications are now the code
p=A+'LlmProfiles.java'; t=rd(p); t=J.remove_line_containing(t,'if (SystemPrompt.usesV2(p.prompt)) { V2Mode.imply(); MentalFlowTerms.impliedBy(p.prompt); }'); wr(p,t)
p=A+'SystemPrompt.java'; t=rd(p); t=J.remove_line_containing(t,'if (MentalFlowTerms.usedBy(firstId(id))) extra = MentalFlowTerms.adapt(extra);'); wr(p,t)
# ---- Manual: the manuals show the values of signals and the descriptions of outputs
p=R+'faber/environment/Manual.java'; t=rd(p)
t=t.replace('signalValuesShown() && sig.values','sig.values').replace('outputDescriptionsShown() && o.description','o.description')
for m in ('outputDescriptionsShown','signalValuesShown'): t=J.remove_method(t,m)
wr(p,t)
# ---- the scenarios: no duties in a text mission; ProfileParser loses the lines that name the removed modes
p=R+'scenarios/MissionInboxMain.java'; t=rd(p); t=J.remove_line_containing(t,'if (faber.agent.DutiesMode.enabled()) agent.seedDuties('); wr(p,t)
p=R+'scenarios/ProfileParser.java'; t=rd(p)
for needle in ('faber.agent.ClockMode.enabled()','faber.agent.SlipNoticeMode.enabled()','faber.agent.SlipRepairMode.enabled()','faber.agent.ReflexMode.enabled()','faber.agent.DutiesMode.enabled()','faber.agent.V2Mode.IMPLIED','faber.agent.CandidatesMode.enabled()','faber.agent.ReasoningMode.enabled()','faber.agent.MentalFlowTerms.on()','faber.environment.Manual.outputDescriptionsShown()','faber.environment.Manual.signalValuesShown()'):
    t=J.remove_line_containing(t,needle)
wr(p,t)
for f in ('V2Mode','SlipNoticeMode','SlipRepairMode','ClockMode','DutiesMode','ReflexMode','ReasoningMode','CandidatesMode'): os.remove(A+f+'.java')
print("batch 2 applied")

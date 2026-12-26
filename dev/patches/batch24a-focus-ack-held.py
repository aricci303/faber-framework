D='/home/claude/work/x/faber-clean/'; J=D+'src/main/java/faber/agent/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
def one(t,old,new,l):
    assert t.count(old)==1,(l,t.count(old)); return t.replace(old,new)
# 1. PlanResult: WAIT may close a batch of INVOKE / FOCUS / STOP_OBSERVING
p=rd(J+'PlanResult.java')
p=one(p,'boolean onlyInvokesBefore = actions.subList(0, actions.size() - 1).stream().allMatch(a -> a.kind() == ActionKind.INVOKE);','boolean onlyInvokesBefore = actions.subList(0, actions.size() - 1).stream().noneMatch(a -> a.kind() == ActionKind.WAIT);          // before the closing WAIT: INVOKEs, FOCUSes and STOP_OBSERVINGs (the confirmation of a FOCUS is held like the completion of an INVOKE)','pr1')
p=one(p,'"WAIT can be batched only as the LAST action of a batch of INVOKEs: [INVOKE, ..., WAIT] says that, after these operations, you have nothing to do until something new arrives. "\n                    + "It cannot come before another action, nor be batched with a FOCUS or a STOP_OBSERVING: if another action is ready, take it and drop the WAIT; if none is, WAIT alone."','"WAIT can be batched only as the LAST action of a batch: [INVOKE or FOCUS or STOP_OBSERVING, ..., WAIT] says that, after these actions, you have nothing to do until something new arrives. "\n                    + "It cannot come before another action: if another action is ready, take it and drop the WAIT; if none is, WAIT alone."','pr2')
p=one(p,'as the LAST action of a batch of INVOKEs it says that nothing is to be done','as the LAST action of a batch of INVOKEs, FOCUSes and STOP_OBSERVINGs it says that nothing is to be done','pr3')
wr(J+'PlanResult.java',p)
# 2. AgentArchitecture: the confirmation of the agent's own FOCUS / STOP_OBSERVING does not wake it inside a batched WAIT
a=rd(J+'AgentArchitecture.java')
a=one(a,'	private java.util.Set<String> currentActOps = java.util.Set.of();\n','	private java.util.Set<String> currentActOps = java.util.Set.of();\n	/** The artifacts that the last act focused or stopped observing, when it ended in a WAIT: the confirmation of the agent\'s own FOCUS or STOP_OBSERVING (focus_changed, focus_unchanged) is held like the completion of its own operation: delivered with the next event, never waking by itself. */\n	private java.util.Set<String> currentActFocus = java.util.Set.of();\n','a1')
a=one(a,'p -> p.correlationId != null && currentActOps.contains(p.correlationId) && (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_STARTED) && !awaitedByATrigger(p));','p -> (p.correlationId != null && currentActOps.contains(p.correlationId) && (p.type == Percept.Type.OPERATION_COMPLETED || p.type == Percept.Type.OPERATION_STARTED) && !awaitedByATrigger(p)) || (p.type == Percept.Type.FOCUS_CHANGED && p.artifactId != null && currentActFocus.contains(p.artifactId)));','a2')
a=one(a,'		java.util.Set<String> actOps = new java.util.HashSet<>();\n','		java.util.Set<String> actOps = new java.util.HashSet<>(), actFocus = new java.util.HashSet<>();\n','a3')
a=one(a,'			case FOCUS: {\n				String artifactId = content.getString("artifact_id");\n','			case FOCUS: {\n				String artifactId = content.getString("artifact_id"); actFocus.add(artifactId);\n','a4')
a=one(a,'			case STOP_OBSERVING: {\n				String artifactId = content.getString("artifact_id");\n','			case STOP_OBSERVING: {\n				String artifactId = content.getString("artifact_id"); actFocus.add(artifactId);\n','a5')
a=one(a,'		currentActOps = committedToWait ? actOps : java.util.Set.of();\n','		currentActOps = committedToWait ? actOps : java.util.Set.of();\n		currentActFocus = committedToWait ? actFocus : java.util.Set.of();\n','a6')
wr(J+'AgentArchitecture.java',a)
# 3. the prompt: three sentences
s=D+'src/main/resources/faber/agent/system-prompt.md'; t=rd(s)
t=one(t,"action, after INVOKEs only (see WAIT's own shape below), and FOCUS /","action (see WAIT's own shape below), and FOCUS /",'s1')
t=one(t,"WAIT can be batched in one way only: **as the last action of a batch of\nINVOKEs**, [INVOKE, ..., WAIT]. It says that, after these operations, you\nhave nothing to do until something new arrives. Their results still\nreach you, always (operation_completed with its outputs, operation_failed\nwith its reason), but a successful completion does not wake you: you see\nit together with the next event (or after a timeout), whereas a failure\nwakes you at once.","WAIT can be batched in one way only: **as the last action of a batch**,\n[INVOKE or FOCUS or STOP_OBSERVING, ..., WAIT]. It says that, after these\nactions, you have nothing to do until something new arrives. Their results\nstill reach you, always (operation_completed with its outputs,\noperation_failed with its reason, and for a FOCUS or a STOP_OBSERVING its\nconfirmation, focus_changed), but a successful completion or a confirmation\ndoes not wake you: you see it together with the next event (or after a\ntimeout), whereas a failure wakes you at once.",'s2')
t=one(t,"A WAIT can never come\nbefore another action, nor be batched with a FOCUS or a STOP_OBSERVING: if\nanother action is genuinely ready, take it instead of WAIT, and if none\nis, WAIT alone.","A WAIT can never come\nbefore another action: if another action is genuinely ready, take it\ninstead of WAIT, and if none is, WAIT alone.",'s3')
wr(s,t)
print("patched")

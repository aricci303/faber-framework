"""The manual of the expense system without the leftover sentence about stages and feedback (0.7.0). Applied to the clean source and to a research-side copy."""
import os,re,sys
OLD_RET="\"'recorded', and possibly feedback (see further information)\""
NEW_RET="\"'recorded'\""
OLD_INFO=('"The company\'s approval policy is not described here; decisions are judged against it. What a decision returns depends on the stage: "\n'
 '                + "\'recorded\' always; at some stages also \'practice feedback\', which says at once whether the decision matched the policy and quotes the rule; "\n'
 '                + "at others \'flagged by audit\', which appears after a decision was recorded if it violates the policy, quoting the rule. If the result is just "\n'
 '                + "\'recorded\', no feedback is given at this stage; that does not mean the decision was right. Decided expenses cannot be revised. "\n')
NEW_INFO=('"The company\'s approval policy is not described here; decisions are judged against it. A decision returns only \'recorded\', "\n'
 '                + "which does not mean that the decision was right. Decided expenses cannot be revised. "\n')
def edit(path,out=None):
    t=open(path,encoding='utf-8').read()
    assert t.count(OLD_RET)==1,(path,'returns line',t.count(OLD_RET)); assert t.count(OLD_INFO)==1,(path,'further information',t.count(OLD_INFO))
    t=t.replace(OLD_RET,NEW_RET).replace(OLD_INFO,NEW_INFO)
    if out: os.makedirs(os.path.dirname(out),exist_ok=True)
    open(out or path,'w',encoding='utf-8').write(t); print("edited",out or path)
if __name__=='__main__':
    edit('/home/claude/work/clean/src/main/java/faber/cases/expense/ExpenseSystemArtifact.java')
    edit('/home/claude/work/r13/src/main/java/faber/devl/cases/expense/ExpenseSystemArtifact.java','/tmp/trim_research/faber/devl/cases/expense/ExpenseSystemArtifact.java')

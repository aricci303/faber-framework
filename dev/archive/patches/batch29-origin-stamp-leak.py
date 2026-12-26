"""0.16.2: the harness stamp _origin of the flat notebook reached the agent in the operation_started percept (the notebook being observed, the percept is built from the stamped copy of the parameters). Fixed in Artifact.invoke, only when the stamp is present (every other signature stays byte for byte what it was); NotebookScenario6Check now asserts that no context contains the stamp, and was shown to FAIL on the old behaviour."""

J='/home/claude/work/clean/src/main/java/faber/environment/Artifact.java'
t=open(J,encoding='utf-8').read()
old='''        String signature = id + "." + operationName + "(" + params + ")";      
'''
assert t.count(old)==1,t.count(old)
t=t.replace(old,'''        // The harness may pass the artifact a stamp in a COPY of the parameters (the flat notebook's _origin): the agent must not see it in the operation_started percept, which shows the parameters as the agent wrote them.
        // Only when the stamp is there, so that every other signature stays byte for byte what it was.
        JSONObject shown = params; if (params.has("_origin")) { shown = new JSONObject(params.toString()); shown.remove("_origin"); }
        String signature = id + "." + operationName + "(" + shown + ")";      
''')
open(J,'w',encoding='utf-8').write(t)
p='/home/claude/work/ttt/src/golden/NotebookScenario6Check.java'; s=open(p,encoding='utf-8').read()
def one(old,new):
    global s; assert s.count(old)==1,(old[:40],s.count(old)); s=s.replace(old,new)
one('    int calls = 0;\n','    int calls = 0, originLeaks = 0;\n')
one('        calls++; Thread.sleep(200);\n','        calls++; Thread.sleep(200);\n        if (context.contains("_origin")) originLeaks++;          // the harness\'s stamp must never reach the agent, in any percept\n')
one('        if (!c.contentBackWhenRecalled) bad.add("a recalled note was not back in view");','        if (!c.contentBackWhenRecalled) bad.add("a recalled note was not back in view");\n        if (c.originLeaks > 0) bad.add("the harness key _origin reached the agent in " + c.originLeaks + " contexts");')
open(p,'w',encoding='utf-8').write(s)
print("fix and regression assertion written")

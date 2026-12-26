import re,os,glob,shutil
S='/home/claude/work/r13/src/main/java/'; C='/home/claude/work/clean/src/main/java/'; X='/tmp/featres/java/'
HELPERS=['Counter','MessagingArtifact','MonitoringArtifact','FlightBookingArtifact','HotelBookingArtifact','ProvisioningArtifact','ClarificationResponder']
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w',encoding='utf-8').write(t)
def port(t,kind,pkg):
    clean=kind=='clean'
    t=re.sub(r'package [\w.]+;','package '+pkg+';',t,count=1)
    t=t.replace('import faber.agent.LlmProfiles;\n','')
    t=t.replace('\t\tSystem.out.println','\t\tSystem.out.println')
    if clean: t=re.sub(r'[ \t]*System\.setOut\(new java\.io\.PrintStream\(System\.out, true, "UTF-8"\)\);\n','',t)
    t,n=re.subn(r'public static void main\(String\[\] args\) throws Exception \{','public static void main(String[] args) throws Exception { ScenarioDriver.runAndExit(() -> run(args, null)); }\n\n\t/** The same with a scripted model client (a test\'s), or null for the real one. */\n\tpublic static void run(String[] args, LlmClient clientOverride) throws Exception {'+('\n\t\tRunArgs run = RunArgs.parse(args); run.startLog();' if clean else ''),t); assert n==1,('main',n)
    if clean:
        t,n=re.subn(r'faber\.agent\.LlmProfile profile = ProfileParser\.fetchProfile\(args\);\s*\n\s*ProfileParser\.announce\(profile\);','run.announce();',t); assert n==1,('announce',n)
        prof='run.settings()'
    else: prof='profile'
    t,n=re.subn(r'Agent agent = new Agent\("agent-0", profile, (new SeedGoal\(.*?\))\);',lambda m:'SeedGoal seed = '+m.group(1)+';\n        Agent agent = clientOverride == null ? new Agent("agent-0", '+prof+', seed) : new Agent("agent-0", clientOverride, '+prof+', seed);',t,flags=re.S); assert n==1,('agent',n)
    if clean:
        t=t.replace('ScenarioDriver.quietStop(agent, args)','ScenarioDriver.quietStop(agent, run.driverArgs())')
        t=t.replace('RequestClauses.apply(','(')
    imps=['import faber.agent.LlmClient;']
    if clean:
        imps.append('import faber.run.RunArgs;')
        if 'ScenarioDriver' in t: imps.append('import faber.run.ScenarioDriver;')
        if 'EmailArtifact' in t: imps.append('import faber.worlds.EmailArtifact;')
        for h in HELPERS:
            if re.search(r'\b'+h+r'\b',t): imps.append('import faber.features.worlds.'+h+';')
    m=re.search(r'package [\w.]+;\n',t); t=t[:m.end()]+'\n'+'\n'.join(sorted(set(imps)))+'\n'+t[m.end():]
    return t
mains=sorted(glob.glob(S+'scenarios/Scenario[0-9]*Main*.java'))
shutil.rmtree('/tmp/featres',ignore_errors=True)
for f in mains:
    n=os.path.basename(f); t=rd(f)
    wr(C+'faber/features/'+n,port(t,'clean','faber.features')); wr(X+'scenarios/'+n,port(t,'research','scenarios'))
for h in HELPERS:
    t=rd(S+'scenarios/'+h+'.java'); wr(C+'faber/features/worlds/'+h+'.java',re.sub(r'package scenarios;','package faber.features.worlds;',t,count=1))
# the example
t=rd(S+'faber/example/Main.java')
t=re.sub(r'import faber\.agent\.(PlanResult|PlanResult\.ActionKind);\n','',t); t=re.sub(r'import faber\.agent\.formal\.\w+;\n','',t); t=t.replace('import faber.agent.stages.StageProfile;\n','')
t=re.sub(r'import java\.util\.concurrent\.\w+;\n(import java\.util\.concurrent\.\w+(\.\w+)*;\n)*','',t)
wr(C+'faber/example/Main.java',t); shutil.copy(S+'faber/example/SimpleCounter.java',C+'faber/example/SimpleCounter.java')
print(len(mains),"scenario mains ported;",len(HELPERS),"worlds moved; example copied")

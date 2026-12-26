import re,os,glob,sys
sys.path.insert(0,'/home/claude/work'); import jedit as J
C='/home/claude/work/clean/src/main/java'; S='/home/claude/work/r13/src/main/java'
extra=[]
extra+=glob.glob(S+'/scenarios/*.java')+glob.glob(S+'/faber/example/*.java')+glob.glob(S+'/faber/devl/cases/expense/*.java')
clean=[os.path.join(d,f) for d,_,fs in os.walk(C) for f in fs if f.endswith('.java')]
txt={f:open(f,encoding='utf-8').read() for f in clean}
extra_txt="\n".join(open(f,encoding='utf-8').read() for f in extra)
decl=re.compile(r'(?m)^[ \t]*(?:public |private |protected |static |final |synchronized )+[\w<>\[\], .?]+\s+(\w+)\s*\([^;{)]*\)[^;{]*\{')
apply='--apply' in sys.argv
dead=[]
allt="\n".join(txt.values())+"\n"+extra_txt
for f,t in txt.items():
    for m in decl.finditer(t):
        n=m.group(1)
        if n in ('main','run','toString','equals','hashCode','get','close','compareTo','doOperation','init'): continue
        if len(re.findall(r'\b'+n+r'\b',allt))==1: dead.append((f,n))
print(f"methods that occur once in the clean tree AND in every research source still to be ported: {len(dead)}")
for f,n in dead: print(f"  {f[len(C)+1:]:46s} {n}")
if apply:
    for f,n in dead:
        t=open(f,encoding='utf-8').read(); t=J.remove_method(t,re.escape(n)); open(f,'w',encoding='utf-8').write(t)
    print("removed")

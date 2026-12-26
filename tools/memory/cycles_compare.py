"""cycles_compare.py: per batch, cycles, tokens and the cycles that open with nothing new after an acting turn, control against another arm. The pairs are the paths in the list at the bottom: edit them. Written for the attention batches (0.27.0)."""
import re,glob,os,sys,collections
def summ(root):
    rows=[]
    for f in sorted(glob.glob(root+'/**/*.log',recursive=True)):
        t=open(f,encoding='utf-8',errors='replace').read()
        if '*** MIND STATE ***' not in t: continue
        n=len(re.findall(r'(?m)^=== cycle \d+ ===',t))
        m=re.findall(r'Total tokens across \d+ cycles — input: (\d+), output: (\d+)',t)
        i,o=(int(m[-1][0]),int(m[-1][1])) if m else (0,0)
        bodies=re.split(r'(?m)^=== cycle \d+ ===\n',t)[1:]
        nothing=0;timeout=0;afteract=0
        for k,b in enumerate(bodies):
            if k==0: continue
            prev=bodies[k-1]
            pa=re.search(r'\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )',prev,re.S|re.M)
            acts=pa.group(1).strip() if pa else ''
            acted=acts.startswith(('invoke','focus','stop'))
            pr=re.search(r'\[NEW PERCEPTS\]\n(.*?)(?=^\*\*\* |\Z)',b,re.S|re.M)
            p=pr.group(1).strip() if pr else ''
            g=re.search(r'your previous turn began ([\d.]+)( s| min)',b)
            if acted:
                afteract+=1
                if p in('(none)',''): nothing+=1
                if g and g.group(2)==' s' and float(g.group(1))>=29 and acted: timeout+=1
        rows.append((os.path.basename(f),n,i,o,afteract,nothing,timeout))
    return rows
for name,a,b in [('REG1','/tmp/m1logs/logs/baseline-REG1-111402','/home/claude/work/att/logs/logs/baseline-REG1-234254'),('REG3','/tmp/m1logs/logs/baseline-REG3-111419','/home/claude/work/att/logs/logs/baseline-REG3-234304'),('SCP','/tmp/m1logs/logs/baseline-SCP-111604','/home/claude/work/att/logs/logs/baseline-SCP-234323'),('SCS','/tmp/m1logs/logs/baseline-SCS-111637','/home/claude/work/att/logs/logs/baseline-SCS-234406'),('SCF','/tmp/m1logs/logs/baseline-SCF-111709','/home/claude/work/att/logs/logs/baseline-SCF-234352'),('SCO2','/tmp/m1logs/logs/baseline-SCO2-111746','/home/claude/work/att/logs/logs/baseline-SCO2-234423'),('S6R','/tmp/s6r/baseline-S6R-154618','/home/claude/work/att/logs/logs/baseline-S6R-234440')]:
    A=summ(a);B=summ(b)
    def agg(R):
        n=len(R); 
        return n, sum(r[1] for r in R)/max(n,1), sum(r[2] for r in R)/max(n,1), sum(r[3] for r in R)/max(n,1), sum(r[4] for r in R), sum(r[5] for r in R), sum(r[6] for r in R)
    print(name,'control n=%d cyc=%.1f in=%.0f out=%.0f turnsAfterAct=%d nothingNew=%d to30=%d'%agg(A))
    print(name,'attn    n=%d cyc=%.1f in=%.0f out=%.0f turnsAfterAct=%d nothingNew=%d to30=%d'%agg(B))

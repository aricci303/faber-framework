import re, sys, os, glob, collections
root=sys.argv[1]; out=[]
for f in glob.glob(os.path.join(root,"**","*.log"),recursive=True):
    if f.endswith(".err") or "fingerprint" in f: continue
    t=open(f,encoding="utf-8",errors="replace").read()
    if "*** MIND STATE ***" not in t: continue
    era=f.split("real-model/")[-1].split("/")[0]
    for i,body in enumerate(re.split(r"(?m)^=== cycle \d+ ===\n",t)[1:],1):
        m=re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )",body,re.S|re.M)
        if not m or m.group(1).strip()!="wait": continue
        blk=re.search(r"\[ONGOING INTENTIONS\](.*?)(?=\[MENTAL FLOW STATE\]|\Z)",body,re.S)
        goals=re.split(r"(?m)^- goal: ",blk.group(1))[1:] if blk else []
        nm=[g for g in goals if not re.search(r"(?m)^ - kind: maintenance",g)]
        bad=[g.split("\n")[0] for g in nm if not re.search(r"(?m)^ - condition:",g)]
        if nm and bad:
            ms=re.search(r"\[MENTAL FLOW STATE\](.*?)(?=\*\*\* )",body,re.S)
            out.append((era,os.path.basename(f),i,bad,(ms.group(1).strip().replace("\n"," ")[:230] if ms else "")))
for e in out: print(e[0],e[1],"cycle",e[2],e[3]); print("    ",e[4])

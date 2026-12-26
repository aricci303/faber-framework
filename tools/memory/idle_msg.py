import re, sys, os, glob, collections
root=sys.argv[1]; c=collections.Counter()
for f in glob.glob(os.path.join(root,"**","*.log"),recursive=True):
    if f.endswith(".err") or "fingerprint" in f: continue
    t=open(f,encoding="utf-8",errors="replace").read()
    if "*** MIND STATE ***" not in t: continue
    for body in re.split(r"(?m)^=== cycle \d+ ===\n",t)[1:]:
        m=re.search(r"\*\*\* ACTION COMMITTED \*\*\*\n(.*?)(?=^\*\*\* )",body,re.S|re.M)
        if not m: continue
        lone = m.group(1).strip()=="wait"
        pc = body.split("[NEW PERCEPTS]")[1].split("*** MIND STATE ***")[0] if "[NEW PERCEPTS]" in body else ""
        if "message_from_user" in pc:
            c["cycles_with_a_user_message"]+=1
            if lone: c["...and nothing done (lone WAIT)"]+=1
print(dict(c))

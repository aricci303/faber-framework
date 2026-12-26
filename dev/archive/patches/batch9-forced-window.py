#!/usr/bin/env python3
"""Throwaway copies of MissionArtifact with the window between the amendment of the mission and its announcement held open (0.4.3).
   python3 batch9-forced-window.py RESEARCH_MissionArtifact.java CLEAN_MissionArtifact.java OUT_DIR
It writes OUT_DIR/research/faber/environment/MissionArtifact.java and OUT_DIR/clean/faber/environment/MissionArtifact.java, each with
   try { Thread.sleep(Long.getLong("faber.test.announceDelayMs", 0L)); } catch (InterruptedException ignored) { }
in front of every loop that announces the changed properties. The default is 0: nothing changes unless a test sets it.
Then: compile each into its own directory, put it FIRST on the classpath of the build it belongs to, and record the change session with -Dfaber.test.announceDelayMs=3000
(research: add the recordings to verify/golden/change as forced-window-N.txt; clean: compare with verify/compare.py against the whole set). Never deliver these copies."""
import os, sys
ANN = '        for (Object[] u : updates) announceObsPropertyChanged((String) u[0], u[1], u[2]);\n'
DELAY = '        try { Thread.sleep(Long.getLong("faber.test.announceDelayMs", 0L)); } catch (InterruptedException ignored) { }          // TEST ONLY: holds the window between the property change and its announcement open\n'
res, cln, out = sys.argv[1:4]
for src, name in ((res, "research"), (cln, "clean")):
    t = open(src, encoding="utf-8").read(); assert ANN in t, (src, "announce loop not found")
    dst = os.path.join(out, name, "faber", "environment", "MissionArtifact.java"); os.makedirs(os.path.dirname(dst), exist_ok=True)
    open(dst, "w", encoding="utf-8").write(t.replace(ANN, DELAY + ANN)); print(name, "->", dst)

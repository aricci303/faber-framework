The reference of the change session: recordings of the RESEARCH build (R2.40) answering the scripted agent's calls.
 r01.txt ... r17.txt   plain recordings (12 unloaded, 5 under CPU load).
 forced-window-1.txt, forced-window-2.txt   recordings of the research build with the window between the amendment of the mission and its announcement held open
     (a throwaway copy of MissionArtifact with a delay of 3 s there, system property faber.test.announceDelayMs; see dev/patches/batch9-forced-window.py).
Why: when the mission is amended, its properties change first and the changes are announced afterwards (the same in both builds, by design). A context assembled in between shows the new
version and text in the workspace block while the percepts that announce them have not arrived. That window is a few milliseconds, and plain recordings did not catch it in 17 runs; a
check of the clean build hit it once (0.4.3). With the window forced open, the clean build produces exactly the contexts the research build does (14 of 14 against this whole set).

package faber.cases;

import faber.agent.SeedGoal;

/** The seed goal of every case: only a pointer to the mission artifact. All an agent knows of its job is what it reads in the mission (its property, always in view) and in the manuals. */
public final class MissionSeed {
    private MissionSeed() {}
    public static final String ID = "my-mission";
    public static final String TEXT = "Your mission is described in the artifact mission-01: its property mission, always in view.";
    public static SeedGoal goal() { return new SeedGoal(ID, TEXT); }
}

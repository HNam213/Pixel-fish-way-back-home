package io.TranHoaiNam.levels;

/** Map 7 - Endless Tunnel: mini game trong hang toi. */
public final class Level7 extends LevelDefinition {
    private static final FishSpec[] FISH = {
            new FishSpec("anthias", 48f, 5, 6, 18, 185f, true, true),
            new FishSpec("cardinalfish", 44f, 4, 6, 16, 160f, true, true),
            new FishSpec("royal_gramma", 88f, 12, 4, 10, 150f, false, true),
            new FishSpec("squirrelfish", 130f, 24, 2, 7, 138f, false, true)
    };

    @Override public int number() { return 7; }
    @Override public String[] backgroundPaths() { return new String[]{"images/map7/v3/background.png"}; }
    @Override public FishSpec[] fish() { return FISH; }
    @Override public boolean bubbles() { return false; }
    @Override public float worldWidth() { return 60000f; }
    @Override public float worldHeight() { return 720f; }
}

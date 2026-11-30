package io.TranHoaiNam.levels;

/** Man 2: giu 5 loai ca, tang ti le ca vua/lon va bat co che mat nuoc. */
public final class Level2 extends LevelDefinition {
    private static final FishSpec[] FISH = {
        new FishSpec("coastal_chromis", 34f, 3, 11, 27, 156f, true, true),
        new FishSpec("goldstripe_snapper",       38f, 4, 9, 25, 163f, true, true),
        new FishSpec("sergeant_major", 103f, 14, 5, 30, 148f, false, true),
        new FishSpec("spotted_reef_grouper",  155f, 32, 2, 14, 159f, false, true),
        new FishSpec("reef_barracuda",       330f,  0, 1,  4, 180f, false, true)
    };
    @Override public int number() { return 2; }
    @Override public String[] backgroundPaths() {
        return new String[]{"images/chapter1/map2/background.png"};
    }
    @Override public FishSpec[] fish() { return FISH; }
    @Override public boolean waterSurface() { return true; }
    @Override public boolean bubbles() { return true; }
    @Override public boolean flyingCreatures() { return true; }
    @Override public boolean splashes() { return true; }
}

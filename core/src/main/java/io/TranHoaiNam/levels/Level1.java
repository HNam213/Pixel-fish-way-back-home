package io.TranHoaiNam.levels;

/** Man 1: ca nho theo dan, ca vua nhieu, ca lon hiem va Barracuda khong the an. */
public final class Level1 extends LevelDefinition {
    private static final FishSpec[] FISH = {
        // ten anh, size, diem, so luong ban dau, trong so sinh, toc do, theo dan, huong anh goc
        new FishSpec("coastal_chromis", 34f, 3, 12, 36, 155f, true, true),
        new FishSpec("goldstripe_snapper",       38f, 4, 10, 34, 160f, true, true),
        new FishSpec("sergeant_major", 103f, 14, 10, 23, 143f, false, true),
        new FishSpec("spotted_reef_grouper",  155f, 32, 3,  6, 154f, false, true),
        new FishSpec("reef_barracuda",       330f,  0, 1,  1, 173f, false, true)
    };
    @Override public int number() { return 1; }
    @Override public String[] backgroundPaths() {
        return new String[]{"images/chapter1/map1/background.png"};
    }
    @Override public FishSpec[] fish() { return FISH; }
}

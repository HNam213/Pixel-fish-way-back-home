package io.TranHoaiNam.levels;

/** Man 4 - Finale: ranh san ho dem, Player soi sang, sua va tao phat quang. */
public final class Level4 extends LevelDefinition {
    private static final FishSpec[] FISH = {
        new FishSpec("coastal_chromis",34f,3,14,34,158f,true, true),
        new FishSpec("goldstripe_snapper",38f,4,12,33,160f,true, true),
        new FishSpec("sergeant_major",103f,14,8,25,151f,false, true),
        new FishSpec("spotted_reef_grouper",155f,32,3,12,164f,false, true),
        new FishSpec("reef_barracuda",330f,0,1,3,177f,false, true)
    };
    @Override public int number(){return 4;}
    @Override public String[] backgroundPaths(){
        return new String[]{"images/chapter1/map4/background.png"};
    }
    @Override public FishSpec[] fish(){return FISH;}
}

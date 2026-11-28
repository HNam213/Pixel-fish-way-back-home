package io.TranHoaiNam.levels;
/** Coral Paradise. Size tiers are gameplay values, not real fish lengths. */
public final class Level5 extends LevelDefinition {
    private static final FishSpec[] FISH = {
        new FishSpec("trimma_goby",39f,3,15,35,158f,true,true),
        new FishSpec("blue_green_chromis",42f,4,10,31,170f,true,true),
        new FishSpec("clownfish",100f,14,6,20,145f,false,true),
        new FishSpec("sixline_wrasse",108f,16,4,15,185f,false,true),
        new FishSpec("red_lionfish",155f,32,3,8,100f,false,true),
        new FishSpec("coral_grouper",330f,0,1,3,175f,false,true)
    };
    @Override public int number(){return 5;}
    @Override public String[] backgroundPaths(){return new String[]{"images/map5/reef.png"};}
    @Override public FishSpec[] fish(){return FISH;}
    @Override public boolean bubbles(){return true;}
    @Override public float worldWidth(){return 3200f;}
    @Override public float worldHeight(){return 1800f;}
}

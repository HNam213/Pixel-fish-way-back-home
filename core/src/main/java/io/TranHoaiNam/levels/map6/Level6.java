package io.TranHoaiNam.levels.map6;
import io.TranHoaiNam.levels.LevelDefinition;
/** Twilight Reef: moi loai ca co gioi han so luong rieng. */
public final class Level6 extends LevelDefinition {
    private static final FishSpec[] FISH={
        new FishSpec("blue_green_chromis",42f,4,10,22,170f,true,true),
        new FishSpec("cardinalfish",43f,4,8,18,145f,true,true),
        new FishSpec("anthias",48f,5,8,18,180f,true,true),
        new FishSpec("clownfish",100f,14,6,12,145f,false,true),
        new FishSpec("sixline_wrasse",108f,16,5,11,185f,false,true),
        new FishSpec("royal_gramma",105f,15,4,10,155f,false,true),
        new FishSpec("red_lionfish",155f,32,3,6,100f,false,true),
        new FishSpec("squirrelfish",162f,34,2,5,135f,false,true),
        new FishSpec("coral_grouper",330f,0,1,3,175f,false,true)
    };
    @Override public int number(){return 6;}
    @Override public String[] backgroundPaths(){return new String[]{"images/map6/background/reef.png"};}
    @Override public FishSpec[] fish(){return FISH;}
    @Override public boolean bubbles(){return true;}
    @Override public float worldWidth(){return 3200f;}
    @Override public float worldHeight(){return 1800f;}
}

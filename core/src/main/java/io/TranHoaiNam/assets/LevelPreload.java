package io.TranHoaiNam.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.TextureLoader;
import com.badlogic.gdx.graphics.Texture;
import io.TranHoaiNam.levels.LevelDefinition;
import io.TranHoaiNam.levels.Level1;
import io.TranHoaiNam.levels.Level2;
import io.TranHoaiNam.levels.Level4;
import io.TranHoaiNam.levels.Level5;
import io.TranHoaiNam.levels.Level7;
import io.TranHoaiNam.levels.map6.Level6;
import java.util.LinkedHashSet;
import java.util.Set;

/** Đọc/giải mã PNG trên worker của AssetManager; upload texture trên render thread.
 * Chỉ nạp Map được chọn, không giữ cả bảy Map trong VRAM. */
public final class LevelPreload {
    private AssetManager manager;
    private final Set<String> paths = new LinkedHashSet<>();
    public LevelPreload(int level) {
        LevelDefinition config;
        switch(level){
            case 1: case 3: config=new Level1(); break;
            case 2: config=new Level2(); break;
            case 4: config=new Level4(); break;
            case 5: config=new Level5(); break;
            case 6: config=new Level6(); break;
            case 7: config=new Level7(); break;
            default: throw new IllegalArgumentException("Invalid map: "+level);
        }
        if(level==3) add("images/chapter1/map3/background.png");
        else for(String path:config.backgroundPaths()) {
            if(Gdx.files.internal(path).exists()){add(path);break;}
        }
        add("images/ui/Win.png");
        String root=level>=5?"images/player_firefish/":"images/player/";
        if(level<=4 && !Gdx.files.internal(root+"Idle/Idle_sheet.png").exists()) root="player/";
        for(String action:new String[]{"Idle","Swim","Bite","Thrash","Stun"}) add(root+action+"/"+action+"_sheet.png");
        for(LevelDefinition.FishSpec spec:config.fish()) {
            String folder=spec.assetPath();
            String special="images/map6/fish/"+spec.name+"/";
            if(level>=6 && Gdx.files.internal(special+"Swim.png").exists()) folder=special;
            fish(folder,level>=5||spec.isChapterOneFish());
        }
        if(level<=4) add("images/chapter1/rare/golden_reef_fish.png");
        if(config.bubbles()||level==3) add("images/effects/bubble_sheet.png");
        if(config.flyingCreatures()) add("images/effects/dragonfly_sheet.png","images/effects/butterfly_sheet.png");
        if(level==4) add("images/effects/moon_jelly.png");
        if(level==5) add("images/map5/shrimp_glow.png","images/map5/eel.png","images/map5/eel_bite.png","images/map5/anemone.png","images/map5/shrimp.png");
        if(level>=6) add("images/map6/rare/glow.png","images/map6/hazards/jelly.png","images/map6/rare/seahorse.png");
        if(level==6) add("images/map6/effects/whirlpool.png","images/map6/hazards/coral.png","images/map6/hazards/lizardfish.png","images/map6/hazards/lizardfish_bite.png");
        if(level==7){
            String dir="images/map7/v3/";
            add(dir+"shadow_fade.png",dir+"kraken_chase.png",dir+"rock_backing.png");
            for(int i=0;i<16;i++) add(dir+"rock_"+i+".png");
            for(int i=0;i<8;i++) add(dir+"crystal_"+i+".png");
            for(int i=0;i<5;i++) add(dir+"weed_"+i+".png");
            fish("images/chapter1/fish/reef_barracuda/",true);
        }
        manager=new AssetManager();
        for(String path:paths){
            TextureLoader.TextureParameter params=new TextureLoader.TextureParameter();
            params.minFilter=Texture.TextureFilter.Nearest;
            params.magFilter=Texture.TextureFilter.Nearest;
            manager.load(path,Texture.class,params);
        }
    }
    private void fish(String folder,boolean five){
        for(String action:new String[]{"Idle","Swim","Bite","Stun"}) add(folder+action+".png");
        if(five) add(folder+"Thrash.png");
    }
    private void add(String... names){
        // Giữ cơ chế fallback/kiểm tra file gốc của GameAssets và FishManager.
        for(String n:names) if(Gdx.files.internal(n).exists()) paths.add(n);
    }
    /** Một bước mỗi frame; KHÔNG gọi finishLoading() khi chuyển Map. */
    public boolean update(){return manager.update();}
    public float progress(){return manager.getProgress();}
    public GameAssets takeAssets(){
        GameAssets assets=new GameAssets(manager);
        manager=null; // Quyền sở hữu chuyển sang gameplay.
        return assets;
    }
    public void dispose(){if(manager!=null){manager.dispose();manager=null;}}
}

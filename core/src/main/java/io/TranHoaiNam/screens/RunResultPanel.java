package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.config.GameConfig;
import io.TranHoaiNam.managers.RunRecords;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Bảng kết quả phủ lên gameplay, cùng bộ UI với Pause/Choose User. */
final class RunResultPanel {
    enum Action { NONE, REPLAY, MAP, CONTINUE }
    private static final String[] NAMES={"SHALLOW REEF","TROPICAL LAGOON","FISHING VILLAGE","MIDNIGHT COAST","CORAL PARADISE","TWILIGHT REEF","ENDLESS TUNNEL"};
    private final Main game;
    private final int level,score,growth,ms,lives,prey,combos,best;
    private final boolean won,newBest;
    private final String reason;
    private static final Color RECORD_GOLD=new Color(1,.84f,.25f,1);
    private final String mapLabel,scoreLabel,growthLabel,timeLabel,livesLabel,preyLabel,combosLabel,bestLabel;
    private final OceanUi ui=new OceanUi();
    private final FitViewport viewport=new FitViewport(1280,720);
    private final Vector2 mouse=new Vector2();
    private final Texture pixel;
    private final Rectangle panel=r(135,105,1010,510),replay=r(210,534,250,56),map=r(515,534,250,56),next=r(820,534,250,56);
    private final Rectangle scoreCard=r(198,216,300,284),resultsCard=r(520,216,558,284);
    private float time;
    private boolean released;
    private int width=-1,height=-1;
    RunResultPanel(Main game,int level,boolean won,int score,int growth,float seconds,int lives,int prey,int combos,String reason){
        this.game=game;this.level=level;this.won=won;this.score=score;this.growth=growth;
        this.ms=Math.max(0,Math.round(seconds*1000f));this.lives=Math.max(0,lives);this.prey=prey;this.combos=combos;this.reason=reason;
        newBest=game.recordRun(level,won,score,ms,prey,combos,lives);
        best=game.activeProfile()==null?0:RunRecords.best(game.activeProfile().save,level);
        mapLabel="MAP "+level+" - "+NAMES[level-1];scoreLabel=Integer.toString(score);
        growthLabel=growth+" / "+GameConfig.SCORE_TO_WIN;timeLabel=RunRecords.time(ms);
        livesLabel=Integer.toString(this.lives);preyLabel=Integer.toString(prey);combosLabel=Integer.toString(combos);
        bestLabel=best>0?Integer.toString(best):"--";
        Pixmap p=new Pixmap(1,1,Pixmap.Format.RGBA8888);p.setColor(Color.WHITE);p.fill();pixel=new Texture(p);p.dispose();
    }
    private void pointer(){int w=Gdx.graphics.getWidth(),h=Gdx.graphics.getHeight();if(w!=width||h!=height){width=w;height=h;viewport.update(w,h,true);}mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);}
    Action input(float dt){
        time+=Math.min(dt,.05f);pointer();
        // Không dùng cú click ăn cá ở frame thắng để bấm nhầm nút.
        if(!Gdx.input.isButtonPressed(Input.Buttons.LEFT))released=true;
        if(time<.25f)return Action.NONE;
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))return Action.MAP;
        if(Gdx.input.isKeyJustPressed(Input.Keys.R))return Action.REPLAY;
        if(won&&Gdx.input.isKeyJustPressed(Input.Keys.ENTER))return Action.CONTINUE;
        if(!released||!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT))return Action.NONE;
        float dy=OceanUi.bob(time);
        if(OceanUi.hit(replay,mouse,dy))return Action.REPLAY;
        if(OceanUi.hit(map,mouse,dy))return Action.MAP;
        if(won&&OceanUi.hit(next,mouse,dy))return Action.CONTINUE;
        return Action.NONE;
    }
    void continueGame(){
        if(!game.openLevelIntro(level+1))game.openLevelSelect();
    }
    private void line(SpriteBatch b,float x,float y,float w){b.setColor(.30f,.78f,.90f,.50f);b.draw(pixel,x,720-y,w,1);b.setColor(Color.WHITE);}
    private void stat(SpriteBatch b,String name,String val,float y){ui.label(b,name,665,y,22,OceanUi.WHITE,320);ui.label(b,val,930,y,25,OceanUi.CREAM,220);}
    void draw(SpriteBatch b){
        pointer();float dy=OceanUi.bob(time);
        viewport.apply();b.setProjectionMatrix(viewport.getCamera().combined);b.begin();
        b.setColor(.015f,.04f,.09f,.72f);b.draw(pixel,0,0,1280,720);b.setColor(Color.WHITE);
        ui.panel(b,"choose_panel",panel,dy,time);ui.heading(b,won?"STAGE COMPLETE":"GAME OVER",122+dy,620);
        ui.label(b,mapLabel,640,184+dy,26,OceanUi.CREAM,850);
        ui.image(b,won?"card_selected":"card_normal",scoreCard,dy);
        ui.fish(b,level,348,310+dy,210,142,time);
        if(won)ui.image(b,"trophy",215,229+dy,45,45);
        ui.label(b,won?"FINAL SCORE":"RUN SCORE",348,391+dy,24,OceanUi.WHITE,250);
        ui.label(b,scoreLabel,348,466+dy,43,OceanUi.CREAM,245);
        ui.image(b,"audio_panel",resultsCard,dy);
        ui.label(b,newBest?"NEW PERSONAL BEST!":won?"YOUR RESULTS":reason,799,242+dy,24,newBest?RECORD_GOLD:OceanUi.CREAM,510);
        stat(b,"GROWTH",growthLabel,282+dy);line(b,549,301+dy,498);
        stat(b,"TIME PLAYED",timeLabel,320+dy);line(b,549,339+dy,498);
        stat(b,"LIVES LEFT",livesLabel,358+dy);line(b,549,377+dy,498);
        stat(b,"PREY EATEN",preyLabel,396+dy);line(b,549,415+dy,498);
        stat(b,"COMBO REWARDS",combosLabel,434+dy);line(b,549,453+dy,498);
        stat(b,"MAP RECORD",bestLabel,472+dy);
        ui.button(b,replay,won?"REPLAY":"TRY AGAIN","gold",true,mouse,dy);
        ui.button(b,map,"BACK TO MAP","blue",true,mouse,dy);
        if(won)ui.button(b,next,"NEXT MAP","green",true,mouse,dy);
        else ui.label(b,"R: retry   |   ESC: map",945,561+dy,18,OceanUi.WHITE,250);
        b.end();
    }
    void dispose(){ui.dispose();pixel.dispose();}
}

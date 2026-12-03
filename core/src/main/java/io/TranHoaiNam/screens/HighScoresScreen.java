package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import io.TranHoaiNam.managers.RunRecords;
import java.util.ArrayList;
import java.util.List;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Một bảng xếp hạng cục bộ theo tổng kỷ lục các Map. */
public final class HighScoresScreen extends ScreenAdapter {
    private final Main game;
    private final OceanUi ui=new OceanUi();private final MenuArt art=new MenuArt("menu.png");
    private final MenuFishSchools fish=new MenuFishSchools();private final SpriteBatch batch=new SpriteBatch();
    private final FitViewport viewport=new FitViewport(1280,720);private final Vector2 mouse=new Vector2();
    private final Rectangle panel=r(115,156,1050,510),back=r(510,594,260,54);
    private float time;private List<Profile> ranked;
    public HighScoresScreen(Main game){this.game=game;refresh();}
    private long points(Profile p){return RunRecords.total(p.save);}
    private void refresh(){ranked=new ArrayList<>(game.profiles().all());ranked.sort((a,b)->{int c=Long.compare(points(b),points(a));return c!=0?c:a.name.compareToIgnoreCase(b.name);});}
    @Override public void show(){game.setCursorHidden(false);}
    @Override public void render(float delta){
        time+=Math.min(delta,.05f);float dy=OceanUi.bob(time);fish.update(delta);
        mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);
        boolean click=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)||(click&&OceanUi.hit(back,mouse,dy))){game.playMenuBubbleSound();game.openMenu();return;}
        Gdx.gl.glClearColor(0,.06f,.13f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
        art.background(batch);fish.draw(batch);ui.logo(batch,640,7,380);ui.panel(batch,"choose_panel",panel,dy,time);ui.heading(batch,"HIGH SCORES",161+dy,650);
        ui.label(batch,"ALL MAPS - TOTAL SCORE",640,242+dy,27,OceanUi.CREAM,650);
        ui.image(batch,"audio_panel",r(190,278,900,304),dy);
        ui.label(batch,"RANK",258,311+dy,18,OceanUi.CREAM,100);ui.label(batch,"PLAYER",476,311+dy,18,OceanUi.CREAM,300);
        ui.label(batch,"TOTAL SCORE",736,311+dy,18,OceanUi.CREAM,180);ui.label(batch,"MAP RECORDS",966,311+dy,18,OceanUi.CREAM,190);
        if(ranked.isEmpty())ui.label(batch,"No player profiles yet.",640,413+dy,28,OceanUi.WHITE,770);
        int rank=0;
        for(int i=0;i<ranked.size();i++){
            Profile p=ranked.get(i);float y=333+i*62;
            if(i==0||points(p)!=points(ranked.get(i-1)))rank=i+1;
            art.rect(batch,209,720-y-58-dy,862,58,p==game.activeProfile()?new Color(.08f,.48f,.57f,.48f):new Color(.04f,.15f,.24f,.65f));
            art.rect(batch,209,720-y-58-dy,862,1,new Color(.30f,.78f,.9f,.55f));
            if(rank==1&&points(p)>0)ui.image(batch,"trophy",226,y+9+dy,35,35);
            ui.label(batch,Integer.toString(rank),280,y+29+dy,23,OceanUi.CREAM,45);
            ui.label(batch,p.name,475,y+29+dy,24,OceanUi.WHITE,280);
            ui.label(batch,Long.toString(points(p)),736,y+29+dy,28,OceanUi.CREAM,175);
            ui.label(batch,Integer.toString(RunRecords.mapsWithRecord(p.save)),966,y+29+dy,23,OceanUi.WHITE,180);
        }
        Profile me=game.activeProfile();String own=me==null?"--":Long.toString(points(me));
        ui.label(batch,"YOUR TOTAL: "+own+"    |    Best winning score per map",640,552+dy,18,OceanUi.CREAM,850);
        ui.button(batch,back,"BACK","blue",true,mouse,dy);batch.end();
    }
    @Override public void resize(int w,int h){viewport.update(w,h,true);}
    @Override public void dispose(){fish.dispose();art.dispose();ui.dispose();batch.dispose();}
}

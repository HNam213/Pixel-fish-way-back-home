package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;

import static io.TranHoaiNam.screens.OceanUi.r;

/** Overlay dung chung 7 map; khong doi screen khi chinh audio. */
final class PauseMenu {
    enum Action { NONE, RESUME, RESTART, MAP }
    private final OceanUi ui = new OceanUi();
    private final FitViewport viewport = new FitViewport(1280,720);
    private final Texture pixel;
    private final Vector2 mouse = new Vector2();
    private final Rectangle panel=r(168,132,944,476);
    private final Rectangle resume=r(226,252,340,58), restart=r(226,330,340,58), map=r(226,408,340,58);
    private final Rectangle audio=r(604,226,448,311);
    private final Rectangle music=r(624,282,194,48), sfx=r(838,282,194,48);
    private final Rectangle master=r(624,345,408,48);
    private final Rectangle minus=r(625,455,65,48), plus=r(967,455,65,48), volume=r(700,455,257,48);
    private float time;
    private boolean dragging;
    private int width=-1,height=-1;

    PauseMenu(){
        Pixmap p=new Pixmap(1,1,Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE);p.fill();pixel=new Texture(p);p.dispose();
    }
    private void updateMouse(){
        int w=Gdx.graphics.getWidth(),h=Gdx.graphics.getHeight();
        if(w!=width||h!=height){width=w;height=h;viewport.update(w,h,true);}
        mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);
    }
    private boolean hit(Rectangle r){return OceanUi.hit(r,mouse,OceanUi.bob(time));}
    void reset(){time=0;dragging=false;}
    Action input(Main game,float dt){
        time+=Math.min(dt,.05f);updateMouse();
        if(Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)){
            if(hit(resume)){game.playMenuBubbleSound();return Action.RESUME;}
            if(hit(restart)){game.playMenuBubbleSound();return Action.RESTART;}
            if(hit(map)){game.playMenuBubbleSound();return Action.MAP;}
            if(hit(music))game.setMusicEnabled(!game.musicEnabled());
            else if(hit(sfx))game.setSfxEnabled(!game.sfxEnabled());
            else if(hit(master))game.setMasterSoundEnabled(!game.masterSoundEnabled());
            else if(hit(minus))game.setMasterVolume(game.masterVolume()-.10f);
            else if(hit(plus))game.setMasterVolume(game.masterVolume()+.10f);
            else if(hit(volume))dragging=true;
        }
        if(!Gdx.input.isButtonPressed(Input.Buttons.LEFT))dragging=false;
        if(dragging)game.setMasterVolume(MathUtils.clamp((mouse.x-volume.x)/volume.width,0,1));
        return Action.NONE;
    }
    // Ve sau khi HUD batch.end(); viewport rieng, khong lam thay doi camera gameplay.
    void draw(SpriteBatch b,Main game){
        updateMouse();float dy=OceanUi.bob(time);
        viewport.apply();b.setProjectionMatrix(viewport.getCamera().combined);b.begin();
        b.setColor(0,.035f,.075f,.66f);b.draw(pixel,0,0,1280,720);b.setColor(Color.WHITE);
        ui.panel(b,"choose_panel",panel,dy,time);ui.heading(b,"PAUSED",151+dy,480);
        ui.label(b,"TAKE YOUR TIME",396,220+dy,23,OceanUi.CREAM,335);
        ui.button(b,resume,"RESUME","green",true,mouse,dy);
        ui.button(b,restart,"RESTART","gold",true,mouse,dy);
        ui.button(b,map,"BACK TO MAP","blue",true,mouse,dy);
        ui.label(b,"ESC: resume",396,509+dy,21,OceanUi.WHITE,320);
        ui.image(b,"audio_panel",audio,dy);
        ui.label(b,"AUDIO",828,251+dy,26,OceanUi.CREAM,390);
        ui.button(b,music,"MUSIC: "+(game.musicEnabled()?"ON":"OFF"),game.musicEnabled()?"green":"red",true,mouse,dy);
        ui.button(b,sfx,"SFX: "+(game.sfxEnabled()?"ON":"OFF"),game.sfxEnabled()?"green":"red",true,mouse,dy);
        ui.button(b,master,"MASTER SOUND: "+(game.masterSoundEnabled()?"ON":"OFF"),game.masterSoundEnabled()?"green":"red",true,mouse,dy);
        ui.label(b,"MASTER VOLUME",828,426+dy,23,OceanUi.WHITE,390);
        ui.button(b,minus,"-","blue",game.masterVolume()>0,mouse,dy);
        ui.button(b,plus,"+","blue",game.masterVolume()<1,mouse,dy);
        ui.image(b,"input",volume,dy);
        b.setColor(.13f,.75f,.9f,.45f);
        b.draw(pixel,volume.x+9,720-volume.y-dy-volume.height+9,(volume.width-18)*game.masterVolume(),volume.height-18);
        b.setColor(Color.WHITE);
        ui.label(b,Math.round(game.masterVolume()*100)+"%",828,479+dy,25,OceanUi.CREAM,225);
        b.end();
    }
    void dispose(){ui.dispose();pixel.dispose();}
}

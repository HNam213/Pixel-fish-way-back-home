package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;

/** Menu gọn, tái sử dụng bộ tài nguyên pixel art và hiệu ứng cá hiện có. */
public class MenuScreen extends ScreenAdapter {
    private final Main game;
    private final MenuArt art=new MenuArt("menu.png");
    private final MenuFishSchools fishes=new MenuFishSchools();
    private final SpriteBatch batch=new SpriteBatch();
    private final BitmapFont font=new BitmapFont(), title=new BitmapFont(), small=new BitmapFont();
    private final FitViewport viewport=new FitViewport(1280,720);
    private final Vector2 mouse=new Vector2();
    private final String[] labels={"NEW GAME","CONTINUE","HIGH SCORES","OPTIONS","EXIT"};
    private final Rectangle[] buttons=new Rectangle[labels.length];
    private final Rectangle credits=new Rectangle(48,35,155,48), user=new Rectangle(985,35,247,48);
    private final Rectangle yes=new Rectangle(408,224,195,56), no=new Rectangle(677,224,195,56);
    private final Rectangle close=new Rectangle(540,102,200,46);
    private enum Dialog { NONE, NEW_GAME, SCORES, CREDITS }
    private Dialog dialog=Dialog.NONE;
    private float time;

    public MenuScreen(Main game){
        this.game=game;
        font.getData().setScale(2.05f);title.getData().setScale(4.1f);small.getData().setScale(1.45f);
        for(int i=0;i<buttons.length;i++)buttons[i]=new Rectangle(450,468-i*88,380,74);
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    @Override public void show(){Gdx.input.setCursorCatched(false);}
    private boolean hit(Rectangle r){return r.contains(mouse);}
    @Override public void render(float delta){
        time+=Math.min(delta,.05f);fishes.update(delta);
        mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);
        boolean click=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean esc=Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE);
        if(dialog==Dialog.NEW_GAME){
            if(click&&hit(yes)){game.playMenuBubbleSound();game.newGame();return;}
            if(esc||(click&&hit(no)))dialog=Dialog.NONE;
        }else if(dialog!=Dialog.NONE){
            if(esc||(click&&hit(close)))dialog=Dialog.NONE;
        }else{
            if(esc){Gdx.app.exit();return;}
            if(click){
                if(hit(user)){game.playMenuBubbleSound();game.openProfiles();return;}
                if(hit(credits))dialog=Dialog.CREDITS;
                else for(int i=0;i<buttons.length;i++){
                    if(!hit(buttons[i]))continue;
                    if(i==1&&!game.hasSave())break;
                    game.playMenuBubbleSound();
                    switch(i){
                        case 0: if(game.hasSave())dialog=Dialog.NEW_GAME;else{game.newGame();return;}break;
                        case 1: game.continueGame();return;
                        case 2: dialog=Dialog.SCORES;break;
                        case 3: game.openSettings();return;
                        case 4: Gdx.app.exit();return;
                        default: break;
                    }break;
                }
            }
        }
        Gdx.gl.glClearColor(0,.08f,.16f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
        art.background(batch);fishes.draw(batch);
        art.centered(batch,title,"PIXEL FISH",640,661);
        art.centered(batch,font,"WAY BACK HOME",640,593);
        for(int i=0;i<buttons.length;i++)art.leafButton(batch,font,buttons[i],labels[i],i!=1||game.hasSave(),dialog==Dialog.NONE&&hit(buttons[i]),time,i);
        art.button(batch,small,credits,"CREDITS",true,dialog==Dialog.NONE&&hit(credits));
        art.button(batch,small,user,"SWITCH USER",true,dialog==Dialog.NONE&&hit(user));
        small.draw(batch,"PLAYER: "+game.activePlayerName(),985,110);
        if(dialog!=Dialog.NONE)drawDialog();
        batch.end();
    }
    private void panel(float x,float y,float w,float h){
        art.rect(batch,0,0,1280,720,new Color(.01f,.04f,.07f,.82f));
        art.rect(batch,x-5,y-5,w+10,h+10,new Color(.62f,.45f,.23f,1));
        art.rect(batch,x,y,w,h,new Color(.035f,.17f,.23f,.99f));
    }
    private void drawDialog(){
        if(dialog==Dialog.NEW_GAME){
            panel(325,190,630,330);
            art.centered(batch,font,"NEW GAME?",640,475);
            art.centered(batch,small,"Only the selected user's progress will reset.",640,416);
            art.centered(batch,small,"Personal best scores are kept.",640,378);
            art.centered(batch,small,"Start again from Level 1?",640,340);
            art.button(batch,small,yes,"CONFIRM",true,hit(yes));
            art.button(batch,small,no,"CANCEL",true,hit(no));
        }else{
            panel(330,80,620,560);
            art.centered(batch,font,dialog==Dialog.SCORES?"HIGH SCORES":"CREDITS",640,606);
            if(dialog==Dialog.SCORES){
                art.centered(batch,small,game.activePlayerName()+" - PERSONAL BEST",640,557);
                int total=0;
                for(int i=1;i<=7;i++){
                    int score=game.bestScore(i);total+=score;
                    small.draw(batch,"MAP "+i,435,514-(i-1)*43);
                    small.draw(batch,score==0?"--":Integer.toString(score),755,514-(i-1)*43);
                }
                art.centered(batch,font,"TOTAL: "+total,640,191);
            }else{
                art.centered(batch,font,"WAY BACK HOME",640,487);
                art.centered(batch,small,"A Java / LibGDX underwater adventure",640,421);
                art.centered(batch,small,"Created by the Way Back Home project",640,360);
            }
            art.button(batch,small,close,"BACK",true,hit(close));
        }
    }
    @Override public void resize(int w,int h){viewport.update(w,h,true);}
    @Override public void dispose(){fishes.dispose();art.dispose();batch.dispose();font.dispose();title.dispose();small.dispose();}
}

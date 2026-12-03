package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.assets.MenuTextures;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Menu dùng chung tài nguyên biển, hoạt ảnh nổi và hồ sơ riêng từng người chơi. */
public final class MenuScreen extends ScreenAdapter {
    private final Main game;
    private final MenuArt art=new MenuArt("menu.png");
    private final MenuFishSchools fish=new MenuFishSchools();
    private final OceanUi ui=new OceanUi();
    private final SpriteBatch batch=new SpriteBatch();
    private final FitViewport viewport=new FitViewport(1280,720);
    private final Vector2 mouse=new Vector2();
    private final Rectangle panel=r(340,182,600,488);
    private final Rectangle[] buttons={r(470,281,340,62),r(470,350,340,62),r(470,419,340,62),r(470,488,340,62),r(470,557,340,62)};
    private final String[] labels={"NEW GAME","CONTINUE","HIGH SCORES","OPTIONS","EXIT"};
    private final Rectangle switchUser=r(966,601,250,59),yes=r(420,451,200,64),no=r(660,451,200,64);
    private final Rectangle statistics=r(966,435,250,59),achievements=r(966,513,250,59);
    // Cuốn sổ nổi ở góc trái; dùng ảnh thu nhỏ của bìa đã duyệt.
    private final Texture journalCover=MenuTextures.get(Gdx.files.internal("images/journal/menu_book.png"));
    private final Rectangle journal=r(126,496,126,160);
    private float journalBob;
    private float time,dy;
    private int modal; // 0: menu, 1: xác nhận new game.
    public MenuScreen(Main game){this.game=game;resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());}
    @Override public void show(){Gdx.input.setCursorCatched(false);}
    private boolean hit(Rectangle rect){return OceanUi.hit(rect,mouse,dy);}
    private boolean hitJournal(){return OceanUi.hit(journal,mouse,journalBob);}
    private void drawJournal(){
        // Tọa độ vẽ và vùng click dùng cùng độ lệch; chỉ sáng nhẹ khi rê chuột.
        if(hitJournal()) batch.setColor(Color.WHITE);
        else batch.setColor(.92f,.92f,.92f,1f);
        batch.draw(journalCover,Math.round(journal.x),Math.round(720f-journal.y-journalBob-journal.height),
            journal.width,journal.height);
        batch.setColor(Color.WHITE);
    }
    @Override public void render(float delta){
        time+=Math.min(delta,.05f);dy=OceanUi.bob(time);
        journalBob=Math.round(MathUtils.sin(time*1.55f+1.1f)*7f);
        fish.update(delta);mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)){if(modal!=0)modal=0;else{game.openProfiles();return;}}
        if(Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)){
            if(modal==1){if(hit(yes)){game.newGame();return;}else if(hit(no))modal=0;}
            else if(hitJournal()){game.playMenuBubbleSound();game.openJournal();return;}
            else if(hit(statistics)){game.playMenuBubbleSound();game.openStatistics();return;}
            else if(hit(achievements)){game.playMenuBubbleSound();game.openAchievements();return;}
            else if(hit(switchUser)){game.openProfiles();return;}
            else for(int i=0;i<buttons.length;i++)if(hit(buttons[i])){
                if(i==1&&!game.hasSave())break;game.playMenuBubbleSound();
                switch(i){case 0:if(game.hasSave())modal=1;else{game.newGame();return;}break;case 1:game.continueGame();return;case 2:game.openHighScores();return;case 3:game.openSettings();return;case 4:Gdx.app.exit();return;default:break;}
                break;
            }
        }
        Gdx.gl.glClearColor(0,.06f,.13f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
        art.background(batch);fish.draw(batch);ui.logo(batch,640,8,490);
        if(modal==0){
            ui.panel(batch,"menu_panel",panel,dy,time);Profile p=game.activeProfile();
            ui.label(batch,"WELCOME, "+(p==null?"PLAYER":p.name),640,246+dy,27,OceanUi.CREAM,490);
            for(int i=0;i<buttons.length;i++)ui.button(batch,buttons[i],labels[i],i==0?"gold":i==1?"green":"blue",i!=1||game.hasSave(),mouse,dy);
            drawJournal();
            ui.label(batch,"YOUR JOURNEY",1091,403+dy,21,OceanUi.CREAM,240);
            ui.button(batch,statistics,"STATISTICS","blue",true,mouse,dy);
            ui.button(batch,achievements,"ACHIEVEMENTS","gold",true,mouse,dy);
            ui.button(batch,switchUser,"SWITCH USER","blue",true,mouse,dy);
        }else{
            ui.panel(batch,"name_panel",r(268,190,744,458),dy,time);
            if(modal==1){ui.label(batch,"NEW GAME?",640,278+dy,36,OceanUi.CREAM,600);ui.label(batch,"Reset progress for this user only?",640,345+dy,26,OceanUi.WHITE,650);ui.label(batch,"Cleared maps: "+game.highestCleared(),640,397+dy,24,OceanUi.WHITE,600);ui.button(batch,yes,"CONFIRM","gold",true,mouse,dy);ui.button(batch,no,"CANCEL","blue",true,mouse,dy);}
        }
        batch.end();
    }
    @Override public void resize(int w,int h){viewport.update(w,h,true);}
    @Override public void dispose(){fish.dispose();art.dispose();ui.dispose();batch.dispose();}
}

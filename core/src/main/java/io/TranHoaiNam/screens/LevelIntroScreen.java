package io.TranHoaiNam.screens;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import java.util.HashMap;
import java.util.Map;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.assets.LevelPreload;
import io.TranHoaiNam.assets.MenuTextures;
import io.TranHoaiNam.config.GameConfig;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Hướng dẫn có minh họa từ sprite thật; preload màn chơi ngay từ lúc mở intro để giảm khựng khi bấm PLAY. */
public final class LevelIntroScreen extends ScreenAdapter {
    private static final String[] TITLES={"SHALLOW REEF","TROPICAL LAGOON","FISHING VILLAGE","MIDNIGHT COAST","CORAL PARADISE","TWILIGHT REEF","ENDLESS TUNNEL"};
    private static final String[][] TIPS={
        {"EAT SMALLER FISH|Avoid larger predators.","LEFT CLICK - DASH|Burst forward to escape or catch prey.","COMBO x2|Eat 4 fish within 4 seconds."},
        {"MIDDLE CLICK - JUMP|Hold near the surface, then release.","CATCH INSECTS|Jump out of the water to eat them.","AVOID BUBBLES|They temporarily stun your fish."},
        {"WATCH THE HOOKS|Getting caught can drag you upward.","BEAT THE CLOCK|Grow before 180 seconds run out.","RARE GOLDEN FISH|Catch it for a large score bonus."},
        {"FIND THE LIGHT|Your glow lights the dark reef.","AVOID JELLYFISH|Touching one will stun your fish."},
        {"RIGHT CLICK - SUCTION|Hold to pull smaller prey inward.","WATCH FOR MORAY EELS|Some hide inside reef caves.","STRONG CURRENTS|Shifting flows can push you off course."},
        {"WHIRLPOOLS TURN YOU|Currents can change your direction.","REEF AMBUSH|Watch for fish hiding in the coral.","PANIC SCHOOLS|Nearby fish scatter in all directions."},
        {"KELP SLOWS YOU|Swimming through kelp slows you down.","CRYSTALS BLOCK THE PATH|Swim around solid crystal obstacles.","ESCAPE THE KRAKEN|Keep moving to escape the Kraken."}
    };

    private final Main game;
    private final int level;
    private final MenuArt art = new MenuArt("menu.png");
    private final MenuFishSchools schools = new MenuFishSchools();
    private final OceanUi ui = new OceanUi();
    private final SpriteBatch batch = new SpriteBatch();
    private final FitViewport viewport = new FitViewport(1280, 720);
    private final Vector2 mouse = new Vector2();
    private final Texture[] icons;
    private final Map<String,Texture> newArt = new HashMap<>();
    private final GlyphLayout newLayout = new GlyphLayout();
    private final Rectangle newBack = r(210,590,260,55), newPlay = r(810,590,260,55);
    private Screen prepared;
    private LevelPreload preload;
    private boolean failed, playRequested;
    private int frames;
    private long loadStarted;
    private float time;

    public LevelIntroScreen(Main game,int level){
        this.game=game;
        this.level=level;
        icons=new Texture[TIPS[level-1].length];
        for(int i=0;i<icons.length;i++){
            icons[i]=MenuTextures.get(Gdx.files.internal("images/ui/tutorial_v2/"+"map"+level+"_"+i+".png"));
            icons[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        for(String name:new String[]{"left_glass","right_glass","header","divider","vertical","short_divider","back_button","play_button"}) {
            Texture tex=MenuTextures.get(Gdx.files.internal("images/ui/tutorial_v2/"+name+".png"));
            tex.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
            newArt.put(name,tex);
        }
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    /** Sau khi Intro có frame thật, nạp từng bước trong lúc vẫn vẽ cá nền. */
    private void advanceLoading(){
        if(prepared!=null || failed)return;
        try{
            if(preload==null){
                loadStarted=System.nanoTime();
                preload=new LevelPreload(level);
            }
            if(preload.update()){
                prepared=game.prepareLevel(level,preload.takeAssets());
                preload.dispose();preload=null;
                if(prepared==null)throw new IllegalStateException("Map unavailable");
                Gdx.app.log("WBHTransition","Map "+level+" ready: "+(System.nanoTime()-loadStarted)/1000000L+" ms");
            }
        }catch(RuntimeException ex){
            Gdx.app.error("WBHTransition","Load Map "+level+" failed",ex);
            if(preload!=null){preload.dispose();preload=null;}
            failed=true;
            playRequested=false;
        }
    }

    @Override public void show(){game.setCursorHidden(false);}

    @Override public void render(float delta){
        time += Math.min(delta,.05f);
        float dy = OceanUi.bob(time);
        schools.update(delta);
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);

        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || (click && OceanUi.hit(newBack,mouse,dy))){
            game.playMenuBubbleSound();
            game.openLevelSelect();
            return;
        }
        boolean wantsPlay=Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || (click && OceanUi.hit(newPlay,mouse,dy));
        // Luôn hiện PLAY. Nếu bấm sớm, ghi nhận yêu cầu rồi tiếp tục tải ngầm.
        // BACK/ESC được xử lý trước đoạn này nên vẫn hủy được việc vào màn.
        if(wantsPlay && !playRequested){
            game.playMenuBubbleSound();
            if(failed){failed=false;frames=0;}
            playRequested=true;
        }
        if(playRequested && prepared!=null){
            Screen next=prepared;prepared=null;playRequested=false;
            if(game.startPreparedLevel(level,next))return;
            next.dispose();failed=true;
        }

        Gdx.gl.glClearColor(0,.06f,.13f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        art.background(batch);
        schools.draw(batch);
        drawApproved(dy);
        batch.end();
        // Không tạo gameplay trong show() hoặc khi click PLAY.
        if(++frames>=2)advanceLoading();
    }

    /** Bảy Map dùng chung bố cục: nền, khung, chữ và nút vẫn là các lớp độc lập. */
    private void piece(String name,float x,float y,float w,float h,float dy){
        batch.setColor(Color.WHITE);
        batch.draw(newArt.get(name),Math.round(x),Math.round(720-y-h-dy),Math.round(w),Math.round(h));
    }
    private void leftText(String text,float x,float cy,float size,Color color,float width){
        ui.font.getData().setScale(size/38f); newLayout.setText(ui.font,text);
        if(newLayout.width>width){ui.font.getData().setScale(size/38f*width/newLayout.width);newLayout.setText(ui.font,text);}
        float y=Math.round(720-cy+newLayout.height/2f);
        ui.font.setColor(.025f,.07f,.13f,.95f);ui.font.draw(batch,text,x+1,y-2);
        ui.font.setColor(color);ui.font.draw(batch,text,x,y);ui.font.setColor(Color.WHITE);
    }
    private void approvedButton(Rectangle rect,String key,String label,boolean enabled,float dy){
        batch.setColor(enabled?(OceanUi.hit(rect,mouse,dy)?new Color(1f,1f,.83f,1f):Color.WHITE):new Color(.65f,.65f,.65f,.9f));
        batch.draw(newArt.get(key),rect.x,Math.round(720-rect.y-rect.height-dy),rect.width,rect.height);
        batch.setColor(Color.WHITE);ui.label(batch,label,rect.x+rect.width/2,rect.y+rect.height/2+dy,29,OceanUi.CREAM,rect.width-42);
    }
    private void drawApproved(float dy){
        ui.logo(batch,640,4,338);
        ui.panel(batch,"choose_panel",r(114,153,1052,507),dy,time);
        ui.heading(batch,"MAP "+level+" - "+TITLES[level-1],155+dy,760);
        piece("left_glass",160,210,235,354,dy);
        ui.fish(batch,level,277,313+dy,195,155,time);
        ui.label(batch,level<=4?"BLUE FISH":"FIREFISH",277,391+dy,28,OceanUi.CREAM,203);
        piece("short_divider",182,424,190,2,dy);
        ui.label(batch,"GROWTH TARGET",277,450+dy,20,OceanUi.WHITE,203);
        ui.label(batch,String.valueOf(GameConfig.SCORE_TO_WIN),277,500+dy,47,new Color(1f,.84f,.28f,1f),195);
        piece("right_glass",414,210,700,354,dy);
        // Tiêu đề nằm hoàn toàn bên trong bảng, chừa khoảng cách với đường viền trên.
        piece("header",603,226,322,44,dy);
        ui.label(batch,"HOW TO PLAY",764,248+dy,29,OceanUi.CREAM,290);
        ui.label(batch,"MOVE MOUSE: swim   |   ESC: pause",764,283+dy,19,OceanUi.WHITE,625);
        int count=icons.length;
        for(int i=0;i<count;i++){
            float y=count==2?313+i*125:300+i*86;
            batch.setColor(Color.WHITE);
            batch.draw(icons[i],436,Math.round(720-y-78-dy),286,78);
            piece("vertical",735,y+12,2,55,dy);
            String[] row=TIPS[level-1][i].split("\\|");
            leftText(row[0],750,y+25+dy,23,OceanUi.CREAM,340);
            leftText(row[1],750,y+51+dy,17,OceanUi.WHITE,340);
            if(i<count-1)piece("divider",439,y+(count==2?101:82),648,2,dy);
        }
        approvedButton(newBack,"back_button","BACK",true,dy);
        // Không hiển thị tiến độ tải; chỉ đổi nhãn khi thực sự có lỗi.
        approvedButton(newPlay,"play_button",failed?"RETRY":"PLAY",true,dy);
    }

    @Override public void resize(int w,int h){ viewport.update(w,h,true); }
    @Override public void dispose(){
        if(prepared!=null){ prepared.dispose(); prepared=null; }
        if(preload!=null){preload.dispose();preload=null;}
        // MenuTextures giữ ảnh dùng chung, không dispose ở đây.
        schools.dispose();
        art.dispose();
        ui.dispose();
        batch.dispose();
    }
}

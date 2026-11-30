package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.managers.ProfileManager;
import java.util.List;

/** Màn hồ sơ: sprite thật chạy liên tục; không dùng ảnh chụp giao diện làm nút. */
public final class ProfileScreen extends ScreenAdapter {
    private final Main game;
    private final ProfileManager profiles;
    private final MenuArt art = new MenuArt("menu.png");
    private final ProfileConceptArt concept = ProfileConceptArt.load();
    private final MenuFishSchools schools = new MenuFishSchools();
    private final GameAssets assets = new GameAssets();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont title = new BitmapFont(), font = new BitmapFont(), small = new BitmapFont();
    private final FitViewport viewport = new FitViewport(1280,720);
    private final Vector2 mouse = new Vector2();
    private static final int PAGE_SIZE = 3;
    private final Rectangle back = new Rectangle(210,86,145,48);
    private final Rectangle create = new Rectangle(375,86,165,48);
    private final Rectangle rename = new Rectangle(560,86,145,48);
    private final Rectangle delete = new Rectangle(725,86,145,48);
    private final Rectangle select = new Rectangle(890,86,180,48);
    private final Rectangle prev = new Rectangle(330,146,110,38), next = new Rectangle(840,146,110,38);
    private final Rectangle yes = new Rectangle(420,222,190,54), no = new Rectangle(670,222,190,54);
    private final Animation<TextureRegion>[] avatars;
    private int page;
    private String selected="", editing="", error="";
    private final StringBuilder input = new StringBuilder();
    private enum Mode { LIST, CREATE, RENAME, DELETE }
    private Mode mode = Mode.LIST;
    private float time;
    private InputProcessor previous;
    private final InputAdapter typing = new InputAdapter() {
        @Override public boolean keyTyped(char c) {
            if (mode != Mode.CREATE && mode != Mode.RENAME) return false;
            if (c >= 32 && c <= 126 && input.length() < 24) { input.append(c); error=""; }
            return true;
        }
    };

    @SuppressWarnings("unchecked")
    public ProfileScreen(Main game) {
        this.game=game;
        profiles=game.profiles();
        title.getData().setScale(3f);
        font.getData().setScale(1.75f);
        small.getData().setScale(1.25f);
        // Chỉ dùng đúng nhân vật chính của từng chương, không dùng cá địch làm avatar.
        avatars=(Animation<TextureRegion>[])new Animation<?>[2];
        avatars[0]=assets.gridAnimation("images/player/Idle/Idle_sheet.png",
                io.TranHoaiNam.config.GameConfig.PLAYER_SHEET_COLUMNS,
                io.TranHoaiNam.config.GameConfig.PLAYER_SHEET_ROWS,.085f);
        avatars[1]=assets.gridAnimation("images/player_firefish/Idle/Idle_sheet.png",24,1,.085f);
        if(concept!=null){
            back.set(ProfileConceptArt.rect(300,718,275,80));
            select.set(ProfileConceptArt.rect(626,702,390,105));
            create.set(ProfileConceptArt.rect(1075,718,275,80));
            rename.set(ProfileConceptArt.rect(448,844,180,48));
            delete.set(ProfileConceptArt.rect(1020,844,180,48));
            prev.set(ProfileConceptArt.rect(280,844,145,48));
            next.set(ProfileConceptArt.rect(1223,844,145,48));
            yes.set(ProfileConceptArt.rect(625,614,400,115));
            no.set(ProfileConceptArt.rect(710,794,228,54));
        }
        List<String> ids=profiles.ids();
        selected=profiles.active();
        if(selected.isEmpty()&&!ids.isEmpty())selected=ids.get(0);
        page=Math.max(0,ids.indexOf(selected)/PAGE_SIZE);
        if(ids.isEmpty()) edit(Mode.CREATE,"");
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    @Override public void show() {
        Gdx.input.setCursorCatched(false);
        previous=Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(typing);
    }
    @Override public void hide() {
        if(Gdx.input.getInputProcessor()==typing)Gdx.input.setInputProcessor(previous);
    }
    private void edit(Mode m,String id) {
        mode=m;editing=id;error="";input.setLength(0);
        if(m==Mode.RENAME)input.append(profiles.name(id));
    }
    private void closeDialog() {
        if(profiles.ids().isEmpty()){edit(Mode.CREATE,"");return;}
        mode=Mode.LIST;error="";
    }
    private void apply() {
        try {
            if(mode==Mode.CREATE) {
                selected=profiles.create(input.toString());
                page=(profiles.ids().size()-1)/PAGE_SIZE;
            } else if(mode==Mode.RENAME) profiles.rename(editing,input.toString());
            else if(mode==Mode.DELETE) {
                profiles.delete(editing);
                List<String> ids=profiles.ids();
                selected=ids.isEmpty()?"":ids.get(Math.min(page*PAGE_SIZE,ids.size()-1));
                page=Math.max(0,Math.min(page,(ids.size()-1)/PAGE_SIZE));
            }
            game.playMenuBubbleSound();closeDialog();
        } catch(IllegalArgumentException ex){error=ex.getMessage();}
    }
    private Rectangle row(int i){return concept!=null?ProfileConceptArt.rect(349+i*338,332,300,333):new Rectangle(310,459-i*99,660,86);}
    private boolean hit(Rectangle r){return r.contains(mouse);}
    @Override public void render(float delta) {
        time+=Math.min(delta,.05f);schools.update(delta);
        mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);
        boolean click=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean enter=Gdx.input.isKeyJustPressed(Input.Keys.ENTER);
        boolean esc=Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE);
        List<String> ids=profiles.ids();
        if(mode!=Mode.LIST){
            if((mode==Mode.CREATE||mode==Mode.RENAME)&&Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE)&&input.length()>0)
                input.deleteCharAt(input.length()-1);
            if(enter||(click&&hit(yes)))apply();
            else if(esc||(click&&hit(no))) {
                if(ids.isEmpty())Gdx.app.exit(); else closeDialog();
            }
        }else{
            if(esc||(click&&hit(back))){
                if(!profiles.active().isEmpty()){game.chooseProfile(profiles.active());return;}
                Gdx.app.exit();return;
            }
            if(enter||(click&&hit(select))){
                if(ids.contains(selected)){game.playMenuBubbleSound();game.chooseProfile(selected);return;}
            }else if(click){
                if(hit(create))edit(Mode.CREATE,"");
                else if(hit(rename)&&ids.contains(selected))edit(Mode.RENAME,selected);
                else if(hit(delete)&&ids.contains(selected))edit(Mode.DELETE,selected);
                else if(hit(prev)&&page>0)page--;
                else if(hit(next)&&(page+1)*PAGE_SIZE<ids.size())page++;
                else for(int i=0;i<PAGE_SIZE;i++)
                    if(hit(row(i))){
                        int index=page*PAGE_SIZE+i;
                        if(index<ids.size()){selected=ids.get(index);game.playMenuBubbleSound();}
                        else if(concept!=null)edit(Mode.CREATE,"");
                        break;
                    }
            }
        }
        ids=profiles.ids();
        Gdx.gl.glClearColor(0,.08f,.16f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
        art.background(batch);schools.draw(batch);
        if(concept!=null){ drawConcept(ids);batch.end();return; }
        if(mode==Mode.CREATE){ drawDialog(ids.isEmpty());batch.end();return; }
        art.centered(batch,title,"WAY BACK HOME",640,680);
        panel(190,68,900,548);
        art.centered(batch,title,"CHOOSE USER",640,594);
        for(int i=0;i<PAGE_SIZE;i++){
            int index=page*PAGE_SIZE+i;Rectangle r=row(i);
            if(index>=ids.size()){
                art.rect(batch,r.x,r.y,r.width,r.height,new Color(.035f,.15f,.20f,.75f));
                art.centered(batch,small,"EMPTY SLOT",640,r.y+49);continue;
            }
            String id=ids.get(index);boolean chosen=id.equals(selected);
            art.rect(batch,r.x-3,r.y-3,r.width+6,r.height+6,chosen?new Color(.95f,.73f,.32f,1):new Color(.18f,.47f,.52f,1));
            art.rect(batch,r.x,r.y,r.width,r.height,chosen?new Color(.10f,.34f,.40f,1):new Color(.045f,.20f,.27f,1));
            drawAvatar(id,r.x+76,r.y+42,i);
            font.draw(batch,profiles.name(id),r.x+155,r.y+65);
            small.draw(batch,"MAP "+Math.min(20,profiles.cleared(id)+1)+" / 20",r.x+155,r.y+28);
            small.draw(batch,"BEST TOTAL: "+profiles.totalBest(id),r.x+420,r.y+28);
        }
        art.centered(batch,small,(page+1)+" / "+Math.max(1,(ids.size()+PAGE_SIZE-1)/PAGE_SIZE),640,174);
        button(prev,"PREV",page>0);button(next,"NEXT",(page+1)*PAGE_SIZE<ids.size());
        button(back,"BACK",true);button(create,"NEW USER",true);button(rename,"RENAME",ids.contains(selected));
        button(delete,"DELETE",ids.contains(selected));button(select,"SELECT",ids.contains(selected));
        if(mode!=Mode.LIST)drawDialog(ids.isEmpty());
        batch.end();
    }
    private void drawAvatar(String id,float x,float y,int i) {
        int level=profiles.cleared(id)+1;
        int area=level<=4?0:1;
        TextureRegion f=avatars[area].getKeyFrame(time+i*.24f,true);
        float scale=Math.min((concept!=null?175f:125f)/f.getRegionWidth(),(concept!=null?105f:70f)/f.getRegionHeight());
        float w=f.getRegionWidth()*scale,h=f.getRegionHeight()*scale;
        // Đồng hồ độc lập với chuột: cá vẫn bơi nhẹ ngay cả khi đứng yên.
        batch.draw(f,x-w/2+MathUtils.sin(time*1.4f+i)*6,y-h/2+MathUtils.sin(time*2+i)*3,w,h);
    }
    /** Bố cục theo đúng hai ảnh mẫu; tên, số liệu và sprite đều vẽ động. */
    private void drawConcept(List<String> ids){
        concept.logo.draw(batch);
        if(mode!=Mode.LIST){
            boolean original=mode==Mode.CREATE;
            (original?concept.namePanel:concept.editPanel).draw(batch);
            if(!original) concept.center(batch,title,mode==Mode.RENAME?"RENAME USER":"DELETE USER?",824,393,500,new Color(1f,.87f,.57f,1));
            String value=mode==Mode.DELETE?profiles.name(editing):input.toString()+((int)(time*2)%2==0?"|":"");
            if(value.isEmpty())value="Type your name";
            concept.center(batch,font,value,824,514,480,Color.WHITE);
            if(hit(yes))concept.highlight(batch,yes);
            if(!original)concept.center(batch,font,mode==Mode.DELETE?"DELETE":"CONFIRM",824,674,285,new Color(.25f,.12f,.035f,1));
            if(!error.isEmpty())concept.center(batch,small,error,824,590,680,new Color(1f,.75f,.5f,1));
            else if(mode==Mode.DELETE)concept.center(batch,small,"Only this user's progress will be removed.",824,590,650,Color.WHITE);
            concept.smallButton(batch,small,no,ids.isEmpty()?"EXIT":"BACK",hit(no),true);
            return;
        }
        concept.choosePanel.draw(batch);
        for(int i=0;i<PAGE_SIZE;i++){
            int index=page*PAGE_SIZE+i;
            Rectangle r=row(i);
            if(index>=ids.size()){
                concept.empty.draw(batch,r);
                if(hit(r))concept.highlight(batch,r);
                continue;
            }
            String id=ids.get(index);
            boolean chosen=id.equals(selected);
            (chosen?concept.gold:concept.blue).draw(batch,r);
            drawAvatar(id,r.x+r.width*.5f,r.y+r.height*.73f,i);
            float cx=r.x+r.width*.5f;
            concept.centerWorld(batch,font,profiles.name(id),cx,r.y+r.height*.43f,r.width*.78f,new Color(.14f,.085f,.045f,1));
            concept.centerWorld(batch,small,"Map: "+Math.min(20,profiles.cleared(id)+1)+" / 20",cx,r.y+r.height*.29f,r.width*.79f,Color.WHITE);
            concept.centerWorld(batch,small,"Best: "+profiles.totalBest(id),cx,r.y+r.height*.15f,r.width*.82f,Color.WHITE);
            if(hit(r)&&!chosen)concept.highlight(batch,r);
        }
        if(hit(back))concept.highlight(batch,back);
        if(hit(create))concept.highlight(batch,create);
        if(hit(select)&&ids.contains(selected))concept.highlight(batch,select);
        if(!ids.contains(selected))concept.dim(batch,select);
        concept.smallButton(batch,small,rename,"RENAME",hit(rename),ids.contains(selected));
        concept.smallButton(batch,small,delete,"DELETE",hit(delete),ids.contains(selected));
        int pages=Math.max(1,(ids.size()+PAGE_SIZE-1)/PAGE_SIZE);
        concept.center(batch,small,(page+1)+" / "+pages,824,868,180,Color.WHITE);
        if(pages>1){
            concept.smallButton(batch,small,prev,"PREV",hit(prev),page>0);
            concept.smallButton(batch,small,next,"NEXT",hit(next),page+1<pages);
        }
    }

    private void panel(float x,float y,float w,float h) {
        art.rect(batch,x-8,y-10,w+16,h+16,new Color(.015f,.06f,.09f,.94f));
        art.rect(batch,x-3,y-3,w+6,h+6,new Color(.68f,.46f,.23f,1));
        art.rect(batch,x,y,w,h,new Color(.035f,.17f,.23f,.97f));
        art.rect(batch,x+5,y+h-8,w-10,3,new Color(.36f,.68f,.67f,.85f));
    }
    private void button(Rectangle r,String text,boolean enabled){
        art.button(batch,small,r,text,enabled,enabled&&hit(r));
    }
    private void drawDialog(boolean first) {
        art.rect(batch,0,0,1280,720,new Color(.01f,.04f,.07f,.80f));
        panel(350,190,580,340);
        String heading=mode==Mode.CREATE?"ENTER YOUR NAME":mode==Mode.RENAME?"RENAME USER":"DELETE USER?";
        art.centered(batch,title,heading,640,496);
        if(mode==Mode.DELETE) {
            art.centered(batch,font,profiles.name(editing),640,426);
            art.centered(batch,small,"This removes only this user's progress.",640,373);
            art.centered(batch,small,"The original legacy save is retained.",640,339);
        }else{
            art.rect(batch,400,342,480,64,new Color(.42f,.76f,.78f,1));
            art.rect(batch,404,346,472,56,new Color(.015f,.09f,.14f,1));
            art.centered(batch,font,input.toString()+((int)(time*2)%2==0?"|":""),640,386);
            art.centered(batch,small,"1-24 characters / English keyboard",640,324);
            if(!error.isEmpty())art.centered(batch,small,error,640,300);
        }
        button(yes,mode==Mode.DELETE?"DELETE":"CONFIRM",true);
        button(no,first?"EXIT":"CANCEL",true);
    }
    @Override public void resize(int w,int h){viewport.update(w,h,true);}
    @Override public void dispose(){
        if(concept!=null)concept.dispose();
        schools.dispose();assets.dispose();art.dispose();batch.dispose();title.dispose();font.dispose();small.dispose();
    }
}

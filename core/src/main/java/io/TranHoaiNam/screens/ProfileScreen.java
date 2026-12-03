package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.managers.ProfileManager;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import java.util.List;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Enter Name / Choose User; cá nền được vẽ trước kính, avatar dùng sprite nhân vật gốc. */
public final class ProfileScreen extends ScreenAdapter {
    private enum Mode { CHOOSE, CREATE, RENAME, DELETE }
    private final Main game;
    private final boolean fromSettings;
    private final ProfileManager manager;
    private final MenuArt art=new MenuArt("menu.png");
    private final MenuFishSchools fish=new MenuFishSchools();
    private final OceanUi ui=new OceanUi();
    private final SpriteBatch batch=new SpriteBatch();
    private final FitViewport viewport=new FitViewport(1280,720);
    private final Vector2 mouse=new Vector2();
    private final Rectangle panel=r(157,176,966,468), namePanel=r(266,192,748,458);
    private final Rectangle[] cards={r(202,249,276,284),r(502,249,276,284),r(802,249,276,284)};
    private final Rectangle back=r(207,558,218,58),select=r(493,550,294,70),create=r(855,558,218,58);
    private final Rectangle rename=r(418,650,207,49),delete=r(655,650,207,49);
    private final Rectangle field=r(396,321,488,82),accept=r(475,452,330,72),formBack=r(535,554,210,58);
    private Mode mode;
    private Profile selected;
    private String input="",error="";
    private float time,dy;
    private boolean submit;
    private final InputAdapter typing=new InputAdapter(){
        @Override public boolean keyTyped(char c){
            if(mode!=Mode.CREATE&&mode!=Mode.RENAME)return false;
            if(c=='\r'||c=='\n'){submit=true;return true;}
            if(c=='\b'){if(!input.isEmpty())input=input.substring(0,input.length()-1);error="";return true;}
            if(c>=32&&c<=126&&input.length()<ProfileManager.MAX_NAME){input+=c;error="";return true;}
            return false;
        }
        @Override public boolean keyDown(int key){
            if((mode==Mode.CREATE||mode==Mode.RENAME)&&key==Input.Keys.V&&(Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)||Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT))){
                String value=Gdx.app.getClipboard().getContents();if(value!=null){value=(input+value.replaceAll("[^A-Za-z0-9 _.-]", ""));input=value.substring(0,Math.min(value.length(),ProfileManager.MAX_NAME));error="";}return true;
            }return false;
        }
    };
    public ProfileScreen(Main game) { this(game, false); }
    public ProfileScreen(Main game, boolean fromSettings) {
        this.game=game; this.fromSettings=fromSettings; manager=game.profiles();
        selected=manager.last(); mode=manager.all().isEmpty()?Mode.CREATE:Mode.CHOOSE;
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    @Override public void show(){Gdx.input.setCursorCatched(false);Gdx.input.setInputProcessor(typing);}
    @Override public void hide(){if(Gdx.input.getInputProcessor()==typing)Gdx.input.setInputProcessor(null);}
    private boolean hit(Rectangle r){return OceanUi.hit(r,mouse,dy);}
    private void form(Mode next){mode=next;input=next==Mode.RENAME&&selected!=null?selected.name:"";error="";submit=false;}
    private void saveName(){
        error=manager.validate(input,mode==Mode.RENAME?selected:null);if(!error.isEmpty())return;
        if(mode==Mode.RENAME){if(selected!=null)manager.rename(selected,input);}else{Profile p=manager.create(input);if(p==null){error="No empty user slot.";return;}selected=p;}
        mode=Mode.CHOOSE;input="";game.playMenuBubbleSound();
    }
    private boolean goBack(){
        // Back từ form luôn quay lại danh sách, kể cả chưa tạo hồ sơ.
        if(mode!=Mode.CHOOSE){mode=Mode.CHOOSE;error="";submit=false;return false;}
        if(game.activeProfile()!=null&&manager.all().contains(game.activeProfile())){
            if(fromSettings)game.openSettings();else game.openMenu();
            return true;
        }
        // Khởi động game chưa có activeProfile: dùng hồ sơ gần nhất để về menu.
        Profile last=manager.last();
        if(last!=null){game.chooseProfile(last);return true;}
        // Chưa có người chơi: ở lại màn hình chọn, không thoát ứng dụng.
        return false;
    }
    @Override public void render(float delta){
        time+=Math.min(delta,.05f);dy=OceanUi.bob(time);fish.update(delta);mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);
        boolean click=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT),enter=Gdx.input.isKeyJustPressed(Input.Keys.ENTER)||submit;submit=false;
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)){if(goBack())return;click=false;enter=false;}
        if(mode==Mode.CHOOSE){
            List<Profile> list=manager.all();
            if(click){
                for(int i=0;i<cards.length;i++)if(hit(cards[i])){game.playMenuBubbleSound();if(i<list.size())selected=list.get(i);else form(Mode.CREATE);break;}
                if(mode==Mode.CHOOSE){
                    if(hit(back)){if(goBack())return;}
                    else if(hit(create)&&list.size()<ProfileManager.CAPACITY)form(Mode.CREATE);
                    else if(hit(rename)&&selected!=null)form(Mode.RENAME);
                    else if(hit(delete)&&selected!=null)form(Mode.DELETE);
                    else if(hit(select)&&selected!=null){game.playMenuBubbleSound();game.chooseProfile(selected);return;}
                }
            }else if(enter&&selected!=null){game.chooseProfile(selected);return;}
        }else if(mode==Mode.DELETE){
            if(click&&hit(accept)){manager.delete(selected);selected=manager.last();mode=manager.all().isEmpty()?Mode.CREATE:Mode.CHOOSE;input="";}
            else if(click&&hit(formBack))mode=Mode.CHOOSE;
        }else if(enter||(click&&hit(accept))){saveName();}else if(click&&hit(formBack)){if(goBack())return;}
        Gdx.gl.glClearColor(0,.06f,.13f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
        // Luôn vẽ cá trước toàn bộ bảng để thấy cá đi qua phần kính bán trong suốt.
        art.background(batch);fish.draw(batch);ui.logo(batch,640,8,490);
        if(mode==Mode.CHOOSE)drawChoose();else drawForm();
        batch.end();
    }
    private void drawChoose(){
        ui.panel(batch,"choose_panel",panel,dy,time);ui.heading(batch,"CHOOSE USER",192+dy,490);
        List<Profile> list=manager.all();
        for(int i=0;i<cards.length;i++){
            Rectangle c=cards[i];Profile p=i<list.size()?list.get(i):null;float cx=c.x+c.width/2;
            ui.image(batch,p!=null&&p==selected?"card_selected":"card_normal",c,dy);
            if(p==null){ui.image(batch,"empty_slot",cx-48,c.y+35+dy,96,96);ui.image(batch,"coral",c.x+17,c.y+95+dy,62,63);ui.sway(batch,"kelp",c.x+c.width-80,c.y+91+dy,60,69,(float)Math.sin(time*1.5+i)*4);ui.label(batch,"Empty Slot",cx,c.y+200+dy,24,OceanUi.WHITE,240);}
            else{
                ui.fish(batch,p.level(),cx,c.y+86+dy,200,130,time+i*.3f);
                ui.image(batch,"nameplate",cx-104,c.y+140+dy,208,40);
                ui.label(batch,p.name,cx,c.y+160+dy,26,new Color(.24f,.13f,.07f,1),175);
                ui.image(batch,"medal_star",c.x+28,c.y+195+dy,29,29);
                ui.label(batch,"Map: "+p.level()+" / 20",cx+14,c.y+210+dy,23,OceanUi.WHITE,205);
                ui.image(batch,"trophy",c.x+28,c.y+236+dy,29,29);
                ui.label(batch,"Best: "+p.best(),cx+14,c.y+251+dy,23,OceanUi.CREAM,205);
            }
        }
        ui.button(batch,back,"BACK","blue",!list.isEmpty(),mouse,dy);ui.button(batch,select,"SELECT","green",selected!=null,mouse,dy);ui.button(batch,create,"+ NEW USER","blue",list.size()<ProfileManager.CAPACITY,mouse,dy);
        ui.button(batch,rename,"RENAME","blue",selected!=null,mouse,dy);ui.button(batch,delete,"DELETE","red",selected!=null,mouse,dy);
    }
    private void drawForm(){
        ui.panel(batch,"name_panel",namePanel,dy,time);
        String title=mode==Mode.RENAME?"CHANGE YOUR NAME":mode==Mode.DELETE?"DELETE USER?":"ENTER YOUR NAME";
        ui.label(batch,title,640,268+dy,38,OceanUi.CREAM,650);
        if(mode==Mode.DELETE){ui.label(batch,selected==null?"":selected.name,640,345+dy,31,OceanUi.WHITE,490);ui.label(batch,"Remove this profile from the list?",640,396+dy,21,OceanUi.WHITE,530);}
        else{ui.image(batch,"input",field,dy);String text=input.isEmpty()?"Type your name":input;boolean caret=((int)(time*2.4f)%2)==0&&!input.isEmpty();ui.label(batch,text+(caret?"|":""),640,362+dy,30,input.isEmpty()?new Color(.67f,.82f,.91f,1):OceanUi.WHITE,440);if(!error.isEmpty())ui.label(batch,error,640,426+dy,20,new Color(1,.62f,.50f,1),530);}
        ui.button(batch,accept,mode==Mode.DELETE?"DELETE":"CONTINUE",mode==Mode.DELETE?"red":"gold",true,mouse,dy);ui.button(batch,formBack,"BACK","blue",true,mouse,dy);
    }
    @Override public void resize(int w,int h){viewport.update(w,h,true);}
    @Override public void dispose(){hide();fish.dispose();art.dispose();ui.dispose();batch.dispose();}
}

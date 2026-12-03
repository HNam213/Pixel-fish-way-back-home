package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.journal.CreatureCatalog;
import io.TranHoaiNam.journal.CreatureCatalog.Entry;
import io.TranHoaiNam.journal.JournalManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Giao diện sổ da cổ. Toàn bộ chữ và số liệu khám phá vẫn lấy từ dữ liệu thật. */
public final class JournalScreen extends ScreenAdapter {
    private static final String DIR="images/journal/";
    private static final String[] GROUPS={"ALL","REEF","PREDATORS","RARE","OTHER","LEGENDARY"};
    private static final Color INK=new Color(.25f,.13f,.065f,1), SOFT=new Color(.43f,.25f,.12f,1),
        GOLD=new Color(1f,.88f,.58f,1), RULE=new Color(.52f,.29f,.12f,.68f),
        STAMP=new Color(.48f,.16f,.09f,1);
    private static final float BOOK_X=32,BOOK_Y=80,BOOK_W=1216,BOOK_H=615;
    private static final float COVER_X=270,COVER_Y=36,COVER_W=489,COVER_H=622;
    private static final float TILE_W=197,TILE_H=96;
    private static final int PER_SPREAD=12;
    private final Main game;
    private final MenuArt art=new MenuArt("menu.png");
    private final MenuFishSchools fish=new MenuFishSchools();
    private final SpriteBatch batch=new SpriteBatch();
    private final BitmapFont font=new BitmapFont();
    private final GlyphLayout layout=new GlyphLayout();
    private final FitViewport viewport=new FitViewport(1280,720);
    private final Vector2 mouse=new Vector2();
    private final Texture cover=load("book_cover.png"),book=load("book_open.png"),tile=load("tile.png");
    private final Texture plaque=load("discovery_plaque.png"),notesHeading=load("heading_notes.png"),
        entryTitles=load("entry_titles.png");
    private final Texture[] tabs=new Texture[6],headings=new Texture[6];
    private final Map<String,Texture> buttons=new HashMap<String,Texture>(),portraits=new HashMap<String,Texture>();
    private final List<Entry> shown=new ArrayList<Entry>();
    private static final Rectangle OPEN_BUTTON=new Rectangle(816,280,300,72),
        COVER_BACK=new Rectangle(42,646,170,48), LOWER_BACK=new Rectangle(42,665,180,48),
        CLOSE=new Rectangle(1058,665,180,48), PREV=new Rectangle(310,505,126,31),
        NEXT=new Rectangle(841,505,126,31);
    private boolean opened;
    private Entry detail;
    private int group,page;
    private float time,turn=1;

    public JournalScreen(Main game){
        this.game=game;
        JournalManager.bind(game.activeProfile());
        for(int i=0;i<tabs.length;i++){
            tabs[i]=load("tab_"+i+".png");
            headings[i]=load("heading_"+i+".png");
        }
        for(String key:new String[]{"open","back","catalogue","close","prev","next"})
            buttons.put(key,load("button_"+key+".png"));
        filter();
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    private static Texture load(String path){
        Texture t=new Texture(Gdx.files.internal(DIR+path));
        t.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
        return t;
    }
    @Override public void show(){game.setCursorHidden(false);}
    private void filter(){
        shown.clear();
        for(Entry e:CreatureCatalog.all())if(group==0||e.group.equals(GROUPS[group]))shown.add(e);
        page=0;detail=null;
    }
    private int pages(){return Math.max(1,(shown.size()+PER_SPREAD-1)/PER_SPREAD);}
    private boolean hit(float x,float y,float w,float h){
        return mouse.x>=x&&mouse.x<=x+w&&720-mouse.y>=y&&720-mouse.y<=y+h;
    }
    private boolean hit(Rectangle r){return hit(r.x,r.y,r.width,r.height);}
    private float tabX(int i){return 120+i*174;}
    private boolean tabHit(int i){return hit(tabX(i),12,166,69);}
    private void sound(){game.playMenuBubbleSound();}
    private void flip(){turn=0;sound();}
    private void back(){
        if(detail!=null){detail=null;flip();}
        else if(opened){opened=false;turn=1;sound();}
        else game.openMenu();
    }
    @Override public void render(float delta){
        time+=Math.min(.05f,delta);turn=Math.min(1,turn+Math.min(.05f,delta)*3.2f);
        fish.update(delta);mouse.set(Gdx.input.getX(),Gdx.input.getY());viewport.unproject(mouse);
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)){
            boolean exit=!opened;back();if(exit)return;
        }
        if(Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)){
            if(!opened){
                if(hit(COVER_BACK)){sound();game.openMenu();return;}
                if(hit(COVER_X,COVER_Y,COVER_W,COVER_H)||hit(OPEN_BUTTON)){opened=true;flip();}
            }else if(turn>=.95f){
                if(hit(LOWER_BACK)){back();}
                else if(hit(CLOSE)){opened=false;detail=null;sound();}
                else{
                    boolean tab=false;
                    for(int i=0;i<6;i++)if(tabHit(i)){
                        group=i;filter();flip();tab=true;break;
                    }
                    if(!tab&&detail==null){
                        if(hit(PREV)&&page>0){page--;flip();}
                        else if(hit(NEXT)&&page+1<pages()){page++;flip();}
                        else for(int i=0;i<PER_SPREAD;i++){
                            int n=page*PER_SPREAD+i;
                            if(n>=shown.size())break;
                            if(hit(tileX(i),tileY(i),TILE_W,TILE_H)&&JournalManager.known(shown.get(n).id)){
                                detail=shown.get(n);flip();break;
                            }
                        }
                    }
                }
            }
        }
        Gdx.gl.glClearColor(.025f,.07f,.12f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
        art.background(batch);fish.draw(batch);
        if(!opened)drawCover();
        else{
            // Bookmark nằm sau mép bìa; tab được chọn nhô lên nhẹ.
            for(int i=0;i<6;i++){
                boolean active=i==group,hover=tabHit(i);
                float y=active?16:26;
                if(hover)y-=4;
                batch.setColor(active||hover?Color.WHITE:new Color(.85f,.85f,.85f,1));
                batch.draw(tabs[i],tabX(i),720-y-79,166,79);
                batch.setColor(Color.WHITE);
            }
            image(book,BOOK_X,BOOK_Y,BOOK_W,BOOK_H);
            if(detail==null)drawCatalogue();else drawDetail();
            // Hiệu ứng lật nhẹ trên vùng giấy, không che gáy và mép da.
            if(turn<1){
                float w=448*(1-turn);
                art.rect(batch,650,720-130-436,w,436,new Color(.99f,.89f,.68f,.20f*(1-turn)));
            }
            button(detail!=null?"catalogue":"back",LOWER_BACK);
            button("close",CLOSE);
        }
        batch.end();
    }
    private void image(Texture t,float x,float y,float w,float h){
        batch.setColor(Color.WHITE);batch.draw(t,x,720-y-h,w,h);
    }
    private void center(String s,float x,float y,float scale,Color color,float max){
        font.getData().setScale(scale);layout.setText(font,s);
        if(layout.width>max){font.getData().setScale(scale*max/layout.width);layout.setText(font,s);}
        font.setColor(color);font.draw(batch,s,x-layout.width/2,720-y+layout.height/2);
        font.setColor(Color.WHITE);
    }
    /** Giới hạn độ cao từng đoạn để tên dài và mô tả không đè lên mục kế tiếp. */
    private void fitText(String s,float x,float y,float width,float height,float scale,Color color){
        float f=scale;
        font.getData().setScale(f);
        layout.setText(font,s,color,width,Align.left,true);
        while(layout.height>height&&f>.85f){
            f-=.05f;font.getData().setScale(f);
            layout.setText(font,s,color,width,Align.left,true);
        }
        font.draw(batch,layout,x,720-y);font.setColor(Color.WHITE);
    }
    private void line(float x,float y,float w){art.rect(batch,x,720-y-1,w,1.5f,RULE);}
    private void button(String key,Rectangle r){
        batch.setColor(hit(r)?1f:.92f,hit(r)?1f:.92f,hit(r)?1f:.92f,1);
        batch.draw(buttons.get(key),r.x,720-r.y-r.height,r.width,r.height);
        batch.setColor(Color.WHITE);
    }
    private void drawCover(){
        // Chữ và hoa văn đã được khắc trên ảnh bìa; không vẽ chữ lần hai.
        image(cover,COVER_X,COVER_Y,COVER_W,COVER_H);
        button("open",OPEN_BUTTON);
        image(plaque,816,374,300,90);
        center("FIELD GUIDE",966,397,1.32f,GOLD,245);
        center(JournalManager.totalKnown()+" / "+CreatureCatalog.all().size()+" DISCOVERED",966,436,1.3f,GOLD,250);
        button("back",COVER_BACK);
    }
    private float tileX(int i){return (i<6?168:681)+(i%2)*211;}
    private float tileY(int i){return 191+(i%6/2)*104;}
    private void drawCatalogue(){
        image(headings[group],220,130,356,44);
        int found=0;for(Entry e:shown)if(JournalManager.known(e.id))found++;
        center("Discovered: "+found+" / "+shown.size(),866,153,1.5f,INK,370);
        line(168,181,408);line(681,181,408);
        for(int i=0;i<PER_SPREAD;i++){
            int n=page*PER_SPREAD+i;if(n>=shown.size())break;
            Entry e=shown.get(n);float x=tileX(i),y=tileY(i);
            image(tile,x,y,TILE_W,TILE_H);
            boolean known=JournalManager.known(e.id);
            if(known&&hit(x,y,TILE_W,TILE_H)){
                art.rect(batch,x+4,720-y-4,TILE_W-8,3,GOLD);
                art.rect(batch,x+4,720-y-TILE_H+2,TILE_W-8,3,GOLD);
            }
            portrait(e,x+TILE_W/2,y+39,174,72,!known);
            if(!known)center("?",x+TILE_W/2,y+39,2.25f,GOLD,80);
            center(known?e.name:"UNDISCOVERED",x+TILE_W/2,y+81,1.13f,INK,TILE_W-16);
        }
        if(shown.isEmpty())center("No creatures in this section.",377,350,1.4f,INK,420);
        center("Page "+(page+1)+" / "+pages(),756,520,1.25f,SOFT,150);
        if(page>0)button("prev",PREV);
        if(page+1<pages())button("next",NEXT);
    }
    private void portrait(Entry e,float x,float y,float w,float h,boolean silhouette){
        Texture t=portraits.get(e.id);
        if(t==null){t=load("portraits/"+e.id+".png");portraits.put(e.id,t);}
        int f=(int)(time*11)%12;
        float sc=Math.min(w/160f,h/112f),dw=160*sc,dh=112*sc;
        batch.setColor(Color.WHITE);
        batch.draw(t,x-dw/2,720-y-dh/2,dw,dh,(f%6)*160,(f/6)*112+(silhouette?224:0),160,112,false,false);
        batch.setColor(Color.WHITE);
    }
    private void field(String label,String value,float x,float y,float width,float height){
        fitText(label.toUpperCase(java.util.Locale.ROOT),x,y,width,19,1.1f,SOFT);
        fitText(value,x,y+21,width,height-21,1.3f,INK);
    }
    private void drawDetail(){
        Entry e=detail;
        int index=CreatureCatalog.all().indexOf(e);
        // Tên các loài là ảnh chữ serif nhỏ, đúng thứ tự của CreatureCatalog.
        if(index>=0&&index<28){
            batch.setColor(Color.WHITE);
            batch.draw(entryTitles,188,720-130-44,400,44,(index%2)*840,(index/2)*78,840,78,false,false);
        }else center(e.name.toUpperCase(java.util.Locale.ROOT),380,152,2.0f,INK,430);
        center(e.scientific,388,181,1.25f,SOFT,388);
        portrait(e,388,250,410,126,false);
        line(190,315,390);
        field("Classification",e.classification,195,324,380,55);
        line(190,383,390);
        field("Habitat",e.habitat,195,390,380,57);
        line(230,450,350);
        field("Distribution",e.range,235,457,340,53);
        center("Identification: stylized game reference",412,520,1.05f,SOFT,345);
        image(notesHeading,674,130,410,44);
        line(683,182,401);
        field("Natural history",e.nature,687,191,390,93);
        line(683,289,401);
        field("In the game",e.game,687,299,390,85);
        line(683,388,401);
        field("Encounter maps",e.maps,687,397,390,44);
        image(tile,687,443,398,79);
        center("DISCOVERY RECORD",886,457,1.15f,STAMP,370);
        center("First seen: Map "+JournalManager.first(e.id),886,479,1.22f,INK,370);
        center("Runs: "+JournalManager.runs(e.id)+"     Eaten: "+JournalManager.eatenCount(e.id),886,502,1.2f,INK,370);
    }
    @Override public void resize(int w,int h){viewport.update(w,h,true);}
    @Override public void dispose(){
        JournalManager.flush();fish.dispose();art.dispose();batch.dispose();font.dispose();
        cover.dispose();book.dispose();tile.dispose();plaque.dispose();notesHeading.dispose();entryTitles.dispose();
        for(Texture t:tabs)t.dispose();
        for(Texture t:headings)t.dispose();
        for(Texture t:buttons.values())t.dispose();
        for(Texture t:portraits.values())t.dispose();
    }
}

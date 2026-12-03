package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import io.TranHoaiNam.assets.MenuTextures;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import java.util.HashMap;
import java.util.Map;

/** Bộ UI riêng: nền, cá nền, kính trong, khung gỗ, nút và chữ đều là lớp độc lập. */
final class OceanUi {
    private static final String DIR="images/ui/profile/";
    static final Color CREAM = new Color(1f,.94f,.74f,1f);
    static final Color WHITE = new Color(.94f,.99f,1f,1f);
    private static final Color DISABLED_LABEL = new Color(.68f,.77f,.82f,1);
    final BitmapFont font = new BitmapFont(Gdx.files.internal(DIR+"ui_font.fnt"));
    private final GlyphLayout layout = new GlyphLayout();
    private final Map<String,Texture> art = new HashMap<>();
    private final TextureRegion[][] players = new TextureRegion[2][];
    private final Texture[] playerTextures = new Texture[2];
    OceanUi() {
        for (String name : new String[]{"logo","choose_panel","name_panel","menu_panel","banner","shell","starfish","kelp","coral","card_normal","card_selected","button_blue","button_gold","button_green","button_red","input","empty_slot","audio_panel","nameplate","medal_star","trophy"}) {
            Texture t = MenuTextures.get(Gdx.files.internal(DIR+name+".png"));
            t.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest); art.put(name,t);
        }
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
        for(int i=0;i<2;i++) {
            String folder=i==0?"player":"player_firefish";
            Texture t = MenuTextures.get(Gdx.files.internal("images/"+folder+"/Swim/Swim_sheet.png"));
            t.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
            playerTextures[i]=t; players[i]=new TextureRegion[24];
            int w=t.getWidth()/24;
            for(int f=0;f<24;f++) {
                players[i][f]=new TextureRegion(t,f*w,0,w,t.getHeight());
                // Sprite cá xanh gốc quay trái; avatar luôn quay phải như Firefish.
                if(i==0)players[i][f].flip(true,false);
            }
        }
    }
    // Tọa độ UI từ trên xuống để bố trí dễ theo mẫu. Bob dùng chung khi vẽ và bắt chuột.
    static Rectangle r(float x,float y,float w,float h){return new Rectangle(x,y,w,h);}
    static float bob(float time){return Math.round(MathUtils.sin(time*1.55f)*4f);}
    static boolean hit(Rectangle r,Vector2 mouse,float bob){return r.contains(mouse.x,720f-mouse.y-bob);}
    void image(SpriteBatch b,String name,float x,float y,float w,float h){
        b.setColor(Color.WHITE);b.draw(art.get(name),Math.round(x),Math.round(720-y-h),Math.round(w),Math.round(h));
    }
    void image(SpriteBatch b,String name,Rectangle r,float dy){image(b,name,r.x,r.y+dy,r.width,r.height);}
    void sway(SpriteBatch b,String name,float x,float y,float w,float h,float angle){
        Texture t=art.get(name);b.setColor(Color.WHITE);
        b.draw(t,x,720-y-h,w/2f,4f,w,h,1,1,angle,0,0,t.getWidth(),t.getHeight(),false,false);
    }
    void label(SpriteBatch b,String text,float cx,float cy,float size,Color color,float maxWidth){
        font.getData().setScale(size/38f);layout.setText(font,text);
        if(layout.width>maxWidth){font.getData().setScale(size/38f*maxWidth/layout.width);layout.setText(font,text);}
        float x=Math.round(cx-layout.width/2f),y=Math.round(720-cy+layout.height/2f);
        font.setColor(.025f,.07f,.13f,.95f);font.draw(b,text,x+1f,y-2f);
        font.setColor(color);font.draw(b,text,x,y);font.setColor(Color.WHITE);
    }
    void button(SpriteBatch b,Rectangle r,String label,String kind,boolean enabled,Vector2 mouse,float dy){
        boolean over=enabled&&hit(r,mouse,dy);
        Texture t=art.get("button_"+kind);
        if(!enabled)b.setColor(.48f,.60f,.65f,.82f);else if(over)b.setColor(1f,1f,.82f,1f);else b.setColor(Color.WHITE);
        // 3-slice: giữ đầu nút tròn, chỉ kéo giãn phần giữa, tránh méo nút dài/ngắn.
        int sw=t.getWidth(), sh=t.getHeight(), cap=24;
        float x=Math.round(r.x), y=Math.round(720-r.y-dy-r.height);
        float w=Math.round(r.width), h=Math.round(r.height);
        float edge=Math.min(Math.round(cap*h/sh),(int)((w-1)/2));
        b.draw(t,x,y,edge,h,0,0,cap,sh,false,false);
        b.draw(t,x+edge,y,w-2*edge,h,cap,0,sw-2*cap,sh,false,false);
        b.draw(t,x+w-edge,y,edge,h,sw-cap,0,cap,sh,false,false);
        b.setColor(Color.WHITE);
        label(b,label,r.x+r.width/2f,r.y+dy+r.height/2f-1,Math.min(29,r.height*.49f),enabled?CREAM:DISABLED_LABEL,r.width-32);
    }
    void logo(SpriteBatch b,float cx,float y,float w){image(b,"logo",cx-w/2,y,w,w*118f/325f);}
    void panel(SpriteBatch b,String kind,Rectangle r,float dy,float time){
        image(b,kind,r,dy);
        image(b,"shell",r.x+r.width-146,r.y+dy-30,85,75);
        image(b,"starfish",r.x+28,r.y+dy-27,75,70);
        sway(b,"kelp",r.x+r.width-84,r.y+dy-14,67,81,MathUtils.sin(time*1.4f)*5f);
        sway(b,"kelp",r.x+17,r.y+dy+r.height-98,79,94,MathUtils.sin(time*1.4f+2)*5f);
        image(b,"coral",r.x+13,r.y+dy+r.height-65,91,74);
        image(b,"coral",r.x+r.width-104,r.y+dy+r.height-65,91,74);
    }
    void heading(SpriteBatch b,String title,float cy,float width){
        image(b,"banner",640-width/2,cy-36,width,72);
        label(b,title,640,cy,34,CREAM,width-40);
    }
    void fish(SpriteBatch b,int level,float cx,float cy,float maxW,float maxH,float time){
        TextureRegion f=players[level<=4?0:1][(int)(time*15)%24];
        float scale=Math.min(maxW/f.getRegionWidth(),maxH/f.getRegionHeight());
        float w=f.getRegionWidth()*scale,h=f.getRegionHeight()*scale;
        float x=cx+MathUtils.sin(time*.92f)*12f,y=cy+MathUtils.sin(time*1.7f)*4f;
        b.setColor(Color.WHITE);b.draw(f,Math.round(x-w/2),Math.round(720-y-h/2),Math.round(w),Math.round(h));
    }
    void dispose(){font.dispose();}
}

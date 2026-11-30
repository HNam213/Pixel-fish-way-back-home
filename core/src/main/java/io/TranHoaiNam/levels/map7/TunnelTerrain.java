package io.TranHoaiNam.levels.map7;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.assets.GameAssets;
import java.util.ArrayList;
import java.util.List;

/** Địa hình riêng Map 7. Sprite và hitbox dùng chung vị trí, kích thước và hướng lật. */
public final class TunnelTerrain {
    public static final float HEIGHT = 720f;
    private static final String ROOT = "images/map7/v3/";
    private static final float STEP = 290f;
    private final Art[] rocks = new Art[16], crystals = new Art[8], weeds = new Art[5];
    private final TextureRegion rockBacking;
    private static final float EDGE_DEPTH=38f;
    private final List<Piece> pieces = new ArrayList<>();
    private float next;

    /** Mỗi frame lưu mặt nạ alpha rút gọn: bỏ vùng trong suốt, không dùng hitbox chữ nhật. */
    private static final class Art {
        final TextureRegion[] frames;
        final boolean[][] masks;
        final int mw, mh;
        Art(GameAssets assets, String file, int cols, int rows) {
            Animation<TextureRegion> anim = assets.gridAnimation(ROOT + file, cols, rows, .08f);
            frames = anim.getKeyFrames();
            int fw = frames[0].getRegionWidth(), fh = frames[0].getRegionHeight();
            mw = Math.min(80, fw); mh = Math.min(80, fh);
            masks = new boolean[frames.length][mw * mh];
            Pixmap pix = new Pixmap(Gdx.files.internal(ROOT + file));
            for (int f = 0; f < frames.length; f++) {
                int ox = (f % cols) * fw, oy = (f / cols) * fh;
                for (int y = 0; y < mh; y++) for (int x = 0; x < mw; x++) {
                    int sx = ox + Math.min(fw-1, (int)((x+.5f)*fw/mw));
                    int sy = oy + Math.min(fh-1, (int)((y+.5f)*fh/mh));
                    masks[f][y*mw+x] = (pix.getPixel(sx, sy) & 255) >= 160;
                }
            }
            pix.dispose();
        }
    }
    private static final class Piece {
        Art a; float x,y,w,h,phase,rate; boolean weed, flipY, flipX;
        int frame(float t) { return (int)((t+phase)*rate) % a.frames.length; }
        boolean opaque(float px,float py,int frame) {
            float u=(px-x)/w,v=(py-y)/h;
            if(u<0||u>=1||v<0||v>=1)return false;
            int ix=Math.min(a.mw-1,(int)((flipX?1-u:u)*a.mw));
            int iy=Math.min(a.mh-1,(int)((flipY?v:1-v)*a.mh));
            return a.masks[frame][iy*a.mw+ix];
        }
        boolean touches(float cx,float cy,float rx,float ry,float t) {
            if(cx+rx<x||cx-rx>x+w||cy+ry<y||cy-ry>y+h)return false;
            int f=frame(t);
            // Kiểm tra các ô alpha có giao với thân cá (ellipse), không tính vây trang trí.
            int x0=Math.max(0,(int)((cx-rx-x)/w*a.mw));
            int x1=Math.min(a.mw-1,(int)((cx+rx-x)/w*a.mw));
            int y0=Math.max(0,(int)((cy-ry-y)/h*a.mh));
            int y1=Math.min(a.mh-1,(int)((cy+ry-y)/h*a.mh));
            for(int iy=y0;iy<=y1;iy++)for(int ix=x0;ix<=x1;ix++){
                float px=x+(ix+.5f)*w/a.mw,py=y+(iy+.5f)*h/a.mh;
                float dx=(px-cx)/rx,dy=(py-cy)/ry;
                if(dx*dx+dy*dy<=1f&&opaque(px,py,f))return true;
            }
            return false;
        }
        void draw(SpriteBatch b,float t){
            b.draw(a.frames[frame(t)],x,y,w/2,h/2,w,h,flipX?-1:1,flipY?-1:1,0);
        }
    }
    public TunnelTerrain(GameAssets assets){
        rockBacking=new TextureRegion(assets.texture(ROOT+"rock_backing.png"));
        for(int i=0;i<rocks.length;i++)rocks[i]=new Art(assets,"rock_"+i+".png",1,1);
        for(int i=0;i<crystals.length;i++)crystals[i]=new Art(assets,"crystal_"+i+".png",1,1);
        for(int i=0;i<weeds.length;i++)weeds[i]=new Art(assets,"weed_"+i+".png",6,4);
    }
    public void reset(){pieces.clear();next=-120;}
    private Piece add(Art a,float x,float y,float w,float h,boolean weed,boolean flipY){
        Piece p=new Piece();p.a=a;p.x=x;p.y=y;p.w=w;p.h=h;p.weed=weed;p.flipY=flipY;
        p.phase=MathUtils.random(0,2f);p.rate=MathUtils.random(10f,15f);pieces.add(p);return p;
    }
    /** Sinh đoạn mới trước camera, xóa đoạn cũ. Cố ý tránh hai cọc dài đối diện nhau. */
    public void ensure(float left,float viewW){
        while(next<left+viewW*2+300){
            float hTop=MathUtils.random(110f,150f),hBottom=MathUtils.random(110f,150f);
            int[] topIds={0,1,2,3}; int[] bottomIds={4,5,6,7,12,13,14,15};
            Piece top=add(rocks[topIds[MathUtils.random(topIds.length-1)]],next,HEIGHT-hTop+12,STEP+95,hTop,false,false);
            Piece bottom=add(rocks[bottomIds[MathUtils.random(bottomIds.length-1)]],next,-12,STEP+95,hBottom,false,false);
            boolean crystalTop=MathUtils.randomBoolean();
            if(MathUtils.random()<.82f) decor(crystalTop?top:bottom,crystalTop,true,next+STEP*.43f);
            if(MathUtils.random()<.83f) decor(crystalTop?bottom:top,!crystalTop,false,next+STEP*.70f);
            next+=STEP;
        }
        pieces.removeIf(p->p.x+p.w<left-450);
    }
    private void decor(Piece base,boolean top,boolean solid,float cx){
        float edge=top?HEIGHT:0;
        // Lấy mép đá thật tại vùng gắn gốc để tránh pha lê/tảo bị treo giữa nước.
        float sum=0;int count=0;
        for(int k=-2;k<=2;k++){
            float xx=cx+k*5;float found=top?HEIGHT:0;
            for(int j=0;j<=(int)base.h;j+=2){
                float yy=top?base.y+j:base.y+base.h-j;
                if(base.opaque(xx,yy,0)){found=yy;break;}
            }
            if(found!= (top?HEIGHT:0)){sum+=found;count++;}
        }
        if(count>0)edge=sum/count;else edge=top?base.y+base.h*.4f:base.y+base.h*.6f;
        Art a=solid?crystals[MathUtils.random(top?0:4,top?3:7)]:weeds[MathUtils.random(4)];
        float h=solid?MathUtils.random(84f,124f):MathUtils.random(95f,148f);
        float w=h*a.frames[0].getRegionWidth()/a.frames[0].getRegionHeight();
        add(a,cx-w/2,top?edge-h+19:edge-19,w,h,!solid,top&&!solid);
    }
    public boolean blocked(float x,float y,float rx,float ry,float t){
        if(y-ry<EDGE_DEPTH||y+ry>HEIGHT-EDGE_DEPTH)return true;
        for(Piece p:pieces)if(!p.weed&&p.touches(x,y,rx,ry,t))return true;
        return false;
    }
    public boolean slow(float x,float y,float rx,float ry,float t){
        for(Piece p:pieces)if(p.weed&&p.touches(x,y,rx,ry,t))return true;
        return false;
    }
    public float safeY(float x,float prefer,float rx,float ry,float t){
        for(int d=0;d<=360;d+=5){
            float a=prefer+d,b=prefer-d;
            if(!blocked(x,a,rx,ry,t))return a;
            if(d>0&&!blocked(x,b,rx,ry,t))return b;
        }
        return HEIGHT/2;
    }
    public void draw(SpriteBatch b,float left,float right,float t){
        // Lớp đá nền liên tục, che phần trong suốt ở mép sprite. Không thay đổi hình dáng vật cản.
        float tileW=180f;
        int start=(int)Math.floor(left/tileW)-1,end=(int)Math.ceil(right/tileW)+1;
        for(int i=start;i<=end;i++){
            b.draw(rockBacking,i*tileW,0,tileW/2,EDGE_DEPTH/2,tileW,EDGE_DEPTH,(i&1)==0?1:-1,1,0);
            b.draw(rockBacking,i*tileW,HEIGHT-EDGE_DEPTH,tileW/2,EDGE_DEPTH/2,tileW,EDGE_DEPTH,(i&1)==0?1:-1,-1,0);
        }
        for(Piece p:pieces)if(p.x+p.w>=left&&p.x<=right&&!p.weed)p.draw(b,t);
        for(Piece p:pieces)if(p.x+p.w>=left&&p.x<=right&&p.weed)p.draw(b,t);
    }
}

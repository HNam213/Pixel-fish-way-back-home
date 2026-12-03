package io.TranHoaiNam.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.TranHoaiNam.assets.MenuTextures;

/** Small pixel-art building blocks drawn individually, with the approved menu font. */
final class HudSkin {
    static final int CREAM=0xffedb5, MUTED=0xb7dce0, MINT=0xb4f7b1, GOLD=0xffd977;
    static final int CYAN=0xb4f4ff, ORANGE=0xffbd84, DARK=0x052637;
    private static final int[][] CORNERS=cornerMasks();
    private static final int[] BOLT={0x0c,0x1c,0x38,0x38,0x7e,0x3e,0x1c,0x18,0x30};
    private final Texture pixel;
    private final BitmapFont font;
    private final GlyphLayout layout=new GlyphLayout();
    private final float capHeight;

    HudSkin(Texture pixel){
        this.pixel=pixel;
        Texture atlas=MenuTextures.get(Gdx.files.internal("images/ui/profile/ui_font.png"));
        atlas.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
        font=new BitmapFont(Gdx.files.internal("images/ui/profile/ui_font.fnt"),new TextureRegion(atlas),false);
        // Each HUD owns only Java font/layout state. Main owns the shared atlas through MenuTextures.
        font.setOwnsTexture(false);
        font.setUseIntegerPositions(true);
        capHeight=font.getCapHeight();
    }

    private static int[][] cornerMasks(){
        int[][] masks=new int[25][];
        for(int radius=1;radius<masks.length;radius++){
            masks[radius]=new int[radius];
            for(int row=0;row<radius;row++){
                float dy=radius-row-.5f;
                int inset=(int)Math.ceil(radius-Math.sqrt(radius*radius-dy*dy));
                masks[radius][row]=radius>=6?Math.min(radius,(inset+1)/2*2):inset;
            }
        }
        return masks;
    }

    void rect(SpriteBatch b,float x,float y,float w,float h,int rgb){rect(b,x,y,w,h,rgb,1f);}
    void rect(SpriteBatch b,float x,float y,float w,float h,int rgb,float alpha){
        if(w<=0||h<=0)return;
        b.setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,alpha);
        b.draw(pixel,Math.round(x),Math.round(y),Math.round(w),Math.round(h));
    }

    void rounded(SpriteBatch b,float x,float y,float w,float h,int radius,int rgb){
        int iw=Math.round(w),ih=Math.round(h);
        radius=Math.min(24,Math.min(radius,Math.min(iw,ih)/2));
        if(radius<1){rect(b,x,y,iw,ih,rgb);return;}
        rect(b,x,y+radius,iw,ih-2*radius,rgb);
        int[] mask=CORNERS[radius];
        for(int row=0;row<radius;){
            int inset=mask[row],end=row+1;
            while(end<radius&&mask[end]==inset)end++;
            rect(b,x+inset,y+row,iw-2*inset,end-row,rgb);
            rect(b,x+inset,y+ih-end,iw-2*inset,end-row,rgb);
            row=end;
        }
    }

    void dock(SpriteBatch b,float w,float bottom,float h){
        rect(b,0,bottom,w,h,0x073145);
        rect(b,0,bottom,w,3,0x031b29);
        rect(b,0,bottom+3,w,2,0x2d687a);
        rect(b,0,bottom+h-3,w,3,0x17516a);
        // Subtle seams in the water behind the four wooden instruments.
        for(int x=24;x<w;x+=96){
            rect(b,x,bottom+h-6,18,1,0x2b7387);
            rect(b,x+30,bottom+4,11,1,0x245d70);
        }
    }

    void panel(SpriteBatch b,float x,float y,float w,float h){
        rounded(b,x+1,y-2,w,h,10,0x031c29);
        rounded(b,x,y,w,h,10,0x34251c);
        rounded(b,x+2,y+2,w-4,h-4,8,0x8e542e);
        rounded(b,x+3,y+5,w-6,h-7,7,0xd99b56);
        rounded(b,x+5,y+5,w-10,h-10,6,0xf0bf7b);
        rounded(b,x+7,y+7,w-14,h-14,5,0x4c3c2b);
        rounded(b,x+8,y+8,w-16,h-16,4,0x052f45);
        rounded(b,x+9,y+10,w-18,h-19,4,0x0a4860);
        rounded(b,x+10,y+h-29,w-20,18,3,0x1b6e88);
        rect(b,x+11,y+h-29,w-22,6,0x175f79);
        rect(b,x+10,y+10,w-20,8,0x0a3d53);
        rect(b,x+12,y+h-11,w-24,1,0x4a9caf);
        rect(b,x+7,y+10,1,h-22,0x214b54);
        // Unequal short grain lines keep the wood from reading as a flat UI border.
        rect(b,x+14,y+h-4,26,1,0xffdca0);
        rect(b,x+w-57,y+h-4,36,1,0xffdca0);
        rect(b,x+42,y+3,19,1,0x633a24);
        rect(b,x+w-44,y+3,15,1,0x633a24);
        rect(b,x+3,y+16,2,7,0xf4be75);
        rect(b,x+w-5,y+h-27,2,9,0x70432b);
        rivet(b,x+5,y+7);rivet(b,x+w-8,y+7);
    }

    private void rivet(SpriteBatch b,float x,float y){
        rect(b,x,y,3,3,0x4e301f);rect(b,x,y+1,2,2,0xffda8b);
    }

    void meter(SpriteBatch b,float x,float y,float w,float h,float fill,int base,int bright){
        rounded(b,x,y-1,w,h+2,7,0x022031);
        rounded(b,x,y,w,h,6,0x4c92a0);
        rounded(b,x+1,y+1,w-2,h-2,5,0x062d43);
        rounded(b,x+3,y+3,w-6,h-6,4,0x0f4054);
        rect(b,x+7,y+h-5,w-14,1,0x275b6c);
        float amount=Math.round(Math.max(0,w-6)*Math.max(0,Math.min(1,fill)));
        if(amount>=1){
            int r=(int)Math.min(4,amount/2);
            rounded(b,x+3,y+3,amount,h-6,r,base);
            if(amount>4){
                rounded(b,x+4,y+h-9,amount-2,5,2,bright);
                rect(b,x+6,y+h-6,Math.max(0,amount-6),1,0xd5ffe0);
                rect(b,x+5,y+4,Math.max(0,amount-4),1,0x23775c);
            }
        }
    }

    void smallMeter(SpriteBatch b,float x,float y,float w,float h,float fill,int base){
        rounded(b,x,y,w,h,5,0x032839);
        rounded(b,x+1,y+1,w-2,h-2,4,0x2f6b7c);
        rounded(b,x+2,y+2,w-4,h-4,3,0x092f44);
        float amount=Math.round((w-6)*Math.max(0,Math.min(1,fill)));
        if(amount>0){
            rounded(b,x+3,y+3,amount,h-6,(int)Math.min(3,amount/2),base);
            if(amount>5)rect(b,x+5,y+h-5,amount-4,1,0xd2f9dc);
        }
    }

    void well(SpriteBatch b,float cx,float cy,float size,boolean alive){
        float x=cx-size/2,y=cy-size/2;
        int r=Math.round(size/2);
        rounded(b,x,y-2,size,size,r,0x032332);
        rounded(b,x,y,size,size,r,alive?0xb78044:0x3b6875);
        rounded(b,x+1,y+2,size-2,size-3,r-1,alive?0xf4cb80:0x65919a);
        rounded(b,x+3,y+3,size-6,size-6,r-3,0x042b40);
        rounded(b,x+5,y+5,size-10,size-10,r-5,alive?0x125873:0x163d4d);
        rect(b,cx-size*.18f,cy+size*.27f,size*.28f,2,alive?0x4d9bad:0x33616d);
    }

    void coin(SpriteBatch b,float cx,float cy,float pulse){
        well(b,cx,cy,37,true);
        rounded(b,cx-12,cy-12,24,24,12,0x8e531e);
        rounded(b,cx-11,cy-10,22,22,11,0xffcd60);
        rounded(b,cx-8,cy-7,16,16,8,0xffefb4);
        rounded(b,cx-5,cy-4,10,10,5,0xfff8d8);
        rect(b,cx-7,cy+4,5,4,0xffffff);
        rect(b,cx+5,cy-7,3,3,0xe7aa44);
        if(pulse>.2f){rect(b,cx+15,cy+10,2,6,0xfff4ae);rect(b,cx+13,cy+12,6,2,0xfff4ae);}
    }

    void skillIcon(SpriteBatch b,float cx,float cy,boolean suction,boolean ready,boolean active,float time){
        well(b,cx,cy,37,ready||active);
        if(suction){
            for(int i=0;i<23;i++){
                float angle=i*.36f+(active?time*2f:.25f);
                float radius=11f-i*.32f;
                float x=Math.round(cx+(float)Math.cos(angle)*radius),y=Math.round(cy+(float)Math.sin(angle)*radius);
                rect(b,x+1,y-1,3,3,0x06354b);
                rect(b,x,y,3,3,i<10?0x82eaff:0xd0fcff);
            }
            rect(b,cx-1,cy-1,3,3,0xffffff);
        }else{
            float left=cx-8,top=cy+10;
            for(int row=0;row<BOLT.length;row++)for(int bit=0;bit<7;bit++)if((BOLT[row]&(1<<(6-bit)))!=0){
                rect(b,left+bit*2+1,top-row*2-1,2,2,0x70441d);
                rect(b,left+bit*2,top-row*2,2,2,ready?0xffdf74:0xe6b867);
            }
            rect(b,cx,cy+8,2,4,0xfff3bd);
        }
    }

    void keycap(SpriteBatch b,float x,float y,float w,float h){
        rounded(b,x,y-1,w,h,4,0x032433);
        rounded(b,x,y,w,h,4,0x8bbdc3);
        rounded(b,x+1,y+2,w-2,h-3,3,0x1b5d75);
        rect(b,x+4,y+h-3,w-8,1,0x4f93a1);
    }

    void badge(SpriteBatch b,float x,float y,float w,float h){
        rounded(b,x,y,w,h,5,0x56391f);
        rounded(b,x+1,y+2,w-2,h-3,4,0xd9a046);
        rect(b,x+5,y+h-3,w-10,1,0xffd882);
    }

    void fishMark(SpriteBatch b,float x,float cy){
        rounded(b,x+5,cy-4,15,8,4,0x91e6d7);
        rect(b,x+1,cy-5,3,10,0x65c5c3);rect(b,x+4,cy-3,3,6,0x91e6d7);
        rect(b,x+16,cy+1,2,2,0x082f43);rect(b,x+10,cy+4,5,2,0xc6ffe4);
    }

    float textLeft(SpriteBatch b,String text,float x,float cy,float maxWidth,float height,int rgb){
        return text(b,text,x,cy,maxWidth,height,rgb,1f,-1);
    }
    float textRight(SpriteBatch b,String text,float x,float cy,float maxWidth,float height,int rgb){
        return text(b,text,x,cy,maxWidth,height,rgb,1f,1);
    }
    float textCenter(SpriteBatch b,String text,float x,float cy,float maxWidth,float height,int rgb){
        return text(b,text,x,cy,maxWidth,height,rgb,1f,0);
    }
    float measure(String text,float height){
        font.getData().setScale(height/Math.max(1,capHeight));layout.setText(font,text);return layout.width;
    }
    float text(SpriteBatch b,String text,float anchor,float cy,float maxWidth,float height,int rgb,float alpha,int alignment){
        float scale=height/Math.max(1,capHeight);
        font.getData().setScale(scale);layout.setText(font,text);
        if(layout.width>maxWidth){font.getData().setScale(scale*maxWidth/layout.width);layout.setText(font,text);}
        float x=alignment<0?anchor:alignment>0?anchor-layout.width:anchor-layout.width*.5f;
        float y=cy+layout.height*.5f;
        b.setColor(Color.WHITE);
        font.setColor(.015f,.10f,.15f,alpha*.95f);
        font.draw(b,text,Math.round(x+1),Math.round(y-(height>23?2:1)));
        font.setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,alpha);
        font.draw(b,text,Math.round(x),Math.round(y));
        return layout.width;
    }
}

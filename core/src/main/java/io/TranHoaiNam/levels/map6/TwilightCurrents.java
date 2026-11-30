package io.TranHoaiNam.levels.map6;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/** Dòng hải lưu riêng Map 6, cùng thông số cơ bản với Map 5 V3. */
final class TwilightCurrents {
    private static final int COUNT=4;
    private static final float HALF_H=85f, SPEED=160f;
    private final TextureRegion pixel;
    private final float width,height;
    private final float[] wait=new float[COUNT],left=new float[COUNT],x=new float[COUNT],y=new float[COUNT],dir=new float[COUNT],length=new float[COUNT];
    private boolean first;
    TwilightCurrents(TextureRegion pixel,float width,float height){this.pixel=pixel;this.width=width;this.height=height;}
    void reset(){first=true;for(int i=0;i<COUNT;i++){left[i]=0f;wait[i]=MathUtils.random(.4f,2.5f);}}
    void update(float dt,float playerX,float playerY){
        for(int i=0;i<COUNT;i++){
            if(left[i]>0f){left[i]=Math.max(0f,left[i]-dt);if(left[i]==0f)wait[i]=MathUtils.random(1f,3.8f);}
            else if((wait[i]-=dt)<=0f){
                left[i]=MathUtils.random(2.5f,5f);length[i]=MathUtils.random(650f,1050f);float half=length[i]*.5f;
                if(first){x[i]=MathUtils.clamp(playerX+MathUtils.random(-250f,250f),half,width-half);y[i]=MathUtils.clamp(playerY+MathUtils.random(-180f,180f),HALF_H,height-HALF_H);first=false;}
                else{x[i]=MathUtils.random(half,width-half);y[i]=MathUtils.random(HALF_H,height-HALF_H);}
                dir[i]=MathUtils.randomBoolean()?1f:-1f;
            }
        }
    }
    float driftX(float xx,float yy){float sum=0f;for(int i=0;i<COUNT;i++)if(left[i]>0f&&Math.abs(xx-x[i])<length[i]*.5f&&Math.abs(yy-y[i])<HALF_H)sum+=dir[i]*SPEED;return MathUtils.clamp(sum,-240f,240f);}
    private void line(SpriteBatch b,float x,float y,float x2,float y2,float w){float dx=x2-x,dy=y2-y;b.draw(pixel,x,y-w*.5f,0,w*.5f,(float)Math.sqrt(dx*dx+dy*dy),w,1,1,MathUtils.atan2(dy,dx)*MathUtils.radiansToDegrees);}
    void draw(SpriteBatch b,float time){
        for(int j=0;j<COUNT;j++)if(left[j]>0f){float start=x[j]-length[j]*.5f,fade=Math.min(1f,left[j]*2f);
            for(int i=0;i<26;i++){
                float progress=((i*.177f+time*.38f*dir[j])%1f+1f)%1f;
                float xx=start+progress*length[j],yy=y[j]+MathUtils.sin(i*2.1f+time)*67f;
                float end=MathUtils.clamp(xx+dir[j]*50f,start,start+length[j]);
                b.setColor(.42f,.90f,1f,fade*(.32f+MathUtils.sin(progress*MathUtils.PI)*.34f));line(b,xx,yy,end,yy+3,3f);
                if(i%4==0){line(b,end,yy+3,end-dir[j]*9,yy+10,2f);line(b,end,yy+3,end-dir[j]*9,yy-4,2f);}
            }
        }
        b.setColor(Color.WHITE);
    }
}

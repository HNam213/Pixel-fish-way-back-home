package io.TranHoaiNam.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.entities.EnemyFish;
import io.TranHoaiNam.entities.Player;
import java.util.List;

/** Map 5 only. Hazards and suction use world coordinates, not camera coordinates. */
public final class ReefEnvironment {
    private static final float LIMIT=1.5f, RADIUS=160f, WARNING=1.15f, EEL_WIDTH=440f, EEL_HEIGHT=180f, EEL_SPEED=365f;
    private static final float[] AX={440,735,1320,1930,2600,3050};
    private static final float[] AY={460,465,290,275,335,235};
    private static final float[] CX={480,1650,2900}, CY={625,380,460};
    private final Main game;
    private final float width,height;
    private final Texture glow;
    private final TextureRegion eelClip=new TextureRegion();
    private static final int CURRENT_COUNT=4;
    private static final float CURRENT_SPEED=160f, CURRENT_HALF_HEIGHT=85f;
    private final float[] currentWait=new float[CURRENT_COUNT], currentLeft=new float[CURRENT_COUNT],
            currentX=new float[CURRENT_COUNT], currentY=new float[CURRENT_COUNT],
            currentDir=new float[CURRENT_COUNT], currentLength=new float[CURRENT_COUNT];
    private final TextureRegion pixel;
    private final Animation<TextureRegion> eel, eelBite, anemone, shrimp;
    private final float[] eelBiteLeft=new float[3];
    private final float[] caveClock=new float[3], eelAge=new float[3], eelX=new float[3],eelY=new float[3];
    private final boolean[] eelRight=new boolean[3];
    private float time,held,shrimpWait,shrimpAge,shrimpX,shrimpY,shrimpDir;
    private boolean sucking,locked,exhaustion,shrimpLive;
    private int shrimpCount,shrimpLimit;
    public ReefEnvironment(GameAssets assets,Main game,float width,float height){
        this.game=game;this.width=width;this.height=height;
        glow=assets.texture("images/map5/shrimp_glow.png"); pixel=new TextureRegion(assets.solid());
        eel=assets.gridAnimation("images/map5/eel.png",12,2,.045f);
        eelBite=assets.gridAnimation("images/map5/eel_bite.png",12,2,.024f);
        anemone=assets.gridAnimation("images/map5/anemone.png",12,1,.11f);
        shrimp=assets.gridAnimation("images/map5/shrimp.png",24,1,.055f);
        reset();
    }
    public void reset(){
        time=held=shrimpAge=0; sucking=locked=exhaustion=shrimpLive=false;
        shrimpWait=MathUtils.random(12f,22f); shrimpCount=0; shrimpLimit=MathUtils.random(1,2);
        for(int i=0;i<3;i++){caveClock[i]=MathUtils.random(5f,13f)+i*2; eelAge[i]=-1;eelBiteLeft[i]=0f;}
        for(int j=0;j<CURRENT_COUNT;j++){
            currentWait[j]=MathUtils.random(.4f,2.5f);currentLeft[j]=0;
        }
    }
    public void cancelSuction(){sucking=false; held=0; locked=true;}
    public boolean consumeExhaustion(){boolean v=exhaustion;exhaustion=false;return v;}
    private static int fishTier(float size){return size>=250?4:size>=140?3:size>=90?2:1;}
    private static int playerTier(float size){return size>=170?3:size>=110?2:1;}
    public void update(float dt,Player p,List<EnemyFish> fish,float camX,float camY,float viewW,float viewH){
        time+=dt;
        boolean slow=false;
        for(int i=0;i<AX.length;i++) if(Math.abs(p.getX()-AX[i])<100+p.width()*.19f && Math.abs(p.getY()-(AY[i]+32))<85+p.getSize()*.18f) slow=true;
        p.setSpeedFactor(slow?.53f:1f);
        boolean down=Gdx.input.isButtonPressed(Input.Buttons.RIGHT);
        if(!down){held=0;locked=false;sucking=false;}
        else if(p.isStunned()||p.isRespawning()){sucking=false;held=0;locked=true;}
        else if(!locked){
            held+=dt;
            if(held>=LIMIT){held=LIMIT;sucking=false;locked=true;exhaustion=true;p.exhaustSuction();game.playReefStunSound();}
            else {
                if(!sucking)game.playReefSuctionSound();
                sucking=true;
                float mx=p.getX()+(p.isFacingRight()?1:-1)*p.width()*.35f, my=p.getY();
                for(EnemyFish f:fish){
                    if(f.isDying()||fishTier(f.getSize())>=playerTier(p.getSize())+2)continue;
                    float dx=f.getX()-mx,dy=f.getY()-my,dist=(float)Math.sqrt(dx*dx+dy*dy);
                    if(dist<RADIUS && dist>0.01f){
                        float strength=255f+120f*(1f-dist/RADIUS);
                        f.pullToward(mx,my,strength*dt);
                    }
                }
            }
        }
        boolean eelAte=false;
        for(int i=0;i<3;i++){
            if(eelAge[i]>=0){
                eelAge[i]+=dt;eelBiteLeft[i]=Math.max(0f,eelBiteLeft[i]-dt);
                float oldX=eelX[i];
                eelX[i]+=(eelRight[i]?1:-1)*EEL_SPEED*dt;
                // Dau di thang, than uon theo sprite. An ca cap 1-3, khong an grouper.
                for(EnemyFish f:fish) if(!f.isDying() && fishTier(f.getSize())<4
                        && headTouches(i,oldX,f.getX(),f.getY(),f.width(),f.getSize())) {
                    f.swallowedByFish(); eelAte=true; startEelBite(i);
                }
                if((eelRight[i] && eelX[i]>width+EEL_WIDTH) || (!eelRight[i] && eelX[i]<-EEL_WIDTH)){
                    eelAge[i]=-1;caveClock[i]=MathUtils.random(8f,17f);
                }
            }else{
                float old=caveClock[i]; caveClock[i]-=dt;
                if(old>WARNING && caveClock[i]<=WARNING && Math.abs(CX[i]-camX)<viewW*.65f && Math.abs(CY[i]-camY)<viewH*.65f)game.playReefWarningSound();
                if(caveClock[i]<=0){
                    eelRight[i]=i==0 || (i==1 && MathUtils.randomBoolean());
                    eelX[i]=CX[i];eelY[i]=CY[i];eelAge[i]=0;eelBiteLeft[i]=0f;
                }
            }
        }
        if(eelAte)game.playEatSound();
        if(shrimpLive){
            shrimpAge+=dt;shrimpX+=shrimpDir*1050f*dt;shrimpY+=MathUtils.sin(time*4f)*25f*dt;
            if(shrimpX<-100||shrimpX>width+100){shrimpLive=false;shrimpWait=MathUtils.random(42f,65f);}
        }else if(shrimpCount<shrimpLimit&&(shrimpWait-=dt)<=0){
            shrimpCount++;
            shrimpDir=MathUtils.randomBoolean()?1:-1;
            shrimpX=camX-shrimpDir*(viewW*.5f+100f);
            shrimpY=MathUtils.clamp(camY+MathUtils.random(-viewH*.24f,viewH*.24f),100f,height-100f);
            shrimpAge=0;shrimpLive=true;game.playRareAppearSound();
        }
    }
    /** Map 5: cap nhat dong nuoc truoc bong bong, cung mot trang thai moi frame. */
    public void updateCurrents(float dt,Player p,List<EnemyFish> fish){
        for(int j=0;j<CURRENT_COUNT;j++){
            if(currentLeft[j]>0f){
                currentLeft[j]=Math.max(0f,currentLeft[j]-dt);
                if(currentLeft[j]<=0f)currentWait[j]=MathUtils.random(1f,3.8f);
            }else if((currentWait[j]-=dt)<=0f){
                currentLeft[j]=MathUtils.random(2.5f,5f);
                currentLength[j]=MathUtils.random(650f,1050f);
                currentX[j]=MathUtils.random(currentLength[j]*.5f,width-currentLength[j]*.5f);
                // Toan bo chieu cao map, khong gioi han o nua tren.
                currentY[j]=MathUtils.random(CURRENT_HALF_HEIGHT,height-CURRENT_HALF_HEIGHT);
                currentDir[j]=MathUtils.randomBoolean()?1f:-1f;
            }
        }
        if(!p.isRespawning()){
            float drift=currentDriftX(p.getX(),p.getY())*dt;
            if(drift!=0f)p.setPosition(p.getX()+drift,p.getY());
        }
        for(EnemyFish f:fish){
            if(f.isDying())continue;
            float drift=currentDriftX(f.getX(),f.getY())*dt*.85f;
            if(drift!=0f)f.pullToward(f.getX()+Math.signum(drift)*1000f,f.getY(),Math.abs(drift));
        }
    }
    /** Van toc ngang cua dong nuoc tai vi tri world; gioi han luc khi nhieu dong giao nhau. */
    public float currentDriftX(float x,float y){
        float drift=0f;
        for(int j=0;j<CURRENT_COUNT;j++){
            if(currentLeft[j]>0f && inCurrent(j,x,y))drift+=currentDir[j]*CURRENT_SPEED;
        }
        return MathUtils.clamp(drift,-240f,240f);
    }
    private boolean inCurrent(int j,float x,float y){
        return Math.abs(x-currentX[j])<currentLength[j]*.5f && Math.abs(y-currentY[j])<CURRENT_HALF_HEIGHT;
    }
    private boolean headTouches(int i,float oldX,float x,float y,float w,float h){
        float dir=eelRight[i]?1f:-1f;
        if((x-CX[i])*dir<-15f || (eelX[i]-CX[i])*dir<12f)return false;
        float rx=27f+w*.22f, ry=22f+h*.24f;
        float closest=MathUtils.clamp(x,Math.min(oldX,eelX[i]),Math.max(oldX,eelX[i]));
        float dx=(x-closest)/rx,dy=(y-eelY[i])/ry;
        return dx*dx+dy*dy<=1f;
    }
    private void startEelBite(int i){if(eelBiteLeft[i]<=0f)eelBiteLeft[i]=eelBite.getAnimationDuration();}
    public boolean hitsPlayer(Player p){
        if(!p.canBeHurt())return false;
        for(int i=0;i<3;i++)if(eelAge[i]>=0 && headTouches(i,eelX[i],p.getX(),p.getY(),p.width(),p.getSize())){startEelBite(i);return true;}
        return false;
    }
    public boolean takeShrimp(Player p){
        if(!shrimpLive||p.isStunned()||p.isRespawning())return false;
        if(Math.abs(shrimpX-p.getX())<p.width()*.34f+25 && Math.abs(shrimpY-p.getY())<p.getSize()*.35f+18){shrimpLive=false;shrimpWait=MathUtils.random(42f,65f);return true;}return false;
    }
    private void line(SpriteBatch b,float x,float y,float x2,float y2,float w){
        float dx=x2-x,dy=y2-y;float len=(float)Math.sqrt(dx*dx+dy*dy);
        b.draw(pixel,x,y-w*.5f,0,w*.5f,len,w,1,1,MathUtils.atan2(dy,dx)*MathUtils.radiansToDegrees);
    }
    public void drawBehind(SpriteBatch b,float camX,float camY){
        // Distant plankton/light layer scrolls at a different rate from the reef.
        b.setColor(.74f,1,1,.25f);
        for(int i=0;i<125;i++){
            float x=((i*173.17f+time*8f+camX*.16f)%width+width)%width;
            float y=((i*83.77f+time*3f+camY*.10f)%height+height)%height;
            b.draw(pixel,x,y,2+i%3,2+i%3);
        }
        for(int j=0;j<CURRENT_COUNT;j++) if(currentLeft[j]>0){
            float left=currentX[j]-currentLength[j]*.5f;
            for(int i=0;i<26;i++){
                float progress=((i*.177f+time*.38f*currentDir[j])%1f+1f)%1f;
                float x=left+progress*currentLength[j];
                float y=currentY[j]+MathUtils.sin(i*2.1f+time)*67;
                float end=MathUtils.clamp(x+currentDir[j]*50,left,left+currentLength[j]);
                b.setColor(.66f,1,1,.32f+MathUtils.sin(progress*MathUtils.PI)*.34f);
                line(b,x,y,end,y+3,3f);
                if(i%4==0){line(b,end,y+3,end-currentDir[j]*9,y+10,2f);line(b,end,y+3,end-currentDir[j]*9,y-4,2f);}
            }
        }
        b.setColor(Color.WHITE);
        // Cua hang nam san tren background, khong ve hang trung lap.
        for(int i=0;i<3;i++) if(eelAge[i]>=0)drawEel(b,i);
        // Bui hai quy lon nam truoc cua hang, chan mot phan duong boi.
        for(int i=0;i<AX.length;i++){
            io.TranHoaiNam.journal.JournalManager.observe("anemone",AX[i],AY[i],250,250);
            TextureRegion f=anemone.getKeyFrame(time+i*.31f,true);
            b.draw(f,AX[i]-125,AY[i]-115,250,250);
        }
        if(shrimpLive){
            float x=shrimpX,y=shrimpY;
            io.TranHoaiNam.journal.JournalManager.observe("golden_shrimp",x,y,96,72);
            b.setColor(1,1,1,.75f+.18f*MathUtils.sin(time*5));b.draw(glow,x-98,y-98,196,196);
            for(int i=0;i<10;i++){
                float phase=(time*1.7f+i*.173f)%1f;
                float sx=x-shrimpDir*phase*145f, sy=y+MathUtils.sin(i*2.7f+time)*30;
                float r=2f+4f*MathUtils.sin(phase*MathUtils.PI);
                b.setColor(1,.89f,.40f,1-phase);
                line(b,sx-r,sy,sx+r,sy,2f);line(b,sx,sy-r,sx,sy+r,2f);
            }
            b.setColor(Color.WHITE);
            b.draw(shrimp.getKeyFrame(time,true),x-48,y-36,48,36,96,72,shrimpDir,1,0);
        }
        b.setColor(Color.WHITE);
    }
    private void drawEel(SpriteBatch b,int i){
        io.TranHoaiNam.journal.JournalManager.observe("moray_eel",eelX[i],eelY[i],EEL_WIDTH,EEL_HEIGHT);
        TextureRegion frame=eelBiteLeft[i]>0f ? eelBite.getKeyFrame(eelBite.getAnimationDuration()-eelBiteLeft[i],false) : eel.getKeyFrame(eelAge[i],true);
        float traveled=Math.abs(eelX[i]-CX[i]);
        // Chi hien phan luon da ra khoi cua hang. Sprite tach rieng, khong mang theo da.
        float visible=Math.min(EEL_WIDTH,traveled+20f);
        int cols=Math.max(1,Math.min(frame.getRegionWidth(),Math.round(frame.getRegionWidth()*visible/EEL_WIDTH)));
        eelClip.setRegion(frame, frame.getRegionWidth() - cols, 0, cols, frame.getRegionHeight());
        if(!eelRight[i])eelClip.flip(true,false);
        float drawW=EEL_WIDTH*cols/frame.getRegionWidth();
        float x=eelRight[i]?eelX[i]+20f-drawW:eelX[i]-20f;
        b.draw(eelClip,x,eelY[i]-EEL_HEIGHT*.5f,drawW,EEL_HEIGHT);
    }
    public void drawWarnings(SpriteBatch b,BitmapFont font){
        for(int i=0;i<3;i++)if(eelAge[i]<0&&caveClock[i]<=WARNING){
            float x=CX[i],y=CY[i]+190;
            b.setColor(.12f,.02f,.03f,.9f);b.draw(pixel,x-13,y-5,26,42);
            b.setColor(1,.12f,.12f,1);b.draw(pixel,x-5,y+9,10,24);b.draw(pixel,x-5,y,10,6);
        } b.setColor(Color.WHITE);
    }
    public void drawSuction(SpriteBatch b,Player p){
        if(!sucking)return;
        float x=p.getX()+(p.isFacingRight()?1:-1)*p.width()*.35f,y=p.getY();
        // Spiral streams contract into the mouth, no opaque black halo.
        for(int i=0;i<8;i++){
            float phase=(time*1.45f+i/8f)%1f;
            float rad=RADIUS*(1-phase);
            float angle=i*2.39996f+time*1.5f;
            float a=angle,xx=x+MathUtils.cos(a)*rad,yy=y+MathUtils.sin(a)*rad*.76f;
            b.setColor(.37f,.95f,1,.18f+.65f*phase);
            for(int j=1;j<=10;j++){
                float rr=rad*(1-j*.047f),aa=a+j*.10f;
                float nx=x+MathUtils.cos(aa)*rr,ny=y+MathUtils.sin(aa)*rr*.76f;
                line(b,xx,yy,nx,ny,2.5f);xx=nx;yy=ny;
            }
        }
        b.setColor(.03f,.22f,.30f,.85f);b.draw(pixel,p.getX()-42,p.getY()-p.getSize()*.6f-15,84,8);
        b.setColor(held>LIMIT*.76f?1:.22f,held>LIMIT*.76f?.28f:.94f,.45f,1);
        b.draw(pixel,p.getX()-40,p.getY()-p.getSize()*.6f-13,80*(1-held/LIMIT),4);
        b.setColor(Color.WHITE);
    }
    public String hudLabel(){
        if(sucking)return String.format(java.util.Locale.ROOT,"SUCTION %.1fs",Math.max(0,LIMIT-held));
        if(locked)return "RELEASE RMB";
        return "HOLD RMB: SUCTION";
    }
}

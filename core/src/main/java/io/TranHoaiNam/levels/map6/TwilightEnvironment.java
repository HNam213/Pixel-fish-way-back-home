package io.TranHoaiNam.levels.map6;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.entities.EnemyFish;
import io.TranHoaiNam.entities.Player;
import java.util.List;

/** Co che rieng Map 6; khong thay doi ReefEnvironment cua Map 5. */
public final class TwilightEnvironment {
    private static final float LIMIT=1.5f, COOLDOWN=5f, RADIUS=160f;
    private static final float WARNING=1.6f, SWIRL_RADIUS=205f;
    private final Main game;
    private final float width,height;
    private final TextureRegion pixel;
    private final Texture glow;
    private final TextureRegion vortex;
    private final TwilightCurrents currents;
    private final Animation<TextureRegion> jelly,coral,predator,predatorBite,horse;
    private static final float PREDATOR_W=440f, PREDATOR_H=230f, MOUTH_X=174f;
    private final float[] biteLeft=new float[4];
    private final float[] jx=new float[6],jy=new float[6];
    private final float[] ax={440,1170,2080,2810},ay={510,270,390,540};
    private final float[] wait=new float[4],age=new float[4],px=new float[4],py=new float[4],dir=new float[4],previousX=new float[4];
    private final float[] wx=new float[3],wy=new float[3],wl=new float[3],ww=new float[3],wd=new float[3];
    private float t,held,cooldown,rareWait,hx,hy,hdir;
    private boolean sucking,locked,exhausted,jellyHit,rareLive,rareSpawned,firstSwirl;
    public TwilightEnvironment(GameAssets assets,Main game,float width,float height){
        this.game=game;this.width=width;this.height=height;
        pixel=new TextureRegion(assets.solid());
        vortex=new TextureRegion(assets.texture("images/map6/effects/whirlpool.png"));
        currents=new TwilightCurrents(pixel,width,height);
        glow=assets.texture("images/map6/rare/glow.png");
        jelly=assets.gridAnimation("images/map6/hazards/jelly.png",24,1,.07f);
        coral=assets.gridAnimation("images/map6/hazards/coral.png",6,4,.08f);
        predator=assets.gridAnimation("images/map6/hazards/lizardfish.png",6,4,.035f);
        predatorBite=assets.gridAnimation("images/map6/hazards/lizardfish_bite.png",6,4,.024f);
        horse=assets.gridAnimation("images/map6/rare/seahorse.png",24,1,.06f);
        reset();
    }
    public void reset(){
        currents.reset();firstSwirl=true;
        t=held=cooldown=0; sucking=locked=exhausted=jellyHit=rareLive=rareSpawned=false;
        rareWait=MathUtils.random(18f,32f);
        for(int i=0;i<6;i++){jx[i]=350+i*480;jy[i]=MathUtils.random(350f,height-200f);}
        for(int i=0;i<4;i++){wait[i]=MathUtils.random(6f,15f);age[i]=-1;biteLeft[i]=0f;}
        for(int i=0;i<3;i++){ww[i]=MathUtils.random(2f,6f);wl[i]=0;}
        ww[0]=1.5f;
    }
    public void cancelSuction(){if(sucking)cooldown=COOLDOWN;sucking=false;held=0;locked=true;}
    private static float dist(float x,float y,float a,float b){float dx=x-a,dy=y-b;return (float)Math.sqrt(dx*dx+dy*dy);}
    private static int tier(float s){return s>=250?4:s>=140?3:s>=90?2:1;}
    private static int playerTier(float s){return s>=170?3:s>=110?2:1;}
    public void update(float dt,Player p,List<EnemyFish> fish,float camX,float camY,float viewW,float viewH){
        t+=dt; cooldown=Math.max(0,cooldown-dt);
        boolean down=Gdx.input.isButtonPressed(Input.Buttons.RIGHT);
        if(!down){if(sucking)cooldown=COOLDOWN;held=0;sucking=false;locked=false;}
        else if(p.isStunned()||p.isRespawning()){cancelSuction();}
        else if(!locked&&cooldown<=0){
            if(!sucking)game.playReefSuctionSound(); sucking=true;held+=dt;
            if(held>=LIMIT){cancelSuction();exhausted=true;p.exhaustSuction();game.playReefStunSound();}
            else{
                float mx=p.getX()+(p.isFacingRight()?1:-1)*p.width()*.35f,my=p.getY();
                for(EnemyFish f:fish)if(!f.isDying()&&tier(f.getSize())<playerTier(p.getSize())+2){
                    float d=dist(mx,my,f.getX(),f.getY()); if(d<RADIUS)f.pullToward(mx,my,(255+120*(1-d/RADIUS))*dt);
                }
                for(int i=0;i<6;i++){float d=dist(mx,my,jx[i],jy[i]);if(d<RADIUS&&d>.01f){float step=Math.min(d,340f*dt);jx[i]+=(mx-jx[i])/d*step;jy[i]+=(my-jy[i])/d*step;}}
                if(rareLive){float d=dist(mx,my,hx,hy);if(d<RADIUS&&d>.01f){float step=Math.min(d,360f*dt);hx+=(mx-hx)/d*step;hy+=(my-hy)/d*step;}}
            }
        }else if(cooldown>0)locked=true; // phai tha chuot, khong tu dong hut lai
        for(int i=0;i<6;i++){
            jx[i]=MathUtils.clamp(jx[i]+(MathUtils.sin(t*.45f+i)*28+driftX(jx[i],jy[i]))*dt,55,width-55);
            jy[i]=MathUtils.clamp(jy[i]+(MathUtils.cos(t*.6f+i)*19+driftY(jx[i],jy[i]))*dt,75,height-75);
            if(!p.isRespawning()&&!p.isInvulnerable()&&dist(jx[i],jy[i],p.getX(),p.getY())<38+p.getSize()*.25f&&p.stun(1f,1.6f)){jellyHit=true;cancelSuction();game.playReefStunSound();}
            for(EnemyFish f:fish)if(!f.isDying()&&dist(jx[i],jy[i],f.getX(),f.getY())<30+f.getSize()*.28f)f.stunByJelly(1f);
        }
        for(int i=0;i<4;i++){
            if(age[i]<0){float old=wait[i];wait[i]-=dt;
                if(old>WARNING&&wait[i]<=WARNING&&Math.abs(ax[i]-camX)<viewW*.65f&&Math.abs(ay[i]-camY)<viewH*.65f)game.playReefWarningSound();
                if(wait[i]<=WARNING)panicNearby(fish,ax[i],ay[i],570f);
                if(wait[i]<=0){age[i]=0;biteLeft[i]=0f;px[i]=ax[i];previousX[i]=px[i];py[i]=ay[i]+40;dir[i]=i==0?1:i==3?-1:MathUtils.randomBoolean()?1:-1;}
            }else{
                age[i]+=dt;biteLeft[i]=Math.max(0f,biteLeft[i]-dt);previousX[i]=px[i];px[i]+=dir[i]*480f*dt;
                // Bơi ngang một mạch; chỉ hủy khi toàn bộ sprite đã ra khỏi world.
                panicNearby(fish,px[i]+dir[i]*80f,py[i],470f);
                for(EnemyFish f:fish)if(!f.isDying()&&tier(f.getSize())<4&&predatorTouches(i,f.getX(),f.getY(),f.width(),f.getSize())){f.swallowedByFish();startBite(i);game.playEatSound();}
                if(px[i]<-PREDATOR_W/2f||px[i]>width+PREDATOR_W/2f){age[i]=-1;wait[i]=MathUtils.random(8f,17f);}
            }
        }
        if(!rareSpawned&&(rareWait-=dt)<=0){rareSpawned=true;rareLive=true;hdir=MathUtils.randomBoolean()?1:-1;hx=hdir>0?Math.max(-80,camX-viewW*.6f):Math.min(width+80,camX+viewW*.6f);hy=MathUtils.clamp(camY+MathUtils.random(-viewH*.25f,viewH*.25f),120,height-120);game.playRareAppearSound();}
        if(rareLive){hx+=(hdir*1080f+driftX(hx,hy)*.35f)*dt;hy=MathUtils.clamp(hy+(MathUtils.sin(t*3)*18+driftY(hx,hy)*.35f)*dt,100,height-100);if(hx<-100||hx>width+100)rareLive=false;}
    }
    private void panicNearby(List<EnemyFish> fish,float x,float y,float radius){
        for(EnemyFish f:fish)if(!f.isDying()&&tier(f.getSize())==1&&dist(x,y,f.getX(),f.getY())<radius)f.panicFrom(x,y);
    }
    private boolean predatorTouches(int i,float x,float y,float w,float h){
        float start=previousX[i]+dir[i]*MOUTH_X,end=px[i]+dir[i]*MOUTH_X;
        float closest=MathUtils.clamp(x,Math.min(start,end),Math.max(start,end));
        float dx=(x-closest)/(25f+w*.16f),dy=(y-py[i])/(24f+h*.16f);
        return dx*dx+dy*dy<=1f;
    }
    public void updateCurrents(float dt,Player p,List<EnemyFish> fish){
        currents.update(dt,p.getX(),p.getY());
        for(int i=0;i<3;i++)if(wl[i]>0){wl[i]=Math.max(0,wl[i]-dt);if(wl[i]==0)ww[i]=MathUtils.random(3f,8f);}else if((ww[i]-=dt)<=0){wl[i]=MathUtils.random(3f,5f);if(firstSwirl){
            wx[i]=MathUtils.clamp(p.getX()+230f,SWIRL_RADIUS,width-SWIRL_RADIUS);
            wy[i]=MathUtils.clamp(p.getY()+170f,SWIRL_RADIUS,height-SWIRL_RADIUS);firstSwirl=false;
        }else{wx[i]=MathUtils.random(SWIRL_RADIUS,width-SWIRL_RADIUS);wy[i]=MathUtils.random(SWIRL_RADIUS,height-SWIRL_RADIUS);}wd[i]=MathUtils.randomBoolean()?1:-1;}
        if(!p.isRespawning())p.setPosition(p.getX()+driftX(p.getX(),p.getY())*dt,p.getY()+driftY(p.getX(),p.getY())*dt);
        for(EnemyFish f:fish)if(!f.isDying()){
            float x=f.getX(),y=f.getY(),dx=driftX(x,y),dy=driftY(x,y);float speed=(float)Math.sqrt(dx*dx+dy*dy);
            if(speed>0)f.pullToward(x+dx,y+dy,speed*dt);
            if(tier(f.getSize())==1)for(int i=0;i<3;i++)if(wl[i]>0&&dist(x,y,wx[i],wy[i])<SWIRL_RADIUS+100)f.panicFrom(wx[i],wy[i]);
        }
    }
    private float drift(float x,float y,boolean horizontal){float sum=0;for(int i=0;i<3;i++)if(wl[i]>0){float dx=x-wx[i],dy=y-wy[i],d=dist(x,y,wx[i],wy[i]);if(d<SWIRL_RADIUS&&d>1){float force=195f*(1f-d/SWIRL_RADIUS);sum+=(horizontal?-dy*wd[i]-.25f*dx:dx*wd[i]-.25f*dy)/d*force;}}return MathUtils.clamp(sum+(horizontal?currents.driftX(x,y):0f),-270f,270f);}
    public float driftX(float x,float y){return drift(x,y,true);}public float driftY(float x,float y){return drift(x,y,false);}
    private void startBite(int i){if(biteLeft[i]<=0f)biteLeft[i]=predatorBite.getAnimationDuration();}
    public boolean hitsPlayer(Player p){if(!p.canBeHurt())return false;for(int i=0;i<4;i++)if(age[i]>=0&&predatorTouches(i,p.getX(),p.getY(),p.width(),p.getSize())){startBite(i);return true;}return false;}
    public boolean takeRare(Player p){if(rareLive&&!p.isStunned()&&!p.isRespawning()&&dist(hx,hy,p.getX(),p.getY())<35+p.getSize()*.3f){rareLive=false;return true;}return false;}
    public boolean consumeExhaustion(){boolean v=exhausted;exhausted=false;return v;}
    public boolean consumeJellyHit(){boolean v=jellyHit;jellyHit=false;return v;}
    private void line(SpriteBatch b,float x,float y,float x2,float y2,float w){float dx=x2-x,dy=y2-y;b.draw(pixel,x,y-w*.5f,0,w*.5f,(float)Math.sqrt(dx*dx+dy*dy),w,1,1,MathUtils.atan2(dy,dx)*MathUtils.radiansToDegrees);}
    private void spiral(SpriteBatch b,float x,float y,float r,float alpha){for(int i=0;i<5;i++){float a=t*2+i*MathUtils.PI2/5;float ox=x+MathUtils.cos(a)*r,oy=y+MathUtils.sin(a)*r;for(int j=1;j<=18;j++){float rr=r*(1-j/21f),aa=a+j*.20f;float nx=x+MathUtils.cos(aa)*rr,ny=y+MathUtils.sin(aa)*rr;b.setColor(.35f,.85f,1f,alpha*(1-j/22f));line(b,ox,oy,nx,ny,2.6f);ox=nx;oy=ny;}}b.setColor(Color.WHITE);}
    public void drawBehind(SpriteBatch b){
        for(int i=0;i<100;i++){b.setColor(.48f,.8f,1f,.18f);b.draw(pixel,(i*193.3f+t*5)%width,(i*87.1f+t*3)%height,2+i%3,2+i%3);}b.setColor(Color.WHITE);
        currents.draw(b,t);
        for(int i=0;i<3;i++)if(wl[i]>0){
            float r=SWIRL_RADIUS,fade=Math.min(1f,wl[i]*2f);
            b.setColor(.55f,.90f,1f,.68f*fade);
            b.draw(vortex,wx[i]-r,wy[i]-r,r,r,r*2,r*2,1,1,wd[i]*t*95f);
            b.setColor(Color.WHITE);
            spiral(b,wx[i],wy[i],r,.48f*fade);
        }
        for(int i=0;i<4;i++){if(age[i]>=0){io.TranHoaiNam.journal.JournalManager.observe("lizardfish",px[i],py[i],PREDATOR_W,PREDATOR_H);TextureRegion f=biteLeft[i]>0f?predatorBite.getKeyFrame(predatorBite.getAnimationDuration()-biteLeft[i],false):predator.getKeyFrame(age[i],true);b.draw(f,px[i]-PREDATOR_W/2f,py[i]-PREDATOR_H/2f,PREDATOR_W/2f,PREDATOR_H/2f,PREDATOR_W,PREDATOR_H,dir[i],1,0);}float shake=age[i]<0&&wait[i]<WARNING?MathUtils.sin(t*36)*7:0;b.draw(coral.getKeyFrame(t+i*.3f,true),ax[i]-145+shake,ay[i]-100,290,220);}
        for(int i=0;i<6;i++){io.TranHoaiNam.journal.JournalManager.observe("glow_jelly",jx[i],jy[i],130,130);b.setColor(.45f,.7f,1,.47f);b.draw(glow,jx[i]-90,jy[i]-90,180,180);b.setColor(Color.WHITE);b.draw(jelly.getKeyFrame(t+i*.17f,true),jx[i]-65,jy[i]-65,130,130);}
        if(rareLive){io.TranHoaiNam.journal.JournalManager.observe("golden_seahorse",hx,hy,130,130);b.setColor(1,.9f,.42f,.75f);b.draw(glow,hx-82,hy-82,164,164);for(int i=0;i<6;i++){float q=(t*1.7f+i/6f)%1f,x=hx-hdir*q*100,y=hy+MathUtils.sin(i*2+t)*24;b.setColor(1,.9f,.45f,1-q);line(b,x-3,y,x+3,y,2);line(b,x,y-3,x,y+3,2);}b.setColor(Color.WHITE);b.draw(horse.getKeyFrame(t,true),hx-65,hy-65,65,65,130,130,hdir,1,0);}
        b.setColor(Color.WHITE);
    }
    public void drawSuction(SpriteBatch b,Player p){if(sucking)spiral(b,p.getX()+(p.isFacingRight()?1:-1)*p.width()*.35f,p.getY(),RADIUS,.7f);if(sucking||cooldown>0){float x=p.getX()-40,y=p.getY()-p.getSize()*.6f-15;b.setColor(.03f,.12f,.25f,.9f);b.draw(pixel,x,y,80,8);b.setColor(.45f,.85f,1,1);b.draw(pixel,x+2,y+2,76*(sucking?1-held/LIMIT:1-cooldown/COOLDOWN),4);b.setColor(Color.WHITE);}}
    public String hudLabel(){if(sucking)return String.format(java.util.Locale.ROOT,"SUCTION %.1fs",Math.max(0,LIMIT-held));if(cooldown>0)return String.format(java.util.Locale.ROOT,"COOLDOWN %.1fs",cooldown);return locked?"RELEASE RMB":"HOLD RMB: SUCTION";}
}

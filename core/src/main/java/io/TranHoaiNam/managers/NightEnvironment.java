package io.TranHoaiNam.managers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.entities.Player;
import io.TranHoaiNam.entities.EnemyFish;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static io.TranHoaiNam.config.GameConfig.*;

/**
 * Map 4: bong toi theo o nho, cac vung sang quanh player/sua/tao,
 * ca rong la mot lan duy nhat, tao vang sang luu lai trong vai giay.
 * Khong dung Box2D hay shader phuc tap: phu hop project LibGDX hien tai.
 */
public class NightEnvironment {
    private static final float[] KELP_X = {150f, 425f, 760f, 1090f, 1450f, 1840f, 2190f, 2420f};
    private static final float[] KELP_Y = {170f, 315f, 220f, 145f, 250f, 180f, 330f, 170f};
    private static final float TILE = 30f;
    private static final float RARE_HEIGHT = 105f;
    private static final int RARE_REWARD = 85; // diem thuong cao, KHONG tang thang 1 bac

    private static final class Jelly {
        float x, y, originY, phase, speed;
        Jelly(float x, float y, float phase) {
            this.x=x; this.y=y; originY=y; this.phase=phase;
            speed=24f+MathUtils.random(0f,17f);
        }
    }
    private static final class Afterglow {
        float x,y,life=3f;
        Afterglow(float x,float y){this.x=x;this.y=y;}
    }
    private final Texture solid;
    private final Texture radialGlow;
    private final Texture jellyImage;
    private final Animation<TextureRegion> rareFrames;
    private final List<Jelly> jellies = new ArrayList<>();
    private final List<Afterglow> trails = new ArrayList<>();
    private float elapsed;
    private float rareAt;
    private boolean rareSpawned, rareActive, rareMovingRight;
    private float rareX,rareY,rareAnim,rareSpeed,rareTrailTimer;
    private float jellyHitCooldown;
    private final Main game;

    public NightEnvironment(GameAssets assets, Main game) {
        this.game=game;
        solid=assets.solid();
        jellyImage=assets.texture("images/effects/moon_jelly.png");
        rareFrames=assets.gridAnimation("images/chapter1/rare/golden_reef_fish.png",6,4,0.05f);
        Pixmap p=new Pixmap(128,128,Pixmap.Format.RGBA8888);
        for(int y=0;y<128;y++)for(int x=0;x<128;x++){
            float dx=(x-63.5f)/63.5f,dy=(y-63.5f)/63.5f;
            float r=(float)Math.sqrt(dx*dx+dy*dy);
            float alpha=MathUtils.clamp((1f-r),0f,1f);
            p.setColor(1f,1f,1f,alpha*alpha*0.60f);
            p.drawPixel(x,y);
        }
        radialGlow=new Texture(p);
        radialGlow.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        p.dispose();
        reset();
    }

    public void reset() {
        elapsed=0;rareSpawned=false;rareActive=false;rareAnim=0f;
        rareTrailTimer=0f;
        rareAt=MathUtils.random(24f,70f); // mot lan, ngau nhien
        jellies.clear(); trails.clear(); jellyHitCooldown=0f;
        jellies.add(new Jelly(480f,950f,.4f));
        jellies.add(new Jelly(1250f,650f,2.6f));
        jellies.add(new Jelly(1910f,1060f,4.5f));
        jellies.add(new Jelly(2380f,690f,1.8f));
    }

    public void update(float dt,Player player,List<EnemyFish> enemies,
                       float camX,float camY,float viewW,float viewH) {
        elapsed+=dt;
        jellyHitCooldown=Math.max(0f,jellyHitCooldown-dt);
        for(Jelly j:jellies){
            j.x+=MathUtils.sin(elapsed*.3f+j.phase)*j.speed*dt;
            j.x=MathUtils.clamp(j.x,85f,WORLD_WIDTH-85f);
            j.y=j.originY+MathUtils.sin(elapsed*.75f+j.phase)*34f;
            if(jellyHitCooldown<=0f && !player.isRespawning() && !player.isInvulnerable()) {
                if(Math.abs(player.getX()-j.x)<52f && Math.abs(player.getY()-j.y)<55f) {
                    if(player.stun(1f,1.6f))jellyHitCooldown=1.5f;
                }
            }
            // Ca dich cung cham sua va choang trong mot giay.
            // Moi con co cooldown rieng, tranh bi khoa vi va cham lap lai.
            for (EnemyFish fish : enemies) {
                if (fish.isDying()) continue;
                float radiusX = 24f + fish.width() * 0.31f;
                float radiusY = 32f + fish.getSize() * 0.29f;
                float dx = (fish.getX() - j.x) / radiusX;
                float dy = (fish.getY() - j.y) / radiusY;
                if (dx * dx + dy * dy <= 1f) {
                    fish.stunByJelly(1.0f);
                }
            }
        }
        if(!rareSpawned && elapsed>=rareAt){
            rareSpawned=true;rareActive=true;
            rareMovingRight=MathUtils.randomBoolean();
            rareX=camX+(rareMovingRight? -viewW*.55f-160f : viewW*.55f+160f);
            rareY=MathUtils.clamp(camY+MathUtils.random(-viewH*.33f,viewH*.33f),90f,WORLD_HEIGHT-90f);
            rareSpeed=MathUtils.random(1080f,1350f);
            rareAnim=0f;
            game.playRareAppearSound();
        }
        if(rareActive){
            rareAnim+=dt;
            rareX+=(rareMovingRight?rareSpeed:-rareSpeed)*dt;
            rareTrailTimer+=dt;
            if(rareTrailTimer>=0.075f){
                rareTrailTimer=0;
                trails.add(new Afterglow(rareX,rareY+MathUtils.random(-12f,12f)));
            }
            if(rareAnim>8f || rareX<-200f || rareX>WORLD_WIDTH+200f){rareActive=false;}
        }
        for(Iterator<Afterglow>it=trails.iterator();it.hasNext();) {
            Afterglow t=it.next();t.life-=dt;
            if(t.life<=0f)it.remove();
        }
    }

    public int eatRareIfTouched(Player player){
        if(!rareActive || player.isRespawning() || player.isStunned())return 0;
        if(Math.abs(player.getX()-rareX)<65f+player.width()*.2f
                && Math.abs(player.getY()-rareY)<46f+player.getSize()*.2f){
            rareActive=false;
            return RARE_REWARD;
        }
        return 0;
    }
    public float rareX(){return rareX;}
    public float rareY(){return rareY;}

    private float lightContribution(float px,float py,float cx,float cy,float radius,float strength){
        float dx=(px-cx)/radius,dy=(py-cy)/radius;
        if (Math.abs(dx)>=1f || Math.abs(dy)>=1f) return 0f;
        float d=(float)Math.sqrt(dx*dx+dy*dy);
        if(d>=1f)return 0f;
        float v=1f-d;
        return strength*v*v*(3f-2f*v);
    }

    /** Nguon sang dong chi o Map 4. Ve SAU background, ca, player va TRUOC glow. */
    public void drawDarkness(SpriteBatch batch,float camX,float camY,float w,float h,Player player){
        float left=camX-w*.5f,right=camX+w*.5f;
        float bot=camY-h*.5f,top=camY+h*.5f;
        int lowX=(int)Math.floor(left/TILE)-1,hiX=(int)Math.ceil(right/TILE)+1;
        int lowY=(int)Math.floor(bot/TILE)-1,hiY=(int)Math.ceil(top/TILE)+1;
        for(int tx=lowX;tx<=hiX;tx++)for(int ty=lowY;ty<=hiY;ty++){
            float px=(tx+.5f)*TILE, py=(ty+.5f)*TILE;
            float light=lightContribution(px,py,player.getX(),player.getY(),185f,1.45f);
            light=Math.max(light,lightContribution(px,py,WORLD_WIDTH*.5f,WORLD_HEIGHT+130f,690f,.48f));
            for(int i=0;i<KELP_X.length;i++)
                light=Math.max(light,lightContribution(px,py,KELP_X[i],KELP_Y[i],230f,.85f));
            for(Jelly j:jellies)
                light=Math.max(light,lightContribution(px,py,j.x,j.y,250f,.92f));
            for(Afterglow p:trails)
                light=Math.max(light,lightContribution(px,py,p.x,p.y,230f,.74f*p.life/3f));
            if(rareActive)
                light=Math.max(light,lightContribution(px,py,rareX,rareY,285f,1.0f));
            float opacity=MathUtils.clamp(.96f-light*.91f,.045f,.96f);
            batch.setColor(.003f,.009f,.044f,opacity);
            batch.draw(solid,tx*TILE,ty*TILE,TILE+1f,TILE+1f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawGlow(SpriteBatch batch,float x,float y,float diameter,float r,float g,float b,float a){
        batch.setColor(r,g,b,a);
        batch.draw(radialGlow,x-diameter/2f,y-diameter/2f,diameter,diameter);
        batch.setColor(Color.WHITE);
    }

    public void drawGlowAndCreatures(SpriteBatch batch){
        for(int i=0;i<KELP_X.length;i++){
            float pulse=1f+.08f*MathUtils.sin(elapsed*1.1f+i);
            drawGlow(batch,KELP_X[i],KELP_Y[i],260f*pulse,.16f,1f,.44f,.38f);
            batch.setColor(.60f,1f,.54f,.90f);
            for(int k=0;k<4;k++){
                float sway=MathUtils.sin(elapsed*.7f+k+i)*6f;
                batch.draw(solid,KELP_X[i]+sway+k*7f-13f,KELP_Y[i]-34f,5f,65f+11f*k);
            }
            batch.setColor(Color.WHITE);
        }
        for(Jelly j:jellies){
            io.TranHoaiNam.journal.JournalManager.observe("moon_jelly",j.x,j.y,98,118);
            float pulse=1f+.08f*MathUtils.sin(elapsed*1.7f+j.phase);
            drawGlow(batch,j.x,j.y,240f*pulse,.30f,.60f,1f,.45f);
            batch.setColor(Color.WHITE);
            batch.draw(jellyImage,j.x-49f*pulse,j.y-59f*pulse,98f*pulse,118f*pulse);
        }
        for(Afterglow trail:trails){
            float fade=trail.life/3f;
            drawGlow(batch,trail.x,trail.y,215f,.65f,1f,.26f,.60f*fade);
            batch.setColor(1f,1f,.60f,fade);
            batch.draw(solid,trail.x-2f,trail.y+5f,4f,4f);
            batch.setColor(Color.WHITE);
        }
        if(rareActive){
            io.TranHoaiNam.journal.JournalManager.observe("golden_fish",rareX,rareY,140,100);
            drawGlow(batch,rareX,rareY,250f,.88f,1f,.26f,.75f);
            TextureRegion frame=rareFrames.getKeyFrame(rareAnim,true);
            float fw=RARE_HEIGHT*frame.getRegionWidth()/(float)frame.getRegionHeight();
            batch.setColor(Color.WHITE);
            batch.draw(frame,rareX-fw/2f,rareY-RARE_HEIGHT/2f,
                    fw/2f,RARE_HEIGHT/2f,fw,RARE_HEIGHT,
                    rareMovingRight?-1f:1f,1f,0f);
        }
    }

    public void dispose(){radialGlow.dispose();}
}

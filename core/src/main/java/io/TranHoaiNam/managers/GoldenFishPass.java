package io.TranHoaiNam.managers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.entities.Player;
import io.TranHoaiNam.config.WaterSurface;

/** Cá vàng hiếm Map 1–2: tối đa hai lượt bơi ngang mỗi lần chơi. */
public final class GoldenFishPass {
    private final Main game;
    private final Animation<TextureRegion> frames;
    private final boolean surface;
    private int count,limit;
    private float wait,x,y,speed,dir,age;
    private boolean active;
    public GoldenFishPass(GameAssets assets,Main game,boolean surface){this.game=game;this.surface=surface;frames=assets.gridAnimation("images/chapter1/rare/golden_reef_fish.png",6,4,.05f);reset();}
    public void reset(){count=0;limit=MathUtils.random(1,2);wait=MathUtils.random(15f,29f);active=false;}
    public void update(float dt,float cx,float cy,float vw,float vh,float worldH){
        if(!active&&count<limit&&(wait-=dt)<=0f){count++;active=true;age=0;dir=MathUtils.randomBoolean()?1f:-1f;speed=MathUtils.random(1080f,1350f);x=cx-dir*(vw*.5f+110f);y=MathUtils.clamp(cy+MathUtils.random(-vh*.26f,vh*.26f),95f,worldH-95f);game.playRareAppearSound();}
        if(!active)return;
        age+=dt;x+=dir*speed*dt;
        if(surface)y=Math.max(75f,Math.min(y,WaterSurface.yAt(x)-65f));
        if(age>4f || (dir>0&&x>cx+vw*.5f+170f)||(dir<0&&x<cx-vw*.5f-170f)){active=false;wait=MathUtils.random(45f,65f);}
    }
    public boolean eat(Player p){if(!active||p.isStunned()||p.isRespawning()||p.isAirborne())return false;if(Math.abs(x-p.getX())<55f+p.width()*.22f&&Math.abs(y-p.getY())<38f+p.getSize()*.22f){active=false;wait=MathUtils.random(45f,65f);return true;}return false;}
    public float x(){return x;}public float y(){return y;}
    public void draw(SpriteBatch b){if(!active)return;io.TranHoaiNam.journal.JournalManager.observe("golden_fish",x,y,140,83);TextureRegion f=frames.getKeyFrame(age,true);float h=83f,w=h*f.getRegionWidth()/f.getRegionHeight();b.setColor(Color.WHITE);b.draw(f,x-w*.5f,y-h*.5f,w*.5f,h*.5f,w,h,-dir,1f,0f);}
}

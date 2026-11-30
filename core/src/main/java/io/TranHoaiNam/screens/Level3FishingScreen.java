package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.config.ScoreProgress;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.entities.Player;
import io.TranHoaiNam.managers.BubbleManager;
import io.TranHoaiNam.managers.TailBubbleManager;
import io.TranHoaiNam.ui.GameHud;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

import static io.TranHoaiNam.config.GameConfig.*;

/**
 * Map 3 - Fishing Panic: mini game 3 phut.
 * Ca Player an moi tren day cau, day rung truoc khi keo len. Neu cham moi qua lon
 * trong khi day dang rung / keo thi bi mac cau, bi nhac len theo day va mat mang.
 * Co ca nho boi tu do, bong bong stun va su kien rong la bien hiem 12 frame.
 * Khong su dung gioi han mat nuoc cua map 2 va khong chia map thanh hai khu.
 */
public final class Level3FishingScreen extends ScreenAdapter {
    private enum State { PLAYING, PAUSED, WON, LOST }
    private enum LinePhase { REST, SHAKE, PULL, RETURN }

    private static final int LEVEL = 3;
    private static final float LIMIT_SECONDS = 180f;
    private static final float LINE_REST_SECONDS = 2.55f;
    private static final float LINE_SHAKE_SECONDS = 0.45f;
    private static final float LINE_PULL_SECONDS = 0.95f;
    private static final int MAX_LINES = 20;
    private static final int FREE_FISH_COUNT = 9;
    private static final float HOOK_PULL_SPEED = 950f;
    private static final float RARE_FIRST_AT = 60f; // 1/3 cua 3 phut
    private static final float RARE_SECOND_AT = 121f;
    private static final float RARE_SPEED_MIN = 760f;
    private static final float RARE_SPEED_MAX = 930f;
    private static final float RARE_RENDER_H = 83f;
    private static final int MAX_SPARKS = 74;

    private static final class BaitType {
        final String name;
        final float size;
        final int points;
        final boolean facesRight;
        BaitType(String n, float s, int p, boolean r) {
            name=n; size=s; points=p; facesRight=r;
        }
    }

    // Score rieng cho mini game de 800 diem trong 180 giay la kha thi.
    private final BaitType[] kinds = {
        new BaitType("coastal_chromis", 34f, 8, true),
        new BaitType("goldstripe_snapper", 38f, 10, true),
        new BaitType("sergeant_major", 103f, 24, true),
        new BaitType("spotted_reef_grouper", 155f, 48, true),
        new BaitType("reef_barracuda", 330f, 0, true)
    };

    private final Main game;
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final ExtendViewport worldViewport = new ExtendViewport(VIEW_WIDTH, VIEW_HEIGHT);
    private final ExtendViewport hudViewport = new ExtendViewport(VIEW_WIDTH, UI_HEIGHT);
    private final GameAssets assets = new GameAssets();
    private final TextureRegion pixelRegion = new TextureRegion(assets.solid());
    private final Texture background;
    private final Player player;
    private final GameAssets.SpriteSet[] baitSprites = new GameAssets.SpriteSet[kinds.length];
    private final com.badlogic.gdx.graphics.g2d.Animation<com.badlogic.gdx.graphics.g2d.TextureRegion> rareFrames;
    private final BubbleManager bubbles;
    private final TailBubbleManager tailBubbles = new TailBubbleManager();
    private final GameHud hud;
    private final Vector2 cursorWorld = new Vector2();
    private final List<FishingLine> lines = new ArrayList<>();
    private final List<FreeFish> freeFish = new ArrayList<>();
    private final List<Glitter> glitter = new ArrayList<>();
    private final Deque<Float> comboTimes = new ArrayDeque<>();

    private FishingLine hookedLine;
    private State state = State.PLAYING;
    private float timePassed;
    private final ScoreProgress scoring = new ScoreProgress();
    private float mouseX, mouseY;
    private boolean cursorVisible = true;
    private boolean draggingVolume;
    private float reelSoundCooldown;
    private float sparkTimer;
    private int rareEventIndex;
    private boolean rareActive;
    private boolean rareFacingRight;
    private float rareX, rareY, rareSpeed, rareTime;

    private final class FishingLine {
        final float topX;
        final float topY = WORLD_HEIGHT + 20f;
        float swayFrequency, swaySize, elapsed, phaseTime, length, baseLength;
        int baitIndex;
        boolean baitPresent;
        boolean forceLift;
        LinePhase phase;

        FishingLine(float x, boolean stagger) {
            topX = x;
            initFresh();
            if (stagger) phaseTime = MathUtils.random(0f, LINE_REST_SECONDS - 0.35f);
        }

        void initFresh() {
            phase = LinePhase.REST;
            baitPresent = true;
            forceLift = false;
            phaseTime = 0f;
            swayFrequency = MathUtils.random(0.85f, 1.65f);
            swaySize = MathUtils.random(9f, 26f);
            // 30% soi gan day map, con lai rai tu vung giua den sat mat nuoc.
            float baitY = MathUtils.random() < 0.30f
                    ? MathUtils.random(65f, 210f) : MathUtils.random(245f, 1080f);
            baseLength = topY - baitY;
            length = baseLength;
            float r = MathUtils.random();
            baitIndex = r < 0.27f ? 0 : r < 0.53f ? 1 : r < 0.80f ? 2 : r < 0.94f ? 3 : 4;
            elapsed = MathUtils.random(0f, 6f);
        }

        float endX() {
            float x = topX + MathUtils.sin(elapsed * swayFrequency + topX * 0.018f) * swaySize;
            if (phase == LinePhase.SHAKE) x += MathUtils.sin(elapsed * 25f) * 7f;
            return x;
        }

        float endY() { return topY - length; }
        BaitType bait() { return kinds[baitIndex]; }
        boolean hazardous() { return phase == LinePhase.SHAKE || phase == LinePhase.PULL; }

        void beginReturnAfterEating() {
            baitPresent = false;
            phase = LinePhase.PULL;
            phaseTime = 0f;
            forceLift = false;
        }

        void hookPlayer() {
            forceLift = true;
            phase = LinePhase.PULL;
            phaseTime = 0f;
        }

        void tick(float dt) {
            elapsed += dt;
            phaseTime += dt;
            if (forceLift) {
                length = Math.max(36f, length - HOOK_PULL_SPEED * dt);
                return;
            }
            switch (phase) {
                case REST:
                    if (phaseTime >= LINE_REST_SECONDS) {
                        phase = LinePhase.SHAKE;
                        phaseTime = 0f;
                        if (reelSoundCooldown <= 0f && isLineInCamera(this)) {
                            game.playHookWarningSound();
                            reelSoundCooldown = 0.27f;
                        }
                    }
                    break;
                case SHAKE:
                    if (phaseTime >= LINE_SHAKE_SECONDS) {
                        phase = LinePhase.PULL;
                        phaseTime = 0f;
                        if (reelSoundCooldown <= 0f && isLineInCamera(this)) {
                            game.playReelSound();
                            reelSoundCooldown = 0.32f;
                        }
                    }
                    break;
                case PULL:
                    length = MathUtils.lerp(baseLength, 35f,
                            MathUtils.clamp(phaseTime / LINE_PULL_SECONDS, 0f, 1f));
                    if (phaseTime >= LINE_PULL_SECONDS) {
                        phase = LinePhase.RETURN;
                        phaseTime = 0f;
                        // Ca moi khi day duoc ha xuong.
                        baitPresent = true;
                        float r = MathUtils.random();
                        baitIndex = r < 0.25f ? 0 : r < 0.50f ? 1 : r < 0.78f ? 2 : r < 0.95f ? 3 : 4;
                    }
                    break;
                case RETURN:
                    float t = MathUtils.clamp(phaseTime / 0.75f, 0f, 1f);
                    length = MathUtils.lerp(35f, baseLength, t * t * (3f - 2f * t));
                    if (phaseTime >= 0.75f) {
                        phase = LinePhase.REST;
                        phaseTime = 0f;
                        length = baseLength;
                        baitPresent = true;
                        // Moi moi sau khi thu day xong, tranh tao lai con ca da bi an.
                        float roll = MathUtils.random();
                        baitIndex = roll < 0.25f ? 0 : roll < 0.50f ? 1
                                : roll < 0.78f ? 2 : roll < 0.95f ? 3 : 4;
                    }
                    break;
            }
        }

        void draw() {
            float x0 = topX;
            float y0 = Math.min(WORLD_HEIGHT, topY);
            float x1 = endX();
            float y1 = endY();
            // Chia day thanh nhieu doan, moi doan sway nhe de khong bi cung.
            float oldX = x0, oldY = y0;
            for (int k=1;k<=18;k++) {
                float t = k/18f;
                float xx = MathUtils.lerp(x0,x1,t) + MathUtils.sin(elapsed*1.6f+t*5f)*5f*t*(1f-t);
                float yy = MathUtils.lerp(y0,y1,t);
                drawSegment(oldX,oldY,xx,yy,2.2f,0.41f,0.46f,0.48f,0.82f);
                oldX=xx; oldY=yy;
            }
            if (!baitPresent) return;
            drawRect(x1-1.5f,y1+6f,3f,12f,0.84f,0.85f,0.90f,1f);
            drawRect(x1-1.5f,y1+3f,8f,2.6f,
                    hazardous()?1f:0.89f, hazardous()?0.42f:0.91f, hazardous()?0.18f:0.75f,1f);
            BaitType b = bait();
            GameAssets.SpriteSet spr = baitSprites[baitIndex];
            // Fish swims slightly around the hook without stretching its sprite.
            float fishY=y1-5f+MathUtils.sin(elapsed*3f)*2f;
            assets.drawSprite(batch,spr,GameAssets.Action.WALK,elapsed,
                    x1,fishY,b.size*spr.aspectRatio,b.size,
                    (baitIndex%2==0),b.facesRight,0f,1f);
            if (phase == LinePhase.SHAKE) {
                // Nho nhan bien duong nguy hiem, khong ve duong phan khu.
                drawRect(x1-4f,y1+b.size*0.58f,8f,6f,1f,0.55f,0.15f,0.85f);
            }
        }
    }

    private final class FreeFish {
        float x,y,vx,time;
        int type;
        boolean alive=true;
        float respawnDelay;
        FreeFish() { reset(true); }
        void reset(boolean initial) {
            type = MathUtils.randomBoolean()?0:1;
            x = initial?MathUtils.random(80f,WORLD_WIDTH-80f)
                    :(MathUtils.randomBoolean()?-60f:WORLD_WIDTH+60f);
            y=MathUtils.random(120f,WORLD_HEIGHT-120f);
            vx = (x>WORLD_WIDTH/2f?-1f:1f) * MathUtils.random(95f,158f);
            time=MathUtils.random(0f,3f);
            alive=true;
        }
        void update(float dt) {
            if (!alive) {
                respawnDelay-=dt;
                if (respawnDelay<=0f) reset(false);
                return;
            }
            time+=dt;
            x+=vx*dt;
            y+=MathUtils.sin(time*2.3f)*5f*dt;
            if (x<-110f || x>WORLD_WIDTH+110f) reset(false);
        }
        void draw() {
            if (!alive) return;
            BaitType b=kinds[type]; GameAssets.SpriteSet spr=baitSprites[type];
            assets.drawSprite(batch,spr,GameAssets.Action.WALK,time,
                    x,y,b.size*spr.aspectRatio,b.size,vx>0f,b.facesRight,0f,1f);
        }
    }

    private static final class Glitter {
        float x,y,vx,vy,life,fullLife,size;
        Glitter(float x,float y) {
            this.x=x;this.y=y;
            vx=MathUtils.random(-50f,50f);vy=MathUtils.random(-22f,40f);
            fullLife=life=MathUtils.random(0.20f,0.65f);
            size=MathUtils.random(2.5f,6f);
        }
        void update(float dt) { life-=dt;x+=vx*dt;y+=vy*dt; }
    }

    public Level3FishingScreen(Main game) {
        this.game=game;
        background=assets.texture("images/chapter1/map3/background.png");
        for (int i=0;i<kinds.length;i++)
            baitSprites[i]=assets.loadChapterOneFish("images/chapter1/fish/"+kinds[i].name+"/");
        rareFrames=assets.gridAnimation("images/chapter1/rare/golden_reef_fish.png",6,4,0.05f);
        player=new Player(assets.loadPlayerSheets("images/player/",PLAYER_SHEET_COLUMNS,PLAYER_SHEET_ROWS));
        // Map 3 la full duoi nuoc: bong bong KHONG dung mat nuoc cua Map 2.
        bubbles=new BubbleManager(assets,false);
        hud=new GameHud(assets.solid(),assets.texture("images/ui/Win.png"));
        hud.setLevel(3, assets.gridAnimation("images/player/Swim/Swim_sheet.png",PLAYER_SHEET_COLUMNS,PLAYER_SHEET_ROWS,.044f).getKeyFrame(0f));
        font.getData().setScale(1.45f);
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        reset();
    }

    private OrthographicCamera camera() { return (OrthographicCamera)worldViewport.getCamera(); }
    private boolean isLineInCamera(FishingLine l) {
        return Math.abs(l.endX()-camera().position.x)<worldViewport.getWorldWidth()/2f+70f;
    }
    private void setCursorVisible(boolean visible) {
        if(cursorVisible==visible)return;
        Gdx.input.setCursorCatched(!visible);
        cursorVisible=visible;
    }
    private void resetVirtualMouse() {
        mouseX=worldViewport.getScreenX()+worldViewport.getScreenWidth()/2f;
        mouseY=Gdx.graphics.getHeight()-(worldViewport.getScreenY()+worldViewport.getScreenHeight()/2f);
    }
    private void updateAim() {
        float left=worldViewport.getScreenX()+1f;
        float right=worldViewport.getScreenX()+worldViewport.getScreenWidth()-2f;
        float top=Gdx.graphics.getHeight()-worldViewport.getScreenY()-worldViewport.getScreenHeight()+1f;
        float bottom=Gdx.graphics.getHeight()-worldViewport.getScreenY()-2f;
        mouseX=MathUtils.clamp(mouseX+Gdx.input.getDeltaX(),left,right);
        mouseY=MathUtils.clamp(mouseY+Gdx.input.getDeltaY(),top,bottom);
        cursorWorld.set(mouseX,mouseY);
        worldViewport.unproject(cursorWorld);
    }

    private void reset() {
        state=State.PLAYING;
        scoring.reset();timePassed=0f;rareEventIndex=0;rareActive=false;
        sparkTimer=0f; reelSoundCooldown=0f;
        hookedLine=null; draggingVolume=false;
        comboTimes.clear(); lines.clear(); freeFish.clear();glitter.clear();
        hud.reset(); player.reset(); bubbles.reset(); tailBubbles.reset();
        float spacing=WORLD_WIDTH/(MAX_LINES+1f);
        for(int i=0;i<MAX_LINES;i++)lines.add(new FishingLine(spacing*(i+1),true));
        for(int i=0;i<FREE_FISH_COUNT;i++)freeFish.add(new FreeFish());
        camera().position.set(player.getX(),player.getY(),0f);
        camera().update(); resetVirtualMouse();setCursorVisible(false);
    }
    private void setState(State next) {
        if(state!=State.WON && next==State.WON)game.completeLevel(LEVEL, scoring.getTotal());
        state=next; setCursorVisible(next!=State.PLAYING);
    }
    private void updateComboWindow() {
        while(!comboTimes.isEmpty() && timePassed-comboTimes.peekFirst()>COMBO_WINDOW)comboTimes.removeFirst();
    }
    private void reward(int points,float x,float y) {
        if (points<=0) return;
        comboTimes.addLast(timePassed);updateComboWindow();
        boolean combo=comboTimes.size()>=COMBO_REQUIRED_FISH;
        int gained=points*(combo?2:1);
        changeScore(gained,x,y,"+"+gained+(combo?" x2":""));
        player.attack();
        if(combo)game.playComboSound();
        else game.playEatSound();
    }
    private void changeScore(int added,float x,float y,String label) {
        int previous=scoring.add(added);
        hud.addPopup(label,x,y);
        for(int i=0;i<SCORE_MILESTONES.length-1;i++) {
            if(previous<SCORE_MILESTONES[i] && scoring.getProgress()>=SCORE_MILESTONES[i])player.grow();
        }
        if(scoring.won())setState(State.WON);
    }

    private void startHooking(FishingLine line) {
        if(hookedLine!=null || !player.canBeHurt())return;
        hookedLine=line;
        line.hookPlayer();
        comboTimes.clear();
        game.playHookCaughtSound();
        hud.addPopup("HOOKED!",player.getX(),player.getY()+player.getSize()/2f+28f);
    }
    private void updateHooked(float dt) {
        FishingLine line=hookedLine;
        if(line==null)return;
        float liftX=line.endX();
        float liftY=Math.min(WORLD_HEIGHT-player.getSize()/2f,line.endY()-player.getSize()*0.18f);
        player.updateHooked(dt,liftX,liftY);
        if(line.length<=82f) {
            hookedLine=null;
            line.forceLift=false;line.baitPresent=false;line.phase=LinePhase.RETURN;
            line.phaseTime=0f;
            line.length=35f;
            player.eatenByPredator(camera().position.x,camera().position.y,
                    worldViewport.getWorldHeight(),false);
            scoring.resetCurrentStage();
            hud.addPopup("-1 LIFE",player.getX(),player.getY());
            game.playHookCaughtSound();
            if(player.getLives()<=0)setState(State.LOST);
        }
    }

    private void updateRare(float dt) {
        if(rareEventIndex<2 && timePassed >= (rareEventIndex==0?RARE_FIRST_AT:RARE_SECOND_AT)) {
            rareEventIndex++;
            rareActive=true;
            rareTime=0f;
            rareFacingRight=MathUtils.randomBoolean();
            rareSpeed=MathUtils.random(RARE_SPEED_MIN,RARE_SPEED_MAX);
            rareX=rareFacingRight?camera().position.x-worldViewport.getWorldWidth()/2f-125f
                    :camera().position.x+worldViewport.getWorldWidth()/2f+125f;
            rareY=MathUtils.clamp(camera().position.y+MathUtils.random(-210f,210f),
                    90f,WORLD_HEIGHT-90f);
            game.playRareAppearSound();
            hud.addPopup("RARE GOLDEN REEF FISH!",camera().position.x,camera().position.y+260f);
        }
        if(!rareActive)return;
        rareTime+=dt;
        rareX+=(rareFacingRight?1f:-1f)*rareSpeed*dt;
        sparkTimer+=dt;
        if(sparkTimer>0.025f) {
            sparkTimer=0f;
            if(glitter.size()<MAX_SPARKS)glitter.add(new Glitter(
                    rareX+MathUtils.random(-70f,70f),rareY+MathUtils.random(-30f,30f)));
        }
        if(Math.abs(rareX-camera().position.x)>worldViewport.getWorldWidth()/2f+230f) {
            if(rareTime>0.3f)rareActive=false;
        }
        if(!player.isRespawning() && hookedLine==null && !player.isStunned()) {
            float dx=player.getX()-rareX,dy=player.getY()-rareY;
            if(Math.abs(dx)<70f+player.width()*0.18f && Math.abs(dy)<38f+player.getSize()*0.20f) {
                // Thuong 1 bac: diem duoc nhay thang den moc tiep theo.
                int add=scoring.toNextMilestone();
                rareActive=false;
                glitter.clear();
                changeScore(add,rareX,rareY+70f,"RARE! +"+add+" NEXT TIER");
                player.attack();game.playRareCatchSound();
            }
        }
    }

    private void updatePlaying(float dt) {
        timePassed+=dt;
        if(timePassed>=LIMIT_SECONDS) {setState(scoring.won()?State.WON:State.LOST);return;}
        reelSoundCooldown=Math.max(0f,reelSoundCooldown-dt);
        updateComboWindow();updateAim();
        if(hookedLine==null) {
            if(Gdx.input.isButtonJustPressed(Input.Buttons.LEFT))player.tryDash(cursorWorld.x,cursorWorld.y);
            player.update(dt,cursorWorld.x,cursorWorld.y,false,0f);
        }
        for(FishingLine l:lines)l.tick(dt);
        if(hookedLine!=null)updateHooked(dt);
        moveCamera(dt);
        bubbles.update(dt,camera().position.x,camera().position.y);
        if(hookedLine==null && bubbles.hitPlayer(player,camera().position.y))
            hud.addPopup("STUNNED 1s!",player.getX(),player.getY()+player.getSize()/2f+20f);
        for(FreeFish fish:freeFish)fish.update(dt);
        for(Iterator<Glitter> it=glitter.iterator();it.hasNext();) {
            Glitter g=it.next();g.update(dt);if(g.life<=0f)it.remove();
        }
        if(player.isMoving() && hookedLine==null && !player.isStunned() && !player.isRespawning()) {
            float tx=player.getX()+(player.isFacingRight()?-1f:1f)*player.width()*0.42f;
            float ty=player.getY()-player.getSize()*0.10f;
            tailBubbles.emit(tx,ty,player.getSize(),player.isFacingRight(),dt,
                    player.isDashing()?12f:4.8f);
        }
        tailBubbles.update(dt);
        if(hookedLine==null && !player.isRespawning()) {
            checkBaitCollisions();
            if(state==State.PLAYING)checkFreeFishCollisions();
        }
        if(state==State.PLAYING)updateRare(dt);
        hud.update(dt);
    }

    private void checkBaitCollisions() {
        for(FishingLine l:lines) {
            if(!l.baitPresent || l.phase==LinePhase.RETURN || l.length<55f)continue;
            BaitType b=l.bait();
            GameAssets.SpriteSet sprite=baitSprites[l.baitIndex];
            float dx=Math.abs(player.getX()-l.endX());
            float dy=Math.abs(player.getY()-l.endY());
            float rx=player.width()*0.27f+b.size*sprite.aspectRatio*0.22f;
            float ry=player.getSize()*0.26f+b.size*0.24f;
            if(dx>rx || dy>ry)continue;
            boolean edible=b.size<player.getSize()*CAN_EAT_RATIO;
            if(edible) {
                if(!player.isStunned()) {
                    l.beginReturnAfterEating();
                    reward(b.points,l.endX(),l.endY()+b.size*0.5f+10f);
                }
            } else if(l.hazardous() && player.canBeHurt()) {
                startHooking(l);
                break;
            }
            if(state!=State.PLAYING)break;
        }
    }
    private void checkFreeFishCollisions() {
        if(player.isStunned())return;
        for(FreeFish f:freeFish) {
            if(!f.alive)continue;
            BaitType b=kinds[f.type];
            float dx=Math.abs(player.getX()-f.x),dy=Math.abs(player.getY()-f.y);
            if(dx<player.width()*0.28f+b.size*0.33f && dy<player.getSize()*0.28f+b.size*0.30f) {
                f.alive=false;f.respawnDelay=MathUtils.random(1.5f,4f);
                reward(5,f.x,f.y+25f);
                if(state!=State.PLAYING)break;
            }
        }
    }
    private void moveCamera(float dt) {
        OrthographicCamera cam=camera();
        if(player.isRespawning() || hookedLine!=null)return;
        float hw=worldViewport.getWorldWidth()/2f,hh=worldViewport.getWorldHeight()/2f;
        float tx=MathUtils.clamp(player.getX(),hw,WORLD_WIDTH-hw);
        float ty=MathUtils.clamp(player.getY(),hh,WORLD_HEIGHT-hh);
        float t=1f-(float)Math.exp(-CAMERA_FOLLOW_SPEED*dt);
        cam.position.x=MathUtils.clamp(MathUtils.lerp(cam.position.x,tx,t),hw,WORLD_WIDTH-hw);
        cam.position.y=MathUtils.clamp(MathUtils.lerp(cam.position.y,ty,t),hh,WORLD_HEIGHT-hh);
        cam.update();
    }

    private void drawRect(float x,float y,float w,float h,float r,float g,float b,float a) {
        batch.setColor(r,g,b,a);
        batch.draw(assets.solid(),x,y,w,h);
        batch.setColor(Color.WHITE);
    }
    private void drawSegment(float x1,float y1,float x2,float y2,float width,
                             float r,float g,float b,float a) {
        float dx=x2-x1,dy=y2-y1;
        float length=(float)Math.sqrt(dx*dx+dy*dy);
        float degrees=(float)Math.toDegrees(Math.atan2(dy,dx));
        batch.setColor(r,g,b,a);
        batch.draw(pixelRegion,x1,y1-width/2f,0f,width/2f,
                length,width,1f,1f,degrees);
        batch.setColor(Color.WHITE);
    }
    private void drawRare() {
        if(rareActive) {
            com.badlogic.gdx.graphics.g2d.TextureRegion f=rareFrames.getKeyFrame(rareTime,true);
            float w=RARE_RENDER_H*(float)f.getRegionWidth()/f.getRegionHeight();
            // Vua ve sprite voi nearest-filter de giu net Pixel Art.
            batch.setColor(Color.WHITE);
            batch.draw(f,rareX-w/2f,rareY-RARE_RENDER_H/2f,
                    w/2f,RARE_RENDER_H/2f,w,RARE_RENDER_H,
                    rareFacingRight?-1f:1f,1f,0f);
        }
        for(Glitter sp:glitter) {
            float a=MathUtils.clamp(sp.life/sp.fullLife,0f,1f);
            drawRect(sp.x,sp.y,sp.size,sp.size,1f,0.95f,0.30f,a);
            if(sp.size>4f)drawRect(sp.x+1.5f,sp.y-2f,1.5f,sp.size+4f,0.85f,1f,0.60f,a*0.6f);
        }
    }

    private String clock() {
        int seconds=Math.max(0,180-(int)timePassed);
        return String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
    }

    @Override public void render(float delta) {
        float dt=Math.min(delta,0.05f);
        if(state==State.PLAYING && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))setState(State.PAUSED);
        else if(state==State.PAUSED && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))setState(State.PLAYING);
        else if(state==State.PAUSED) {
            cursorWorld.set(Gdx.input.getX(),Gdx.input.getY());hudViewport.unproject(cursorWorld);
            if(Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                if(hud.isResumeClicked(cursorWorld.x,cursorWorld.y))setState(State.PLAYING);
                else if(hud.isPauseRestartClicked(cursorWorld.x,cursorWorld.y)) {
                    reset(); return;
                } else if(hud.isMainMenuClicked(cursorWorld.x,cursorWorld.y)) {
                    game.openLevelSelect();return;
                } else if(hud.isSoundClicked(cursorWorld.x,cursorWorld.y))
                    game.setMasterSoundEnabled(!game.masterSoundEnabled());
                else if(hud.isVolumeMinusClicked(cursorWorld.x,cursorWorld.y))
                    game.setMasterVolume(game.masterVolume()-0.10f);
                else if(hud.isVolumePlusClicked(cursorWorld.x,cursorWorld.y))
                    game.setMasterVolume(game.masterVolume()+0.10f);
                else if(hud.isVolumeBarClicked(cursorWorld.x,cursorWorld.y)) {
                    draggingVolume=true;game.setMasterVolume(hud.volumeFromX(cursorWorld.x));
                }
            }
            if(!Gdx.input.isButtonPressed(Input.Buttons.LEFT))draggingVolume=false;
            else if(draggingVolume)game.setMasterVolume(hud.volumeFromX(cursorWorld.x));
        } else if(state==State.PLAYING)updatePlaying(dt);
        else {
            if(state==State.LOST)player.updateDeath(dt);
            hud.update(dt);
            if(state==State.LOST && Gdx.input.isKeyJustPressed(Input.Keys.R))reset();
            else if(Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                cursorWorld.set(Gdx.input.getX(),Gdx.input.getY());hudViewport.unproject(cursorWorld);
                if(hud.isRestartClicked(cursorWorld.x,cursorWorld.y)) {
                    if(state==State.WON)game.openLevelSelect();else reset();
                    return;
                }
            }
        }

        Gdx.gl.glClearColor(0f,0.14f,0.22f,1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        worldViewport.apply();
        batch.setProjectionMatrix(camera().combined);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(background,0f,0f,WORLD_WIDTH,WORLD_HEIGHT);
        for(FishingLine line:lines)line.draw();
        for(FreeFish fish:freeFish)fish.draw();
        tailBubbles.draw(batch);
        bubbles.draw(batch);
        drawRare();
        player.draw(batch,assets,state==State.LOST);
        hud.drawPopups(batch,font);
        batch.end();

        hudViewport.apply();
        batch.setProjectionMatrix(hudViewport.getCamera().combined);
        batch.begin();
        hud.setTimerText(clock(),timePassed>150f);
        hud.draw(batch,font,scoring.getTotal(),scoring.getProgress(),player.getLives(),player.getDashCooldown(),comboTimes.size());
        if(state==State.WON)hud.drawWin(batch,font,scoring.getTotal());
        if(state==State.LOST)hud.drawGameOver(batch,font,scoring.getTotal());
        if(state==State.PAUSED)hud.drawPause(batch,font,game.masterSoundEnabled(),game.masterVolume());
        batch.end();
    }

    @Override public void resize(int width,int height) {
        int reserved=Math.max(1,Math.round(height*HUD_HEIGHT/UI_HEIGHT));
        worldViewport.update(width,Math.max(1,height-reserved),false);
        hudViewport.update(width,height,true);
        hud.setLayout(hudViewport.getWorldWidth(),hudViewport.getWorldHeight());
        float left=worldViewport.getScreenX()+1f;
        float right=worldViewport.getScreenX()+worldViewport.getScreenWidth()-2f;
        float top=height-worldViewport.getScreenY()-worldViewport.getScreenHeight()+1f;
        float bottom=height-worldViewport.getScreenY()-2f;
        mouseX=MathUtils.clamp(mouseX,left,right);
        mouseY=MathUtils.clamp(mouseY,top,bottom);
    }
    @Override public void hide() {Gdx.input.setCursorCatched(false);cursorVisible=true;}
    @Override public void dispose() {
        Gdx.input.setCursorCatched(false);
        batch.dispose();font.dispose();tailBubbles.dispose();assets.dispose();
    }
}

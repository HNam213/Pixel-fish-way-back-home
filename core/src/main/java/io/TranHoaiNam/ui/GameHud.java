package io.TranHoaiNam.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import io.TranHoaiNam.config.GameConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Thanh HUD pixel o vung rieng tren map. Khung go, kinh bien va cac vach
 * deu duoc ve rieng bang primitive, khong cat tu anh concept.
 * Texture duoc muon tu GameAssets; HUD khong so huu hay dispose chung.
 */
public class GameHud {

    private static final float POPUP_LIFETIME = 1.05f;
    private static final float POPUP_SPEED = 43f;
    private static final String[] STAGE_NAMES = {
            "SHALLOW REEF", "TROPICAL LAGOON", "FISHING VILLAGE", "MIDNIGHT COAST",
            "CORAL PARADISE", "TWILIGHT REEF", "ENDLESS TUNNEL"
    };
    private static final String[] MILESTONE_LABELS = milestoneLabels();

    private static class ScorePopup {
        String text;
        float x;
        float y;
        float time;

        ScorePopup(String text, float x, float y) {
            this.text = text;
            this.x = x;
            this.y = y;
        }
    }

    private float uiWidth = GameConfig.VIEW_WIDTH;
    private float uiHeight = GameConfig.UI_HEIGHT;
    private final Texture pixel;
    private final Texture winImage;
    private final HudSkin skin;
    private TextureRegion lifeIcon;
    private String stageName="WAY BACK HOME", timerText, timerLine;
    private boolean timerUrgent;
    public void setLevel(int level, TextureRegion icon) {
        stageName="MAP "+level+" / "+(level>=1 && level<=STAGE_NAMES.length ? STAGE_NAMES[level-1] : "OCEAN");
        lifeIcon=icon;
    }
    public void setTimerText(String timer, boolean urgent) {
        if (timer == null ? timerText != null : !timer.equals(timerText)) {
            timerText = timer;
            timerLine = timer == null ? null : "TIME  " + timer;
        }
        timerUrgent = urgent;
    }
    private final GlyphLayout textLayout = new GlyphLayout();
    private final List<ScorePopup> popups = new ArrayList<>();
    private static final float FLIGHT_TIME = .68f;
    private static final class ScoreFlight {
        int amount; String text; float x,y,age,nx,ny; boolean projected;
        ScoreFlight(int amount,String text,float x,float y){this.amount=amount;this.text=text;this.x=x;this.y=y;}
    }
    private final List<ScoreFlight> flights = new ArrayList<>();
    private final Vector2 projection = new Vector2();
    private float scorePulse, animationTime;
    private int pendingScore;
    private float scoreX, scoreW, growthX, growthW, skillX, skillW, lifeX, lifeW;
    private float scoreTargetX, scoreTargetY;
    private int cachedScore = Integer.MIN_VALUE, cachedGrowth = Integer.MIN_VALUE;
    private int cachedLives = Integer.MIN_VALUE, cachedDashTenths = Integer.MIN_VALUE;
    private String scoreText = "000000", growthText = "0 / 800", livesText = "3";
    private final StringBuilder numberBuilder = new StringBuilder(20);
    private String cachedSkillSource, skillStatusText = "READY", skillDetailText = "";
    private boolean customSkill, skillReady = true, skillActive;
    private float skillPower = 1f;
    /** Điểm thật cập nhật ngay; số trên HUD nhận điểm khi hiệu ứng đến đích. */
    public void addScoreFlight(int amount,String text,float x,float y){
        if(amount>0) {
            flights.add(new ScoreFlight(amount,text,x,y));
            pendingScore += amount;
        }
    }
    public void drawScoreFlights(SpriteBatch batch,BitmapFont font,Viewport world,Viewport hud){
        float batchColor=batch.getPackedColor();
        float targetX=scoreTargetX,targetY=scoreTargetY;
        for(int i=0;i<flights.size();i++){
            ScoreFlight p=flights.get(i);
            if(!p.projected){
                projection.set(p.x,p.y); world.project(projection);
                projection.x=Math.max(world.getScreenX()+3,Math.min(world.getScreenX()+world.getScreenWidth()-3,projection.x));
                projection.y=Math.max(world.getScreenY()+3,Math.min(world.getScreenY()+world.getScreenHeight()-3,projection.y));
                projection.y=Gdx.graphics.getHeight()-projection.y; hud.unproject(projection);
                p.nx=projection.x/uiWidth;p.ny=projection.y/uiHeight;p.projected=true;
            }
            float t=clamp(p.age/FLIGHT_TIME), q=t*t*(3f-2f*t);
            float x=p.nx*uiWidth+(targetX-p.nx*uiWidth)*q;
            float y=p.ny*uiHeight+(targetY-p.ny*uiHeight)*q+34f*(float)Math.sin(Math.PI*t);
            float alpha=1f-clamp((t-.62f)/.38f);
            skin.text(batch,p.text,x,y,180,22f-8f*t,HudSkin.GOLD,alpha,0);
        }
        String discovery=io.TranHoaiNam.journal.JournalManager.notice();
        if(!discovery.isEmpty()){
            float nw=Math.min(uiWidth-24,skin.measure(discovery,13)+36), ny=uiHeight-GameConfig.HUD_HEIGHT-28;
            skin.rounded(batch,(uiWidth-nw)/2,ny-19,nw,30,6,0x06334b);
            skin.textCenter(batch,discovery,uiWidth/2,ny-3,nw-22,13,HudSkin.GOLD);
        }
        batch.setPackedColor(batchColor);
    }
    private int shownScore(int total){return Math.max(0,total-pendingScore);}
    public void finishScoreFlights(){flights.clear();pendingScore=0;scorePulse=0f;}
    private final Rectangle restartButton;
    private final Rectangle resumeButton;
    private final Rectangle pauseRestartButton;
    private final Rectangle soundButton;
    private final Rectangle volumeBar;
    private final Rectangle volumeMinusButton;
    private final Rectangle volumePlusButton;
    private final Rectangle mainMenuButton;

    public GameHud(Texture solidTexture, Texture winTexture) {
        this.pixel = solidTexture;
        this.winImage = winTexture;
        this.skin = new HudSkin(solidTexture);
        this.restartButton = new Rectangle(
                uiWidth / 2f - 145f,
                108f,
                290f,
                66f
        );
        resumeButton = new Rectangle(uiWidth / 2f - 170f, 394f, 340f, 58f);
        pauseRestartButton = new Rectangle(uiWidth / 2f - 170f, 320f, 340f, 58f);
        mainMenuButton = new Rectangle(uiWidth / 2f - 170f, 246f, 340f, 58f);
        soundButton = new Rectangle(uiWidth / 2f - 170f, 172f, 340f, 58f);
        volumeBar = new Rectangle(uiWidth / 2f - 120f, 120f, 240f, 16f);
        volumeMinusButton = new Rectangle(uiWidth / 2f - 188f, 108f, 45f, 36f);
        volumePlusButton = new Rectangle(uiWidth / 2f + 143f, 108f, 45f, 36f);
        layoutCards();
    }

    /** Can lai HUD theo kich thuoc ExtendViewport sau khi fullscreen/resize. */
    public void setLayout(float worldWidth, float worldHeight) {
        uiWidth = worldWidth;
        uiHeight = worldHeight;
        restartButton.set(uiWidth / 2f - 145f, 108f, 290f, 66f);
        resumeButton.set(uiWidth / 2f - 170f, 394f, 340f, 58f);
        pauseRestartButton.set(uiWidth / 2f - 170f, 320f, 340f, 58f);
        mainMenuButton.set(uiWidth / 2f - 170f, 246f, 340f, 58f);
        soundButton.set(uiWidth / 2f - 170f, 172f, 340f, 58f);
        volumeBar.set(uiWidth / 2f - 120f, 120f, 240f, 16f);
        volumeMinusButton.set(uiWidth / 2f - 188f, 108f, 45f, 36f);
        volumePlusButton.set(uiWidth / 2f + 143f, 108f, 45f, 36f);
        layoutCards();
    }

    public void reset() {
        popups.clear(); flights.clear(); pendingScore=0; scorePulse=0f; animationTime=0f;
        cachedScore=Integer.MIN_VALUE;cachedGrowth=Integer.MIN_VALUE;cachedLives=Integer.MIN_VALUE;
        cachedDashTenths=Integer.MIN_VALUE;cachedSkillSource=null;customSkill=false;
    }

    public void addPopup(String value, float x, float y) {
        popups.add(new ScorePopup(value, x, y));
    }

    public void update(float delta) {
        delta=Math.max(0f,delta);
        animationTime+=delta;
        scorePulse=Math.max(0f,scorePulse-delta);
        for(int i=flights.size()-1;i>=0;i--){
            ScoreFlight p=flights.get(i);p.age+=delta;
            if(p.age>=FLIGHT_TIME){flights.remove(i);pendingScore=Math.max(0,pendingScore-p.amount);scorePulse=.23f;}
        }
        for (int i=popups.size()-1;i>=0;i--) {
            ScorePopup popup = popups.get(i);
            popup.time += delta;
            popup.y += POPUP_SPEED * delta;
            if (popup.time >= POPUP_LIFETIME) {
                popups.remove(i);
            }
        }
    }

    public void drawPopups(SpriteBatch batch, BitmapFont font) {
        float fr=font.getColor().r,fg=font.getColor().g,fb=font.getColor().b,fa=font.getColor().a;
        for (int i=0;i<popups.size();i++) {
            ScorePopup popup=popups.get(i);
            float alpha = clamp(1f - popup.time / POPUP_LIFETIME);
            font.setColor(1f, 0.94f, 0.26f, alpha);
            drawCentered(batch, font, popup.text, popup.x, popup.y);
        }
        font.setColor(fr,fg,fb,fa);
    }

    /** HUD o vung rieng PHIA TREN map (720..810), khong che nguoi choi. */
    public void draw(SpriteBatch batch, BitmapFont font, int score, int progressScore, int lives,
                     float dashCooldown, int comboCount) {
        draw(batch,font,score,progressScore,lives,dashCooldown,comboCount,null);
    }
    public void draw(SpriteBatch batch, BitmapFont callerFont, int score, int progressScore, int lives,
                     float dashCooldown, int comboCount, String skillLabel) {
        // The caller's font is deliberately untouched. HudSkin owns only Java font state.
        float bottom=uiHeight-GameConfig.HUD_HEIGHT;
        float batchColor=batch.getPackedColor();
        updateText(shownScore(score),progressScore,lives);
        updateSkill(dashCooldown,skillLabel);
        boolean combo=comboCount>=GameConfig.COMBO_REQUIRED_FISH;
        float pulse=clamp(scorePulse/.23f);
        float cardY=bottom+6f,cardH=78f;
        skin.dock(batch,uiWidth,bottom,GameConfig.HUD_HEIGHT);
        skin.panel(batch,scoreX,cardY,scoreW,cardH);
        skin.panel(batch,growthX,cardY,growthW,cardH);
        skin.panel(batch,skillX,cardY,skillW,cardH);
        skin.panel(batch,lifeX,cardY,lifeW,cardH);

        // Geometry first, then sprites and text: the shared font atlas remains one batch.
        skin.coin(batch,scoreX+32,bottom+35,pulse);
        skin.fishMark(batch,growthX+14,bottom+68);
        int count=GameConfig.SCORE_MILESTONES.length;
        float barW=(growthW-30f-(count-1)*5f)/count;
        for(int i=0;i<count;i++){
            int from=i==0?0:GameConfig.SCORE_MILESTONES[i-1],to=GameConfig.SCORE_MILESTONES[i];
            float progress=clamp((progressScore-from)/(float)Math.max(1,to-from));
            float x=Math.round(growthX+15+i*(barW+5));
            skin.meter(batch,x,bottom+31,Math.round(barW),25,progress,0x32b88b,0x8be2a1);
        }
        skin.skillIcon(batch,skillX+32,bottom+37,customSkill,skillReady,skillActive,animationTime);
        float keyW=customSkill?76f:39f,keyX=skillX+skillW-keyW-13f;
        skin.keycap(batch,keyX,bottom+60,keyW,18);
        skin.smallMeter(batch,skillX+58,bottom+18,skillW-72,13,skillPower,
                skillReady?0x5ccf83:skillActive?0x55d5e9:0xf0b754);

        float socketSize=timerLine==null?36f:30f;
        float socketGap=timerLine==null?8f:6f;
        int slots=GameConfig.PLAYER_START_LIVES;
        float socketsW=slots*socketSize+Math.max(0,slots-1)*socketGap;
        float socketsX=timerLine==null?lifeX+(lifeW-socketsW)*.5f:lifeX+14f;
        for(int i=0;i<slots;i++){
            float cx=socketsX+socketSize*.5f+i*(socketSize+socketGap);
            skin.well(batch,cx,bottom+35,socketSize,i<lives);
        }
        float escapeX=lifeX+lifeW-53;
        skin.keycap(batch,escapeX,bottom+60,39,18);
        float comboX=growthX+growthW*.56f-54;
        if(combo)skin.badge(batch,comboX,bottom+60,108,18);
        if(timerLine!=null){
            float alert=timerUrgent?.70f+.30f*(float)Math.sin(animationTime*4f):1f;
            skin.rect(batch,lifeX+lifeW-97,bottom+50,3,3,timerUrgent?0xffb679:0x89d3dc,alert);
        }

        // The input region is borrowed; do not flip it or dispose its shared texture.
        if(lifeIcon!=null){
            float aspect=lifeIcon.getRegionWidth()/Math.max(1f,lifeIcon.getRegionHeight());
            float iconW=socketSize-8f,iconH=iconW/Math.max(.01f,aspect);
            if(iconH>socketSize-10f){iconH=socketSize-10f;iconW=iconH*aspect;}
            for(int i=0;i<slots;i++){
                float cx=socketsX+socketSize*.5f+i*(socketSize+socketGap);
                float bob=i<lives?Math.round(Math.sin(animationTime*1.4f+i)*.7f):0;
                batch.setColor(1f,1f,1f,i<lives?1f:.20f);
                batch.draw(lifeIcon,Math.round(cx-iconW*.5f),Math.round(bottom+35-iconH*.5f+bob),
                        Math.round(iconW),Math.round(iconH));
            }
        }
        batch.setColor(Color.WHITE);

        skin.textLeft(batch,"SCORE",scoreX+15,bottom+68,62,13,HudSkin.CREAM);
        skin.textRight(batch,stageName,scoreX+scoreW-14,bottom+68,scoreW-106,9,HudSkin.MUTED);
        float numberW=skin.textLeft(batch,scoreText,scoreX+61,bottom+35,scoreW-76,27f+pulse,HudSkin.CREAM);
        scoreTargetX=scoreX+61+numberW*.5f;scoreTargetY=bottom+35;
        skin.textLeft(batch,"GROWTH",growthX+40,bottom+68,growthW*.42f,13,HudSkin.CREAM);
        skin.textRight(batch,growthText,growthX+growthW-15,bottom+68,growthW*.42f,14,HudSkin.CREAM);
        for(int i=0;i<count;i++){
            float x=Math.round(growthX+15+i*(barW+5));
            skin.textCenter(batch,MILESTONE_LABELS[i],x+barW*.5f,bottom+20,barW-8,10,
                    progressScore>=GameConfig.SCORE_MILESTONES[i]?HudSkin.GOLD:HudSkin.MUTED);
        }

        skin.textLeft(batch,customSkill?"SUCTION":"DASH",skillX+15,bottom+68,skillW-keyW-43,13,HudSkin.CREAM);
        skin.textCenter(batch,customSkill&&skillReady?"HOLD RMB":customSkill?"RMB":"LMB",
                keyX+keyW*.5f,bottom+69,keyW-8,10,HudSkin.CREAM);
        int stateColor=skillReady?HudSkin.MINT:skillActive?HudSkin.CYAN:HudSkin.GOLD;
        float detailW=skillDetailText.isEmpty()?0f:40f;
        skin.textLeft(batch,skillStatusText,skillX+58,bottom+44,skillW-73-detailW,16,stateColor);
        if(!skillDetailText.isEmpty())skin.textRight(batch,skillDetailText,skillX+skillW-14,bottom+44,43,11,HudSkin.CREAM);

        skin.textLeft(batch,"LIVES",lifeX+15,bottom+68,lifeW*.33f,13,HudSkin.CREAM);
        skin.textCenter(batch,"ESC",escapeX+19.5f,bottom+69,31,10,HudSkin.CREAM);
        if(combo)skin.textCenter(batch,"COMBO x2",comboX+54,bottom+69,98,10,HudSkin.DARK);
        if(timerLine!=null){
            float timerX=lifeX+lifeW-56;
            skin.textCenter(batch,"TIME",timerX,bottom+50,78,10,HudSkin.MUTED);
            skin.textCenter(batch,timerText,timerX,bottom+29,88,18,timerUrgent?HudSkin.ORANGE:HudSkin.CREAM);
        }
        if(lifeIcon==null)skin.textCenter(batch,livesText,lifeX+lifeW*.5f,bottom+35,lifeW-30,24,HudSkin.CREAM);
        batch.setPackedColor(batchColor);
    }

    private void layoutCards(){
        float usable=Math.max(1f,uiWidth-40f);
        scoreW=Math.round(usable*.21f);growthW=Math.round(usable*.39f);skillW=Math.round(usable*.21f);
        lifeW=usable-scoreW-growthW-skillW;
        scoreX=8f;growthX=scoreX+scoreW+8f;skillX=growthX+growthW+8f;lifeX=skillX+skillW+8f;
        scoreTargetX=scoreX+scoreW*.57f;scoreTargetY=uiHeight-GameConfig.HUD_HEIGHT+35f;
    }
    private static String[] milestoneLabels(){
        String[] result=new String[GameConfig.SCORE_MILESTONES.length];
        for(int i=0;i<result.length;i++)result[i]=Integer.toString(GameConfig.SCORE_MILESTONES[i]);
        return result;
    }
    private void updateText(int score,int growth,int lives){
        if(score!=cachedScore){
            cachedScore=score;numberBuilder.setLength(0);numberBuilder.append(score);
            while(numberBuilder.length()<6)numberBuilder.insert(0,'0');
            scoreText=numberBuilder.toString();
        }
        if(growth!=cachedGrowth){cachedGrowth=growth;growthText=growth+" / "+GameConfig.SCORE_TO_WIN;}
        if(lives!=cachedLives){cachedLives=lives;livesText=Integer.toString(lives);}
    }
    private void updateSkill(float cooldown,String label){
        if(label==null){
            boolean ready=cooldown<=.001f;
            int tenths=Math.max(0,Math.round(cooldown*10f));
            if(customSkill||tenths!=cachedDashTenths||skillReady!=ready){
                cachedDashTenths=tenths;
                skillStatusText=ready?"READY":"COOLDOWN";
                skillDetailText=ready?"":tenths/10+"."+tenths%10+"s";
            }
            customSkill=false;cachedSkillSource=null;skillReady=ready;skillActive=false;
            skillPower=ready?1f:clamp(1f-cooldown/GameConfig.DASH_COOLDOWN);
        }else if(!customSkill||!label.equals(cachedSkillSource)){
            customSkill=true;cachedSkillSource=label;
            skillReady=label.contains("READY")||label.startsWith("HOLD");
            skillActive=label.startsWith("SUCTION");
            boolean cooling=label.startsWith("COOLDOWN");
            skillStatusText=skillReady?"READY":skillActive?"ACTIVE":cooling?"COOLDOWN":label;
            skillDetailText="";skillPower=skillReady?1f:0f;
            float seconds=numberIn(label);
            if(!Float.isNaN(seconds)){
                int tenths=Math.max(0,Math.round(seconds*10f));
                skillDetailText=tenths/10+"."+tenths%10+"s";
                if(cooling)skillPower=clamp(1f-seconds/5f);
                else if(skillActive)skillPower=clamp(seconds/1.5f);
            }
        }
    }
    private static float numberIn(String text){
        float value=0f,place=1f;boolean started=false,fraction=false;
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);
            if(c>='0'&&c<='9'){
                started=true;
                if(fraction){place*=.1f;value+=(c-'0')*place;}else value=value*10f+c-'0';
            }else if(c=='.'&&started&&!fraction)fraction=true;
            else if(started)break;
        }
        return started?value:Float.NaN;
    }
    /** Menu ESC: RESUME, MAIN MENU, SOUND ON/OFF, VOLUME slider. */
    public void drawPause(SpriteBatch batch, BitmapFont font, boolean soundEnabled, float volume) {
        drawDarkOverlay(batch);
        float cx = uiWidth / 2f;
        fillRect(batch, cx - 270f, 74f, 540f, 498f,
                0.02f, 0.14f, 0.20f, 0.97f);
        font.setColor(Color.WHITE);
        drawCentered(batch, font, "PAUSED", cx, 524f);
        fillRect(batch, resumeButton.x, resumeButton.y,
                resumeButton.width, resumeButton.height,
                0.10f, 0.54f, 0.42f, 1f);
        drawCentered(batch, font, "RESUME (ESC)", cx, resumeButton.y + 38f);
        fillRect(batch, pauseRestartButton.x, pauseRestartButton.y,
                pauseRestartButton.width, pauseRestartButton.height,
                0.65f, 0.41f, 0.13f, 1f);
        drawCentered(batch, font, "RESTART LEVEL", cx, pauseRestartButton.y + 38f);
        fillRect(batch, mainMenuButton.x, mainMenuButton.y,
                mainMenuButton.width, mainMenuButton.height,
                0.12f, 0.37f, 0.56f, 1f);
        drawCentered(batch, font, "BACK TO MAP", cx, mainMenuButton.y + 38f);
        fillRect(batch, soundButton.x, soundButton.y,
                soundButton.width, soundButton.height,
                soundEnabled ? 0.13f : 0.27f,
                soundEnabled ? 0.51f : 0.29f,
                soundEnabled ? 0.41f : 0.33f, 1f);
        drawCentered(batch, font, soundEnabled ? "SOUND: ON" : "SOUND: OFF",
                cx, soundButton.y + 38f);
        font.setColor(Color.WHITE);
        drawCentered(batch, font, "VOLUME  " + Math.round(volume * 100f) + "%",
                cx, 160f);
        fillRect(batch, volumeBar.x, volumeBar.y, volumeBar.width, volumeBar.height,
                0.16f, 0.28f, 0.32f, 1f);
        fillRect(batch, volumeBar.x, volumeBar.y,
                volumeBar.width * clamp(volume), volumeBar.height,
                0.28f, 0.79f, 0.89f, 1f);
        float knobX = volumeBar.x + volumeBar.width * clamp(volume) - 5f;
        fillRect(batch, knobX, volumeBar.y - 5f, 10f, volumeBar.height + 10f,
                0.91f, 0.97f, 1f, 1f);
        fillRect(batch, volumeMinusButton.x, volumeMinusButton.y,
                volumeMinusButton.width, volumeMinusButton.height,
                0.08f, 0.38f, 0.52f, 1f);
        fillRect(batch, volumePlusButton.x, volumePlusButton.y,
                volumePlusButton.width, volumePlusButton.height,
                0.08f, 0.38f, 0.52f, 1f);
        drawCentered(batch, font, "-", volumeMinusButton.x + 22f, volumeMinusButton.y + 28f);
        drawCentered(batch, font, "+", volumePlusButton.x + 22f, volumePlusButton.y + 28f);
    }

    public boolean isResumeClicked(float x, float y) { return resumeButton.contains(x, y); }
    public boolean isPauseRestartClicked(float x, float y) { return pauseRestartButton.contains(x, y); }
    public boolean isMainMenuClicked(float x, float y) { return mainMenuButton.contains(x, y); }
    public boolean isSoundClicked(float x, float y) { return soundButton.contains(x, y); }
    public boolean isVolumeBarClicked(float x, float y) {
        return x >= volumeBar.x - 7f && x <= volumeBar.x + volumeBar.width + 7f
                && y >= volumeBar.y - 12f && y <= volumeBar.y + volumeBar.height + 12f;
    }
    public float volumeFromX(float x) {
        return clamp((x - volumeBar.x) / volumeBar.width);
    }
    public boolean isVolumeMinusClicked(float x, float y) { return volumeMinusButton.contains(x, y); }
    public boolean isVolumePlusClicked(float x, float y) { return volumePlusButton.contains(x, y); }

    public void drawWin(SpriteBatch batch, BitmapFont font, int score) {
        finishScoreFlights();
        drawDarkOverlay(batch);
        float wWorld = uiWidth;
        float hWorld = (uiHeight - GameConfig.HUD_HEIGHT);

        if (winImage != null) {
            float maxW = wWorld * 0.70f;
            float maxH = hWorld * 0.51f;
            float scale = Math.min(maxW / winImage.getWidth(),
                    maxH / winImage.getHeight());
            float imageW = winImage.getWidth() * scale;
            float imageH = winImage.getHeight() * scale;
            batch.setColor(Color.WHITE);
            batch.draw(winImage, (wWorld - imageW) / 2f,
                    hWorld * 0.33f, imageW, imageH);
        }

        font.setColor(Color.WHITE);
        drawCentered(batch, font, "YOU WIN! SCORE: " + score,
                wWorld / 2f, hWorld * 0.29f);
        drawRestartButton(batch, font, "BACK TO MAP");
    }

    public void drawGameOver(SpriteBatch batch, BitmapFont font, int score) {
        drawDarkOverlay(batch);
        font.setColor(Color.WHITE);
        drawCentered(batch, font, "GAME OVER",
                uiWidth / 2f,
                (uiHeight - GameConfig.HUD_HEIGHT) * 0.61f);
        drawCentered(batch, font, "SCORE: " + score,
                uiWidth / 2f,
                (uiHeight - GameConfig.HUD_HEIGHT) * 0.49f);
        drawRestartButton(batch, font, "PLAY AGAIN (R)");
    }

    public boolean isRestartClicked(float x, float y) {
        return restartButton.contains(x, y);
    }

    private void drawRestartButton(SpriteBatch batch, BitmapFont font, String title) {
        fillRect(batch, restartButton.x, restartButton.y,
                restartButton.width, restartButton.height,
                0.06f, 0.54f, 0.36f, 1f);
        font.setColor(Color.WHITE);
        drawCentered(batch, font, title,
                restartButton.x + restartButton.width / 2f,
                restartButton.y + restartButton.height / 2f + 6f);
    }

    private void drawDarkOverlay(SpriteBatch batch) {
        fillRect(batch, 0f, 0f,
                uiWidth, uiHeight,
                0f, 0f, 0f, 0.78f);
    }

    private void fillRect(SpriteBatch batch,
                          float x, float y, float width, float height,
                          float r, float g, float b, float a) {
        batch.setColor(r, g, b, a);
        batch.draw(pixel, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    private void drawCentered(SpriteBatch batch, BitmapFont font,
                              String text, float centerX, float baselineY) {
        textLayout.setText(font, text);
        font.draw(batch, text, centerX - textLayout.width / 2f, baselineY);
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}

package io.TranHoaiNam.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import io.TranHoaiNam.config.GameConfig;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Giao dien game: SCORE, LIVES, 3 vach tien do,
 * diem noi khi an ca, Win/Game Over va nut choi lai.
 *
 * Yeu cau: GameConfig.java co VIEW_WIDTH, VIEW_HEIGHT,
 * SCORE_MILESTONES va TOTAL_BARS.
 */
public class GameHud {

    private static final float POPUP_LIFETIME = 1.05f;
    private static final float POPUP_SPEED = 43f;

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
    private TextureRegion lifeIcon;
    private String stageName="WAY BACK HOME", timerText;
    private boolean timerUrgent;
    public void setLevel(int level, TextureRegion icon) {
        String[] names={"SHALLOW REEF","TROPICAL LAGOON","FISHING VILLAGE","MIDNIGHT COAST","CORAL PARADISE","TWILIGHT REEF","ENDLESS TUNNEL"};
        stageName="MAP "+level+" / "+(level>=1 && level<=names.length ? names[level-1] : "OCEAN");
        lifeIcon=icon;
    }
    public void setTimerText(String timer, boolean urgent) {timerText=timer;timerUrgent=urgent;}
    private final GlyphLayout textLayout = new GlyphLayout();
    private final List<ScorePopup> popups = new ArrayList<>();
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
    }

    public void reset() {
        popups.clear();
    }

    public void addPopup(String value, float x, float y) {
        popups.add(new ScorePopup(value, x, y));
    }

    public void update(float delta) {
        Iterator<ScorePopup> iterator = popups.iterator();
        while (iterator.hasNext()) {
            ScorePopup popup = iterator.next();
            popup.time += delta;
            popup.y += POPUP_SPEED * delta;
            if (popup.time >= POPUP_LIFETIME) {
                iterator.remove();
            }
        }
    }

    public void drawPopups(SpriteBatch batch, BitmapFont font) {
        for (ScorePopup popup : popups) {
            float alpha = clamp(1f - popup.time / POPUP_LIFETIME);
            font.setColor(1f, 0.94f, 0.26f, alpha);
            drawCentered(batch, font, popup.text, popup.x, popup.y);
        }
        font.setColor(Color.WHITE);
    }

    /** HUD o vung rieng PHIA TREN map (720..810), khong che nguoi choi. */
    public void draw(SpriteBatch batch, BitmapFont font, int score, int progressScore, int lives,
                     float dashCooldown, int comboCount) {
        draw(batch,font,score,progressScore,lives,dashCooldown,comboCount,null);
    }
    public void draw(SpriteBatch batch, BitmapFont font, int score, int progressScore, int lives,
                     float dashCooldown, int comboCount, String skillLabel) {
        float w=uiWidth, bottom=uiHeight-GameConfig.HUD_HEIGHT;
        float sx=font.getData().scaleX, sy=font.getData().scaleY;
        float pad=12f, gap=10f;
        float usable=w-2*pad-3*gap;
        float scoreW=usable*.20f, skillW=usable*.19f, growthW=usable*.40f, lifeW=usable-scoreW-skillW-growthW;
        float x1=pad, x2=x1+scoreW+gap, x3=x2+skillW+gap, x4=x3+growthW+gap;
        fillRect(batch,0,bottom,w,GameConfig.HUD_HEIGHT,.025f,.065f,.12f,1);
        fillRect(batch,0,bottom,w,2,.18f,.67f,.79f,1);
        panel(batch,x1,bottom+8,scoreW,74,.94f,.71f,.27f);
        panel(batch,x2,bottom+8,skillW,74,.24f,.81f,.88f);
        panel(batch,x3,bottom+8,growthW,74,.27f,.78f,.56f);
        panel(batch,x4,bottom+8,lifeW,74,.86f,.47f,.37f);
        font.setColor(.58f,.77f,.86f,1);
        fitText(batch,font,stageName,x1+10,bottom+70,scoreW-20,.92f);
        font.setColor(1f,.84f,.40f,1);
        fitText(batch,font,String.format(java.util.Locale.ROOT,"%06d",score),x1+10,bottom+49,scoreW-20,2.05f);
        font.setColor(.64f,.78f,.87f,1);
        fitText(batch,font,"SCORE",x1+10,bottom+21,scoreW-20,.95f);
        String skill=skillLabel!=null?skillLabel:dashCooldown>.001f?String.format(java.util.Locale.ROOT,"DASH %.1fs",dashCooldown):"DASH READY";
        boolean ready=skill.contains("READY") || skill.startsWith("HOLD");
        boolean active=skill.startsWith("SUCTION");
        font.setColor(.60f,.80f,.88f,1);
        fitText(batch,font,skillLabel==null?"MOVEMENT SKILL":"SUCTION SKILL",x2+10,bottom+70,skillW-20,.95f);
        font.setColor(ready?.38f:active?.34f:1f,ready?1f:active?.91f:.72f,ready?.66f:active?1f:.35f,1);
        fitText(batch,font,skill,x2+10,bottom+47,skillW-20,1.46f);
        fillRect(batch,x2+10,bottom+19,skillW-20,6,.08f,.18f,.24f,1);
        float power=skillLabel==null? (dashCooldown>.001f?clamp(1-dashCooldown/4f):1f) : ready?1f:active?.65f:.20f;
        if(skill.startsWith("COOLDOWN")){try{power=clamp(1-Float.parseFloat(skill.substring(9,skill.length()-1).trim())/5f);}catch(NumberFormatException ignored){}}
        fillRect(batch,x2+10,bottom+19,(skillW-20)*power,6,ready?.26f:.22f,ready?.91f:.60f,.72f,1);
        font.setColor(.60f,.82f,.89f,1);
        fitText(batch,font,"GROWTH",x3+11,bottom+70,growthW*.45f,1.02f);
        font.setColor(.85f,1f,.91f,1);
        font.getData().setScale(1.05f);
        String progressText=progressScore+" / "+GameConfig.SCORE_MILESTONES[GameConfig.SCORE_MILESTONES.length-1];
        textLayout.setText(font,progressText);font.draw(batch,progressText,x3+growthW-11-textLayout.width,bottom+70);
        int count=GameConfig.SCORE_MILESTONES.length;
        float bw=(growthW-24-(count-1)*7)/count;
        for(int i=0;i<count;i++){
            int from=i==0?0:GameConfig.SCORE_MILESTONES[i-1],to=GameConfig.SCORE_MILESTONES[i];
            float p=clamp((progressScore-from)/(float)Math.max(1,to-from)),x=x3+12+i*(bw+7);
            fillRect(batch,x,bottom+35,bw,15,.08f,.19f,.25f,1);
            if(p>0){fillRect(batch,x,bottom+35,bw*p,15,.16f,.70f,.48f,1);fillRect(batch,x,bottom+47,bw*p,3,.55f,.98f,.70f,1);}
            font.getData().setScale(1.05f);font.setColor(p>=1?.47f:.72f,p>=1?1f:.83f,.79f,1);
            drawCentered(batch,font,String.valueOf(to),x+bw/2,bottom+27);
        }
        font.setColor(.62f,.78f,.87f,1);fitText(batch,font,"LIVES",x4+10,bottom+70,lifeW-20,1f);
        if(lifeIcon!=null){
            float step=Math.min(39f,(lifeW-20)/Math.max(3,GameConfig.PLAYER_START_LIVES));
            for(int i=0;i<GameConfig.PLAYER_START_LIVES;i++){
                batch.setColor(1,1,1,i<lives?1f:.23f);
                batch.draw(lifeIcon,x4+9+i*step,bottom+34,step,28);
            }batch.setColor(Color.WHITE);
        }else{font.setColor(Color.WHITE);fitText(batch,font,String.valueOf(lives),x4+10,bottom+54,lifeW-20,1.7f);}
        if(timerText!=null){font.setColor(timerUrgent?1f:.76f,timerUrgent?.38f:.91f,.62f,1);fitText(batch,font,"TIME "+timerText+(comboCount>=GameConfig.COMBO_REQUIRED_FISH?"  x2":""),x4+10,bottom+24,lifeW-20,1.14f);}
        else if(comboCount>=GameConfig.COMBO_REQUIRED_FISH){font.setColor(1f,.82f,.32f,1);fitText(batch,font,"COMBO x2",x4+10,bottom+24,lifeW-20,1.15f);}
        else{font.setColor(.49f,.65f,.73f,1);fitText(batch,font,"KEEP SWIMMING",x4+10,bottom+24,lifeW-20,.95f);}
        font.getData().setScale(sx,sy);font.setColor(Color.WHITE);
    }

    private void panel(SpriteBatch b,float x,float y,float w,float h,float r,float g,float bl){
        fillRect(b,x,y,w,h,.10f,.24f,.33f,1);
        fillRect(b,x+1,y+1,w-2,h-2,.035f,.105f,.17f,1);
        fillRect(b,x+1,y+h-3,w-2,2,r,g,bl,1);
        fillRect(b,x+1,y+1,3,h-2,r*.6f,g*.6f,bl*.6f,1);
    }
    private void fitText(SpriteBatch b,BitmapFont font,String text,float x,float y,float max,float scale){
        font.getData().setScale(scale);textLayout.setText(font,text);
        if(textLayout.width>max)font.getData().setScale(scale*max/textLayout.width);
        font.draw(b,text,x,y);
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

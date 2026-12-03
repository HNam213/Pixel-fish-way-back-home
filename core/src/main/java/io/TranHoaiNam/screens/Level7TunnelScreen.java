package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.config.ScoreProgress;
import io.TranHoaiNam.entities.EnemyFish;
import io.TranHoaiNam.entities.Player;
import io.TranHoaiNam.levels.Level7;
import io.TranHoaiNam.levels.map7.TunnelTerrain;
import io.TranHoaiNam.managers.FishManager;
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
 * Map 7 - Endless Tunnel
 * Mini game cuộn ngang trong hang tối. Di chuyển bằng chuột, giữ chuột phải để hút.
 */
public final class Level7TunnelScreen extends ScreenAdapter {
    private enum State { PLAYING, PAUSED, WON, LOST }

    private static final float WORLD_WIDTH_7 = 60000f;
    private static final float WORLD_HEIGHT_7 = TunnelTerrain.HEIGHT;
    private static final float TIMER_START = 180f;
    private static final float SAFE_LEFT_MARGIN = 240f;
    private static final float KRAKEN_LOSE_TIME = 1.6f;
    private static final float SCROLL_BASE_SPEED = 150f;
    private static final float SCROLL_MAX_SPEED = 280f;
    private static final float SUCTION_LIMIT = 1.5f;
    private static final float SUCTION_COOLDOWN = 5f;
    private static final float SUCTION_RADIUS = 170f;
    private static final float SLOW_FACTOR = 0.45f;
    private static final float RARE_EXTRA_TIME = 10f;
    private static final float RARE_POINTS = 65f;

    private final Main game;
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final StretchViewport worldViewport = new StretchViewport(VIEW_WIDTH, VIEW_HEIGHT);
    private final ExtendViewport hudViewport = new ExtendViewport(VIEW_WIDTH, UI_HEIGHT);
    private final GameAssets assets;
    private final TextureRegion background, pixel, shadowFade;
    private final TunnelTerrain terrain;
    private final Animation<TextureRegion> krakenAnim, jellyAnim;
    private float krakenX, krakenY;
    private final Texture seahorseGlow;
    private final Texture winImage;
    private final Animation<TextureRegion> seahorseAnim;
    private final GameAssets.SpriteSet hunterSprite;
    private final Player player;
    private final FishManager fishManager;
    private final TailBubbleManager tailBubbles = new TailBubbleManager();
    private final GameHud hud;
    private final ScoreProgress scoring = new ScoreProgress();
    private final Vector2 click = new Vector2();
    private final Deque<Float> lastFishTimes = new ArrayDeque<>();
    private final List<HunterFish> hunters = new ArrayList<>();
    private RareSeahorse rare;

    private State state = State.PLAYING;
    private float gameTime;
    private float timeLeft;
    private float scrollX;
    private float scrollSpeed;
    private float krakenDanger;
    private float nextWaveTimer;
    private int queuedHunters;
    private float burstDelay;
    private float nextRareTimer;
    private int rareCount, rareLimit;
    private float hunterDamageCooldown;
    private float suctionHeld;
    private float suctionCooldown;
    private boolean suctionActive, suctionLocked;
    private boolean cursorShown = true;
    private PauseMenu pauseMenu;
    private RunResultPanel resultPanel;
    private int comboRewards, preyEaten;
    private int cachedClockSecond = Integer.MIN_VALUE;
    private String cachedClock = "03:00";
    private int cachedSkillMode = -1, cachedSkillTenth = -1;
    private String cachedSkill = "HOLD RMB: SUCTION";
    private float virtualMouseX;
    private float virtualMouseY;


    private static final class RareSeahorse {
        float x, y, size = 88f;
        float time;
        float dir = -1f;
    }

    private static final class HunterFish {
        float x, y, vx, vy, size, time, angleDeg;
        boolean facingRight;
    }


    public Level7TunnelScreen(Main game) { this(game,new GameAssets()); }

    public Level7TunnelScreen(Main game, GameAssets assets) {
        this.game = game;
        this.assets=assets;
        background = new TextureRegion(assets.texture("images/map7/v3/background.png"));
        pixel = new TextureRegion(assets.solid());
        shadowFade = new TextureRegion(assets.texture("images/map7/v3/shadow_fade.png"));
        terrain = new TunnelTerrain(assets);
        // Hoạt ảnh truy đuổi: 25 frame gốc, 80 ms/frame, phát nhanh gấp 1,5 lần.
        // Chỉ thay đổi nhịp hoạt ảnh, không thay đổi tốc độ đuổi hay điều kiện thua.
        krakenAnim = assets.gridAnimation("images/map7/v3/kraken_chase.png", 5, 5, .080f / 1.5f);
        jellyAnim = assets.gridAnimation("images/map6/hazards/jelly.png", 24, 1, .07f);
        seahorseGlow = assets.texture("images/map6/rare/glow.png");
        winImage = assets.texture("images/ui/Win.png");
        seahorseAnim = assets.gridAnimation("images/map6/rare/seahorse.png", 24, 1, .06f);
        hunterSprite = assets.loadChapterOneFish("images/chapter1/fish/reef_barracuda/");
        player = new Player(assets.loadPlayerSheets("images/player_firefish/", 24, 1),
                WORLD_WIDTH_7, WORLD_HEIGHT_7, true);
        fishManager = new FishManager(assets, new Level7());
        hud = new GameHud(assets.solid(), winImage);
        hud.setLevel(7, assets.gridAnimation("images/player_firefish/Swim/Swim_sheet.png",24,1,.044f).getKeyFrame(0f));
        font.getData().setScale(1.5f);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        reset();
    }

    private OrthographicCamera camera() { return (OrthographicCamera) worldViewport.getCamera(); }

    private void setState(State next) {
        // Kết quả đã chốt: không cho một va chạm cùng frame ghi đè thắng/thua.
        if((state==State.WON||state==State.LOST)&&(next==State.WON||next==State.LOST))return;
        if (next == State.PAUSED && state != State.PAUSED) {
            if (pauseMenu == null) pauseMenu = new PauseMenu();
            pauseMenu.reset();
        }

        state = next;
        setCursorVisible(next != State.PLAYING);
    }

    private void reset() {
        game.endGameplayRun(this);
        if(resultPanel!=null){resultPanel.dispose();resultPanel=null;}
        comboRewards=0;preyEaten=0;
        scoring.reset();
        lastFishTimes.clear();
        hud.reset();
        gameTime = 0f;
        timeLeft = TIMER_START;
        scrollX = 0f;
        scrollSpeed = SCROLL_BASE_SPEED;
        krakenDanger = 0f;
        nextWaveTimer = 2.6f;
        queuedHunters = 0;
        burstDelay = 0f;
        nextRareTimer = MathUtils.random(12f,22f); rareCount=0; rareLimit=MathUtils.random(1,2);
        hunterDamageCooldown = 0f;
        krakenX = -360f; krakenY = WORLD_HEIGHT_7 / 2f;
        suctionHeld = 0f;
        suctionCooldown = 0f;
        suctionActive = false; suctionLocked=false;
        rare = null;
        terrain.reset();
        hunters.clear();
        player.reset();
        player.setPosition(540f, WORLD_HEIGHT_7 * 0.5f);
        OrthographicCamera cam = camera();
        cam.position.set(worldViewport.getWorldWidth() / 2f, player.getY(), 0f);
        cam.update();
        fishManager.reset(player, cam.position.x, cam.position.y,
                worldViewport.getWorldWidth(), worldViewport.getWorldHeight());
        tailBubbles.reset();
        ensureSegments();
        resetVirtualMouse();
        setState(State.PLAYING);
    }

    private void setCursorVisible(boolean visible) {
        if (visible == cursorShown) return;
        if (game.getScreen()==this) game.setCursorHidden(!visible);
        cursorShown = visible;
    }

    private void resetVirtualMouse() {
        virtualMouseX = worldViewport.getScreenX() + worldViewport.getScreenWidth() / 2f;
        virtualMouseY = Gdx.graphics.getHeight()
                - (worldViewport.getScreenY() + worldViewport.getScreenHeight() / 2f);
    }

    private void updateVirtualAim() {
        float left = worldViewport.getScreenX() + 1f;
        float right = worldViewport.getScreenX() + worldViewport.getScreenWidth() - 2f;
        float top = Gdx.graphics.getHeight() - worldViewport.getScreenY()
                - worldViewport.getScreenHeight() + 1f;
        float bottom = Gdx.graphics.getHeight() - worldViewport.getScreenY() - 2f;
        virtualMouseX = MathUtils.clamp(virtualMouseX + Gdx.input.getDeltaX(), left, right);
        virtualMouseY = MathUtils.clamp(virtualMouseY + Gdx.input.getDeltaY(), top, bottom);
        click.set(virtualMouseX, virtualMouseY);
        worldViewport.unproject(click);
    }



    /** Sinh thêm đoạn hang phía trước; tái sử dụng texture thay vì tạo ảnh mỗi frame. */
    private void ensureSegments() { terrain.ensure(scrollX, worldViewport.getWorldWidth()); }



    private float safeGapCenterAt(float x) {
        return terrain.safeY(x, WORLD_HEIGHT_7*.5f, player.width()*.30f, player.getSize()*.33f, gameTime);
    }

    /** Chỉ chặn bước di chuyển gây giao nhau. Không ép tọa độ Y lên mép tường. */
    private void movePlayer(float dt) {
        float ox=player.getX(), oy=player.getY();
        float rx=player.width()*.30f, ry=player.getSize()*.33f;
        boolean slow=terrain.slow(ox,oy,rx,ry,gameTime);
        player.setSpeedFactor(slow?SLOW_FACTOR:1f);
        boolean respawning=player.isRespawning();
        player.update(dt,click.x,click.y,false,0f);
        if(respawning) return;
        float tx=player.getX(), ty=player.getY();
        int steps=Math.max(1,(int)Math.ceil(Math.max(Math.abs(tx-ox),Math.abs(ty-oy))/3f));
        float dx=(tx-ox)/steps,dy=(ty-oy)/steps,x=ox,y=oy;
        // Tách trục để cá có thể trượt dọc theo bề mặt đá, thay vì bị kẹt góc.
        for(int i=0;i<steps;i++){
            if(!terrain.blocked(x+dx,y,rx,ry,gameTime))x+=dx;
            if(!terrain.blocked(x,y+dy,rx,ry,gameTime))y+=dy;
        }
        player.setPosition(x,y);
    }

    /** Hồi sinh vào lối trống trước camera, không rơi từ phía ngoài trần hang. */
    private void respawnInTunnel() {
        float x=camera().position.x+100f, rx=player.width()*.30f, ry=player.getSize()*.33f;
        float y=terrain.safeY(x,WORLD_HEIGHT_7*.5f,rx,ry+52f,gameTime);
        player.eatenByPredator(x,y,0f,false);
        if(player.isRespawning())player.setPosition(x,y+15f);
        krakenDanger=0f;
    }

    private void updateComboWindow() {
        while (!lastFishTimes.isEmpty() && gameTime - lastFishTimes.peekFirst() > COMBO_WINDOW) {
            lastFishTimes.removeFirst();
        }
    }

    private void awardPoints(int basePoints, float popupX, float popupY) {
        if(state!=State.PLAYING)return;
        lastFishTimes.addLast(gameTime);
        updateComboWindow();
        boolean combo = lastFishTimes.size() >= COMBO_REQUIRED_FISH;
        if(combo)comboRewards++;
        int earned = basePoints * (combo ? 2 : 1);
        if(earned>0)preyEaten++;
        int oldProgress = scoring.add(earned);
        hud.addScoreFlight(earned,"+" + earned + (combo ? " x2" : ""), popupX, popupY);
        player.attack();
        if (combo) game.playComboSound(); else game.playEatSound();
        for (int i = 0; i < SCORE_MILESTONES.length - 1; i++) {
            if (oldProgress < SCORE_MILESTONES[i] && scoring.getProgress() >= SCORE_MILESTONES[i]) {
                player.grow();
                float rx=player.width()*.30f,ry=player.getSize()*.33f;
                if(terrain.blocked(player.getX(),player.getY(),rx,ry,gameTime))
                    player.setPosition(player.getX(),terrain.safeY(player.getX(),player.getY(),rx,ry,gameTime));
            }
        }
        if (scoring.won()) setState(State.WON);
    }

    /** Vòng lặp cập nhật chính của mini game Map 7. */
    private void updatePlaying(float dt) {
        gameTime += dt;
        timeLeft = Math.max(0f, timeLeft - dt);
        if(timeLeft<=0){setState(State.LOST);return;}
        hunterDamageCooldown = Math.max(0f, hunterDamageCooldown - dt);
        updateComboWindow();
        updateVirtualAim();

        updateSuction(dt);
        movePlayer(dt);

        scrollSpeed = MathUtils.lerp(SCROLL_BASE_SPEED, SCROLL_MAX_SPEED, 1f - timeLeft / TIMER_START);
        scrollX = Math.min(WORLD_WIDTH_7 - worldViewport.getWorldWidth(), scrollX + scrollSpeed * dt);
        ensureSegments();

        if (player.isMoving() && !player.isStunned()) {
            float tx = player.getX() + (player.isFacingRight() ? -1f : 1f) * player.width() * 0.42f;
            float ty = player.getY() - player.getSize() * 0.1f;
            tailBubbles.emit(tx, ty, player.getSize(), player.isFacingRight(), dt,
                    player.isDashing() ? 18f : 4.6f);
        }
        tailBubbles.update(dt);

        moveCamera(dt);
        fishManager.update(dt, player, camera().position.x, camera().position.y,
                worldViewport.getWorldWidth(), worldViewport.getWorldHeight(), tailBubbles);
        // Không để cá thường nằm trong đá sau khi sinh ở ngoài camera.
        for(EnemyFish f:fishManager.getFishes()){
            if(f.isDying())continue;
            float rx=f.width()*.24f,ry=f.getSize()*.27f;
            if(terrain.blocked(f.getX(),f.getY(),rx,ry,gameTime))
                f.placeAt(f.getX(),terrain.safeY(f.getX(),f.getY(),rx,ry,gameTime),f.isFacingRight());
        }
        if (fishManager.consumePredatorBites() > 0) game.playEatSound();

        updateRareSeahorse(dt);
        updateHunterWaves(dt);
        resolvePlayerVsNormalFish();
        if(state==State.PLAYING)resolveRareTouch();
        if(state==State.PLAYING)resolveHunterHits();
        if(state==State.PLAYING)updateKrakenDanger(dt);
        hud.update(dt);

        if (state == State.PLAYING && (timeLeft <= 0f || krakenDanger >= KRAKEN_LOSE_TIME)) setState(State.LOST);
    }

    private void updateSuction(float dt) {
        suctionCooldown = Math.max(0f, suctionCooldown - dt);
        boolean hold = Gdx.input.isButtonPressed(Input.Buttons.RIGHT);
        if (!hold) {
            if (suctionActive) suctionCooldown = SUCTION_COOLDOWN;
            suctionHeld = 0f;
            suctionActive = false; suctionLocked=false;
            return;
        }
        if (player.isRespawning() || player.isStunned() || suctionCooldown > 0f || suctionLocked) {
            if(suctionActive){suctionActive=false;suctionHeld=0;suctionCooldown=SUCTION_COOLDOWN;}
            suctionLocked=true; return;
        }
        if (!suctionActive) game.playReefSuctionSound();
        suctionActive = true;
        suctionHeld += dt;
        if (suctionHeld >= SUCTION_LIMIT) {
            suctionActive = false;
            suctionCooldown = SUCTION_COOLDOWN;
            suctionHeld = 0f;
            suctionLocked=true;
            player.exhaustSuction();
            game.playReefStunSound();
            return;
        }

        float mx = player.getX() + (player.isFacingRight() ? 1f : -1f) * player.width() * 0.35f;
        float my = player.getY();
        for (EnemyFish f : fishManager.getFishes()) {
            if (f.isDying()) continue;
            if (f.getSize() <= player.getSize() * 1.15f + 26f) {
                float dx = mx - f.getX();
                float dy = my - f.getY();
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < SUCTION_RADIUS && d > 0.01f) {
                    f.pullToward(mx, my, (250f + 120f * (1f - d / SUCTION_RADIUS)) * dt);
                }
            }
        }
        if (rare != null) {
            float dx = mx - rare.x, dy = my - rare.y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < SUCTION_RADIUS && d > 0.01f) {
                float step = Math.min(d, 380f * dt);
                rare.x += dx / d * step;
                rare.y += dy / d * step;
            }
        }
    }

    private void moveCamera(float dt) {
        OrthographicCamera cam = camera();
        float halfW = worldViewport.getWorldWidth() / 2f;
        float halfH = worldViewport.getWorldHeight() / 2f;
        float targetX = scrollX + halfW;
        float targetY = WORLD_HEIGHT_7 / 2f;
        float factor = 1f - (float) Math.exp(-CAMERA_FOLLOW_SPEED * dt);
        cam.position.x = MathUtils.lerp(cam.position.x, targetX, factor);
        cam.position.y = MathUtils.lerp(cam.position.y, targetY, factor);
        cam.position.x = MathUtils.clamp(cam.position.x, halfW, WORLD_WIDTH_7 - halfW);
        cam.position.y = WORLD_HEIGHT_7 / 2f;
        cam.update();
    }

    /** Kraken bám theo sau người chơi, tăng tầm với khi Firefish tụt lại. */
    private void updateKrakenDanger(float dt) {
        float left=camera().position.x-worldViewport.getWorldWidth()/2f;
        float safeX=left+SAFE_LEFT_MARGIN;
        float boost=MathUtils.clamp((safeX-player.getX())/130f,0f,1f);
        if(!player.isRespawning()&&boost>0)krakenDanger=Math.min(KRAKEN_LOSE_TIME,krakenDanger+dt*(.55f+boost*1.55f));
        else krakenDanger=Math.max(0,krakenDanger-dt*.7f);
        float danger=krakenDanger/KRAKEN_LOSE_TIME;
        // Vị trí đuổi cập nhật theo thời gian, tách khỏi tốc độ đổi frame.
        float goalX=left-360f+danger*110f-MathUtils.clamp((player.getX()-safeX)*.08f,0,65);
        float goalY=MathUtils.lerp(WORLD_HEIGHT_7*.5f,player.getY(),.16f);
        float ease=1f-(float)Math.exp(-dt*3.2f);
        krakenX=MathUtils.lerp(krakenX,goalX,ease);
        krakenY=MathUtils.lerp(krakenY,goalY,ease);
    }

    private void updateRareSeahorse(float dt) {
        nextRareTimer -= dt;
        if (rare == null && rareCount < rareLimit && nextRareTimer <= 0f) {
            rareCount++;
            rare = new RareSeahorse();
            rare.x = scrollX + worldViewport.getWorldWidth() + MathUtils.random(220f, 430f);
            rare.y = terrain.safeY(rare.x, WORLD_HEIGHT_7*.5f+MathUtils.random(-65f,65f), 24f,34f,gameTime);
            nextRareTimer = MathUtils.random(45f, 65f);
            game.playRareAppearSound();
        }
        if (rare != null) {
            rare.time += dt;
            rare.x += rare.dir * 980f * dt;
            float target=terrain.safeY(rare.x,rare.y,24f,34f,gameTime);
            rare.y=MathUtils.lerp(rare.y,target,Math.min(1f,dt*5f));
            float bob=rare.y+MathUtils.sin(rare.time*3.8f)*14f*dt;
            if(!terrain.blocked(rare.x,bob,24f,34f,gameTime))rare.y=bob;
            if (rare.x < scrollX - 160f) rare = null;
        }
    }

    private void resolveRareTouch() {
        if (rare == null || player.isRespawning()) return;
        float reachX = (player.width() + rare.size) * 0.30f;
        float reachY = (player.getSize() + rare.size) * 0.30f;
        if (Math.abs(player.getX() - rare.x) < reachX && Math.abs(player.getY() - rare.y) < reachY) {
            io.TranHoaiNam.journal.JournalManager.eaten("golden_seahorse");
            awardPoints((int) RARE_POINTS, rare.x, rare.y + 60f);
            timeLeft = Math.min(TIMER_START, timeLeft + RARE_EXTRA_TIME);
            hud.addPopup("+10s GOLDEN SEAHORSE!", rare.x, rare.y + 98f);
            game.playRareCatchSound();
            rare = null;
        }
    }

    private void updateHunterWaves(float dt) {
        nextWaveTimer -= dt;
        if (queuedHunters > 0) {
            burstDelay -= dt;
            if (burstDelay <= 0f) {
                spawnHunter();
                queuedHunters--;
                burstDelay = MathUtils.random(0.20f, 0.44f);
            }
        } else if (nextWaveTimer <= 0f) {
            float urgency = 1f - timeLeft / TIMER_START;
            int count = urgency < .33f ? MathUtils.random(2, 3)
                    : urgency < .66f ? MathUtils.random(2, 4) : MathUtils.random(3, 4);
            queuedHunters = count;
            burstDelay = 0.05f;
            nextWaveTimer = MathUtils.lerp(4.7f, 1.5f, urgency) + MathUtils.random(-0.30f, 0.30f);
        }

        Iterator<HunterFish> it = hunters.iterator();
        while (it.hasNext()) {
            HunterFish h = it.next();
            h.time += dt;
            if(h.time<0)continue; // Cảnh báo trước khi cá lao.
            h.x += h.vx * dt;
            h.y += h.vy * dt;
            if (h.x < scrollX - 430f || h.x > scrollX + worldViewport.getWorldWidth() + 430f
                    || h.y < camera().position.y - worldViewport.getWorldHeight() / 2f - 320f
                    || h.y > camera().position.y + worldViewport.getWorldHeight() / 2f + 320f) {
                it.remove();
            }
        }
    }

    private void spawnHunter() {
        HunterFish h = new HunterFish();
        float camX = camera().position.x;
        float camY = camera().position.y;
        boolean fromTop = MathUtils.randomBoolean();
        float startX = camX + MathUtils.random(-worldViewport.getWorldWidth()*.38f, worldViewport.getWorldWidth()*.48f);
        float endX = startX + MathUtils.random(-680f, 680f);
        float startY = fromTop ? camY + worldViewport.getWorldHeight() / 2f + 250f
                : camY - worldViewport.getWorldHeight() / 2f - 250f;
        float endY = fromTop ? camY - worldViewport.getWorldHeight() / 2f - 220f
                : camY + worldViewport.getWorldHeight() / 2f + 220f;
        float dx = endX - startX;
        float dy = endY - startY;
        float len = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
        float speed = MathUtils.random(560f, 800f);
        h.x = startX;
        h.y = startY;
        h.vx = dx / len * speed;
        h.vy = dy / len * speed;
        h.angleDeg = MathUtils.atan2(h.vy, h.vx) * MathUtils.radiansToDegrees;
        h.size = MathUtils.random(116f, 155f);
        h.time=-.60f;
        h.facingRight = h.vx >= 0f;
        hunters.add(h);
        game.playReefWarningSound();
    }



    private void resolvePlayerVsNormalFish() {
        if (player.isRespawning()) return;
        for (EnemyFish fish : fishManager.getFishes()) {
            if (fish.isDying()) continue;
            if (fish.getSize() < player.getSize() * CAN_EAT_RATIO) {
                float reachX = (player.width() + fish.width()) * 0.29f;
                float reachY = (player.getSize() + fish.getSize()) * 0.31f;
                if (!player.isStunned()
                        && Math.abs(player.getX() - fish.getX()) < reachX
                        && Math.abs(player.getY() - fish.getY()) < reachY) {
                    io.TranHoaiNam.journal.JournalManager.eaten(fish.journalId());
                    fish.die();
                    awardPoints(fish.getPoints(), fish.getX(), fish.getY() + fish.getSize() * 0.5f + 12f);
                    if (state != State.PLAYING) break;
                }
            } else if (fish.getSize() > player.getSize() * 1.04f && player.canBeHurt()
                    && fish.headTouches(player.getX(), player.getY(), player.width(), player.getSize())) {
                float eatenX = player.getX(), eatenY = player.getY();
                fish.bitePlayer();
                lastFishTimes.clear();
                respawnInTunnel();
                scoring.resetCurrentStage();
                hud.addPopup("EATEN! -1 LIFE", eatenX, eatenY + player.getSize() * 0.7f);
                if (player.getLives() <= 0) setState(State.LOST);
                break;
            }
        }
    }

    /** Hitbox xoay theo cùng trục với cá nhồng; chỉ xét phần thân chính. */
    private void resolveHunterHits() {
        if(player.isRespawning()||hunterDamageCooldown>0||!player.canBeHurt())return;
        for(HunterFish h:hunters){
            if(h.time<0)continue;
            float angle=h.angleDeg*MathUtils.degreesToRadians;
            float c=MathUtils.cos(angle),sin=MathUtils.sin(angle);
            float dx=player.getX()-h.x,dy=player.getY()-h.y;
            float u=dx*c+dy*sin,v=-dx*sin+dy*c;
            float a=h.size*hunterSprite.aspectRatio*.38f+player.width()*.24f;
            float b=h.size*.24f+player.getSize()*.27f;
            if(u*u/(a*a)+v*v/(b*b)<=1f){
                float px=player.getX(),py=player.getY();lastFishTimes.clear();respawnInTunnel();
                scoring.resetCurrentStage();hud.addPopup("RUSH ATTACK! -1 LIFE",px,py+68f);
                hunterDamageCooldown=1f;if(player.getLives()<=0)setState(State.LOST);break;
            }
        }
    }

    @Override public void show() {
        // Khi quay lại từ truyện, vẫn ở trạng thái WON, cần hiện chuột.
        boolean playing = state == State.PLAYING;
        game.setCursorHidden(playing);
        cursorShown = !playing;
        if (playing) resetVirtualMouse();
    }

    @Override
    public void render(float delta) {
        boolean frozen=game.isTransitioning();
        io.TranHoaiNam.journal.JournalManager.begin(game.activeProfile(),this,7,state==State.PLAYING&&!frozen,camera().position.x,camera().position.y,worldViewport.getWorldWidth(),worldViewport.getWorldHeight());
        float dt = Math.min(delta, 0.05f);
        if(!frozen){
        if (state == State.PLAYING && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) setState(State.PAUSED);
        else if (state == State.PAUSED && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) setState(State.PLAYING);

        if (state == State.PLAYING) updatePlaying(dt);
        else if (state == State.PAUSED) {
            PauseMenu.Action action = pauseMenu.input(game, dt);
            if (action == PauseMenu.Action.RESUME) setState(State.PLAYING);
            else if (action == PauseMenu.Action.RESTART) { reset(); return; }
            else if (action == PauseMenu.Action.MAP) { game.openLevelSelect(); return; }
        }
        else {
            if (state == State.LOST) player.updateDeath(dt);
            hud.update(dt);
            if(resultPanel!=null){
                RunResultPanel.Action action=resultPanel.input(dt);
                if(action!=RunResultPanel.Action.NONE)game.playMenuBubbleSound();
                if(action==RunResultPanel.Action.REPLAY){reset();return;}
                if(action==RunResultPanel.Action.MAP){game.openLevelSelect();return;}
                if(action==RunResultPanel.Action.CONTINUE){resultPanel.continueGame();return;}
            }
        }

        }
        int seconds=(int)Math.ceil(timeLeft);
        if(seconds!=cachedClockSecond){
            cachedClockSecond=seconds;
            cachedClock=String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);
        }
        hud.setTimerText(cachedClock,timeLeft<=30f);

        if(state==State.PLAYING || ((state==State.WON||state==State.LOST)&&resultPanel==null))
            game.trackGameplay(this,7,gameTime,scoring.getTotal(),preyEaten,comboRewards);
        game.gameplayMusic(state==State.PAUSED,state==State.WON,state==State.LOST,player.getLives(),timeLeft,lastFishTimes.size(),krakenDanger>=KRAKEN_LOSE_TIME*.45f);
        if((state==State.WON||state==State.LOST)&&resultPanel==null){
            resultPanel=new RunResultPanel(game,7,state==State.WON,scoring.getTotal(),scoring.getProgress(),gameTime,player.getLives(),preyEaten,comboRewards,timeLeft<=0?"TIME IS UP":krakenDanger>=KRAKEN_LOSE_TIME?"CAUGHT BY KRAKEN":"NO LIVES LEFT");
            // Chỉ mở Story một lần, ngay sau khi tạo và lưu kết quả.
            if (state==State.WON) { game.openVictoryComic(3); return; }
        }
        Gdx.gl.glClearColor(0.01f, 0.03f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        io.TranHoaiNam.journal.JournalManager.view(camera().position.x,camera().position.y,worldViewport.getWorldWidth(),worldViewport.getWorldHeight());
        worldViewport.apply();
        batch.setProjectionMatrix(camera().combined);
        batch.begin();
        drawBackdrop(batch);
        drawKrakenSprite(batch);
        batch.end();

        batch.setProjectionMatrix(camera().combined);
        batch.begin();
        tailBubbles.draw(batch);
        fishManager.draw(batch);
        drawRare(batch);
        drawJelly(batch);
        drawHunters(batch);
        assets.drawPlayerAura(batch, player.getX(), player.getY(), player.width(), player.getSize());
        player.draw(batch, assets, state == State.LOST);
        drawSuction(batch);
        terrain.draw(batch,camera().position.x-worldViewport.getWorldWidth()/2f,camera().position.x+worldViewport.getWorldWidth()/2f,gameTime);
        // Hạ ánh sáng nhẹ toàn cảnh, không làm tối HUD.
        batch.setColor(0.015f,0.025f,0.065f,0.12f);
        batch.draw(pixel,camera().position.x-worldViewport.getWorldWidth()/2f,0,worldViewport.getWorldWidth(),WORLD_HEIGHT_7);
        batch.setColor(Color.WHITE);
        hud.drawPopups(batch, font);
        batch.end();

        hudViewport.apply();
        batch.setProjectionMatrix(hudViewport.getCamera().combined);
        batch.begin();
        if(state==State.WON || state==State.LOST) hud.finishScoreFlights();
        hud.draw(batch, font, scoring.getTotal(), scoring.getProgress(), player.getLives(), 0f,
                lastFishTimes.size(), skillLabel());
        hud.drawScoreFlights(batch, font, worldViewport, hudViewport);
        batch.end();
        if (state == State.PAUSED && pauseMenu != null) pauseMenu.draw(batch, game);
        if ((state==State.WON||state==State.LOST)&&resultPanel!=null)resultPanel.draw(batch);
    }

    private String skillLabel() {
        int mode=suctionActive?1:suctionCooldown>0f?2:0;
        float seconds=mode==1?Math.max(0f,SUCTION_LIMIT-suctionHeld):mode==2?suctionCooldown:0f;
        int tenth=Math.max(0,Math.round(seconds*10f));
        if(mode!=cachedSkillMode||tenth!=cachedSkillTenth){
            cachedSkillMode=mode;cachedSkillTenth=tenth;
            cachedSkill=mode==0?"HOLD RMB: SUCTION":(mode==1?"SUCTION ":"COOLDOWN ")+tenth/10+"."+tenth%10+"s";
        }
        return cachedSkill;
    }

    /** Nền ở xa cuộn chậm hơn đá tiền cảnh, nối bằng cách lật tile xen kẽ. */
    private void drawBackdrop(SpriteBatch b) {
        float tileW=1280f,left=camera().position.x-worldViewport.getWorldWidth()/2f;
        float offset=left*.62f;
        int start=(int)Math.floor((left-offset)/tileW)-1;
        b.setColor(.79f,.83f,.91f,1f);
        int end=(int)Math.ceil((left+worldViewport.getWorldWidth()-offset)/tileW)+1;
        for(int i=start;i<=end;i++){
            float x=i*tileW+offset;
            b.draw(background,x,0,tileW/2,WORLD_HEIGHT_7/2,tileW,WORLD_HEIGHT_7,(i&1)==0?1:-1,1,0);
        }
        b.setColor(Color.WHITE);
    }







    /** Hoạt ảnh 25 frame đã duyệt, mắt đỏ và bọt nước; phát ở tốc độ 1,5x. */
    private void drawKrakenSprite(SpriteBatch b) {
        float intensity=MathUtils.clamp(krakenDanger/KRAKEN_LOSE_TIME,0,1);
        TextureRegion f=krakenAnim.getKeyFrame(gameTime,true);
        // Giữ tỷ lệ ảnh, phóng lớn thân và xúc tu; vùng tối tan dần, không có vạch đen.
        float left=camera().position.x-worldViewport.getWorldWidth()/2f;
        float w=1120f+intensity*100f,h=w*f.getRegionHeight()/f.getRegionWidth();
        float y=krakenY-h/2+MathUtils.sin(gameTime*1.8f)*8f;
        b.setColor(Color.WHITE);
        b.draw(shadowFade,left,0,420f+intensity*90f,WORLD_HEIGHT_7);
        io.TranHoaiNam.journal.JournalManager.observe("kraken",Math.max(left-470f,krakenX)+w/2,y+h/2,w,h);
        b.draw(f,Math.max(left-470f,krakenX),y,w,h);
        b.setColor(Color.WHITE);
    }

    /** Sứa phát sáng trang trí, di chuyển nhẹ trong nước, không thêm cơ chế choáng mới. */
    private void drawJelly(SpriteBatch b){
        float left=camera().position.x-worldViewport.getWorldWidth()/2f;
        int first=(int)Math.floor(left/460f)-1;
        for(int i=first;i<first+5;i++){
            float x=i*460f+150f+MathUtils.sin(gameTime*.5f+i)*22f;
            float y=360f+MathUtils.sin(i*2.4f+gameTime*.55f)*100f;
            if(terrain.blocked(x,y,28,30,gameTime))continue;
            io.TranHoaiNam.journal.JournalManager.observe("glow_jelly",x,y,70,70);
            b.setColor(.53f,.68f,1f,.35f);b.draw(seahorseGlow,x-56,y-56,112,112);
            b.setColor(.82f,.88f,1f,.8f);b.draw(jellyAnim.getKeyFrame(gameTime+i*.17f+20f,true),x-35,y-35,70,70);
        }
        b.setColor(Color.WHITE);
    }

    /** Khôi phục đúng hiệu ứng xoáy và thanh thời gian hút từ Map 6. */
    private void suctionLine(SpriteBatch b,float x,float y,float x2,float y2,float w){
        float dx=x2-x,dy=y2-y;
        b.draw(pixel,x,y-w*.5f,0,w*.5f,(float)Math.sqrt(dx*dx+dy*dy),w,1,1,
                MathUtils.atan2(dy,dx)*MathUtils.radiansToDegrees);
    }
    private void drawSuction(SpriteBatch b){
        if(suctionActive){
            float x=player.getX()+(player.isFacingRight()?1:-1)*player.width()*.35f,y=player.getY();
            float r=SUCTION_RADIUS;
            for(int i=0;i<5;i++){
                float a=gameTime*2+i*MathUtils.PI2/5;
                float ox=x+MathUtils.cos(a)*r,oy=y+MathUtils.sin(a)*r;
                for(int j=1;j<=18;j++){
                    float rr=r*(1-j/21f),aa=a+j*.20f;
                    float nx=x+MathUtils.cos(aa)*rr,ny=y+MathUtils.sin(aa)*rr;
                    b.setColor(.35f,.85f,1f,.7f*(1-j/22f));
                    suctionLine(b,ox,oy,nx,ny,2.6f);ox=nx;oy=ny;
                }
            }
        }
        if(suctionActive||suctionCooldown>0){
            float x=player.getX()-40,y=player.getY()-player.getSize()*.6f-15;
            b.setColor(.03f,.12f,.25f,.9f);b.draw(pixel,x,y,80,8);
            float progress=suctionActive?1-suctionHeld/SUCTION_LIMIT:1-suctionCooldown/SUCTION_COOLDOWN;
            b.setColor(.45f,.85f,1,1);b.draw(pixel,x+2,y+2,76*MathUtils.clamp(progress,0,1),4);
        }
        b.setColor(Color.WHITE);
    }

    private void drawRare(SpriteBatch b) {
        if (rare == null) return;
        io.TranHoaiNam.journal.JournalManager.observe("golden_seahorse",rare.x,rare.y,rare.size,rare.size);
        float pulse = 0.85f + 0.15f * MathUtils.sin(rare.time * 5.5f);
        TextureRegion frame = seahorseAnim.getKeyFrame(rare.time, true);
        b.setColor(1f, 0.95f, 0.55f, 0.60f);
        b.draw(seahorseGlow, rare.x - 66f, rare.y - 66f, 132f, 132f);
        b.setColor(1f, 1f, 1f, pulse);
        b.draw(frame, rare.x - rare.size / 2f, rare.y - rare.size / 2f,
                rare.size / 2f, rare.size / 2f, rare.size, rare.size, rare.dir, 1f, 0f);
        b.setColor(Color.WHITE);
    }

    /** Sprite gốc quay phải: chỉ xoay atan2(vy,vx), tuyệt đối không lật X lần nữa. */
    private void drawHunters(SpriteBatch b) {
        for(HunterFish h:hunters){
            if(h.time<0){
                float t=(h.vy<0?WORLD_HEIGHT_7-135:135)-h.y;
                float x=h.x+h.vx*t/h.vy;
                font.setColor(1f,.75f,.25f,.75f);font.draw(b,"!",x,h.vy<0?WORLD_HEIGHT_7-125:155);font.setColor(Color.WHITE);continue;
            }
            io.TranHoaiNam.journal.JournalManager.observe("reef_barracuda",h.x,h.y,h.size*hunterSprite.aspectRatio,h.size);
            TextureRegion f=hunterSprite.walk.getKeyFrame(h.time,true);
            float w=h.size*hunterSprite.aspectRatio,hh=h.size;
            b.setColor(.03f,.06f,.09f,.25f);
            b.draw(f,h.x-w/2+5,h.y-hh/2-5,w/2,hh/2,w,hh,1,1,h.angleDeg);
            b.setColor(Color.WHITE);
            b.draw(f,h.x-w/2,h.y-hh/2,w/2,hh/2,w,hh,1,1,h.angleDeg);
        }
    }

    @Override
    public void resize(int width, int height) {
        int reserved = Math.max(1, Math.round(height * HUD_HEIGHT / UI_HEIGHT));
        // Giữ nguyên chiều cao hang 720, mở rộng chiều ngang theo tỷ lệ màn hình.
        // StretchViewport nhận đúng tỷ lệ vật lý nên không bóp méo sprite hoặc tạo letterbox.
        int playHeight=Math.max(1,height-reserved);
        worldViewport.setWorldSize(WORLD_HEIGHT_7*Math.max(1,width)/playHeight,WORLD_HEIGHT_7);
        worldViewport.update(Math.max(1,width),playHeight,false);
        camera().position.set(scrollX+worldViewport.getWorldWidth()/2f,WORLD_HEIGHT_7/2f,0);
        camera().update();
        hudViewport.update(width, height, true);
        hud.setLayout(hudViewport.getWorldWidth(), hudViewport.getWorldHeight());
        float left = worldViewport.getScreenX() + 1f;
        float right = worldViewport.getScreenX() + worldViewport.getScreenWidth() - 2f;
        float top = height - worldViewport.getScreenY() - worldViewport.getScreenHeight() + 1f;
        float bottom = height - worldViewport.getScreenY() - 2f;
        virtualMouseX = MathUtils.clamp(virtualMouseX, left, right);
        virtualMouseY = MathUtils.clamp(virtualMouseY, top, bottom);
    }

    @Override
    public void hide() { io.TranHoaiNam.journal.JournalManager.end();
        game.setCursorHidden(false);
        cursorShown = true;
    }

    @Override
    public void dispose() {
        if (pauseMenu != null) pauseMenu.dispose();
        if (resultPanel != null) resultPanel.dispose();
        game.setCursorHidden(false);
        batch.dispose();
        font.dispose();
        tailBubbles.dispose();
        assets.dispose();
    }
}

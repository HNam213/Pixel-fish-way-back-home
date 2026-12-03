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
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.config.WaterSurface;
import io.TranHoaiNam.config.ScoreProgress;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.entities.EnemyFish;
import io.TranHoaiNam.entities.Player;
import io.TranHoaiNam.managers.BubbleManager;
import io.TranHoaiNam.managers.FishManager;
import io.TranHoaiNam.managers.TailBubbleManager;
import io.TranHoaiNam.managers.NightEnvironment;
import io.TranHoaiNam.managers.ReefEnvironment;
import io.TranHoaiNam.levels.map6.TwilightEnvironment;
import io.TranHoaiNam.levels.LevelDefinition;
import io.TranHoaiNam.managers.SurfaceAmbientManager;
import io.TranHoaiNam.managers.WaterSplashManager;
import io.TranHoaiNam.ui.GameHud;

import java.util.ArrayDeque;
import java.util.Deque;

import static io.TranHoaiNam.config.GameConfig.*;

/**
 * Camera theo Player va dung tai ria map.
 * View gameplay 1280x720 nam BEN DUOI HUD 90px, khong che player khi sat mep tren.
 * ESC = pause, click trai = luot theo huong chuot, hoi 4 giay.
 * Man 2 co mat nuoc + bong bong + sinh vat bay tren mat nuoc + co che nhay.
 */
public class GameScreen extends ScreenAdapter {

    private enum State { PLAYING, PAUSED, WON, LOST }

    private final Main game;
    private final int level;
    private final float worldWidth, worldHeight;
    private final ReefEnvironment reef;
    private final TwilightEnvironment twilight;
    private final LevelDefinition levelConfig;
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final ExtendViewport worldViewport = new ExtendViewport(VIEW_WIDTH, VIEW_HEIGHT);
    private final ExtendViewport hudViewport = new ExtendViewport(VIEW_WIDTH, UI_HEIGHT);
    private final GameAssets assets;
    private final Texture background;
    private final Player player;
    private final FishManager fishManager;
    private final BubbleManager bubbleManager;
    private final SurfaceAmbientManager surfaceAmbientManager;
    private final WaterSplashManager waterSplashManager;
    private final GameHud hud;
    private final NightEnvironment nightEnvironment;
    private final io.TranHoaiNam.managers.GoldenFishPass goldenPass;
    private final TailBubbleManager tailBubbles = new TailBubbleManager();
    private final Vector2 click = new Vector2();
    private final Deque<Float> lastFishTimes = new ArrayDeque<>();
    private float virtualMouseX;
    private float virtualMouseY;

    private State state;
    private final ScoreProgress scoring = new ScoreProgress();
    private float gameTime;
    private boolean cursorShown = true;
    private boolean middleHeld;
    private PauseMenu pauseMenu;
    private RunResultPanel resultPanel;
    private int comboRewards, preyEaten;

    public GameScreen(Main game, LevelDefinition config) { this(game,config,new GameAssets()); }

    public GameScreen(Main game, LevelDefinition config, GameAssets assets) {
        this.game = game;
        this.assets=assets;
        this.levelConfig = config;
        this.level = config.number();
        worldWidth=config.worldWidth(); worldHeight=config.worldHeight();
        background = assets.texture(config.backgroundPaths());
        Texture winImage = assets.texture("images/ui/Win.png");
        player = new Player(loadPlayerSprites(), worldWidth, worldHeight, level>=5);
        fishManager = new FishManager(assets, config);
        bubbleManager = config.bubbles() ? (level>=5 ? new BubbleManager(assets,false,worldWidth,worldHeight,true) : new BubbleManager(assets)) : null;
        surfaceAmbientManager = config.flyingCreatures() ? new SurfaceAmbientManager(assets) : null;
        waterSplashManager = config.splashes() ? new WaterSplashManager(assets.solid()) : null;
        hud = new GameHud(assets.solid(), winImage);
        hud.setLevel(level, assets.gridAnimation(level>=5 ? "images/player_firefish/Swim/Swim_sheet.png" : "images/player/Swim/Swim_sheet.png",24,1,.044f).getKeyFrame(0f));
        nightEnvironment = level == 4 ? new NightEnvironment(assets, game) : null;
        goldenPass=level<=2?new io.TranHoaiNam.managers.GoldenFishPass(assets,game,config.waterSurface()):null;
        reef = level==5 ? new ReefEnvironment(assets,game,worldWidth,worldHeight) : null;
        twilight = level==6 ? new TwilightEnvironment(assets,game,worldWidth,worldHeight) : null;
        font.getData().setScale(1.5f);

        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        reset();
    }

    private GameAssets.SpriteSet loadPlayerSprites() {
        if (level>=5) return assets.loadPlayerSheets("images/player_firefish/",24,1);
        String[] roots = {"images/player/", "player/"};
        String[] sheets = {
                "Idle/Idle_sheet.png", "Swim/Swim_sheet.png",
                "Bite/Bite_sheet.png", "Thrash/Thrash_sheet.png"
        };
        for (String root : roots) {
            if (!Gdx.files.internal(root + sheets[0]).exists()) continue;
            for (String sheet : sheets) {
                if (!Gdx.files.internal(root + sheet).exists()) {
                    throw new IllegalArgumentException("Thieu sprite Player: " + root + sheet);
                }
            }
            return assets.loadPlayerSheets(root, PLAYER_SHEET_COLUMNS, PLAYER_SHEET_ROWS);
        }
        throw new IllegalArgumentException("Khong tim thay images/player/Idle/Idle_sheet.png");
    }

    private OrthographicCamera camera() {
        return (OrthographicCamera) worldViewport.getCamera();
    }

    private boolean hasWaterSurface() {
        return levelConfig.waterSurface();
    }

    private float surfaceY() {
        return WaterSurface.yAt(player.getX());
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

    private void reset() {
        game.endGameplayRun(this);
        if(resultPanel!=null){resultPanel.dispose();resultPanel=null;}
        comboRewards=0;preyEaten=0;
        scoring.reset();
        gameTime = 0f;
        state = State.PLAYING;
        middleHeld = false;
        lastFishTimes.clear();
        hud.reset();
        player.reset();
        // Map 2 spawn duoi mat nuoc 220 unit, khong dat Player giua bau troi.
        if (hasWaterSurface()) {
            player.setPosition(worldWidth / 2f,
                    Math.max(player.getSize(), WaterSurface.yAt(worldWidth / 2f) - 220f));
        }
        OrthographicCamera cam = camera();
        cam.position.set(player.getX(), player.getY(), 0f);
        cam.update();
        fishManager.reset(player, cam.position.x, cam.position.y,
                worldViewport.getWorldWidth(), worldViewport.getWorldHeight());
        tailBubbles.reset();
        if (bubbleManager != null) bubbleManager.reset();
        if (waterSplashManager != null) waterSplashManager.reset();
        if (surfaceAmbientManager != null) surfaceAmbientManager.reset(cam.position.x);
        if (nightEnvironment != null) nightEnvironment.reset();
        if(goldenPass!=null) goldenPass.reset();
        if (reef!=null) reef.reset();
        if (twilight!=null) twilight.reset();
        resetVirtualMouse();
        setCursorVisible(false);
    }

    private void setState(State next) {
        // Kết quả đã chốt: không cho một va chạm cùng frame ghi đè thắng/thua.
        if((state==State.WON||state==State.LOST)&&(next==State.WON||next==State.LOST))return;
        if (next == State.PAUSED && state != State.PAUSED) {
            if (pauseMenu == null) pauseMenu = new PauseMenu();
            pauseMenu.reset();
        }

        state = next;
        if (reef!=null && next!=State.PLAYING) reef.cancelSuction();
        if (twilight!=null && next!=State.PLAYING) twilight.cancelSuction();
        setCursorVisible(next != State.PLAYING);
    }

    private void updateComboWindow() {
        while (!lastFishTimes.isEmpty()
                && gameTime - lastFishTimes.peekFirst() > COMBO_WINDOW) {
            lastFishTimes.removeFirst();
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
        io.TranHoaiNam.journal.JournalManager.begin(game.activeProfile(),this,level,state==State.PLAYING&&!frozen,camera().position.x,camera().position.y,worldViewport.getWorldWidth(),worldViewport.getWorldHeight());
        float dt = Math.min(delta, 0.05f);

        if(!frozen){
        if (state == State.PLAYING && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            setState(State.PAUSED);
        } else if (state == State.PAUSED && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            setState(State.PLAYING);
        } else if (state == State.PAUSED) {
            PauseMenu.Action action = pauseMenu.input(game, dt);
            if (action == PauseMenu.Action.RESUME) setState(State.PLAYING);
            else if (action == PauseMenu.Action.RESTART) { reset(); return; }
            else if (action == PauseMenu.Action.MAP) { game.openLevelSelect(); return; }
        } else if (state == State.PLAYING) {
            gameTime += dt;
            updateComboWindow();
            updateVirtualAim();

            if (reef==null && twilight==null && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                player.tryDash(click.x, click.y);
            }
            handleJumpInput(dt);

            player.update(dt, click.x, click.y, hasWaterSurface(), surfaceY());
            if (waterSplashManager != null) {
                // Mot su kien splash duy nhat cho moi cu tiep nuoc.
                float landingSpeed = player.consumeLandingImpact();
                if (landingSpeed > 0f) {
                    waterSplashManager.spawn(player.getX(), surfaceY(),
                            landingSpeed, player.getSize());
                }
                waterSplashManager.update(dt);
            }
            moveCamera(dt);
            fishManager.update(dt, player, camera().position.x, camera().position.y,
                    worldViewport.getWorldWidth(), worldViewport.getWorldHeight(), tailBubbles);
            if (fishManager.consumePredatorBites() > 0) game.playEatSound();
            if (player.isMoving() && !player.isAirborne() && !player.isStunned()) {
                float tx = player.getX() + (player.isFacingRight() ? -1f : 1f) * player.width() * 0.42f;
                float ty = player.getY() - player.getSize() * 0.1f;
                if (!hasWaterSurface() || ty < WaterSurface.yAt(tx) - 6f) {
                    tailBubbles.emit(tx, ty, player.getSize(), player.isFacingRight(),
                            dt, player.isDashing() ? 19f : 4.8f);
                }
            }
            tailBubbles.update(dt);
            if (surfaceAmbientManager != null) {
                surfaceAmbientManager.update(dt, camera().position.x);
            }
            if (reef!=null) reef.updateCurrents(dt,player,fishManager.getFishes());
            if (twilight!=null) twilight.updateCurrents(dt,player,fishManager.getFishes());
            if (bubbleManager != null) {
                bubbleManager.update(dt, camera().position.x, camera().position.y,reef,twilight);
                if (bubbleManager.hitPlayer(player, camera().position.y)) {
                    if(reef!=null||twilight!=null)game.playReefStunSound();
                    hud.addPopup("STUNNED 1s!", player.getX(),
                            player.getY() + player.getSize() / 2f + 20f);
                }
            }
            if (reef!=null) {
                reef.update(dt,player,fishManager.getFishes(),camera().position.x,camera().position.y,
                        worldViewport.getWorldWidth(),worldViewport.getWorldHeight());
                if (reef.consumeExhaustion()) hud.addPopup("OVERLOAD! STUN 1s",player.getX(),player.getY()+80f);
                if (reef.hitsPlayer(player)) {
                    lastFishTimes.clear();
                    float px=player.getX(),py=player.getY();
                    player.eatenByPredator(camera().position.x,camera().position.y,worldViewport.getWorldHeight(),false);
                    scoring.resetCurrentStage();
                    hud.addPopup("MORAY! -1 LIFE",px,py+60f);
                    game.playReefHitSound();
                    if (player.getLives()<=0) setState(State.LOST);
                }
                if (state==State.PLAYING && reef.takeShrimp(player)) {
                    io.TranHoaiNam.journal.JournalManager.eaten("golden_shrimp");
                    awardPoints(45,player.getX(),player.getY()+70f);
                    hud.addPopup("GOLDEN SHRIMP!",player.getX(),player.getY()+105f);
                    game.playRareCatchSound();
                }
            }
            if (twilight!=null && state==State.PLAYING) {
                twilight.update(dt,player,fishManager.getFishes(),camera().position.x,camera().position.y,worldViewport.getWorldWidth(),worldViewport.getWorldHeight());
                if(twilight.consumeExhaustion())hud.addPopup("OVERLOAD! STUN 1s",player.getX(),player.getY()+80f);
                if(twilight.consumeJellyHit())hud.addPopup("JELLY! STUN 1s",player.getX(),player.getY()+80f);
                if(twilight.hitsPlayer(player)){
                    lastFishTimes.clear();float px=player.getX(),py=player.getY();
                    player.eatenByPredator(camera().position.x,camera().position.y,worldViewport.getWorldHeight(),false);
                    scoring.resetCurrentStage();hud.addPopup("AMBUSH! -1 LIFE",px,py+60f);game.playReefHitSound();
                    if(player.getLives()<=0)setState(State.LOST);
                }
                if(state==State.PLAYING&&twilight.takeRare(player)){
                    io.TranHoaiNam.journal.JournalManager.eaten("golden_seahorse");
                    awardPoints(65,player.getX(),player.getY()+70f);hud.addPopup("GOLDEN SEAHORSE!",player.getX(),player.getY()+105f);game.playRareCatchSound();
                }
            }
            if(goldenPass!=null && state==State.PLAYING){
                goldenPass.update(dt,camera().position.x,camera().position.y,worldViewport.getWorldWidth(),worldViewport.getWorldHeight(),worldHeight);
                if(goldenPass.eat(player)){io.TranHoaiNam.journal.JournalManager.eaten("golden_fish");awardPoints(65,goldenPass.x(),goldenPass.y()+50f);game.playRareCatchSound();}
            }
            if (state==State.PLAYING) checkCollisions();
            if (state == State.PLAYING) checkFlyingCollisions();
            if (nightEnvironment != null && state == State.PLAYING) {
                nightEnvironment.update(dt, player, fishManager.getFishes(), camera().position.x,
                        camera().position.y, worldViewport.getWorldWidth(), worldViewport.getWorldHeight());
                int rareReward = nightEnvironment.eatRareIfTouched(player);
                if (rareReward > 0) {
                    io.TranHoaiNam.journal.JournalManager.eaten("golden_fish");
                    float rareX = nightEnvironment.rareX(), rareY = nightEnvironment.rareY();
                    awardPoints(rareReward, rareX, rareY + 50f);
                    hud.addPopup("RARE GOLDEN REEF FISH!", rareX, rareY + 87f);
                    game.playRareCatchSound();
                }
            }
            hud.update(dt);
        } else {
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
        if(state==State.PLAYING || ((state==State.WON||state==State.LOST)&&resultPanel==null))
            game.trackGameplay(this,level,gameTime,scoring.getTotal(),preyEaten,comboRewards);
        game.gameplayMusic(state==State.PAUSED,state==State.WON,state==State.LOST,player.getLives(),-1f,lastFishTimes.size(),false);
        if((state==State.WON||state==State.LOST)&&resultPanel==null){
            resultPanel=new RunResultPanel(game,level,state==State.WON,scoring.getTotal(),scoring.getProgress(),gameTime,player.getLives(),preyEaten,comboRewards,"NO LIVES LEFT");
            // Chỉ mở Story một lần, ngay sau khi tạo và lưu kết quả.
            if (state==State.WON && level==4) { game.openVictoryComic(2); return; }
        }
        Gdx.gl.glClearColor(0.01f, 0.12f, 0.18f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        io.TranHoaiNam.journal.JournalManager.view(camera().position.x,camera().position.y,worldViewport.getWorldWidth(),worldViewport.getWorldHeight());
        worldViewport.apply();
        batch.setProjectionMatrix(camera().combined);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(background, 0f, 0f, worldWidth, worldHeight);
        if (reef!=null) reef.drawBehind(batch,camera().position.x,camera().position.y);
        if (twilight!=null) twilight.drawBehind(batch);
        if (surfaceAmbientManager != null) surfaceAmbientManager.draw(batch);
        tailBubbles.draw(batch);
        fishManager.draw(batch);
        if (bubbleManager != null) bubbleManager.draw(batch);
        if (reef!=null) reef.drawSuction(batch,player);
        if (twilight!=null) twilight.drawSuction(batch,player);
        player.draw(batch, assets, state == State.LOST);
        if (reef!=null) reef.drawWarnings(batch,font);
        if (waterSplashManager != null) waterSplashManager.draw(batch);
        if (nightEnvironment != null) {
            nightEnvironment.drawDarkness(batch, camera().position.x, camera().position.y,
                    worldViewport.getWorldWidth(), worldViewport.getWorldHeight(), player);
            nightEnvironment.drawGlowAndCreatures(batch);
        }
        // Thanh nap luc nhay nho ngay duoi con ca, khong can them asset.
        if (player.isChargingJump() && state == State.PLAYING) {
            float progress = MathUtils.clamp(player.getJumpCharge() / JUMP_MAX_CHARGE, 0f, 1f);
            Texture white = assets.solid();
            float barX = player.getX() - 35f;
            float barY = player.getY() - player.getSize() / 2f - 17f;
            batch.setColor(0.03f, 0.24f, 0.35f, 0.85f);
            batch.draw(white, barX, barY, 70f, 6f);
            batch.setColor(0.42f, 1f, 0.90f, 0.94f);
            batch.draw(white, barX + 1f, barY + 1f, 68f * progress, 4f);
            batch.setColor(Color.WHITE);
        }
        if(goldenPass!=null)goldenPass.draw(batch);
        hud.drawPopups(batch, font);
        if (player.isStunned() && state == State.PLAYING) {
            font.setColor(Color.CYAN);
            font.draw(batch, "STUN " + String.format(java.util.Locale.ROOT,
                            "%.1fs", player.getStunRemaining()),
                    player.getX() - 48f, player.getY() + player.getSize() / 2f + 39f);
            font.setColor(Color.WHITE);
        }
        batch.end();

        hudViewport.apply();
        batch.setProjectionMatrix(hudViewport.getCamera().combined);
        batch.begin();
        if(state==State.WON || state==State.LOST) hud.finishScoreFlights();
        hud.draw(batch, font, scoring.getTotal(), scoring.getProgress(), player.getLives(),
                player.getDashCooldown(), lastFishTimes.size(), twilight!=null ? twilight.hudLabel() : reef==null ? null : reef.hudLabel());
        hud.drawScoreFlights(batch, font, worldViewport, hudViewport);
        batch.end();
        if (state == State.PAUSED && pauseMenu != null) pauseMenu.draw(batch, game);
        if ((state==State.WON||state==State.LOST)&&resultPanel!=null)resultPanel.draw(batch);
    }

    private void handleJumpInput(float dt) {
        if (!hasWaterSurface()) return;
        boolean nowHeld = Gdx.input.isButtonPressed(Input.Buttons.MIDDLE);
        if (Gdx.input.isButtonJustPressed(Input.Buttons.MIDDLE)) {
            player.beginJumpCharge(surfaceY());
        }
        if (nowHeld && player.isChargingJump()) {
            player.chargeJump(dt);
        }
        if (middleHeld && !nowHeld && player.isChargingJump()) {
            player.releaseJump(click.x, click.y);
        }
        middleHeld = nowHeld;
    }

    private void moveCamera(float dt) {
        OrthographicCamera cam = camera();
        // Giu camera dung yen luc player roi tu tren xuong de nhin thay qua trinh hoi sinh.
        if (player.isRespawning()) return;
        float halfW = worldViewport.getWorldWidth() / 2f;
        float halfH = worldViewport.getWorldHeight() / 2f;
        float targetX = MathUtils.clamp(player.getX(), halfW, worldWidth - halfW);
        float targetY = MathUtils.clamp(player.getY(), halfH, worldHeight - halfH);
        // Map 2: mat nuoc that cua PNG o sat PHIA TREN vung quan sat.
        // Khong tao vach ngang nhan tao chia doi man choi. Khi nhay thi camera van theo ca.
        if (hasWaterSurface() && !player.isAirborne()) {
            float surfaceCameraCap = WaterSurface.yAt(player.getX()) - halfH + 80f;
            targetY = Math.min(targetY, MathUtils.clamp(surfaceCameraCap,
                    halfH, worldHeight - halfH));
        }
        float factor = 1f - (float) Math.exp(-CAMERA_FOLLOW_SPEED * dt);
        cam.position.x = MathUtils.lerp(cam.position.x, targetX, factor);
        cam.position.y = MathUtils.lerp(cam.position.y, targetY, factor);
        cam.position.x = MathUtils.clamp(cam.position.x, halfW, worldWidth - halfW);
        cam.position.y = MathUtils.clamp(cam.position.y, halfH, worldHeight - halfH);
        cam.update();
    }

    /** Ca duoi nuoc va sinh vat bay dung CHUNG he thong diem va combo. */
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
        if (combo) game.playComboSound();
        else game.playEatSound();
        for (int i = 0; i < SCORE_MILESTONES.length - 1; i++) {
            if (oldProgress < SCORE_MILESTONES[i]
                    && scoring.getProgress() >= SCORE_MILESTONES[i]) player.grow();
        }
        if (scoring.won()) setState(State.WON);
    }

    private void checkCollisions() {
        if (player.isAirborne() || player.isRespawning()) return;
        for (EnemyFish fish : fishManager.getFishes()) {
            if (fish.isDying()) continue;
            if (fish.getSize() < player.getSize() * CAN_EAT_RATIO) {
                // Player an ca nho tuong tu ban cu, khong an khi choang.
                if (!player.isStunned() && collides(fish)) {
                    io.TranHoaiNam.journal.JournalManager.eaten(fish.journalId());
                    fish.die();
                    awardPoints(fish.getPoints(), fish.getX(),
                            fish.getY() + fish.getSize() * 0.5f + 12f);
                    if (state != State.PLAYING) break;
                }
            } else if (fish.getSize() > player.getSize() * 1.04f
                    && player.canBeHurt()
                    && fish.headTouches(player.getX(), player.getY(),
                            player.width(), player.getSize())) {
                // CHI vung Mieng/DAU co the an Player; cham vao than/duoi an toan.
                float eatenX = player.getX();
                float eatenY = player.getY();
                fish.bitePlayer();
                lastFishTimes.clear();
                player.eatenByPredator(camera().position.x, camera().position.y,
                        worldViewport.getWorldHeight(), hasWaterSurface());
                scoring.resetCurrentStage();
                hud.addPopup("EATEN! -1 LIFE", eatenX,
                        eatenY + player.getSize() * 0.7f);
                if (player.getLives() <= 0) setState(State.LOST);
                break; // Khong bi nhieu con an trong cung mot frame.
            }
        }
    }

    /** Trong luc NHAY, ca co the an chuon chuon va buom bay tren mat nuoc. */
    private void checkFlyingCollisions() {
        if (surfaceAmbientManager == null || !player.isAirborne() || player.isStunned()) return;
        // Gioi han toi da mot con moi frame, de Bite va popup de nhin.
        SurfaceAmbientManager.EatResult eaten = surfaceAmbientManager.eatIfTouching(player);
        if (eaten != null) {
            io.TranHoaiNam.journal.JournalManager.eaten(eaten.name.toLowerCase(java.util.Locale.ROOT));
            awardPoints(eaten.points, eaten.x, eaten.y + 10f);
        }
    }

    private boolean collides(EnemyFish fish) {
        float reachX = (player.width() + fish.width()) * 0.29f;
        float reachY = (player.getSize() + fish.getSize()) * 0.31f;
        return Math.abs(player.getX() - fish.getX()) < reachX
                && Math.abs(player.getY() - fish.getY()) < reachY;
    }

    @Override
    public void resize(int width, int height) {
        int reserved = Math.max(1, Math.round(height * HUD_HEIGHT / UI_HEIGHT));
        worldViewport.update(width, Math.max(1, height - reserved), false);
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
        if (nightEnvironment != null) nightEnvironment.dispose();
        assets.dispose();
    }
}

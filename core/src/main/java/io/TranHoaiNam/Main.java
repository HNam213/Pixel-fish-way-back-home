package io.TranHoaiNam;

import com.badlogic.gdx.Game;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.assets.MenuTextures;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.screens.GameScreen;
import io.TranHoaiNam.screens.ProfileScreen;
import io.TranHoaiNam.managers.ProfileManager;
import io.TranHoaiNam.screens.LevelSelectScreen;
import io.TranHoaiNam.screens.MenuScreen;
import io.TranHoaiNam.screens.SettingsScreen;
import io.TranHoaiNam.screens.Level3FishingScreen;
import io.TranHoaiNam.screens.EndingComicScreen;
import io.TranHoaiNam.screens.Level7TunnelScreen;
import io.TranHoaiNam.levels.Level4;
import io.TranHoaiNam.levels.Level5;
import io.TranHoaiNam.levels.map6.Level6;
import io.TranHoaiNam.levels.Level1;
import io.TranHoaiNam.levels.Level2;
import io.TranHoaiNam.levels.Level7;
import io.TranHoaiNam.audio.DynamicMusicController;
import io.TranHoaiNam.managers.ProfileStatistics;
import io.TranHoaiNam.managers.AchievementManager;
import io.TranHoaiNam.ui.ScreenTransition;
import io.TranHoaiNam.ui.AchievementToastOverlay;

import static io.TranHoaiNam.config.GameConfig.*;

/** Dieu huong menu / map / settings / gameplay va luu tien do 20 man. */
public class Main extends Game {
    private Preferences save;
    private Preferences settings;
    private ProfileManager profiles;
    private ProfileManager.Profile activeProfile;
    private Music oceanMusic;
    private Music level3Music;
    private Music menuMusic;
    private Music level1Music;
    private Music level2Music;
    private Music level4Music;
    private Music level5Music;
    private Music level6Music;
    private Music level7Music;
    private int musicScene = -1;
    private Sound menuBubbleSound;
    private Sound eatSound;
    private Sound comboSound;
    private Sound hookWarningSound;
    private Sound reelSound;
    private Sound hookedSound;
    private Sound rareAppearSound;
    private Sound rareCatchSound;
    private Sound reefWarning,reefSuction,reefStun,reefHit;
    private int restoreWidth = WINDOW_WIDTH;
    private int restoreHeight = (int) VIEW_HEIGHT;
    private Cursor hiddenCursor;
    private Screen pendingIntroDispose;
    // Giữ màn thắng trong lúc đọc truyện để dùng lại đúng bảng kết quả.
    private Screen storyResultReturn;
    private int pendingMusicScene = -1;
    private int introCleanupFrames;
    private DynamicMusicController dynamicMusic;
    private ScreenTransition transition;
    private AchievementToastOverlay achievementToasts;
    private long renderedFrames;
    private float achievementClock;
    private Screen trackedRun;
    private ProfileManager.Profile trackedProfile;
    private int trackedMap, trackedMs, trackedScore, trackedPrey, trackedCombos;

    @Override
    public void create() {
        settings = Gdx.app.getPreferences("PixelFishProgressV1");
        save = settings;
        profiles = new ProfileManager(settings);
        // Am thanh goc don gian, nen nhac nen va hieu ung an ca thay doi theo am luong.
        try {
            oceanMusic = Gdx.audio.newMusic(Gdx.files.internal("audio/ocean_ambience.wav"));
            oceanMusic.setLooping(true);
            eatSound = Gdx.audio.newSound(Gdx.files.internal("audio/eat_bloop.wav"));
            updateAudio();
        } catch (RuntimeException ex) {
            Gdx.app.error("PixelFish", "Khong tai duoc audio, van choi binh thuong", ex);
        }
        // Nhac nen rieng cua Fishing Panic, tu sang tac de khong trung nhac game khac.
        try {
            level3Music = Gdx.audio.newMusic(Gdx.files.internal("audio/level3_ocean_melody.ogg"));
            level3Music.setLooping(true);
        } catch (RuntimeException ex) {
            Gdx.app.error("PixelFish", "Khong tim thay nhac Level 3, dung am nen cu", ex);
        }
        menuMusic = loadMusic("audio/menu_theme.ogg");
        level1Music = loadMusic("audio/level1_theme.ogg");
        level2Music = loadMusic("audio/level2_theme.ogg");
        level4Music = loadMusic("audio/level4_theme.ogg");
        level5Music = loadMusic("audio/level5_theme.ogg");
        level6Music = loadMusic("audio/map6/twilight_theme.ogg");
        level7Music = loadMusic("audio/map6/twilight_theme.ogg");
        menuBubbleSound = loadSound("audio/menu_bubble_click.wav");
        comboSound = loadSound("audio/combo_x2.wav");
        hookWarningSound = loadSound("audio/hook_warning.wav");
        reelSound = loadSound("audio/reel_pull.wav");
        hookedSound = loadSound("audio/hook_caught.wav");
        rareAppearSound = loadSound("audio/rare_appear.wav");
        rareCatchSound = loadSound("audio/rare_catch.wav");
        reefWarning=loadSound("audio/reef_warning.wav");
        reefSuction=loadSound("audio/reef_suction.wav");
        reefStun=loadSound("audio/reef_stun.wav");
        reefHit=loadSound("audio/reef_hit.wav");
        dynamicMusic = new DynamicMusicController(new Music[]{
            menuMusic != null ? menuMusic : oceanMusic,
            level1Music != null ? level1Music : oceanMusic,
            level2Music != null ? level2Music : oceanMusic,
            level3Music != null ? level3Music : oceanMusic,
            level4Music != null ? level4Music : oceanMusic,
            level5Music != null ? level5Music : oceanMusic,
            level6Music != null ? level6Music : oceanMusic,
            level7Music != null ? level7Music : oceanMusic
        }, loadMusic("audio/dynamic/danger_loop.wav"), loadMusic("audio/dynamic/combo_loop.wav"),
            loadMusic("audio/dynamic/victory.wav"), loadMusic("audio/dynamic/defeat.wav"));
        transition = new ScreenTransition();
        achievementToasts = new AchievementToastOverlay();
        updateAudio();
        openProfiles();
    }

    private Music loadMusic(String path) {
        try {
            if (Gdx.files.internal(path).exists()) {
                Music m = Gdx.audio.newMusic(Gdx.files.internal(path));
                m.setLooping(true);
                return m;
            }
        } catch (RuntimeException ex) {
            Gdx.app.error("PixelFish", "Music unavailable: " + path, ex);
        }
        return null;
    }


    private void ensureHiddenCursor() {
        if (hiddenCursor != null) return;
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(0f, 0f, 0f, 0f);
        pixmap.fill();
        hiddenCursor = Gdx.graphics.newCursor(pixmap, 0, 0);
        pixmap.dispose();
    }

    /** Ẩn/hiện con trỏ chắc chắn hơn: gameplay dùng con trỏ trong suốt + cursor catched. */
    public void setCursorHidden(boolean hidden) {
        if (hidden) {
            ensureHiddenCursor();
            if (hiddenCursor != null) Gdx.graphics.setCursor(hiddenCursor);
            Gdx.input.setCursorCatched(true);
        } else {
            Gdx.input.setCursorCatched(false);
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
        }
    }

    private Sound loadSound(String path) {
        try {
            if (Gdx.files.internal(path).exists())
                return Gdx.audio.newSound(Gdx.files.internal(path));
        } catch (RuntimeException ex) {
            Gdx.app.error("PixelFish", "Khong tai duoc sound: " + path, ex);
        }
        return null;
    }

    private void windowSize(int w, int h) {
        if (!Gdx.graphics.isFullscreen()
                && (Gdx.graphics.getWidth() != w || Gdx.graphics.getHeight() != h)) {
            if (getScreen() != null && transition != null) transition.capture(renderedFrames);
            restoreWidth = w;
            restoreHeight = h;
            Gdx.graphics.setWindowedMode(w, h);
        }
    }

    /** Game.setScreen khong tu dispose Screen cu, nen giai phong tai day. */
    private void switchTo(Screen next) {
        Screen old = getScreen();
        setScreen(next);
        if (old != null) old.dispose();
    }

    @Override public void setScreen(Screen next) {
        Screen old = getScreen();
        if (old == next) return;
        if (old != null) {
            endGameplayRun(old);
            if (transition != null) transition.capture(renderedFrames);
        }
        super.setScreen(next);
    }

    public ProfileManager profiles() { return profiles; }
    public ProfileManager.Profile activeProfile() { return activeProfile; }
    public boolean isTransitioning() { return transition != null && transition.active(); }
    public void openProfiles() {
        openProfiles(false);
    }

    /** Giữ đúng màn hình gọi khi người chơi bấm Back. */
    public void openProfiles(boolean fromSettings) {
        selectMusicScene(0);
        setCursorHidden(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
        switchTo(new ProfileScreen(this, fromSettings));
    }
    public void chooseProfile(ProfileManager.Profile profile) {
        if (!profiles.all().contains(profile)) return;
        profiles.select(profile); activeProfile = profile; save = profile.save;
        if (achievementToasts != null) achievementToasts.clear();
        refreshAchievements(false);
        openMenu();
    }
    public void openJournal(){
        if(activeProfile==null){openProfiles();return;}
        setCursorHidden(false);
        switchTo(new io.TranHoaiNam.screens.JournalScreen(this));
    }
    public void openMenu() {
        if (activeProfile == null || !profiles.all().contains(activeProfile)) { openProfiles(); return; }
        selectMusicScene(0);
        setCursorHidden(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
        switchTo(new MenuScreen(this));
    }

    /** Tương thích với màn hình Settings đã có trên máy người chơi. */
    public void openProfile() {
        openProfiles();
    }

    /** Lấy tên trực tiếp từ hồ sơ đang hoạt động, không tạo save mới. */
    public String profileName() {
        return activeProfile == null ? "Player" : activeProfile.name;
    }

    /** Hiển thị bản đồ hiện tại của hồ sơ đang hoạt động. */
    public String profileRank() {
        return "Map: " + currentLevel() + " / " + MAX_LEVELS;
    }

    /** Đồng bộ tên dạng cá với quy tắc avatar của ProfileScreen. */
    public String profileAvatarLabel() {
        return currentLevel() <= 4 ? "Blue Fish" : "Firefish";
    }

    public void openSettings() {
        selectMusicScene(0);
        setCursorHidden(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
        switchTo(new SettingsScreen(this));
    }

    public void newGame() {
        // Xoa tien do, nhung khong xoa cai dat am thanh.
        save.putInteger("highestCleared", 0);
        save.putBoolean("started", true);
        save.flush();
        openLevelSelect();
    }

    public boolean hasSave() {
        return save.getBoolean("started", false);
    }

    public void continueGame() {
        if (hasSave()) openLevelSelect();
    }

    public void openLevelSelect() {
        selectMusicScene(0);
        setCursorHidden(false);
        // Map và Intro cùng kích thước với gameplay, không resize khi click chấm Map.
        windowSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        switchTo(new LevelSelectScreen(this));
    }

    public int highestCleared() {
        return Math.max(0, Math.min(MAX_LEVELS, save.getInteger("highestCleared", 0)));
    }

    public int currentLevel() {
        return Math.min(MAX_LEVELS, highestCleared() + 1);
    }

    public boolean isCleared(int level) {
        return level >= 1 && level <= highestCleared();
    }

    public boolean isUnlocked(int level) {
        // Bỏ mở khóa test: chỉ mở màn tiếp theo của hồ sơ đang hoạt động.
        return level >= 1 && level <= Math.min(MAX_LEVELS, highestCleared() + 1);
    }

    /** Mở hướng dẫn trước khi vào màn. Map chưa phát hành vẫn báo COMING SOON. */
    public boolean openLevelIntro(int level) {
        if (!isUnlocked(level) || level < 1 || level > 7) return false;
        // Giữ nguyên cửa sổ Map, kể cả khi người chơi vừa resize thủ công.
        selectMusicScene(0);
        ensureHiddenCursor();
        switchTo(new io.TranHoaiNam.screens.LevelIntroScreen(this, level));
        return true;
    }

    /** Man 1/2/4 gameplay chung; man 3 la mini game cau ca. */
    public Screen prepareLevel(int level) {
        if (!isUnlocked(level) || level < 1 || level > 7) return null;
        return prepareLevel(level,new GameAssets());
    }
    /** Nhận quyền sở hữu tài nguyên đã nạp sẵn. Không tải lại PNG ở constructor. */
    public Screen prepareLevel(int level, GameAssets assets) {
        if (!isUnlocked(level) || level<1 || level>7){assets.dispose();return null;}
        try {
            if (level == 1) return new GameScreen(this, new Level1(),assets);
            if (level == 2) return new GameScreen(this, new Level2(),assets);
            if (level == 3) return new Level3FishingScreen(this,assets);
            if (level == 4) return new GameScreen(this, new Level4(),assets);
            if (level == 5) return new GameScreen(this, new Level5(),assets);
            if (level == 6) return new GameScreen(this, new Level6(),assets);
            return new Level7TunnelScreen(this,assets);
        } catch(RuntimeException ex){assets.dispose();throw ex;}
    }
    public boolean startPreparedLevel(int level, Screen prepared) {
        if (prepared==null || !isUnlocked(level) || level<1 || level>7) return false;
        boolean fromIntro = getScreen() instanceof io.TranHoaiNam.screens.LevelIntroScreen;
        if (!fromIntro) windowSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        // Screen đã được tạo và nạp tài nguyên trong Intro. Không resize cửa sổ,
        // không bắt chuột hai lần. show() của gameplay tự ẩn chuột và reset aim.
        long start = System.nanoTime();
        if (fromIntro) {
            Screen old = getScreen();
            setScreen(prepared);
            // Cho màn chơi vẽ frame đầu trước khi giải phóng texture UI cũ.
            pendingIntroDispose = old;
            pendingMusicScene = level;
            introCleanupFrames = 2;
        } else {
            selectMusicScene(level);
            switchTo(prepared);
        }
        Gdx.app.log("WBHTransition", "PLAY switch: " + (System.nanoTime()-start)/1000000L + " ms");
        return true;
    }
    public boolean startLevel(int level) {
        Screen prepared=prepareLevel(level);
        if(prepared==null)return false;
        if(startPreparedLevel(level,prepared))return true;
        prepared.dispose();return false;
    }

    /** Giữ lời gọi cũ của Map 4: truyện này nay là Part 2. */
    public void openEndingComic() {
        openEndingComic(2);
    }

    /** Part 1 chưa có nội dung; Part 2 = Map 4, Part 3 = Map 7. */
    public void openEndingComic(int part) {
        if (part != 2 && part != 3) return;
        setCursorHidden(false);
        switchTo(new EndingComicScreen(this, part));
    }

    /** Chỉ gọi sau khi đã tạo bảng kết quả và lưu thành tích của lượt thắng. */
    public void openVictoryComic(int part) {
        if (storyResultReturn != null || (part != 2 && part != 3)) return;
        Screen result = getScreen();
        EndingComicScreen comic = new EndingComicScreen(this, part);
        storyResultReturn = result;
        setCursorHidden(false);
        // setScreen gọi hide() nhưng không dispose màn thắng.
        setScreen(comic);
    }

    /** Truyện từ gameplay trở về đúng lượt thắng; truyện xem từ Map về bản đồ. */
    public boolean hasStoryResult() { return storyResultReturn != null; }
    public void finishEndingComic() {
        if (storyResultReturn == null) { openLevelSelect(); return; }
        Screen result = storyResultReturn;
        storyResultReturn = null;
        switchTo(result);
        setCursorHidden(false);
    }

    /** Goi MOT LAN khi thang man; ghi luu tru ben vung. */
    public void completeLevel(int level) {
        if (level >= 1 && level <= MAX_LEVELS && level > highestCleared()) {
            save.putInteger("highestCleared", level);
            save.putBoolean("started", true);
            save.flush();
        }
    }

    public void completeLevel(int level, int score) {
        completeLevel(level);
        if (level < 1 || level > MAX_LEVELS) return;
        String key = "bestLevel_" + level;
        save.putInteger(key, Math.max(score, save.getInteger(key, 0)));
        save.putInteger("bestScore", Math.max(score, save.getInteger("bestScore", 0))).flush();
    }

    /** Ghi một lượt kết thúc; chỉ thắng mới mở khóa và lập kỷ lục. */
    public boolean recordRun(int level, boolean won, int score, int elapsedMs) {
        return recordRun(level, won, score, elapsedMs, 0, 0, 0);
    }
    public boolean recordRun(int level, boolean won, int score, int elapsedMs, int prey, int combos, int lives) {
        if(activeProfile==null || level<1 || level>7)return false;
        if(won)completeLevel(level);
        boolean best = io.TranHoaiNam.managers.RunRecords.record(save,level,won,score,elapsedMs);
        ProfileStatistics.recordCompletedRun(activeProfile,level,won,score,elapsedMs,prey,combos,lives);
        trackedRun = null; trackedProfile = null;
        refreshAchievements(true);
        return best;
    }

    /** Metrics are supplied by the running screen; paused frames do not advance its elapsed time. */
    public void trackGameplay(Screen owner, int level, float elapsed, int score, int prey, int combos) {
        if (activeProfile == null || level < 1 || level > 7) return;
        int ms = Math.max(0, Math.round(elapsed * 1000f));
        if (trackedRun != null && (trackedRun != owner || trackedProfile != activeProfile || trackedMap != level || ms < trackedMs))
            endGameplayRun(trackedRun);
        trackedRun = owner; trackedProfile = activeProfile; trackedMap = level;
        trackedMs = ms; trackedScore = score; trackedPrey = prey; trackedCombos = combos;
        ProfileStatistics.trackSession(activeProfile,level,ms,score,prey,combos);
    }

    /** Idempotent: a recorded win/loss has already cleared trackedRun. */
    public void endGameplayRun(Screen owner) {
        if (owner == null || trackedRun != owner) return;
        ProfileStatistics.recordAbandonedRun(trackedProfile,trackedMap,trackedScore,trackedMs,trackedPrey,trackedCombos);
        trackedRun = null; trackedProfile = null;
        refreshAchievements(true);
    }

    private void refreshAchievements(boolean announce) {
        if (activeProfile == null) return;
        for (AchievementManager.Unlock unlock : AchievementManager.evaluate(activeProfile,ProfileStatistics.snapshot(activeProfile),announce))
            if (announce && achievementToasts != null) achievementToasts.enqueue(unlock.title);
    }

    public void openStatistics() {
        if (activeProfile == null) { openProfiles(); return; }
        selectMusicScene(0); setCursorHidden(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
        switchTo(new io.TranHoaiNam.screens.StatisticsScreen(this));
    }
    public void openAchievements() {
        if (activeProfile == null) { openProfiles(); return; }
        refreshAchievements(false);
        selectMusicScene(0); setCursorHidden(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
        switchTo(new io.TranHoaiNam.screens.AchievementsScreen(this));
    }

    public void gameplayMusic(boolean paused, boolean won, boolean lost, int lives, float remaining, int comboCount, boolean danger) {
        if (dynamicMusic == null) return;
        DynamicMusicController.Mood mood = won ? DynamicMusicController.Mood.VICTORY
            : lost ? DynamicMusicController.Mood.DEFEAT
            : paused ? DynamicMusicController.Mood.PAUSED
            : lives <= 1 || (remaining >= 0f && remaining <= 30f) || danger ? DynamicMusicController.Mood.DANGER
            : comboCount >= COMBO_REQUIRED_FISH ? DynamicMusicController.Mood.COMBO
            : DynamicMusicController.Mood.CALM;
        dynamicMusic.mood(mood);
    }
    public void openHighScores(){
        setCursorHidden(false);
        switchTo(new io.TranHoaiNam.screens.HighScoresScreen(this));
    }

    public boolean musicEnabled() { return settings.getBoolean("music", true); }
    public boolean sfxEnabled() { return settings.getBoolean("sfx", true); }

    /** Am thanh chung: bat/tat va slider 0-100%, duoc luu qua moi lan choi. */
    public boolean masterSoundEnabled() { return settings.getBoolean("masterSound", true); }
    public float masterVolume() { return MathUtils.clamp(settings.getFloat("masterVolume", 0.65f), 0f, 1f); }
    public void setMasterSoundEnabled(boolean on) {
        settings.putBoolean("masterSound", on).flush();
        updateAudio();
    }
    public void setMasterVolume(float volume) {
        float adjusted = Math.round(MathUtils.clamp(volume, 0f, 1f) * 100f) / 100f;
        if (Math.abs(adjusted - masterVolume()) < 0.009f) return;
        settings.putFloat("masterVolume", adjusted).flush();
        updateAudio();
    }
    public void setMusicEnabled(boolean value) {
        settings.putBoolean("music", value).flush();
        updateAudio();
    }
    public void setSfxEnabled(boolean value) {
        settings.putBoolean("sfx", value).flush();
        updateAudio();
    }

    private void selectMusicScene(int scene) {
        if (scene == musicScene) return;
        musicScene = scene;
        if (dynamicMusic != null) dynamicMusic.scene(scene);
        updateAudio();
    }

    /** Existing audio preferences configure the scene crossfade and gameplay layers together. */
    private void updateAudio() {
        if (dynamicMusic != null) dynamicMusic.configure(masterSoundEnabled() && musicEnabled(), masterVolume());
    }

    public void playMenuBubbleSound() { playEffect(menuBubbleSound, 0.85f); }

    /** Goi khi Player hoac ca san moi thuc su an duoc con moi. */
    public void playEatSound() {
        if (eatSound != null && masterSoundEnabled() && sfxEnabled()) {
            eatSound.play(Math.min(1f, masterVolume() * 1.15f));
        }
    }

    /** Am luong SFX nhieu hon ban cu, van tuan theo master volume va settings. */
    private void playEffect(Sound effect, float gain) {
        if (effect != null && masterSoundEnabled() && sfxEnabled())
            effect.play(MathUtils.clamp(masterVolume() * gain, 0f, 1f));
    }
    /** Khi Combo x2 dang duoc ap dung, phat chuoi chuong tinh tinh rieng. */
    public void playComboSound() { playEffect(comboSound, 0.95f); }
    public void playHookWarningSound() { playEffect(hookWarningSound, 0.68f); }
    public void playReelSound() { playEffect(reelSound, 0.53f); }
    public void playHookCaughtSound() { playEffect(hookedSound, 1.0f); }
    public void playRareAppearSound() { playEffect(rareAppearSound, 0.95f); }
    public void playRareCatchSound() { playEffect(rareCatchSound, 1.05f); }

    public void playReefWarningSound(){playEffect(reefWarning,.75f);}
    public void playReefSuctionSound(){playEffect(reefSuction,.65f);}
    public void playReefStunSound(){playEffect(reefStun,.80f);}
    public void playReefHitSound(){playEffect(reefHit,.85f);}

    /** F11: chuyen Fullscreen <-> cua so. Resize viewport duoc Game/Screen xu ly tu dong. */
    @Override
    public void render() {
        renderedFrames++;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            if (Gdx.graphics.isFullscreen()) {
                Gdx.graphics.setWindowedMode(restoreWidth, restoreHeight);
            } else {
                restoreWidth = Gdx.graphics.getWidth();
                restoreHeight = Gdx.graphics.getHeight();
                Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            }
        }
        Screen cleanup = pendingIntroDispose;
        int nextMusic = pendingMusicScene;
        // Snapshot trước super.render: PLAY có thể đặt pending trong lần render này.
        float realDelta = Math.min(.1f, Math.max(0f, Gdx.graphics.getDeltaTime()));
        Screen current = getScreen();
        // Hold gameplay simulation while the old image fades, so a hidden fish cannot be hit.
        if (current != null) current.render(transition != null && transition.active() ? 0f : Gdx.graphics.getDeltaTime());
        io.TranHoaiNam.journal.JournalManager.tick(Gdx.graphics.getDeltaTime());
        if (cleanup != null && cleanup == pendingIntroDispose && --introCleanupFrames <= 0) {
            pendingIntroDispose = null;
            pendingMusicScene = -1;
            final Screen old = cleanup;
            final int scene = nextMusic;
            long start = System.nanoTime();
            // Đã qua một frame gameplay hoàn chỉnh. Giải phóng Intro trên render thread.
            old.dispose();
            if (getScreen() instanceof GameScreen || getScreen() instanceof Level3FishingScreen || getScreen() instanceof Level7TunnelScreen) selectMusicScene(scene);
            Gdx.app.log("WBHTransition", "Intro cleanup/music: " + (System.nanoTime()-start)/1000000L + " ms");
        }
        if (dynamicMusic != null) dynamicMusic.update(realDelta);
        achievementClock += realDelta;
        if (trackedRun != null && achievementClock >= 1.5f) { achievementClock = 0f; refreshAchievements(true); }
        if (transition != null) transition.draw(realDelta);
        if (achievementToasts != null) achievementToasts.draw(realDelta);
    }

    @Override public void pause() {
        ProfileStatistics.flush(activeProfile);
        if (activeProfile != null) activeProfile.save.flush();
        io.TranHoaiNam.journal.JournalManager.flush();
        if (dynamicMusic != null) dynamicMusic.suspend();
        super.pause();
    }
    @Override public void resume() {
        if (dynamicMusic != null) dynamicMusic.resume();
        super.resume();
    }

    @Override
    public void dispose() {
        endGameplayRun(trackedRun);
        io.TranHoaiNam.journal.JournalManager.end();
        if (pendingIntroDispose != null) { pendingIntroDispose.dispose(); pendingIntroDispose = null; }
        if (storyResultReturn != null) { storyResultReturn.dispose(); storyResultReturn = null; }
        if (getScreen() != null) getScreen().dispose();
        if (dynamicMusic != null) dynamicMusic.dispose();
        if (transition != null) transition.dispose();
        if (achievementToasts != null) achievementToasts.dispose();
        if (oceanMusic != null) oceanMusic.dispose();
        if (level3Music != null) level3Music.dispose();
        if (menuMusic != null) menuMusic.dispose();
        if (level1Music != null) level1Music.dispose();
        if (level2Music != null) level2Music.dispose();
        if (level4Music != null) level4Music.dispose();
        if (level5Music != null) level5Music.dispose();
        if (level6Music != null) level6Music.dispose();
        if (level7Music != null) level7Music.dispose();
        if (menuBubbleSound != null) menuBubbleSound.dispose();
        if (eatSound != null) eatSound.dispose();
        if (comboSound != null) comboSound.dispose();
        if (hookWarningSound != null) hookWarningSound.dispose();
        if (reelSound != null) reelSound.dispose();
        if (hookedSound != null) hookedSound.dispose();
        if (rareAppearSound != null) rareAppearSound.dispose();
        if (rareCatchSound != null) rareCatchSound.dispose();
        for(Sound s:new Sound[]{reefWarning,reefSuction,reefStun,reefHit})if(s!=null)s.dispose();
        if (hiddenCursor != null) hiddenCursor.dispose();
        MenuTextures.disposeAll();
        super.dispose();
    }
}

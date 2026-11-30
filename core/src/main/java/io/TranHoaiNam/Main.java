package io.TranHoaiNam;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.screens.GameScreen;
import io.TranHoaiNam.screens.LevelSelectScreen;
import io.TranHoaiNam.screens.MenuScreen;
import io.TranHoaiNam.screens.ProfileScreen;
import io.TranHoaiNam.managers.ProfileManager;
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

import static io.TranHoaiNam.config.GameConfig.*;

/** Dieu huong menu / map / settings / gameplay va luu tien do 20 man. */
public class Main extends Game {
    private Preferences save;
    private ProfileManager profiles;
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

    @Override
    public void create() {
        profiles = new ProfileManager();
        // Chỉ đọc cấu hình cũ trong lúc chưa chọn hồ sơ.
        save = Gdx.app.getPreferences("PixelFishProgressV1");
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

    public ProfileManager profiles() { return profiles; }

    public void openProfiles() {
        selectMusicScene(0);
        Gdx.input.setCursorCatched(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
        switchTo(new ProfileScreen(this));
    }

    // Đổi kho lưu trước khi mở menu; mọi màn chơi vẫn dùng API Main cũ.
    public void chooseProfile(String id) {
        profiles.select(id);
        save = profiles.data(id);
        updateAudio();
        openMenu();
    }

    public String activePlayerName() {
        String id = profiles.active();
        return id.isEmpty() ? "Player" : profiles.name(id);
    }

    public int bestScore(int level) {
        return save.getInteger("best_" + level, 0);
    }

    public void completeLevel(int level, int score) {
        if (level >= 1 && level <= MAX_LEVELS && score > bestScore(level))
            save.putInteger("best_" + level, score).flush();
        completeLevel(level);
    }

    public void openMenu() {
        if (profiles.active().isEmpty()) { openProfiles(); return; }
        selectMusicScene(0);
        Gdx.input.setCursorCatched(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
        switchTo(new MenuScreen(this));
    }

    public void openSettings() {
        selectMusicScene(0);
        Gdx.input.setCursorCatched(false);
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
        Gdx.input.setCursorCatched(false);
        windowSize(WINDOW_WIDTH, (int) VIEW_HEIGHT);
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
        if (level == 3 || level == 4 || level == 5 || level == 6 || level == 7) return true; // mo tam cac map test
        return level >= 1 && level <= Math.min(MAX_LEVELS, highestCleared() + 1);
    }

    /** Man 1/2/4 gameplay chung; man 3 la mini game cau ca. */
    public boolean startLevel(int level) {
        if (!isUnlocked(level) || level < 1 || level > 7) return false;
        selectMusicScene(level);
        windowSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        if (level == 1) switchTo(new GameScreen(this, new Level1()));
        else if (level == 2) switchTo(new GameScreen(this, new Level2()));
        else if (level == 3) switchTo(new Level3FishingScreen(this));
        else if (level == 4) switchTo(new GameScreen(this, new Level4()));
        else if (level == 5) switchTo(new GameScreen(this, new Level5()));
        else if (level == 6) switchTo(new GameScreen(this, new Level6()));
        else switchTo(new Level7TunnelScreen(this));
        return true;
    }

    /** Giữ lời gọi cũ của Map 4: truyện này nay là Part 2. */
    public void openEndingComic() {
        openEndingComic(2);
    }

    /** Part 1 chưa có nội dung; Part 2 = Map 4, Part 3 = Map 7. */
    public void openEndingComic(int part) {
        if (part != 2 && part != 3) return;
        Gdx.input.setCursorCatched(false);
        switchTo(new EndingComicScreen(this, part));
    }

    /** Goi MOT LAN khi thang man; ghi luu tru ben vung. */
    public void completeLevel(int level) {
        if (level >= 1 && level <= MAX_LEVELS && level > highestCleared()) {
            save.putInteger("highestCleared", level);
            save.putBoolean("started", true);
            save.flush();
        }
    }

    public boolean musicEnabled() { return save.getBoolean("music", true); }
    public boolean sfxEnabled() { return save.getBoolean("sfx", true); }

    /** Am thanh chung: bat/tat va slider 0-100%, duoc luu qua moi lan choi. */
    public boolean masterSoundEnabled() { return save.getBoolean("masterSound", true); }
    public float masterVolume() { return MathUtils.clamp(save.getFloat("masterVolume", 0.65f), 0f, 1f); }
    public void setMasterSoundEnabled(boolean on) {
        save.putBoolean("masterSound", on).flush();
        updateAudio();
    }
    public void setMasterVolume(float volume) {
        float adjusted = Math.round(MathUtils.clamp(volume, 0f, 1f) * 100f) / 100f;
        if (Math.abs(adjusted - masterVolume()) < 0.009f) return;
        save.putFloat("masterVolume", adjusted).flush();
        updateAudio();
    }
    public void setMusicEnabled(boolean value) {
        save.putBoolean("music", value).flush();
        updateAudio();
    }
    public void setSfxEnabled(boolean value) {
        save.putBoolean("sfx", value).flush();
        updateAudio();
    }

    private void selectMusicScene(int scene) {
        if (scene == musicScene) return;
        musicScene = scene;
        updateAudio();
    }

    private Music chooseMusic() {
        switch (musicScene) {
            case 1: return level1Music != null ? level1Music : oceanMusic;
            case 2: return level2Music != null ? level2Music : oceanMusic;
            case 3: return level3Music != null ? level3Music : oceanMusic;
            case 4: return level4Music != null ? level4Music : oceanMusic;
            case 5: return level5Music != null ? level5Music : oceanMusic;
            case 6: return level6Music != null ? level6Music : oceanMusic;
            case 7: return level7Music != null ? level7Music : oceanMusic;
            default: return menuMusic != null ? menuMusic : oceanMusic;
        }
    }

    /** Nhac nen khac nhau cho menu, map1, map2, map3, map4. */
    private void updateAudio() {
        Music selected = chooseMusic();
        Music[] all = {oceanMusic, menuMusic, level1Music, level2Music, level3Music, level4Music, level5Music, level6Music, level7Music};
        for (Music m:all) if (m!=null && m!=selected && m.isPlaying()) m.stop();
        if (selected==null) return;
        float volume = masterSoundEnabled() && musicEnabled()
                ? MathUtils.clamp(masterVolume() * (musicScene==3 ? .78f : .70f),0f,1f)
                : 0f;
        selected.setVolume(volume);
        if (!selected.isPlaying()) selected.play();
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
        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            if (Gdx.graphics.isFullscreen()) {
                Gdx.graphics.setWindowedMode(restoreWidth, restoreHeight);
            } else {
                restoreWidth = Gdx.graphics.getWidth();
                restoreHeight = Gdx.graphics.getHeight();
                Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            }
        }
        super.render();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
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
        super.dispose();
    }
}

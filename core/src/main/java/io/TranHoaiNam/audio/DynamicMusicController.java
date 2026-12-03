package io.TranHoaiNam.audio;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.math.MathUtils;
import java.util.ArrayList;
import java.util.IdentityHashMap;

/** Smooth, bounded music mixing. Scene music is borrowed; the four extra cues are owned. */
public final class DynamicMusicController {
    public enum Mood { CALM, COMBO, DANGER, PAUSED, VICTORY, DEFEAT }
    private final Music[] scenes;
    private final Music[] unique;
    private final float[] gains;
    private final Music danger, combo, victory, defeat;
    private Music selected;
    private Mood mood = Mood.CALM;
    private float dangerGain, comboGain, master = .65f;
    private boolean enabled = true, suspended;
    private int scene = -1;

    public DynamicMusicController(Music[] scenes, Music danger, Music combo, Music victory, Music defeat) {
        this.scenes = scenes.clone();
        this.danger = danger; this.combo = combo; this.victory = victory; this.defeat = defeat;
        IdentityHashMap<Music, Boolean> seen = new IdentityHashMap<Music, Boolean>();
        ArrayList<Music> list = new ArrayList<Music>();
        for (Music m : scenes) if (m != null && seen.put(m, Boolean.TRUE) == null) list.add(m);
        unique = list.toArray(new Music[list.size()]); gains = new float[unique.length];
        if (danger != null) danger.setLooping(true);
        if (combo != null) combo.setLooping(true);
        if (victory != null) victory.setLooping(false);
        if (defeat != null) defeat.setLooping(false);
    }

    public void scene(int value) {
        int next = MathUtils.clamp(value, 0, scenes.length - 1);
        if (scene == next) return;
        scene = next; selected = scenes[next];
        mood = Mood.CALM;
        stop(victory); stop(defeat);
    }

    public void configure(boolean enabled, float volume) {
        this.enabled = enabled; master = MathUtils.clamp(volume, 0f, 1f);
        if (!enabled || master <= 0f) silence();
    }

    public void mood(Mood next) {
        if (next == mood) return;
        if ((mood == Mood.VICTORY || mood == Mood.DEFEAT)
                && next != Mood.VICTORY && next != Mood.DEFEAT) {
            stop(victory); stop(defeat);
        }
        mood = next;
        if (next == Mood.VICTORY) { stop(defeat); cue(victory); }
        else if (next == Mood.DEFEAT) { stop(victory); cue(defeat); }
    }

    public Mood mood() { return mood; }

    private void cue(Music cue) {
        if (cue == null || !enabled || suspended || master <= 0f) return;
        cue.stop(); cue.setVolume(master * .62f); cue.play();
    }

    public void update(float dt) {
        if (!enabled || suspended || master <= 0f) return;
        // One smoothing coefficient, no per-frame arrays or temporary collections.
        float step = 1f - (float)Math.exp(-Math.min(.1f, Math.max(0f, dt)) * 6f);
        float base = scene == 3 ? .78f : .70f;
        if (mood == Mood.DANGER) base *= .20f;
        else if (mood == Mood.COMBO) base *= .35f;
        else if (mood == Mood.PAUSED) base *= .28f;
        else if (mood == Mood.VICTORY || mood == Mood.DEFEAT) base *= .30f;
        for (int i = 0; i < unique.length; i++) {
            gains[i] += ((unique[i] == selected ? base : 0f) - gains[i]) * step;
            apply(unique[i], gains[i]);
        }
        dangerGain += ((mood == Mood.DANGER ? .65f : 0f) - dangerGain) * step;
        comboGain += ((mood == Mood.COMBO ? .56f : 0f) - comboGain) * step;
        apply(danger, dangerGain); apply(combo, comboGain);
        if (victory != null && victory.isPlaying()) victory.setVolume(master * .62f);
        if (defeat != null && defeat.isPlaying()) defeat.setVolume(master * .62f);
    }

    private void apply(Music music, float gain) {
        if (music == null) return;
        if (gain < .002f) { if (music.isPlaying()) music.pause(); return; }
        music.setVolume(MathUtils.clamp(master * gain, 0f, 1f));
        if (!music.isPlaying()) music.play();
    }

    private static void stop(Music music) { if (music != null) music.stop(); }
    private static void pause(Music music) { if (music != null) music.pause(); }
    private void silence() {
        for (Music m : unique) pause(m);
        pause(danger); pause(combo); pause(victory); pause(defeat);
    }
    public void suspend() { suspended = true; silence(); }
    public void resume() { suspended = false; }
    public void dispose() {
        // Main remains the sole owner of the original scene tracks.
        if (danger != null) danger.dispose();
        if (combo != null) combo.dispose();
        if (victory != null) victory.dispose();
        if (defeat != null) defeat.dispose();
    }
}

package io.TranHoaiNam.managers;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.ScreenAdapter;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.journal.CreatureCatalog;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Standalone regression checks; no window, audio device, JUnit or extra dependency is needed.
 * Compile against core/build/classes/java/main and the project's existing LibGDX core JAR,
 * then run io.TranHoaiNam.managers.ProgressionSmokeTest.
 */
public final class ProgressionSmokeTest {
    private static final Map<String, MemoryPreferences> stores = new HashMap<>();
    private static int checks;

    public static void main(String[] args) throws Exception {
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(),
            new Class<?>[]{Application.class}, (proxy, method, values) -> {
                if ("getPreferences".equals(method.getName()))
                    return stores.computeIfAbsent((String) values[0], key -> new MemoryPreferences());
                if ("getType".equals(method.getName())) return Application.ApplicationType.Desktop;
                if (method.getReturnType() == boolean.class) return false;
                if (method.getReturnType() == int.class) return 0;
                if (method.getReturnType() == long.class) return 0L;
                return null;
            });
        profileIsolationAndSessionAccounting();
        penaltiesKeepTheSameSession();
        legacyRecoveryAndOneShotUnlocks();
        mainIntegrationLifecycle();
        checkpointSurvivesProcessRestart();
        largeCumulativeTotals();
        System.out.println("ProgressionSmokeTest: PASS (" + checks + " checks)");
    }

    private static void mainIntegrationLifecycle() throws Exception {
        Profile profile = new Profile("test-main-integration", "MainIntegration");
        Main game = new Main();
        setMainField(game, "activeProfile", profile);
        setMainField(game, "save", profile.save);
        setMainField(game, "profiles", new ProfileManager(new MemoryPreferences()));
        AchievementManager.evaluate(profile, ProfileStatistics.snapshot(profile), false);
        ScreenAdapter owner = new ScreenAdapter();
        game.trackGameplay(owner, 1, 1.25f, 100, 5, 1);
        game.trackGameplay(owner, 1, 2.5f, 180, 9, 2);
        game.recordRun(1, true, 180, 2500, 9, 2, 3);
        game.endGameplayRun(owner);
        game.endGameplayRun(owner);
        ProfileStatistics.Snapshot win = ProfileStatistics.snapshot(profile);
        require(win.playTimeMs == 2500 && win.earnedScore == 180 && win.completedRuns == 1 && win.wins == 1,
            "Main live tracking plus recordRun saves one completed result");
        require(win.trackedCompletedRuns == 1 && win.abandonedRuns == 0 && !win.activeSession,
            "Main endGameplayRun after a result cannot turn the victory into an abandoned run");
        game.trackGameplay(owner, 2, 1f, 40, 2, 0);
        game.endGameplayRun(owner);
        game.endGameplayRun(owner);
        ProfileStatistics.Snapshot abandoned = ProfileStatistics.snapshot(profile);
        require(abandoned.playTimeMs == 3500 && abandoned.earnedScore == 220 && abandoned.abandonedRuns == 1,
            "Main exits commit a partial run once even when hide/dispose both end it");
        require(abandoned.completedRuns == 1 && abandoned.wins == 1,
            "Main abandoned exits leave the completed-run leaderboard unchanged");
        game.trackGameplay(owner, 3, .4f, 20, 1, 0);
        MemoryPreferences saved = (MemoryPreferences) profile.save;
        int flushes = saved.flushes;
        game.pause();
        require(saved.flushes > flushes && ((Number) saved.disk.get("stats_v1_playTimeMs")).longValue() == 3900,
            "Main.pause durably checkpoints the latest active play time");
        require(ProfileStatistics.snapshot(profile).activeSession,
            "Main.pause checkpoints without ending or abandoning the active run");
        game.endGameplayRun(owner);
    }

    private static void setMainField(Main game, String name, Object value) throws Exception {
        Field field = Main.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }

    private static void penaltiesKeepTheSameSession() {
        Profile profile = new Profile("test-penalty", "PenaltyRun");
        ProfileStatistics.trackSession(profile, 3, 1000, 100, 10, 1);
        ProfileStatistics.trackSession(profile, 3, 2000, 80, 10, 1);
        ProfileStatistics.Snapshot penalized = ProfileStatistics.snapshot(profile);
        require(penalized.earnedScore == 80 && penalized.trackedSessions == 1 && penalized.abandonedRuns == 0,
            "A score penalty stays within the same session and subtracts from recorded score");
        ProfileStatistics.trackSession(profile, 3, 3000, 120, 14, 2);
        ProfileStatistics.endSession(profile, false);
        ProfileStatistics.Snapshot finalRun = ProfileStatistics.snapshot(profile);
        require(finalRun.earnedScore == 120 && finalRun.playTimeMs == 3000 && finalRun.trackedSessions == 1,
            "100 to 80 to 120 records a final score of 120 and exactly three seconds");
        ProfileStatistics.trackSession(profile, 3, 1000, 100, 10, 1);
        ProfileStatistics.recordAbandonedRun(profile, 3, 80, 1000, 10, 1);
        require(ProfileStatistics.snapshot(profile).earnedScore == 200,
            "A penalty in the final sample is retained instead of clamped to the prior score");
    }

    private static void profileIsolationAndSessionAccounting() {
        ProfileManager manager = new ProfileManager(new MemoryPreferences());
        Profile a = manager.create("TestAda"), b = manager.create("TestBinh");
        require(a != null && b != null && !a.id.equals(b.id), "Distinct profile identities");
        String id = a.id;
        ProfileStatistics.trackSession(a, 1, 1000, 10, 1, 0);
        ProfileStatistics.flush(a);
        int flushed = ((MemoryPreferences) a.save).flushes;
        for (int i = 0; i < 120; i++) ProfileStatistics.trackSession(a, 1, 1000, 10, 1, 0);
        require(((MemoryPreferences) a.save).flushes == flushed, "Paused/repeated frames do not flush or count again");
        ProfileStatistics.trackSession(a, 1, 3500, 45, 4, 2);
        ProfileStatistics.Snapshot active = ProfileStatistics.snapshot(a);
        require(active.playTimeMs == 3500 && active.earnedScore == 45, "Cumulative samples contribute differences only");
        require(active.trackedPrey == 4 && active.comboRewards == 2, "Cumulative prey/combo samples are not summed twice");
        RunRecords.record(a.save, 1, true, 45, 3500);
        // The terminal clock may have been rounded lower than the last live checkpoint.
        ProfileStatistics.recordCompletedRun(a, 1, true, 45, 3450, 4, 2, 3);
        ProfileStatistics.endSession(a, true);
        ProfileStatistics.Snapshot completed = ProfileStatistics.snapshot(a);
        require(completed.playTimeMs == 3500 && completed.earnedScore == 45, "Final checkpoint does not double-count or restart a run");
        require(completed.trackedSessions == 1 && completed.trackedCompletedRuns == 1 && completed.abandonedRuns == 0,
            "Repeated end is idempotent");
        require(completed.completedRuns == 1 && completed.wins == 1, "RunRecords remains the sole source of completed/win counts");
        require(ProfileStatistics.snapshot(b).playTimeMs == 0 && ProfileStatistics.snapshot(b).completedRuns == 0,
            "Statistics are isolated between profiles");
        manager.rename(a, "AdaRenamed");
        require(a.id.equals(id) && ProfileStatistics.snapshot(a).earnedScore == 45,
            "Renaming retains UUID-based progression");
        require("AdaRenamed".equals(ProfileStatistics.snapshot(a).profileName), "Snapshot reflects the current display name");

        ProfileStatistics.trackSession(a, 2, 1000, 20, 2, 1);
        ProfileStatistics.recordAbandonedRun(a, 2, 20, 1000, 2, 1);
        ProfileStatistics.endSession(a, false);
        ProfileStatistics.Snapshot abandoned = ProfileStatistics.snapshot(a);
        require(abandoned.playTimeMs == 4500 && abandoned.earnedScore == 65, "Abandoned play contributes time and earned points");
        require(abandoned.abandonedRuns == 1 && abandoned.trackedCompletedRuns == 1 && abandoned.completedRuns == 1,
            "Abandoning never creates a completed run or a victory");
        require(abandoned.maps[0].trackedTimeMs == 3500 && abandoned.maps[1].trackedTimeMs == 1000,
            "Per-map time follows the map played");
        ProfileStatistics.trackSession(a, 1, 2000, 30, 3, 1);
        ProfileStatistics.trackSession(a, 1, 100, 5, 1, 0);
        ProfileStatistics.endSession(a, false);
        ProfileStatistics.Snapshot restarted = ProfileStatistics.snapshot(a);
        require(restarted.playTimeMs == 6600 && restarted.earnedScore == 100,
            "Restart keeps the prior partial run and begins from zero");
        require(restarted.trackedSessions == 4 && restarted.abandonedRuns == 3,
            "Each restarted or abandoned session is counted once");
    }

    private static void legacyRecoveryAndOneShotUnlocks() {
        Profile legacy = new Profile("test-legacy", "OldCaptain");
        legacy.save.putInteger("highestCleared", 4).putInteger("bestLevel_1", 1200)
            .putInteger("bestScore", 1200).putInteger("finishedRuns_1", 2).putInteger("wonRuns_1", 1)
            .putInteger("fastestMs_1", 180000).flush();
        Preferences journal = Gdx.app.getPreferences("WBH_Journal_" + legacy.id);
        List<CreatureCatalog.Entry> catalog = CreatureCatalog.all();
        for (int i = 0; i < 10; i++) journal.putInteger("first_" + catalog.get(i).id, 1);
        journal.putInteger("eaten_coastal_chromis", 100).putInteger("eaten_golden_fish", 1).flush();
        ProfileStatistics.Snapshot old = ProfileStatistics.snapshot(legacy);
        require(old.playTimeMs == 0 && old.earnedScore == 0 && old.comboRewards == 0,
            "Missing legacy totals are not fabricated from best scores or progress");
        require(old.completedRuns == 2 && old.wins == 1 && old.bestScore == 1200,
            "Existing run records are retained exactly");
        require(old.journalPrey == 101 && old.discovered == 10, "Existing journal data supplies recorded prey and discoveries");
        require(AchievementManager.evaluate(legacy, old, false).isEmpty(), "Legacy backfill produces no notification burst");
        Set<String> recovered = new HashSet<>();
        for (AchievementManager.Progress state : AchievementManager.progress(legacy, old)) {
            if (state.unlocked) {
                recovered.add(state.entry.id);
                require(state.recovered && state.unlockedAt == 0, "Recovered unlocks have no invented historical date");
            }
        }
        require(recovered.contains("first_homeward_step") && recovered.contains("coastal_explorer")
            && recovered.contains("hungry_fish") && recovered.contains("golden_catch")
            && recovered.contains("field_observer"), "Eligible achievements recover from real old records");
        require(!recovered.contains("ten_victories") && !recovered.contains("combo_current"),
            "Unrecorded wins and combo history are not inferred");

        RunRecords.record(legacy.save, 1, true, 1800, 90000);
        ProfileStatistics.recordCompletedRun(legacy, 1, true, 1800, 90000, 110, 25, 2);
        List<AchievementManager.Unlock> unlocked = AchievementManager.evaluate(legacy, ProfileStatistics.snapshot(legacy), true);
        Set<String> ids = new HashSet<>();
        for (AchievementManager.Unlock unlock : unlocked) ids.add(unlock.id);
        require(ids.size() == 2 && ids.contains("quick_fins") && ids.contains("combo_current"),
            "A new run reports exactly its newly earned speed/combo achievements");
        require(AchievementManager.evaluate(legacy, ProfileStatistics.snapshot(legacy), true).isEmpty(),
            "Re-evaluating never repeats an unlock toast");
        legacy.save.putInteger("highestCleared", 0).flush();
        require(AchievementManager.unlockedCount(legacy) == recovered.size() + 2,
            "New Game cannot erase permanent achievements");
        require(ProfileStatistics.snapshot(legacy).furthestCleared >= 4,
            "Historical map milestones survive campaign reset");
        Profile unrelated = new Profile("test-unrelated", "AnotherCaptain");
        require(AchievementManager.unlockedCount(unrelated) == 0, "Achievements do not leak to another player");
    }

    private static void checkpointSurvivesProcessRestart() throws Exception {
        Profile profile = new Profile("test-interrupted", "Interrupted");
        ProfileStatistics.trackSession(profile, 3, 5000, 80, 4, 0);
        ProfileStatistics.flush(profile);
        // Emulate an application restart: preferences retain only flushed bytes; the singleton cache is new.
        for (MemoryPreferences prefs : stores.values()) prefs.reloadFromDisk();
        Field field = ProfileStatistics.class.getDeclaredField("states");
        field.setAccessible(true);
        ((Map<?, ?>) field.get(null)).clear();
        Profile reloaded = new Profile("test-interrupted", "Interrupted");
        ProfileStatistics.Snapshot recovered = ProfileStatistics.snapshot(reloaded);
        require(recovered.playTimeMs == 5000 && recovered.earnedScore == 80,
            "The last flushed checkpoint survives a process restart");
        require(recovered.abandonedRuns == 1 && recovered.completedRuns == 0 && !recovered.activeSession,
            "An interrupted run recovers once as abandoned, never as a win");
        require(ProfileStatistics.snapshot(reloaded).abandonedRuns == 1, "Reading recovery twice is idempotent");
        ProfileStatistics.trackSession(reloaded, 3, 250, 10, 1, 0);
        ProfileStatistics.endSession(reloaded, false);
        ProfileStatistics.Snapshot after = ProfileStatistics.snapshot(reloaded);
        require(after.playTimeMs == 5250 && after.earnedScore == 90 && after.abandonedRuns == 2,
            "A fresh session after restart does not replay the old checkpoint");
    }

    private static void largeCumulativeTotals() {
        Profile profile = new Profile("test-large", "LongJourney");
        ProfileStatistics.recordAbandonedRun(profile, 1, Integer.MAX_VALUE, 1000, 2, 0);
        ProfileStatistics.recordAbandonedRun(profile, 1, Integer.MAX_VALUE, 1000, 2, 0);
        ProfileStatistics.Snapshot stats = ProfileStatistics.snapshot(profile);
        require(stats.earnedScore == 2L * Integer.MAX_VALUE, "Lifetime point totals do not overflow a 32-bit integer");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static final class MemoryPreferences implements Preferences {
        private final Map<String, Object> values = new HashMap<>(), disk = new HashMap<>();
        int flushes;
        void reloadFromDisk() { values.clear(); values.putAll(disk); }
        @Override public Preferences putBoolean(String k, boolean v) { values.put(k, v); return this; }
        @Override public Preferences putInteger(String k, int v) { values.put(k, v); return this; }
        @Override public Preferences putLong(String k, long v) { values.put(k, v); return this; }
        @Override public Preferences putFloat(String k, float v) { values.put(k, v); return this; }
        @Override public Preferences putString(String k, String v) { values.put(k, v); return this; }
        @Override public Preferences put(Map<String, ?> v) { values.putAll(v); return this; }
        @Override public boolean getBoolean(String k) { return getBoolean(k, false); }
        @Override public int getInteger(String k) { return getInteger(k, 0); }
        @Override public long getLong(String k) { return getLong(k, 0L); }
        @Override public float getFloat(String k) { return getFloat(k, 0f); }
        @Override public String getString(String k) { return getString(k, ""); }
        @Override public boolean getBoolean(String k, boolean d) { Object v = values.get(k); return v instanceof Boolean ? (Boolean) v : d; }
        @Override public int getInteger(String k, int d) { Object v = values.get(k); return v instanceof Number ? ((Number) v).intValue() : d; }
        @Override public long getLong(String k, long d) { Object v = values.get(k); return v instanceof Number ? ((Number) v).longValue() : d; }
        @Override public float getFloat(String k, float d) { Object v = values.get(k); return v instanceof Number ? ((Number) v).floatValue() : d; }
        @Override public String getString(String k, String d) { Object v = values.get(k); return v instanceof String ? (String) v : d; }
        @Override public Map<String, ?> get() { return Collections.unmodifiableMap(values); }
        @Override public boolean contains(String k) { return values.containsKey(k); }
        @Override public void clear() { values.clear(); }
        @Override public void remove(String k) { values.remove(k); }
        @Override public void flush() { disk.clear(); disk.putAll(values); flushes++; }
    }
}

package io.TranHoaiNam.managers;

import com.badlogic.gdx.Preferences;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Permanent achievements per profile; existing records can recover eligible unlocks. */
public final class AchievementManager {
    private static final String PREFIX = "achievement_v1_";
    private static final int CLEARED = 0, WINS = 1, PREY = 2, RARE = 3,
        RARE_KINDS = 4, DISCOVERED = 5, QUICK = 6, COMBO = 7;

    public static final class Entry {
        public final String id, title, description;
        public final long goal;
        /** Stable icon index; the UI draws each badge from pixel primitives. */
        public final int icon;
        private final int metric;
        private Entry(String id, String title, String description, long goal, int metric, int icon) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.goal = goal;
            this.metric = metric;
            this.icon = icon;
        }
    }

    public static final class Progress {
        public final Entry entry;
        public final long current, goal, unlockedAt;
        public final boolean unlocked, recovered;
        private Progress(Entry entry, long value, Preferences save) {
            this.entry = entry;
            goal = entry.goal;
            unlocked = save.getBoolean(PREFIX + entry.id, false);
            recovered = save.getBoolean(PREFIX + entry.id + "_recovered", false);
            unlockedAt = Math.max(0, save.getLong(PREFIX + entry.id + "_at", 0L));
            current = unlocked ? Math.max(goal, value) : Math.max(0, value);
        }
        public float fraction() { return goal <= 0 ? 1f : Math.min(1f, (float) current / goal); }
    }

    public static final class Unlock {
        public final Entry entry;
        public final String id, title, description;
        public final long unlockedAt;
        private Unlock(Entry entry, long time) {
            this.entry = entry;
            id = entry.id;
            title = entry.title;
            description = entry.description;
            unlockedAt = time;
        }
    }

    private static final List<Entry> ENTRIES = Collections.unmodifiableList(Arrays.asList(
        new Entry("first_homeward_step", "First Steps", "Complete Map 1 and begin the journey home.", 1, CLEARED, 0),
        new Entry("coastal_explorer", "Coastal Explorer", "Complete Map 4 and cross the midnight coast.", 4, CLEARED, 1),
        new Entry("tunnel_survivor", "Tunnel Survivor", "Complete Map 7 and escape the endless tunnel.", 7, CLEARED, 2),
        new Entry("ten_victories", "Seasoned Swimmer", "Win 10 recorded runs across any maps.", 10, WINS, 3),
        new Entry("hungry_fish", "Hungry Fish", "Eat 100 prey recorded in your field journal.", 100, PREY, 4),
        new Entry("ocean_appetite", "Ocean Appetite", "Eat 1,000 prey recorded in your field journal.", 1000, PREY, 5),
        new Entry("golden_catch", "Golden Catch", "Catch a golden fish, shrimp or seahorse.", 1, RARE, 6),
        new Entry("rare_collector", "Rare Collector", "Catch all three kinds of golden rare prey.", 3, RARE_KINDS, 7),
        new Entry("field_observer", "Field Observer", "Discover 10 creatures in your field journal.", 10, DISCOVERED, 8),
        new Entry("marine_naturalist", "Marine Naturalist", "Discover 20 creatures in your field journal.", 20, DISCOVERED, 9),
        new Entry("quick_fins", "Quick Fins", "Win any map in two minutes or less.", 1, QUICK, 10),
        new Entry("combo_current", "Combo Current", "Earn 25 combo rewards in one completed run.", 25, COMBO, 11)
    ));

    private AchievementManager() {}

    public static List<Entry> entries() { return ENTRIES; }

    public static List<Progress> progress(Profile profile, ProfileStatistics.Snapshot stats) {
        if (profile == null) return Collections.emptyList();
        List<Progress> result = new ArrayList<>(ENTRIES.size());
        for (Entry entry : ENTRIES) result.add(new Progress(entry, value(entry, stats), profile.save));
        return Collections.unmodifiableList(result);
    }

    public static int unlockedCount(Profile profile) {
        if (profile == null) return 0;
        int count = 0;
        for (Entry entry : ENTRIES) if (profile.save.getBoolean(PREFIX + entry.id, false)) count++;
        return count;
    }

    /**
     * Call once with announce=false when selecting a profile to recover prior records silently.
     * Later calls return only newly unlocked entries; callers can queue these for a HUD toast.
     * Recovered historical achievements have no invented unlock date (timestamp zero).
     */
    public static List<Unlock> evaluate(Profile profile, ProfileStatistics.Snapshot stats, boolean announce) {
        if (profile == null || stats == null) return Collections.emptyList();
        Preferences save = profile.save;
        boolean initialized = save.getInteger(PREFIX + "schema", 0) >= 1;
        boolean dirty = !initialized;
        List<Unlock> unlocked = new ArrayList<>();
        for (Entry entry : ENTRIES) {
            if (save.getBoolean(PREFIX + entry.id, false) || value(entry, stats) < entry.goal) continue;
            // Combo history did not exist before this version, so it is never described as recovered.
            boolean recovered = !initialized && entry.metric != COMBO;
            long at = recovered ? 0L : System.currentTimeMillis();
            save.putBoolean(PREFIX + entry.id, true);
            save.putBoolean(PREFIX + entry.id + "_recovered", recovered);
            save.putLong(PREFIX + entry.id + "_at", at);
            dirty = true;
            if (announce && initialized) unlocked.add(new Unlock(entry, at));
        }
        if (dirty) {
            save.putInteger(PREFIX + "schema", 1);
            save.flush();
        }
        return Collections.unmodifiableList(unlocked);
    }

    private static long value(Entry entry, ProfileStatistics.Snapshot stats) {
        if (stats == null) return 0;
        switch (entry.metric) {
            case CLEARED: return stats.furthestCleared;
            case WINS: return stats.wins;
            case PREY: return stats.journalPrey;
            case RARE: return stats.rarePrey;
            case RARE_KINDS: return stats.rareKindsEaten;
            case DISCOVERED: return stats.discovered;
            case QUICK: return stats.fastestWinMs > 0 && stats.fastestWinMs <= 120_000 ? 1 : 0;
            case COMBO: return stats.maxCompletedCombos;
            default: return 0;
        }
    }
}

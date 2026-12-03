package io.TranHoaiNam.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import io.TranHoaiNam.journal.CreatureCatalog;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import java.util.HashMap;
import java.util.Map;

/**
 * Statistics belong to a profile UUID. Existing score and journal keys remain untouched.
 * Session samples are cumulative. Score changes retain their sign, including penalties;
 * totals therefore represent the final/current score of each tracked run, not gross rewards.
 * Active time comes from the gameplay clock supplied by the caller, never wall-clock time.
 */
public final class ProfileStatistics {
    private static final String PREFIX = "stats_v1_";
    private static final int MAP_COUNT = 7;
    private static final long FLUSH_INTERVAL_NS = 5_000_000_000L;
    private static final Map<String, RuntimeState> states = new HashMap<>();

    private ProfileStatistics() {}

    private static final class Session {
        int map, elapsedMs, score, prey, combos;
        Session(int map) { this.map = map; }
    }

    private static final class RuntimeState {
        final Preferences save;
        final long startedAt;
        final long[] mapTime = new long[MAP_COUNT];
        final long[] mapScore = new long[MAP_COUNT];
        long playTimeMs, earnedScore, prey, combos, sessions, completed, abandoned;
        long maxCompletedCombos;
        int furthestCleared;
        long lastFlush = System.nanoTime();
        boolean dirty;
        Session session;

        RuntimeState(Profile profile) {
            save = profile.save;
            startedAt = save.getLong(PREFIX + "startedAt", 0L) > 0
                ? save.getLong(PREFIX + "startedAt", 0L) : System.currentTimeMillis();
            playTimeMs = nonnegative(save.getLong(PREFIX + "playTimeMs", 0L));
            earnedScore = nonnegative(save.getLong(PREFIX + "earnedScore", 0L));
            prey = nonnegative(save.getLong(PREFIX + "prey", 0L));
            combos = nonnegative(save.getLong(PREFIX + "combos", 0L));
            sessions = nonnegative(save.getLong(PREFIX + "sessions", 0L));
            completed = nonnegative(save.getLong(PREFIX + "completed", 0L));
            abandoned = nonnegative(save.getLong(PREFIX + "abandoned", 0L));
            maxCompletedCombos = nonnegative(save.getLong(PREFIX + "maxCompletedCombos", 0L));
            furthestCleared = clampMap(save.getInteger(PREFIX + "furthestCleared", 0));
            for (int i = 0; i < MAP_COUNT; i++) {
                mapTime[i] = nonnegative(save.getLong(PREFIX + "time_" + (i + 1), 0L));
                mapScore[i] = nonnegative(save.getLong(PREFIX + "score_" + (i + 1), 0L));
            }
            // The game cannot resume an in-progress run after a process restart.
            // Its last checkpoint already contributes to totals; count it once as abandoned.
            if (save.getBoolean(PREFIX + "active", false)) {
                abandoned = add(abandoned, 1);
                dirty = true;
            }
            if (save.getInteger(PREFIX + "schema", 0) != 1) dirty = true;
            if (dirty) flush(this);
        }
    }

    public static final class MapStats {
        public final int map, bestScore, fastestMs, completedRuns, wins, losses;
        public final long trackedTimeMs, trackedScore;
        private MapStats(int map, Preferences save, RuntimeState state) {
            this.map = map;
            bestScore = RunRecords.best(save, map);
            fastestMs = RunRecords.fastest(save, map);
            completedRuns = RunRecords.attempts(save, map);
            wins = RunRecords.wins(save, map);
            losses = Math.max(0, completedRuns - wins);
            trackedTimeMs = state.mapTime[map - 1];
            trackedScore = state.mapScore[map - 1];
        }
    }

    /** A read model; completed/win counts come from RunRecords and are never added twice. */
    public static final class Snapshot {
        public final String profileId, profileName;
        public final long trackingStartedAt, playTimeMs, earnedScore, trackedPrey, comboRewards;
        public final long trackedSessions, trackedCompletedRuns, abandonedRuns, maxCompletedCombos;
        public final long completedRuns, wins, losses, totalMapRecords, journalPrey, rarePrey;
        public final int currentMap, campaignCleared, furthestCleared, bestScore, fastestWinMs;
        public final int discovered, catalogSize, rareKindsEaten;
        public final long goldenFish, goldenShrimp, goldenSeahorse;
        public final boolean activeSession;
        public final MapStats[] maps;

        private Snapshot(Profile profile, RuntimeState state) {
            profileId = profile.id;
            profileName = profile.name;
            trackingStartedAt = state.startedAt;
            playTimeMs = state.playTimeMs;
            earnedScore = state.earnedScore;
            trackedPrey = state.prey;
            comboRewards = state.combos;
            trackedSessions = state.sessions;
            trackedCompletedRuns = state.completed;
            abandonedRuns = state.abandoned;
            maxCompletedCombos = state.maxCompletedCombos;
            activeSession = state.session != null;
            currentMap = profile.level();
            campaignCleared = clampMap(profile.save.getInteger("highestCleared", 0));
            long finished = 0, won = 0, lost = 0;
            int best = Math.max(0, profile.save.getInteger("bestScore", 0)), fastest = 0;
            int knownCleared = Math.max(campaignCleared, state.furthestCleared);
            for (int map = 1; map <= 20; map++) {
                int mapFinished = RunRecords.attempts(profile.save, map);
                int mapWins = RunRecords.wins(profile.save, map);
                int mapBest = RunRecords.best(profile.save, map);
                int mapFastest = RunRecords.fastest(profile.save, map);
                finished = add(finished, mapFinished);
                won = add(won, mapWins);
                lost = add(lost, Math.max(0, mapFinished - mapWins));
                best = Math.max(best, mapBest);
                if (mapFastest > 0 && (fastest == 0 || mapFastest < fastest)) fastest = mapFastest;
                if (mapWins > 0 || mapBest > 0) knownCleared = Math.max(knownCleared, map);
            }
            completedRuns = finished;
            wins = won;
            losses = lost;
            bestScore = best;
            fastestWinMs = fastest;
            totalMapRecords = RunRecords.total(profile.save);
            furthestCleared = knownCleared;
            if (knownCleared > state.furthestCleared) {
                state.furthestCleared = knownCleared;
                state.dirty = true;
            }
            Preferences journal = Gdx.app.getPreferences("WBH_Journal_" + profile.id);
            int known = 0;
            long eaten = 0;
            for (CreatureCatalog.Entry entry : CreatureCatalog.all()) {
                if (journal.getInteger("first_" + entry.id, 0) > 0) known++;
                eaten = add(eaten, Math.max(0, journal.getInteger("eaten_" + entry.id, 0)));
            }
            discovered = known;
            catalogSize = CreatureCatalog.all().size();
            journalPrey = eaten;
            goldenFish = Math.max(0, journal.getInteger("eaten_golden_fish", 0));
            goldenShrimp = Math.max(0, journal.getInteger("eaten_golden_shrimp", 0));
            goldenSeahorse = Math.max(0, journal.getInteger("eaten_golden_seahorse", 0));
            rarePrey = add(add(goldenFish, goldenShrimp), goldenSeahorse);
            rareKindsEaten = (goldenFish > 0 ? 1 : 0) + (goldenShrimp > 0 ? 1 : 0)
                + (goldenSeahorse > 0 ? 1 : 0);
            maps = new MapStats[MAP_COUNT];
            for (int i = 0; i < maps.length; i++) maps[i] = new MapStats(i + 1, profile.save, state);
        }

        public float winRate() { return completedRuns <= 0 ? 0f : Math.min(1f, (float) wins / completedRuns); }
    }

    private static RuntimeState state(Profile profile) {
        if (profile == null) throw new IllegalArgumentException("A player profile is required.");
        RuntimeState state = states.get(profile.id);
        if (state == null) {
            state = new RuntimeState(profile);
            states.put(profile.id, state);
        }
        return state;
    }

    public static Snapshot snapshot(Profile profile) {
        RuntimeState state = state(profile);
        Snapshot snapshot = new Snapshot(profile, state);
        flushIfDue(state);
        return snapshot;
    }

    /**
     * Call with cumulative values for the current run. Pause time must be excluded by the caller.
     * Restarting a map is detected when elapsed time decreases; changing maps also ends
     * the old run. The caller should explicitly end a run when returning to a menu.
     */
    public static void trackSession(Profile profile, int map, int elapsedMs, int score, int prey, int combos) {
        if (profile == null || map < 1 || map > MAP_COUNT) return;
        RuntimeState state = state(profile);
        elapsedMs = Math.max(0, elapsedMs);
        score = Math.max(0, score);
        prey = Math.max(0, prey);
        combos = Math.max(0, combos);
        Session previous = state.session;
        if (previous != null && (previous.map != map || elapsedMs < previous.elapsedMs)) {
            finish(state, false);
        }
        if (state.session == null) {
            state.session = new Session(map);
            state.sessions = add(state.sessions, 1);
            state.dirty = true;
        }
        Session session = state.session;
        long dt = (long) elapsedMs - session.elapsedMs;
        long points = (long) score - session.score;
        long meals = (long) prey - session.prey;
        long rewards = (long) combos - session.combos;
        if (dt > 0 || points != 0 || meals > 0 || rewards > 0) {
            state.playTimeMs = add(state.playTimeMs, dt);
            state.earnedScore = adjustScore(state.earnedScore, points);
            state.prey = add(state.prey, meals);
            state.combos = add(state.combos, rewards);
            state.mapTime[map - 1] = add(state.mapTime[map - 1], dt);
            state.mapScore[map - 1] = adjustScore(state.mapScore[map - 1], points);
            session.elapsedMs = elapsedMs;
            session.score = score;
            session.prey = prey;
            session.combos = combos;
            state.dirty = true;
        }
        flushIfDue(state);
    }

    /** RunRecords must be recorded separately, exactly once, by Main. */
    public static void recordCompletedRun(Profile profile, int map, boolean won, int score,
                                         int elapsedMs, int prey, int combos, int livesLeft) {
        if (profile == null || map < 1 || map > MAP_COUNT) return;
        finalSample(profile, map, elapsedMs, score, prey, combos);
        RuntimeState state = state(profile);
        if (won) state.furthestCleared = Math.max(state.furthestCleared, map);
        finish(state, true);
        flush(state);
    }

    public static void recordAbandonedRun(Profile profile, int map, int score,
                                         int elapsedMs, int prey, int combos) {
        if (profile == null || map < 1 || map > MAP_COUNT) return;
        finalSample(profile, map, elapsedMs, score, prey, combos);
        endSession(profile, false);
    }

    private static void finalSample(Profile profile, int map, int elapsedMs, int score, int prey, int combos) {
        Session session = state(profile).session;
        // A result screen may use a rounded simulation clock, whereas live tracking uses
        // active elapsed time. A terminal sample cannot turn the same run into a restart.
        if (session != null && session.map == map) {
            elapsedMs = Math.max(elapsedMs, session.elapsedMs);
            prey = Math.max(prey, session.prey);
            combos = Math.max(combos, session.combos);
        }
        trackSession(profile, map, elapsedMs, score, prey, combos);
    }

    /** Idempotent when no session remains. Always flushes the final checkpoint. */
    public static void endSession(Profile profile, boolean completed) {
        if (profile == null) return;
        RuntimeState state = state(profile);
        finish(state, completed);
        flush(state);
    }

    private static void finish(RuntimeState state, boolean completed) {
        if (state.session == null) return;
        if (completed) {
            state.completed = add(state.completed, 1);
            state.maxCompletedCombos = Math.max(state.maxCompletedCombos, state.session.combos);
        } else {
            state.abandoned = add(state.abandoned, 1);
        }
        state.session = null;
        state.dirty = true;
    }

    /** Useful for pause/background checkpoints without ending the current run. */
    public static void flush(Profile profile) {
        if (profile != null) flush(state(profile));
    }

    private static void flushIfDue(RuntimeState state) {
        if (state.dirty && System.nanoTime() - state.lastFlush >= FLUSH_INTERVAL_NS) flush(state);
    }

    private static void flush(RuntimeState state) {
        if (!state.dirty) return;
        Preferences p = state.save;
        p.putInteger(PREFIX + "schema", 1);
        p.putLong(PREFIX + "startedAt", state.startedAt);
        p.putLong(PREFIX + "playTimeMs", state.playTimeMs);
        p.putLong(PREFIX + "earnedScore", state.earnedScore);
        p.putLong(PREFIX + "prey", state.prey);
        p.putLong(PREFIX + "combos", state.combos);
        p.putLong(PREFIX + "sessions", state.sessions);
        p.putLong(PREFIX + "completed", state.completed);
        p.putLong(PREFIX + "abandoned", state.abandoned);
        p.putLong(PREFIX + "maxCompletedCombos", state.maxCompletedCombos);
        p.putInteger(PREFIX + "furthestCleared", state.furthestCleared);
        p.putBoolean(PREFIX + "active", state.session != null);
        for (int i = 0; i < MAP_COUNT; i++) {
            p.putLong(PREFIX + "time_" + (i + 1), state.mapTime[i]);
            p.putLong(PREFIX + "score_" + (i + 1), state.mapScore[i]);
        }
        p.flush();
        state.dirty = false;
        state.lastFlush = System.nanoTime();
    }

    private static int clampMap(int value) { return Math.max(0, Math.min(20, value)); }
    private static long nonnegative(long value) { return Math.max(0L, value); }
    private static long adjustScore(long total, long change) {
        return change >= 0 ? add(total, change) : Math.max(0L, total + change);
    }
    private static long add(long a, long b) {
        b = Math.max(0L, b);
        return Long.MAX_VALUE - a < b ? Long.MAX_VALUE : a + b;
    }
}

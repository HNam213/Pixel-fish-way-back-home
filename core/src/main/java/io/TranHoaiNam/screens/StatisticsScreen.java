package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import io.TranHoaiNam.managers.ProfileStatistics;
import io.TranHoaiNam.managers.RunRecords;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Profile statistics share the approved ocean UI, without changing the Choose User screen. */
public final class StatisticsScreen extends ScreenAdapter {
    private static final Color MUTED = new Color(.69f, .85f, .90f, 1f);
    private static final Color ROW_A = new Color(.025f, .13f, .22f, .70f);
    private static final Color ROW_B = new Color(.07f, .29f, .36f, .53f);
    private static final String[] MAP_NAMES = {"Shallow Reef", "Tropical Lagoon", "Fishing Village",
        "Midnight Coast", "Coral Paradise", "Twilight Reef", "Endless Tunnel"};
    private final Main game;
    private final OceanUi ui = new OceanUi();
    private final MenuArt art = new MenuArt("menu.png");
    private final MenuFishSchools fish = new MenuFishSchools();
    private final SpriteBatch batch = new SpriteBatch();
    private final FitViewport viewport = new FitViewport(1280, 720);
    private final Vector2 mouse = new Vector2();
    private final Rectangle panel = r(78, 145, 1124, 541);
    private final Rectangle overview = r(350, 237, 275, 43);
    private final Rectangle maps = r(655, 237, 275, 43);
    private final Rectangle back = r(506, 626, 268, 48);
    private final String[] cardTitles = {"ACTIVE PLAY TIME", "RECORDED SCORE", "PREY EATEN",
        "RECORDED RUNS", "DISCOVERIES", "COMBO REWARDS"};
    private final String[] cardValues = new String[6], cardNotes = new String[6];
    private final String[][] mapValues = new String[7][5];
    private ProfileStatistics.Snapshot stats;
    private String subtitle = "", period = "", campaign = "", runNote = "";
    private float time;
    private int tab;

    public StatisticsScreen(Main game) {
        this.game = game;
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        refresh();
    }

    private void refresh() {
        Profile profile = game.activeProfile();
        if (profile == null) return;
        stats = ProfileStatistics.snapshot(profile);
        subtitle = "YOUR JOURNEY - " + profile.name;
        period = "Time, score and combo totals tracked since "
            + new SimpleDateFormat("dd MMM yyyy", Locale.ROOT).format(new Date(stats.trackingStartedAt)) + ".";
        cardValues[0] = duration(stats.playTimeMs);
        cardNotes[0] = "Paused time is excluded";
        cardValues[1] = number(stats.earnedScore);
        cardNotes[1] = "Final/current scores of tracked runs";
        cardValues[2] = number(stats.journalPrey);
        cardNotes[2] = number(stats.rarePrey) + " rare prey caught";
        cardValues[3] = number(stats.completedRuns);
        cardNotes[3] = number(stats.wins) + " wins / " + number(stats.losses) + " losses"
            + (stats.completedRuns > 0 ? "  (" + Math.round(stats.winRate() * 100f) + "%)" : "");
        cardValues[4] = stats.discovered + " / " + stats.catalogSize;
        cardNotes[4] = stats.rareKindsEaten + " / 3 rare kinds caught";
        cardValues[5] = number(stats.comboRewards);
        cardNotes[5] = "Best completed run: " + number(stats.maxCompletedCombos);
        campaign = "CAMPAIGN: MAP " + stats.currentMap + " / 20"
            + "     |     BEST WINNING SCORE: " + number(stats.bestScore)
            + "     |     MAP RECORD TOTAL: " + number(stats.totalMapRecords);
        runNote = "Tracked sessions: " + number(stats.trackedSessions)
            + "     Completed: " + number(stats.trackedCompletedRuns)
            + "     Abandoned: " + number(stats.abandonedRuns);
        for (int i = 0; i < stats.maps.length; i++) {
            ProfileStatistics.MapStats map = stats.maps[i];
            mapValues[i][0] = map.map + ". " + MAP_NAMES[i];
            mapValues[i][1] = map.bestScore > 0 ? number(map.bestScore) : "--";
            mapValues[i][2] = map.fastestMs > 0 ? RunRecords.time(map.fastestMs) : "--";
            mapValues[i][3] = map.wins + " / " + map.completedRuns;
            mapValues[i][4] = duration(map.trackedTimeMs);
        }
    }

    @Override public void show() { game.setCursorHidden(false); }

    @Override public void render(float delta) {
        if (stats == null) { game.openProfiles(); return; }
        time += Math.min(delta, .05f);
        float dy = OceanUi.bob(time);
        fish.update(delta);
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
            || (click && OceanUi.hit(back, mouse, dy))) {
            game.playMenuBubbleSound(); game.openMenu(); return;
        }
        if (click && OceanUi.hit(overview, mouse, dy)) { tab = 0; game.playMenuBubbleSound(); }
        if (click && OceanUi.hit(maps, mouse, dy)) { tab = 1; game.playMenuBubbleSound(); }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) tab = 0;
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) tab = 1;

        Gdx.gl.glClearColor(0, .06f, .13f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply(); batch.setProjectionMatrix(viewport.getCamera().combined); batch.begin();
        art.background(batch); fish.draw(batch); ui.logo(batch, 640, 2, 355);
        ui.panel(batch, "choose_panel", panel, dy, time);
        ui.heading(batch, "STATISTICS", 153 + dy, 580);
        ui.label(batch, subtitle, 640, 210 + dy, 24, OceanUi.CREAM, 940);
        ui.button(batch, overview, "OVERVIEW", tab == 0 ? "gold" : "blue", true, mouse, dy);
        ui.button(batch, maps, "MAP RECORDS", tab == 1 ? "gold" : "blue", true, mouse, dy);
        if (tab == 0) drawOverview(dy); else drawMaps(dy);
        ui.label(batch, period, 640, 600 + dy, 16, MUTED, 1010);
        ui.button(batch, back, "BACK", "blue", true, mouse, dy);
        batch.end();
    }

    private void drawOverview(float dy) {
        for (int i = 0; i < cardTitles.length; i++) {
            float x = 136 + (i % 3) * 342, y = 303 + (i / 3) * 118;
            ui.image(batch, "audio_panel", r(x, y, 324, 104), dy);
            ui.label(batch, cardTitles[i], x + 162, y + 21 + dy, 17, MUTED, 290);
            ui.label(batch, cardValues[i], x + 162, y + 54 + dy, 32, OceanUi.CREAM, 282);
            ui.label(batch, cardNotes[i], x + 162, y + 84 + dy, 15, OceanUi.WHITE, 292);
        }
        ui.label(batch, campaign, 640, 550 + dy, 17, OceanUi.CREAM, 1020);
        ui.label(batch, runNote, 640, 577 + dy, 16, MUTED, 1000);
    }

    private void drawMaps(float dy) {
        ui.image(batch, "audio_panel", r(128, 299, 1024, 278), dy);
        float[] columns = {310, 590, 760, 900, 1066};
        String[] headings = {"MAP", "BEST SCORE", "FASTEST WIN", "WINS / RUNS", "PLAY TIME"};
        for (int i = 0; i < columns.length; i++)
            ui.label(batch, headings[i], columns[i], 320 + dy, 16, OceanUi.CREAM, i == 0 ? 300 : 146);
        for (int row = 0; row < mapValues.length; row++) {
            float y = 339 + row * 32;
            art.rect(batch, 145, 720 - y - 31 - dy, 990, 31, row % 2 == 0 ? ROW_A : ROW_B);
            for (int column = 0; column < columns.length; column++)
                ui.label(batch, mapValues[row][column], columns[column], y + 15 + dy, 18,
                    column == 1 ? OceanUi.CREAM : OceanUi.WHITE, column == 0 ? 300 : 145);
        }
        ui.label(batch, "Records count completed runs. Fastest times and best scores require a win.",
            640, 583 + dy, 15, MUTED, 1000);
    }

    static String number(long value) { return String.format(Locale.ROOT, "%,d", Math.max(0, value)); }

    static String duration(long milliseconds) {
        long seconds = Math.max(0, milliseconds) / 1000, minutes = seconds / 60;
        if (minutes >= 60) return (minutes / 60) + "h " + (minutes % 60) + "m";
        return minutes + "m " + String.format(Locale.ROOT, "%02d", seconds % 60) + "s";
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void dispose() { fish.dispose(); art.dispose(); ui.dispose(); batch.dispose(); }
}

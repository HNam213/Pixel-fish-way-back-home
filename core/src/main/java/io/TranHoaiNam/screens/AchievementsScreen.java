package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.managers.AchievementManager;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import io.TranHoaiNam.managers.ProfileStatistics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Twelve independently drawn pixel badges, with persistent progress per player. */
public final class AchievementsScreen extends ScreenAdapter {
    private static final int PAGE_SIZE = 6;
    private static final Color MUTED = new Color(.68f, .84f, .88f, 1f);
    private static final Color GOLD = new Color(1f, .80f, .28f, 1f);
    private static final Color TRACK = new Color(.018f, .08f, .14f, .94f);
    private static final Color PROGRESS = new Color(.19f, .74f, .84f, 1f);
    private final Main game;
    private final OceanUi ui = new OceanUi();
    private final MenuArt art = new MenuArt("menu.png");
    private final MenuFishSchools fish = new MenuFishSchools();
    private final SpriteBatch batch = new SpriteBatch();
    private final FitViewport viewport = new FitViewport(1280, 720);
    private final Vector2 mouse = new Vector2();
    private final Rectangle panel = r(78, 145, 1124, 541);
    private final Rectangle previous = r(199, 626, 235, 48), back = r(502, 626, 276, 48),
        next = r(846, 626, 235, 48);
    private final Texture[] badges = new Texture[12];
    private final List<String[]> descriptions = new ArrayList<>();
    private List<AchievementManager.Progress> progress = Collections.emptyList();
    private ProfileStatistics.Snapshot stats;
    private String subtitle = "";
    private int page;
    private float time;

    public AchievementsScreen(Main game) {
        this.game = game;
        for (int i = 0; i < badges.length; i++) badges[i] = makeBadge(i);
        for (AchievementManager.Entry entry : AchievementManager.entries()) descriptions.add(wrap(entry.description, 29));
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        refresh();
    }

    private void refresh() {
        Profile profile = game.activeProfile();
        if (profile == null) return;
        stats = ProfileStatistics.snapshot(profile);
        AchievementManager.evaluate(profile, stats, false);
        progress = AchievementManager.progress(profile, stats);
        subtitle = profile.name + "  -  " + AchievementManager.unlockedCount(profile)
            + " / " + progress.size() + " UNLOCKED";
    }

    @Override public void show() { game.setCursorHidden(false); }

    @Override public void render(float delta) {
        if (stats == null) { game.openProfiles(); return; }
        time += Math.min(delta, .05f);
        float dy = OceanUi.bob(time);
        fish.update(delta);
        mouse.set(Gdx.input.getX(), Gdx.input.getY()); viewport.unproject(mouse);
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        int pageCount = Math.max(1, (progress.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
            || (click && OceanUi.hit(back, mouse, dy))) {
            game.playMenuBubbleSound(); game.openMenu(); return;
        }
        if (page > 0 && (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)
            || (click && OceanUi.hit(previous, mouse, dy)))) { page--; game.playMenuBubbleSound(); }
        if (page < pageCount - 1 && (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)
            || (click && OceanUi.hit(next, mouse, dy)))) { page++; game.playMenuBubbleSound(); }

        Gdx.gl.glClearColor(0, .06f, .13f, 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply(); batch.setProjectionMatrix(viewport.getCamera().combined); batch.begin();
        art.background(batch); fish.draw(batch); ui.logo(batch, 640, 2, 355);
        ui.panel(batch, "choose_panel", panel, dy, time);
        ui.heading(batch, "ACHIEVEMENTS", 153 + dy, 720);
        ui.label(batch, subtitle, 640, 210 + dy, 23, OceanUi.CREAM, 940);
        for (int i = 0; i < PAGE_SIZE; i++) {
            int index = page * PAGE_SIZE + i;
            if (index >= progress.size()) break;
            drawCard(index, 131 + (i % 3) * 344, 247 + (i / 3) * 164, dy);
        }
        ui.label(batch, "PAGE " + (page + 1) + " / " + pageCount + "  -  Progress belongs to this player",
            640, 590 + dy, 17, MUTED, 980);
        ui.label(batch, "Existing map records and journal discoveries count toward eligible achievements.",
            640, 611 + dy, 14, MUTED, 1000);
        ui.button(batch, previous, "PREVIOUS", "blue", page > 0, mouse, dy);
        ui.button(batch, back, "BACK", "blue", true, mouse, dy);
        ui.button(batch, next, "NEXT", "blue", page < pageCount - 1, mouse, dy);
        batch.end();
    }

    private void drawCard(int index, float x, float y, float dy) {
        AchievementManager.Progress state = progress.get(index);
        AchievementManager.Entry entry = state.entry;
        ui.image(batch, state.unlocked ? "card_selected" : "card_normal", r(x, y, 330, 150), dy);
        if (state.unlocked) batch.setColor(Color.WHITE); else batch.setColor(.48f, .65f, .70f, .88f);
        batch.draw(badges[entry.icon], Math.round(x + 15), Math.round(720 - y - dy - 91), 64, 64);
        batch.setColor(Color.WHITE);
        ui.label(batch, entry.title, x + 207, y + 23 + dy, 21,
            state.unlocked ? OceanUi.CREAM : OceanUi.WHITE, 224);
        String[] lines = descriptions.get(index);
        for (int line = 0; line < lines.length; line++)
            ui.label(batch, lines[line], x + 207, y + 47 + line * 16 + dy, 15, MUTED, 224);
        ui.label(batch, state.unlocked ? "UNLOCKED" : "IN PROGRESS", x + 165, y + 99 + dy, 14,
            state.unlocked ? GOLD : MUTED, 290);
        art.rect(batch, Math.round(x + 20), Math.round(720 - y - dy - 119), 290, 8, TRACK);
        if (state.fraction() > 0f) art.rect(batch, Math.round(x + 20), Math.round(720 - y - dy - 119),
            Math.round(290 * state.fraction()), 8, state.unlocked ? GOLD : PROGRESS);
        String detail = StatisticsScreen.number(Math.min(state.current, state.goal)) + " / "
            + StatisticsScreen.number(state.goal);
        if ("quick_fins".equals(entry.id) && !state.unlocked)
            detail = stats.fastestWinMs > 0 ? "Best: " + io.TranHoaiNam.managers.RunRecords.time(stats.fastestWinMs)
                + "  |  Goal: 2:00" : "Goal: win within 2:00";
        ui.label(batch, detail, x + 165, y + 135 + dy, 15, OceanUi.WHITE, 292);
    }

    private static String[] wrap(String text, int maxCharacters) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && line.length() + word.length() + 1 > maxCharacters) {
                lines.add(line.toString()); line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines.toArray(new String[0]);
    }

    /** Each badge has its own small pixel drawing; no concept image is cropped or sampled. */
    private static Texture makeBadge(int icon) {
        Pixmap p = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        p.setColor(0x00000000); p.fill();
        p.setColor(0x0c233bff); p.fillRectangle(5, 0, 22, 32); p.fillRectangle(0, 5, 32, 22);
        p.setColor(0xe8ad4fff); p.fillRectangle(5, 2, 22, 28); p.fillRectangle(2, 5, 28, 22);
        p.setColor(0xffe5a1ff); p.fillRectangle(6, 2, 20, 2); p.fillRectangle(2, 6, 2, 19);
        p.setColor(0x226579ff); p.fillRectangle(6, 5, 20, 22); p.fillRectangle(5, 6, 22, 20);
        p.setColor(0x174456ff); p.fillRectangle(7, 7, 18, 18);
        switch (icon) {
            case 0: // Blue fish with a homeward trail.
                fish(p, 11, 12, 0x63d8ffff); rect(p, 6, 12, 3, 2, 0xf8dd85ff);
                rect(p, 5, 17, 4, 2, 0xf8dd85ff); break;
            case 1: // Four-point compass.
                rect(p, 15, 7, 2, 18, 0xe9f7eaff); rect(p, 7, 15, 18, 2, 0xe9f7eaff);
                diamond(p, 16, 11, 4, 0xffb667ff); diamond(p, 16, 20, 3, 0x5cdbedff);
                diamond(p, 16, 16, 2, 0xfff0b1ff); break;
            case 2: // Tunnel arch and a fish escaping its mouth.
                rect(p, 9, 8, 15, 18, 0xcb8754ff); rect(p, 12, 6, 9, 3, 0xf3cf83ff);
                rect(p, 12, 11, 9, 15, 0x071b2cff); rect(p, 10, 12, 2, 3, 0xffdf91ff);
                rect(p, 22, 18, 2, 3, 0xffdf91ff); fish(p, 11, 17, 0xfb8466ff); break;
            case 3: // Trophy.
                rect(p, 10, 8, 12, 9, 0xffdf7aff); rect(p, 12, 17, 8, 3, 0xe4a44bff);
                rect(p, 15, 19, 2, 5, 0xffdf7aff); rect(p, 10, 24, 12, 2, 0xffe6a1ff);
                rect(p, 7, 9, 3, 6, 0xffc45eff); rect(p, 22, 9, 3, 6, 0xffc45eff);
                rect(p, 9, 14, 3, 3, 0xffc45eff); rect(p, 20, 14, 3, 3, 0xffc45eff); break;
            case 4: // Hungry fish and bite-sized prey.
                fish(p, 7, 13, 0x7ae2b9ff); rect(p, 20, 15, 3, 3, 0x174456ff);
                rect(p, 24, 15, 3, 3, 0xffd87dff); rect(p, 21, 9, 2, 2, 0xffd87dff); break;
            case 5: // Large fish with a full belly.
                rect(p, 9, 12, 15, 10, 0x83b7ffff); rect(p, 12, 9, 9, 3, 0x83b7ffff);
                rect(p, 6, 13, 4, 8, 0x83b7ffff); rect(p, 12, 21, 9, 3, 0xcee6ffff);
                rect(p, 21, 13, 2, 2, 0x102c45ff); rect(p, 17, 18, 7, 2, 0x102c45ff); break;
            case 6: // Golden star.
                rect(p, 14, 7, 4, 18, 0xffd76aff); rect(p, 7, 14, 18, 4, 0xffd76aff);
                diamond(p, 16, 16, 7, 0xffd76aff); rect(p, 13, 11, 3, 5, 0xfff1b2ff);
                rect(p, 22, 8, 2, 2, 0xeaffffff); break;
            case 7: // Three different rare gems.
                diamond(p, 10, 18, 4, 0xffcd68ff); diamond(p, 21, 18, 4, 0xff946eff);
                diamond(p, 16, 10, 4, 0xffecadff); rect(p, 9, 16, 2, 2, 0xfff4caff);
                rect(p, 20, 16, 2, 2, 0xffdfb9ff); break;
            case 8: // Magnifying glass.
                p.setColor(0xf8e7aeff); p.fillCircle(14, 13, 7);
                p.setColor(0x68d6e8ff); p.fillCircle(14, 13, 4);
                rect(p, 18, 18, 3, 3, 0xf8e7aeff); rect(p, 20, 20, 3, 3, 0xe7ad65ff);
                rect(p, 22, 22, 3, 3, 0xe7ad65ff); rect(p, 12, 10, 2, 2, 0xeaffffff); break;
            case 9: // Open field notebook.
                rect(p, 6, 10, 20, 15, 0x55bbbdff); rect(p, 7, 8, 8, 14, 0xffe9b1ff);
                rect(p, 17, 8, 8, 14, 0xfff1ceff); rect(p, 15, 9, 2, 16, 0xd29959ff);
                for (int y = 11; y <= 18; y += 3) { rect(p, 9, y, 4, 1, 0xb08554ff); rect(p, 19, y, 4, 1, 0xb08554ff); }
                break;
            case 10: // Lightning fin.
                rect(p, 16, 6, 6, 5, 0xffed98ff); rect(p, 13, 10, 7, 5, 0xffdc6dff);
                rect(p, 10, 14, 13, 4, 0xffdc6dff); rect(p, 14, 18, 6, 4, 0xffbe55ff);
                rect(p, 12, 22, 5, 4, 0xffbe55ff); rect(p, 7, 10, 3, 2, 0x7edfe8ff); break;
            default: // Linked combo chain.
                ring(p, 6, 10, 12, 9, 0x8fe8dcff); ring(p, 14, 16, 12, 9, 0xffd477ff);
                rect(p, 13, 15, 6, 3, 0xfff0b4ff); rect(p, 23, 7, 2, 5, 0xfff0b4ff);
                rect(p, 21, 9, 6, 2, 0xfff0b4ff); break;
        }
        Texture texture = new Texture(p); p.dispose();
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private static void rect(Pixmap p, int x, int y, int w, int h, int color) {
        p.setColor(color); p.fillRectangle(x, y, w, h);
    }
    private static void fish(Pixmap p, int x, int y, int color) {
        rect(p, x + 3, y, 9, 8, color); rect(p, x, y + 1, 4, 6, color);
        rect(p, x + 5, y - 2, 4, 2, color); rect(p, x + 10, y + 2, 2, 2, 0x102c45ff);
        rect(p, x + 5, y + 6, 5, 2, 0xf4f0b2ff);
    }
    private static void diamond(Pixmap p, int cx, int cy, int radius, int color) {
        p.setColor(color);
        for (int y = -radius; y <= radius; y++) {
            int half = radius - Math.abs(y); p.fillRectangle(cx - half, cy + y, half * 2 + 1, 1);
        }
    }
    private static void ring(Pixmap p, int x, int y, int w, int h, int color) {
        rect(p, x, y, w, 2, color); rect(p, x, y + h - 2, w, 2, color);
        rect(p, x, y, 2, h, color); rect(p, x + w - 2, y, 2, h, color);
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void dispose() {
        for (Texture badge : badges) badge.dispose();
        fish.dispose(); art.dispose(); ui.dispose(); batch.dispose();
    }
}

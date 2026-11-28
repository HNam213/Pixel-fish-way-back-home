package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import io.TranHoaiNam.Main;

import static io.TranHoaiNam.config.GameConfig.MAX_LEVELS;

/** 20 nut tron duoc render rieng, khong nam tren PNG, co the click. */
public class LevelSelectScreen extends ScreenAdapter {
    // Moi cap la toa do pixel logic (x,y) tren map 1280x720.
    // Co the chinh lai de tranh trung dia hinh sau khi test giao dien.
    private static final float[][] LEVEL_POSITIONS = {
        {240, 565}, {515, 570}, {770, 565}, {975, 460}, {1150, 390},
        {1080, 290}, {890, 345}, {685, 445}, {435, 415}, {250, 400},
        {140, 280}, {330, 235}, {575, 220}, {835, 290}, {1040, 220},
        {1130, 125}, {930, 110}, {730, 110}, {485, 110}, {255, 125}
    };
    private static final float DOT_RADIUS = 15f;

    private final Main game;
    private final MenuArt art = new MenuArt("map.png");
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final BitmapFont titleFont = new BitmapFont();
    private final StretchViewport viewport = new StretchViewport(1280, 720);
    private final Vector2 mouse = new Vector2();
    private final Rectangle back = new Rectangle(25, 21, 170, 52);
    // Xem lai Comic sau khi da vuot qua Map 4, khong can choi lai man.
    private final Rectangle replayComic = new Rectangle(997, 21, 245, 52);
    private float time;
    private String notice = "";
    private float noticeTime = 0f;

    public LevelSelectScreen(Main game) {
        this.game = game;
        font.getData().setScale(1.75f);
        titleFont.getData().setScale(2.8f);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override public void show() { Gdx.input.setCursorCatched(false); }

    @Override
    public void render(float delta) {
        time += Math.min(0.05f, delta);
        noticeTime = Math.max(0f, noticeTime - delta);
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) { game.openMenu(); return; }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (back.contains(mouse)) { game.openMenu(); return; }
            if (game.isCleared(4) && replayComic.contains(mouse)) {
                game.openEndingComic();
                return;
            }
            for (int i = 0; i < MAX_LEVELS; i++) {
                float dx = mouse.x - LEVEL_POSITIONS[i][0];
                float dy = mouse.y - LEVEL_POSITIONS[i][1];
                if (dx * dx + dy * dy > 26 * 26) continue;
                int level = i + 1;
                if (!game.isUnlocked(level)) {
                    notice = "THIS LEVEL IS LOCKED";
                    noticeTime = 2.5f;
                } else if (!game.startLevel(level)) {
                    notice = "LEVEL " + level + " - COMING SOON";
                    noticeTime = 3.5f;
                }
                return;
            }
        }

        Gdx.gl.glClearColor(0.0f, 0.10f, 0.20f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        art.background(batch);

        // Chi ve cham tron; khong ghi so man len nut, khong ve tren file map.png.
        for (int i = 0; i < MAX_LEVELS; i++) {
            int level = i + 1;
            float x = LEVEL_POSITIONS[i][0], y = LEVEL_POSITIONS[i][1];
            float dx = mouse.x - x, dy = mouse.y - y;
            boolean hovered = dx * dx + dy * dy <= 26 * 26;
            boolean cleared = game.isCleared(level);
            boolean current = !cleared && game.currentLevel() == level;
            boolean testMap3 = level == 3 && game.isUnlocked(3) && !cleared && !current;
            boolean testMap4 = level == 4 && game.isUnlocked(4) && !cleared && !current;
            boolean testMap5 = level == 5 && game.isUnlocked(5) && !cleared && !current;
            boolean testMap6 = level == 6 && game.isUnlocked(6) && !cleared && !current;
            Color color = cleared ? new Color(0.10f, 0.79f, 0.28f, 1f)
                    : current ? new Color(0.95f, 0.14f, 0.12f, 1f)
                    : testMap3 ? new Color(0.16f, 0.77f, 0.94f, 1f)
                    : testMap4 ? new Color(0.65f, 0.38f, 0.98f, 1f)
                    : testMap5 ? new Color(1f, 0.65f, 0.20f, 1f)
                    : testMap6 ? new Color(.36f,.65f,1f,1f)
                    : new Color(0.51f, 0.57f, 0.64f, 1f);
            float radius = DOT_RADIUS + (hovered ? 4f : 0f)
                    + ((current || testMap3 || testMap4 || testMap5 || testMap6) ? 1.8f * (float) Math.sin(time * 4f) : 0f);
            if (current) art.pulsingDot(batch, x, y, radius, time);
            else art.dot(batch, x, y, radius, color);
        }

        // Khong ve thanh tren/duoi va chu huong dan. Chi giu nut Back.
        art.button(batch, font, back, "BACK", true, back.contains(mouse));
        if (game.isCleared(4)) {
            art.button(batch, font, replayComic, "REPLAY COMIC", true,
                    replayComic.contains(mouse));
        }
        if (noticeTime > 0f) {
            art.rect(batch, 410, 101, 460, 56, new Color(0.0f, 0.14f, 0.23f, 0.95f));
            art.centered(batch, font, notice, 640, 137);
        }
        batch.end();
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void dispose() { art.dispose(); batch.dispose(); font.dispose(); titleFont.dispose(); }
}

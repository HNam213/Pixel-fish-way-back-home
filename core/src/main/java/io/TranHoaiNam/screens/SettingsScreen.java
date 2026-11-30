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

/** Settings dung cung hieu ung dan ca tu do nhu menu chinh. */
public class SettingsScreen extends ScreenAdapter {
    private final Main game;
    private final MenuArt art = new MenuArt("menu.png");
    private final MenuFishSchools fishes = new MenuFishSchools();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final BitmapFont headerFont = new BitmapFont();
    private final StretchViewport viewport = new StretchViewport(1280, 720);
    private final Vector2 pointer = new Vector2();
    private final Rectangle music = new Rectangle(450, 395, 380, 66);
    private final Rectangle sound = new Rectangle(450, 303, 380, 66);
    private final Rectangle back = new Rectangle(450, 191, 380, 66);

    public SettingsScreen(Main game) {
        this.game = game;
        font.getData().setScale(2.1f);
        headerFont.getData().setScale(3.2f);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }
    @Override public void show() { Gdx.input.setCursorCatched(false); }

    @Override
    public void render(float delta) {
        fishes.update(delta);
        pointer.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(pointer);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) { game.openMenu(); return; }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (music.contains(pointer)) game.setMusicEnabled(!game.musicEnabled());
            else if (sound.contains(pointer)) game.setSfxEnabled(!game.sfxEnabled());
            else if (back.contains(pointer)) { game.openMenu(); return; }
        }
        Gdx.gl.glClearColor(0.01f, 0.11f, 0.21f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        art.background(batch);
        fishes.draw(batch);
        art.rect(batch, 387, 125, 506, 472, new Color(0.01f, 0.12f, 0.22f, 0.70f));
        art.centered(batch, headerFont, "SETTINGS", 640, 530);
        art.button(batch, font, music, "MUSIC: " + (game.musicEnabled() ? "ON" : "OFF"), true, music.contains(pointer));
        art.button(batch, font, sound, "SOUND: " + (game.sfxEnabled() ? "ON" : "OFF"), true, sound.contains(pointer));
        art.button(batch, font, back, "BACK", true, back.contains(pointer));
        batch.end();
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void dispose() {
        fishes.dispose(); art.dispose(); batch.dispose(); font.dispose(); headerFont.dispose();
    }
}

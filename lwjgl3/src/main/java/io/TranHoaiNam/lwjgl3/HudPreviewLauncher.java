package io.TranHoaiNam.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.TranHoaiNam.config.GameConfig;
import io.TranHoaiNam.ui.GameHud;
import io.TranHoaiNam.assets.MenuTextures;

import java.io.File;
import java.util.Locale;

/**
 * Optional visual-review utility. Renders the production GameHud with sample
 * values and existing game art; never starts Main or reads/writes player saves.
 * Run with assets as working directory. Arguments: output-directory [width height].
 * Produces four full PNGs, four HUD strips and 160 frames at a simulated 20 fps.
 */
public final class HudPreviewLauncher {
    private HudPreviewLauncher() {}

    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return;
        String destination = new File(args.length > 0 ? args[0] : "../build/hud-preview").getAbsolutePath();
        int width = args.length > 1 ? Integer.parseInt(args[1]) : 1280;
        int height = args.length > 2 ? Integer.parseInt(args[2]) : 810;
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Way Back Home - HUD preview");
        configuration.setWindowedMode(Math.max(640, width), Math.max(405, height));
        configuration.setResizable(false);
        configuration.useVsync(false);
        configuration.setForegroundFPS(60);
        configuration.disableAudio(true);
        new Lwjgl3Application(createListener(destination), configuration);
    }

    /** Also usable by an offscreen OpenGL harness with its own Gdx backend. */
    public static ApplicationListener createListener(String destination) {
        return new Preview(new File(destination).getAbsolutePath());
    }

    private static final class Preview extends ApplicationAdapter {
        private static final float STEP = 1f / 20f;
        private static final int FRAMES_PER_SCENE = 40;
        private static final int[] LEVELS = {1, 1, 5, 7};
        private static final String[] SHOTS = {
                "hud-idle-zero.png", "hud-blue-dash.png", "hud-firefish-suction.png", "hud-timer-alert.png"
        };
        private static final String[] CAPTIONS = {
                "Map 1 / score 0, empty growth, dash ready",
                "Blue Fish / dash and score collection",
                "Firefish / suction and growth milestones",
                "Endless Tunnel / low time, one life, combo"
        };
        private final String destination;
        private final ExtendViewport world = new ExtendViewport(GameConfig.VIEW_WIDTH, GameConfig.VIEW_HEIGHT);
        private final ExtendViewport overlay = new ExtendViewport(GameConfig.VIEW_WIDTH, GameConfig.UI_HEIGHT);
        private final Texture[] backgrounds = new Texture[3];
        private final Texture[] fishSheets = new Texture[2];
        private final TextureRegion[][] fishFrames = new TextureRegion[2][];
        private SpriteBatch batch;
        private BitmapFont font;
        private Texture pixel;
        private GameHud hud;
        private FileHandle output;
        private int frame, scene = -1, score, growth;

        Preview(String destination) { this.destination = destination; }

        @Override public void create() {
            output = Gdx.files.absolute(destination);
            output.child("frames").mkdirs();
            batch = new SpriteBatch();
            font = new BitmapFont();
            font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            Pixmap solid = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            solid.setColor(Color.WHITE);
            solid.fill();
            pixel = new Texture(solid);
            solid.dispose();
            backgrounds[0] = texture("images/chapter1/map1/background.png");
            backgrounds[1] = texture("images/map5/reef.png");
            backgrounds[2] = texture("images/map7/v3/background.png");
            fishSheets[0] = texture("images/player/Swim/Swim_sheet.png");
            fishSheets[1] = texture("images/player_firefish/Swim/Swim_sheet.png");
            for (int i = 0; i < fishSheets.length; i++) {
                fishFrames[i] = TextureRegion.split(fishSheets[i], fishSheets[i].getWidth() / 24,
                        fishSheets[i].getHeight())[0];
            }
            hud = new GameHud(pixel, null);
            resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }

        private Texture texture(String path) {
            Texture result = new Texture(Gdx.files.internal(path));
            result.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return result;
        }

        @Override public void resize(int width, int height) {
            if (hud == null) return;
            int reserved = Math.max(1, Math.round(height * GameConfig.HUD_HEIGHT / GameConfig.UI_HEIGHT));
            world.update(width, Math.max(1, height - reserved), true);
            overlay.update(width, height, true);
            hud.setLayout(overlay.getWorldWidth(), overlay.getWorldHeight());
        }

        private void beginScene(int next) {
            scene = next;
            hud.reset();
            hud.setLevel(LEVELS[scene], fishFrames[scene < 2 ? 0 : 1][0]);
            hud.setTimerText(null, false);
            score = scene == 0 ? 0 : scene == 1 ? 308 : scene == 2 ? 1240 : 2860;
            growth = scene == 0 ? 0 : scene == 1 ? 152 : scene == 2 ? 450 : 724;
        }

        @Override public void render() {
            int next = frame / FRAMES_PER_SCENE;
            if (next >= LEVELS.length) { Gdx.app.exit(); return; }
            if (next != scene) beginScene(next);
            int local = frame % FRAMES_PER_SCENE;
            float time = local * STEP;
            hud.update(STEP);
            if (scene > 0 && local == 4) {
                hud.addScoreFlight(28, "+28 x2", world.getWorldWidth() * .44f, world.getWorldHeight() * .53f);
                score += 28;
                growth += 28;
            }
            if (scene == 3) {
                int seconds = 20 - local / 20;
                hud.setTimerText(String.format(Locale.ROOT, "00:%02d", seconds), true);
            }

            Gdx.gl.glClearColor(.02f, .08f, .12f, 1f);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
            world.apply();
            batch.setProjectionMatrix(world.getCamera().combined);
            batch.begin();
            batch.setColor(Color.WHITE);
            batch.draw(backgrounds[scene < 2 ? 0 : scene - 1], 0, 0, world.getWorldWidth(), world.getWorldHeight());
            TextureRegion hero = fishFrames[scene < 2 ? 0 : 1][local % 24];
            float heroX = world.getWorldWidth() * .44f + (float) Math.sin(time * 1.4f) * 35f;
            float heroY = world.getWorldHeight() * .49f + (float) Math.sin(time * 2.1f) * 10f;
            batch.draw(hero, Math.round(heroX - 72), Math.round(heroY - 54), 144, 108);
            batch.setColor(.02f, .07f, .10f, .82f);
            batch.draw(pixel, 24, 24, 570, 64);
            batch.setColor(Color.WHITE);
            font.getData().setScale(1.02f);
            font.setColor(1f, .93f, .72f, 1f);
            font.draw(batch, "HUD PREVIEW / SAMPLE VALUES", 40, 69);
            font.getData().setScale(.92f);
            font.setColor(.75f, .91f, .94f, 1f);
            font.draw(batch, CAPTIONS[scene], 40, 46);
            font.getData().setScale(1f);
            font.setColor(Color.WHITE);
            batch.end();

            overlay.apply();
            batch.setProjectionMatrix(overlay.getCamera().combined);
            batch.begin();
            String skill = null;
            if (scene == 2) {
                skill = local < 24 ? String.format(Locale.ROOT, "SUCTION %.1fs", Math.max(0, 1.5f - time))
                        : local < 32 ? "RELEASE RMB" : "HOLD RMB: SUCTION";
            } else if (scene == 3) {
                skill = time < 1.7f ? String.format(Locale.ROOT, "COOLDOWN %.1fs", 1.7f - time) : "HOLD RMB: SUCTION";
            }
            hud.draw(batch, font, score, growth, scene < 2 ? 3 : scene == 2 ? 2 : 1,
                    scene == 0 ? 0 : Math.max(0, 1.6f - time), scene == 0 ? 0 : local >= 4 ? 4 : 2, skill);
            hud.drawScoreFlights(batch, font, world, overlay);
            batch.end();

            Pixmap screenshot = ScreenUtils.getFrameBufferPixmap(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            try {
                PixmapIO.writePNG(output.child(String.format(Locale.ROOT, "frames/frame_%03d.png", frame)), screenshot, 6, true);
                if (local == 20) {
                    PixmapIO.writePNG(output.child(SHOTS[scene]), screenshot, 6, true);
                    int stripHeight=Math.round(Gdx.graphics.getBackBufferHeight()*GameConfig.HUD_HEIGHT/overlay.getWorldHeight());
                    Pixmap strip=ScreenUtils.getFrameBufferPixmap(0,Gdx.graphics.getBackBufferHeight()-stripHeight,
                            Gdx.graphics.getBackBufferWidth(),stripHeight);
                    try {PixmapIO.writePNG(output.child(SHOTS[scene].replace(".png","-strip.png")),strip,6,true);}
                    finally {strip.dispose();}
                }
            } finally {
                screenshot.dispose();
            }
            frame++;
            if (frame == FRAMES_PER_SCENE * LEVELS.length) {
                Gdx.app.log("HUDPreview", "Saved 4 samples, 4 HUD strips and 160 frames to " + output.path());
                Gdx.app.exit();
            }
        }

        @Override public void dispose() {
            if (batch != null) batch.dispose();
            if (font != null) font.dispose();
            if (pixel != null) pixel.dispose();
            for (Texture texture : backgrounds) if (texture != null) texture.dispose();
            for (Texture texture : fishSheets) if (texture != null) texture.dispose();
            MenuTextures.disposeAll();
        }
    }
}

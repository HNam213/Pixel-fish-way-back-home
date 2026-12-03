package io.TranHoaiNam.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.ScreenUtils;

/** A short crossfade using one snapshot per screen change, never a readback every frame. */
public final class ScreenTransition {
    private static final float DURATION = .32f;
    private final SpriteBatch batch = new SpriteBatch();
    private final Matrix4 projection = new Matrix4();
    private Texture snapshot;
    private TextureRegion region;
    private float age = DURATION;
    private long capturedFrame = Long.MIN_VALUE;

    public void capture(long frame) {
        if (capturedFrame == frame) return;
        clear();
        Pixmap pixels = null;
        try {
            int width = Gdx.graphics.getBackBufferWidth(), height = Gdx.graphics.getBackBufferHeight();
            if (width < 1 || height < 1) return;
            pixels = ScreenUtils.getFrameBufferPixmap(0, 0, width, height);
            snapshot = new Texture(pixels);
            snapshot.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            region = new TextureRegion(snapshot); region.flip(false, true);
            age = 0f; capturedFrame = frame;
        } catch (RuntimeException ex) {
            clear();
            Gdx.app.error("WBHTransition", "Snapshot unavailable; changing screen normally", ex);
        } finally {
            if (pixels != null) pixels.dispose();
        }
    }

    public boolean active() { return snapshot != null && age < DURATION; }
    public void draw(float dt) {
        if (!active()) return;
        float t = Math.min(1f, age / DURATION);
        float alpha = 1f - t * t * (3f - 2f * t);
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        projection.setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        batch.setProjectionMatrix(projection);
        batch.begin(); batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(region, 0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        batch.setColor(Color.WHITE); batch.end();
        age += Math.min(.1f, Math.max(0f, dt));
        if (age >= DURATION) clear();
    }

    private void clear() {
        if (snapshot != null) snapshot.dispose();
        snapshot = null; region = null; age = DURATION;
    }
    public void dispose() { clear(); batch.dispose(); }
}

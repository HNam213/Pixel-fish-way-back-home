package io.TranHoaiNam.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import java.util.ArrayDeque;

/** Input-transparent notifications; the queue belongs to the selected profile. */
public final class AchievementToastOverlay {
    private final ArrayDeque<String> queue = new ArrayDeque<String>();
    private final SpriteBatch batch = new SpriteBatch();
    private final Matrix4 projection = new Matrix4();
    private final GlyphLayout layout = new GlyphLayout();
    private final BitmapFont font;
    private final Texture pixel;
    private String title;
    private float age;

    public AchievementToastOverlay() {
        font = new BitmapFont(Gdx.files.internal("images/ui/profile/ui_font.fnt"));
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        Pixmap p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE); p.fill(); pixel = new Texture(p); p.dispose();
    }
    public void enqueue(String name) {
        if (name != null && !name.isEmpty() && queue.size() < 20) queue.addLast(name);
    }
    public void clear() { queue.clear(); title = null; age = 0f; }
    private void rect(float x, float y, float w, float h, float r, float g, float b, float a) {
        batch.setColor(r, g, b, a); batch.draw(pixel, x, y, w, h);
    }
    public void draw(float dt) {
        if (title == null) {
            if (queue.isEmpty()) return;
            title = queue.removeFirst(); age = 0f;
        }
        age += Math.min(.1f, Math.max(0f, dt));
        float fade = Math.min(1f, Math.min(age / .22f, (3.8f - age) / .35f));
        if (fade <= 0f) { title = null; return; }
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        float vw = 1280f, vh = vw * Gdx.graphics.getHeight() / Math.max(1f, Gdx.graphics.getWidth());
        projection.setToOrtho2D(0, 0, vw, vh); batch.setProjectionMatrix(projection);
        float x = 24f, y = 24f - (1f - fade) * 14f, width = 416f, height = 78f;
        batch.begin();
        rect(x, y, width, height, .06f, .12f, .17f, .96f * fade);
        rect(x + 3, y + 3, width - 6, height - 6, .12f, .29f, .34f, .96f * fade);
        rect(x + 3, y + height - 6, width - 6, 3, .92f, .73f, .33f, fade);
        rect(x + 12, y + 15, 43, 44, .53f, .29f, .13f, fade);
        rect(x + 17, y + 20, 33, 34, .96f, .76f, .29f, fade);
        rect(x + 29, y + 24, 9, 27, 1f, .94f, .64f, fade);
        rect(x + 21, y + 33, 25, 9, 1f, .94f, .64f, fade);
        font.getData().setScale(17f / 38f); font.setColor(.63f, .91f, .92f, fade);
        font.draw(batch, "ACHIEVEMENT UNLOCKED", x + 69, y + 59);
        font.getData().setScale(25f / 38f); layout.setText(font, title);
        if (layout.width > width - 88) font.getData().setScale(25f / 38f * (width - 88) / layout.width);
        font.setColor(1f, .94f, .75f, fade); font.draw(batch, title, x + 69, y + 33);
        font.setColor(Color.WHITE); batch.setColor(Color.WHITE); batch.end();
    }
    public void dispose() { queue.clear(); font.dispose(); pixel.dispose(); batch.dispose(); }
}

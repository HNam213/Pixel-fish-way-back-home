package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

/** Ve UI co ban tren anh nen; khong can Scene2D/skin thu vien ngoai. */
class MenuArt {
    final Texture background;
    private final Texture pixel;
    private final Texture circle;
    private final Texture leaf;
    private final GlyphLayout measure = new GlyphLayout();

    MenuArt(String filename) {
        FileHandle file = Gdx.files.internal("images/ui/" + filename);
        if (!file.exists()) file = Gdx.files.internal(filename);
        if (!file.exists()) throw new IllegalArgumentException("Missing menu asset: images/ui/" + filename);
        background = new Texture(file);
        background.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        // Sprite la tao rieng, phat hanh trong ZIP. Khong nhung nut vao menu.png.
        FileHandle leafFile = Gdx.files.internal("images/ui/seaweed_leaf.png");
        leaf = leafFile.exists() ? new Texture(leafFile) : null;
        if (leaf != null) leaf.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        Pixmap p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE);
        p.fill();
        pixel = new Texture(p);
        p.dispose();

        p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        p.setColor(1, 1, 1, 0);
        p.fill();
        p.setColor(Color.WHITE);
        p.fillCircle(32, 32, 29);
        circle = new Texture(p);
        circle.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        p.dispose();
    }

    void background(SpriteBatch batch) {
        batch.setColor(Color.WHITE);
        batch.draw(background, 0, 0, 1280, 720);
    }

    void rect(SpriteBatch batch, float x, float y, float w, float h, Color color) {
        batch.setColor(color);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    void dot(SpriteBatch batch, float x, float y, float radius, Color fill) {
        batch.setColor(0.04f, 0.12f, 0.22f, 0.95f);
        batch.draw(circle, x - radius - 5, y - radius - 5, 2 * (radius + 5), 2 * (radius + 5));
        batch.setColor(1f, 1f, 1f, 0.95f);
        batch.draw(circle, x - radius - 2, y - radius - 2, 2 * (radius + 2), 2 * (radius + 2));
        batch.setColor(fill);
        batch.draw(circle, x - radius, y - radius, 2 * radius, 2 * radius);
        batch.setColor(Color.WHITE);
    }

    /** Nut la tao sway nhe va xoay khac pha; hitbox van la Rectangle co dinh. */
    void leafButton(SpriteBatch batch, BitmapFont font, Rectangle r, String text,
                    boolean enabled, boolean hovered, float time, int index) {
        float bob = (float) Math.sin(time * 1.2f + index * 1.6f) * 3.0f;
        float angle = (index % 2 == 0 ? -1f : 1f) * 13f
                + (float) Math.sin(time * 0.9f + index * 1.2f) * 2.5f;
        if (leaf == null) {
            button(batch, font, r, text, enabled, hovered);
            return;
        }
        if (!enabled) batch.setColor(0.50f, 0.59f, 0.58f, 0.78f);
        else if (hovered) batch.setColor(1f, 1f, 0.85f, 1f);
        else batch.setColor(Color.WHITE);
        float scale = hovered ? 1.045f : 1f;
        batch.draw(leaf,
                r.x - (scale - 1f) * r.width / 2f,
                r.y + bob - (scale - 1f) * r.height / 2f,
                r.width * scale / 2f, r.height * scale / 2f,
                r.width * scale, r.height * scale,
                1f, 1f, angle,
                0, 0, leaf.getWidth(), leaf.getHeight(), false, false);
        batch.setColor(Color.WHITE);
        if (enabled) centered(batch, font, text,
                r.x + r.width / 2f, r.y + r.height / 2f + bob + 11f);
        else {
            font.setColor(0.65f, 0.70f, 0.70f, 1f);
            measure.setText(font, text);
            font.draw(batch, text,
                    r.x + (r.width - measure.width) / 2f,
                    r.y + r.height / 2f + bob + 11f);
            font.setColor(Color.WHITE);
        }
    }

    /** Cham do cua man hien tai phat sang va nhip nhe. */
    void pulsingDot(SpriteBatch batch, float x, float y, float radius, float time) {
        float pulse = (float)Math.sin(time * 3.8f);
        float halo = radius + 7f + (pulse + 1f) * 5f;
        batch.setColor(1f, 0.19f, 0.08f, 0.14f + (pulse + 1f) * 0.08f);
        batch.draw(circle, x - halo, y - halo, halo * 2f, halo * 2f);
        batch.setColor(Color.WHITE);
        dot(batch, x, y, radius + pulse * 2.1f, Color.RED);
    }

    void centered(SpriteBatch batch, BitmapFont font, String text, float x, float baseY) {
        measure.setText(font, text);
        font.setColor(Color.WHITE);
        font.draw(batch, text, x - measure.width / 2f, baseY);
    }

    void button(SpriteBatch batch, BitmapFont font, Rectangle r, String text, boolean enabled,
                boolean hovered) {
        rect(batch, r.x - 3f, r.y - 3f, r.width + 6f, r.height + 6f,
                new Color(0.03f, 0.15f, 0.24f, 0.97f));
        rect(batch, r.x, r.y, r.width, r.height,
                !enabled ? new Color(0.26f, 0.33f, 0.38f, 0.85f)
                    : hovered ? new Color(0.08f, 0.62f, 0.66f, 0.95f)
                    : new Color(0.04f, 0.32f, 0.49f, 0.91f));
        centered(batch, font, text, r.x + r.width / 2f,
                r.y + r.height / 2f + 12f);
    }

    void dispose() { background.dispose(); pixel.dispose(); circle.dispose(); if (leaf != null) leaf.dispose(); }
}

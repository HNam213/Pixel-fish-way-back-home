package io.TranHoaiNam.managers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Bong bong pixel nho tu duoi ca. Dung 1 texture chia se va gioi han so particle. */
public final class TailBubbleManager {
    private static final int MAX_BUBBLES = 180;

    private static final class Bubble {
        float x, y, vx, vy, life, age, size;
    }

    private final Texture bubbleImage;
    private final List<Bubble> bubbles = new ArrayList<>();

    public TailBubbleManager() {
        Pixmap p = new Pixmap(12, 12, Pixmap.Format.RGBA8888);
        p.setColor(0f, 0f, 0f, 0f);
        p.fill();
        for (int y = 0; y < 12; y++) {
            for (int x = 0; x < 12; x++) {
                float dx = x - 5.5f, dy = y - 5.5f;
                float d2 = dx * dx + dy * dy;
                if (d2 >= 17f && d2 <= 30f) {
                    p.setColor(x < 5 ? 0.69f : 0.27f, 0.95f, 1f, 0.85f);
                    p.drawPixel(x, y);
                }
            }
        }
        p.setColor(1f, 1f, 1f, 0.94f);
        p.drawPixel(3, 8);
        p.drawPixel(4, 9);
        bubbleImage = new Texture(p);
        bubbleImage.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        p.dispose();
    }

    /** Phat vai bong nho phia SAU duoi theo huong di chuyen. */
    public void emit(float tailX, float tailY, float fishSize, boolean facesRight,
                     float delta, float perSecond) {
        if (bubbles.size() >= MAX_BUBBLES) return;
        if (MathUtils.random() > perSecond * delta) return;
        Bubble p = new Bubble();
        p.size = MathUtils.random(4f, 8f) * MathUtils.clamp(fishSize / 85f, 0.75f, 1.45f);
        p.x = tailX + MathUtils.random(-2f, 2f);
        p.y = tailY + MathUtils.random(-4f, 4f);
        p.vx = (facesRight ? -1f : 1f) * MathUtils.random(9f, 27f);
        p.vy = MathUtils.random(20f, 50f);
        p.life = MathUtils.random(0.5f, 1.0f);
        bubbles.add(p);
    }

    public void reset() { bubbles.clear(); }

    public void update(float dt) {
        for (Iterator<Bubble> it = bubbles.iterator(); it.hasNext();) {
            Bubble b = it.next();
            b.age += dt;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            b.vx *= Math.max(0f, 1f - dt * 1.7f);
            if (b.age >= b.life) it.remove();
        }
    }

    public void draw(SpriteBatch batch) {
        for (Bubble b : bubbles) {
            float alpha = 0.85f * (1f - b.age / b.life);
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(bubbleImage, b.x - b.size * 0.5f,
                    b.y - b.size * 0.5f, b.size, b.size);
        }
        batch.setColor(Color.WHITE);
    }

    public void dispose() { bubbleImage.dispose(); }
}

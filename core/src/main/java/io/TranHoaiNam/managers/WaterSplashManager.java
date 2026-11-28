package io.TranHoaiNam.managers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Hieu ung pixel art nuoc ban tung khi Player dap xuong mat nuoc man 2.
 * Dung texture 1x1 da co trong GameAssets, khong can file anh/thu vien moi.
 */
public class WaterSplashManager {

    private static final float SPLASH_DURATION = 0.72f;
    private static final float DROP_GRAVITY = 820f;
    private static final int MAX_SPLASHES = 6;

    private static class Drop {
        float x, y, vx, vy, w, h, life, maxLife;
        int shade;
    }

    private static class Splash {
        float x, y, age, impact;
        final List<Drop> drops = new ArrayList<>();
    }

    private final Texture pixel;
    private final List<Splash> splashes = new ArrayList<>();

    public WaterSplashManager(Texture whitePixel) {
        this.pixel = whitePixel;
    }

    public void reset() {
        splashes.clear();
    }

    /**
     * landingSpeed la toc do roi cua ca luc cham nuoc.
     * Ca tiep nuoc manh thi tia nuoc cao hon va nhieu hat hon.
     */
    public void spawn(float x, float surfaceY, float landingSpeed, float playerSize) {
        if (splashes.size() >= MAX_SPLASHES) splashes.remove(0);

        Splash splash = new Splash();
        splash.x = x;
        splash.y = surfaceY;
        splash.impact = MathUtils.clamp(landingSpeed / 850f, 0.55f, 1.4f);
        int count = MathUtils.clamp(Math.round(13f + 9f * splash.impact), 14, 28);
        float spread = MathUtils.clamp(playerSize * 0.85f, 55f, 160f);

        for (int i = 0; i < count; i++) {
            Drop drop = new Drop();
            drop.x = x + MathUtils.random(-spread * 0.26f, spread * 0.26f);
            drop.y = surfaceY + MathUtils.random(-2f, 3f);
            float direction = MathUtils.random(-1f, 1f);
            drop.vx = direction * MathUtils.random(85f, 220f) * splash.impact;
            drop.vy = MathUtils.random(155f, 380f) * splash.impact;
            drop.w = MathUtils.random(3.2f, 7.6f);
            drop.h = MathUtils.random(3f, 9f);
            drop.maxLife = MathUtils.random(0.25f, 0.58f);
            drop.life = drop.maxLife;
            drop.shade = MathUtils.random(0, 2);
            splash.drops.add(drop);
        }
        splashes.add(splash);
    }

    /** Khi dung game (ESC) thi khong update hieu ung. */
    public void update(float dt) {
        for (Iterator<Splash> it = splashes.iterator(); it.hasNext();) {
            Splash splash = it.next();
            splash.age += dt;
            for (Drop drop : splash.drops) {
                if (drop.life <= 0f) continue;
                drop.life -= dt;
                drop.vy -= DROP_GRAVITY * dt;
                drop.vx *= (float) Math.exp(-1.2f * dt);
                drop.x += drop.vx * dt;
                drop.y += drop.vy * dt;
                // Hat tan vao mat nuoc thay vi roi xuyen qua day.
                if (drop.vy < 0f && drop.y < splash.y - 2f) drop.life = 0f;
            }
            if (splash.age > SPLASH_DURATION) it.remove();
        }
    }

    public void draw(SpriteBatch batch) {
        for (Splash splash : splashes) {
            float phase = MathUtils.clamp(splash.age / SPLASH_DURATION, 0f, 1f);
            float fade = 1f - phase;
            float radius = 8f + 92f * phase * splash.impact;
            float thickness = MathUtils.lerp(4f, 1.5f, phase);

            // Hai duong nuoc lan ngang tren be mat sau cu roi.
            batch.setColor(0.60f, 0.97f, 1f, fade * 0.78f);
            batch.draw(pixel, splash.x - radius, splash.y - 2f, radius * 0.76f, thickness);
            batch.draw(pixel, splash.x + radius * 0.24f, splash.y - 2f,
                    radius * 0.76f, thickness);
            batch.setColor(0.96f, 1f, 1f, fade * 0.64f);
            batch.draw(pixel, splash.x - radius * 0.6f, splash.y + 3f,
                    radius * 0.31f, 2f);
            batch.draw(pixel, splash.x + radius * 0.3f, splash.y + 3f,
                    radius * 0.31f, 2f);

            for (Drop drop : splash.drops) {
                if (drop.life <= 0f) continue;
                float alpha = MathUtils.clamp(drop.life / drop.maxLife, 0f, 1f);
                if (drop.shade == 0) batch.setColor(0.96f, 1f, 1f, alpha);
                else if (drop.shade == 1) batch.setColor(0.52f, 0.94f, 1f, alpha);
                else batch.setColor(0.24f, 0.71f, 0.96f, alpha);
                batch.draw(pixel, drop.x, drop.y, drop.w, drop.h);
            }
        }
        batch.setColor(Color.WHITE);
    }
}

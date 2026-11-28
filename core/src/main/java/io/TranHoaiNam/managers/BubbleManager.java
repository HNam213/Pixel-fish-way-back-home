package io.TranHoaiNam.managers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.levels.map6.TwilightEnvironment;
import io.TranHoaiNam.entities.Player;
import io.TranHoaiNam.config.WaterSurface;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static io.TranHoaiNam.config.GameConfig.*;

/**
 * Hieu ung / bay bong bong rieng cho MAN 2.
 * Bong bong sinh ben duoi khung camera, bay THANG len va bien mat phia tren.
 * Dung player -> choang 1 giay (khong tru mang).
 */
public class BubbleManager {

    private static class Bubble {
        float x, y;
        float size, speed, time;

        Bubble(float x, float y, float size, float speed, float time) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.speed = speed;
            this.time = time;
        }
    }

    private final Animation<TextureRegion> frames;
    private final List<Bubble> bubbles = new ArrayList<>();
    private final boolean stopAtSurface;
    private final float worldWidth,worldHeight;
    private final boolean spawnAtBottom;
    private float nextSpawn;

    public BubbleManager(GameAssets assets) {
        this(assets, true);
    }

    /** Map 2: dung o mat nuoc. Map 3: bong bong noi duoc den dinh world. */
    public BubbleManager(GameAssets assets, boolean stopAtSurface) {
        this(assets,stopAtSurface,WORLD_WIDTH,WORLD_HEIGHT,false);
    }

    public BubbleManager(GameAssets assets,boolean stopAtSurface,float worldWidth,float worldHeight,boolean spawnAtBottom) {
        this.stopAtSurface=stopAtSurface;this.worldWidth=worldWidth;this.worldHeight=worldHeight;this.spawnAtBottom=spawnAtBottom;
        // 4 cot x 2 hang, 8 frame, 96x96 pixel moi frame.
        frames = assets.gridAnimation("images/effects/bubble_sheet.png", 4, 2, 0.115f);
        reset();
    }

    public void reset() {
        bubbles.clear();
        nextSpawn = MathUtils.random(BUBBLE_MIN_SPAWN_INTERVAL,
                BUBBLE_MAX_SPAWN_INTERVAL);
    }

    /** Chi update khi game PLAYING. Khi Pause, timer va bong bong dung lai. */
    public void update(float dt, float camX, float camY) {
        update(dt,camX,camY,null);
    }

    /** Reef chi duoc truyen o Map 5; cac map cu giu chuyen dong thang dung. */
    public void update(float dt, float camX, float camY, ReefEnvironment reef) {
        update(dt,camX,camY,reef,null);
    }

    public void update(float dt, float camX, float camY, ReefEnvironment reef, TwilightEnvironment twilight) {
        nextSpawn -= dt;
        if (nextSpawn <= 0f) {
            if (bubbles.size() < BUBBLE_MAX_ACTIVE) {
                spawn(camX, camY);
                // Thinh thoang co 2 bong di len gan nhau de man 2 thu thach hon.
                if (MathUtils.random() < 0.18f && bubbles.size() < BUBBLE_MAX_ACTIVE) {
                    spawn(camX, camY);
                }
            }
            nextSpawn = MathUtils.random(BUBBLE_MIN_SPAWN_INTERVAL,
                    BUBBLE_MAX_SPAWN_INTERVAL);
        }

        float visibleTop = camY + VIEW_HEIGHT / 2f;
        for (Iterator<Bubble> it = bubbles.iterator(); it.hasNext();) {
            Bubble bubble = it.next();
            if(reef!=null){
                float drift=reef.currentDriftX(bubble.x,bubble.y)*.65f*dt;
                bubble.x=MathUtils.clamp(bubble.x+drift,bubble.size*.5f,worldWidth-bubble.size*.5f);
            }
            if(twilight!=null){
                bubble.x=MathUtils.clamp(bubble.x+twilight.driftX(bubble.x,bubble.y)*.65f*dt,bubble.size*.5f,worldWidth-bubble.size*.5f);
                bubble.y+=twilight.driftY(bubble.x,bubble.y)*.45f*dt;
            }
            bubble.y += bubble.speed * dt; // van noi len, dong nuoc chi day ngang
            bubble.time += dt;
            float topLimit = stopAtSurface
                    ? Math.min(visibleTop + 50f, WaterSurface.yAt(bubble.x) + 8f)
                    : (spawnAtBottom?worldHeight+100f:visibleTop + 100f);
            if (bubble.y - bubble.size / 2f > topLimit || bubble.y > worldHeight + bubble.size) {
                it.remove();
            }
        }
    }

    private void spawn(float camX, float camY) {
        float size = MathUtils.random(BUBBLE_MIN_SIZE, BUBBLE_MAX_SIZE);
        float minX = Math.max(size / 2f,
                camX - VIEW_WIDTH * 0.46f);
        float maxX = Math.min(worldWidth - size / 2f,
                camX + VIEW_WIDTH * 0.46f);
        if (minX > maxX) return;

        float x = MathUtils.random(minX, maxX);
        // Bat dau ngoai canh duoi camera; de ra khoi vung nhin thi mat.
        float spawnBelowCamera = camY - VIEW_HEIGHT / 2f - size / 2f - 8f;
        float y = stopAtSurface ? Math.min(spawnBelowCamera, WaterSurface.yAt(x) - size - 30f)
                : (spawnAtBottom?-size:spawnBelowCamera);
        float speed = MathUtils.random(BUBBLE_MIN_SPEED, BUBBLE_MAX_SPEED);
        bubbles.add(new Bubble(x, y, size, speed, MathUtils.random(0f, 0.65f)));
    }

    /** Tra ve true neu player vua bi bong bong lam choang. */
    public boolean hitPlayer(Player player, float camY) {
        // Bong bong o duoi nuoc, khong the gay choang khi ca dang bay tren mat nuoc.
        if (player.isAirborne()) return false;
        for (Iterator<Bubble> it = bubbles.iterator(); it.hasNext();) {
            Bubble bubble = it.next();
            // Chua len vao vung nhin thi khong the gay choang.
            if (bubble.y < camY - VIEW_HEIGHT / 2f + bubble.size * 0.15f) continue;

            float rx = player.width() * 0.30f + bubble.size * 0.31f;
            float ry = player.getSize() * 0.30f + bubble.size * 0.31f;
            float dx = (player.getX() - bubble.x) / rx;
            float dy = (player.getY() - bubble.y) / ry;
            if (dx * dx + dy * dy <= 1f) {
                // Moi bong chi va cham 1 lan, khong gay stun nhieu frame.
                it.remove();
                if (player.stun(BUBBLE_STUN_DURATION, BUBBLE_STUN_IMMUNITY)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void draw(SpriteBatch batch) {
        batch.setColor(Color.WHITE);
        for (Bubble bubble : bubbles) {
            TextureRegion frame = frames.getKeyFrame(bubble.time, true);
            batch.draw(frame, bubble.x - bubble.size / 2f,
                    bubble.y - bubble.size / 2f, bubble.size, bubble.size);
        }
    }
}

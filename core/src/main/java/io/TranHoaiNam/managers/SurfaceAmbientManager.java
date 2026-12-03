package io.TranHoaiNam.managers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.config.WaterSurface;
import io.TranHoaiNam.entities.Player;

import java.util.ArrayList;
import java.util.List;

import static io.TranHoaiNam.config.GameConfig.*;

/**
 * Chuon chuon + buom bay theo dan nho tren mat bien (level 2).
 * Co the bi player DOP khi dang NHAY, cho diem nhu ca nho va ho tro combo x2.
 */
public class SurfaceAmbientManager {

    private static class Flyer {
        boolean dragonfly;
        float x, y, vx, vy, size, time, changeDirTimer;
        boolean faceRight;
    }

    public static class EatResult {
        public final int points;
        public final float x, y;
        public final String name;

        EatResult(int points, float x, float y, String name) {
            this.points = points;
            this.x = x;
            this.y = y;
            this.name = name;
        }
    }

    private final Animation<TextureRegion> dragonflyAnim;
    private final Animation<TextureRegion> butterflyAnim;
    private final List<Flyer> flyers = new ArrayList<>();
    private float currentCamX;

    public SurfaceAmbientManager(GameAssets assets) {
        dragonflyAnim = assets.gridAnimation("images/effects/dragonfly_sheet.png", 4, 2, 0.07f);
        butterflyAnim = assets.gridAnimation("images/effects/butterfly_sheet.png", 4, 2, 0.09f);
    }

    public void reset(float camX) {
        currentCamX = camX;
        flyers.clear();
        for (int i = 0; i < SURFACE_FLYER_COUNT; i++) {
            Flyer flyer = new Flyer();
            respawn(flyer, camX, true);
            flyers.add(flyer);
        }
    }

    public void update(float dt, float camX) {
        currentCamX = camX;
        for (Flyer flyer : flyers) {
            flyer.time += dt;
            flyer.changeDirTimer -= dt;
            if (flyer.changeDirTimer <= 0f) changeDirection(flyer);

            flyer.x += flyer.vx * dt;
            flyer.y += flyer.vy * dt;
            if (flyer.x < camX - VIEW_WIDTH / 2f - 180f
                    || flyer.x > camX + VIEW_WIDTH / 2f + 180f
                    || flyer.x < -100f || flyer.x > WORLD_WIDTH + 100f) {
                respawn(flyer, camX, false);
                continue;
            }

            // Gioi han do bay theo chinh mat song ve trong background, KHONG chia vung gia.
            float lower = WaterSurface.yAt(flyer.x) + SURFACE_FLYER_BOTTOM_MARGIN + flyer.size * 0.5f;
            float upper = WORLD_HEIGHT - SURFACE_FLYER_TOP_MARGIN - flyer.size * 0.5f;
            if (flyer.y < lower) {
                flyer.y = lower;
                flyer.vy = Math.abs(flyer.vy);
            } else if (flyer.y > upper) {
                flyer.y = upper;
                flyer.vy = -Math.abs(flyer.vy);
            }
            if (Math.abs(flyer.vx) > 1f) flyer.faceRight = flyer.vx > 0f;
        }
    }

    /** Va cham chi co hieu luc luc player dang nhay ra khoi mat nuoc. */
    public EatResult eatIfTouching(Player player) {
        if (!player.isAirborne() || player.isStunned()) return null;
        for (Flyer flyer : flyers) {
            float reachX = (player.width() + flyer.size) * 0.31f;
            float reachY = (player.getSize() + flyer.size) * 0.31f;
            if (Math.abs(player.getX() - flyer.x) <= reachX
                    && Math.abs(player.getY() - flyer.y) <= reachY) {
                EatResult result = new EatResult(
                        flyer.dragonfly ? DRAGONFLY_POINTS : BUTTERFLY_POINTS,
                        flyer.x, flyer.y + flyer.size * 0.5f,
                        flyer.dragonfly ? "DRAGONFLY" : "BUTTERFLY");
                // An xong thi hoi sinh con khac ngoai camera, khong spawn ngay tai cho.
                respawn(flyer, currentCamX, false);
                return result;
            }
        }
        return null;
    }

    private void changeDirection(Flyer flyer) {
        flyer.changeDirTimer = MathUtils.random(0.8f, 2.0f);
        float speed = MathUtils.random(SURFACE_FLYER_MIN_SPEED, SURFACE_FLYER_MAX_SPEED);
        float rad = MathUtils.random(-35f, 35f) * MathUtils.degreesToRadians;
        float dirX = flyer.faceRight ? 1f : -1f;
        flyer.vx = MathUtils.cos(rad) * speed * dirX;
        flyer.vy = MathUtils.sin(rad) * speed * 0.45f;
    }

    private void respawn(Flyer flyer, float camX, boolean anywhereInView) {
        flyer.dragonfly = MathUtils.randomBoolean();
        flyer.size = MathUtils.random(SURFACE_FLYER_MIN_SIZE, SURFACE_FLYER_MAX_SIZE);
        flyer.time = MathUtils.random(0f, 0.5f);
        flyer.faceRight = MathUtils.randomBoolean();
        if (anywhereInView) {
            float minX = Math.max(0f, camX - VIEW_WIDTH * 0.5f - 40f);
            float maxX = Math.min(WORLD_WIDTH, camX + VIEW_WIDTH * 0.5f + 40f);
            flyer.x = MathUtils.random(minX, Math.max(minX, maxX));
        } else {
            boolean fromLeft = MathUtils.randomBoolean();
            flyer.x = fromLeft ? camX - VIEW_WIDTH * 0.5f - MathUtils.random(20f, 120f)
                    : camX + VIEW_WIDTH * 0.5f + MathUtils.random(20f, 120f);
            flyer.faceRight = fromLeft;
        }
        // Mot so con bay sat mat nuoc de nguoi choi co the nhay len san.
        float low = WaterSurface.yAt(flyer.x) + SURFACE_FLYER_BOTTOM_MARGIN + flyer.size * 0.5f;
        float high = Math.min(WORLD_HEIGHT - SURFACE_FLYER_TOP_MARGIN - flyer.size * 0.5f,
                low + MathUtils.random(100f, 240f));
        flyer.y = MathUtils.random(low, Math.max(low, high));
        changeDirection(flyer);
        flyer.vx = Math.abs(flyer.vx) * (flyer.faceRight ? 1f : -1f);
    }

    public void draw(SpriteBatch batch) {
        batch.setColor(Color.WHITE);
        for (Flyer flyer : flyers) {
            io.TranHoaiNam.journal.JournalManager.observe(flyer.dragonfly?"dragonfly":"butterfly",flyer.x,flyer.y,flyer.size,flyer.size);
            Animation<TextureRegion> anim = flyer.dragonfly ? dragonflyAnim : butterflyAnim;
            TextureRegion frame = anim.getKeyFrame(flyer.time, true);
            float w = flyer.size * ((float) frame.getRegionWidth() / frame.getRegionHeight());
            float scaleX = flyer.faceRight ? 1f : -1f;
            batch.draw(frame, flyer.x - w / 2f, flyer.y - flyer.size / 2f,
                    w / 2f, flyer.size / 2f, w, flyer.size, scaleX, 1f, 0f);
        }
    }
}

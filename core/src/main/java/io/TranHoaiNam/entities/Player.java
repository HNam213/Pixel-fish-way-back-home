package io.TranHoaiNam.entities;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.assets.GameAssets.Action;
import io.TranHoaiNam.assets.GameAssets.SpriteSet;
import io.TranHoaiNam.config.WaterSurface;

import static io.TranHoaiNam.config.GameConfig.*;

/**
 * Player boi ve con tro.
 * Click trai: dash.
 * Nut giua: giu de nap luc nhay gan mat nuoc, tha ra de phong len khoi mat nuoc.
 */
public class Player {
    private final SpriteSet sprites;
    private float x, y, size, animationTime, attackTime, hurtTime;
    private float invulnerableTime, deathTime;
    private float dashCooldown, dashRemaining, dashX, dashY;
    private float stunRemaining, stunImmunity, stunAnimationAge;
    private boolean facingRight, moving;
    private int lives;

    // Jump / surface states.
    private boolean chargingJump;
    private boolean airborne;
    private float jumpCharge;
    private float airborneVX, airborneVY;
    private float visualRotation;
    private float jumpCooldown;
    private float landingImpact;
    private boolean respawning;
    private float respawnTargetY;
    private float respawnFallSpeed;

    private final float worldWidth, worldHeight;
    private final boolean firefish;
    private float speedFactor = 1f;
    public Player(SpriteSet sprites) { this(sprites, WORLD_WIDTH, WORLD_HEIGHT, false); }
    public Player(SpriteSet sprites, float worldWidth, float worldHeight, boolean firefish) {
        this.sprites = sprites;
        this.worldWidth = worldWidth; this.worldHeight = worldHeight; this.firefish = firefish;
        reset();
    }

    public void reset() {
        x = worldWidth / 2f;
        y = worldHeight / 2f;
        size = PLAYER_START_SIZE;
        speedFactor = 1f;
        animationTime = attackTime = hurtTime = invulnerableTime = deathTime = 0f;
        dashCooldown = dashRemaining = dashX = dashY = 0f;
        stunRemaining = stunImmunity = stunAnimationAge = 0f;
        moving = false;
        facingRight = false;
        lives = PLAYER_START_LIVES;
        chargingJump = false;
        airborne = false;
        jumpCharge = 0f;
        airborneVX = airborneVY = 0f;
        visualRotation = 0f;
        jumpCooldown = 0f;
        landingImpact = 0f;
        respawning = false;
        respawnTargetY = 0f;
        respawnFallSpeed = 0f;
    }

    /** Chi goi khi dang PLAYING va nguoi choi bam chuot trai. */
    public boolean tryDash(float aimX, float aimY) {
        if (dashCooldown > 0f || dashRemaining > 0f || isStunned() || airborne || chargingJump || respawning) {
            return false;
        }
        float dx = aimX - x;
        float dy = aimY - y;
        float d2 = dx * dx + dy * dy;
        if (d2 < 1f) return false;
        float invLength = 1f / (float) Math.sqrt(d2);
        dashX = dx * invLength;
        dashY = dy * invLength;
        dashRemaining = DASH_DISTANCE;
        dashCooldown = DASH_COOLDOWN;
        moving = true;
        if (Math.abs(dashX) > 0.04f) facingRight = dashX > 0f;
        return true;
    }

    public boolean canStartJump(float surfaceY) {
        return !respawning && !airborne && !chargingJump && jumpCooldown <= 0f && !isStunned()
                && Math.abs((surfaceY - WATER_SURFACE_PADDING) - (y + size / 2f)) <= JUMP_NEAR_SURFACE_RANGE;
    }

    public void beginJumpCharge(float surfaceY) {
        if (!canStartJump(surfaceY)) return;
        chargingJump = true;
        jumpCharge = 0f;
        dashRemaining = 0f;
        moving = false;
    }

    public void chargeJump(float dt) {
        if (chargingJump) jumpCharge = Math.min(JUMP_MAX_CHARGE, jumpCharge + dt);
    }

    public boolean isChargingJump() { return chargingJump; }
    public boolean isAirborne() { return airborne; }
    public float getJumpCharge() { return jumpCharge; }

    public void releaseJump(float aimX, float aimY) {
        if (!chargingJump) return;
        chargingJump = false;
        airborne = true;
        // Ease-in-out: giu lau cho cung suc nhay tu nhien, khong dot ngot.
        float factor = MathUtils.clamp(jumpCharge / JUMP_MAX_CHARGE, 0f, 1f);
        factor = factor * factor * (3f - 2f * factor);
        float dx = aimX - x;
        if (Math.abs(dx) < 3f) dx = facingRight ? 1f : -1f;
        float dirX = Math.signum(dx);
        if (dirX == 0f) dirX = facingRight ? 1f : -1f;
        facingRight = dirX > 0f;
        airborneVX = MathUtils.lerp(JUMP_MIN_FORWARD_SPEED, JUMP_MAX_FORWARD_SPEED, factor) * dirX;
        airborneVY = MathUtils.lerp(JUMP_MIN_UP_SPEED, JUMP_MAX_UP_SPEED, factor);
        jumpCharge = 0f;
        moving = true;
        // Khong doi vi tri tuc thi; ca bat dau bay theo van toc ban dau.
    }

    public void update(float dt, float aimX, float aimY, boolean surfaceLocked, float surfaceY) {
        dashCooldown = Math.max(0f, dashCooldown - dt);
        jumpCooldown = Math.max(0f, jumpCooldown - dt);
        landingImpact = 0f;
        if (respawning) {
            // Bay tu tren khung nhin xuong, khong flicker.
            respawnFallSpeed = Math.min(PLAYER_RESPAWN_FALL_SPEED, respawnFallSpeed + 1250f * dt);
            y = Math.max(respawnTargetY, y - respawnFallSpeed * dt);
            moving = true;
            animationTime += dt;
            if (y <= respawnTargetY + 0.01f) {
                respawning = false;
                moving = false;
                invulnerableTime = PLAYER_RESPAWN_IMMUNITY;
                respawnFallSpeed = 0f;
            }
            return;
        }
        boolean stunnedThisFrame = stunRemaining > 0f;
        stunRemaining = Math.max(0f, stunRemaining - dt);
        stunImmunity = Math.max(0f, stunImmunity - dt);
        if (stunnedThisFrame) {
            stunAnimationAge += dt;
            dashRemaining = 0f;
            moving = false;
            chargingJump = false;
            attackTime = Math.max(0f, attackTime - dt);
            hurtTime = Math.max(0f, hurtTime - dt);
            invulnerableTime = Math.max(0f, invulnerableTime - dt);
            visualRotation = MathUtils.lerp(visualRotation, 0f,
                    1f - (float) Math.exp(-JUMP_TILT_SMOOTHING * dt));
            animationTime += dt;
            return;
        }

        if (chargingJump) {
            // Khi giu nut giua, ca tu tu noi len sat mat nuoc truoc khi bat.
            float chargeSurfaceY = WaterSurface.yAt(x) - size / 2f - WATER_SURFACE_PADDING;
            if (surfaceLocked) {
                float ease = 1f - (float) Math.exp(-JUMP_CHARGE_RISE_SMOOTHING * dt);
                y = MathUtils.lerp(y, chargeSurfaceY, ease);
            }
            moving = false;
            visualRotation = MathUtils.lerp(visualRotation, 0f,
                    1f - (float) Math.exp(-JUMP_TILT_SMOOTHING * dt));
        } else if (airborne) {
            float oldVy = airborneVY;
            // Euler voi van toc trung binh cho quy dao parabol muot hon.
            airborneVY -= JUMP_GRAVITY * dt;
            float airDrag = (float) Math.exp(-JUMP_AIR_DRAG * dt);
            airborneVX *= airDrag;
            x += airborneVX * dt;
            y += (oldVy + airborneVY) * 0.5f * dt;
            x = MathUtils.clamp(x, width() / 2f, worldWidth - width() / 2f);
            float topLimit = worldHeight - size / 2f;
            if (y > topLimit) {
                y = topLimit;
                airborneVY = Math.min(0f, airborneVY);
            }
            float reentryY = WaterSurface.yAt(x) - size / 2f - WATER_SURFACE_PADDING;
            if (surfaceLocked && y <= reentryY && airborneVY <= 0f) {
                y = reentryY;
                landingImpact = Math.abs(airborneVY);
                airborne = false;
                airborneVX = airborneVY = 0f;
                jumpCooldown = JUMP_LANDING_COOLDOWN;
                moving = false;
                // Khong dat rotation = 0 ngay: tu tu thang bang trong nuoc.
            } else {
                float tiltRad = (float) Math.atan2(airborneVY,
                        Math.max(Math.abs(airborneVX), JUMP_TILT_HORIZONTAL_REFERENCE));
                float target = MathUtils.clamp(tiltRad * MathUtils.radiansToDegrees,
                        -JUMP_MAX_TILT_DEGREES, JUMP_MAX_TILT_DEGREES);
                // Theo huong than ca: nhay sang trai thi nghien theo chieu nguoc lai.
                if (!facingRight) target = -target;
                float ease = 1f - (float) Math.exp(-JUMP_TILT_SMOOTHING * dt);
                visualRotation = MathUtils.lerp(visualRotation, target, ease);
            }
        } else if (dashRemaining > 0f) {
            float step = Math.min(dashRemaining, DASH_DISTANCE / DASH_DURATION * dt);
            float prevX = x, prevY = y;
            x += dashX * step;
            y += dashY * step;
            keepInsideWorld(surfaceLocked, surfaceY);
            dashRemaining -= step;
            moving = true;
            if (Math.abs(x - prevX - dashX * step) > 0.01f
                    || Math.abs(y - prevY - dashY * step) > 0.01f) {
                dashRemaining = 0f;
            }
        } else {
            float dx = aimX - x;
            float dy = aimY - y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            moving = distance > PLAYER_MOUSE_DEADZONE;
            if (moving) {
                if (Math.abs(dx) > 2f) facingRight = dx > 0f;
                float step = Math.min(PLAYER_SPEED * speedFactor * dt,
                        Math.max(0f, distance - PLAYER_MOUSE_DEADZONE));
                x += dx / distance * step;
                y += dy / distance * step;
            }
            keepInsideWorld(surfaceLocked, surfaceY);
        }

        if (!airborne && !chargingJump) {
            float ease = 1f - (float) Math.exp(-JUMP_TILT_SMOOTHING * dt);
            visualRotation = MathUtils.lerp(visualRotation, 0f, ease);
        }
        attackTime = Math.max(0f, attackTime - dt);
        hurtTime = Math.max(0f, hurtTime - dt);
        invulnerableTime = Math.max(0f, invulnerableTime - dt);
        animationTime += dt;
    }

    private void keepInsideWorld(boolean surfaceLocked, float surfaceY) {
        x = MathUtils.clamp(x, width() / 2f, worldWidth - width() / 2f);
        float minY = size / 2f;
        float maxY = worldHeight - size / 2f;
        if (surfaceLocked) {
            maxY = Math.min(maxY, WaterSurface.yAt(x) - size / 2f - WATER_SURFACE_PADDING);
        }
        y = MathUtils.clamp(y, minY, maxY);
        // Giu goc nghieng tu buoc nhay va se duoc lam muot trong update().
    }

    /** Map 3: bi moc cau keo thang len. Tam khoa dieu khien de theo chieu doc cua day. */
    public void updateHooked(float dt, float xOnHook, float yOnHook) {
        x = MathUtils.clamp(xOnHook, width() / 2f, worldWidth - width() / 2f);
        y = MathUtils.clamp(yOnHook, size / 2f, worldHeight - size / 2f);
        moving = true;
        attackTime = 0f;
        hurtTime = sprites.hurt.getAnimationDuration(); // loop animation giay giua khi bi keo
        animationTime += dt;
        dashRemaining = 0f;
        stunRemaining = 0f;
        chargingJump = airborne = false;
        visualRotation = 0f;
    }

    public void attack() {
        attackTime = sprites.attack.getAnimationDuration();
        animationTime = 0f;
    }

    public void grow() {
        size *= PLAYER_GROWTH;
    }

    public boolean canBeHurt() { return !respawning && invulnerableTime <= 0f; }
    public boolean isRespawning() { return respawning; }
    public boolean isInvulnerable() { return respawning || invulnerableTime > 0f; }

    /** Mat mot mang khi bi CA LON AN tai mieng, roi roi tu tren xuong. */
    public void eatenByPredator(float cameraX, float cameraY, float viewH,
                                boolean waterSurface) {
        if (!canBeHurt()) return;
        lives--;
        attackTime = hurtTime = 0f;
        dashRemaining = 0f;
        chargingJump = airborne = false;
        airborneVX = airborneVY = 0f;
        stunRemaining = 0f;
        visualRotation = 0f;
        if (lives <= 0) {
            respawning = false;
            deathTime = 0f;
            return;
        }
        x = MathUtils.clamp(cameraX, width() / 2f, worldWidth - width() / 2f);
        float target = MathUtils.clamp(cameraY, size / 2f + 20f,
                worldHeight - size / 2f - 20f);
        if (waterSurface) {
            target = Math.min(target,
                    WaterSurface.yAt(x) - size / 2f - WATER_SURFACE_PADDING - 45f);
        }
        respawnTargetY = MathUtils.clamp(target, size / 2f + 10f,
                worldHeight - size / 2f - 10f);
        float screenTopY = Math.min(worldHeight - size / 2f,
                cameraY + viewH / 2f - size / 2f * 0.1f);
        y = Math.max(respawnTargetY + 50f, screenTopY);
        y = Math.min(y, worldHeight - size / 2f);
        respawning = true;
        respawnFallSpeed = 30f;
        invulnerableTime = PLAYER_RESPAWN_IMMUNITY;
        animationTime = 0f;
        moving = true;
    }

    public void hurt() {
        if (!canBeHurt()) return;
        lives--;
        hurtTime = sprites.hurt.getAnimationDuration();
        invulnerableTime = 1.5f;
        animationTime = 0f;
        deathTime = 0f;
        chargingJump = false;
        airborne = false;
        airborneVX = airborneVY = 0f;
        visualRotation = 0f;
    }

    /** Man 2: khi bong bong cham player, choang 1 giay, khong tru mang. */
    public boolean stun(float duration, float immunity) {
        if (stunRemaining > 0f || stunImmunity > 0f || respawning) return false;
        stunRemaining = duration;
        stunAnimationAge = 0f;
        stunImmunity = immunity;
        animationTime = 0f; // Bat dau animation mat X khi choang.
        dashRemaining = 0f;
        moving = false;
        chargingJump = false;
        airborne = false;
        airborneVX = airborneVY = 0f;
        visualRotation = 0f;
        return true;
    }

    public void setSpeedFactor(float factor) { speedFactor = MathUtils.clamp(factor, .2f, 1f); }
    public void exhaustSuction() { stunImmunity = 0f; stun(1f, 1f); }
    public boolean isStunned() { return stunRemaining > 0f; }
    public float getStunRemaining() { return stunRemaining; }

    public void updateDeath(float dt) { deathTime += dt; }
    /** Danh cho viec dat vi tri spawn theo tung man (vi du: spawn Map 2 duoi nuoc). */
    public void setPosition(float spawnX, float spawnY) {
        x = MathUtils.clamp(spawnX, width() / 2f, worldWidth - width() / 2f);
        y = MathUtils.clamp(spawnY, size / 2f, worldHeight - size / 2f);
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public float getSize() { return size; }
    public float width() { return size * sprites.aspectRatio; }
    public int getLives() { return lives; }
    public float getDashCooldown() { return dashCooldown; }
    public boolean isDashing() { return dashRemaining > 0f; }
    public boolean isMoving() { return moving; }
    public boolean isFacingRight() { return facingRight; }
    public float getRotation() { return visualRotation; }

    /** Ghi nhan duy nhat mot lan luc ca cham lai mat nuoc. */
    public float consumeLandingImpact() {
        float impact = landingImpact;
        landingImpact = 0f;
        return impact;
    }

    public void draw(SpriteBatch batch, GameAssets assets, boolean dead) {
        Action action = dead ? Action.DEATH
                : stunRemaining > 0f ? Action.STUN
                : hurtTime > 0f ? Action.HURT
                : attackTime > 0f ? Action.ATTACK
                : moving ? Action.WALK : Action.IDLE;
        if (!dead && !firefish) assets.drawPlayerAura(batch, x, y, width(), size);
        // Moi lan an bat dau tu frame 0, khong duoc dung dong ho boi toan cuc.
        float frameTime = animationTime;
        if (dead) frameTime = deathTime;
        else if (action == Action.ATTACK)
            frameTime = Math.max(0f, sprites.attack.getAnimationDuration() - attackTime);
        else if (action == Action.STUN)
            frameTime = stunAnimationAge;
        assets.drawSprite(batch, sprites, action,
                frameTime, x, y, width(), size, facingRight, firefish || ORIGINAL_FACES_RIGHT,
                visualRotation, 1f);
    }
}

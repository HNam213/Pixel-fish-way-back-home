package io.TranHoaiNam.entities;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.assets.GameAssets.Action;
import io.TranHoaiNam.assets.GameAssets.SpriteSet;
import io.TranHoaiNam.config.GameConfig.FishType;
import io.TranHoaiNam.config.WaterSurface;

import static io.TranHoaiNam.config.GameConfig.*;

/** AI ba trang thai: WANDER, CHASE, FLEE. Toa do tinh theo TOAN BO map. */
public class EnemyFish {
    public enum AIState { WANDER, CHASE, FLEE }

    private final FishType type;
    private final SpriteSet sprites;
    private final boolean aggressivePredator;
    private final boolean surfaceLocked;
    private final boolean levelTwo;
    private float x, y, vx, vy, targetVX, targetVY;
    private float time, deathTime, wanderTimer, biteRemaining, biteCooldown;
    private float jellyStunTime, jellyStunImmunity, stunAnimationTime;
    private boolean facingRight, dying, swallowed;
    private float panicLeft, panicCooldown, panicVX, panicVY;
    private AIState state = AIState.WANDER;

    private final float worldWidth, worldHeight;
    private final boolean reef;
    private final boolean chapterOne;
    public EnemyFish(FishType type, SpriteSet sprites, int level) {
        this(type, sprites, level, WORLD_WIDTH, WORLD_HEIGHT);
    }
    public EnemyFish(FishType type, SpriteSet sprites, int level, float worldWidth, float worldHeight) {
        this.worldWidth = worldWidth; this.worldHeight = worldHeight; reef = level >= 5; chapterOne=level<=4 && type.path.startsWith("images/chapter1/");
        this.type = type;
        this.sprites = sprites;
        this.levelTwo = level == 2;
        this.surfaceLocked = levelTwo && type.habitat == Habitat.WATER;
        // Map 2: ca to luon co y thuc san moi, ca vua co 70% kha nang, khong doi Map 1.
        aggressivePredator = type.size >= 100f
                && MathUtils.random() < (levelTwo
                    ? (type.size >= 150f ? 1f : 0.70f)
                    : AGGRESSIVE_PREDATOR_CHANCE);
        facingRight = MathUtils.randomBoolean();
        vx = facingRight ? type.speed : -type.speed;
        targetVX = vx;
        wanderTimer = MathUtils.random(1f, 3f);
    }

    public void placeAt(float spawnX, float spawnY, boolean swimsRight) {
        x = spawnX;
        y = clampY(spawnY);
        facingRight = swimsRight;
        vx = swimsRight ? type.speed : -type.speed;
        vy = 0f;
        targetVX = vx;
        targetVY = 0f;
        wanderTimer = MathUtils.random(1.2f, 2.5f);
    }

    public String journalId(){return io.TranHoaiNam.journal.JournalManager.fishId(type.path);}
    public boolean isType(FishType fishType) { return type == fishType; }
    public int getPoints() { return type.points; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getSize() { return type.size; }
    public float width() { return type.size * sprites.aspectRatio; }
    public boolean isDying() { return dying; }
    public boolean isStunned() { return jellyStunTime > 0f; }

    /** Map 4: moi ca co thoi gian choang va mien nhiem cua rieng no. */
    public boolean stunByJelly(float duration) {
        if (dying || isStunned() || jellyStunImmunity > 0f) return false;
        jellyStunTime = duration;
        jellyStunImmunity = duration + 1.35f;
        stunAnimationTime = 0f;
        biteRemaining = 0f;
        state = AIState.WANDER;
        vx *= 0.25f;
        vy *= 0.25f;
        targetVX = targetVY = 0f;
        return true;
    }
    public boolean isFacingRight() { return facingRight; }
    public float getMovementSpeed() { return (float) Math.sqrt(vx * vx + vy * vy); }
    public AIState getAIState() { return state; }

    // Tam ca lon duoc vuot bien mot phan de mieng co the cham Player o ria map.
    private float minWorldX(){return type.size>=90f?-width()*.42f:width()*.5f;}
    private float maxWorldX(){return worldWidth-minWorldX();}
    private float minWorldY(){return type.size>=90f?type.size*.08f:type.size*.5f;}
    private float mouthOffset(){return width()*(levelTwo&&type.size>=140f?.31f:type.size>=220f?.315f:.34f);}
    public void pullToward(float tx, float ty, float maxStep) {
        if (dying) return;
        float dx=tx-x, dy=ty-y, dist=(float)Math.sqrt(dx*dx+dy*dy);
        if (dist<.01f) return;
        float step=Math.min(dist,maxStep);
        x=MathUtils.clamp(x+dx/dist*step,minWorldX(),maxWorldX());
        y=clampY(y+dy/dist*step);
    }
    /** Map 6: boi tan loan that su, khong chi doi toa do tuc thoi. */
    public void panicFrom(float dangerX, float dangerY) {
        if (dying || isStunned() || panicCooldown > 0f || type.size >= 90f) return;
        float angle = MathUtils.atan2(y-dangerY,x-dangerX) + MathUtils.random(-.52f,.52f);
        if (Math.abs(x-dangerX)+Math.abs(y-dangerY)<1f) angle=MathUtils.random(0f,MathUtils.PI2);
        float speed=Math.max(type.speed*2.2f,310f);
        panicVX=MathUtils.cos(angle)*speed; panicVY=MathUtils.sin(angle)*speed;
        panicLeft=MathUtils.random(1.8f,2.4f); panicCooldown=panicLeft+1.2f;
        state=AIState.FLEE;
    }
    public boolean isPanicking(){return panicLeft>0f && !dying && !isStunned();}
    public void die() {
        swallowedByFish();
    }

    /** Con moi bien mat ngay khi nam trong mieng ca lon. */
    public void swallowedByFish() {
        dying = true;
        swallowed = true;
        deathTime = sprites.death.getAnimationDuration();
    }

    /** Chi ca trung binh tro len moi co quyen san ca nho. */
    public boolean canEatSmallerFish() {
        return !dying && !isStunned() && type.size >= 100f && biteCooldown <= 0f;
    }

    public boolean smallerThan(EnemyFish predator) {
        return !dying && this != predator
                && getSize() < predator.getSize() * PREDATION_SIZE_RATIO;
    }

    public void beginBite() {
        if (dying || isStunned()) return;
        biteRemaining = sprites.attack.getAnimationDuration();
        biteCooldown = MathUtils.random(4.0f, 7.0f);
    }

    /** Khi player cham dung vung mieng, ca lon luon phat Bite. */
    public void bitePlayer() {
        if (!dying && !isStunned()) {
            biteRemaining = sprites.attack.getAnimationDuration();
            biteCooldown = Math.max(biteCooldown, 1.3f);
        }
    }

    /** Hitbox mieng o phia DAU, phan than va duoi khong gay nguy hiem. */
    public boolean headTouches(float otherX, float otherY, float otherW, float otherH) {
        if (dying || isStunned()) return false;
        float dir = facingRight ? 1f : -1f;
        boolean largeMap2=levelTwo&&type.size>=140f, huge=type.size>=220f;
        float forward=(otherX-x)*dir;
        if(forward<width()*(largeMap2||huge?.26f:.23f))return false;
        float mouthX=x+dir*mouthOffset();
        float radiusX=Math.max(8f,width()*(largeMap2||huge?.060f:.085f))+otherW*(largeMap2||huge?.10f:.16f);
        float mouthY=y+(largeMap2?type.size*.05f:0f);
        float radiusY=type.size*(largeMap2||huge?.15f:.18f)+otherH*(largeMap2||huge?.10f:.15f);
        float xx = (otherX - mouthX) / Math.max(radiusX, 1f);
        float yy = (otherY - mouthY) / Math.max(radiusY, 1f);
        return xx * xx + yy * yy <= 1f;
    }

    public boolean update(float dt, Player player) {
        return update(dt, player, true);
    }

    public boolean update(float dt, Player player, boolean mayChase) {
        time += dt;
        panicCooldown=Math.max(0f,panicCooldown-dt);
        biteRemaining = Math.max(0f, biteRemaining - dt);
        biteCooldown = Math.max(0f, biteCooldown - dt);
        jellyStunImmunity = Math.max(0f, jellyStunImmunity - dt);
        if (dying) {
            deathTime += dt;
            return deathTime < sprites.death.getAnimationDuration();
        }
        // Ca dich khi cham sua: ngung AI, khong duoi/an va troi cham.
        // Giam timer trong update, khong de sứa khoa ca lien tuc.
        if (jellyStunTime > 0f) {
            panicLeft=0f;
            jellyStunTime = Math.max(0f, jellyStunTime - dt);
            stunAnimationTime += dt;
            vx *= (float)Math.exp(-5.0f * dt);
            vy *= (float)Math.exp(-5.0f * dt);
            x = MathUtils.clamp(x + vx*dt, minWorldX(), maxWorldX());
            y = MathUtils.clamp(y + vy*dt, minWorldY(), maxAllowedY());
            if (jellyStunTime <= 0f) chooseDirection();
            return true;
        }

        if(panicLeft>0f){
            panicLeft=Math.max(0f,panicLeft-dt);
            state=AIState.FLEE;
            float lo=minWorldX(),hi=maxWorldX(), bottom=minWorldY(),top=maxAllowedY();
            if(x<=lo+22f && panicVX<0 || x>=hi-22f && panicVX>0)panicVX=-panicVX;
            if(y<=bottom+22f && panicVY<0 || y>=top-22f && panicVY>0)panicVY=-panicVY;
            float k=1f-(float)Math.exp(-14f*dt);
            vx=MathUtils.lerp(vx,panicVX,k);vy=MathUtils.lerp(vy,panicVY,k);
            x=MathUtils.clamp(x+vx*dt,lo,hi);y=MathUtils.clamp(y+vy*dt,bottom,top);
            if(Math.abs(vx)>2f)facingRight=vx>0f;
            if(panicLeft<=0f)chooseDirection();
            return true;
        }
        float dx = player.getX() - x;
        float dy = player.getY() - y;
        float d2 = dx * dx + dy * dy;

        boolean shouldFlee = type.size < player.getSize() * CAN_EAT_RATIO
                && d2 < FLEE_DISTANCE * FLEE_DISTANCE;
        float chaseRadius = (levelTwo ? CHASE_DISTANCE * 1.55f : CHASE_DISTANCE) + width()*.35f;
        boolean shouldChase = mayChase && aggressivePredator
                && !player.isAirborne() && !player.isInvulnerable()
                && type.size > player.getSize() * CHASE_SIZE_ADVANTAGE
                && d2 < chaseRadius * chaseRadius;

        // Bite chi phat khi THUC SU an con moi hoac cham dau Player.
        if (shouldFlee || shouldChase) {
            if(shouldChase){
                if(state!=AIState.CHASE || Math.abs(dx)>width()*.10f)facingRight=dx>=0f;
                // Dua mieng, khong phai tam than, toi vi tri cua Player.
                dx-= (facingRight?1f:-1f)*mouthOffset();
                if(levelTwo&&type.size>=140f)dy-=type.size*.05f;
                d2=dx*dx+dy*dy;
            }
            state = shouldFlee ? AIState.FLEE : AIState.CHASE;
            float length = (float) Math.sqrt(Math.max(d2, 1f));
            float sign = shouldFlee ? -1f : 1f;
            float speed = type.speed * (shouldFlee
                    ? FLEE_SPEED_MULTIPLIER : CHASE_SPEED_MULTIPLIER);
            if (shouldChase && type.size >= 165f) speed += LARGE_FISH_CHASE_BONUS;
            if(shouldChase) speed=Math.min(speed,Math.max(0f,length*6f));
            targetVX = sign * dx / length * speed;
            targetVY = sign * dy / length * speed * (levelTwo && shouldChase ? 1.30f : 0.85f);
        } else {
            if (state != AIState.WANDER) {
                state = AIState.WANDER;
                chooseDirection();
            } else {
                wanderTimer -= dt;
                if (wanderTimer <= 0f) chooseDirection();
            }
        }

        float minX = minWorldX(), maxX = maxWorldX();
        float minY = minWorldY(), maxY = maxAllowedY();
        // Chi ep quay vao trong khi boi tu do. Khi san moi, cho phep tiep can 4 bien.
        if (!shouldChase) {
            float innerX=width()*.16f, innerY=type.size*.20f;
            if (x < innerX) targetVX = Math.abs(type.speed);
            if (x > worldWidth-innerX) targetVX = -Math.abs(type.speed);
            if (y < minY+Math.min(18f,innerY)) targetVY = Math.abs(type.speed*.45f);
            if (y > maxY-Math.min(18f,innerY)) targetVY = -Math.abs(type.speed*.45f);
        }

        float steering = 1f - (float) Math.exp(-4.8f * dt);
        vx = MathUtils.lerp(vx, targetVX, steering);
        vy = MathUtils.lerp(vy, targetVY, steering);
        x += vx * dt;
        y += vy * dt;

        x = MathUtils.clamp(x, minX, maxX);
        y = MathUtils.clamp(y, minY, maxAllowedY());
        if (surfaceLocked && y >= maxAllowedY() && vy > 0f) vy = 0f;
        if (!shouldChase && Math.abs(vx) > 2f) facingRight = vx > 0f;
        return true;
    }

    private float clampY(float value) {
        return MathUtils.clamp(value, minWorldY(), maxAllowedY());
    }

    private float maxAllowedY() {
        float maxY = worldHeight - (type.size>=90f?type.size*.08f:type.size*.5f);
        if (surfaceLocked) {
            // Ca lon co than dai: trong sprite phan dau o gan giua chieu cao.
            // Dung nang nua kich thuoc len lam Cod/Lumpfish dung rat xa mat nuoc.
            // Gioi han theo vung hinh co than ca giup dau tiep can Player sat song.
            float clearance;
            if (levelTwo) {
                // Map 2: cho ca vua/lon len sat mat nuoc hon, khong bi chan boi "vach vo hinh".
                clearance = type.size >= 90f ? type.size * 0.08f : type.size * 0.24f;
            } else {
                clearance = type.size * 0.50f;
            }
            maxY = Math.min(maxY, WaterSurface.yAt(x) - clearance - WATER_SURFACE_PADDING);
        }
        return maxY;
    }

    private void chooseDirection() {
        wanderTimer = MathUtils.random(1.2f, 3.5f);
        float direction = MathUtils.randomBoolean() ? 1f : -1f;
        targetVX = direction * type.speed * MathUtils.random(0.70f, 1.15f);
        targetVY = type.speed * MathUtils.random(-0.50f, 0.50f);
    }

    public void draw(SpriteBatch batch, GameAssets assets) {
        if (dying || swallowed) return;
        Action action = dying ? Action.HURT : isStunned() ? Action.STUN
                : biteRemaining > 0f ? Action.ATTACK
                : (chapterOne || reef) && getMovementSpeed() < type.speed * .30f ? Action.IDLE : Action.WALK;
        float animT = dying ? deathTime : isStunned() ? stunAnimationTime
                : biteRemaining > 0f ? sprites.attack.getAnimationDuration() - biteRemaining : time;
        // Bong do tai runtime, mo rat nhe de khong tao bong xanh gia.
        if (!dying && !reef && !chapterOne) {
            assets.drawFishShadow(batch, sprites, action, animT,
                    x, y, width(), type.size, facingRight, type.originalFacesRight);
        }
        assets.drawSprite(batch, sprites, action, animT,
                x, y, width(), type.size,
                facingRight, type.originalFacesRight,
                isStunned() ? 4.5f*MathUtils.sin(stunAnimationTime*12f)
                        : MathUtils.clamp(vy / Math.max(type.speed, 1f), -1f, 1f) * 7f,
                dying ? 0.85f : 1f);
        if (isPanicking()) {
            float dir=facingRight?1f:-1f;
            batch.setColor(.65f,.94f,1f,.60f);
            for(int i=0;i<3;i++){
                float tx=x-dir*(width()*.46f+9+i*7),ty=y+(i-1)*getSize()*.18f;
                batch.draw(assets.solid(),tx-7,ty,14+i*3,2.5f);
            }
            // Dấu ! nhỏ xuất hiện ở đầu đợt hoảng loạn.
            if(panicLeft>1.45f){batch.setColor(1f,.66f,.20f,1f);float fy=y+getSize()*.55f+8;
                batch.draw(assets.solid(),x-1.5f,fy+4,3f,8f);batch.draw(assets.solid(),x-1.5f,fy,3f,3f);}
            batch.setColor(1f,1f,1f,1f);
        }
        if (isStunned()) {
            // May hat sang xanh quanh dau: Player va ca dich dung co che choang nhu nhau.
            batch.setColor(0.45f, 0.95f, 1f, 0.9f);
            float dir = facingRight ? 1f : -1f;
            float fx = x + dir * width() * 0.26f;
            float fy = y + type.size * 0.38f;
            float ox = 5f * MathUtils.sin(stunAnimationTime * 7f);
            batch.draw(assets.solid(), fx-3f+ox, fy+6f, 6f, 6f);
            batch.draw(assets.solid(), fx+9f-ox, fy+18f, 4f, 4f);
            batch.setColor(1f,1f,1f,1f);
        }
    }
}

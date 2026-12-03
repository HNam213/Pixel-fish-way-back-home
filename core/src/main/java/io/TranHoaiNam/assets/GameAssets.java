package io.TranHoaiNam.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.HashMap;
import java.util.Map;

import static io.TranHoaiNam.config.GameConfig.*;

/** Tai anh don, bo 5 trang thai cu, sprite sheet 1 hay nhieu hang. */
public class GameAssets {
    private final Map<String, Texture> textures = new HashMap<>();
    private final AssetManager preloaded;
    private boolean disposed;
    private final Texture solid;
    private final Texture playerAura;

    public enum Action { IDLE, WALK, ATTACK, HURT, STUN, DEATH }

    public static class SpriteSet {
        public final Animation<TextureRegion> idle, walk, attack, hurt, stun, death;
        public final float aspectRatio;

        SpriteSet(GameAssets loader, String folder, int walkFrames) {
            idle = loader.animation(folder + "Idle.png", IDLE_FRAMES, 0.16f);
            walk = loader.animation(folder + "Walk.png", walkFrames, 0.11f);
            attack = loader.animation(folder + "Attack.png", ATTACK_FRAMES, 0.09f);
            hurt = loader.animation(folder + "Hurt.png", HURT_FRAMES, 0.13f);
            stun = hurt;
            death = loader.animation(folder + "Death.png", DEATH_FRAMES, 0.13f);
            TextureRegion frame = walk.getKeyFrame(0f);
            aspectRatio = (float) frame.getRegionWidth() / frame.getRegionHeight();
        }

        SpriteSet(Animation<TextureRegion> swim) {
            idle = walk = attack = hurt = stun = death = swim;
            TextureRegion frame = swim.getKeyFrame(0f);
            aspectRatio = (float) frame.getRegionWidth() / frame.getRegionHeight();
        }

        SpriteSet(GameAssets loader, String folder, int columns, int rows) {
            // Player 24 frame/sheet 192x144. Mọi frame chung khuôn, alpha nhị phân, texture Nearest.
            // columns/rows lay tu GameConfig, khong cat theo 8 frame nhu ban cu.
            idle = loader.gridAnimation(folder + "Idle/Idle_sheet.png", columns, rows, 0.085f);
            walk = loader.gridAnimation(folder + "Swim/Swim_sheet.png", columns, rows, 0.044f);
            attack = loader.gridAnimation(folder + "Bite/Bite_sheet.png", columns, rows, 0.022f);
            hurt = loader.gridAnimation(folder + "Thrash/Thrash_sheet.png", columns, rows, 0.043f);
            stun = loader.gridAnimation(folder + "Stun/Stun_sheet.png", columns, rows, 0.042f);
            TextureRegion[] thrashFrames = hurt.getKeyFrames();
            death = new Animation<>(0.16f, thrashFrames[thrashFrames.length - 1]);
            TextureRegion frame = walk.getKeyFrame(0f);
            aspectRatio = (float) frame.getRegionWidth() / frame.getRegionHeight();
        }

        SpriteSet(Animation<TextureRegion> idleAnim, Animation<TextureRegion> swimAnim,
                  Animation<TextureRegion> biteAnim, Animation<TextureRegion> stunnedAnim) {
            idle = idleAnim;
            walk = swimAnim;
            attack = biteAnim;
            hurt = stun = death = stunnedAnim;
            TextureRegion f = swimAnim.getKeyFrame(0f);
            aspectRatio = (float) f.getRegionWidth() / Math.max(1, f.getRegionHeight());
        }

        SpriteSet(Animation<TextureRegion> idleAnim, Animation<TextureRegion> swimAnim,
                  Animation<TextureRegion> biteAnim, Animation<TextureRegion> stunAnim,
                  Animation<TextureRegion> thrashAnim) {
            idle=idleAnim; walk=swimAnim; attack=biteAnim; stun=stunAnim; hurt=thrashAnim;
            death=thrashAnim;
            TextureRegion frame=walk.getKeyFrame(0f);
            aspectRatio=(float)frame.getRegionWidth()/frame.getRegionHeight();
        }

        public Animation<TextureRegion> animation(Action action) {
            switch (action) {
                case WALK: return walk;
                case ATTACK: return attack;
                case HURT: return hurt;
                case STUN: return stun;
                case DEATH: return death;
                default: return idle;
            }
        }
    }

    public GameAssets() { this(null); }

    public GameAssets(AssetManager preloaded) {
        this.preloaded=preloaded;
        Pixmap p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE);
        p.fill();
        solid = new Texture(p);
        p.dispose();
        Pixmap halo = new Pixmap(96, 96, Pixmap.Format.RGBA8888);
        for (int yy = 0; yy < 96; yy++) for (int xx = 0; xx < 96; xx++) {
            float dx = (xx - 47.5f) / 47.5f;
            float dy = (yy - 47.5f) / 47.5f;
            float radius = (float)Math.sqrt(dx * dx + dy * dy);
            float alpha = Math.max(0f, 1f - radius);
            halo.setColor(1f, 1f, 1f, alpha * alpha * 0.35f);
            halo.drawPixel(xx, yy);
        }
        playerAura = new Texture(halo);
        playerAura.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        halo.dispose();
    }

    public Texture solid() { return solid; }

    /** Vien phat quang xanh-vang NHẸ, co alpha mo dan va khong ve them nen sau sprite. */
    public void drawPlayerAura(SpriteBatch batch, float cx, float cy, float width, float height) {
        float d = Math.max(width, height) * 2.35f;
        batch.setColor(0.28f, 0.86f, 1f, 0.48f);
        batch.draw(playerAura, cx - d / 2f, cy - d / 2f, d, d);
        batch.setColor(Color.WHITE);
    }

    public SpriteSet loadSprites(String folder, int walkFrames) {
        return new SpriteSet(this, folder, walkFrames);
    }

    /** Bo ca nhiet doi chuong 1: 5 action, moi action 24 frame 6x4. */
    public SpriteSet loadChapterOneFish(String folder) {
        return new SpriteSet(gridAnimation(folder+"Idle.png",6,4,.085f),
                gridAnimation(folder+"Swim.png",6,4,.048f),
                gridAnimation(folder+"Bite.png",6,4,.024f),
                gridAnimation(folder+"Stun.png",6,4,.043f),
                gridAnimation(folder+"Thrash.png",6,4,.043f));
    }

    public SpriteSet loadReefFish(String path) {
        return new SpriteSet(gridAnimation(path,24,1,0.055f));
    }

    public SpriteSet loadStillImage(String png) {
        return new SpriteSet(new Animation<>(0.15f,
                new TextureRegion(texture(png))));
    }

    public SpriteSet loadSwimSheet(String png, int columns, int rows) {
        return new SpriteSet(gridAnimation(png, columns, rows, 0.115f));
    }

    public SpriteSet loadPlayerSheets(String folder, int columns, int rows) {
        return new SpriteSet(this, folder, columns, rows);
    }

    /** Four separate crisp sprite strips; 8 swim/idle/stun frames and 6 bite frames. */
    public SpriteSet loadFishSpecies(String folder) {
        return new SpriteSet(
                gridAnimation(folder + "Idle.png", 8, 1, 0.16f),
                gridAnimation(folder + "Swim.png", 8, 1, 0.095f),
                gridAnimation(folder + "Bite.png", 6, 1, 0.090f),
                gridAnimation(folder + "Stun.png", 8, 1, 0.11f));
    }

    public Texture texture(String... paths) {
        FileHandle file = null;
        for (String path : paths) {
            FileHandle candidate = Gdx.files.internal(path);
            if (candidate.exists()) {
                file = candidate;
                break;
            }
        }
        if (file == null) throw new IllegalArgumentException("Missing asset: " + paths[0]);
        if (preloaded != null && preloaded.isLoaded(file.path(), Texture.class))
            return preloaded.get(file.path(), Texture.class);
        Texture result = textures.get(file.path());
        if (result == null) {
            result = new Texture(file);
            result.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put(file.path(), result);
        }
        return result;
    }

    /** Sprite sheet mot hang nhu bo ca /1 /2 /3 /5 /6 cu. */
    public Animation<TextureRegion> animation(String path, int count, float duration) {
        return gridAnimation(path, count, 1, duration);
    }

    /** Cat sprite sheet theo luoi cot/hang, doc tung hang tu trai sang phai. */
    public Animation<TextureRegion> gridAnimation(String path, int columns,
                                                   int rows, float duration) {
        Texture sheet = texture(path);
        if (columns <= 0 || rows <= 0 ||
                sheet.getWidth() % columns != 0 ||
                sheet.getHeight() % rows != 0) {
            throw new IllegalArgumentException("Sai luoi frame: " + path +
                    " (" + sheet.getWidth() + "x" + sheet.getHeight() +
                    ", cot=" + columns + ", hang=" + rows + ")");
        }
        int frameWidth = sheet.getWidth() / columns;
        int frameHeight = sheet.getHeight() / rows;
        TextureRegion[] frames = new TextureRegion[columns * rows];
        int index = 0;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                frames[index++] = new TextureRegion(sheet,
                        col * frameWidth, row * frameHeight,
                        frameWidth, frameHeight);
            }
        }
        return new Animation<>(duration, frames);
    }

    public void drawSprite(SpriteBatch batch, SpriteSet sprites, Action action,
                           float time, float cx, float cy, float w, float h,
                           boolean faceRight, float opacity) {
        drawSprite(batch, sprites, action, time, cx, cy, w, h,
                faceRight, ORIGINAL_FACES_RIGHT, 0f, opacity);
    }

    public void drawSprite(SpriteBatch batch, SpriteSet sprites, Action action,
                           float time, float cx, float cy, float w, float h,
                           boolean faceRight, boolean originalFacesRight,
                           float rotation, float opacity) {
        boolean loop = action == Action.WALK || action == Action.IDLE || action == Action.STUN;
        TextureRegion frame = sprites.animation(action).getKeyFrame(time, loop);
        float scaleX = (faceRight == originalFacesRight) ? 1f : -1f;
        batch.setColor(1f, 1f, 1f, opacity);
        batch.draw(frame, cx - w / 2f, cy - h / 2f,
                w / 2f, h / 2f, w, h, scaleX, 1f, rotation);
        batch.setColor(Color.WHITE);
    }

    /** Do bong nhe tai runtime, khong ve blob xanh to o phia sau ca. */
    public void drawFishShadow(SpriteBatch batch, SpriteSet sprites, Action action,
                               float time, float cx, float cy, float w, float h,
                               boolean facingRight, boolean originalFacesRight) {
        boolean loop = action == Action.WALK || action == Action.IDLE || action == Action.STUN;
        TextureRegion frame = sprites.animation(action).getKeyFrame(time, loop);
        float flip = facingRight == originalFacesRight ? 1f : -1f;
        batch.setColor(0.045f, 0.075f, 0.080f, 0.18f);
        batch.draw(frame, cx - w / 2f + 4f, cy - h / 2f - 4f,
                w / 2f, h / 2f, w, h, flip, 1f, 0f);
        batch.setColor(Color.WHITE);
    }

    public void dispose() {
        if(disposed)return; disposed=true;
        for (Texture texture : textures.values()) texture.dispose();
        textures.clear();
        solid.dispose();
        playerAura.dispose();
        if(preloaded!=null)preloaded.dispose();
    }
}

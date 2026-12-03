package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Preview ca nhan vat chinh trong menu/profile.
 * Doc truc tiep sheet boi cua player de avatar luon dung voi nhan vat chinh hien tai.
 */
final class HeroFishPreview {
    private final Texture texture;
    private final TextureRegion[] rightFrames;
    private final TextureRegion[] leftFrames;
    private float elapsed;

    HeroFishPreview(String swimSheetPath) {
        FileHandle file = Gdx.files.internal(swimSheetPath);
        if (!file.exists()) throw new IllegalArgumentException("Missing hero fish sheet: " + swimSheetPath);
        texture = new Texture(file);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        int frameCount = 24;
        int frameWidth = texture.getWidth() / frameCount;
        int frameHeight = texture.getHeight();
        rightFrames = new TextureRegion[frameCount];
        leftFrames = new TextureRegion[frameCount];
        for (int i = 0; i < frameCount; i++) {
            rightFrames[i] = new TextureRegion(texture, i * frameWidth, 0, frameWidth, frameHeight);
            leftFrames[i] = new TextureRegion(rightFrames[i]);
            leftFrames[i].flip(true, false);
        }
    }

    void update(float delta) {
        elapsed += Math.min(delta, 0.05f);
    }

    void draw(SpriteBatch batch, float x, float y, float width, float height, boolean faceRight) {
        TextureRegion region = currentFrame(faceRight);
        float aspect = (float) region.getRegionWidth() / Math.max(1f, region.getRegionHeight());
        float drawWidth = width;
        float drawHeight = drawWidth / aspect;
        if (drawHeight > height) {
            drawHeight = height;
            drawWidth = drawHeight * aspect;
        }
        batch.draw(region, x + (width - drawWidth) * 0.5f, y + (height - drawHeight) * 0.5f, drawWidth, drawHeight);
    }

    private TextureRegion currentFrame(boolean faceRight) {
        int frame = ((int) (elapsed * 17f)) % rightFrames.length;
        return faceRight ? rightFrames[frame] : leftFrames[frame];
    }

    void dispose() {
        texture.dispose();
    }
}

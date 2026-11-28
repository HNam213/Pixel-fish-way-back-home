package io.TranHoaiNam.config;

import com.badlogic.gdx.math.MathUtils;
import static io.TranHoaiNam.config.GameConfig.*;

/**
 * Mat nuoc dung theo song VO SAN tren background images/chapter1/map2/background.png.
 * Khong ve them vach ngang hay tao them vung phan cach nhan tao.
 *
 * Toa do mau ben duoi quy doi tu anh dam pha moi ve moc 2048x1152.
 * Neu thay anh nen, chi can cap nhat cac diem SONG_Y_PIXELS.
 * Phuong phap nay giup ca, cu nhay, sinh vat bay va splash dung CHUNG mot mat nuoc.
 */
public final class WaterSurface {
    private WaterSurface() { }

    private static final float IMAGE_W = 2048f;
    private static final float IMAGE_H = 1152f;
    // Cac vi tri lay mau theo x = 0,128,256,...2048; y tinh tu tren anh xuong.
    private static final float[] WAVE_Y_PIXELS = {
        337f, 337f, 333f, 332f, 337f, 344f, 350f, 352f, 351f,
        349f, 348f, 346f, 342f, 338f, 332f, 326f, 325f
    };

    /** Tra lai y cua mat nuoc trong the gioi LibGDX tai vi tri x. */
    public static float yAt(float worldX) {
        float normalized = MathUtils.clamp(worldX / WORLD_WIDTH, 0f, 1f);
        float imageX = normalized * IMAGE_W;
        float segment = imageX / 128f;
        int index = Math.min(WAVE_Y_PIXELS.length - 2, (int) segment);
        float t = MathUtils.clamp(segment - index, 0f, 1f);
        // Noi cac diem bang ham noi suy tron, khong bi gap nhon o cot song.
        t = t * t * (3f - 2f * t);
        float pixelY = MathUtils.lerp(WAVE_Y_PIXELS[index], WAVE_Y_PIXELS[index + 1], t);
        // PNG bat dau tu goc tren-trai, LibGDX tu goc duoi-trai.
        return WORLD_HEIGHT * (1f - pixelY / IMAGE_H);
    }
}

package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import io.TranHoaiNam.assets.MenuTextures;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * Ca trang tri CHI su dung PNG ca don; khong can AI gameplay.
 * Nam loai ca duoc nap luan phien, boi theo dan, ra khoi man hinh thi thay ca moi.
 * Dung chung cho MenuScreen va SettingsScreen.
 */
final class MenuFishSchools {
    private static final String[] FISH_PATHS={
        "images/chapter1/fish/coastal_chromis/Swim.png", "images/chapter1/fish/goldstripe_snapper/Swim.png",
        "images/chapter1/fish/sergeant_major/Swim.png", "images/chapter1/fish/spotted_reef_grouper/Swim.png",
        "images/fish_species/blue_green_chromis/Swim.png", "images/fish_species/clownfish/Swim.png",
        "images/fish_species/sixline_wrasse/Swim.png", "images/fish_species/red_lionfish/Swim.png",
        "images/map6/fish/anthias/Swim.png", "images/map6/fish/cardinalfish/Swim.png",
        "images/map6/fish/royal_gramma/Swim.png", "images/map6/fish/squirrelfish/Swim.png"};
    private static final int SCHOOL_COUNT = 4;
    private static final int FISH_PER_SCHOOL = 4;
    private final List<Texture> ownedTextures = new ArrayList<>();
    private final List<TextureRegion[]> facingLeft = new ArrayList<>();
    private final List<TextureRegion[]> facingRight = new ArrayList<>();
    private final List<SchoolFish> fish = new ArrayList<>();
    private float elapsed;

    private static class SchoolFish {
        int species;
        float x, y, speed, amplitude, phase, size;
        boolean right;
    }

    MenuFishSchools() {
        for(String path:FISH_PATHS){
            FileHandle f=Gdx.files.internal(path);
            if(!f.exists())continue;
            Texture texture=MenuTextures.get(f);
            if(texture.getWidth()%6!=0||texture.getHeight()%4!=0){continue;}
            texture.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
            ownedTextures.add(texture);
            TextureRegion[] left=new TextureRegion[24],right=new TextureRegion[24];
            int w=texture.getWidth()/6,h=texture.getHeight()/4;
            for(int i=0;i<24;i++){
                right[i]=new TextureRegion(texture,(i%6)*w,(i/6)*h,w,h);
                left[i]=new TextureRegion(right[i]);left[i].flip(true,false);
            }
            facingLeft.add(left);facingRight.add(right);
        }
        if (ownedTextures.isEmpty()) return;
        for (int s = 0; s < SCHOOL_COUNT; s++) {
            boolean right = s % 2 == 0;
            float baseY = 110f + s * 136f;
            float originX = 100f + s * 260f;
            for (int i = 0; i < FISH_PER_SCHOOL; i++) {
                SchoolFish f = new SchoolFish();
                f.species = MathUtils.random(ownedTextures.size()-1);
                f.right = right;
                f.size = MathUtils.random(38f, 65f);
                f.speed = MathUtils.random(30f, 57f);
                f.amplitude = MathUtils.random(4f, 11f);
                f.phase = i * 0.9f + s * 1.4f;
                f.x = originX + (right ? -i * 40f : i * 40f);
                f.y = baseY + (i % 3) * 17f;
                fish.add(f);
            }
        }
    }

    void update(float delta) {
        float dt = Math.min(delta, 0.05f);
        elapsed += dt;
        for (SchoolFish f : fish) {
            f.x += (f.right ? f.speed : -f.speed) * dt;
            if ((f.right && f.x > 1330f) || (!f.right && f.x < -85f)) {
                f.right = MathUtils.randomBoolean();
                f.species = MathUtils.random(ownedTextures.size() - 1);
                f.x = f.right ? -75f - MathUtils.random(0f, 220f)
                        : 1350f + MathUtils.random(0f, 220f);
                f.y = MathUtils.random(100f, 600f);
                f.size = MathUtils.random(38f, 65f);
                f.speed = MathUtils.random(32f, 66f);
                f.phase = MathUtils.random(0f, MathUtils.PI2);
            }
        }
    }

    void draw(SpriteBatch batch) {
        if (ownedTextures.isEmpty()) return;
        batch.setColor(1f, 1f, 1f, 0.94f);
        for (SchoolFish f : fish) {
            int frame=((int)((elapsed+f.phase)*17f))%24;
            TextureRegion region=(f.right?facingRight.get(f.species):facingLeft.get(f.species))[frame];
            // Giu ti le anh goc: khong keo gian ca thanh hinh vuong.
            float aspect = (float) region.getRegionWidth() / region.getRegionHeight();
            float width = f.size * aspect;
            float y = f.y + MathUtils.sin(elapsed * 1.3f + f.phase) * f.amplitude;
            batch.draw(region, f.x - width * 0.5f, y - f.size * 0.5f, width, f.size);
        }
        batch.setColor(Color.WHITE);
    }

    void dispose() {
        // Ảnh dùng chung, Main giải phóng khi thoát game.
        ownedTextures.clear();
    }
}

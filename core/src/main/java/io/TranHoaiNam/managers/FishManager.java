package io.TranHoaiNam.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import io.TranHoaiNam.assets.GameAssets;
import io.TranHoaiNam.assets.GameAssets.SpriteSet;
import io.TranHoaiNam.config.GameConfig.FishType;
import io.TranHoaiNam.config.GameConfig.Habitat;
import io.TranHoaiNam.config.WaterSurface;
import io.TranHoaiNam.entities.EnemyFish;
import io.TranHoaiNam.entities.Player;
import io.TranHoaiNam.levels.LevelDefinition;
import io.TranHoaiNam.levels.LevelDefinition.FishSpec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static io.TranHoaiNam.config.GameConfig.*;

/**
 * So ca la gioi han DONG THOI theo tung loai (khong chi so luong luc moi vao).
 * Moi con deu sinh tu ben trai hoac phai cua camera, khong roi xuong giua man.
 * Ca nho co the xuat hien theo dan; ca vua/to/khong lo giu dung so luong.
 */
public final class FishManager {
    private final GameAssets assets;
    private final LevelDefinition level;
    private final List<FishType> types = new ArrayList<>();
    private final Map<FishType, SpriteSet> sprites = new HashMap<>();
    private final Map<FishType, FishSpec> specs = new HashMap<>();
    private final List<EnemyFish> fishes = new ArrayList<>();
    private final float worldWidth, worldHeight;
    private float spawnTimer;
    private float levelAge;
    private float predationTick;
    private int predatorBitesThisUpdate;
    private int totalTarget;

    public FishManager(GameAssets assets, LevelDefinition level) {
        this.assets = assets;
        this.level = level;
        worldWidth=level.worldWidth(); worldHeight=level.worldHeight();
        for (FishSpec spec : level.fish()) {
            try {
                // Ca Map 5-6 dung chung bo 5 animation; loai rieng Map 6 nam trong thu muc map6.
                String folder = spec.assetPath();
                if (level.number() == 6 && Gdx.files.internal("images/map6/fish/"+spec.name+"/Swim.png").exists()) {
                    folder = "images/map6/fish/"+spec.name+"/";
                }
                SpriteSet sprite = level.number() >= 5 || spec.isChapterOneFish()
                        ? assets.loadChapterOneFish(folder) : assets.loadFishSpecies(folder);
                FishType type = FishType.image(spec.assetPath(), spec.size, spec.points,
                        spec.spawnWeight, spec.speed, spec.facesRight, Habitat.WATER);
                types.add(type);
                sprites.put(type, sprite);
                specs.put(type, spec);
                totalTarget += spec.initialCount;
            } catch (RuntimeException ex) {
                Gdx.app.error("PixelFish", "Khong tai duoc ca: " + spec.assetPath(), ex);
            }
        }
        if (types.isEmpty()) {
            throw new IllegalStateException("Thieu sprites: assets/images/fish_species/");
        }
    }

    public void reset(Player player, float camX, float camY, float viewW, float viewH) {
        fishes.clear();
        // Ban dau khong do tran ca ra mot luc: moi nhip moi sinh 1-3 con.
        // Player o giua map duoc an toan trong nhung giay dau.
        spawnTimer = 0.22f;
        levelAge = 0f;
        predationTick = 0f;
        // Map 6: một đàn nhỏ trong tầm nhìn ngay đầu màn, ở xa Player.
        if(level.number()==6){
            FishType chromis=findType("blue_green_chromis");
            if(chromis!=null){
                int count=Math.min(5,specs.get(chromis).initialCount);
                for(int i=0;i<count;i++){
                    EnemyFish f=new EnemyFish(chromis,sprites.get(chromis),level.number(),worldWidth,worldHeight);
                    float x=MathUtils.clamp(camX+viewW*.26f+(i%3)*55f,f.width()*.5f,worldWidth-f.width()*.5f);
                    float y=camY+viewH*.22f-(i/3)*48f+(i%3)*11f;
                    f.placeAt(x,clampWaterY(y,chromis.size,x),false);fishes.add(f);
                }
            }
        }
    }

    public void update(float dt, Player player, float camX, float camY,
                       float viewW, float viewH, TailBubbleManager tails) {
        levelAge += dt;
        predatorBitesThisUpdate = 0;
        int chasingNow = 0;
        for (Iterator<EnemyFish> it = fishes.iterator(); it.hasNext();) {
            EnemyFish fish = it.next();
            if (!fish.update(dt, player, chasingNow < MAX_ACTIVE_CHASERS)
                    || isFarOutsideCamera(fish, camX, camY, viewW, viewH)) {
                it.remove();
                continue;
            }
            if (fish.getAIState() == EnemyFish.AIState.CHASE) chasingNow++;
            if (!fish.isDying() && !fish.isStunned() && fish.getMovementSpeed() > 30f) {
                float tailX = fish.getX() + (fish.isFacingRight() ? -1f : 1f)
                        * fish.width() * 0.42f;
                float tailY = fish.getY() + MathUtils.random(-2f, 2f);
                if (!level.waterSurface() || tailY < WaterSurface.yAt(tailX) - 6f) {
                    tails.emit(tailX, tailY, fish.getSize(), fish.isFacingRight(),
                            dt, 1.2f + Math.min(1.6f, fish.getSize() / 150f));
                }
            }
        }

        // Moi con ca duoc phep an ca nho hon doi luc, khong cong diem cho Player.
        predationTick -= dt;
        if (predationTick <= 0f) {
            predationTick = PREDATION_CHECK_INTERVAL;
            processPredatorEating();
        }

        spawnTimer -= dt;
        if (spawnTimer <= 0f) {
            // Khoang thoi gian ngau nhien giup ca boi vao tu nhien hon.
            float levelFactor = level.number() == 2 ? 0.82f : 1f;
            spawnTimer = MathUtils.random(SPAWN_INTERVAL_MIN, SPAWN_INTERVAL_MAX) * levelFactor;
            if (fishes.size() >= totalTarget) return;
            FishType type = pickTypeForBalancedOcean();
            if (type != null) {
                boolean fromLeft = MathUtils.randomBoolean();
                float groupY = randomWaterY(type, camX, camY, viewH);
                spawnIncoming(type, camX, camY, viewW, viewH, fromLeft,
                        groupY, 0f);
                // Map 6 tang xac suat dan ca nho va cho toi da 5 con moi nhip.
                FishSpec spec = specs.get(type);
                if (spec.schooling && MathUtils.random() < (level.number()==6 ? .78f : .24f)) {
                    int extra = level.number()==6 ? MathUtils.random(2,4) : MathUtils.random(1, 2);
                    for (int j = 0; j < extra; j++) {
                        if (countCurrent(type) >= spec.initialCount) break;
                        float y = groupY + MathUtils.random(-22f, 22f);
                        float offset = (j + 1) * (fromLeft ? -48f : 48f);
                        spawnIncoming(type, camX, camY, viewW, viewH, fromLeft,
                                y, offset);
                    }
                }
            }
        }
    }

    /**
     * Ca vua/lon/khong lo xuat hien som hon ngay ca khi nguoi choi chua an duoc,
     * nhung khong vuot gioi han o Level1 / Level2. Luon sinh moi nhip 1 con.
     */
    private FishType pickTypeForBalancedOcean() {
        if (level.number()>=5 && levelAge>4f) {
            FishType grouper=findType("coral_grouper");
            if (grouper!=null && countCurrent(grouper)<1) return grouper;
            FishType lion=findType("red_lionfish");
            if (lion!=null && countCurrent(lion)<1) return lion;
        }
        if (levelAge > 3.3f) {
            FishType lump = findType("spotted_reef_grouper");
            if (lump != null && countCurrent(lump) < 1) return lump;
        }
        if (levelAge > 4.7f) {
            FishType cod = findType("reef_barracuda");
            if (cod != null && countCurrent(cod) < 1) return cod;
        }
        if (levelAge > 2.6f) {
            FishType goby = findType("sergeant_major");
            if (goby != null && countCurrent(goby) < 2) return goby;
        }
        if (levelAge > 8.0f && level.number() == 1) {
            FishType lump = findType("spotted_reef_grouper");
            if (lump != null && countCurrent(lump) < 2) return lump;
        }
        // Con lai van dung trong so (ca nho van pho bien nhat).
        return pickTypeUnderLimit();
    }

    private FishType findType(String name) {
        for (FishType type : types) {
            if (specs.get(type).name.equals(name)) return type;
        }
        return null;
    }

    /** Ca lon an con nho o hitbox dau, co cooldown va xac suat. */
    private void processPredatorEating() {
        for (EnemyFish hunter : fishes) {
            if (!hunter.canEatSmallerFish()) continue;
            for (EnemyFish prey : fishes) {
                if (!prey.smallerThan(hunter)) continue;
                if (!hunter.headTouches(prey.getX(), prey.getY(), prey.width(), prey.getSize())) continue;
                if (MathUtils.random() <= PREDATION_CHANCE) {
                    prey.swallowedByFish();
                    hunter.beginBite();
                    predatorBitesThisUpdate++;
                }
                // Mot co hoi / mot lan cham, khong an 5-6 con trong 1 frame.
                break;
            }
        }
    }

    /** Dung trong so cho CHI nhung loai CHUA dat so luong gioi han. */
    private FishType pickTypeUnderLimit() {
        int availableWeight = 0;
        for (FishType type : types) {
            if (countCurrent(type) < specs.get(type).initialCount) {
                availableWeight += type.weight;
            }
        }
        if (availableWeight <= 0) return null;
        int roll = MathUtils.random(availableWeight - 1);
        for (FishType type : types) {
            if (countCurrent(type) >= specs.get(type).initialCount) continue;
            roll -= type.weight;
            if (roll < 0) return type;
        }
        return null;
    }

    private int countCurrent(FishType type) {
        int count = 0;
        for (EnemyFish fish : fishes) if (fish.isType(type)) count++;
        return count;
    }

    private void spawnIncoming(FishType type, float camX, float camY,
                               float viewW, float viewH, boolean fromLeft,
                               float y, float schoolOffsetX) {
        EnemyFish fish = new EnemyFish(type, sprites.get(type), level.number(), worldWidth, worldHeight);
        float half = fish.width() / 2f;
        float minX = half + 3f;
        float maxX = worldWidth - half - 3f;
        float cameraLeft = camX - viewW / 2f;
        float cameraRight = camX + viewW / 2f;
        float margin = Math.min(70f, Math.max(32f, SPAWN_MARGIN * 0.45f));
        float x = fromLeft
                ? cameraLeft - half - margin + schoolOffsetX
                : cameraRight + half + margin + schoolOffsetX;
        boolean leftPossible = cameraLeft - half - margin > minX;
        boolean rightPossible = cameraRight + half + margin < maxX;
        if (fromLeft && !leftPossible && rightPossible) {
            fromLeft = false;
            x = cameraRight + half + margin;
        } else if (!fromLeft && !rightPossible && leftPossible) {
            fromLeft = true;
            x = cameraLeft - half - margin;
        } else if (!leftPossible && !rightPossible) {
            // Fullscreen sieu rong: khoi tao tai bien map thay vi giua Player.
            x = fromLeft ? minX : maxX;
        }
        x = MathUtils.clamp(x, minX, maxX);
        fish.placeAt(x, clampWaterY(y, type.size, x), fromLeft);
        fishes.add(fish);
    }

    private float randomWaterY(FishType type, float camX, float camY, float viewH) {
        float minY = Math.max(type.size / 2f + 2f, camY - viewH * 0.43f);
        float maxY = Math.min(worldHeight - type.size / 2f - 2f,
                camY + viewH * 0.43f);
        if (level.waterSurface()) {
            float leftX = MathUtils.clamp(camX - viewH * 0.7f, 0f, worldWidth);
            float rightX = MathUtils.clamp(camX + viewH * 0.7f, 0f, worldWidth);
            maxY = Math.min(maxY,
                    Math.min(WaterSurface.yAt(leftX), WaterSurface.yAt(rightX))
                            - surfaceClearance(type.size) - WATER_SURFACE_PADDING - 6f);
        }
        // Rieng Map 2: bo sung ca vua / lon o phan bien phia tren de co the
        // tiep can Player khi nguoi choi boi sat song, thay vi luon nam sau duoi day.
        if (level.number() == 2 && type.size >= 100f && maxY > minY + 25f
                && MathUtils.random() < 0.70f) {
            float upperStart = Math.max(minY, maxY - (maxY - minY) * 0.53f);
            return MathUtils.random(upperStart, maxY);
        }
        return MathUtils.random(minY, Math.max(minY, maxY));
    }

    /** Giong EnemyFish.maxAllowedY, nhung Map 2 cho ca len sat mat nuoc hon. */
    private float surfaceClearance(float size) {
        if (level.number() == 2) {
            return size >= 140f ? size * 0.16f : size * 0.24f;
        }
        return size * 0.50f;
    }

    private float clampWaterY(float y, float size, float x) {
        float lo = size / 2f + 2f;
        float hi = worldHeight - size / 2f - 2f;
        if (level.waterSurface()) {
            hi = Math.min(hi, WaterSurface.yAt(x) - surfaceClearance(size) - WATER_SURFACE_PADDING);
        }
        return MathUtils.clamp(y, lo, Math.max(lo, hi));
    }

    private boolean isFarOutsideCamera(EnemyFish fish, float camX, float camY,
                                       float viewW, float viewH) {
        float halfW = viewW / 2f + DESPAWN_MARGIN;
        float halfH = viewH / 2f + DESPAWN_MARGIN;
        return fish.getX() < camX - halfW - fish.width() / 2f
                || fish.getX() > camX + halfW + fish.width() / 2f
                || fish.getY() < camY - halfH - fish.getSize() / 2f
                || fish.getY() > camY + halfH + fish.getSize() / 2f;
    }

    /** So lan ca dich vua an ca be, lay va reset moi frame. */
    public int consumePredatorBites() {
        int count = predatorBitesThisUpdate;
        predatorBitesThisUpdate = 0;
        return count;
    }

    public List<EnemyFish> getFishes() { return fishes; }

    public void draw(SpriteBatch batch) {
        for (EnemyFish fish : fishes) {
            if(!fish.isDying()) io.TranHoaiNam.journal.JournalManager.observe(fish.journalId(),fish.getX(),fish.getY(),fish.width(),fish.getSize());
            fish.draw(batch, assets);
        }
    }
}

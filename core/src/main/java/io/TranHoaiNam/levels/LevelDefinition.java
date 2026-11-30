package io.TranHoaiNam.levels;

/**
 * Cau hinh chung cua tung man. Moi Level chi can khai bao danh sach ca,
 * anh nen va co che rieng; gameplay duoc xu ly boi GameScreen.
 */
public abstract class LevelDefinition {
    public static final class FishSpec {
        public final String name;
        public final int initialCount, spawnWeight, points;
        public final float size, speed;
        public final boolean schooling;
        public final boolean facesRight;

        public FishSpec(String name, float size, int points, int initialCount,
                        int spawnWeight, float speed, boolean schooling,
                        boolean facesRight) {
            this.name = name;
            this.size = size;
            this.points = points;
            this.initialCount = initialCount;
            this.spawnWeight = spawnWeight;
            this.speed = speed;
            this.schooling = schooling;
            this.facesRight = facesRight;
        }
        public boolean isChapterOneFish() { return name.equals("coastal_chromis") || name.equals("goldstripe_snapper") || name.equals("sergeant_major") || name.equals("spotted_reef_grouper") || name.equals("reef_barracuda"); }
        public String assetPath() { return isChapterOneFish() ? "images/chapter1/fish/" + name + "/" : "images/fish_species/" + name + "/"; }
    }

    public abstract int number();
    public abstract String[] backgroundPaths();
    public abstract FishSpec[] fish();

    public float worldWidth() { return io.TranHoaiNam.config.GameConfig.WORLD_WIDTH; }
    public float worldHeight() { return io.TranHoaiNam.config.GameConfig.WORLD_HEIGHT; }

    public boolean waterSurface() { return false; }
    public boolean bubbles() { return false; }
    public boolean flyingCreatures() { return false; }
    public boolean splashes() { return false; }
}

package io.TranHoaiNam.config;

/**
 * Cac gia tri can bang gameplay va kich thuoc map/camera.
 * Ca 5 loai co sprite-sheet duoc khai bao trong levels/Level1 va Level2.
 */
public final class GameConfig {
    private GameConfig() {}

    // Kich thuoc cua so va camera (don vi the gioi = pixel logic).
    public static final int WINDOW_WIDTH = 1280;
    public static final int WINDOW_HEIGHT = 810; // 720px choi + 90px HUD nam ngoai map
    public static final float VIEW_WIDTH = 1280f;
    public static final float VIEW_HEIGHT = 720f;
    public static final float HUD_HEIGHT = 90f;
    public static final float UI_HEIGHT = VIEW_HEIGHT + HUD_HEIGHT;

    // Map = 2 lan moi chieu camera, tong cong 4 vung man hinh.
    public static final float WORLD_WIDTH = 2560f;
    public static final float WORLD_HEIGHT = 1440f;
    public static final float CAMERA_FOLLOW_SPEED = 5f;

    // Man 2 co mat nuoc, chi cho boi o ben duoi khi khong nhay.
    public static final float WATER_SURFACE_PADDING = 5f;

    // Con tro huong di chuyen; player co toc do gioi han de camera khong bi giat.
    public static final float PLAYER_SPEED = 385f; // +11.6% so voi ban truoc
    public static final float DASH_DISTANCE = 280f;
    public static final float DASH_DURATION = 0.20f;
    public static final float DASH_COOLDOWN = 4f;
    public static final float COMBO_WINDOW = 4f;
    public static final int COMBO_REQUIRED_FISH = 4; // An con thu tu trong 4s => x2
    public static final float PLAYER_MOUSE_DEADZONE = 6f;
    public static final float PLAYER_START_SIZE = 82f;
    public static final float PLAYER_GROWTH = 1.50f;
    public static final float CAN_EAT_RATIO = 0.90f;
    public static final int PLAYER_START_LIVES = 3;

    // Nhay tren mat nuoc bang nut giua chuot.
    public static final float JUMP_NEAR_SURFACE_RANGE = 85f;
    public static final float JUMP_MAX_CHARGE = 0.75f;
    public static final float JUMP_MIN_UP_SPEED = 610f;
    public static final float JUMP_MAX_UP_SPEED = 950f;
    public static final float JUMP_MIN_FORWARD_SPEED = 120f;
    public static final float JUMP_MAX_FORWARD_SPEED = 360f;
    public static final float JUMP_GRAVITY = 1650f;
    public static final float JUMP_AIR_DRAG = 0.28f;
    public static final float JUMP_CHARGE_RISE_SMOOTHING = 6.8f;
    public static final float JUMP_TILT_SMOOTHING = 8.5f;
    public static final float JUMP_TILT_HORIZONTAL_REFERENCE = 340f;
    public static final float JUMP_MAX_TILT_DEGREES = 40f;
    public static final float JUMP_LANDING_COOLDOWN = 0.35f;
    public static final float JUMP_REENTRY_OFFSET = 10f;

    // Sinh vat bay nho phia tren mat nuoc man 2.
    public static final int SURFACE_FLYER_COUNT = 7;
    public static final float SURFACE_FLYER_MIN_SIZE = 34f;
    public static final float SURFACE_FLYER_MAX_SIZE = 54f;
    public static final float SURFACE_FLYER_MIN_SPEED = 48f;
    public static final int DRAGONFLY_POINTS = 6;
    public static final int BUTTERFLY_POINTS = 8;
    public static final float SURFACE_FLYER_MAX_SPEED = 96f;
    public static final float SURFACE_FLYER_TOP_MARGIN = 30f;
    public static final float SURFACE_FLYER_BOTTOM_MARGIN = 18f;

    // 3 moc diem: moi moc tiep theo can nhieu diem hon.
    public static final int[] SCORE_MILESTONES = {160, 400, 800};
    public static final int TOTAL_BARS = SCORE_MILESTONES.length;
    public static final int SCORE_TO_WIN = SCORE_MILESTONES[TOTAL_BARS - 1];

    public static final int MAX_LEVELS = 20;
    // Chi 6 mau ca duoc dung o man 1; moi truong dang duoc can bang de thu nghiem.
    public static final int[] LEVEL_ONE_FISH_IDS = {2, 5, 9, 14, 19, 27};
    // Man 2 bo sung ca to hon va tang mat do nhom vua/lon.
    public static final int[] LEVEL_TWO_FISH_IDS = {2, 5, 9, 14, 19, 23, 27};

    // Bong bong man 2: bay thang tu duoi camera len voi nhip sinh ngau nhien.
    public static final float BUBBLE_MIN_SPAWN_INTERVAL = 0.65f;
    public static final float BUBBLE_MAX_SPAWN_INTERVAL = 1.55f;
    public static final float BUBBLE_MIN_SPEED = 420f;
    public static final float BUBBLE_MAX_SPEED = 680f;
    public static final float BUBBLE_MIN_SIZE = 50f;
    public static final float BUBBLE_MAX_SIZE = 80f;
    public static final int BUBBLE_MAX_ACTIVE = 12;
    public static final float BUBBLE_STUN_DURATION = 1.0f;
    // Khoang chong choang nho sau lan va cham, tranh bi khoa di chuyen lien tuc.
    public static final float BUBBLE_STUN_IMMUNITY = 1.8f;

    public static final int MAX_FISH = 26;
    public static final int INITIAL_FISH = 18;
    public static final float SPAWN_INTERVAL = 0.85f; // nhip ca ra dan dan
    public static final float SPAWN_INTERVAL_MIN = 0.32f;
    public static final float SPAWN_INTERVAL_MAX = 0.72f;
    // Tu nhien hon: ca ra dan trong khoang thoi gian ngan nhung khong mot luc.
    public static final float PREDATION_SIZE_RATIO = 0.78f;
    public static final float PREDATION_CHECK_INTERVAL = 0.14f;
    public static final float PREDATION_CHANCE = 0.35f;
    public static final float PLAYER_RESPAWN_IMMUNITY = 2.0f;
    public static final float PLAYER_RESPAWN_FALL_SPEED = 520f;
    public static final float SPAWN_MARGIN = 120f;
    public static final float DESPAWN_MARGIN = 380f;
    // AI: chi mot so ca lon la thu san moi; ca khac boi tu do.
    public static final float FLEE_DISTANCE = 210f;
    public static final float CHASE_DISTANCE = 395f;
    public static final float CHASE_SIZE_ADVANTAGE = 1.14f;
    public static final float AGGRESSIVE_PREDATOR_CHANCE = 0.56f;
    public static final float CHASE_SPEED_MULTIPLIER = 1.30f;
    public static final float FLEE_SPEED_MULTIPLIER = 1.18f;
    public static final float LARGE_FISH_CHASE_BONUS = 23f;
    public static final int MAX_ACTIVE_CHASERS = 2;
    public static final float AI_DETECT_DISTANCE = 430f; // de tuong thich neu code cu tham chieu

    // Player 17 frames tren 1 hang, 48x48 moi frame.
    public static final int PLAYER_SHEET_COLUMNS = 24; // Moi animation 24 frame, 192x144, luoi 1 hang
    public static final int PLAYER_SHEET_ROWS = 1;
    public static final boolean ORIGINAL_FACES_RIGHT = false;

    // Khai bao cu de cac lop khac trong project van bien dich duoc.
    public static final int IDLE_FRAMES = 4;
    public static final int ATTACK_FRAMES = 6;
    public static final int HURT_FRAMES = 2;
    public static final int DEATH_FRAMES = 6;
    public static final int PLAYER_WALK_FRAMES = 6;
    public static final int ENEMY_WALK_FRAMES = 4;

    // Khi nguoi choi them anh, chi nhan file fish_01.png -> fish_30.png.
    public static final String[] FISH_DIRECTORIES = {"images/fish", "fish"};

    public enum Habitat { WATER, FLOOR, SKY }

    public static final class FishType {
        public final String path;
        public final float size, speed;
        public final int points, weight;
        public final int columns, rows;
        public final boolean legacy, originalFacesRight;
        public final Habitat habitat;

        private FishType(String path, float size, int points, int weight,
                         float speed, int columns, int rows, boolean legacy,
                         boolean originalFacesRight, Habitat habitat) {
            this.path = path;
            this.size = size;
            this.points = points;
            this.weight = weight;
            this.speed = speed;
            this.columns = columns;
            this.rows = rows;
            this.legacy = legacy;
            this.originalFacesRight = originalFacesRight;
            this.habitat = habitat;
        }

        public static FishType image(String png, float size, int points,
                                     int weight, float speed, boolean facesRight,
                                     Habitat habitat) {
            return new FishType(png, size, points, weight, speed,
                    1, 1, false, facesRight, habitat);
        }
    }

    /** So thu tu 1..30 duoc phan thanh 6 cap kich thuoc ro rang. */
    public static float sizeForFishNumber(int number) {
        if (number <= 5) return 28f;
        if (number <= 10) return 44f;
        if (number <= 15) return 66f;
        if (number <= 20) return 105f;
        if (number <= 25) return 165f;
        return 255f;
    }

    /** Ca to thuong cho nhieu diem hon nhung diem nho hon phien ban cu. */
    public static int scoreForSize(float size) {
        if (size < 35f) return 3;
        if (size < 55f) return 6;
        if (size < 85f) return 10;
        if (size < 130f) return 18;
        if (size < 205f) return 30;
        return 55;
    }

    public static int weightForSize(float size) {
        if (size < 85f) return 15;
        if (size < 130f) return 10;
        if (size < 205f) return 7;
        return 5;
    }

    public static float speedForSize(float size) {
        // Ca lon boi nhanh hon de tao ap luc cho nguoi choi.
        if (size >= 205f) return 172f;
        if (size >= 130f) return 163f;
        if (size >= 85f) return 154f;
        return Math.max(115f, 158f - size * 0.20f);
    }
}

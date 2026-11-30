package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import io.TranHoaiNam.Main;

import static io.TranHoaiNam.config.GameConfig.MAX_LEVELS;

/** 20 nut tron duoc render rieng, khong nam tren PNG, co the click. */
public class LevelSelectScreen extends ScreenAdapter {
    // Moi cap la toa do pixel logic (x,y) tren map 1280x720.
    // Co the chinh lai de tranh trung dia hinh sau khi test giao dien.
    private static final float[][] LEVEL_POSITIONS = {
        {240, 565}, {515, 570}, {770, 565}, {975, 460}, {1150, 390},
        {1080, 290}, {890, 345}, {685, 445}, {435, 415}, {250, 400},
        {140, 280}, {330, 235}, {575, 220}, {835, 290}, {1040, 220},
        {1130, 125}, {930, 110}, {730, 110}, {485, 110}, {255, 125}
    };
    private static final float DOT_RADIUS = 15f;

    private final Main game;
    private final MenuArt art = new MenuArt("map.png");
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final BitmapFont titleFont = new BitmapFont();
    private final StretchViewport viewport = new StretchViewport(1280, 720);
    private final Vector2 mouse = new Vector2();
    private final Rectangle back = new Rectangle(25, 21, 170, 52);
    // Một nút STORY mở thư viện truyện, không chiếm thêm chỗ trên bản đồ.
    private final Rectangle story = new Rectangle(1036, 21, 205, 52);
    private final Rectangle storyWindow = new Rectangle(250, 94, 780, 532);
    private final Rectangle storyClose = new Rectangle(845, 550, 150, 44);
    private final Rectangle storyPrev = new Rectangle(285, 116, 140, 42);
    private final Rectangle storyNext = new Rectangle(855, 116, 140, 42);
    private final Rectangle storyRow = new Rectangle();
    private static final int PARTS_PER_PAGE = 5;

    // Thêm phần truyện vào danh sách này khi có nội dung mới.
    // requiredLevel = 0: chưa phát hành; > 0: mở khóa khi thắng màn tương ứng.
    // Khi bổ sung truyện, cần đăng ký phần tương ứng trong Main và EndingComicScreen.
    private static final class StoryPart {
        final int number, requiredLevel;
        final String name;
        StoryPart(int number, String name, int requiredLevel) {
            this.number = number;
            this.name = name;
            this.requiredLevel = requiredLevel;
        }
    }
    private static final StoryPart[] STORY_PARTS = {
        new StoryPart(1, "PROLOGUE", 0),
        new StoryPart(2, "THE SHADOW BENEATH", 4),
        new StoryPart(3, "ENDLESS TUNNEL", 7)
    };
    private boolean storyOpen = false;
    private int storyPage = 0;
    private final BitmapFont storySmallFont = new BitmapFont();
    private float time;
    private String notice = "";
    private float noticeTime = 0f;

    public LevelSelectScreen(Main game) {
        this.game = game;
        font.getData().setScale(1.75f);
        titleFont.getData().setScale(2.8f);
        storySmallFont.getData().setScale(1.18f);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override public void show() { Gdx.input.setCursorCatched(false); }

    @Override
    public void render(float delta) {
        time += Math.min(0.05f, delta);
        noticeTime = Math.max(0f, noticeTime - delta);
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);

        // Khi thư viện truyện đang mở, không cho click xuyên xuống các nút màn chơi.
        boolean escape = Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE);
        boolean pressed = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (storyOpen) {
            if (handleStoryInput(escape, pressed)) return;
        } else if (escape) {
            game.openMenu(); return;
        } else if (pressed) {
            if (back.contains(mouse)) { game.openMenu(); return; }
            if (story.contains(mouse)) {
                storyOpen = true;
                storyPage = 0;
                noticeTime = 0f;
                game.playMenuBubbleSound();
            } else {
                for (int i = 0; i < MAX_LEVELS; i++) {
                    float dx = mouse.x - LEVEL_POSITIONS[i][0];
                    float dy = mouse.y - LEVEL_POSITIONS[i][1];
                    if (dx * dx + dy * dy > 26 * 26) continue;
                    int level = i + 1;
                    if (!game.isUnlocked(level)) {
                        notice = "THIS LEVEL IS LOCKED";
                        noticeTime = 2.5f;
                    } else if (!game.startLevel(level)) {
                        notice = "LEVEL " + level + " - COMING SOON";
                        noticeTime = 3.5f;
                    }
                    return;
                }
            }
        }

        Gdx.gl.glClearColor(0.0f, 0.10f, 0.20f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        art.background(batch);

        // Chi ve cham tron; khong ghi so man len nut, khong ve tren file map.png.
        for (int i = 0; i < MAX_LEVELS; i++) {
            int level = i + 1;
            float x = LEVEL_POSITIONS[i][0], y = LEVEL_POSITIONS[i][1];
            float dx = mouse.x - x, dy = mouse.y - y;
            boolean hovered = dx * dx + dy * dy <= 26 * 26;
            boolean cleared = game.isCleared(level);
            boolean current = !cleared && game.currentLevel() == level;
            boolean testMap3 = level == 3 && game.isUnlocked(3) && !cleared && !current;
            boolean testMap4 = level == 4 && game.isUnlocked(4) && !cleared && !current;
            boolean testMap5 = level == 5 && game.isUnlocked(5) && !cleared && !current;
            boolean testMap6 = level == 6 && game.isUnlocked(6) && !cleared && !current;
            boolean testMap7 = level == 7 && game.isUnlocked(7) && !cleared && !current;
            Color color = cleared ? new Color(0.10f, 0.79f, 0.28f, 1f)
                    : current ? new Color(0.95f, 0.14f, 0.12f, 1f)
                    : testMap3 ? new Color(0.16f, 0.77f, 0.94f, 1f)
                    : testMap4 ? new Color(0.65f, 0.38f, 0.98f, 1f)
                    : testMap5 ? new Color(1f, 0.65f, 0.20f, 1f)
                    : testMap6 ? new Color(.36f,.65f,1f,1f)
                    : testMap7 ? new Color(.95f,.20f,.20f,1f)
                    : new Color(0.51f, 0.57f, 0.64f, 1f);
            float radius = DOT_RADIUS + (hovered ? 4f : 0f)
                    + ((current || testMap3 || testMap4 || testMap5 || testMap6 || testMap7) ? 1.8f * (float) Math.sin(time * 4f) : 0f);
            if (current) art.pulsingDot(batch, x, y, radius, time);
            else art.dot(batch, x, y, radius, color);
        }

        // Khong ve thanh tren/duoi va chu huong dan. Chi giu nut Back.
        art.button(batch, font, back, "BACK", true, back.contains(mouse));
        art.button(batch, font, story, "STORY", true, !storyOpen && story.contains(mouse));
        if (noticeTime > 0f) {
            art.rect(batch, 410, 101, 460, 56, new Color(0.0f, 0.14f, 0.23f, 0.95f));
            art.centered(batch, font, notice, 640, 137);
        }
        if (storyOpen) drawStoryLibrary();
        batch.end();
    }

    private int storyPageCount() {
        return Math.max(1, (STORY_PARTS.length + PARTS_PER_PAGE - 1) / PARTS_PER_PAGE);
    }

    private Rectangle storyRowAt(int index) {
        return storyRow.set(285f, 468f - index * 75f, 710f, 64f);
    }

    private boolean canRead(StoryPart part) {
        return part.requiredLevel > 0 && game.isCleared(part.requiredLevel);
    }

    /** Trả về true nếu đã chuyển màn hình, phải dừng render màn hình cũ ngay. */
    private boolean handleStoryInput(boolean escape, boolean pressed) {
        if (escape || (pressed && (storyClose.contains(mouse) || !storyWindow.contains(mouse)))) {
            storyOpen = false;
            game.playMenuBubbleSound();
            return false;
        }
        if (!pressed) return false;
        if (storyPrev.contains(mouse) && storyPage > 0) {
            storyPage--;
            game.playMenuBubbleSound();
        } else if (storyNext.contains(mouse) && storyPage + 1 < storyPageCount()) {
            storyPage++;
            game.playMenuBubbleSound();
        } else {
            int start = storyPage * PARTS_PER_PAGE;
            for (int i = 0; i < PARTS_PER_PAGE && start + i < STORY_PARTS.length; i++) {
                StoryPart part = STORY_PARTS[start + i];
                if (storyRowAt(i).contains(mouse) && canRead(part)) {
                    game.playMenuBubbleSound();
                    game.openEndingComic(part.number);
                    return true;
                }
            }
        }
        return false;
    }

    /** Vẽ thư viện truyện nổi trên bản đồ, dùng phân trang để mở rộng về sau. */
    private void drawStoryLibrary() {
        art.rect(batch, 0, 0, 1280, 720, new Color(0.01f, 0.035f, 0.08f, 0.78f));
        art.rect(batch, storyWindow.x - 2, storyWindow.y - 2,
                storyWindow.width + 4, storyWindow.height + 4, new Color(.24f,.56f,.66f,1f));
        art.rect(batch, storyWindow.x, storyWindow.y, storyWindow.width,
                storyWindow.height, new Color(.035f,.10f,.17f,1f));
        titleFont.setColor(Color.WHITE);
        titleFont.draw(batch, "STORY", 285, 592);
        art.button(batch, storySmallFont, storyClose, "CLOSE", true, storyClose.contains(mouse));
        int start = storyPage * PARTS_PER_PAGE;
        for (int i = 0; i < PARTS_PER_PAGE && start + i < STORY_PARTS.length; i++) {
            StoryPart part = STORY_PARTS[start + i];
            Rectangle row = storyRowAt(i);
            boolean available = canRead(part);
            boolean hover = available && row.contains(mouse);
            art.rect(batch, row.x, row.y, row.width, row.height,
                    hover ? new Color(.08f,.35f,.42f,1f)
                            : available ? new Color(.05f,.21f,.30f,1f)
                            : new Color(.09f,.15f,.21f,1f));
            art.rect(batch, row.x, row.y, 4, row.height,
                    available ? new Color(.25f,.81f,.76f,1f) : new Color(.33f,.41f,.48f,1f));
            font.setColor(available ? Color.WHITE : new Color(.65f,.72f,.77f,1f));
            font.draw(batch, "PART " + part.number, row.x + 19, row.y + 49);
            storySmallFont.setColor(.75f,.84f,.90f,1f);
            storySmallFont.draw(batch, part.name, row.x + 20, row.y + 21);
            String status = available ? "READ >" : part.requiredLevel == 0
                    ? "COMING SOON" : "COMPLETE MAP " + part.requiredLevel;
            storySmallFont.setColor(available ? new Color(.36f,.92f,.80f,1f)
                    : new Color(.66f,.73f,.78f,1f));
            storySmallFont.draw(batch, status, row.x + 475, row.y + 39);
        }
        font.setColor(Color.WHITE);
        storySmallFont.setColor(Color.WHITE);
        if (storyPageCount() > 1) {
            art.button(batch, storySmallFont, storyPrev, "PREV", storyPage > 0, storyPrev.contains(mouse));
            art.button(batch, storySmallFont, storyNext, "NEXT", storyPage + 1 < storyPageCount(), storyNext.contains(mouse));
            art.centered(batch, storySmallFont, (storyPage + 1) + " / " + storyPageCount(), 640, 144);
        } else {
            art.centered(batch, storySmallFont, "MORE CHAPTERS IN FUTURE UPDATES", 640, 144);
        }
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void dispose() { art.dispose(); batch.dispose(); font.dispose(); titleFont.dispose(); storySmallFont.dispose(); }
}

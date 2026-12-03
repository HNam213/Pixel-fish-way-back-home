package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;

/**
 * Màn truyện kết thúc dùng chung cho Part 2 (Map 4) và Part 3 (Map 7).
 * Click/Space/Enter để mở từng khung; khung cũ thu nhỏ về vị trí,
 * khung mới phóng to và hiện dần. Không kéo méo tỷ lệ ảnh.
 */
public final class EndingComicScreen extends ScreenAdapter {
    private final int part;
    private final int total;
    private static final float TRANSITION = 0.60f;
    private final Main game;
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final FitViewport viewport = new FitViewport(1280f,720f);
    private final Texture[] panels;
    private final Vector2 click = new Vector2();
    private final Texture white;

    private final Rectangle[] slots;
    private final Rectangle focus = new Rectangle(172f,119f,936f,485f);
    private final Rectangle focusFinal;
    private final String heading;
    private final Rectangle replayButton = new Rectangle(356f,8f,230f,42f);
    private final Rectangle backButton = new Rectangle(697f,8f,230f,42f);
    private final Rectangle temp = new Rectangle();
    private int current = 0;
    private int previous = -1;
    private float transitionAge = 0f;
    private boolean complete = false;

    public EndingComicScreen(Main game) { this(game, 2); }

    public EndingComicScreen(Main game, int part) {
        this.game = game;
        if (part != 2 && part != 3) throw new IllegalArgumentException("Unknown comic part: " + part);
        this.part = part;
        if (part == 2) {
            // Giữ nguyên toàn bộ bố cục 5 khung của Map 4.
            total = 5;
            heading = "PIXEL FISH - PART 2 - THE SHADOW BENEATH";
            slots = new Rectangle[]{
                new Rectangle(25f,459f,535f,200f),
                new Rectangle(25f,252f,215f,199f),
                new Rectangle(248f,252f,312f,199f),
                new Rectangle(25f,60f,535f,185f),
                new Rectangle(576f,60f,676f,599f)
            };
            focusFinal = new Rectangle(565f,49f,696f,620f);
        } else {
            // Ba khung nhỏ phía trên; toàn cảnh di tích ở khung lớn phía dưới.
            total = 4;
            heading = "PIXEL FISH - PART 3 - ENDLESS TUNNEL";
            slots = new Rectangle[]{
                new Rectangle(30f,457f,420f,202f),
                new Rectangle(459f,457f,402f,202f),
                new Rectangle(870f,457f,380f,202f),
                new Rectangle(40f,58f,1200f,388f)
            };
            focusFinal = new Rectangle(25f,52f,1230f,400f);
        }
        panels = new Texture[total];
        String prefix = part == 2 ? "map4_panel_" : "map7_panel_";
        for (int i = 0; i < total; i++) {
            panels[i] = new Texture(Gdx.files.internal(
                    "images/cutscenes/" + prefix + (i+1) + ".png"));
            panels[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        com.badlogic.gdx.graphics.Pixmap pix =
                new com.badlogic.gdx.graphics.Pixmap(1,1,com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        pix.setColor(Color.WHITE); pix.fill();
        white = new Texture(pix);
        pix.dispose();
        font.getData().setScale(1.28f);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override public void show() { Gdx.input.setCursorCatched(false); }

    @Override public void render(float delta) {
        transitionAge = Math.min(TRANSITION,transitionAge + Math.min(delta,.05f));
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.finishEndingComic(); return;
        }
        boolean input = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER);
        if (input) {
            click.set(Gdx.input.getX(),Gdx.input.getY());
            viewport.unproject(click);
            if (complete) {
                if (game.hasStoryResult() && (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                        || Gdx.input.isKeyJustPressed(Input.Keys.SPACE))) {
                    game.finishEndingComic(); return;
                } else if (replayButton.contains(click)) {
                    game.playMenuBubbleSound();
                    restartComic();
                } else if (backButton.contains(click)) {
                    game.finishEndingComic(); return;
                }
            } else if (transitionAge < TRANSITION) {
                transitionAge = TRANSITION; // click de ket thuc hieu ung dang choi
            } else if (current < total - 1) {
                previous = current;
                current++;
                transitionAge = 0f;
                game.playMenuBubbleSound();
            } else {
                complete = true;
                game.playMenuBubbleSound();
            }
        }

        Gdx.gl.glClearColor(0.015f,0.025f,0.065f,1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.setColor(.025f,.056f,.12f,1f);
        batch.draw(white,0f,0f,1280f,720f);
        batch.setColor(Color.WHITE);
        font.draw(batch,heading,23f,695f);
        float t = smoothStep(Math.min(1f,transitionAge/TRANSITION));
        // Chi cac khung da xem moi hien o vi tri cua chung.
        for (int i = 0; i < current; i++) {
            if (i == previous && t < 1f) continue;
            drawPanel(i,slots[i],1f,false);
        }
        // Khung vua xem thu nho va truot ve dung slot (tu khung phat to).
        if (previous >= 0 && t < 1f) {
            interpolateRect(previous == total-1 ? focusFinal : focus,
                    slots[previous],t,temp);
            drawPanel(previous,temp,1f,false);
        }
        if (!complete) {
            // Hien khung tiep theo phong to, nguoi xem tap trung vao no.
            Rectangle target = current == total-1 ? focusFinal : focus;
            interpolateRect(slots[current],target,t,temp);
            drawPanel(current,temp,.22f+.78f*t,true);
            batch.setColor(.75f,.90f,1f,1f);
            font.draw(batch,"CLICK / SPACE  -  PANEL " + (current+1) + " / " + total,
                    20f,26f);
        } else {
            drawPanel(total-1,focusFinal,1f,true);
            fill(replayButton,0.08f,0.42f,0.54f,0.98f);
            fill(backButton,0.08f,0.52f,0.30f,0.98f);
            batch.setColor(Color.WHITE);
            font.draw(batch,"REPLAY COMIC",replayButton.x+23f,replayButton.y+28f);
            font.draw(batch,game.hasStoryResult()?"CONTINUE":"BACK TO MAP",backButton.x+28f,backButton.y+28f);
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    private static float smoothStep(float t) { return t * t * (3f - 2f * t); }

    private void restartComic() {
        current=0; previous=-1; transitionAge=0f; complete=false;
    }

    private static void interpolateRect(Rectangle from,Rectangle to,float t,Rectangle dst) {
        dst.set(from.x+(to.x-from.x)*t,from.y+(to.y-from.y)*t,
                from.width+(to.width-from.width)*t,
                from.height+(to.height-from.height)*t);
    }

    private void fill(Rectangle r,float red,float green,float blue,float alpha) {
        batch.setColor(red,green,blue,alpha);
        batch.draw(white,r.x,r.y,r.width,r.height);
        batch.setColor(Color.WHITE);
    }

    private void drawPanel(int i, Rectangle box,float alpha,boolean highlighted) {
        // Khong ve khung mau trang/xanh nua. Chi ve anh tren nen xanh den,
        // khoang cach giua cac panel do slot quyet dinh.
        Texture img = panels[i];
        float scale = Math.min(box.width / img.getWidth(), box.height / img.getHeight());
        float width = img.getWidth() * scale;
        float height = img.getHeight() * scale;
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(img, box.x + (box.width - width) * .5f,
                box.y + (box.height - height) * .5f, width, height);
        batch.setColor(Color.WHITE);
    }

    @Override public void resize(int w,int h) {viewport.update(w,h,true);}
    @Override public void dispose() {
        for(Texture p:panels) p.dispose();
        white.dispose();font.dispose();batch.dispose();
    }
}

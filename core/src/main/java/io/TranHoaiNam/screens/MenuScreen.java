package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;

/** Menu chinh: bon la tao duoc ve RIENG, co hieu ung dua nhe duoi nuoc. */
public class MenuScreen extends ScreenAdapter {
    private final Main game;
    private final MenuArt art = new MenuArt("menu.png");
    private final MenuFishSchools fishes = new MenuFishSchools();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final BitmapFont titleFont = new BitmapFont();
    private final BitmapFont subFont = new BitmapFont();
    private final FitViewport viewport = new FitViewport(1280, 720);
    private final Vector2 mouse = new Vector2();
    private final Rectangle[] buttons = {
            new Rectangle(255f, 440f, 365f, 88f), // New Game: tren trai
            new Rectangle(625f, 332f, 365f, 88f), // Continue: giua phai
            new Rectangle(278f, 222f, 365f, 88f), // Settings: giua trai
            new Rectangle(602f, 112f, 365f, 88f)  // Exit: duoi phai
    };
    private final String[] texts = {"NEW GAME", "CONTINUE", "SETTINGS", "EXIT"};
    private float time;
    private boolean showNewGameConfirm;
    private final Rectangle confirmYes = new Rectangle(385f, 241f, 214f, 64f);
    private final Rectangle confirmNo = new Rectangle(678f, 241f, 214f, 64f);

    public MenuScreen(Main game) {
        this.game = game;
        font.getData().setScale(2.3f);
        titleFont.getData().setScale(4.2f);
        subFont.getData().setScale(1.8f);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override public void show() { Gdx.input.setCursorCatched(false); }

    @Override
    public void render(float delta) {
        time += Math.min(delta, 0.05f);
        fishes.update(delta); // Ca boi tu do ngay tu menu chinh, khong phai vao Settings.
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (showNewGameConfirm) {
                if (confirmYes.contains(mouse)) {
                    showNewGameConfirm = false;
                    game.newGame();
                    return;
                }
                if (confirmNo.contains(mouse)) showNewGameConfirm = false;
            } else {
                for (int i = 0; i < buttons.length; i++) {
                    if (!buttons[i].contains(mouse)) continue;
                    switch (i) {
                        case 0:
                            game.playMenuBubbleSound();
                            if (game.hasSave()) showNewGameConfirm = true;
                            else { game.newGame(); return; }
                            break;
                        case 1:
                            if (game.hasSave()) {
                                game.playMenuBubbleSound();
                                game.continueGame();
                                return;
                            }
                            break;
                        case 2: game.openSettings(); return;
                        case 3: Gdx.app.exit(); return;
                        default: break;
                    }
                    break;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (showNewGameConfirm) showNewGameConfirm = false;
            else Gdx.app.exit();
        }

        Gdx.gl.glClearColor(0, 0.08f, 0.16f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        art.background(batch);
        fishes.draw(batch);
        art.centered(batch, titleFont, "PIXEL FISH", 640, 637);
        art.centered(batch, subFont, "WAY BACK HOME", 640, 570);
        for (int i = 0; i < buttons.length; i++) {
            art.leafButton(batch, font, buttons[i], texts[i], i != 1 || game.hasSave(),
                    buttons[i].contains(mouse) && !showNewGameConfirm, time, i);
        }
        if (!game.hasSave()) {
            subFont.setColor(.76f,.85f,.89f,.86f);
            subFont.draw(batch,"NO SAVED PROGRESS",708f,310f);
            subFont.setColor(Color.WHITE);
        }
        if (showNewGameConfirm) {
            art.rect(batch,0f,0f,1280f,720f,new Color(.002f,.01f,.022f,.78f));
            art.rect(batch,290f,207f,700f,322f,new Color(.02f,.16f,.22f,.97f));
            art.rect(batch,299f,216f,682f,304f,new Color(.035f,.23f,.29f,.94f));
            art.centered(batch,font,"NEW GAME?",640f,467f);
            art.centered(batch,subFont,"Your current save progress will be reset.",640f,407f);
            art.centered(batch,subFont,"Cleared levels: " + game.highestCleared(),640f,367f);
            art.centered(batch,subFont,"Start again from Level 1?",640f,333f);
            art.button(batch,subFont,confirmYes,"CONFIRM",true,confirmYes.contains(mouse));
            art.button(batch,subFont,confirmNo,"CANCEL",true,confirmNo.contains(mouse));
        }
        batch.end();
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void dispose() {
        fishes.dispose(); art.dispose(); batch.dispose();
        font.dispose(); titleFont.dispose(); subFont.dispose();
    }
}

package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.TranHoaiNam.Main;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import static io.TranHoaiNam.screens.OceanUi.r;

/** Options dùng cùng bộ tài nguyên và hệ tọa độ với Choose User. */
public final class SettingsScreen extends ScreenAdapter {
    private final Main game;
    private final MenuArt art = new MenuArt("menu.png");
    private final MenuFishSchools fish = new MenuFishSchools();
    private final OceanUi ui = new OceanUi();
    private final SpriteBatch batch = new SpriteBatch();
    private final FitViewport viewport = new FitViewport(1280, 720);
    private final Vector2 mouse = new Vector2();

    // Tọa độ từ trên xuống, dùng chung độ dịch chuyển khi vẽ và kiểm tra chuột.
    private final Rectangle panel = r(157,176,966,468);
    private final Rectangle profileCard = r(205,249,316,280);
    private final Rectangle soundCard = r(545,249,530,280);
    private final Rectangle music = r(579,298,214,49);
    private final Rectangle sound = r(826,298,214,49);
    private final Rectangle master = r(579,357,461,48);
    private final Rectangle minus = r(579,450,66,46);
    private final Rectangle plus = r(974,450,66,46);
    private final Rectangle volumeField = r(657,450,305,46);
    private final Rectangle changeUser = r(248,553,280,60);
    private final Rectangle back = r(752,553,280,60);
    private float time, dy;

    public SettingsScreen(Main game) {
        this.game = game;
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override public void show() { Gdx.input.setCursorCatched(false); }
    private boolean hit(Rectangle rect) { return OceanUi.hit(rect, mouse, dy); }
    private String onOff(boolean enabled) { return enabled ? "ON" : "OFF"; }
    private String toggleKind(boolean enabled) { return enabled ? "green" : "blue"; }

    @Override public void render(float delta) {
        time += Math.min(delta, .05f);
        dy = OceanUi.bob(time);
        fish.update(delta);
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.openMenu();
            return;
        }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (hit(back)) {
                game.playMenuBubbleSound(); game.openMenu(); return;
            } else if (hit(changeUser)) {
                game.playMenuBubbleSound(); game.openProfiles(true); return;
            } else if (hit(music)) {
                game.setMusicEnabled(!game.musicEnabled()); game.playMenuBubbleSound();
            } else if (hit(sound)) {
                game.setSfxEnabled(!game.sfxEnabled()); game.playMenuBubbleSound();
            } else if (hit(master)) {
                game.setMasterSoundEnabled(!game.masterSoundEnabled()); game.playMenuBubbleSound();
            } else if (hit(minus) && game.masterVolume() > .001f) {
                game.setMasterVolume(game.masterVolume() - .10f); game.playMenuBubbleSound();
            } else if (hit(plus) && game.masterVolume() < .999f) {
                game.setMasterVolume(game.masterVolume() + .10f); game.playMenuBubbleSound();
            }
        }

        Gdx.gl.glClearColor(0,.06f,.13f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        // Cá nền phải vẽ trước kính và thẻ hồ sơ; không dùng ảnh nền đóng sẵn chữ.
        art.background(batch);
        fish.draw(batch);
        ui.logo(batch,640,8,490);
        ui.panel(batch,"choose_panel",panel,dy,time);
        ui.heading(batch,"OPTIONS",192+dy,490);
        drawProfile();
        drawAudio();
        ui.button(batch,changeUser,"SWITCH USER","blue",true,mouse,dy);
        ui.button(batch,back,"BACK","blue",true,mouse,dy);
        batch.end();
    }

    private void drawProfile() {
        Profile p = game.activeProfile();
        int level = p == null ? game.currentLevel() : p.level();
        ui.image(batch,"card_selected",profileCard,dy);
        ui.fish(batch,level,363,321+dy,220,116,time);
        ui.image(batch,"nameplate",243,376+dy,240,39);
        ui.label(batch,game.profileName(),363,395+dy,25,new Color(.24f,.13f,.07f,1),207);
        ui.image(batch,"medal_star",239,425+dy,27,27);
        ui.label(batch,"Map: "+level+" / 20",373,439+dy,23,OceanUi.WHITE,225);
        ui.image(batch,"trophy",239,461+dy,27,27);
        ui.label(batch,"Best: "+(p==null?0:p.best()),373,475+dy,23,OceanUi.CREAM,225);
        ui.label(batch,game.profileAvatarLabel(),363,496+dy,19,OceanUi.WHITE,250);
    }

    private void drawAudio() {
        ui.image(batch,"audio_panel",soundCard,dy);
        ui.label(batch,"AUDIO",809,277+dy,26,OceanUi.CREAM,450);
        ui.button(batch,music,"MUSIC: "+onOff(game.musicEnabled()),toggleKind(game.musicEnabled()),true,mouse,dy);
        ui.button(batch,sound,"SFX: "+onOff(game.sfxEnabled()),toggleKind(game.sfxEnabled()),true,mouse,dy);
        ui.button(batch,master,"MASTER SOUND: "+onOff(game.masterSoundEnabled()),toggleKind(game.masterSoundEnabled()),true,mouse,dy);
        ui.label(batch,"MASTER VOLUME",809,427+dy,22,OceanUi.WHITE,440);
        ui.image(batch,"input",volumeField,dy);
        ui.label(batch,Math.round(game.masterVolume()*100)+"%",809,473+dy,29,OceanUi.CREAM,265);
        ui.button(batch,minus,"-","blue",game.masterVolume()>.001f,mouse,dy);
        ui.button(batch,plus,"+","blue",game.masterVolume()<.999f,mouse,dy);
    }

    @Override public void resize(int w,int h) { viewport.update(w,h,true); }
    @Override public void dispose() { fish.dispose(); art.dispose(); ui.dispose(); batch.dispose(); }
}

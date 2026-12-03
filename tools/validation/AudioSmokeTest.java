import com.badlogic.gdx.audio.Music;
import io.TranHoaiNam.audio.DynamicMusicController;

/** Regression checks for mute, scene mixing, retry cues and borrowed-resource ownership. */
public final class AudioSmokeTest {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    private static final class Track implements Music {
        boolean playing, looping, disposed;
        float volume, position;
        int starts, stops;
        public void play(){playing=true;starts++;}
        public void pause(){playing=false;}
        public void stop(){playing=false;position=0;stops++;}
        public boolean isPlaying(){return playing;}
        public void setLooping(boolean value){looping=value;}
        public boolean isLooping(){return looping;}
        public void setVolume(float value){volume=value;}
        public float getVolume(){return volume;}
        public void setPan(float pan,float value){volume=value;}
        public void setPosition(float value){position=value;}
        public float getPosition(){return position;}
        public void dispose(){disposed=true;playing=false;}
        public void setOnCompletionListener(OnCompletionListener listener){}
    }
    private static void advance(DynamicMusicController music,int frames){for(int i=0;i<frames;i++)music.update(1f/60f);}
    public static void main(String[] args) {
        Track menu=new Track(),map=new Track(),danger=new Track(),combo=new Track(),win=new Track(),lose=new Track();
        DynamicMusicController music=new DynamicMusicController(new Music[]{menu,map,map},danger,combo,win,lose);
        music.configure(true,.7f);music.scene(0);advance(music,120);
        check(menu.playing && !map.playing,"Only the selected scene should start");
        check(Math.abs(menu.volume-.49f)<.002f,"Master gain should be applied to scene music");
        music.scene(1);advance(music,1);
        check(menu.playing && map.playing,"Scene changes should overlap during the crossfade");
        advance(music,120);
        check(!menu.playing && map.playing,"Old scene must pause after fading out");
        music.mood(DynamicMusicController.Mood.DANGER);advance(music,120);
        check(danger.playing && !combo.playing,"Danger should select its own loop");
        check(map.volume<.12f,"Danger should duck the map theme");
        music.mood(DynamicMusicController.Mood.COMBO);advance(music,120);
        check(combo.playing && !danger.playing,"Combo should replace the danger layer smoothly");
        music.mood(DynamicMusicController.Mood.VICTORY);
        check(win.playing,"Winning should play a musical cue once");
        int starts=win.starts;music.mood(DynamicMusicController.Mood.VICTORY);
        check(win.starts==starts,"Repeated result frames must not restart the victory cue");
        music.mood(DynamicMusicController.Mood.CALM);
        check(!win.playing,"A quick replay must stop the old victory cue");
        music.mood(DynamicMusicController.Mood.DEFEAT);music.mood(DynamicMusicController.Mood.DANGER);
        check(!lose.playing,"A retry must stop the defeat cue even if its first state is danger");
        advance(music,120);music.configure(false,.7f);advance(music,30);
        check(!menu.playing&&!map.playing&&!danger.playing&&!combo.playing&&!win.playing&&!lose.playing,"Music OFF must remain silent");
        music.configure(true,0f);advance(music,30);
        check(!map.playing&&!danger.playing,"Zero master volume must not restart streams");
        music.configure(true,.6f);advance(music,30);music.suspend();advance(music,30);
        check(!map.playing&&!danger.playing,"Background suspension must remain silent");
        music.resume();advance(music,30);
        check(map.playing&&danger.playing,"Resuming should restore the active mix");
        music.dispose();
        check(!menu.disposed&&!map.disposed,"The controller must not dispose borrowed map music");
        check(danger.disposed&&combo.disposed&&win.disposed&&lose.disposed,"The controller must dispose every owned cue");
        System.out.println("AudioSmokeTest PASS: "+checks+" checks");
    }
}

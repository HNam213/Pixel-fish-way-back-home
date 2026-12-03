package io.TranHoaiNam.journal;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import io.TranHoaiNam.managers.ProfileManager.Profile;
import java.util.HashSet;
import java.util.Set;

/** Save riêng theo UUID. Chỉ ghi đĩa theo đợt, không flush mỗi con cá. */
public final class JournalManager {
    private static Preferences prefs;
    private static String profileId;
    private static java.lang.ref.WeakReference<Object> run;
    private static int map;
    private static boolean observing,dirty;
    private static float cx,cy,hw,hh,flushClock;
    private static String notice="";
    private static float noticeLeft;
    private static final Set<String> seenRun=new HashSet<String>();
    private JournalManager(){}
    public static void bind(Profile p){
        String id=p==null?null:p.id;
        if(id==null?profileId==null:id.equals(profileId))return;
        flush();profileId=id;prefs=id==null?null:Gdx.app.getPreferences("WBH_Journal_"+id);
        run=null;seenRun.clear();notice="";noticeLeft=0;
    }
    public static void begin(Profile p,Object token,int level,boolean playing,float x,float y,float w,float h){
        bind(p);
        if(run==null||run.get()!=token){run=new java.lang.ref.WeakReference<Object>(token);seenRun.clear();notice="";noticeLeft=0;}
        map=level;observing=playing&&prefs!=null;view(x,y,w,h);
        if(observing)mark(level<=4?"blue_fish":"firefish");
    }
    public static void view(float x,float y,float w,float h){cx=x;cy=y;hw=w*.5f;hh=h*.5f;}
    public static String fishId(String path){
        String s=path.endsWith("/")?path.substring(0,path.length()-1):path;
        return s.substring(s.lastIndexOf('/')+1);
    }
    public static void observe(String id,float x,float y,float w,float h){
        if(observing&&Math.abs(x-cx)<=hw+w*.5f&&Math.abs(y-cy)<=hh+h*.5f)mark(id);
    }
    private static void mark(String id){
        CreatureCatalog.Entry e=CreatureCatalog.get(id);
        if(prefs==null||e==null||!seenRun.add(id))return;
        if(!known(id)){prefs.putInteger("first_"+id,map);notice="NEW DISCOVERY: "+e.name;noticeLeft=2.8f;}
        prefs.putInteger("runs_"+id,runs(id)+1);dirty=true;
    }
    public static void eaten(String id){
        if(!observing||prefs==null||CreatureCatalog.get(id)==null)return;
        mark(id);prefs.putInteger("eaten_"+id,eatenCount(id)+1);dirty=true;
    }
    public static boolean known(String id){return first(id)>0;}
    public static int first(String id){return prefs==null?0:prefs.getInteger("first_"+id,0);}
    public static int runs(String id){return prefs==null?0:prefs.getInteger("runs_"+id,0);}
    public static int eatenCount(String id){return prefs==null?0:prefs.getInteger("eaten_"+id,0);}
    public static int totalKnown(){int n=0;for(CreatureCatalog.Entry e:CreatureCatalog.all())if(known(e.id))n++;return n;}
    public static String notice(){return noticeLeft>0?notice:"";}
    public static void tick(float dt){noticeLeft=Math.max(0,noticeLeft-dt);flushClock+=dt;if(flushClock>=3f){flushClock=0;flush();}}
    public static void flush(){if(dirty&&prefs!=null){prefs.flush();dirty=false;}}
    public static void end(){observing=false;flush();}
}

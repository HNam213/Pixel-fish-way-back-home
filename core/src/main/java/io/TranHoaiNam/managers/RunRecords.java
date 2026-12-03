package io.TranHoaiNam.managers;

import com.badlogic.gdx.Preferences;

/** Kỷ lục theo UUID và Map. Giữ nguyên các khóa điểm của bản cũ. */
public final class RunRecords {
    private RunRecords() {}
    public static int best(Preferences p,int map){return Math.max(0,p.getInteger("bestLevel_"+map,0));}
    /** Tổng kỷ lục từng Map, không cộng dồn các lượt chơi lại. Dùng long tránh tràn số. */
    public static long total(Preferences p) {
        long sum=0;
        for(int map=1;map<=20;map++)sum+=best(p,map);
        return sum;
    }
    public static int mapsWithRecord(Preferences p) {
        int count=0;
        for(int map=1;map<=20;map++)if(best(p,map)>0)count++;
        return count;
    }
    public static int fastest(Preferences p,int map){return Math.max(0,p.getInteger("fastestMs_"+map,0));}
    public static int attempts(Preferences p,int map){return Math.max(0,p.getInteger("finishedRuns_"+map,0));}
    public static int wins(Preferences p,int map){return Math.max(0,p.getInteger("wonRuns_"+map,0));}
    /** Chỉ tính lượt đã kết thúc; bỏ cuộc/restart giữa chừng không tính. Điểm xếp hạng chỉ tính lượt thắng. */
    public static boolean record(Preferences p,int map,boolean won,int score,int elapsedMs){
        if(map<1||map>7)throw new IllegalArgumentException("Invalid map: "+map);
        p.putInteger("finishedRuns_"+map,attempts(p,map)+1);
        boolean newBest=won&&score>best(p,map);
        if(won){
            p.putInteger("wonRuns_"+map,wins(p,map)+1);
            p.putInteger("bestLevel_"+map,Math.max(score,best(p,map)));
            p.putInteger("bestScore",Math.max(score,p.getInteger("bestScore",0)));
            int old=fastest(p,map),ms=Math.max(1,elapsedMs);
            if(old==0||ms<old)p.putInteger("fastestMs_"+map,ms);
        }
        p.flush();return newBest;
    }
    public static String time(int ms){
        int sec=Math.max(0,ms)/1000;
        return String.format(java.util.Locale.ROOT,"%d:%02d",sec/60,sec%60);
    }
}

package io.TranHoaiNam.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Tách các lớp trang trí từ hai ảnh concept do người dùng duyệt.
 * Không đưa cá, tên hay điểm số cố định vào thẻ hồ sơ.
 * Nền và cá ngoài khung vẫn do MenuArt/MenuFishSchools vẽ.
 */
final class ProfileConceptArt {
    private static final int W=1648,H=928;
    private static final float SX=1280f/W,SY=720f/H;
    private final List<Texture> owned=new ArrayList<>();
    private final GlyphLayout measure=new GlyphLayout();
    final Part logo,namePanel,editPanel,choosePanel,gold,blue,empty;
    private final Part mini;
    private final Texture white;

    static ProfileConceptArt load(){
        FileHandle n=Gdx.files.internal("images/ui/profile/enter_name.png");
        FileHandle c=Gdx.files.internal("images/ui/profile/choose_user.png");
        if(!n.exists()||!c.exists())return null;
        try{return new ProfileConceptArt(n,c);}
        catch(RuntimeException e){Gdx.app.error("Profile UI","Cannot load concept art",e);return null;}
    }

    static Rectangle rect(float x,float top,float w,float h){
        return new Rectangle(x*SX,(H-top-h)*SY,w*SX,h*SY);
    }

    final class Part {
        final Texture image; final Rectangle bounds;
        Part(Texture image,Rectangle bounds){this.image=image;this.bounds=bounds;}
        void draw(SpriteBatch batch){draw(batch,bounds);}
        void draw(SpriteBatch batch,Rectangle r){batch.draw(image,r.x,r.y,r.width,r.height);}
    }

    private ProfileConceptArt(FileHandle name,FileHandle choose){
        Pixmap n=normalized(name),c=normalized(choose);
        try{
            // Logo cùng phong cách cho hai màn. Giữ cả vệt nước và san hô quanh logo.
            logo=part(n,505,26,621,220,new int[]{
                546,48,583,27,659,28,697,36,780,30,865,30,944,30,1049,42,
                1095,77,1085,115,1112,153,1121,207,1078,237,1009,242,948,232,
                706,241,609,236,550,224,512,197,509,145,544,115});
            // Xóa tên mẫu khỏi ô nhập; giữ nguyên viền cyan, vỏ sò và tiêu đề.
            wash(n,570,477,510,69,1000,1068);
            int[] np={350,385,365,343,389,315,406,297,431,269,473,291,511,308,
                619,287,687,294,743,280,774,249,806,233,858,244,901,288,
                963,290,1033,304,1117,296,1150,270,1201,274,1235,300,
                1268,344,1283,398,1273,662,1255,730,1219,763,1159,775,
                455,775,401,763,366,730,351,676};
            namePanel=part(n,345,231,943,550,np);
            // Rename/Delete tái sử dụng cùng bộ khung, chỉ thay tiêu đề và nhãn.
            wash(n,586,353,490,69,570,590);
            wash(n,699,643,254,57,674,695);
            editPanel=part(n,345,231,943,550,np);
            // Tách thẻ trước khi xóa các thẻ cố định trong panel chính.
            empty=part(c,1024,336,297,323,null);
            // Xóa cá mẫu, tên mẫu và số liệu mẫu; giữ nền, cây, bảng tên và viền.
            wash(c,401,359,207,135,615,631);
            wash(c,465,503,106,37,411,448);
            wash(c,428,558,206,78,625,638);
            gold=part(c,344,320,325,352,null);
            wash(c,766,360,169,133,941,960);
            wash(c,777,503,130,37,745,773);
            wash(c,768,558,195,78,950,965);
            blue=part(c,693,334,299,326,null);
            // Nút phụ được cắt từ nút BACK, xóa chữ và mũi tên trước khi dùng.
            Pixmap btn=new Pixmap(275,80,Pixmap.Format.RGBA8888);
            btn.setBlending(Pixmap.Blending.None);
            btn.drawPixmap(c,300,718,275,80,0,0,275,80);
            wash(btn,47,14,204,50,23,39);
            mini=part(btn,0,0,275,80,null);
            btn.dispose();
            // Xóa toàn bộ card gốc khỏi nền chính để chọn, tạo, phân trang tự do.
            wash(c,340,316,989,360,673,687);
            int[] cp={240,325,251,286,295,258,352,239,409,251,468,242,
                479,205,519,190,555,203,1026,203,1063,192,1114,195,1153,211,
                1166,241,1221,256,1274,241,1347,254,1390,284,1410,326,
                1410,752,1396,786,1362,811,1314,831,327,831,274,813,248,783,240,746};
            choosePanel=part(c,235,190,1180,644,cp);
            Pixmap p=new Pixmap(1,1,Pixmap.Format.RGBA8888);
            p.setColor(Color.WHITE);p.fill();white=new Texture(p);p.dispose();
            owned.add(white);
        }finally{n.dispose();c.dispose();}
    }

    private static Pixmap normalized(FileHandle file){
        Pixmap original=new Pixmap(file);
        Pixmap result=new Pixmap(W,H,Pixmap.Format.RGBA8888);
        result.setBlending(Pixmap.Blending.None);
        result.setFilter(Pixmap.Filter.NearestNeighbour);
        result.drawPixmap(original,0,0,original.getWidth(),original.getHeight(),0,0,W,H);
        original.dispose();
        return result;
    }

    /** Phủ vùng chữ/ảnh mẫu bằng màu nền cùng hàng, tránh vẽ cứng dữ liệu giả. */
    private static void wash(Pixmap p,int x,int y,int w,int h,int sampleA,int sampleB){
        int maxX=p.getWidth()-1,maxY=p.getHeight()-1;
        sampleA=Math.max(0,Math.min(maxX,sampleA));
        sampleB=Math.max(sampleA,Math.min(maxX,sampleB));
        int[] rows=new int[h];
        for(int dy=0;dy<h;dy++){
            int yy=Math.min(maxY,y+dy);
            long rr=0,gg=0,bb=0;int count=0;
            for(int xx=sampleA;xx<=sampleB;xx++){
                int k=p.getPixel(xx,yy);rr+=(k>>>24)&255;gg+=(k>>>16)&255;bb+=(k>>>8)&255;count++;
            }
            rows[dy]=((int)(rr/count)<<24)|((int)(gg/count)<<16)|((int)(bb/count)<<8)|255;
        }
        for(int dy=0;dy<h&&y+dy<=maxY;dy++)
            for(int dx=0;dx<w&&x+dx<=maxX;dx++)
                p.drawPixel(x+dx,y+dy,rows[dy]);
    }

    private Part part(Pixmap p,int x,int y,int w,int h,int[] polygon){
        Pixmap cut=new Pixmap(w,h,Pixmap.Format.RGBA8888);
        cut.setBlending(Pixmap.Blending.None);
        cut.drawPixmap(p,x,y,w,h,0,0,w,h);
        if(polygon!=null){
            for(int yy=0;yy<h;yy++)for(int xx=0;xx<w;xx++)
                if(!inside(x+xx,y+yy,polygon))cut.drawPixel(xx,yy,0);
        }
        Texture t=new Texture(cut);
        t.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
        cut.dispose();owned.add(t);
        return new Part(t,rect(x,y,w,h));
    }
    private static boolean inside(float x,float y,int[] poly){
        boolean ok=false;
        for(int i=0,j=poly.length-2;i<poly.length;j=i,i+=2){
            float xi=poly[i],yi=poly[i+1],xj=poly[j],yj=poly[j+1];
            if((yi>y)!=(yj>y)&&x<(xj-xi)*(y-yi)/(yj-yi)+xi)ok=!ok;
        }
        return ok;
    }

    void center(SpriteBatch batch,BitmapFont font,String value,float cx,float cy,float maxWidth,Color color){
        centerWorld(batch,font,value,cx*SX,(H-cy)*SY,maxWidth*SX,color);
    }
    void centerWorld(SpriteBatch batch,BitmapFont font,String value,float cx,float cy,float width,Color color){
        float oldX=font.getData().scaleX,oldY=font.getData().scaleY;
        measure.setText(font,value);
        if(measure.width>width&&measure.width>0){
            float ratio=width/measure.width; font.getData().setScale(oldX*ratio,oldY*ratio);
            measure.setText(font,value);
        }
        float x=cx-measure.width/2f,y=cy+measure.height/2f;
        font.setColor(.012f,.035f,.065f,.85f);
        font.draw(batch,value,x+1.3f,y-1.5f);
        font.setColor(color);font.draw(batch,value,x,y);
        font.setColor(Color.WHITE);font.getData().setScale(oldX,oldY);
    }
    void smallButton(SpriteBatch batch,BitmapFont font,Rectangle r,String label,boolean hover,boolean enabled){
        batch.setColor(enabled?Color.WHITE:new Color(.55f,.60f,.65f,.8f));mini.draw(batch,r);
        batch.setColor(Color.WHITE);
        if(hover&&enabled)highlight(batch,r);
        centerWorld(batch,font,label,r.x+r.width/2,r.y+r.height/2,r.width*.83f,Color.WHITE);
    }
    void highlight(SpriteBatch batch,Rectangle r){
        batch.setColor(1f,.94f,.66f,.13f);batch.draw(white,r.x,r.y,r.width,r.height);
        batch.setColor(Color.WHITE);
    }
    void dim(SpriteBatch batch,Rectangle r){
        batch.setColor(.015f,.05f,.08f,.45f);batch.draw(white,r.x,r.y,r.width,r.height);
        batch.setColor(Color.WHITE);
    }
    void dispose(){for(Texture t:owned)t.dispose();}
}

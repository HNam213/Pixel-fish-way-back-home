package io.TranHoaiNam.assets;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import java.util.HashMap;
import java.util.Map;

/** Ảnh UI dùng chung suốt phiên chạy, không load lại mỗi khi chuyển màn.
 * Không chứa tài nguyên gameplay. Gọi trên render thread. */
public final class MenuTextures {
    private static final Map<String,Texture> CACHE=new HashMap<>();
    private MenuTextures(){}
    public static Texture get(FileHandle file){
        Texture texture=CACHE.get(file.path());
        if(texture==null){
            texture=new Texture(file);
            texture.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);
            CACHE.put(file.path(),texture);
        }
        return texture;
    }
    public static void disposeAll(){
        for(Texture texture:CACHE.values())texture.dispose();
        CACHE.clear();
    }
}

package io.TranHoaiNam.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Mỗi hồ sơ có UUID và kho Preferences riêng; đổi tên không làm mất tiến độ. */
public final class ProfileManager {
    private final Preferences index = Gdx.app.getPreferences("WayBackHome_Profiles");
    private final List<String> ids = new ArrayList<>();

    public ProfileManager() {
        for (String id : index.getString("ids", "").split(","))
            if (!id.isEmpty() && !ids.contains(id)) ids.add(id);
    }

    public List<String> ids() { return new ArrayList<>(ids); }
    public String active() {
        String id = index.getString("active", "");
        return ids.contains(id) ? id : "";
    }
    public Preferences data(String id) {
        if (!ids.contains(id)) throw new IllegalArgumentException("Unknown profile");
        return store(id);
    }
    private Preferences store(String id) {
        return Gdx.app.getPreferences("WBH_User_" + id);
    }
    public String name(String id) { return data(id).getString("name", "Player"); }
    public int cleared(String id) { return Math.max(0, Math.min(20, data(id).getInteger("highestCleared", 0))); }
    public int totalBest(String id) {
        int sum = 0;
        for (int i=1; i<=20; i++) sum += data(id).getInteger("best_"+i, 0);
        return sum;
    }
    public String create(String name) {
        name = validate(name, "");
        String id = UUID.randomUUID().toString();
        Preferences p = store(id);
        // Chuyển tiến độ cũ đúng một lần, giữ nguyên bản lưu gốc để dự phòng.
        if (!index.getBoolean("migrated", false)) {
            p.put(Gdx.app.getPreferences("PixelFishProgressV1").get());
            index.putBoolean("migrated", true);
        }
        p.putString("name", name).flush();
        ids.add(id);
        saveIndex();
        return id;
    }
    public void select(String id) {
        data(id);
        index.putString("active", id).flush();
    }
    public void rename(String id, String name) {
        data(id).putString("name", validate(name, id)).flush();
    }
    public void delete(String id) {
        Preferences p = data(id);
        // Bỏ liên kết trước, tránh chọn lại hồ sơ đã xóa.
        ids.remove(id);
        if (id.equals(active()) || id.equals(index.getString("active", "")))
            index.remove("active");
        saveIndex();
        p.clear();
        p.flush();
    }
    private String validate(String name, String except) {
        name = name == null ? "" : name.trim();
        if (name.isEmpty() || name.length() > 24 || !name.matches("[ -~]+"))
            throw new IllegalArgumentException("Enter 1-24 English letters, numbers or symbols.");
        for (String id : ids)
            if (!id.equals(except) && name(id).equalsIgnoreCase(name))
                throw new IllegalArgumentException("This name is already taken.");
        return name;
    }
    private void saveIndex() {
        index.putString("ids", String.join(",", ids)).flush();
    }
}

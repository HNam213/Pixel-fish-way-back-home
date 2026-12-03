package io.TranHoaiNam.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Hồ sơ độc lập: UUID ổn định khi đổi tên, không dùng tên làm khóa save. */
public final class ProfileManager {
    public static final int CAPACITY = 3;
    public static final int MAX_NAME = 20;
    private final Preferences index = Gdx.app.getPreferences("WayBackHomeProfilesV2");
    private final Preferences legacy;
    private final List<Profile> profiles = new ArrayList<>();
    public static final class Profile {
        public final String id;
        public String name;
        public final Preferences save;
        Profile(String id, String name) {
            this.id = id; this.name = name;
            this.save = Gdx.app.getPreferences("WayBackHomeUser_" + id);
        }
        public int level() { return Math.max(1, Math.min(20, save.getInteger("highestCleared", 0) + 1)); }
        public int best() { return Math.max(0, save.getInteger("bestScore", 0)); }
    }
    public ProfileManager(Preferences legacy) {
        this.legacy = legacy;
        String ids = index.getString("ids", "");
        for (String id : ids.split(",")) {
            if (id.isEmpty() || profiles.size() >= CAPACITY) continue;
            String name = index.getString("name_" + id, "");
            if (!name.isEmpty()) profiles.add(new Profile(id, name));
        }
    }
    public List<Profile> all() { return Collections.unmodifiableList(profiles); }
    public Profile last() {
        String id = index.getString("last", "");
        for (Profile p : profiles) if (p.id.equals(id)) return p;
        return profiles.isEmpty() ? null : profiles.get(0);
    }
    public String validate(String raw, Profile exclude) {
        String name = raw.trim();
        if (name.isEmpty()) return "Enter a name first.";
        if (name.length() > MAX_NAME || !name.matches("[A-Za-z0-9 _.-]+")) return "Use 1-20 letters, digits or spaces.";
        for (Profile p : profiles) if (p != exclude && p.name.equalsIgnoreCase(name)) return "That name is already used.";
        return "";
    }
    public Profile create(String raw) {
        if (profiles.size() >= CAPACITY || !validate(raw, null).isEmpty()) return null;
        Profile p = new Profile(UUID.randomUUID().toString(), raw.trim());
        // Lần đầu chuyển tiến độ cũ sang hồ sơ đầu tiên. Không xóa dữ liệu gốc.
        if (!index.getBoolean("legacyImported", false)) {
            p.save.putInteger("highestCleared", legacy.getInteger("highestCleared", 0));
            p.save.putBoolean("started", legacy.getBoolean("started", false) || legacy.getInteger("highestCleared", 0) > 0);
            p.save.flush();
            index.putBoolean("legacyImported", true);
        } else {
            // Hồ sơ mới bắt đầu từ Map 1; không dùng save chung hay hồ sơ trước.
            p.save.putInteger("highestCleared",0);
            p.save.putInteger("bestScore",0);
            p.save.putBoolean("started",false);
            p.save.flush();
        }
        profiles.add(p); select(p); persist(); return p;
    }
    public void select(Profile p) { if (profiles.contains(p)) index.putString("last", p.id).flush(); }
    public void rename(Profile p, String raw) {
        if (profiles.contains(p) && validate(raw, p).isEmpty()) { p.name = raw.trim(); persist(); }
    }
    public void delete(Profile p) {
        if (!profiles.remove(p)) return;
        index.remove("name_" + p.id);
        if (p.id.equals(index.getString("last", ""))) index.remove("last");
        persist();
        // Giữ file save của UUID đã xóa để không mất dữ liệu do lỗi ghi index.
    }
    private void persist() {
        StringBuilder ids = new StringBuilder();
        for (Profile p : profiles) {
            if (ids.length() > 0) ids.append(',');
            ids.append(p.id); index.putString("name_" + p.id, p.name);
        }
        index.putString("ids", ids.toString()).flush();
    }
}

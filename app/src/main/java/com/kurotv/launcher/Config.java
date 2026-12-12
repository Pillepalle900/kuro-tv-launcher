package com.kurotv.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Config {
    private static final String PREFS = "kuro_tv_prefs";
    private static final String KEY_JSON = "config_v2_json";

    public static volatile int revision = 1;

    public String iconSize = "M"; // S=64dp, M=76dp, L=88dp
    public String squircleStyle = "squircle"; // squircle (22%), rounded (14dp), circle (50%)
    public String accent = "Weiß";
    public String background = "black"; // black, blur, image
    public String backgroundImage = "";

    public boolean showDate = true;
    public boolean showWeather = false;
    public String weatherCity = "";
    public boolean showFocusedLabel = true;
    public boolean showHdmiInDock = false;

    public String startup = "launcher"; // launcher, hdmi1..hdmi4, livetv
    public boolean launchOnWake = true;
    public boolean interceptHome = true;

    public List<String> dockApps = new ArrayList<>();
    public List<String> hiddenApps = new ArrayList<>();
    public List<String> hiddenInputs = new ArrayList<>();

    public static Config createDefault() {
        Config c = new Config();
        c.dockApps = new ArrayList<>(Arrays.asList(
                "com.google.android.youtube.tv",
                "com.netflix.ninja",
                "com.amazon.amazonvideo.livingroom",
                "com.disney.disneyplus"
        ));
        return c;
    }

    public static synchronized Config load(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_JSON, null);
        if (raw == null || raw.trim().isEmpty()) {
            Config def = createDefault();
            saveInternal(ctx, def, false);
            return def;
        }
        try {
            return fromJsonString(raw);
        } catch (Exception e) {
            Config def = createDefault();
            saveInternal(ctx, def, false);
            return def;
        }
    }

    public static synchronized void save(Context ctx, Config cfg) {
        saveInternal(ctx, cfg, true);
    }

    private static void saveInternal(Context ctx, Config cfg, boolean bumpRev) {
        try {
            String json = cfg.toJson().toString(2);
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_JSON, json)
                    .apply();
            if (bumpRev) {
                revision++;
            }
        } catch (Exception ignored) {
        }
    }

    public static synchronized Config reset(Context ctx) {
        Config def = createDefault();
        saveInternal(ctx, def, true);
        return def;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("iconSize", iconSize);
        obj.put("squircleStyle", squircleStyle);
        obj.put("accent", accent);
        obj.put("background", background);
        obj.put("backgroundImage", backgroundImage);
        obj.put("showDate", showDate);
        obj.put("showWeather", showWeather);
        obj.put("weatherCity", weatherCity);
        obj.put("showFocusedLabel", showFocusedLabel);
        obj.put("showHdmiInDock", showHdmiInDock);
        obj.put("startup", startup);
        obj.put("launchOnWake", launchOnWake);
        obj.put("interceptHome", interceptHome);

        JSONArray da = new JSONArray();
        for (String s : dockApps) da.put(s);
        obj.put("dockApps", da);

        JSONArray ha = new JSONArray();
        for (String s : hiddenApps) ha.put(s);
        obj.put("hiddenApps", ha);

        JSONArray hi = new JSONArray();
        for (String s : hiddenInputs) hi.put(s);
        obj.put("hiddenInputs", hi);
        return obj;
    }

    public static Config fromJsonString(String raw) throws JSONException {
        JSONObject obj = new JSONObject(raw);
        Config c = new Config();
        c.iconSize = obj.optString("iconSize", "M");
        c.squircleStyle = obj.optString("squircleStyle", "squircle");
        c.accent = obj.optString("accent", "Weiß");
        c.background = obj.optString("background", "black");
        c.backgroundImage = obj.optString("backgroundImage", "");
        c.showDate = obj.optBoolean("showDate", true);
        c.showWeather = obj.optBoolean("showWeather", false);
        c.weatherCity = obj.optString("weatherCity", "");
        c.showFocusedLabel = obj.optBoolean("showFocusedLabel", true);
        c.showHdmiInDock = obj.optBoolean("showHdmiInDock", false);
        c.startup = obj.optString("startup", "launcher");
        c.launchOnWake = obj.optBoolean("launchOnWake", true);
        c.interceptHome = obj.optBoolean("interceptHome", true);

        JSONArray da = obj.optJSONArray("dockApps");
        if (da != null) {
            for (int i = 0; i < da.length(); i++) {
                String s = da.optString(i, "");
                if (!s.isEmpty()) c.dockApps.add(s);
            }
        } else {
            c.dockApps = createDefault().dockApps;
        }

        JSONArray ha = obj.optJSONArray("hiddenApps");
        if (ha != null) {
            for (int i = 0; i < ha.length(); i++) {
                String s = ha.optString(i, "");
                if (!s.isEmpty()) c.hiddenApps.add(s);
            }
        }

        JSONArray hi = obj.optJSONArray("hiddenInputs");
        if (hi != null) {
            for (int i = 0; i < hi.length(); i++) {
                String s = hi.optString(i, "");
                if (!s.isEmpty()) c.hiddenInputs.add(s);
            }
        }
        return c;
    }

    public int getIconSizeDp() {
        switch (iconSize) {
            case "S": return 64;
            case "L": return 88;
            default: return 76;
        }
    }

    public int getIconRadiusDp() {
        int size = getIconSizeDp();
        if ("circle".equals(squircleStyle)) return size / 2;
        if ("rounded".equals(squircleStyle)) return 14;
        return Math.round(size * 0.22f); // iOS Squircle 22%
    }

    public int getDockSpacingDp() {
        switch (iconSize) {
            case "S": return 12;
            case "L": return 18;
            default: return 14;
        }
    }

    public int getThemeBackgroundColor() {
        return Color.BLACK;
    }

    public int getAccentColor() {
        switch (accent) {
            case "Silber": return Color.parseColor("#D0D4DC");
            case "Eisblau": return Color.parseColor("#7FD4FF");
            case "Amber": return Color.parseColor("#FFB547");
            case "Smaragd": return Color.parseColor("#3DDC97");
            case "Rosé": return Color.parseColor("#FF7EB6");
            case "Violett": return Color.parseColor("#B18CFF");
            default: return Color.parseColor("#FFFFFF");
        }
    }

    public static File getBackupFile(Context ctx, boolean forWrite) {
        File primaryDir = new File(Environment.getExternalStorageDirectory(), "KuroTVLauncher");
        if (forWrite) {
            if (primaryDir.exists() || primaryDir.mkdirs()) {
                if (primaryDir.canWrite()) {
                    return new File(primaryDir, "backup.json");
                }
            }
        } else {
            File primary = new File(primaryDir, "backup.json");
            if (primary.exists() && primary.canRead()) {
                return primary;
            }
        }
        File ext = ctx.getExternalFilesDir(null);
        if (ext == null) ext = ctx.getFilesDir();
        return new File(ext, "backup.json");
    }

    public static String exportBackup(Context ctx, Config cfg) throws Exception {
        File target = getBackupFile(ctx, true);
        if (target.getParentFile() != null) target.getParentFile().mkdirs();
        String json = cfg.toJson().toString(2);
        try (FileOutputStream fos = new FileOutputStream(target)) {
            fos.write(json.getBytes(StandardCharsets.UTF_8));
        }
        return target.getAbsolutePath();
    }

    public static Config importBackup(Context ctx) throws Exception {
        File src = getBackupFile(ctx, false);
        if (!src.exists()) {
            throw new Exception("Keine Backup-Datei gefunden unter " + src.getAbsolutePath());
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (FileInputStream fis = new FileInputStream(src)) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
        }
        String raw = new String(bos.toByteArray(), StandardCharsets.UTF_8);
        Config loaded = fromJsonString(raw);
        save(ctx, loaded);
        return loaded;
    }
}

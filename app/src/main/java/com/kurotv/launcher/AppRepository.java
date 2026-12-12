package com.kurotv.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppRepository {

    public static class AppEntry {
        public final String pkg;
        public final String label;
        public final ActivityInfo activityInfo;

        public AppEntry(String pkg, String label, ActivityInfo activityInfo) {
            this.pkg = pkg;
            this.label = label;
            this.activityInfo = activityInfo;
        }
    }

    public static class Visual {
        public final Drawable drawable;
        public final boolean isFullBleed;
        public final int ambientColor;

        public Visual(Drawable drawable, boolean isFullBleed, int ambientColor) {
            this.drawable = drawable;
            this.isFullBleed = isFullBleed;
            this.ambientColor = ambientColor;
        }
    }

    public interface VisualCallback {
        void onLoaded(Visual visual);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, Visual> CACHE = new HashMap<>();

    public static void clearCache() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    public static List<AppEntry> loadAllLaunchable(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        String selfPkg = ctx.getPackageName();
        Map<String, AppEntry> map = new LinkedHashMap<>();

        Intent leanback = new Intent(Intent.ACTION_MAIN);
        leanback.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        collect(pm, leanback, selfPkg, map);

        Intent launcher = new Intent(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        collect(pm, launcher, selfPkg, map);

        List<AppEntry> list = new ArrayList<>(map.values());
        Collections.sort(list, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return list;
    }

    private static void collect(PackageManager pm, Intent intent, String selfPkg, Map<String, AppEntry> out) {
        try {
            List<ResolveInfo> infos = pm.queryIntentActivities(intent, 0);
            if (infos == null) return;
            for (ResolveInfo ri : infos) {
                if (ri == null || ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                if (pkg == null || pkg.equals(selfPkg) || out.containsKey(pkg)) continue;
                CharSequence cs = ri.loadLabel(pm);
                String label = cs != null ? cs.toString().trim() : pkg;
                if (label.isEmpty()) label = pkg;
                out.put(pkg, new AppEntry(pkg, label, ri.activityInfo));
            }
        } catch (Exception ignored) {
        }
    }

    public static Map<String, AppEntry> toMap(List<AppEntry> entries) {
        Map<String, AppEntry> map = new HashMap<>();
        for (AppEntry e : entries) {
            map.put(e.pkg, e);
        }
        return map;
    }

    public static void loadSquircleVisualAsync(final Context ctx, final AppEntry entry, final VisualCallback cb) {
        synchronized (CACHE) {
            Visual cached = CACHE.get(entry.pkg);
            if (cached != null) {
                cb.onLoaded(cached);
                return;
            }
        }
        final Context appCtx = ctx.getApplicationContext();
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                final Visual v = loadSquircleVisualSync(appCtx, entry);
                synchronized (CACHE) {
                    if (v != null && v.drawable != null) {
                        CACHE.put(entry.pkg, v);
                    }
                }
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.onLoaded(v);
                    }
                });
            }
        });
    }

    private static Visual loadSquircleVisualSync(Context ctx, AppEntry entry) {
        PackageManager pm = ctx.getPackageManager();
        Drawable icon = null;
        try {
            if (entry.activityInfo != null) {
                icon = entry.activityInfo.loadIcon(pm);
            }
        } catch (Throwable ignored) {
        }
        if (icon == null) {
            try {
                icon = pm.getApplicationIcon(entry.pkg);
            } catch (Throwable ignored) {
            }
        }
        if (icon != null) {
            return analyzeIcon(icon);
        }
        try {
            Drawable banner = pm.getApplicationBanner(pm.getApplicationInfo(entry.pkg, 0));
            if (banner != null) return new Visual(banner, true, Color.parseColor("#18181D"));
        } catch (Throwable ignored) {
        }
        return new Visual(null, false, Color.parseColor("#18181D"));
    }

    private static Visual analyzeIcon(Drawable d) {
        try {
            Bitmap bmp;
            if (d instanceof BitmapDrawable && ((BitmapDrawable) d).getBitmap() != null) {
                bmp = Bitmap.createScaledBitmap(((BitmapDrawable) d).getBitmap(), 32, 32, true);
            } else {
                bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                d.setBounds(0, 0, 32, 32);
                d.draw(c);
            }

            // Prüfen, ob das Icon bereits vollflächig oder ein abgerundetes Adaptive/Squircle-Icon ist
            int[] corners = {
                    bmp.getPixel(1, 1),
                    bmp.getPixel(30, 1),
                    bmp.getPixel(1, 30),
                    bmp.getPixel(30, 30)
            };
            int opaqueCorners = 0;
            for (int c : corners) {
                if (Color.alpha(c) > 235) opaqueCorners++;
            }
            int innerEdge = bmp.getPixel(6, 6);
            boolean hasInnerOpaqueShape = Color.alpha(innerEdge) > 235
                    && Color.alpha(bmp.getPixel(25, 6)) > 235
                    && Color.alpha(bmp.getPixel(6, 25)) > 235
                    && Color.alpha(bmp.getPixel(25, 25)) > 235;
            boolean isFullBleed = (opaqueCorners == 4) || hasInnerOpaqueShape;
            if (isFullBleed && opaqueCorners < 4) {
                return new Visual(d, true, Color.rgb(Color.red(innerEdge), Color.green(innerEdge), Color.blue(innerEdge)));
            }

            // Dominante Ambient-Farbe aus dem Icon extrahieren
            float bestScore = -1f;
            int bestColor = Color.parseColor("#1D1F26");
            float[] hsv = new float[3];
            for (int y = 0; y < bmp.getHeight(); y++) {
                for (int x = 0; x < bmp.getWidth(); x++) {
                    int px = bmp.getPixel(x, y);
                    if (Color.alpha(px) < 160) continue;
                    Color.colorToHSV(px, hsv);
                    if (hsv[2] < 0.15f) continue;
                    float score = (hsv[1] * 2.2f) + (hsv[2] * 0.4f);
                    if (score > bestScore) {
                        bestScore = score;
                        bestColor = px;
                    }
                }
            }
            Color.colorToHSV(bestColor, hsv);
            hsv[1] = Math.min(0.60f, Math.max(0.22f, hsv[1]));
            hsv[2] = 0.24f;
            int ambient = Color.HSVToColor(hsv);

            return new Visual(d, isFullBleed, ambient);
        } catch (Throwable ignored) {
            return new Visual(d, false, Color.parseColor("#1D1F26"));
        }
    }

    public static boolean launchApp(Context ctx, String pkg) {
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent intent = pm.getLeanbackLaunchIntentForPackage(pkg);
            if (intent == null) {
                intent = pm.getLaunchIntentForPackage(pkg);
            }
            if (intent == null) {
                Toast.makeText(ctx, "App kann nicht gestartet werden: " + pkg, Toast.LENGTH_SHORT).show();
                return false;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(intent);
            return true;
        } catch (Exception e) {
            Toast.makeText(ctx, "Start fehlgeschlagen: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return false;
        }
    }
}

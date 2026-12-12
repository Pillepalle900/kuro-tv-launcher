package com.kurotv.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.Uri;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class InputHelper {

    public static final String LIVE_TV_PKG = "com.sony.dtv.tvx";

    public static class TvInputEntry {
        public final String id;
        public final String label;
        public final boolean isLiveTv;

        public TvInputEntry(String id, String label, boolean isLiveTv) {
            this.id = id;
            this.label = label;
            this.isLiveTv = isLiveTv;
        }
    }

    public static List<TvInputEntry> loadInputs(Context ctx) {
        List<TvInputEntry> result = new ArrayList<>();
        result.add(new TvInputEntry("livetv", "Live TV", true));

        List<TvInputEntry> hdmi = new ArrayList<>();
        try {
            TvInputManager tim = (TvInputManager) ctx.getSystemService(Context.TV_INPUT_SERVICE);
            if (tim != null) {
                List<TvInputInfo> list = tim.getTvInputList();
                if (list != null) {
                    for (TvInputInfo info : list) {
                        if (info == null) continue;
                        if (info.getType() == TvInputInfo.TYPE_HDMI) {
                            CharSequence cs = info.loadLabel(ctx);
                            String label = cs != null ? cs.toString().trim() : "";
                            if (label.isEmpty()) {
                                label = "HDMI";
                            }
                            hdmi.add(new TvInputEntry(info.getId(), label, false));
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        if (hdmi.isEmpty()) {
            hdmi.add(new TvInputEntry("com.sony.dtv.tvinput.external/.ExternalTvInputService/HW2", "HDMI 1", false));
            hdmi.add(new TvInputEntry("com.sony.dtv.tvinput.external/.ExternalTvInputService/HW3", "HDMI 2", false));
            hdmi.add(new TvInputEntry("com.sony.dtv.tvinput.external/.ExternalTvInputService/HW4", "HDMI 3", false));
            hdmi.add(new TvInputEntry("com.sony.dtv.tvinput.external/.ExternalTvInputService/HW5", "HDMI 4", false));
        } else {
            Collections.sort(hdmi, new Comparator<TvInputEntry>() {
                @Override
                public int compare(TvInputEntry a, TvInputEntry b) {
                    return a.id.compareToIgnoreCase(b.id);
                }
            });
        }

        result.addAll(hdmi);
        return result;
    }

    public static void launchInput(Context ctx, TvInputEntry entry) {
        if (entry.isLiveTv) {
            launchLiveTv(ctx);
            return;
        }
        launchInputId(ctx, entry.id, entry.label);
    }

    public static void launchHdmiByIndex(Context ctx, int index1Based) {
        List<TvInputEntry> all = loadInputs(ctx);
        List<TvInputEntry> hdmiOnly = new ArrayList<>();
        for (TvInputEntry e : all) {
            if (!e.isLiveTv) hdmiOnly.add(e);
        }
        int idx = index1Based - 1;
        if (idx >= 0 && idx < hdmiOnly.size()) {
            launchInput(ctx, hdmiOnly.get(idx));
        } else {
            String fallbackId = "com.sony.dtv.tvinput.external/.ExternalTvInputService/HW" + (index1Based + 1);
            launchInputId(ctx, fallbackId, "HDMI " + index1Based);
        }
    }

    public static void launchInputId(Context ctx, String inputId, String label) {
        try {
            Uri uri = TvContract.buildChannelUriForPassthroughInput(inputId);
            Intent i = new Intent(Intent.ACTION_VIEW, uri);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (i.resolveActivity(ctx.getPackageManager()) == null) {
                i.setDataAndType(uri, "vnd.android.cursor.item/channel");
            }
            ctx.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(ctx, "Eingang " + label + " nicht verfügbar", Toast.LENGTH_SHORT).show();
        }
    }

    public static void launchLiveTv(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent i = pm.getLeanbackLaunchIntentForPackage(LIVE_TV_PKG);
            if (i == null) i = pm.getLaunchIntentForPackage(LIVE_TV_PKG);
            if (i == null) {
                i = new Intent("android.intent.action.VIEW", TvContract.Channels.CONTENT_URI);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(ctx, "Live TV konnte nicht gestartet werden", Toast.LENGTH_SHORT).show();
        }
    }

    public static String getConnectedHdmiSummary(Context ctx) {
        try {
            TvInputManager tim = (TvInputManager) ctx.getSystemService(Context.TV_INPUT_SERVICE);
            if (tim == null) return "HDMI";
            List<TvInputInfo> list = tim.getTvInputList();
            if (list == null) return "HDMI";
            List<String> active = new ArrayList<>();
            for (TvInputInfo info : list) {
                if (info != null && info.getType() == TvInputInfo.TYPE_HDMI) {
                    int state = tim.getInputState(info.getId());
                    if (state == TvInputManager.INPUT_STATE_CONNECTED) {
                        CharSequence cs = info.loadLabel(ctx);
                        active.add(cs != null ? cs.toString() : "HDMI");
                    }
                }
            }
            if (!active.isEmpty()) {
                return active.get(0) + " aktiv";
            }
        } catch (Throwable ignored) {
        }
        return "HDMI";
    }

    public static void openPictureSettings(Context ctx) {
        launchFirstAvailable(ctx,
                new Intent("com.sony.dtv.base.picturesettings"),
                new Intent("android.settings.SETTINGS"));
    }

    public static void openSoundSettings(Context ctx) {
        launchFirstAvailable(ctx,
                new Intent("com.sony.dtv.base.soundsettings"),
                new Intent("android.settings.SOUND_SETTINGS"));
    }

    public static void openBluetoothSettings(Context ctx) {
        launchFirstAvailable(ctx,
                new Intent("com.google.android.intent.action.CONNECT_INPUT"),
                new Intent("android.bluetooth.devicepicker.action.LAUNCH"),
                new Intent("android.settings.SETTINGS"));
    }

    public static void openWifiSettings(Context ctx) {
        launchFirstAvailable(ctx,
                new Intent("android.settings.WIFI_SETTINGS"),
                new Intent("android.settings.SETTINGS"));
    }

    public static void triggerSleep(Context ctx) {
        launchFirstAvailable(ctx,
                new Intent("com.google.android.pano.action.SLEEP"));
    }

    private static void launchFirstAvailable(Context ctx, Intent... intents) {
        PackageManager pm = ctx.getPackageManager();
        for (Intent intent : intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (intent.resolveActivity(pm) != null) {
                    ctx.startActivity(intent);
                    return;
                }
            } catch (Throwable ignored) {
            }
        }
        Toast.makeText(ctx, "Aktion auf diesem Gerät nicht verfügbar", Toast.LENGTH_SHORT).show();
    }
}

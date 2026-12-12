package com.kurotv.launcher;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

public class Startup {
    private static long lastStartupMs = 0L;

    public static void perform(Context ctx, String reason) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastStartupMs < 1000L) return;
        lastStartupMs = now;

        try {
            Config cfg = Config.load(ctx);
            String mode = cfg.startup;
            if ("hdmi1".equals(mode)) {
                InputHelper.launchHdmiByIndex(ctx, 1);
            } else if ("hdmi2".equals(mode)) {
                InputHelper.launchHdmiByIndex(ctx, 2);
            } else if ("hdmi3".equals(mode)) {
                InputHelper.launchHdmiByIndex(ctx, 3);
            } else if ("hdmi4".equals(mode)) {
                InputHelper.launchHdmiByIndex(ctx, 4);
            } else if ("livetv".equals(mode)) {
                InputHelper.launchLiveTv(ctx);
            } else {
                launchHome(ctx);
            }
        } catch (Throwable ignored) {
            launchHome(ctx);
        }
    }

    public static void launchHome(Context ctx) {
        try {
            Intent i = new Intent(ctx, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            i.putExtra("reset_focus", true);
            ctx.startActivity(i);
        } catch (Throwable ignored) {
        }
    }
}

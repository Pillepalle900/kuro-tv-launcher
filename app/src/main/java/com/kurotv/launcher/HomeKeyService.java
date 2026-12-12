package com.kurotv.launcher;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class HomeKeyService extends AccessibilityService {

    private static final Set<String> BLOCKED_LAUNCHERS = new HashSet<>(Arrays.asList(
            "com.google.android.leanbacklauncher",
            "com.google.android.tvlauncher",
            "com.google.android.apps.tv.launcherx",
            "com.sony.dtv.sonyshelf"
    ));

    private long lastRedirectMs = 0L;
    private BroadcastReceiver screenOnReceiver;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        try {
            if (screenOnReceiver == null) {
                screenOnReceiver = new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        try {
                            if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                                Config cfg = Config.load(context);
                                if (cfg.launchOnWake) {
                                    Startup.perform(context.getApplicationContext(), "screen_on");
                                }
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                };
                registerReceiver(screenOnReceiver, new IntentFilter(Intent.ACTION_SCREEN_ON));
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        try {
            if (event == null || event.getKeyCode() != KeyEvent.KEYCODE_HOME) {
                return false;
            }
            Config cfg = Config.load(this);
            if (!cfg.interceptHome) {
                return false;
            }
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                return true;
            }
            if (event.getAction() == KeyEvent.ACTION_UP) {
                Startup.launchHome(this);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        try {
            if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                return;
            }
            CharSequence pkgCs = event.getPackageName();
            if (pkgCs == null) return;
            String pkg = pkgCs.toString();
            if (pkg.equals(getPackageName())) return;
            if (BLOCKED_LAUNCHERS.contains(pkg)) {
                long now = SystemClock.elapsedRealtime();
                if (now - lastRedirectMs >= 800L) {
                    lastRedirectMs = now;
                    Startup.launchHome(this);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onInterrupt() {
    }

    private void cleanupReceiver() {
        try {
            if (screenOnReceiver != null) {
                unregisterReceiver(screenOnReceiver);
                screenOnReceiver = null;
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean onUnbind(Intent intent) {
        cleanupReceiver();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        cleanupReceiver();
        super.onDestroy();
    }
}

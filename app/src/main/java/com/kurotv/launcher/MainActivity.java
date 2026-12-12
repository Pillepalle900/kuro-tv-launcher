package com.kurotv.launcher;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private Config cfg;
    private int lastRevision = -1;
    private boolean packagesDirty = true;

    private FrameLayout rootLayout;
    private ImageView bgImage;
    private View bgDim;
    private LinearLayout lockscreenHeader;
    private TextClock clockView;
    private TextView dateView;

    private LinearLayout dockWrapper;
    private TextView focusedLabelView;
    private FrameLayout dockPill;
    private HorizontalScrollView dockScroll;
    private LinearLayout dockStrip;
    private View firstDockFocus;

    // Quick-Menu Overlay (D-Pad Up oder Menü-Taste)
    private FrameLayout quickMenuScrim;
    private LinearLayout quickMenuCard;
    private View quickMenuFirstFocus;
    private boolean quickMenuOpen = false;
    private View lastFocusedBeforeMenu;

    private String latestWeatherSuffix = "";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable clockDateRefresher = new Runnable() {
        @Override
        public void run() {
            updateDateText();
            handler.postDelayed(this, 30000L);
        }
    };

    private BroadcastReceiver netReceiver;
    private BroadcastReceiver pkgReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cfg = Config.load(this);

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.BLACK);
        rootLayout.setClipChildren(false);

        bgImage = new ImageView(this);
        bgImage.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootLayout.addView(bgImage);

        bgDim = new View(this);
        bgDim.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bgDim.setVisibility(View.GONE);
        rootLayout.addView(bgDim);

        // 1. Zentrierte iPhone-Lockscreen-Uhr oben
        lockscreenHeader = new LinearLayout(this);
        lockscreenHeader.setOrientation(LinearLayout.VERTICAL);
        lockscreenHeader.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout.LayoutParams lhLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lhLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lhLp.topMargin = Ui.dp(this, 72);
        lockscreenHeader.setLayoutParams(lhLp);

        clockView = new TextClock(this);
        clockView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        clockView.setFormat12Hour(null);
        clockView.setFormat24Hour("HH:mm");
        clockView.setSingleLine(true);
        clockView.setTextColor(Color.WHITE);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 72);
        clockView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clockView.setGravity(Gravity.CENTER_HORIZONTAL);
        lockscreenHeader.addView(clockView);

        dateView = new TextView(this);
        dateView.setTextColor(Ui.COLOR_TEXT_SECONDARY);
        dateView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        dateView.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams dvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dvLp.topMargin = Ui.dp(this, 2);
        dateView.setLayoutParams(dvLp);
        lockscreenHeader.addView(dateView);

        rootLayout.addView(lockscreenHeader);

        // 2. Schwebendes macOS-Glas-Dock unten
        dockWrapper = new LinearLayout(this);
        dockWrapper.setOrientation(LinearLayout.VERTICAL);
        dockWrapper.setGravity(Gravity.CENTER_HORIZONTAL);
        dockWrapper.setClipChildren(false);
        dockWrapper.setClipToPadding(false);
        FrameLayout.LayoutParams dwLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dwLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        dwLp.bottomMargin = Ui.dp(this, 32);
        dwLp.leftMargin = Ui.dp(this, 36);
        dwLp.rightMargin = Ui.dp(this, 36);
        dockWrapper.setLayoutParams(dwLp);

        focusedLabelView = new TextView(this);
        focusedLabelView.setTextColor(Color.parseColor("#D4D4DC"));
        focusedLabelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        focusedLabelView.setGravity(Gravity.CENTER_HORIZONTAL);
        focusedLabelView.setAlpha(0f);
        LinearLayout.LayoutParams flLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flLp.bottomMargin = Ui.dp(this, 12);
        focusedLabelView.setLayoutParams(flLp);
        dockWrapper.addView(focusedLabelView);

        dockPill = new FrameLayout(this);
        dockPill.setClipChildren(false);
        dockPill.setClipToPadding(false);
        dockPill.setElevation(Ui.dp(this, 16));
        dockPill.setBackground(Ui.makeTileDrawable(
                this, Ui.COLOR_DOCK_BG, Ui.COLOR_DOCK_BORDER, Math.max(1, Ui.dp(this, 1)), 28));
        LinearLayout.LayoutParams dpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dockPill.setLayoutParams(dpLp);

        dockScroll = new HorizontalScrollView(this);
        dockScroll.setHorizontalScrollBarEnabled(false);
        dockScroll.setClipChildren(false);
        dockScroll.setClipToPadding(false);
        int padH = Ui.dp(this, 18);
        int padV = Ui.dp(this, 14);
        dockScroll.setPadding(padH, padV, padH, padV);

        dockStrip = new LinearLayout(this);
        dockStrip.setOrientation(LinearLayout.HORIZONTAL);
        dockStrip.setGravity(Gravity.CENTER_VERTICAL);
        dockStrip.setClipChildren(false);
        dockStrip.setClipToPadding(false);
        dockScroll.addView(dockStrip);

        dockPill.addView(dockScroll);
        dockWrapper.addView(dockPill);
        rootLayout.addView(dockWrapper);

        // 3. Schlankes Quick-Menu Overlay (ohne TV Neustarten)
        buildQuickMenu();
        setContentView(rootLayout);

        registerReceivers();
        rebuildDock(true);
        playEntranceAnimation();
        refreshWeatherIfEnabled(false);
    }

    private void buildQuickMenu() {
        quickMenuScrim = new FrameLayout(this);
        quickMenuScrim.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        quickMenuScrim.setBackgroundColor(0xAD000000);
        quickMenuScrim.setVisibility(View.GONE);
        quickMenuScrim.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeQuickMenu(); }
        });

        quickMenuCard = new LinearLayout(this);
        quickMenuCard.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                Ui.dp(this, 430), ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.CENTER;
        cp.topMargin = Ui.dp(this, 24);
        cp.bottomMargin = Ui.dp(this, 24);
        quickMenuCard.setLayoutParams(cp);
        quickMenuCard.setPadding(Ui.dp(this, 24), Ui.dp(this, 22), Ui.dp(this, 24), Ui.dp(this, 22));
        quickMenuCard.setBackground(Ui.makeTileDrawable(
                this, 0xEB141418, Ui.COLOR_DOCK_BORDER, Math.max(1, Ui.dp(this, 1)), 22));
        quickMenuCard.setElevation(Ui.dp(this, 20));

        TextView title = new TextView(this);
        title.setText("Quick-Menü");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.bottomMargin = Ui.dp(this, 14);
        title.setLayoutParams(tLp);
        quickMenuCard.addView(title);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        TextView hdmiTitle = new TextView(this);
        hdmiTitle.setText("EINGÄNGE DIREKT");
        hdmiTitle.setTextColor(Ui.COLOR_TEXT_SECONDARY);
        hdmiTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        hdmiTitle.setLetterSpacing(0.14f);
        LinearLayout.LayoutParams htLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        htLp.bottomMargin = Ui.dp(this, 8);
        hdmiTitle.setLayoutParams(htLp);
        list.addView(hdmiTitle);

        LinearLayout hdmiRow = new LinearLayout(this);
        hdmiRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams hrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hrLp.bottomMargin = Ui.dp(this, 12);
        hdmiRow.setLayoutParams(hrLp);

        quickMenuFirstFocus = null;
        for (int i = 1; i <= 4; i++) {
            final int idx = i;
            View pill = createMenuPill("HDMI " + i, new Runnable() {
                @Override public void run() {
                    closeQuickMenu();
                    InputHelper.launchHdmiByIndex(MainActivity.this, idx);
                }
            });
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 4) pLp.rightMargin = Ui.dp(this, 8);
            pill.setLayoutParams(pLp);
            hdmiRow.addView(pill);
            if (quickMenuFirstFocus == null) quickMenuFirstFocus = pill;
        }
        list.addView(hdmiRow);

        list.addView(createMenuAction("Live TV starten", "TV-Tuner öffnen", new Runnable() {
            @Override public void run() {
                closeQuickMenu();
                InputHelper.launchLiveTv(MainActivity.this);
            }
        }));
        list.addView(createMenuAction("Bildmodus & Bildeinstellungen", "Sony Picture Settings", new Runnable() {
            @Override public void run() {
                closeQuickMenu();
                InputHelper.openPictureSettings(MainActivity.this);
            }
        }));
        list.addView(createMenuAction("Ton-Einstellungen", "Sony Sound Settings", new Runnable() {
            @Override public void run() {
                closeQuickMenu();
                InputHelper.openSoundSettings(MainActivity.this);
            }
        }));
        list.addView(createMenuAction("Bluetooth-Geräte", "Kopfhörer & Controller koppeln", new Runnable() {
            @Override public void run() {
                closeQuickMenu();
                InputHelper.openBluetoothSettings(MainActivity.this);
            }
        }));
        list.addView(createMenuAction("WLAN & Netzwerk", "Netzwerk-Einstellungen öffnen", new Runnable() {
            @Override public void run() {
                closeQuickMenu();
                InputHelper.openWifiSettings(MainActivity.this);
            }
        }));
        list.addView(createMenuAction("Cache / RAM bereinigen", "Hintergrundprozesse freigeben", new Runnable() {
            @Override public void run() { cleanMemory(); }
        }));
        list.addView(createMenuAction("TV Standby", "Bildschirm in Ruhemodus versetzen", new Runnable() {
            @Override public void run() {
                closeQuickMenu();
                InputHelper.triggerSleep(MainActivity.this);
            }
        }));
        list.addView(createMenuAction("Schließen", "Zurück zum Dock", new Runnable() {
            @Override public void run() { closeQuickMenu(); }
        }));

        scroll.addView(list);
        quickMenuCard.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 360)));

        quickMenuScrim.addView(quickMenuCard);
        rootLayout.addView(quickMenuScrim);
    }

    private View createMenuPill(String text, final Runnable action) {
        final TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setGravity(Gravity.CENTER);
        tv.setFocusable(true);
        tv.setFocusableInTouchMode(true);
        tv.setPadding(Ui.dp(this, 4), Ui.dp(this, 11), Ui.dp(this, 4), Ui.dp(this, 11));
        tv.setBackground(Ui.makeTileDrawable(this, Color.parseColor("#1D1D22"), Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(this, 1)), 10));
        tv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        tv.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    tv.setBackground(Ui.makeTileDrawable(MainActivity.this, Color.parseColor("#2A2A32"), cfg.getAccentColor(), Math.max(2, Ui.dp(MainActivity.this, 2)), 10));
                } else {
                    tv.setBackground(Ui.makeTileDrawable(MainActivity.this, Color.parseColor("#1D1D22"), Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(MainActivity.this, 1)), 10));
                }
            }
        });
        return tv;
    }

    private View createMenuAction(String title, String sub, final Runnable action) {
        final LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setFocusable(true);
        item.setFocusableInTouchMode(true);
        item.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 7);
        item.setLayoutParams(lp);
        item.setBackground(Ui.makeTileDrawable(this, Color.parseColor("#1B1B20"), Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(this, 1)), 12));

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        item.addView(t);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextColor(Ui.COLOR_TEXT_SECONDARY);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        item.addView(s);

        item.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    item.setBackground(Ui.makeTileDrawable(MainActivity.this, Color.parseColor("#26262E"), cfg.getAccentColor(), Math.max(2, Ui.dp(MainActivity.this, 2)), 12));
                } else {
                    item.setBackground(Ui.makeTileDrawable(MainActivity.this, Color.parseColor("#1B1B20"), Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(MainActivity.this, 1)), 12));
                }
            }
        });
        return item;
    }

    private void openQuickMenu() {
        if (quickMenuOpen) return;
        quickMenuOpen = true;
        lastFocusedBeforeMenu = getCurrentFocus();
        quickMenuScrim.setAlpha(0f);
        quickMenuScrim.setVisibility(View.VISIBLE);
        quickMenuCard.setScaleX(0.94f);
        quickMenuCard.setScaleY(0.94f);
        quickMenuScrim.animate().alpha(1f).setDuration(180).start();
        quickMenuCard.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(200)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        if (quickMenuFirstFocus != null) {
            quickMenuFirstFocus.post(new Runnable() {
                @Override public void run() { quickMenuFirstFocus.requestFocus(); }
            });
        }
    }

    private void closeQuickMenu() {
        if (!quickMenuOpen) return;
        quickMenuOpen = false;
        quickMenuScrim.animate().alpha(0f).setDuration(160)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        quickMenuScrim.setVisibility(View.GONE);
                        if (lastFocusedBeforeMenu != null) {
                            lastFocusedBeforeMenu.requestFocus();
                        } else if (firstDockFocus != null) {
                            firstDockFocus.requestFocus();
                        }
                    }
                })
                .start();
    }

    private void cleanMemory() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return;
            ActivityManager.MemoryInfo before = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(before);

            List<ApplicationInfo> apps = getPackageManager().getInstalledApplications(0);
            String self = getPackageName();
            for (ApplicationInfo ai : apps) {
                if (!self.equals(ai.packageName)) {
                    am.killBackgroundProcesses(ai.packageName);
                }
            }
            ActivityManager.MemoryInfo after = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(after);
            long freedMb = Math.max(0L, (after.availMem - before.availMem) / (1024L * 1024L));
            Toast.makeText(this, "RAM bereinigt (" + freedMb + " MB freigegeben)", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
            Toast.makeText(this, "Bereinigung abgeschlossen", Toast.LENGTH_SHORT).show();
        }
    }

    private void playEntranceAnimation() {
        lockscreenHeader.setAlpha(0f);
        lockscreenHeader.setTranslationY(-Ui.dp(this, 10));
        lockscreenHeader.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(350)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        dockWrapper.setAlpha(0f);
        dockWrapper.setTranslationY(Ui.dp(this, 18));
        dockWrapper.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(360)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void refreshWeatherIfEnabled(boolean force) {
        if (!cfg.showWeather) {
            latestWeatherSuffix = "";
            updateDateText();
            return;
        }
        WeatherHelper.fetchAsync(this, cfg.weatherCity, force, new WeatherHelper.Callback() {
            @Override
            public void onWeather(WeatherHelper.WeatherData data) {
                if (data != null) {
                    latestWeatherSuffix = String.format(Locale.GERMANY, " · %.0f°C · %s", data.tempC, data.condition);
                    updateDateText();
                }
            }
        });
    }

    private void updateDateText() {
        try {
            if (!cfg.showDate) {
                dateView.setVisibility(View.GONE);
                return;
            }
            dateView.setVisibility(View.VISIBLE);
            SimpleDateFormat sdf = new SimpleDateFormat("EEEE, d. MMMM", Locale.GERMANY);
            String text = sdf.format(new Date());
            if (cfg.showWeather && !latestWeatherSuffix.isEmpty()) {
                text += latestWeatherSuffix;
            }
            dateView.setText(text);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        closeQuickMenu();
        if (intent != null && intent.getBooleanExtra("reset_focus", false)) {
            if (firstDockFocus != null) {
                firstDockFocus.post(new Runnable() {
                    @Override public void run() { firstDockFocus.requestFocus(); }
                });
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        cfg = Config.load(this);
        if (lastRevision != Config.revision || packagesDirty) {
            rebuildDock(false);
        }
        updateDateText();
        refreshWeatherIfEnabled(false);
        handler.removeCallbacks(clockDateRefresher);
        handler.post(clockDateRefresher);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(clockDateRefresher);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        try { if (netReceiver != null) unregisterReceiver(netReceiver); } catch (Throwable ignored) {}
        try { if (pkgReceiver != null) unregisterReceiver(pkgReceiver); } catch (Throwable ignored) {}
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (quickMenuOpen) {
                if (event.getKeyCode() == KeyEvent.KEYCODE_BACK || event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
                    closeQuickMenu();
                    return true;
                }
            } else {
                if (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP || event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
                    openQuickMenu();
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (quickMenuOpen) {
                closeQuickMenu();
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void registerReceivers() {
        try {
            netReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refreshWeatherIfEnabled(false);
                }
            };
            registerReceiver(netReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
        } catch (Throwable ignored) {}

        try {
            pkgReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    AppRepository.clearCache();
                    packagesDirty = true;
                    if (hasWindowFocus()) {
                        rebuildDock(false);
                    }
                }
            };
            IntentFilter pf = new IntentFilter();
            pf.addAction(Intent.ACTION_PACKAGE_ADDED);
            pf.addAction(Intent.ACTION_PACKAGE_REMOVED);
            pf.addAction(Intent.ACTION_PACKAGE_CHANGED);
            pf.addDataScheme("package");
            registerReceiver(pkgReceiver, pf);
        } catch (Throwable ignored) {}
    }

    private void rebuildDock(boolean focusFirst) {
        lastRevision = Config.revision;
        packagesDirty = false;

        BackgroundHelper.apply(this, cfg, bgImage, bgDim);
        updateDateText();
        focusedLabelView.setVisibility(cfg.showFocusedLabel ? View.VISIBLE : View.GONE);

        dockStrip.removeAllViews();
        firstDockFocus = null;

        List<AppRepository.AppEntry> allApps = AppRepository.loadAllLaunchable(this);
        Map<String, AppRepository.AppEntry> appMap = AppRepository.toMap(allApps);
        int gap = Ui.dp(this, cfg.getDockSpacingDp());

        // 1. Konfigurierte Dock-Apps
        for (String pkg : cfg.dockApps) {
            if (cfg.hiddenApps.contains(pkg)) continue;
            final AppRepository.AppEntry entry = appMap.get(pkg);
            if (entry == null) continue;

            final Ui.SquircleTile tile = createDockItem(entry.label, gap);
            AppRepository.loadSquircleVisualAsync(this, entry, new AppRepository.VisualCallback() {
                @Override
                public void onLoaded(AppRepository.Visual visual) {
                    Ui.applySquircleVisual(MainActivity.this, cfg, tile, visual);
                }
            });

            tile.card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Ui.playLaunchAnimation(tile.card, new Runnable() {
                        @Override public void run() { AppRepository.launchApp(MainActivity.this, entry.pkg); }
                    });
                }
            });

            tile.card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    showDockAppContextMenu(entry);
                    return true;
                }
            });

            dockStrip.addView(tile.card);
            if (firstDockFocus == null) firstDockFocus = tile.card;
        }

        // 2. Optional: HDMI 1-4 & Live TV direkt im Dock
        if (cfg.showHdmiInDock) {
            List<InputHelper.TvInputEntry> inputs = InputHelper.loadInputs(this);
            for (final InputHelper.TvInputEntry inp : inputs) {
                if (cfg.hiddenInputs.contains(inp.id)) continue;
                final Ui.SquircleTile tile = createDockItem(inp.label, gap);
                Ui.applySystemSquircle(this, cfg, tile, inp.isLiveTv ? R.drawable.ic_tv : R.drawable.ic_hdmi, cfg.getAccentColor());
                tile.card.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Ui.playLaunchAnimation(tile.card, new Runnable() {
                            @Override public void run() { InputHelper.launchInput(MainActivity.this, inp); }
                        });
                    }
                });
                dockStrip.addView(tile.card);
                if (firstDockFocus == null) firstDockFocus = tile.card;
            }
        }

        // 3. Dezenter Trennstrich vor System-Icons
        if (dockStrip.getChildCount() > 0) {
            View sep = new View(this);
            LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(
                    Math.max(1, Ui.dp(this, 1)), Ui.dp(this, Math.round(cfg.getIconSizeDp() * 0.56f)));
            sepLp.leftMargin = Ui.dp(this, 2);
            sepLp.rightMargin = gap + Ui.dp(this, 2);
            sep.setLayoutParams(sepLp);
            sep.setBackgroundColor(0x26FFFFFF);
            dockStrip.addView(sep);
        }

        // 4. Alle Apps (App-Drawer) & Einstellungen am rechten Ende
        final Ui.SquircleTile appsTile = createDockItem("Alle Apps", gap);
        Ui.applySystemSquircle(this, cfg, appsTile, R.drawable.ic_apps, Color.WHITE);
        appsTile.card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Ui.playLaunchAnimation(appsTile.card, new Runnable() {
                    @Override public void run() { startActivity(new Intent(MainActivity.this, AppDrawerActivity.class)); }
                });
            }
        });
        dockStrip.addView(appsTile.card);
        if (firstDockFocus == null) firstDockFocus = appsTile.card;

        final Ui.SquircleTile settingsTile = createDockItem("Einstellungen", 0);
        Ui.applySystemSquircle(this, cfg, settingsTile, R.drawable.ic_settings, Color.WHITE);
        settingsTile.card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Ui.playLaunchAnimation(settingsTile.card, new Runnable() {
                    @Override public void run() { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
                });
            }
        });
        dockStrip.addView(settingsTile.card);

        if (focusFirst && firstDockFocus != null) {
            firstDockFocus.post(new Runnable() {
                @Override public void run() { firstDockFocus.requestFocus(); }
            });
        }
    }

    private Ui.SquircleTile createDockItem(final String label, int rightMarginPx) {
        final Ui.SquircleTile tile = Ui.createSquircleTile(this, cfg, label, new Ui.FocusListener() {
            @Override
            public void onTileFocusChanged(final View v, boolean hasFocus) {
                if (hasFocus) {
                    Ui.applyDockMagnification(dockStrip, v, MainActivity.this);
                    if (cfg.showFocusedLabel) {
                        focusedLabelView.setText(label);
                        focusedLabelView.animate().alpha(1f).setDuration(150).start();
                    }
                    dockScroll.post(new Runnable() {
                        @Override
                        public void run() {
                            int center = v.getLeft() + v.getWidth() / 2;
                            int targetX = Math.max(0, center - dockScroll.getWidth() / 2);
                            dockScroll.smoothScrollTo(targetX, 0);
                        }
                    });
                } else {
                    dockStrip.post(new Runnable() {
                        @Override
                        public void run() {
                            if (dockStrip.findFocus() == null) {
                                Ui.applyDockMagnification(dockStrip, null, MainActivity.this);
                                focusedLabelView.animate().alpha(0f).setDuration(140).start();
                            }
                        }
                    });
                }
            }
        });

        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) tile.card.getLayoutParams();
        lp.rightMargin = rightMarginPx;
        tile.card.setLayoutParams(lp);
        return tile;
    }

    private void showDockAppContextMenu(final AppRepository.AppEntry entry) {
        final List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();

        final int idx = cfg.dockApps.indexOf(entry.pkg);
        if (idx > 0) {
            labels.add("Nach links verschieben");
            actions.add(new Runnable() {
                @Override public void run() {
                    String p = cfg.dockApps.remove(idx);
                    cfg.dockApps.add(idx - 1, p);
                    Config.save(MainActivity.this, cfg);
                    rebuildDock(true);
                }
            });
        }
        if (idx >= 0 && idx < cfg.dockApps.size() - 1) {
            labels.add("Nach rechts verschieben");
            actions.add(new Runnable() {
                @Override public void run() {
                    String p = cfg.dockApps.remove(idx);
                    cfg.dockApps.add(idx + 1, p);
                    Config.save(MainActivity.this, cfg);
                    rebuildDock(true);
                }
            });
        }
        labels.add("Aus Dock entfernen");
        actions.add(new Runnable() {
            @Override public void run() {
                cfg.dockApps.remove(entry.pkg);
                Config.save(MainActivity.this, cfg);
                rebuildDock(true);
            }
        });
        labels.add("App-Info");
        actions.add(new Runnable() {
            @Override public void run() {
                try {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + entry.pkg));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "App-Info nicht verfügbar", Toast.LENGTH_SHORT).show();
                }
            }
        });
        labels.add("Ausblenden");
        actions.add(new Runnable() {
            @Override public void run() {
                if (!cfg.hiddenApps.contains(entry.pkg)) {
                    cfg.hiddenApps.add(entry.pkg);
                    Config.save(MainActivity.this, cfg);
                    rebuildDock(true);
                }
            }
        });

        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle(entry.label)
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        actions.get(which).run();
                    }
                })
                .show();
    }
}

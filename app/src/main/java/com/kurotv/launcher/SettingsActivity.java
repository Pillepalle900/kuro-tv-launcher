package com.kurotv.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SettingsActivity extends Activity {

    private Config cfg;
    private LinearLayout listContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cfg = Config.load(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        int hPad = Ui.dp(this, 48);
        int vPad = Ui.dp(this, 27);
        root.setPadding(hPad, vPad, hPad, vPad);

        TextView title = new TextView(this);
        title.setText("Einstellungen");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.bottomMargin = Ui.dp(this, 18);
        title.setLayoutParams(tLp);
        root.addView(title);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);

        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        rebuildSettings();
    }

    private void saveAndRefresh() {
        Config.save(this, cfg);
        rebuildSettings();
    }

    private void rebuildSettings() {
        listContainer.removeAllViews();

        // 1. Dock & Darstellung
        addSectionHeader("Dock & Darstellung");
        addItem("Dock-Apps auswählen", cfg.dockApps.size() + " Apps im Dock", new Runnable() {
            @Override public void run() { pickDockApps(); }
        });
        addItem("Dock-Reihenfolge sortieren", "Positionen im Dock anpassen", new Runnable() {
            @Override public void run() { sortDockApps(); }
        });
        addItem("Icon-Größe", iconSizeLabel(cfg.iconSize), new Runnable() {
            @Override public void run() { pickIconSize(); }
        });
        addItem("Icon-Form / Eckenradius", squircleLabel(cfg.squircleStyle), new Runnable() {
            @Override public void run() { pickSquircleStyle(); }
        });
        addItem("Fokus-Akzentfarbe", cfg.accent, new Runnable() {
            @Override public void run() { pickAccent(); }
        });
        addToggleItem("App-Name über dem Dock anzeigen", cfg.showFocusedLabel, new Runnable() {
            @Override public void run() { cfg.showFocusedLabel = !cfg.showFocusedLabel; saveAndRefresh(); }
        });
        addItem("Hintergrund-Modus", bgLabel(cfg.background), new Runnable() {
            @Override public void run() { pickBackgroundMode(); }
        });
        addItem("Hintergrundbild wählen",
                TextUtils.isEmpty(cfg.backgroundImage) ? "Keins gewählt" : new File(cfg.backgroundImage).getName(),
                new Runnable() {
                    @Override public void run() { pickBackgroundImage(); }
                });

        // 2. Lockscreen & Wetter
        addSectionHeader("Lockscreen & Wetter");
        addToggleItem("Datum unter Uhrzeit anzeigen", cfg.showDate, new Runnable() {
            @Override public void run() { cfg.showDate = !cfg.showDate; saveAndRefresh(); }
        });
        addToggleItem("Dezentes Wetter in Datumszeile", cfg.showWeather, new Runnable() {
            @Override public void run() { cfg.showWeather = !cfg.showWeather; saveAndRefresh(); }
        });
        addItem("Wetter-Stadt (Open-Meteo)",
                TextUtils.isEmpty(cfg.weatherCity) ? "Automatisch (IP)" : cfg.weatherCity,
                new Runnable() {
                    @Override public void run() { editWeatherCity(); }
                });

        // 3. HDMI & Quick-Menü
        addSectionHeader("TV & HDMI-Shortcuts");
        addToggleItem("HDMI 1–4 & Live TV direkt im Dock", cfg.showHdmiInDock, new Runnable() {
            @Override public void run() { cfg.showHdmiInDock = !cfg.showHdmiInDock; saveAndRefresh(); }
        });
        addItem("Sichtbare TV-Eingänge", cfg.hiddenInputs.size() + " ausgeblendet", new Runnable() {
            @Override public void run() { pickVisibleInputs(); }
        });

        // 4. Startverhalten
        addSectionHeader("Startverhalten");
        addItem("Beim Einschalten starten", startupLabel(cfg.startup), new Runnable() {
            @Override public void run() { pickStartupMode(); }
        });
        addToggleItem("Beim Aufwachen Launcher erzwingen", cfg.launchOnWake, new Runnable() {
            @Override public void run() { cfg.launchOnWake = !cfg.launchOnWake; saveAndRefresh(); }
        });
        addToggleItem("HOME-Taste abfangen", cfg.interceptHome, new Runnable() {
            @Override public void run() { cfg.interceptHome = !cfg.interceptHome; saveAndRefresh(); }
        });

        // 5. Backup
        addSectionHeader("Backup");
        addItem("Konfiguration exportieren", "JSON-Backup speichern", new Runnable() {
            @Override public void run() {
                try {
                    String path = Config.exportBackup(SettingsActivity.this, cfg);
                    Toast.makeText(SettingsActivity.this, "Gespeichert: " + path, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(SettingsActivity.this, "Export fehlgeschlagen: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
        addItem("Konfiguration importieren", "JSON-Backup wiederherstellen", new Runnable() {
            @Override public void run() {
                try {
                    cfg = Config.importBackup(SettingsActivity.this);
                    rebuildSettings();
                    Toast.makeText(SettingsActivity.this, "Backup wiederhergestellt", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(SettingsActivity.this, "Import fehlgeschlagen: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
        addItem("Auf Standard zurücksetzen", "Alle Einstellungen zurücksetzen", new Runnable() {
            @Override public void run() {
                new AlertDialog.Builder(SettingsActivity.this, R.style.OledDialog)
                        .setTitle("Zurücksetzen")
                        .setMessage("Alle Einstellungen und Dock-Apps auf Standard zurücksetzen?")
                        .setPositiveButton("Zurücksetzen", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dialog, int which) {
                                cfg = Config.reset(SettingsActivity.this);
                                rebuildSettings();
                            }
                        })
                        .setNegativeButton("Abbrechen", null)
                        .show();
            }
        });

        // 6. Info
        addSectionHeader("Info");
        addItem("Version", "1.2.0 (" + getPackageName() + ")", null);
        addItem("Accessibility-Dienst", isAccessibilityActive() ? "Aktiv (HomeKeyService)" : "Inaktiv – per ADB aktivieren", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                } catch (Exception ignored) {}
            }
        });
        addItem("Standard-Home-Launcher", isDefaultHome() ? "Ja (Kuro TV Launcher)" : "Nein (System-Launcher aktiv)", null);
    }

    private void addSectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text.toUpperCase(Locale.GERMANY));
        tv.setTextColor(Ui.COLOR_TEXT_SECONDARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setLetterSpacing(0.15f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 18);
        lp.bottomMargin = Ui.dp(this, 8);
        tv.setLayoutParams(lp);
        listContainer.addView(tv);
    }

    private void addToggleItem(String title, boolean enabled, Runnable onClick) {
        addItem(title, enabled ? "Aktiv" : "Aus", onClick);
    }

    private void addItem(String title, String value, final Runnable onClick) {
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 13), Ui.dp(this, 16), Ui.dp(this, 13));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 6);
        row.setLayoutParams(lp);
        row.setBackground(Ui.makeTileDrawable(this, Color.parseColor("#0D0D0F"), Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(this, 1)), 12));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tvTitle);

        TextView tvVal = new TextView(this);
        tvVal.setText(value);
        tvVal.setTextColor(Ui.COLOR_TEXT_SECONDARY);
        tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        row.addView(tvVal);

        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                int accent = cfg.getAccentColor();
                if (hasFocus) {
                    row.setBackground(Ui.makeTileDrawable(SettingsActivity.this,
                            Color.parseColor("#1A1A20"), accent, Math.max(2, Ui.dp(SettingsActivity.this, 2)), 12));
                } else {
                    row.setBackground(Ui.makeTileDrawable(SettingsActivity.this,
                            Color.parseColor("#0D0D0F"), Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(SettingsActivity.this, 1)), 12));
                }
            }
        });

        if (onClick != null) {
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { onClick.run(); }
            });
        }

        listContainer.addView(row);
    }

    private String iconSizeLabel(String s) {
        switch (s) {
            case "S": return "Klein (64 dp)";
            case "L": return "Groß (88 dp)";
            default: return "Standard (76 dp)";
        }
    }

    private String squircleLabel(String s) {
        if ("circle".equals(s)) return "Rund (50%)";
        if ("rounded".equals(s)) return "Abgerundet (14 dp)";
        return "iOS Squircle (22%)";
    }

    private String bgLabel(String bg) {
        if ("blur".equals(bg)) return "Blur";
        if ("image".equals(bg)) return "Eigenes Bild";
        return "Kuro OLED-Schwarz (#000000)";
    }

    private String startupLabel(String s) {
        switch (s) {
            case "hdmi1": return "HDMI 1";
            case "hdmi2": return "HDMI 2";
            case "hdmi3": return "HDMI 3";
            case "hdmi4": return "HDMI 4";
            case "livetv": return "Live TV";
            default: return "Kuro TV Launcher";
        }
    }

    private void pickDockApps() {
        final List<AppRepository.AppEntry> all = AppRepository.loadAllLaunchable(this);
        String[] labels = new String[all.size()];
        final boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            labels[i] = all.get(i).label;
            checked[i] = cfg.dockApps.contains(all.get(i).pkg);
        }
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Dock-Apps auswählen")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override public void onClick(DialogInterface d, int w, boolean isChecked) {
                        checked[w] = isChecked;
                    }
                })
                .setPositiveButton("Übernehmen", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        List<String> kept = new ArrayList<>();
                        for (String p : cfg.dockApps) {
                            for (int i = 0; i < all.size(); i++) {
                                if (checked[i] && all.get(i).pkg.equals(p)) kept.add(p);
                            }
                        }
                        for (int i = 0; i < all.size(); i++) {
                            if (checked[i] && !kept.contains(all.get(i).pkg)) kept.add(all.get(i).pkg);
                        }
                        cfg.dockApps = kept;
                        saveAndRefresh();
                    }
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void sortDockApps() {
        if (cfg.dockApps.isEmpty()) {
            Toast.makeText(this, "Keine Apps im Dock", Toast.LENGTH_SHORT).show();
            return;
        }
        final Map<String, AppRepository.AppEntry> map = AppRepository.toMap(AppRepository.loadAllLaunchable(this));
        String[] names = new String[cfg.dockApps.size()];
        for (int i = 0; i < cfg.dockApps.size(); i++) {
            String p = cfg.dockApps.get(i);
            AppRepository.AppEntry e = map.get(p);
            names[i] = (i + 1) + ". " + (e != null ? e.label : p);
        }
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("App zum Verschieben wählen")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, final int idx) {
                        List<String> opts = new ArrayList<>();
                        final List<Runnable> acts = new ArrayList<>();
                        if (idx > 0) {
                            opts.add("Nach links (Position " + idx + ")");
                            acts.add(new Runnable() {
                                @Override public void run() {
                                    String p = cfg.dockApps.remove(idx);
                                    cfg.dockApps.add(idx - 1, p);
                                    saveAndRefresh();
                                    sortDockApps();
                                }
                            });
                        }
                        if (idx < cfg.dockApps.size() - 1) {
                            opts.add("Nach rechts (Position " + (idx + 2) + ")");
                            acts.add(new Runnable() {
                                @Override public void run() {
                                    String p = cfg.dockApps.remove(idx);
                                    cfg.dockApps.add(idx + 1, p);
                                    saveAndRefresh();
                                    sortDockApps();
                                }
                            });
                        }
                        opts.add("Aus Dock entfernen");
                        acts.add(new Runnable() {
                            @Override public void run() {
                                cfg.dockApps.remove(idx);
                                saveAndRefresh();
                            }
                        });
                        new AlertDialog.Builder(SettingsActivity.this, R.style.OledDialog)
                                .setItems(opts.toArray(new String[0]), new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d2, int w) { acts.get(w).run(); }
                                }).show();
                    }
                }).show();
    }

    private void pickIconSize() {
        final String[] keys = {"S", "M", "L"};
        String[] labels = {"Klein (64 dp)", "Standard (76 dp)", "Groß (88 dp)"};
        int checked = Math.max(0, Arrays.asList(keys).indexOf(cfg.iconSize));
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Icon-Größe")
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        cfg.iconSize = keys[w];
                        saveAndRefresh();
                        d.dismiss();
                    }
                }).show();
    }

    private void pickSquircleStyle() {
        final String[] keys = {"squircle", "rounded", "circle"};
        String[] labels = {"iOS Squircle (22%)", "Abgerundet (14 dp)", "Rund (50%)"};
        int checked = Math.max(0, Arrays.asList(keys).indexOf(cfg.squircleStyle));
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Icon-Form / Eckenradius")
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        cfg.squircleStyle = keys[w];
                        saveAndRefresh();
                        d.dismiss();
                    }
                }).show();
    }

    private void pickAccent() {
        final String[] opts = {"Weiß", "Silber", "Eisblau", "Amber", "Smaragd", "Rosé", "Violett"};
        int checked = Math.max(0, Arrays.asList(opts).indexOf(cfg.accent));
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Fokus-Akzentfarbe")
                .setSingleChoiceItems(opts, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        cfg.accent = opts[w];
                        saveAndRefresh();
                        d.dismiss();
                    }
                }).show();
    }

    private void editWeatherCity() {
        final EditText et = new EditText(this);
        et.setText(cfg.weatherCity);
        et.setHint("Leer lassen für Auto-Erkennung");
        et.setHintTextColor(Ui.COLOR_TEXT_SECONDARY);
        et.setTextColor(Color.WHITE);
        et.setSingleLine(true);
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Wetter-Stadt")
                .setView(et)
                .setPositiveButton("Speichern", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        cfg.weatherCity = et.getText().toString().trim();
                        saveAndRefresh();
                    }
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void pickBackgroundMode() {
        final String[] keys = {"black", "blur", "image"};
        String[] labels = {"Kuro OLED-Schwarz (#000000)", "Blur", "Eigenes Bild"};
        int checked = Math.max(0, Arrays.asList(keys).indexOf(cfg.background));
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Hintergrund-Modus")
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        cfg.background = keys[w];
                        saveAndRefresh();
                        d.dismiss();
                    }
                }).show();
    }

    private void pickBackgroundImage() {
        final List<File> files = new ArrayList<>();
        List<File> dirs = new ArrayList<>();
        dirs.add(new File("/sdcard/KuroTVLauncher"));
        dirs.add(new File("/sdcard/Pictures"));
        dirs.add(new File("/sdcard/Download"));
        File storage = new File("/storage");
        if (storage.isDirectory()) {
            File[] children = storage.listFiles();
            if (children != null) {
                for (File c : children) {
                    if (c.isDirectory() && !"self".equals(c.getName()) && !"emulated".equals(c.getName())) {
                        dirs.add(c);
                        dirs.add(new File(c, "Pictures"));
                    }
                }
            }
        }
        for (File dir : dirs) {
            if (!dir.isDirectory()) continue;
            File[] list = dir.listFiles();
            if (list == null) continue;
            for (File f : list) {
                if (!f.isFile()) continue;
                String n = f.getName().toLowerCase(Locale.US);
                if (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")) {
                    files.add(f);
                }
            }
        }
        if (files.isEmpty()) {
            Toast.makeText(this, "Keine Bilder in /sdcard/KuroTVLauncher, /sdcard/Pictures oder /sdcard/Download gefunden", Toast.LENGTH_LONG).show();
            return;
        }
        String[] names = new String[files.size() + 1];
        names[0] = "Kein Bild (entfernen)";
        for (int i = 0; i < files.size(); i++) {
            names[i + 1] = files.get(i).getName() + " (" + files.get(i).getParentFile().getName() + ")";
        }
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Hintergrundbild wählen")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (w == 0) {
                            cfg.backgroundImage = "";
                        } else {
                            cfg.backgroundImage = files.get(w - 1).getAbsolutePath();
                            if ("black".equals(cfg.background)) cfg.background = "image";
                        }
                        saveAndRefresh();
                    }
                }).show();
    }

    private void pickVisibleInputs() {
        final List<InputHelper.TvInputEntry> inputs = InputHelper.loadInputs(this);
        String[] labels = new String[inputs.size()];
        final boolean[] checked = new boolean[inputs.size()];
        for (int i = 0; i < inputs.size(); i++) {
            labels[i] = inputs.get(i).label;
            checked[i] = !cfg.hiddenInputs.contains(inputs.get(i).id);
        }
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Sichtbare TV-Eingänge")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override public void onClick(DialogInterface d, int w, boolean isChecked) {
                        checked[w] = isChecked;
                    }
                })
                .setPositiveButton("Übernehmen", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        cfg.hiddenInputs.clear();
                        for (int i = 0; i < inputs.size(); i++) {
                            if (!checked[i]) cfg.hiddenInputs.add(inputs.get(i).id);
                        }
                        saveAndRefresh();
                    }
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void pickStartupMode() {
        final String[] keys = {"launcher", "hdmi1", "hdmi2", "hdmi3", "hdmi4", "livetv"};
        String[] labels = {"Kuro TV Launcher", "HDMI 1", "HDMI 2", "HDMI 3", "HDMI 4", "Live TV"};
        int checked = Math.max(0, Arrays.asList(keys).indexOf(cfg.startup));
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle("Beim Einschalten starten")
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        cfg.startup = keys[w];
                        saveAndRefresh();
                        d.dismiss();
                    }
                }).show();
    }

    private boolean isAccessibilityActive() {
        try {
            int enabled = Settings.Secure.getInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0);
            if (enabled != 1) return false;
            String svcs = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return svcs != null && svcs.contains(getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean isDefaultHome() {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = getPackageManager().resolveActivity(i, 0);
            return ri != null && ri.activityInfo != null && getPackageName().equals(ri.activityInfo.packageName);
        } catch (Throwable t) {
            return false;
        }
    }
}

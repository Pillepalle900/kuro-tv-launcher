package com.kurotv.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AppDrawerActivity extends Activity {

    private Config cfg;
    private List<AppRepository.AppEntry> allApps = new ArrayList<>();
    private boolean showHidden = false;
    private String query = "";

    private EditText searchBox;
    private TextView toggleHiddenBtn;
    private LinearLayout gridContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cfg = Config.load(this);
        allApps = AppRepository.loadAllLaunchable(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        int hPad = Ui.dp(this, 48);
        int vPad = Ui.dp(this, 27);
        root.setPadding(hPad, vPad, hPad, vPad);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.bottomMargin = Ui.dp(this, 18);
        header.setLayoutParams(hLp);

        TextView title = new TextView(this);
        title.setText("Alle Apps");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.rightMargin = Ui.dp(this, 24);
        title.setLayoutParams(tLp);
        header.addView(title);

        searchBox = new EditText(this);
        searchBox.setHint("App suchen…");
        searchBox.setHintTextColor(Ui.COLOR_TEXT_SECONDARY);
        searchBox.setTextColor(Color.WHITE);
        searchBox.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        searchBox.setSingleLine(true);
        searchBox.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        searchBox.setBackground(Ui.makeTileDrawable(this, Ui.COLOR_TILE_BG, Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(this, 1)), 12));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sLp.rightMargin = Ui.dp(this, 14);
        searchBox.setLayoutParams(sLp);
        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s != null ? s.toString().trim().toLowerCase(Locale.GERMANY) : "";
                renderGrid();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        header.addView(searchBox);

        toggleHiddenBtn = new TextView(this);
        toggleHiddenBtn.setFocusable(true);
        toggleHiddenBtn.setFocusableInTouchMode(true);
        toggleHiddenBtn.setTextColor(Color.WHITE);
        toggleHiddenBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        toggleHiddenBtn.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        toggleHiddenBtn.setBackground(Ui.makeTileDrawable(this, Ui.COLOR_TILE_BG, Ui.COLOR_TILE_BORDER, Math.max(1, Ui.dp(this, 1)), 12));
        toggleHiddenBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHidden = !showHidden;
                updateToggleText();
                renderGrid();
            }
        });
        toggleHiddenBtn.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                int stroke = hasFocus ? cfg.getAccentColor() : Ui.COLOR_TILE_BORDER;
                int bg = hasFocus ? Color.parseColor("#222228") : Ui.COLOR_TILE_BG;
                int w = hasFocus ? Math.max(2, Ui.dp(AppDrawerActivity.this, 2)) : Math.max(1, Ui.dp(AppDrawerActivity.this, 1));
                toggleHiddenBtn.setBackground(Ui.makeTileDrawable(AppDrawerActivity.this, bg, stroke, w, 12));
            }
        });
        updateToggleText();
        header.addView(toggleHiddenBtn);

        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);

        gridContainer = new LinearLayout(this);
        gridContainer.setOrientation(LinearLayout.VERTICAL);
        gridContainer.setClipChildren(false);
        gridContainer.setClipToPadding(false);
        int pad = Ui.dp(this, 12);
        gridContainer.setPadding(pad, pad, pad, pad);

        scroll.addView(gridContainer);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        renderGrid();
    }

    private void updateToggleText() {
        toggleHiddenBtn.setText(showHidden ? "Versteckte: Ein" : "Versteckte: Aus");
    }

    private void renderGrid() {
        gridContainer.removeAllViews();

        List<AppRepository.AppEntry> filtered = new ArrayList<>();
        for (AppRepository.AppEntry e : allApps) {
            boolean isHidden = cfg.hiddenApps.contains(e.pkg);
            if (!showHidden && isHidden) continue;
            if (!query.isEmpty() && !e.label.toLowerCase(Locale.GERMANY).contains(query)
                    && !e.pkg.toLowerCase(Locale.GERMANY).contains(query)) {
                continue;
            }
            filtered.add(e);
        }

        if (filtered.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Keine passenden Apps gefunden.");
            empty.setTextColor(Ui.COLOR_TEXT_SECONDARY);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            gridContainer.addView(empty);
            return;
        }

        int cols = "S".equals(cfg.iconSize) ? 8 : ("L".equals(cfg.iconSize) ? 6 : 7);
        int gap = Ui.dp(this, 22);

        LinearLayout row = null;
        for (int i = 0; i < filtered.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setClipChildren(false);
                row.setClipToPadding(false);
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rLp.bottomMargin = Ui.dp(this, 24);
                row.setLayoutParams(rLp);
                gridContainer.addView(row);
            }

            final AppRepository.AppEntry entry = filtered.get(i);
            final boolean isHidden = cfg.hiddenApps.contains(entry.pkg);

            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setClipChildren(false);
            cell.setClipToPadding(false);
            LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(
                    Ui.dp(this, cfg.getIconSizeDp()), ViewGroup.LayoutParams.WRAP_CONTENT);
            if ((i % cols) < cols - 1) cellLp.rightMargin = gap;
            cell.setLayoutParams(cellLp);

            final TextView lbl = new TextView(this);
            lbl.setText(isHidden ? entry.label + " (aus)" : entry.label);
            lbl.setTextColor(Color.WHITE);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            lbl.setSingleLine(true);
            lbl.setEllipsize(TextUtils.TruncateAt.END);
            lbl.setGravity(Gravity.CENTER_HORIZONTAL);
            lbl.setAlpha(0.65f);
            LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lblLp.topMargin = Ui.dp(this, 8);
            lbl.setLayoutParams(lblLp);

            final Ui.SquircleTile tile = Ui.createSquircleTile(this, cfg, entry.label, new Ui.FocusListener() {
                @Override
                public void onTileFocusChanged(View t, boolean hasFocus) {
                    lbl.animate().alpha(hasFocus ? 1f : 0.65f).setDuration(140).start();
                }
            });
            if (isHidden) {
                tile.card.setAlpha(0.5f);
            }

            AppRepository.loadSquircleVisualAsync(this, entry, new AppRepository.VisualCallback() {
                @Override
                public void onLoaded(AppRepository.Visual visual) {
                    Ui.applySquircleVisual(AppDrawerActivity.this, cfg, tile, visual);
                }
            });

            tile.card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Ui.playLaunchAnimation(tile.card, new Runnable() {
                        @Override
                        public void run() {
                            AppRepository.launchApp(AppDrawerActivity.this, entry.pkg);
                        }
                    });
                }
            });

            tile.card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    showAppMenu(entry);
                    return true;
                }
            });

            tile.card.setOnKeyListener(new View.OnKeyListener() {
                @Override
                public boolean onKey(View v, int keyCode, KeyEvent event) {
                    if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_MENU) {
                        showAppMenu(entry);
                        return true;
                    }
                    return false;
                }
            });

            cell.addView(tile.card);
            cell.addView(lbl);
            row.addView(cell);
        }
    }

    private void showAppMenu(final AppRepository.AppEntry entry) {
        final boolean isHidden = cfg.hiddenApps.contains(entry.pkg);
        final boolean inDock = cfg.dockApps.contains(entry.pkg);

        String[] items = new String[]{
                inDock ? "Aus Dock entfernen" : "Zum Dock hinzufügen",
                "App-Info",
                isHidden ? "Einblenden" : "Ausblenden"
        };
        new AlertDialog.Builder(this, R.style.OledDialog)
                .setTitle(entry.label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            if (inDock) cfg.dockApps.remove(entry.pkg);
                            else cfg.dockApps.add(entry.pkg);
                            Config.save(AppDrawerActivity.this, cfg);
                            Toast.makeText(AppDrawerActivity.this,
                                    inDock ? "Aus Dock entfernt" : "Zum Dock hinzugefügt",
                                    Toast.LENGTH_SHORT).show();
                        } else if (which == 1) {
                            try {
                                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:" + entry.pkg));
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(i);
                            } catch (Exception e) {
                                Toast.makeText(AppDrawerActivity.this, "App-Info nicht verfügbar", Toast.LENGTH_SHORT).show();
                            }
                        } else if (which == 2) {
                            if (isHidden) cfg.hiddenApps.remove(entry.pkg);
                            else cfg.hiddenApps.add(entry.pkg);
                            Config.save(AppDrawerActivity.this, cfg);
                            renderGrid();
                        }
                    }
                })
                .show();
    }
}

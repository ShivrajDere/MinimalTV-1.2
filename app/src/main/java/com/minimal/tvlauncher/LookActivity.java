package com.minimal.tvlauncher;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Theme + animated wallpaper picker. The wallpaper behind this screen is a live preview. */
public class LookActivity extends BaseActivity {
    private final List<TextView> themeChips = new ArrayList<>();
    private final List<TextView> modeChips = new ArrayList<>();
    private final List<TextView> shapeChips = new ArrayList<>();
    private TextView homeChip, hiddenChip;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.BOTTOM);
        col.setPadding(dp(64), dp(40), dp(64), dp(64));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        TextView title = label("Look", 34, 0xFFFFFFFF);
        col.addView(title);

        col.addView(label("Theme colors", 16, 0xAAFFFFFF), top(26));
        col.addView(chipRow(BackgroundView.THEME_NAMES, themeChips, 0), top(10));

        col.addView(label("Animated wallpaper", 16, 0xAAFFFFFF), top(26));
        col.addView(chipRow(BackgroundView.MODE_NAMES, modeChips, 1), top(10));

        col.addView(label("Photos mode plays your uploaded pictures as a slow slideshow.", 14, 0x88FFFFFF), top(12));

        col.addView(label("App icon shape", 16, 0xAAFFFFFF), top(22));
        col.addView(chipRow(Ui.SHAPE_NAMES, shapeChips, 2), top(10));

        col.addView(label("Hidden apps", 16, 0xAAFFFFFF), top(22));
        hiddenChip = label("", 20, 0xFFFFFFFF);
        hiddenChip.setPadding(dp(26), dp(14), dp(26), dp(14));
        Ui.focusFx(hiddenChip, 28);
        hiddenChip.setOnClickListener(v -> showHiddenApps());
        col.addView(hiddenChip, top(10));

        col.addView(label("Home button", 16, 0xAAFFFFFF), top(22));
        homeChip = label("", 20, 0xFFFFFFFF);
        homeChip.setPadding(dp(26), dp(14), dp(26), dp(14));
        Ui.focusFx(homeChip, 28);
        homeChip.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (Exception e) {
                Toast.makeText(this, "Open Settings > Device Preferences > Accessibility > Minimal TV Home button",
                        Toast.LENGTH_LONG).show();
            }
        });
        col.addView(homeChip, top(10));
        col.addView(label("Turn on \"Minimal TV Home button\" so the remote's Home key opens this launcher.", 14, 0x88FFFFFF), top(12));

        attachOverlay();
        updateChips();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateHomeChip();
        updateHiddenChip();
    }

    private void updateHiddenChip() {
        int n = Photos.hiddenApps(this).size();
        hiddenChip.setText(n == 0 ? "None hidden  (hold OK on an app > Hide from home)"
                : n + (n == 1 ? " app hidden  -  tap to restore" : " apps hidden  -  tap to restore"));
    }

    /** Pick hidden apps to bring back to the home row. Nothing here installs or uninstalls anything. */
    private void showHiddenApps() {
        final PackageManager pm = getPackageManager();
        final Set<String> hidden = Photos.hiddenApps(this);
        final List<String> pkgs = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        for (String p : new ArrayList<>(hidden)) {
            try {
                names.add(String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(p, 0))));
                pkgs.add(p);
            } catch (Exception e) {
                hidden.remove(p); // app no longer installed
            }
        }
        Photos.setHiddenApps(this, hidden);
        updateHiddenChip();
        if (pkgs.isEmpty()) {
            Toast.makeText(this, "No hidden apps", Toast.LENGTH_SHORT).show();
            return;
        }
        final boolean[] checked = new boolean[pkgs.size()];
        new AlertDialog.Builder(this)
                .setTitle("Select apps to show again")
                .setMultiChoiceItems(names.toArray(new String[0]), checked, (d, i, on) -> checked[i] = on)
                .setPositiveButton("Show selected", (d, w) -> {
                    Set<String> now = Photos.hiddenApps(this);
                    for (int i = 0; i < checked.length; i++) if (checked[i]) now.remove(pkgs.get(i));
                    Photos.setHiddenApps(this, now);
                    updateHiddenChip();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateHomeChip() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean on = s != null && s.contains(getPackageName()) && s.contains("HomeKeyService");
        homeChip.setText(on ? "●  Home button opens Minimal TV (On)" : "Turn on Home button");
        homeChip.setTextColor(on ? 0xFF9DB4FF : 0xFFFFFFFF);
        homeChip.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
    }

    private LinearLayout chipRow(String[] names, List<TextView> store, final int kind) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setClipChildren(false);
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView c = label(names[i], 20, 0xFFFFFFFF);
            c.setPadding(dp(26), dp(14), dp(26), dp(14));
            Ui.focusFx(c, 28);
            c.setOnClickListener(v -> {
                if (kind == 0) {
                    Photos.setTheme(this, idx);
                } else if (kind == 2) {
                    Photos.setIconShape(this, idx);
                } else {
                    if (idx == BackgroundView.MODE_PHOTOS && Photos.list(this).length == 0)
                        Toast.makeText(this, "No photos yet - use Upload first", Toast.LENGTH_SHORT).show();
                    Photos.setMode(this, idx);
                }
                bg.reload();
                updateChips();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(12);
            r.addView(c, lp);
            store.add(c);
        }
        return r;
    }

    private void updateChips() {
        mark(themeChips, BackgroundView.THEME_NAMES, Photos.theme(this));
        mark(modeChips, BackgroundView.MODE_NAMES, Photos.mode(this));
        mark(shapeChips, Ui.SHAPE_NAMES, Photos.iconShape(this));
    }

    private void mark(List<TextView> chips, String[] names, int selected) {
        for (int i = 0; i < chips.size(); i++) {
            boolean on = i == selected;
            chips.get(i).setText(on ? "●  " + names[i] : names[i]);
            chips.get(i).setTextColor(on ? 0xFF9DB4FF : 0xFFFFFFFF);
            chips.get(i).setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private TextView label(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private LinearLayout.LayoutParams top(int dpTop) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(dpTop);
        return lp;
    }
}

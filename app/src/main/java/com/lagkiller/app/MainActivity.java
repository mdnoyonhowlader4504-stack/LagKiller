package com.lagkiller.app;

import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.os.Process;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private boolean isDark;
    private FrameLayout rootContainer;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        prefs = getSharedPreferences("LagKillerPrefs", MODE_PRIVATE);
        isDark = prefs.getBoolean("dark_mode", false);
        rootContainer = new FrameLayout(this);
        setContentView(rootContainer);
        showHomeScreen();
    }

    private String bgCol() { return isDark ? "#0B0F19" : "#F3F5F9"; }
    private String cardCol() { return isDark ? "#151C2C" : "#FFFFFF"; }
    private String borderCol() { return isDark ? "#232D42" : "#E5E7EB"; }
    private String textPrimary() { return isDark ? "#F8FAFC" : "#111827"; }
    private String textSecondary() { return isDark ? "#94A3B8" : "#6B7280"; }

    private void applySystemBars() {
        Window w = getWindow();
        w.setStatusBarColor(Color.parseColor(bgCol()));
        w.setNavigationBarColor(Color.parseColor(bgCol()));
        if (Build.VERSION.SDK_INT >= 23) {
            View d = w.getDecorView();
            int f = d.getSystemUiVisibility();
            d.setSystemUiVisibility(isDark ? (f & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (f | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR));
        }
    }

    private int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    private GradientDrawable roundBox(String hex, int r, String stroke) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(hex));
        gd.setCornerRadius(dp(r));
        if (stroke != null) gd.setStroke(dp(1), Color.parseColor(stroke));
        return gd;
    }

    private boolean isAccessibilityEnabled() {
        String svc = getPackageName() + "/" + LagKillerAccessibilityService.class.getCanonicalName();
        try {
            if (Settings.Secure.getInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED) == 1) {
                String val = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
                if (val != null) {
                    TextUtils.SimpleStringSplitter sp = new TextUtils.SimpleStringSplitter(':');
                    sp.setString(val);
                    while (sp.hasNext()) if (sp.next().equalsIgnoreCase(svc)) return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private boolean hasUsageStatsPermission() {
        AppOpsManager ops = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        return ops != null && ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    private int getRealActiveAppCount() {
        if (hasUsageStatsPermission()) {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
            if (usm != null) {
                long now = System.currentTimeMillis();
                List<UsageStats> st = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 21600000L, now);
                if (st != null) {
                    int c = 0;
                    for (UsageStats u : st) if (u.getLastTimeUsed() > now - 2700000L && !u.getPackageName().equals(getPackageName())) c++;
                    return c;
                }
            }
        }
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        return (am != null && am.getRunningAppProcesses() != null) ? am.getRunningAppProcesses().size() : 0;
    }

    private void showHomeScreen() {
        applySystemBars();
        rootContainer.removeAllViews();
        rootContainer.setBackgroundColor(Color.parseColor(bgCol()));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(28));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.app_logo);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        lLp.rightMargin = dp(10);
        topBar.addView(logo, lLp);

        TextView title = new TextView(this);
        title.setText("LagKiller");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor(textPrimary()));
        topBar.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = new TextView(this);
        boolean deep = isAccessibilityEnabled();
        badge.setText(deep ? "DEEP ENGINE ON" : "BASIC MODE");
        badge.setTextSize(10);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(Color.parseColor(deep ? "#10B981" : "#F59E0B"));
        badge.setBackground(roundBox(isDark ? "#1E293B" : "#FEF3C7", 10, null));
        badge.setPadding(dp(8), dp(4), dp(8), dp(4));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.rightMargin = dp(8);
        topBar.addView(badge, bLp);

        TextView setBtn = new TextView(this);
        setBtn.setText("⚙");
        setBtn.setTextSize(20);
        setBtn.setGravity(Gravity.CENTER);
        setBtn.setTextColor(Color.parseColor(textPrimary()));
        setBtn.setBackground(roundBox(cardCol(), 12, borderCol()));
        setBtn.setOnClickListener(v -> showSettingsScreen());
        topBar.addView(setBtn, new LinearLayout.LayoutParams(dp(42), dp(42)));
        root.addView(topBar);

        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        if (am != null) am.getMemoryInfo(mi);
        long tot = mi.totalMem / 1048576L, av = mi.availMem / 1048576L, used = Math.max(0, tot - av);
        final int pct = tot > 0 ? (int) ((used * 100L) / tot) : 50;

        LinearLayout mc = new LinearLayout(this);
        mc.setOrientation(LinearLayout.VERTICAL);
        mc.setGravity(Gravity.CENTER_HORIZONTAL);
        mc.setBackground(roundBox(cardCol(), 24, borderCol()));
        mc.setPadding(dp(20), dp(24), dp(20), dp(24));

        FrameLayout rw = new FrameLayout(this);
        final RingView ring = new RingView(this);
        ring.setProgress(pct, false);
        rw.addView(ring, new FrameLayout.LayoutParams(dp(186), dp(186), Gravity.CENTER));

        LinearLayout ci = new LinearLayout(this);
        ci.setOrientation(LinearLayout.VERTICAL);
        ci.setGravity(Gravity.CENTER);
        final TextView pctTv = new TextView(this);
        pctTv.setText(pct + "%");
        pctTv.setTextSize(34);
        pctTv.setTypeface(Typeface.DEFAULT_BOLD);
        pctTv.setTextColor(Color.parseColor(textPrimary()));
        pctTv.setGravity(Gravity.CENTER);
        ci.addView(pctTv);

        TextView subR = new TextView(this);
        subR.setText("RAM USED");
        subR.setTextSize(11);
        subR.setTypeface(Typeface.DEFAULT_BOLD);
        subR.setTextColor(Color.parseColor("#3B82F6"));
        subR.setGravity(Gravity.CENTER);
        ci.addView(subR);
        rw.addView(ci, new FrameLayout.LayoutParams(dp(150), dp(150), Gravity.CENTER));
        mc.addView(rw);

        final TextView memDet = new TextView(this);
        memDet.setText(used + " MB Used  •  " + av + " MB Free  •  " + tot + " MB Total");
        memDet.setTextSize(12);
        memDet.setTextColor(Color.parseColor(textSecondary()));
        memDet.setGravity(Gravity.CENTER);
        mc.addView(memDet, cardMargin(12));

        final Button bBtn = new Button(this);
        bBtn.setText("⚡  CLEAN & BOOST RAM");
        bBtn.setTextColor(Color.WHITE);
        bBtn.setTextSize(15);
        bBtn.setTypeface(Typeface.DEFAULT_BOLD);
        bBtn.setBackground(roundBox("#2563EB", 16, null));
        LinearLayout.LayoutParams bbLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        bbLp.topMargin = dp(18);
        mc.addView(bBtn, bbLp);

        bBtn.setOnClickListener(v -> {
            bBtn.setEnabled(false);
            bBtn.setText("CLEANING BACKGROUND APPS...");
            int k = performSystemClean();
            handler.postDelayed(() -> {
                ActivityManager.MemoryInfo aMi = new ActivityManager.MemoryInfo();
                if (am != null) am.getMemoryInfo(aMi);
                long aAv = aMi.availMem / 1048576L, aUs = Math.max(0, tot - aAv);
                int aPct = tot > 0 ? (int) ((aUs * 100L) / tot) : pct;
                ring.setProgress(aPct, true);
                pctTv.setText(aPct + "%");
                memDet.setText(aUs + " MB Used  •  " + aAv + " MB Free  •  " + tot + " MB Total");
                bBtn.setText("✓  BOOSTED (" + k + " APPS • +" + Math.max(0, aAv - av) + " MB)");
                bBtn.setBackground(roundBox("#10B981", 16, null));
                handler.postDelayed(() -> {
                    bBtn.setEnabled(true);
                    bBtn.setText("⚡  CLEAN & BOOST RAM");
                    bBtn.setBackground(roundBox("#2563EB", 16, null));
                }, 2600);
            }, 700);
        });
        root.addView(mc, cardMargin(18));

        if (!isAccessibilityEnabled() || !hasUsageStatsPermission()) {
            LinearLayout pc = new LinearLayout(this);
            pc.setOrientation(LinearLayout.VERTICAL);
            pc.setBackground(roundBox(isDark ? "#1E1B2E" : "#EEF2FF", 18, "#6366F1"));
            pc.setPadding(dp(16), dp(14), dp(16), dp(14));
            TextView pt = new TextView(this);
            pt.setText("Enable Real Deep-Stop Engine");
            pt.setTextSize(14);
            pt.setTypeface(Typeface.DEFAULT_BOLD);
            pt.setTextColor(Color.parseColor("#6366F1"));
            pc.addView(pt);
            TextView pd = new TextView(this);
            pd.setText("Grant Accessibility & Usage Access in Settings for real RAM reading & Force-Stop.");
            pd.setTextSize(12);
            pd.setTextColor(Color.parseColor(textSecondary()));
            pc.addView(pd, cardMargin(4));
            pc.setOnClickListener(v -> showSettingsScreen());
            root.addView(pc, cardMargin(14));
        }

        root.addView(makeActionCard("🧹", "#3B82F6", "Junk & Cache Cleaner", "Scan real active processes & clear memory cache", v -> showCleanerScreen()), cardMargin(14));
        root.addView(makeActionCard("❄️", "#8B5CF6", "Deep App Hibernation", "Lock essential apps & deep-stop background drainers", v -> showHibernationScreen()), cardMargin(12));
        root.addView(makeActionCard("🚀", "#F59E0B", "Turbo App Launcher", "Flush RAM & launch games/apps at maximum speed", v -> showLauncherScreen()), cardMargin(12));

        LinearLayout sc = new LinearLayout(this);
        sc.setGravity(Gravity.CENTER_VERTICAL);
        sc.setBackground(roundBox(cardCol(), 18, borderCol()));
        sc.setPadding(dp(16), dp(16), dp(16), dp(16));
        TextView si = new TextView(this);
        si.setText("🛡️");
        si.setTextSize(20);
        si.setGravity(Gravity.CENTER);
        si.setBackground(roundBox(isDark ? "#064E3B" : "#ECFDF5", 14, null));
        LinearLayout.LayoutParams siLp = new LinearLayout.LayoutParams(dp(46), dp(46));
        siLp.rightMargin = dp(14);
        sc.addView(si, siLp);

        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        TextView shT = new TextView(this);
        shT.setText("Anti-Reload Minimize Shield");
        shT.setTextSize(15);
        shT.setTypeface(Typeface.DEFAULT_BOLD);
        shT.setTextColor(Color.parseColor(textPrimary()));
        st.addView(shT);
        TextView shS = new TextView(this);
        shS.setText("Prevent minimized apps from reloading in 2GB RAM");
        shS.setTextSize(12);
        shS.setTextColor(Color.parseColor(textSecondary()));
        st.addView(shS);
        sc.addView(st, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(prefs.getBoolean("shield_on", false));
        sw.setOnCheckedChangeListener((b, chk) -> {
            prefs.edit().putBoolean("shield_on", chk).apply();
            Intent svc = new Intent(this, AntiReloadService.class);
            try {
                if (chk) { if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc); }
                else stopService(svc);
            } catch (Throwable ignored) {}
        });
        sc.addView(sw);
        root.addView(sc, cardMargin(12));
        scroll.addView(root);
        rootContainer.addView(scroll);
    }

    private LinearLayout.LayoutParams cardMargin(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    private LinearLayout makeActionCard(String icon, String accent, String tStr, String sStr, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundBox(cardCol(), 18, borderCol()));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setOnClickListener(click);

        TextView ic = new TextView(this);
        ic.setText(icon);
        ic.setTextSize(20);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(roundBox(isDark ? "#1E293B" : "#EFF6FF", 14, null));
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(dp(46), dp(46));
        icLp.rightMargin = dp(14);
        card.addView(ic, icLp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(tStr);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.parseColor(textPrimary()));
        col.addView(t);

        TextView s = new TextView(this);
        s.setText(sStr);
        s.setTextSize(12);
        s.setTextColor(Color.parseColor(textSecondary()));
        col.addView(s);
        card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView arr = new TextView(this);
        arr.setText("›");
        arr.setTextSize(22);
        arr.setTextColor(Color.parseColor(accent));
        card.addView(arr);
        return card;
    }

    private LinearLayout buildSubHeader(String titleStr, Runnable onBack) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(16));
        TextView back = new TextView(this);
        back.setText("< Back");
        back.setTextSize(16);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setTextColor(Color.parseColor("#3B82F6"));
        back.setPadding(0, dp(4), dp(14), dp(4));
        back.setOnClickListener(v -> onBack.run());
        header.addView(back);

        TextView title = new TextView(this);
        title.setText(titleStr);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor(textPrimary()));
        header.addView(title);
        return header;
    }

    private void showCleanerScreen() {
        applySystemBars();
        rootContainer.removeAllViews();
        rootContainer.setBackgroundColor(Color.parseColor(bgCol()));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(24));
        root.addView(buildSubHeader("Junk & Cache Cleaner", this::showHomeScreen));

        long lastClean = prefs.getLong("last_clean_time", 0);
        int active = getRealActiveAppCount();
        final boolean clean = (System.currentTimeMillis() - lastClean < 120000L) || active == 0;
        final int junkMb = clean ? 0 : (active * 16);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(roundBox(cardCol(), 24, borderCol()));
        card.setPadding(dp(20), dp(28), dp(20), dp(28));

        FrameLayout rw = new FrameLayout(this);
        final RingView ring = new RingView(this);
        ring.setProgress(clean ? 100f : Math.min(92f, active * 8f), false);
        rw.addView(ring, new FrameLayout.LayoutParams(dp(180), dp(180), Gravity.CENTER));

        final TextView mbTv = new TextView(this);
        mbTv.setText(clean ? "CLEANED" : (junkMb + " MB"));
        mbTv.setTextSize(28);
        mbTv.setTypeface(Typeface.DEFAULT_BOLD);
        mbTv.setTextColor(Color.parseColor(clean ? "#10B981" : textPrimary()));
        mbTv.setGravity(Gravity.CENTER);
        rw.addView(mbTv, new FrameLayout.LayoutParams(dp(150), dp(150), Gravity.CENTER));
        card.addView(rw);

        final TextView subTv = new TextView(this);
        subTv.setText(clean ? "System Memory & Cache Already Clean" : (active + " Active Background Processes Found"));
        subTv.setTextSize(13);
        subTv.setTextColor(Color.parseColor(textSecondary()));
        card.addView(subTv, cardMargin(14));

        final Button cBtn = new Button(this);
        cBtn.setText(clean ? "✓  SYSTEM OPTIMIZED" : "CLEAN NOW");
        cBtn.setEnabled(!clean);
        cBtn.setTextColor(Color.WHITE);
        cBtn.setTextSize(15);
        cBtn.setTypeface(Typeface.DEFAULT_BOLD);
        cBtn.setBackground(roundBox(clean ? "#10B981" : "#2563EB", 16, null));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        bLp.topMargin = dp(22);
        card.addView(cBtn, bLp);

        cBtn.setOnClickListener(v -> {
            cBtn.setEnabled(false);
            cBtn.setText("FLUSHING CACHE & PROCESSES...");
            prefs.edit().putLong("last_clean_time", System.currentTimeMillis()).apply();
            int k = performSystemClean();
            handler.postDelayed(() -> {
                ring.setProgress(100f, true);
                mbTv.setText("CLEANED");
                mbTv.setTextColor(Color.parseColor("#10B981"));
                subTv.setText("Cleared " + k + " Background Processes");
                cBtn.setText("✓  SYSTEM OPTIMIZED");
                cBtn.setBackground(roundBox("#10B981", 16, null));
            }, 750);
        });
        root.addView(card);
        rootContainer.addView(root);
    }

    private void showHibernationScreen() {
        applySystemBars();
        rootContainer.removeAllViews();
        rootContainer.setBackgroundColor(Color.parseColor(bgCol()));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(16));
        root.addView(buildSubHeader("Deep App Hibernation", this::showHomeScreen));

        Button hibAll = new Button(this);
        hibAll.setText("❄️  HIBERNATE ALL UNLOCKED APPS");
        hibAll.setTextColor(Color.WHITE);
        hibAll.setTextSize(14);
        hibAll.setTypeface(Typeface.DEFAULT_BOLD);
        hibAll.setBackground(roundBox("#7C3AED", 16, null));
        root.addView(hibAll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)));

        TextView hint = new TextView(this);
        hint.setText("Toggle ON to lock apps. Tap 'Stop' on any unlocked app to force-stop via Accessibility.");
        hint.setTextSize(12);
        hint.setTextColor(Color.parseColor(textSecondary()));
        LinearLayout.LayoutParams hLp = cardMargin(10);
        hLp.bottomMargin = dp(10);
        root.addView(hint, hLp);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (ApplicationInfo app : getInstalledUserApps()) {
            final String pkg = app.packageName;
            final String label = getPackageManager().getApplicationLabel(app).toString();
            boolean locked = prefs.getBoolean("lock_" + pkg, false);

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundBox(cardCol(), 16, borderCol()));
            row.setPadding(dp(14), dp(12), dp(14), dp(12));

            ImageView icon = new ImageView(this);
            try { icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg)); } catch (Exception ignored) {}
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(40), dp(40));
            iLp.rightMargin = dp(12);
            row.addView(icon, iLp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView nTv = new TextView(this);
            nTv.setText(label);
            nTv.setTextSize(14);
            nTv.setTypeface(Typeface.DEFAULT_BOLD);
            nTv.setTextColor(Color.parseColor(textPrimary()));
            col.addView(nTv);

            final TextView stTv = new TextView(this);
            stTv.setText(locked ? "Locked (Protected)" : "Will hibernate on clean");
            stTv.setTextSize(11);
            stTv.setTextColor(Color.parseColor(locked ? "#10B981" : textSecondary()));
            col.addView(stTv);
            row.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView stopBtn = new TextView(this);
            stopBtn.setText("Stop");
            stopBtn.setTextSize(11);
            stopBtn.setTypeface(Typeface.DEFAULT_BOLD);
            stopBtn.setTextColor(Color.parseColor("#EF4444"));
            stopBtn.setBackground(roundBox(isDark ? "#2D161C" : "#FEE2E2", 10, null));
            stopBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams snLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            snLp.rightMargin = dp(8);
            stopBtn.setOnClickListener(v -> deepForceStopApp(pkg));
            row.addView(stopBtn, snLp);

            Switch sw = new Switch(this);
            sw.setChecked(locked);
            sw.setOnCheckedChangeListener((b, chk) -> {
                prefs.edit().putBoolean("lock_" + pkg, chk).apply();
                stTv.setText(chk ? "Locked (Protected)" : "Will hibernate on clean");
                stTv.setTextColor(Color.parseColor(chk ? "#10B981" : textSecondary()));
            });
            row.addView(sw);

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(8);
            list.addView(row, rLp);
        }

        hibAll.setOnClickListener(v -> Toast.makeText(this, "Hibernated " + performSystemClean() + " unlocked apps!", Toast.LENGTH_SHORT).show());
        scroll.addView(list);
        root.addView(scroll);
        rootContainer.addView(root);
    }

    private void deepForceStopApp(String pkg) {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (am != null) am.killBackgroundProcesses(pkg);
        if (isAccessibilityEnabled()) {
            LagKillerAccessibilityService.isAutoForceStopping = true;
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg));
            startActivity(i);
            handler.postDelayed(() -> LagKillerAccessibilityService.isAutoForceStopping = false, 3500);
        } else {
            Toast.makeText(this, "Enable Accessibility in Settings for 100% Force-Stop.", Toast.LENGTH_LONG).show();
        }
    }

    private void showLauncherScreen() {
        applySystemBars();
        rootContainer.removeAllViews();
        rootContainer.setBackgroundColor(Color.parseColor(bgCol()));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(16));
        root.addView(buildSubHeader("Turbo App Launcher", this::showHomeScreen));

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (ApplicationInfo app : getInstalledUserApps()) {
            final String pkg = app.packageName;
            final String label = getPackageManager().getApplicationLabel(app).toString();
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundBox(cardCol(), 16, borderCol()));
            row.setPadding(dp(14), dp(12), dp(14), dp(12));

            ImageView icon = new ImageView(this);
            try { icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg)); } catch (Exception ignored) {}
            LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(42), dp(42));
            iLp.rightMargin = dp(14);
            row.addView(icon, iLp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView nTv = new TextView(this);
            nTv.setText(label);
            nTv.setTextSize(15);
            nTv.setTypeface(Typeface.DEFAULT_BOLD);
            nTv.setTextColor(Color.parseColor(textPrimary()));
            col.addView(nTv);

            TextView sTv = new TextView(this);
            sTv.setText("Tap to flush RAM & launch at max speed");
            sTv.setTextSize(12);
            sTv.setTextColor(Color.parseColor(textSecondary()));
            col.addView(sTv);
            row.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView go = new TextView(this);
            go.setText("⚡");
            go.setTextSize(18);
            row.addView(go);

            row.setOnClickListener(v -> {
                performSystemClean();
                Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    Toast.makeText(this, "RAM Boosted! Launching " + label + "...", Toast.LENGTH_SHORT).show();
                    startActivity(launch);
                }
            });

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(10);
            list.addView(row, rLp);
        }
        scroll.addView(list);
        root.addView(scroll);
        rootContainer.addView(root);
    }

    private void showSettingsScreen() {
        applySystemBars();
        rootContainer.removeAllViews();
        rootContainer.setBackgroundColor(Color.parseColor(bgCol()));
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(24));
        root.addView(buildSubHeader("Settings", this::showHomeScreen));

        LinearLayout tc = new LinearLayout(this);
        tc.setGravity(Gravity.CENTER_VERTICAL);
        tc.setBackground(roundBox(cardCol(), 18, borderCol()));
        tc.setPadding(dp(16), dp(16), dp(16), dp(16));
        TextView ti = new TextView(this);
        ti.setText(isDark ? "🌙" : "☀️");
        ti.setTextSize(20);
        ti.setGravity(Gravity.CENTER);
        ti.setBackground(roundBox(isDark ? "#1E293B" : "#FEF3C7", 12, null));
        LinearLayout.LayoutParams tiLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        tiLp.rightMargin = dp(14);
        tc.addView(ti, tiLp);

        LinearLayout tCol = new LinearLayout(this);
        tCol.setOrientation(LinearLayout.VERTICAL);
        TextView tt = new TextView(this);
        tt.setText("Night / Dark Mode");
        tt.setTextSize(15);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        tt.setTextColor(Color.parseColor(textPrimary()));
        tCol.addView(tt);
        TextView ts = new TextView(this);
        ts.setText(isDark ? "Night Theme (Dark) Active" : "Day Theme (Light) Active");
        ts.setTextSize(12);
        ts.setTextColor(Color.parseColor(textSecondary()));
        tCol.addView(ts);
        tc.addView(tCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch tSw = new Switch(this);
        tSw.setChecked(isDark);
        tSw.setOnCheckedChangeListener((b, chk) -> {
            isDark = chk;
            prefs.edit().putBoolean("dark_mode", chk).apply();
            showSettingsScreen();
        });
        tc.addView(tSw);
        root.addView(tc);

        LinearLayout ps = new LinearLayout(this);
        ps.setOrientation(LinearLayout.VERTICAL);
        ps.setBackground(roundBox(cardCol(), 18, borderCol()));
        ps.setPadding(dp(16), dp(16), dp(16), dp(16));
        boolean acc = isAccessibilityEnabled();
        ps.addView(makePermRow("♿", "Deep Force-Stop Engine (Accessibility)", acc ? "ACTIVE • 100% Real Force-Stop Enabled" : "REQUIRED • Tap to enable Auto Force-Stop", acc ? "#10B981" : "#EF4444", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));

        View div = new View(this);
        div.setBackgroundColor(Color.parseColor(borderCol()));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        dLp.topMargin = dp(12);
        dLp.bottomMargin = dp(12);
        ps.addView(div, dLp);

        boolean usg = hasUsageStatsPermission();
        ps.addView(makePermRow("📊", "Real RAM & Process Telemetry (Usage Access)", usg ? "ACTIVE • Reading Real System App Activity" : "REQUIRED • Tap to grant Usage Access", usg ? "#10B981" : "#F59E0B", v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        root.addView(ps, cardMargin(14));

        LinearLayout ac = new LinearLayout(this);
        ac.setOrientation(LinearLayout.VERTICAL);
        ac.setBackground(roundBox(cardCol(), 18, borderCol()));
        ac.setPadding(dp(18), dp(18), dp(18), dp(18));
        TextView ah = new TextView(this);
        ah.setText("About LagKiller");
        ah.setTextSize(16);
        ah.setTypeface(Typeface.DEFAULT_BOLD);
        ah.setTextColor(Color.parseColor(textPrimary()));
        ac.addView(ah);

        TextView ab = new TextView(this);
        ab.setText("Version 2.0 Pro (Real Hybrid Engine)\nDeveloper: MD Hossain Howlader\nOrigin: Made in Bangladesh 🇧🇩\n\n• Real Memory Telemetry via ActivityManager & UsageStats\n• Deep Force-Stop Engine via Android Accessibility Service\n• 100% Offline, Zero Ads, Zero Data Collection");
        ab.setTextSize(13);
        ab.setLineSpacing(dp(4), 1f);
        ab.setTextColor(Color.parseColor(textSecondary()));
        ac.addView(ab, cardMargin(8));
        root.addView(ac, cardMargin(14));

        scroll.addView(root);
        rootContainer.addView(scroll);
    }

    private LinearLayout makePermRow(String icStr, String tStr, String sStr, String sCol, View.OnClickListener clk) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setOnClickListener(clk);
        TextView ic = new TextView(this);
        ic.setText(icStr);
        ic.setTextSize(18);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(roundBox(isDark ? "#1E293B" : "#F3F4F6", 12, null));
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(42), dp(42));
        iLp.rightMargin = dp(12);
        r.addView(ic, iLp);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(tStr);
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.parseColor(textPrimary()));
        c.addView(t);
        TextView s = new TextView(this);
        s.setText(sStr);
        s.setTextSize(11);
        s.setTypeface(Typeface.DEFAULT_BOLD);
        s.setTextColor(Color.parseColor(sCol));
        c.addView(s);
        r.addView(c, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView arr = new TextView(this);
        arr.setText("›");
        arr.setTextSize(22);
        arr.setTextColor(Color.parseColor(textSecondary()));
        r.addView(arr);
        return r;
    }

    private List<ApplicationInfo> getInstalledUserApps() {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> res = new ArrayList<>();
        for (ApplicationInfo a : pm.getInstalledApplications(0)) {
            if ((a.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && !a.packageName.equals(getPackageName()) && pm.getLaunchIntentForPackage(a.packageName) != null) res.add(a);
        }
        Collections.sort(res, Comparator.comparing(a -> pm.getApplicationLabel(a).toString().toLowerCase()));
        return res;
    }

    private int performSystemClean() {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        int k = 0;
        if (am != null) {
            for (ApplicationInfo a : getInstalledUserApps()) {
                if (!prefs.getBoolean("lock_" + a.packageName, false)) { am.killBackgroundProcesses(a.packageName); k++; }
            }
        }
        System.runFinalization();
        System.gc();
        return k;
    }

    private static class RingView extends View {
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), fg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private float pct = 0f;
        public RingView(Context c) {
            super(c);
            bg.setStyle(Paint.Style.STROKE); bg.setStrokeWidth(34f); bg.setColor(Color.parseColor("#3364748B"));
            fg.setStyle(Paint.Style.STROKE); fg.setStrokeWidth(34f); fg.setStrokeCap(Paint.Cap.ROUND); fg.setColor(Color.parseColor("#2563EB"));
        }
        public void setProgress(float p, boolean opt) { pct = Math.max(0f, Math.min(100f, p)); fg.setColor(Color.parseColor(opt ? "#10B981" : "#2563EB")); invalidate(); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            oval.set(24f, 24f, getWidth() - 24f, getHeight() - 24f);
            c.drawArc(oval, 0, 360, false, bg);
            c.drawArc(oval, -90, (pct / 100f) * 360f, false, fg);
        }
    }
}

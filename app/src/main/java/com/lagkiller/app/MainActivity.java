package com.lagkiller.app;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private TextView ramStatusText, subStatusText, logText;
    private Switch shieldSwitch;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final List<String> packagesToKill = new ArrayList<>();
    private int currentKillIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#090D16"));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(44, 54, 44, 54);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("⚡ LagKiller");
        title.setTextColor(Color.parseColor("#00E5FF"));
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("2GB RAM ULTRA-SPEED & ANTI-RELOAD ENGINE");
        subtitle.setTextColor(Color.parseColor("#7C8DB5"));
        subtitle.setTextSize(11);
        subtitle.setLetterSpacing(0.08f);
        subtitle.setPadding(0, 4, 0, 36);
        root.addView(subtitle);

        LinearLayout ramCard = makeCard();
        ramStatusText = new TextView(this);
        ramStatusText.setTextColor(Color.WHITE);
        ramStatusText.setTextSize(20);
        ramStatusText.setTypeface(null, Typeface.BOLD);
        ramCard.addView(ramStatusText);

        subStatusText = new TextView(this);
        subStatusText.setTextColor(Color.parseColor("#94A3B8"));
        subStatusText.setTextSize(13);
        subStatusText.setPadding(0, 8, 0, 0);
        ramCard.addView(subStatusText);
        root.addView(ramCard);

        LinearLayout boostCard = makeCard();
        TextView bTitle = new TextView(this);
        bTitle.setText("1. Deep Background App Hibernation");
        bTitle.setTextColor(Color.parseColor("#00E5FF"));
        bTitle.setTextSize(16);
        bTitle.setTypeface(null, Typeface.BOLD);
        boostCard.addView(bTitle);

        TextView bDesc = new TextView(this);
        bDesc.setText("Force-stops hidden RAM-hogging apps so minimized apps stay alive without reloading.");
        bDesc.setTextColor(Color.parseColor("#94A3B8"));
        bDesc.setTextSize(12);
        bDesc.setPadding(0, 8, 0, 22);
        boostCard.addView(bDesc);

        Button deepKillBtn = makeButton("🚀 DEEP KILL ALL BACKGROUND APPS", "#00E5FF", "#04101C");
        deepKillBtn.setOnClickListener(v -> startDeepHibernation());
        boostCard.addView(deepKillBtn);

        Button quickFlushBtn = makeButton("🧹 INSTANT RAM & CACHE FLUSH", "#1E293B", "#E2E8F0");
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-1, -2);
        lp2.topMargin = 18;
        quickFlushBtn.setLayoutParams(lp2);
        quickFlushBtn.setOnClickListener(v -> instantRamFlush());
        boostCard.addView(quickFlushBtn);
        root.addView(boostCard);

        LinearLayout shieldCard = makeCard();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        TextView sTitle = new TextView(this);
        sTitle.setText("2. Anti-Reload Minimize Shield");
        sTitle.setTextColor(Color.parseColor("#10B981"));
        sTitle.setTextSize(16);
        sTitle.setTypeface(null, Typeface.BOLD);
        textCol.addView(sTitle);

        TextView sDesc = new TextView(this);
        sDesc.setText("Prevents Android LMK from killing minimized apps on 2GB RAM.");
        sDesc.setTextColor(Color.parseColor("#94A3B8"));
        sDesc.setTextSize(12);
        sDesc.setPadding(0, 6, 12, 0);
        textCol.addView(sDesc);
        row.addView(textCol);

        shieldSwitch = new Switch(this);
        shieldSwitch.setOnCheckedChangeListener((btn, isChecked) -> {
            Intent svc = new Intent(this, KeepAliveService.class);
            if (isChecked) {
                requestBatteryUnrestricted();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc);
                else startService(svc);
                logText.setText("🛡️ Anti-Reload Shield ACTIVE: Background processes auto-trimmed every 12s.");
            } else {
                stopService(svc);
                logText.setText("ℹ️ Anti-Reload Shield turned off.");
            }
        });
        row.addView(shieldSwitch);
        shieldCard.addView(row);
        root.addView(shieldCard);

        LinearLayout uiCard = makeCard();
        TextView uTitle = new TextView(this);
        uTitle.setText("3. Zero-Animation Instant UI Speedup");
        uTitle.setTextColor(Color.parseColor("#F59E0B"));
        uTitle.setTextSize(16);
        uTitle.setTypeface(null, Typeface.BOLD);
        uiCard.addView(uTitle);

        TextView uDesc = new TextView(this);
        uDesc.setText("Disable Window/Transition animations (0.0x) & limit background processes to max 2.");
        uDesc.setTextColor(Color.parseColor("#94A3B8"));
        uDesc.setTextSize(12);
        uDesc.setPadding(0, 8, 0, 20);
        uiCard.addView(uDesc);

        Button devBtn = makeButton("⚙️ OPEN SPEEDUP & ANIMATION SETTINGS", "#1E293B", "#F59E0B");
        devBtn.setOnClickListener(v -> openSpeedupSettings());
        uiCard.addView(devBtn);
        root.addView(uiCard);

        logText = new TextView(this);
        logText.setText("✅ Ready. Tap DEEP KILL to freeze all background apps.");
        logText.setTextColor(Color.parseColor("#38BDF8"));
        logText.setTextSize(12);
        logText.setPadding(12, 16, 12, 24);
        root.addView(logText);

        setContentView(scroll);
        startRamMonitor();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (AutoHibernateService.isHibernating) {
            currentKillIndex++;
            uiHandler.postDelayed(this::processNextAppToKill, 250);
        }
        updateRamStats();
    }

    private void startDeepHibernation() {
        if (!isAccessibilityEnabled()) {
            Toast.makeText(this, "Turn ON 'LagKiller' in Accessibility to enable Deep Force-Stop!", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return;
        }
        packagesToKill.clear();
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        for (ApplicationInfo app : apps) {
            boolean isUserApp = (app.flags & ApplicationInfo.FLAG_SYSTEM) == 0;
            boolean isStopped = (app.flags & ApplicationInfo.FLAG_STOPPED) != 0;
            if (isUserApp && !isStopped && !app.packageName.equals(getPackageName())) {
                packagesToKill.add(app.packageName);
            }
        }
        if (packagesToKill.isEmpty()) {
            instantRamFlush();
            logText.setText("✅ All user background apps are already hibernated!");
            return;
        }
        currentKillIndex = 0;
        AutoHibernateService.killedCount = 0;
        AutoHibernateService.isHibernating = true;
        processNextAppToKill();
    }

    private void processNextAppToKill() {
        if (currentKillIndex >= packagesToKill.size()) {
            AutoHibernateService.isHibernating = false;
            instantRamFlush();
            logText.setText("🚀 DEEP HIBERNATION COMPLETE: Stopped " + AutoHibernateService.killedCount + " heavy apps!");
            return;
        }
        String pkg = packagesToKill.get(currentKillIndex);
        logText.setText("⚡ Force-Stopping (" + (currentKillIndex + 1) + "/" + packagesToKill.size() + "): " + pkg);
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + pkg));
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(intent);
    }

    private void instantRamFlush() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        int cleared = 0;
        for (ApplicationInfo app : apps) {
            if (!app.packageName.equals(getPackageName())) {
                am.killBackgroundProcesses(app.packageName);
                cleared++;
            }
        }
        deleteDir(getCacheDir());
        System.gc();
        updateRamStats();
        logText.setText("🧹 Flushed cached memory across " + cleared + " packages!");
    }

    private boolean deleteDir(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            if (children != null) {
                for (String child : children) deleteDir(new File(dir, child));
            }
        }
        return dir != null && dir.delete();
    }

    private void openSpeedupSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
            Toast.makeText(this, "Set Window/Transition/Animator scale to OFF (0x)!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS));
            Toast.makeText(this, "Tap 'Build number' 7 times to unlock Speedup Settings!", Toast.LENGTH_LONG).show();
        }
    }

    private void requestBatteryUnrestricted() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
            }
        } catch (Exception ignored) {}
    }

    private boolean isAccessibilityEnabled() {
        String expected = getPackageName() + "/" + AutoHibernateService.class.getCanonicalName();
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return !TextUtils.isEmpty(enabled) && enabled.contains(expected);
    }

    private void startRamMonitor() {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                updateRamStats();
                uiHandler.postDelayed(this, 2500);
            }
        });
    }

    private void updateRamStats() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        long freeMb = mi.availMem / (1024 * 1024);
        long totalMb = mi.totalMem / (1024 * 1024);
        long usedMb = totalMb - freeMb;
        int pct = (int) ((usedMb * 100) / Math.max(1, totalMb));
        ramStatusText.setText("RAM Used: " + usedMb + " MB / " + totalMb + " MB (" + pct + "%)");
        subStatusText.setText("Free Memory Available: " + freeMb + " MB  •  " + (mi.lowMemory ? "⚠️ CRITICAL LOW RAM" : "✅ STABLE"));
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(36, 32, 36, 32);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#111827"));
        bg.setCornerRadius(28f);
        bg.setStroke(2, Color.parseColor("#1E293B"));
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = 28;
        card.setLayoutParams(lp);
        return card;
    }

    private Button makeButton(String label, String bgHex, String textHex) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setTextColor(Color.parseColor(textHex));
        btn.setTextSize(13);
        btn.setTypeface(null, Typeface.BOLD);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(bgHex));
        gd.setCornerRadius(22f);
        btn.setBackground(gd);
        btn.setPadding(24, 28, 24, 28);
        return btn;
    }
}

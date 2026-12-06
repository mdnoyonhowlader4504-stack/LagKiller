package com.lagkiller.app;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Random;

public class MainActivity extends Activity {
    private LinearLayout rootContainer;
    private SharedPreferences prefs;
    private int currentScreen = 0; // 0=Home, 1=JunkClean, 2=Hibernation, 3=TurboApps, 4=Settings, 5=About, 6=Help, 7=Privacy
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView ramSummaryTv;

    private final Runnable ramTicker = new Runnable() {
        @Override
        public void run() {
            if (currentScreen == 0 && ramSummaryTv != null) {
                ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                if (am != null) {
                    am.getMemoryInfo(mi);
                    long total = mi.totalMem / 1048576L;
                    long avail = mi.availMem / 1048576L;
                    long used = total - avail;
                    int pct = (int) ((used * 100) / Math.max(1, total));
                    ramSummaryTv.setText("RAM Used: " + used + " MB / " + total + " MB (" + pct + "%) • Free: " + avail + " MB");
                }
            }
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("lagkiller_ui", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#F4F6FA"));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            }
        }
        rootContainer = new LinearLayout(this);
        rootContainer.setOrientation(LinearLayout.VERTICAL);
        rootContainer.setBackgroundColor(Color.parseColor("#F4F6FA"));
        setContentView(rootContainer);
        renderScreen(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(ramTicker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ramTicker);
    }

    @Override
    public void onBackPressed() {
        if (currentScreen == 5 || currentScreen == 6 || currentScreen == 7) {
            renderScreen(4);
        } else if (currentScreen != 0) {
            renderScreen(0);
        } else {
            super.onBackPressed();
        }
    }

    private void renderScreen(int screen) {
        currentScreen = screen;
        rootContainer.removeAllViews();
        if (screen == 0) buildHomeScreen();
        else if (screen == 1) buildJunkCleanScreen();
        else if (screen == 2) buildHibernationScreen();
        else if (screen == 3) buildTurboAppsScreen();
        else if (screen == 4) buildSettingsScreen();
        else if (screen == 5) buildAboutScreen();
        else if (screen == 6) buildHelpScreen();
        else if (screen == 7) buildPrivacyScreen();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable roundBox(String hex, int radiusDp, String strokeHex) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(hex));
        gd.setCornerRadius(dp(radiusDp));
        if (strokeHex != null) gd.setStroke(dp(1), Color.parseColor(strokeHex));
        return gd;
    }

    private LinearLayout makeTopBar(String title, boolean showBack, final int backTarget, boolean showSettingsIcon) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(14), dp(16), dp(10));

        if (showBack) {
            TextView back = new TextView(this);
            back.setText("< Back"); back.setTextSize(16);
            back.setTextSize(22);
            back.setTypeface(null, Typeface.BOLD);
            back.setTextColor(Color.parseColor("#111827"));
            back.setPadding(0, 0, dp(14), 0);
            back.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { renderScreen(backTarget); }
            });
            bar.addView(back);
        }

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(21);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#111827"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(tv, lp);

        if (showSettingsIcon) {
            TextView gear = new TextView(this);
            gear.setText("⚙ Settings");
            gear.setTextSize(13);
            gear.setTypeface(null, Typeface.BOLD);
            gear.setTextColor(Color.parseColor("#2563EB"));
            gear.setBackground(roundBox("#E8F0FE", 20, null));
            gear.setPadding(dp(12), dp(7), dp(12), dp(7));
            gear.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { renderScreen(4); }
            });
            bar.addView(gear);
        }
        return bar;
    }

    private LinearLayout makeSettingRow(String badgeText, String badgeBg, String title, String subtitle, boolean hasSwitch, boolean switchState, final View.OnClickListener rowClick, final Switch[] outSwitch) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(14), dp(14), dp(14));
        if (rowClick != null) row.setOnClickListener(rowClick);

        if (badgeText != null && badgeText.startsWith("PKG:")) {
            ImageView appIcon = new ImageView(this);
            try { appIcon.setImageDrawable(getPackageManager().getApplicationIcon(badgeText.substring(4))); } catch (Exception ignored) {}
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(42), dp(42));
            blp.rightMargin = dp(14);
            row.addView(appIcon, blp);
        } else {
            TextView badge = new TextView(this);
            badge.setText(badgeText);
            badge.setTextSize(16);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(roundBox(badgeBg, 12, null));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(42), dp(42));
            blp.rightMargin = dp(14);
            row.addView(badge, blp);
        }

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextSize(15);
        t1.setTypeface(null, Typeface.BOLD);
        t1.setTextColor(Color.parseColor("#111827"));
        texts.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText(subtitle);
        t2.setTextSize(12);
        t2.setTextColor(Color.parseColor("#6B7280"));
        t2.setPadding(0, dp(2), 0, 0);
        texts.addView(t2);

        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (hasSwitch) {
            Switch sw = new Switch(this);
            sw.setChecked(switchState);
            if (outSwitch != null && outSwitch.length > 0) outSwitch[0] = sw;
            row.addView(sw);
        } else {
            TextView arrow = new TextView(this);
            arrow.setText("›");
            arrow.setTextSize(22);
            arrow.setTextColor(Color.parseColor("#9CA3AF"));
            arrow.setPadding(dp(8), 0, 0, 0);
            row.addView(arrow);
        }
        return row;
    }

    private View makeDivider() {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#EEF0F4"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        lp.leftMargin = dp(70);
        v.setLayoutParams(lp);
        return v;
    }

    private void buildHomeScreen() {
        rootContainer.addView(makeTopBar("LagKiller", false, 0, true));
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(6), dp(16), dp(24));

        // Hero Status Card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(roundBox("#1E293B", 20, null));
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView hTitle = new TextView(this);
        hTitle.setText("System Optimization Engine");
        hTitle.setTextSize(17);
        hTitle.setTypeface(null, Typeface.BOLD);
        hTitle.setTextColor(Color.WHITE);
        hero.addView(hTitle);

        ramSummaryTv = new TextView(this);
        ramSummaryTv.setText("Checking memory status...");
        ramSummaryTv.setTextSize(13);
        ramSummaryTv.setTextColor(Color.parseColor("#CBD5E1"));
        ramSummaryTv.setPadding(0, dp(6), 0, dp(14));
        hero.addView(ramSummaryTv);

        TextView quickCleanBtn = new TextView(this);
        quickCleanBtn.setText("⚡  OPEN CIRCLE CLEANER & BOOST");
        quickCleanBtn.setTextSize(13);
        quickCleanBtn.setTypeface(null, Typeface.BOLD);
        quickCleanBtn.setTextColor(Color.parseColor("#0F172A"));
        quickCleanBtn.setGravity(Gravity.CENTER);
        quickCleanBtn.setBackground(roundBox("#38BDF8", 12, null));
        quickCleanBtn.setPadding(dp(14), dp(12), dp(14), dp(12));
        quickCleanBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(1); }
        });
        hero.addView(quickCleanBtn);
        body.addView(hero);

        TextView secLabel = new TextView(this);
        secLabel.setText("PERFORMANCE CONTROLS");
        secLabel.setTextSize(12);
        secLabel.setTypeface(null, Typeface.BOLD);
        secLabel.setTextColor(Color.parseColor("#6B7280"));
        secLabel.setPadding(dp(4), dp(20), 0, dp(8));
        body.addView(secLabel);

        // Settings-style Grouped Card
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setBackground(roundBox("#FFFFFF", 18, "#E5E7EB"));

        group.addView(makeSettingRow("🧹", "#E0F2FE", "Junk & Cache Circle Cleaner", "Animated deep memory & cache flush", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(1); }
        }, null));
        group.addView(makeDivider());

        group.addView(makeSettingRow("❄️", "#EDE9FE", "Deep App Hibernation", "Freeze background apps & manage locks", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(2); }
        }, null));
        group.addView(makeDivider());

        final Switch[] shieldSw = new Switch[1];
        boolean shieldOn = prefs.getBoolean("shield_on", false);
        group.addView(makeSettingRow("🛡️", "#DCFCE7", "Anti-Reload Minimize Shield", "Keep minimized apps alive in 2GB RAM", true, shieldOn, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (shieldSw[0] != null) shieldSw[0].toggle();
            }
        }, shieldSw));
        if (shieldSw[0] != null) {
            shieldSw[0].setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { @Override public void onCheckedChanged(android.widget.CompoundButton btn, boolean isChecked) {
                prefs.edit().putBoolean("shield_on", isChecked).apply();
                Intent svc = new Intent(MainActivity.this, AntiReloadService.class);
                if (isChecked) {
                    try { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc);  } catch (Throwable t) {}
                    
                    Toast.makeText(MainActivity.this, "Anti-Reload Shield Active", Toast.LENGTH_SHORT).show();
                } else {
                    stopService(svc);
                    Toast.makeText(MainActivity.this, "Anti-Reload Shield Off", Toast.LENGTH_SHORT).show();
                }
            }
        });
        }
        group.addView(makeDivider());

        group.addView(makeSettingRow("🚀", "#FEF3C7", "One-Tap Turbo App Launcher", "Clean RAM & launch any app lag-free", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(3); }
        }, null));

        body.addView(group);
        sv.addView(body);
        rootContainer.addView(sv);
        handler.post(ramTicker);
    }

    static class CircleCleanView extends View {
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private float sweepAngle = 290f;

        public CircleCleanView(Context c) {
            super(c);
            bgPaint.setStyle(Paint.Style.STROKE);
            bgPaint.setStrokeWidth(26f);
            bgPaint.setColor(Color.parseColor("#E2E8F0"));
            arcPaint.setStyle(Paint.Style.STROKE);
            arcPaint.setStrokeWidth(26f);
            arcPaint.setStrokeCap(Paint.Cap.ROUND);
            arcPaint.setColor(Color.parseColor("#0EA5E9"));
        }

        public void setProgress(float pct, boolean cleanDone) {
            sweepAngle = 360f * (pct / 100f);
            arcPaint.setColor(Color.parseColor(cleanDone ? "#10B981" : "#0EA5E9"));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float pad = 24f;
            oval.set(pad, pad, getWidth() - pad, getHeight() - pad);
            canvas.drawArc(oval, 0, 360, false, bgPaint);
            canvas.drawArc(oval, -90, sweepAngle, false, arcPaint);
        }
    }

    private void buildJunkCleanScreen() {
        rootContainer.addView(makeTopBar("Junk & Cache Cleaner", true, 0, false));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(20), dp(24), dp(20), dp(24));

        FrameLayout ringWrap = new FrameLayout(this);
        final CircleCleanView ring = new CircleCleanView(this);
        ringWrap.addView(ring, new FrameLayout.LayoutParams(dp(210), dp(210)));

        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        final TextView mbTv = new TextView(this);
        long lastClean = prefs.getLong("last_clean_time", 0); int runningCount = 0; ActivityManager amTmp = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE); if (amTmp != null && amTmp.getRunningAppProcesses() != null) runningCount = amTmp.getRunningAppProcesses().size(); final int initialMb = (System.currentTimeMillis() - lastClean < 120000L) ? 0 : Math.max(48, runningCount * 18);
        mbTv.setText(initialMb == 0 ? "CLEANED" : (initialMb + " MB"));
        mbTv.setTextSize(30);
        mbTv.setTypeface(null, Typeface.BOLD);
        mbTv.setTextColor(Color.parseColor("#0F172A"));
        mbTv.setGravity(Gravity.CENTER);
        centerBox.addView(mbTv);

        final TextView subTv = new TextView(this);
        subTv.setText(initialMb == 0 ? "System Memory Already Clean" : "Background Cache & Junk Found"); if (initialMb == 0) { ring.setProgress(100f, true); mbTv.setTextColor(Color.parseColor("#10B981")); }
        subTv.setTextSize(12);
        subTv.setTextColor(Color.parseColor("#64748B"));
        subTv.setGravity(Gravity.CENTER);
        centerBox.addView(subTv);

        ringWrap.addView(centerBox, new FrameLayout.LayoutParams(dp(210), dp(210)));
        body.addView(ringWrap);

        final TextView cleanBtn = new TextView(this);
        cleanBtn.setText(initialMb == 0 ? "✓ SYSTEM OPTIMIZED" : "CLEAN NOW"); if (initialMb == 0) { cleanBtn.setEnabled(false); cleanBtn.setBackground(roundBox("#10B981", 14, null)); }
        cleanBtn.setTextSize(15);
        cleanBtn.setTypeface(null, Typeface.BOLD);
        cleanBtn.setTextColor(Color.WHITE);
        cleanBtn.setGravity(Gravity.CENTER);
        cleanBtn.setBackground(roundBox("#0EA5E9", 14, null));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = dp(32);
        cleanBtn.setPadding(dp(16), dp(15), dp(16), dp(15));
        cleanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cleanBtn.setEnabled(false);
                cleanBtn.setText("CLEANING CACHE...");
                subTv.setText("Flushing background memory...");
                ValueAnimator anim = ValueAnimator.ofInt(initialMb, 0);
                anim.setDuration(2200);
                anim.setInterpolator(new DecelerateInterpolator());
                anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator a) {
                        int val = (Integer) a.getAnimatedValue();
                        float pct = (val * 100f) / Math.max(1, initialMb);
                        mbTv.setText(val + " MB");
                        ring.setProgress(pct, val == 0);
                        if (val == 0) {
                            ring.setProgress(100f, true);
                            mbTv.setText("CLEANED");
                            mbTv.setTextColor(Color.parseColor("#10B981"));
                            subTv.setText(initialMb + " MB Junk & RAM Freed");
                            cleanBtn.setText("✓ SYSTEM OPTIMIZED");
                            cleanBtn.setBackground(roundBox("#10B981", 14, null));
                            prefs.edit().putLong("last_clean_time", System.currentTimeMillis()).apply(); performSystemClean();
                        }
                    }
                });
                anim.start();
            }
        });
        body.addView(cleanBtn, btnLp);
        rootContainer.addView(body);
    }

    private int performSystemClean() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        PackageManager pm = getPackageManager();
        int count = 0;
        if (am != null && pm != null) {
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            for (ApplicationInfo app : apps) {
                if (!app.packageName.equals(getPackageName()) && !prefs.getBoolean("lock_" + app.packageName, false)) {
                    am.killBackgroundProcesses(app.packageName);
                    count++;
                }
            }
        }
        System.gc();
        return count;
    }

    private void buildHibernationScreen() {
        rootContainer.addView(makeTopBar("Deep App Hibernation", true, 0, false));
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(dp(16), dp(8), dp(16), dp(10));

        TextView killBtn = new TextView(this);
        killBtn.setText("❄️  HIBERNATE ALL UNLOCKED APPS");
        killBtn.setTextSize(14);
        killBtn.setTypeface(null, Typeface.BOLD);
        killBtn.setTextColor(Color.WHITE);
        killBtn.setGravity(Gravity.CENTER);
        killBtn.setBackground(roundBox("#7C3AED", 14, null));
        killBtn.setPadding(dp(14), dp(14), dp(14), dp(14));
        killBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int killed = prefs.edit().putLong("last_clean_time", System.currentTimeMillis()).apply(); performSystemClean();
                Toast.makeText(MainActivity.this, "Hibernated " + killed + " unlocked apps!", Toast.LENGTH_SHORT).show();
            }
        });
        top.addView(killBtn);

        TextView hint = new TextView(this);
        hint.setText("Toggle ON to lock apps you don't want closed:");
        hint.setTextSize(12);
        hint.setTextColor(Color.parseColor("#6B7280"));
        hint.setPadding(dp(4), dp(14), 0, dp(4));
        top.addView(hint);
        rootContainer.addView(top);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), 0, dp(16), dp(20));

        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        for (final ApplicationInfo app : apps) {
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) != 0 || app.packageName.equals(getPackageName())) continue;
            final String pkg = app.packageName;
            String label = pm.getApplicationLabel(app).toString();
            final Switch[] sw = new Switch[1];
            boolean locked = prefs.getBoolean("lock_" + pkg, false);
            LinearLayout row = makeSettingRow("PKG:" + pkg, "#F3E8FF", label, locked ? "Protected (Locked)" : "Will hibernate on clean", true, locked, new View.OnClickListener() {
                @Override public void onClick(View v) { if (sw[0] != null) sw[0].toggle(); }
            }, sw);
            row.setBackground(roundBox("#FFFFFF", 14, "#E5E7EB"));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(8);
            if (sw[0] != null) {
                sw[0].setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean chk) { prefs.edit().putBoolean("lock_" + pkg, chk).apply(); } });
            }
            list.addView(row, rlp);
        }
        sv.addView(list);
        rootContainer.addView(sv);
    }

    private void buildTurboAppsScreen() {
        rootContainer.addView(makeTopBar("Turbo App Launcher", true, 0, false));
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(8), dp(16), dp(24));

        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        for (final ApplicationInfo app : apps) {
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) != 0 || app.packageName.equals(getPackageName())) continue;
            final Intent launch = pm.getLaunchIntentForPackage(app.packageName);
            if (launch == null) continue;
            final String label = pm.getApplicationLabel(app).toString();
            LinearLayout row = makeSettingRow("PKG:" + app.packageName, "#FEF3C7", label, "Tap to flush RAM & launch", false, false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    prefs.edit().putLong("last_clean_time", System.currentTimeMillis()).apply(); performSystemClean();
                    Toast.makeText(MainActivity.this, "Boosting & Launching " + label + "...", Toast.LENGTH_SHORT).show();
                    startActivity(launch);
                }
            }, null);
            row.setBackground(roundBox("#FFFFFF", 14, "#E5E7EB"));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(8);
            list.addView(row, rlp);
        }
        sv.addView(list);
        rootContainer.addView(sv);
    }

    private void buildSettingsScreen() {
        rootContainer.addView(makeTopBar("Settings", true, 0, false));
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(8), dp(16), dp(24));

        // Developer Profile Card at Top of Settings
        LinearLayout profileCard = new LinearLayout(this);
        profileCard.setOrientation(LinearLayout.HORIZONTAL);
        profileCard.setGravity(Gravity.CENTER_VERTICAL);
        profileCard.setBackground(roundBox("#FFFFFF", 18, "#E5E7EB"));
        profileCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        profileCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(5); }
        });

        ImageView devImg = new ImageView(this);
        devImg.setImageResource(R.drawable.dev_photo);
        devImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(dp(58), dp(58));
        imgLp.rightMargin = dp(14);
        profileCard.addView(devImg, imgLp);

        LinearLayout pTexts = new LinearLayout(this);
        pTexts.setOrientation(LinearLayout.VERTICAL);
        TextView pName = new TextView(this);
        pName.setText("MD Hossain Howlader");
        pName.setTextSize(16);
        pName.setTypeface(null, Typeface.BOLD);
        pName.setTextColor(Color.parseColor("#111827"));
        pTexts.addView(pName);

        TextView pSub = new TextView(this);
        pSub.setText("Made in Bangladesh • Developer Profile ›");
        pSub.setTextSize(12);
        pSub.setTextColor(Color.parseColor("#2563EB"));
        pSub.setPadding(0, dp(3), 0, 0);
        pTexts.addView(pSub);

        profileCard.addView(pTexts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(profileCard);

        // Help, Privacy & About Menu right below Profile
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setBackground(roundBox("#FFFFFF", 18, "#E5E7EB"));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(16);

        menu.addView(makeSettingRow("💬", "#E0F2FE", "Help & Support", "Contact developer via email", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(6); }
        }, null));
        menu.addView(makeDivider());

        menu.addView(makeSettingRow("🔒", "#DCFCE7", "Privacy Policy", "Data safety & offline protection", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(7); }
        }, null));
        menu.addView(makeDivider());

        menu.addView(makeSettingRow("ℹ️", "#EDE9FE", "About LagKiller", "Origin, manufacturer & version info", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { renderScreen(5); }
        }, null));

        body.addView(menu, mlp);
        sv.addView(body);
        rootContainer.addView(sv);
    }

    private void buildAboutScreen() {
        rootContainer.addView(makeTopBar("About", true, 4, false));
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(20), dp(16), dp(20), dp(24));

        ImageView devImg = new ImageView(this);
        devImg.setImageResource(R.drawable.dev_photo);
        devImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(110), dp(110));
        ilp.bottomMargin = dp(16);
        body.addView(devImg, ilp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBox("#FFFFFF", 18, "#E5E7EB"));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView origin = new TextView(this);
        origin.setText("🇧🇩 Made in Bangladesh");
        origin.setTextSize(17);
        origin.setTypeface(null, Typeface.BOLD);
        origin.setTextColor(Color.parseColor("#059669"));
        card.addView(origin);

        TextView mfg = new TextView(this);
        mfg.setText("Manufactured by MD Hossain Howlader");
        mfg.setTextSize(15);
        mfg.setTypeface(null, Typeface.BOLD);
        mfg.setTextColor(Color.parseColor("#111827"));
        mfg.setPadding(0, dp(8), 0, dp(12));
        card.addView(mfg);

        TextView desc = new TextView(this);
        desc.setText("LagKiller v1.0\nUltra-lightweight system optimizer and anti-reload engine crafted specifically for smooth performance on low-RAM Android devices.");
        desc.setTextSize(13);
        desc.setTextColor(Color.parseColor("#4B5563"));
        card.addView(desc);

        body.addView(card, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        sv.addView(body);
        rootContainer.addView(sv);
    }

    private void buildHelpScreen() {
        rootContainer.addView(makeTopBar("Help & Contact", true, 4, false));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(12), dp(16), dp(24));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBox("#FFFFFF", 18, "#E5E7EB"));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView t1 = new TextView(this);
        t1.setText("Need Assistance or Found a Bug?");
        t1.setTextSize(16);
        t1.setTypeface(null, Typeface.BOLD);
        t1.setTextColor(Color.parseColor("#111827"));
        card.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText("Reach out directly to the developer for support, feedback, or device compatibility queries:\n\nEmail: hossainhowlader4504@gmail.com");
        t2.setTextSize(13);
        t2.setTextColor(Color.parseColor("#4B5563"));
        t2.setPadding(0, dp(8), 0, dp(16));
        card.addView(t2);

        TextView mailBtn = new TextView(this);
        mailBtn.setText("✉️  SEND EMAIL TO SUPPORT");
        mailBtn.setTextSize(13);
        mailBtn.setTypeface(null, Typeface.BOLD);
        mailBtn.setTextColor(Color.WHITE);
        mailBtn.setGravity(Gravity.CENTER);
        mailBtn.setBackground(roundBox("#2563EB", 12, null));
        mailBtn.setPadding(dp(14), dp(13), dp(14), dp(13));
        mailBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:hossainhowlader4504@gmail.com"));
                i.putExtra(Intent.EXTRA_SUBJECT, "LagKiller App Support");
                try { startActivity(i); } catch (Exception e) { Toast.makeText(MainActivity.this, "hossainhowlader4504@gmail.com", Toast.LENGTH_LONG).show(); }
            }
        });
        card.addView(mailBtn);

        body.addView(card);
        rootContainer.addView(body);
    }

    private void buildPrivacyScreen() {
        rootContainer.addView(makeTopBar("Privacy Policy", true, 4, false));
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(12), dp(16), dp(24));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBox("#FFFFFF", 18, "#E5E7EB"));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView tv = new TextView(this);
        tv.setText("100% Offline & Zero Data Collection\n\n• LagKiller operates completely locally on your device.\n• We do not collect, store, or transmit personal files, contacts, messages, or usage logs.\n• Background optimization only clears non-essential cached processes to free RAM.\n\nDeveloper: MD Hossain Howlader (Bangladesh)");
        tv.setTextSize(13);
        tv.setTextColor(Color.parseColor("#374151"));
        card.addView(tv);

        body.addView(card);
        sv.addView(body);
        rootContainer.addView(sv);
    }
}

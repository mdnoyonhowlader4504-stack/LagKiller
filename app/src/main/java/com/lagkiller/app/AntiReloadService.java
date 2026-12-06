package com.lagkiller.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

public class AntiReloadService extends Service {
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            String channelId = "lagkiller_shield";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(channelId, "Anti-Reload Shield", NotificationManager.IMPORTANCE_LOW);
                NotificationManager nm = getSystemService(NotificationManager.class);
                if (nm != null) nm.createNotificationChannel(ch);
                Notification n = new Notification.Builder(this, channelId)
                        .setContentTitle("LagKiller Shield Active")
                        .setContentText("Protecting minimized apps from reloading")
                        .setSmallIcon(R.drawable.app_logo)
                        .build();
                if (Build.VERSION.SDK_INT >= 34) {
                    startForeground(101, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                } else {
                    startForeground(101, n);
                }
            }
        } catch (Throwable ignored) {}
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

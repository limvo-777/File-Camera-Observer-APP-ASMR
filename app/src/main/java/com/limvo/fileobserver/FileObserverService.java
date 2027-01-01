package com.limvo.fileobserver;

import android.app.AppOpsManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.os.Build;
import android.os.Environment;
import android.os.FileObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Process;
import android.provider.Settings;
import android.support.annotation.RequiresApi;
import android.support.v4.app.NotificationCompat;
import android.support.v4.content.LocalBroadcastManager;
import android.text.TextUtils;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FileObserverService extends Service {
    static final String UPDATE = "AlertServiceFilter";
    static final String ENTRY = "oblog";
    private static final String CHANNEL = "channel";
    private final HandlerThread worker = new HandlerThread("ASMR-files");
    private final Map<File, Watch> active = new HashMap<>();
    private final Set<String> summary = new LinkedHashSet<>();
    private final SimpleDateFormat clock = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
    private Handler queue;
    private NotificationManager notifications;
    private volatile PendingIntent openLog;
    private volatile boolean stopped;
    private int alertId = 1;
    private long nextLookup;
    private String recent = "";

    @Override public void onCreate() {
        super.onCreate();
        worker.start();
        queue = new Handler(worker.getLooper());
        notifications = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "File monitor", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    @Override public int onStartCommand(Intent request, int flags, int id) {
        final File target;
        try {
            if (request == null || request.getStringExtra("path") == null) throw new IOException();
            target = MonitorPaths.resolve(Environment.getExternalStorageDirectory(),
                    request.getStringExtra("path"));
        } catch (IOException invalid) {
            stopSelf(id);
            return START_NOT_STICKY;
        }
        Intent screen = new Intent(this, MainActivity.class).putExtra("path", target.getPath());
        openLog = PendingIntent.getActivity(this, 0, screen, PendingIntent.FLAG_UPDATE_CURRENT);
        startForeground(1, notification("File Observing Service").setContentText(target.getPath()).build());
        if (Build.VERSION.SDK_INT >= 21 && !canReadUsage()) {
            Intent settings = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (settings.resolveActivity(getPackageManager()) != null) startActivity(settings);
        }
        queue.post(new Runnable() {
            @Override public void run() {
                for (File item : MonitorPaths.targets(target)) {
                    if (stopped) return;
                    if (active.containsKey(item)) continue;
                    Watch watch = new Watch(item);
                    active.put(item, watch);
                    watch.startWatching();
                }
            }
        });
        return START_NOT_STICKY;
    }

    private NotificationCompat.Builder notification(String title) {
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher).setContentIntent(openLog).setContentTitle(title);
    }

    // All mutable watch and notification state belongs to the worker queue.
    private final class Watch extends FileObserver {
        private final File base;

        Watch(File item) {
            super(item.getPath(), ALL_EVENTS);
            base = item;
        }

        @Override public void onEvent(final int flags, final String child) {
            if (stopped) return;
            queue.post(new Runnable() {
                @Override public void run() {
                    if (stopped || active.get(base) != Watch.this) return;
                    if ((flags & DELETE_SELF) != 0) {
                        active.remove(base);
                        stopWatching();
                    }
                    record(child == null ? base : new File(base, child), flags);
                }
            });
        }
    }

    private void record(File item, int flags) {
        String events = FileEvents.describe(flags);
        if (events.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (Build.VERSION.SDK_INT >= 21 && now >= nextLookup) {
            recent = recentApps(now);
            nextLookup = now + 2000L;
        }
        // Preserve ASMR's filter for missing context and events near our own UI.
        if (recent.isEmpty() || recent.contains(getPackageName())) return;
        String detail = "Event : " + events + "\nName  : " + item.getName()
                + "\nPath  : " + item.getPath() + "\nTime  : " + clock.format(new Date(now))
                + "\nRecent apps : " + recent;
        LocalBroadcastManager.getInstance(this).sendBroadcast(new Intent(UPDATE).putExtra(ENTRY, detail));
        if (summary.isEmpty()) queue.postDelayed(publish, 500);
        summary.add(item.getName() + " : " + events + " : Detected!");
    }

    private final Runnable publish = new Runnable() {
        @Override public void run() {
            if (stopped || summary.isEmpty()) return;
            String message = TextUtils.join("\n", summary);
            summary.clear();
            notifications.notify("files", ++alertId, notification("Alert : File Access Detected!")
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(message)).build());
        }
    };

    @RequiresApi(21)
    private boolean canReadUsage() {
        AppOpsManager manager = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        return manager.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(),
                getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    // Usage events provide context only. They cannot attribute an I/O operation.
    @RequiresApi(21)
    private String recentApps(long now) {
        if (!canReadUsage()) return "";
        // UsageStatsManager shipped in API 21, the named constant in API 22.
        UsageStatsManager usage = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        if (usage == null) return "";
        UsageEvents history = usage.queryEvents(now - 10000L, now);
        UsageEvents.Event entry = new UsageEvents.Event();
        String latest = "", previous = "";
        while (history != null && history.getNextEvent(entry)) {
            String name = entry.getPackageName();
            if (entry.getEventType() != UsageEvents.Event.MOVE_TO_FOREGROUND
                    || name == null || name.equals(latest)) continue;
            previous = latest;
            latest = name;
        }
        return previous.isEmpty() ? latest : latest + "\n" + previous;
    }

    @Override public void onDestroy() {
        stopped = true;
        queue.removeCallbacksAndMessages(null);
        worker.interrupt();
        queue.post(new Runnable() {
            @Override public void run() {
                for (Watch watch : active.values()) watch.stopWatching();
                active.clear();
                worker.quit();
            }
        });
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent request) {
        return null;
    }
}

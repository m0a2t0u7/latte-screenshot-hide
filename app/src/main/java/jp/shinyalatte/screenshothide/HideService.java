package jp.shinyalatte.screenshothide;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.Set;

public class HideService extends Service {

    public static final String ACTION_START = "jp.shinyalatte.screenshothide.START";
    public static final String ACTION_RESUME = "jp.shinyalatte.screenshothide.RESUME";
    public static final String ACTION_RESTORE = "jp.shinyalatte.screenshothide.RESTORE";

    private static final String CHANNEL = "hide_countdown";
    private static final int NOTIF_ID = 1001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_RESUME : intent.getAction();
        // Must call startForeground promptly.
        startFg("準備中…");

        if (ACTION_RESTORE.equals(action)) {
            restoreAndStop(true);
            return START_NOT_STICKY;
        }
        if (ACTION_START.equals(action) && !Prefs.isActive(this)) {
            beginSession();
        }
        // RESUME or already-active START: just (re)run the countdown.
        if (Prefs.isActive(this)) {
            if (System.currentTimeMillis() >= Prefs.endTimeMillis(this)) {
                restoreAndStop(true);
                return START_NOT_STICKY;
            }
            startCountdown();
            return START_STICKY;
        }
        stopSelf();
        return START_NOT_STICKY;
    }

    private void beginSession() {
        // 1) Own floating trigger disappears first.
        stopService(new Intent(this, OverlayTriggerService.class));

        final long end = System.currentTimeMillis()
                + Prefs.durationSeconds(this) * 1000L;
        final Set<String> targets = Prefs.selectedPackages(this);

        if (targets.isEmpty()) {
            Prefs.saveSession(this, end, false, "");
            startCountdown();
            return;
        }
        // 2) Record original AppOps modes, then try Shizuku.
        StringBuilder sb = new StringBuilder();
        for (String pkg : targets) {
            if (sb.length() > 0) sb.append(';');
            sb.append(pkg).append('=').append(OverlayApps.currentMode(this, pkg));
        }
        final String originals = sb.toString();
        // Save session immediately (manual mode) so a restart can recover it.
        Prefs.saveSession(this, end, false, originals);
        startCountdown();

        ShizukuHelper.ensureBound(new ShizukuHelper.Callback() {
            @Override public void onReady(final IShellService svc) {
                new Thread(new Runnable() {
                    @Override public void run() {
                        boolean ok = true;
                        for (String pkg : targets) {
                            try {
                                String r = svc.exec(ShizukuHelper.setOverlayCommand(pkg, "ignore"));
                                if (r == null || !r.contains("exit=0")) ok = false;
                            } catch (Exception e) { ok = false; }
                        }
                        if (ok && Prefs.isActive(HideService.this)) {
                            // Mark as Shizuku-applied, keeping the same end time/originals.
                            Prefs.saveSession(HideService.this,
                                    Prefs.endTimeMillis(HideService.this), true, originals);
                        }
                    }
                }).start();
            }
            @Override public void onUnavailable(String reason) {
                // Manual mode: session stays as-is; the end-time notification
                // prompts the user to turn the overlays back on.
            }
        });
    }

    private void startCountdown() {
        if (running) return;
        running = true;
        handler.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!Prefs.isActive(HideService.this)) { running = false; return; }
            long remain = Prefs.endTimeMillis(HideService.this) - System.currentTimeMillis();
            if (remain <= 0) {
                running = false;
                restoreAndStop(true);
                return;
            }
            updateNotification(remain);
            handler.postDelayed(this, 1000);
        }
    };

    private void restoreAndStop(final boolean notifyDone) {
        handler.removeCallbacks(tick);
        running = false;
        final boolean applied = Prefs.shizukuApplied(this);
        final String originals = Prefs.originalModes(this);
        Prefs.clearSession(this);

        Runnable finish = new Runnable() {
            @Override public void run() {
                if (notifyDone) postDoneNotification(applied);
                // Bring back own trigger button if enabled.
                if (Prefs.triggerEnabled(HideService.this)) {
                    try { startService(new Intent(HideService.this, OverlayTriggerService.class)); }
                    catch (Exception ignored) {}
                }
                stopForeground(STOP_FOREGROUND_REMOVE);
                stopSelf();
            }
        };

        if (applied && originals != null && !originals.isEmpty()) {
            ShizukuHelper.ensureBound(new ShizukuHelper.Callback() {
                @Override public void onReady(final IShellService svc) {
                    new Thread(new Runnable() {
                        @Override public void run() {
                            for (String pair : originals.split(";")) {
                                String[] kv = pair.split("=", 2);
                                if (kv.length != 2) continue;
                                int mode;
                                try { mode = Integer.parseInt(kv[1]); }
                                catch (Exception e) { mode = 3; }
                                try { svc.exec(ShizukuHelper.setOverlayCommand(
                                        kv[0], ShizukuHelper.modeToAppopsValue(mode))); }
                                catch (Exception ignored) {}
                            }
                            handler.post(finish);
                        }
                    }).start();
                }
                @Override public void onUnavailable(String reason) {
                    // Could not auto-restore: tell the user clearly.
                    handler.post(new Runnable() {
                        @Override public void run() {
                            postDoneNotification(false);
                            stopForeground(STOP_FOREGROUND_REMOVE);
                            stopSelf();
                        }
                    });
                }
            });
        } else {
            finish.run();
        }
    }

    // --- notifications (notification shade only; nothing is drawn on screen) ---

    private void createChannel() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(
                CHANNEL, "スクショ用カウントダウン", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("隠している間の残り時間を表示します");
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification(String text, boolean withRestoreAction) {
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_hide)
                .setContentTitle("スクショ前に隠す：隠し中")
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        if (withRestoreAction) {
            Intent restore = new Intent(this, HideService.class);
            restore.setAction(ACTION_RESTORE);
            PendingIntent rpi = PendingIntent.getForegroundService(this, 1, restore,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(0, "今すぐ戻す", rpi).build());
        }
        return b.build();
    }

    private void startFg(String text) {
        Notification n = buildNotification(text, true);
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    private void updateNotification(long remainMs) {
        long sec = (remainMs + 999) / 1000;
        String text = "残り " + (sec / 60) + "分" + (sec % 60) + "秒で自動で戻ります";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(NOTIF_ID, buildNotification(text, true));
    }

    private void postDoneNotification(boolean autoRestored) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 2, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String text = autoRestored
                ? "時間が来たので、隠していた表示を自動で戻しました"
                : "時間が来ました。手動でオフにした表示は、設定から戻してください";
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_hide)
                .setContentTitle("スクショ前に隠す：終了")
                .setContentText(text)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        nm.notify(NOTIF_ID + 1, n);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }
}

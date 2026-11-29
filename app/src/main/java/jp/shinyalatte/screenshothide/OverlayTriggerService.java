package jp.shinyalatte.screenshothide;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

/** Own floating trigger button. It is always removed first when a hide session starts. */
public class OverlayTriggerService extends Service {

    private WindowManager wm;
    private View button;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (button == null) show();
        return START_STICKY;
    }

    private void show() {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        TextView tv = new TextView(this);
        tv.setText("隠す");
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(15);
        tv.setPadding(36, 20, 36, 20);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE61565C0);
        bg.setCornerRadius(48);
        tv.setBackground(bg);
        tv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(OverlayTriggerService.this, HideService.class);
                i.setAction(HideService.ACTION_START);
                startForegroundService(i);
                // HideService removes this overlay first; stop now as well.
                stopSelf();
            }
        });
        tv.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                Intent i = new Intent(OverlayTriggerService.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                return true;
            }
        });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM | Gravity.END;
        lp.x = 24;
        lp.y = 120;
        try {
            wm.addView(tv, lp);
            button = tv;
        } catch (Exception e) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        if (wm != null && button != null) {
            try { wm.removeView(button); } catch (Exception ignored) {}
            button = null;
        }
        super.onDestroy();
    }
}

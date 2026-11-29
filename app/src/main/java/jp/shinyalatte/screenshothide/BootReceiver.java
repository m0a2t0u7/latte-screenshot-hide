package jp.shinyalatte.screenshothide;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        if (Prefs.isActive(context)) {
            // RESUME handles both cases: expired -> restore, otherwise countdown again.
            Intent i = new Intent(context, HideService.class);
            i.setAction(HideService.ACTION_RESUME);
            context.startForegroundService(i);
        } else if (Prefs.triggerEnabled(context)) {
            try { context.startService(new Intent(context, OverlayTriggerService.class)); }
            catch (Exception ignored) {}
        }
    }
}

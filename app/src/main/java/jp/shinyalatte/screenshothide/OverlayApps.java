package jp.shinyalatte.screenshothide;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.Manifest;
import android.os.Process;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class OverlayApps {

    public static class Entry {
        public String pkg;
        public String label;
        public int currentMode;
    }

    private OverlayApps() {}

    /** Apps (excluding this app) that request SYSTEM_ALERT_WINDOW. */
    public static List<Entry> list(Context c) {
        List<Entry> out = new ArrayList<>();
        PackageManager pm = c.getPackageManager();
        AppOpsManager aom = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        for (ApplicationInfo ai : apps) {
            if (ai.packageName.equals(c.getPackageName())) continue;
            boolean requests = false;
            try {
                PackageInfo pi = pm.getPackageInfo(ai.packageName, PackageManager.GET_PERMISSIONS);
                if (pi.requestedPermissions != null) {
                    for (String p : pi.requestedPermissions) {
                        if (Manifest.permission.SYSTEM_ALERT_WINDOW.equals(p)) { requests = true; break; }
                    }
                }
            } catch (Exception ignored) {}
            if (!requests) continue;
            Entry e = new Entry();
            e.pkg = ai.packageName;
            e.label = String.valueOf(pm.getApplicationLabel(ai));
            e.currentMode = aom.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, ai.uid, ai.packageName);
            out.add(e);
        }
        Collections.sort(out, new Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) { return a.label.compareTo(b.label); }
        });
        return out;
    }

    public static int currentMode(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            AppOpsManager aom = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
            return aom.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, ai.uid, pkg);
        } catch (Exception e) {
            return AppOpsManager.MODE_DEFAULT;
        }
    }

    public static boolean myUidUnused() { return Process.myUid() > 0; }
}

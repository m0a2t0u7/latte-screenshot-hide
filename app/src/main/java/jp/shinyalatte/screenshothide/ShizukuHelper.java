package jp.shinyalatte.screenshothide;

import android.content.ComponentName;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;

import rikka.shizuku.Shizuku;

public final class ShizukuHelper {

    public interface Callback {
        void onReady(IShellService service);
        void onUnavailable(String reason);
    }

    private static IShellService service;
    private static boolean binding = false;
    private static Callback pending;

    private static final Shizuku.UserServiceArgs ARGS =
            new Shizuku.UserServiceArgs(new ComponentName(
                    "jp.shinyalatte.screenshothide",
                    ShellService.class.getName()))
                    .daemon(false)
                    .processNameSuffix("shell")
                    .debuggable(false)
                    .version(BuildConfig.VERSION_CODE);

    private static final ServiceConnection CONN = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            binding = false;
            if (binder != null && binder.pingBinder()) {
                service = IShellService.Stub.asInterface(binder);
                if (pending != null) pending.onReady(service);
            } else if (pending != null) {
                pending.onUnavailable("Shizukuサービスに接続できませんでした");
            }
            pending = null;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            binding = false;
            service = null;
        }
    };

    private ShizukuHelper() {}

    public static boolean isBinderAlive() {
        try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
    }

    public static boolean hasPermission() {
        try {
            return isBinderAlive()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) { return false; }
    }

    public static IShellService getService() { return service; }

    /** Bind the user service if binder+permission are ready; otherwise report unavailable. */
    public static void ensureBound(Callback cb) {
        if (service != null) { cb.onReady(service); return; }
        if (!isBinderAlive()) { cb.onUnavailable("Shizukuが起動していません"); return; }
        if (!hasPermission()) { cb.onUnavailable("Shizukuの許可がありません"); return; }
        if (binding) { pending = cb; return; }
        binding = true;
        pending = cb;
        try {
            Shizuku.bindUserService(ARGS, CONN);
        } catch (Throwable t) {
            binding = false;
            pending = null;
            cb.onUnavailable("Shizuku接続エラー: " + t.getMessage());
        }
    }

    public static String modeToAppopsValue(int mode) {
        switch (mode) {
            case 0: return "allow";   // MODE_ALLOWED
            case 1: return "ignore";  // MODE_IGNORED
            default: return "default"; // MODE_DEFAULT / MODE_ERRORED -> default
        }
    }

    public static String setOverlayCommand(String pkg, String value) {
        return "appops set --uid " + pkg + " SYSTEM_ALERT_WINDOW " + value;
    }
}

package jp.shinyalatte.screenshothide;

import android.content.Context;
import android.os.RemoteException;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Shizuku UserService: runs in the Shizuku (shell/root) process. */
public class ShellService extends IShellService.Stub {

    public ShellService() {}

    public ShellService(Context context) {}

    @Override
    public String exec(String command) throws RemoteException {
        StringBuilder out = new StringBuilder();
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"sh", "-c", command});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) out.append(line).append('\n');
            BufferedReader e = new BufferedReader(new InputStreamReader(p.getErrorStream()));
            while ((line = e.readLine()) != null) out.append(line).append('\n');
            int code = p.waitFor();
            out.append("exit=").append(code);
        } catch (Exception ex) {
            out.append("error=").append(ex.getMessage());
        }
        return out.toString();
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}

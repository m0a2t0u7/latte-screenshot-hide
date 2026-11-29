package jp.shinyalatte.screenshothide;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity implements Shizuku.OnRequestPermissionResultListener {

    private static final int REQ_SHIZUKU = 100;

    private int bg, fg, accent, cardBg;
    private TextView statusText;
    private TextView sessionText;
    private LinearLayout appListBox;
    private EditText durationEdit;
    private RadioGroup unitGroup;
    private final Set<String> selected = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        boolean dark = Prefs.isDark(this);
        setTheme(dark ? R.style.AppThemeDark : R.style.AppThemeLight);
        super.onCreate(savedInstanceState);

        bg = dark ? Color.rgb(18, 18, 18) : Color.WHITE;
        fg = dark ? Color.rgb(242, 242, 242) : Color.rgb(26, 26, 26);
        accent = dark ? Color.rgb(144, 202, 249) : Color.rgb(21, 101, 192);
        cardBg = dark ? Color.rgb(30, 30, 30) : Color.rgb(245, 247, 250);

        selected.addAll(Prefs.selectedPackages(this));

        // Recovery on (re)launch: expired session -> restore via service.
        if (Prefs.isActive(this) && System.currentTimeMillis() >= Prefs.endTimeMillis(this)) {
            Intent i = new Intent(this, HideService.class);
            i.setAction(HideService.ACTION_RESUME);
            startForegroundService(i);
        }

        buildUi(dark);
        refreshStatus();
        loadAppList();
        Shizuku.addRequestPermissionResultListener(this);
        // Pre-bind Shizuku user service so a later start is fast.
        if (ShizukuHelper.hasPermission()) {
            ShizukuHelper.ensureBound(new ShizukuHelper.Callback() {
                @Override public void onReady(IShellService s) { refreshStatus(); }
                @Override public void onUnavailable(String r) {}
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        refreshSessionText();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(this);
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionResult(int requestCode, int grantResult) {
        if (requestCode == REQ_SHIZUKU) {
            Toast.makeText(this,
                    grantResult == PackageManager.PERMISSION_GRANTED
                            ? "Shizukuを許可しました" : "Shizukuは許可されませんでした",
                    Toast.LENGTH_SHORT).show();
            refreshStatus();
        }
    }

    // ---------------- UI ----------------

    private TextView text(String s, float size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(fg);
        t.setPadding(0, 8, 0, 8);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(fg);
        b.setPadding(8, 10, 8, 10);
        return b;
    }

    private void buildUi(final boolean dark) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(36, 28, 36, 28);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        body.addView(text("スクショ前に隠す", 22));
        body.addView(text("スクショに写り込む浮いたボタンやバーを、撮影前に一時的に隠します。時間が来ると自動で戻ります。", 14));

        statusText = text("", 14);
        statusText.setBackgroundColor(cardBg);
        statusText.setPadding(20, 16, 20, 16);
        body.addView(statusText);

        Button shizukuBtn = button("Shizukuの許可を求める");
        shizukuBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!ShizukuHelper.isBinderAlive()) {
                    Toast.makeText(MainActivity.this, "Shizukuが起動していません。Shizukuアプリで起動してから押してください", Toast.LENGTH_LONG).show();
                    return;
                }
                try { Shizuku.requestPermission(REQ_SHIZUKU); }
                catch (Exception e) { Toast.makeText(MainActivity.this, "Shizuku許可エラー: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
            }
        });
        body.addView(shizukuBtn);

        Button overlayPermBtn = button("このアプリの「他のアプリの上に表示」を許可する");
        overlayPermBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            }
        });
        body.addView(overlayPermBtn);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Button notifBtn = button("通知を許可する（カウントダウン表示に必要）");
            notifBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                }
            });
            body.addView(notifBtn);
        }

        // Theme (first launch is light; choice is saved)
        body.addView(text("■ 表示", 16));
        RadioGroup themeGroup = new RadioGroup(this);
        themeGroup.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton light = new RadioButton(this);
        light.setId(View.generateViewId());
        light.setText("ライト");
        light.setTextColor(fg);
        RadioButton darkBtn = new RadioButton(this);
        darkBtn.setId(View.generateViewId());
        darkBtn.setText("ダーク");
        darkBtn.setTextColor(fg);
        themeGroup.addView(light);
        themeGroup.addView(darkBtn);
        if (dark) darkBtn.setChecked(true); else light.setChecked(true);
        themeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup g, int id) {
                boolean d = id == darkBtn.getId();
                if (d != Prefs.isDark(MainActivity.this)) {
                    Prefs.setDark(MainActivity.this, d);
                    recreate();
                }
            }
        });
        body.addView(themeGroup);

        // Trigger toggle
        final CheckBox triggerBox = new CheckBox(this);
        triggerBox.setText("浮いたトリガーボタン（隠す）を表示する");
        triggerBox.setTextColor(fg);
        triggerBox.setChecked(Prefs.triggerEnabled(this));
        triggerBox.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = triggerBox.isChecked();
                Prefs.setTriggerEnabled(MainActivity.this, on);
                if (on) startService(new Intent(MainActivity.this, OverlayTriggerService.class));
                else stopService(new Intent(MainActivity.this, OverlayTriggerService.class));
            }
        });
        body.addView(triggerBox);
        if (Prefs.triggerEnabled(this)) {
            startService(new Intent(this, OverlayTriggerService.class));
        }

        // Duration
        body.addView(text("■ 隠す時間", 16));
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] presets = {30, 60, 180, 300, 600};
        String[] labels = {"30秒", "1分", "3分", "5分", "10分"};
        for (int i = 0; i < presets.length; i++) {
            final int sec = presets[i];
            Button pb = button(labels[i]);
            pb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    durationEdit.setText(String.valueOf(sec));
                    unitGroup.check(unitGroup.getChildAt(0).getId());
                    Prefs.setDurationSeconds(MainActivity.this, sec);
                }
            });
            presetRow.addView(pb);
        }
        body.addView(presetRow);

        LinearLayout durRow = new LinearLayout(this);
        durRow.setOrientation(LinearLayout.HORIZONTAL);
        durationEdit = new EditText(this);
        durationEdit.setText(String.valueOf(Prefs.durationSeconds(this)));
        durationEdit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        durationEdit.setTextColor(fg);
        durRow.addView(durationEdit, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        unitGroup = new RadioGroup(this);
        unitGroup.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton secBtn = new RadioButton(this);
        secBtn.setId(View.generateViewId());
        secBtn.setText("秒");
        secBtn.setTextColor(fg);
        RadioButton minBtn = new RadioButton(this);
        minBtn.setId(View.generateViewId());
        minBtn.setText("分");
        minBtn.setTextColor(fg);
        unitGroup.addView(secBtn);
        unitGroup.addView(minBtn);
        secBtn.setChecked(true);
        durRow.addView(unitGroup);
        body.addView(durRow);
        body.addView(text("自由入力：数字と単位（秒／分）を組み合わせられます。開始時に保存されます。", 12));

        // Target apps
        body.addView(text("■ 隠す対象のアプリ", 16));
        body.addView(text("「他のアプリの上に表示」ができるアプリの一覧です。隠したいものにチェックを入れてください。", 12));
        appListBox = new LinearLayout(this);
        appListBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(appListBox);

        Button manualBtn = button("選択したアプリの設定画面を開く（手動モード用）");
        manualBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                saveSelected();
                if (selected.isEmpty()) {
                    Toast.makeText(MainActivity.this, "先に対象を選んでください", Toast.LENGTH_SHORT).show();
                    return;
                }
                String first = selected.iterator().next();
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + first));
                startActivity(i);
                Toast.makeText(MainActivity.this, "オフにしたら戻って、他のアプリも同じボタンで順に開いてください", Toast.LENGTH_LONG).show();
            }
        });
        body.addView(manualBtn);

        sessionText = text("", 14);
        body.addView(sessionText);

        TextView version = text("バージョン " + BuildConfig.VERSION_NAME, 13);
        version.setGravity(Gravity.CENTER);
        body.addView(version);
        body.addView(text("Shizukuがある場合は自動で隠して自動で戻します。無い場合は、手動でオフにし、終了時刻に通知でお知らせします。", 12));

        // Bottom action bar (thumb-friendly)
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setBackgroundColor(cardBg);
        bottom.setPadding(24, 16, 24, 24);
        Button restoreBtn = button("今すぐ戻す");
        restoreBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, HideService.class);
                i.setAction(HideService.ACTION_RESTORE);
                startForegroundService(i);
            }
        });
        bottom.addView(restoreBtn);
        Button startBtn = new Button(this);
        startBtn.setText("隠すを開始");
        startBtn.setTextColor(Color.WHITE);
        startBtn.setBackgroundColor(accent);
        startBtn.setTextSize(17);
        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startHide(); }
        });
        bottom.addView(startBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bottom);

        setContentView(root);
    }

    private int readDurationSeconds() {
        int v = 60;
        try { v = Integer.parseInt(durationEdit.getText().toString().trim()); }
        catch (Exception ignored) {}
        boolean minutes = unitGroup.getCheckedRadioButtonId()
                == ((RadioButton) unitGroup.getChildAt(1)).getId();
        if (minutes) v = v * 60;
        return Math.max(5, Math.min(v, 3600));
    }

    private void startHide() {
        Prefs.setDurationSeconds(this, readDurationSeconds());
        saveSelected();
        Intent i = new Intent(this, HideService.class);
        i.setAction(HideService.ACTION_START);
        startForegroundService(i);
        Toast.makeText(this, "隠し中です。スクショを撮ってください", Toast.LENGTH_SHORT).show();
        refreshSessionText();
    }

    private void saveSelected() {
        Prefs.setSelectedPackages(this, selected);
    }

    private void refreshStatus() {
        if (statusText == null) return;
        String shizuku;
        if (!ShizukuHelper.isBinderAlive()) shizuku = "未起動（手動モードで動きます）";
        else if (ShizukuHelper.hasPermission()) shizuku = "接続済み・許可あり（自動モード）";
        else shizuku = "起動中・許可なし（下のボタンで許可してください）";
        String overlay = Settings.canDrawOverlays(this) ? "許可あり" : "未許可（トリガーボタンは出ません）";
        statusText.setText("Shizuku: " + shizuku + "\nこのアプリの上に表示: " + overlay);
    }

    private void refreshSessionText() {
        if (sessionText == null) return;
        if (Prefs.isActive(this)) {
            long remain = (Prefs.endTimeMillis(this) - System.currentTimeMillis()) / 1000;
            sessionText.setText("状態：隠し中（残り約 " + Math.max(0, remain) + " 秒）"
                    + (Prefs.shizukuApplied(this) ? "／Shizukuで自動" : "／手動モード"));
        } else {
            sessionText.setText("状態：表示中（隠していません）");
        }
    }

    private void loadAppList() {
        new Thread(new Runnable() {
            @Override public void run() {
                final List<OverlayApps.Entry> entries = OverlayApps.list(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        appListBox.removeAllViews();
                        if (entries.isEmpty()) {
                            appListBox.addView(text("対象にできるアプリが見つかりませんでした", 13));
                            return;
                        }
                        for (final OverlayApps.Entry e : entries) {
                            CheckBox cb = new CheckBox(MainActivity.this);
                            cb.setText(e.label + "（" + e.pkg + "）");
                            cb.setTextColor(fg);
                            cb.setTextSize(13);
                            cb.setChecked(selected.contains(e.pkg));
                            cb.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    if (((CheckBox) v).isChecked()) selected.add(e.pkg);
                                    else selected.remove(e.pkg);
                                    saveSelected();
                                }
                            });
                            appListBox.addView(cb);
                        }
                    }
                });
            }
        }).start();
    }
}

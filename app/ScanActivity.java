package local.scantimer;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.widget.Toast;

public final class ScanActivity extends Activity {
    private static final int START_TIMER = 2;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0);
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0);
        }
        if (state != null) {
            return;
        }
        if (!isReturning() && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            return;
        }
        launch();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (results.length == 0 || results[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "允许通知后可从通知栏打开还车", Toast.LENGTH_LONG).show();
        }
        launch();
    }

    private boolean isReturning() {
        return ReturnNotification.OPEN_RETURN.equals(getIntent().getAction())
                || ReturnNotification.isPending(this);
    }

    private void launch() {
        if (!isReturning()) {
            startSystemTimer();
            return;
        }
        Intent target = returnIntent();
        if (target == null) {
            Toast.makeText(this, "请先配置美团骑行快捷方式", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        open(target, true);
    }

    private void open(Intent target, boolean returning) {
        try {
            startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION));
            if (returning) {
                ReturnNotification.clear(this);
            } else {
                ReturnNotification.recordRide(this);
            }
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, "无法打开微信入口", Toast.LENGTH_LONG).show();
        }
        finish();
    }

    private void startSystemTimer() {
        Intent timer = new Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, 50 * 60)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "记得还单车！")
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try {
            startActivityForResult(timer, START_TIMER);
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, "无法启动系统倒计时，请在时钟里手动设置", Toast.LENGTH_LONG).show();
            open(scanIntent(), false);
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == START_TIMER) {
            open(scanIntent(), false);
        }
    }

    private Intent scanIntent() {
        return new Intent("com.tencent.mm.action.BIZSHORTCUT")
                .setClassName("com.tencent.mm", "com.tencent.mm.ui.LauncherUI")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("LauncherUI.From.Scaner.Shortcut", true);
    }

    private Intent returnIntent() {
        SharedPreferences shortcut = getSharedPreferences(ConfigureRideActivity.PREFERENCES, MODE_PRIVATE);
        Intent intent = new Intent("com.tencent.mm.action.WX_SHORTCUT")
                .setPackage("com.tencent.mm")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        for (String field : ConfigureRideActivity.TEXT_FIELDS) {
            String value = shortcut.getString(field, null);
            if (value == null) {
                return null;
            }
            intent.putExtra(field, value);
        }
        return intent.putExtra("type", shortcut.getInt("type", 1))
                .putExtra("ext_info_1", shortcut.getInt("ext_info_1", 0));
    }
}

package local.scantimer;


import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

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
        launch();
    }

    private boolean isReturning() {
        return ReturnNotification.isPending(this);
    }

    private void launch() {
        if (!isReturning()) {
            if (ReturnNotification.OPEN_RETURN.equals(getIntent().getAction())) {
                finish();
                return;
            }
            startSystemTimer();
            return;
        }
        open(returnIntent(), true);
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
            if (returning) {
                ReturnNotification.clear(this);
                Toast.makeText(this, "未能打开美团，请在微信「美团骑行」确认还车", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "无法打开微信入口", Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }

    private void startSystemTimer() {
        Intent timer = new Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, SetupActivity.minutes(this) * 60)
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

    static Intent returnIntent() {
        return new Intent(Intent.ACTION_VIEW, Uri.parse("imeituan://www.meituan.com/bike/home"))
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage("com.sankuai.meituan")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}

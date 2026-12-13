package local.scantimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;

public final class ReturnNotification extends BroadcastReceiver {
    static final String OPEN_RETURN = "local.scantimer.OPEN_RETURN";
    static final String CHANNEL = "return_shortcut";
    private static final int ID = 52;

    static boolean quickReturn(Context context) {
        return state(context).getBoolean("quickReturn", true);
    }

    static void setQuickReturn(Context context, boolean enabled) {
        state(context).edit().putBoolean("quickReturn", enabled).apply();
        if (!enabled) clear(context);
    }

    static boolean isPending(Context context) {
        return quickReturn(context) && state(context).getLong("deadline", 0) != 0;
    }

    static void recordRide(Context context) {
        if (!quickReturn(context)) return;
        state(context).edit().putLong("deadline", 1).apply();
        show(context);
    }

    static void clear(Context context) {
        state(context).edit().remove("deadline").apply();
        context.getSystemService(NotificationManager.class).cancel(ID);
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (isPending(context)) {
            show(context);
        }
    }

    private static SharedPreferences state(Context context) {
        return context.getSharedPreferences("ride_timer", Context.MODE_PRIVATE);
    }

    static void restoreIfMissing(Context context) {
        if (!isPending(context)) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (!nm.areNotificationsEnabled()) return;
        for (android.service.notification.StatusBarNotification item : nm.getActiveNotifications()) {
            if (item.getId() == ID) return;
        }
        show(context);
    }

    private static void show(Context context) {
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        if (!notifications.areNotificationsEnabled()) {
            return;
        }
        notifications.cancel(50);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "通知栏还车入口", NotificationManager.IMPORTANCE_LOW));
            builder = new Notification.Builder(context, CHANNEL);
        } else {
            builder = new Notification.Builder(context).setPriority(Notification.PRIORITY_LOW);
        }
        Intent open = new Intent(context, ScanActivity.class).setAction(OPEN_RETURN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        PendingIntent shortcut = PendingIntent.getActivity(context, 1, open, PendingIntent.FLAG_IMMUTABLE);
        Drawable drawing = context.getDrawable(R.drawable.bike_notification);
        Bitmap icon = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        drawing.setBounds(0, 0, icon.getWidth(), icon.getHeight());
        drawing.draw(new Canvas(icon));
        notifications.notify(ID, builder.setSmallIcon(Icon.createWithBitmap(icon))
                .setContentTitle("还车")
                .setContentText("打开"+RideRoute.DEST+"，确认还车")
                .setContentIntent(shortcut)
                .setOngoing(true)
                .setShowWhen(false)
                .build());
    }
}

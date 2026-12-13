package local.scantimer;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/** Keeps a user-initiated check runnable while WeChat is in front. Never restarts a request. */
public final class GkdCheckService extends Service {
    private static final int ACTIVE=53, RESULT=54;
    private static final String CHANNEL="ride_checks";
    // Only accessed on the main thread. An intent alone cannot recreate a click after process death.
    private static GkdClient pending;

    static void submit(Context context,GkdClient check){
        pending=check;
        Intent intent=new Intent(context,GkdCheckService.class).putExtra("check",check.id);
        try{
            if(Build.VERSION.SDK_INT>=26)context.startForegroundService(intent);
            else context.startService(intent);
        }catch(RuntimeException denied){
            pending=null;
            check.unavailable();
        }
    }

    private static Notification.Builder notification(Context c){
        Notification.Builder b;
        if(Build.VERSION.SDK_INT>=26){
            c.getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL,"骑行页检测",NotificationManager.IMPORTANCE_LOW));
            b=new Notification.Builder(c,CHANNEL);
        }else b=new Notification.Builder(c);
        PendingIntent settings=PendingIntent.getActivity(c,2,new Intent(c,SetupActivity.class),PendingIntent.FLAG_IMMUTABLE);
        return b.setSmallIcon(R.drawable.bike_notification).setContentIntent(settings).setOnlyAlertOnce(true);
    }

    static void report(Context c,String text){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm.areNotificationsEnabled())nm.notify(RESULT,notification(c).setContentTitle("骑行页只读检测")
            .setContentText(text).setAutoCancel(true).build());
    }

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        GkdClient check=pending;
        if(check==null || intent==null || intent.getIntExtra("check",-1)!=check.id){
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        pending=null;
        try{
            if(check.probe)getSystemService(NotificationManager.class).cancel(RESULT);
            startForeground(ACTIVE,notification(this).setOngoing(true)
                .setContentTitle(check.probe?"正在只读检测，不会点击":"正在核对还车按钮")
                .setContentText("最多等待 "+(GkdClient.WINDOW_MS/1000.0)+" 秒").build());
        }catch(RuntimeException denied){
            check.unavailable();
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        check.launch(()->stopSelf(startId));
        return START_NOT_STICKY;
    }
    @Override public void onTimeout(int startId){stopSelf(startId);}
    @Override public IBinder onBind(Intent intent){return null;}
}

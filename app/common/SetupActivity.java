package local.scantimer;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.widget.*;

public final class SetupActivity extends Activity {
    private static final int INK=0xff132f3a, GREEN=0xff006957, MUTED=0xff465e68;
    private LinearLayout root, box;
    private SharedPreferences prefs;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void card(){
        box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(10),dp(18),dp(16));
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xffffffff);
        bg.setCornerRadius(dp(18));
        box.setBackground(bg);
        root.addView(box);
        ((LinearLayout.LayoutParams)box.getLayoutParams()).topMargin=dp(12);
    }
    void label(String s,int size,int color){
        TextView v=new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        if(size>=18) v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        v.setPadding(0,dp(6),0,dp(4));
        v.setLineSpacing(dp(3),1);
        box.addView(v);
    }
    void button(String title,boolean primary,Runnable action){
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setText(title);
        b.setTextSize(16);
        b.setTextColor(primary?0xffffffff:GREEN);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?GREEN:0xffe3f4ef));
        b.setOnClickListener(v->{
            try {action.run();}
            catch(RuntimeException e){hint("系统未提供此入口，请按页面说明手动设置");}
        });
        box.addView(b);
    }
    private void hint(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("setup",0);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfff0f5f6);
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(22),dp(18),dp(32));
        scroll.addView(root);
        setContentView(scroll);
        if(ReturnNotification.quickReturn(this) && Build.VERSION.SDK_INT>=33 && !prefs.getBoolean("asked",false)
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            notifications();
        }
    }
    @Override public void onResume(){super.onResume();render();}
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        render();
    }
    static int minutes(Context context){
        return context.getSharedPreferences("setup",0).getInt("minutes",50);
    }
    private void editMinutes(){
        EditText input=new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(minutes(this)));
        input.selectAll();
        FrameLayout wrap=new FrameLayout(this);
        wrap.setPadding(dp(20),0,dp(20),0);
        wrap.addView(input);
        AlertDialog dialog=new AlertDialog.Builder(this)
                .setTitle("倒计时时长（分钟）")
                .setMessage("可设置 1～1439 分钟，下次骑车时生效。")
                .setView(wrap).setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            int n;
            try { n=Integer.parseInt(input.getText().toString()); }
            catch(NumberFormatException e){ n=0; }
            if(n<1 || n>1439){input.setError("请输入 1～1439 的整数");return;}
            prefs.edit().putInt("minutes",n).apply();
            dialog.dismiss();
            render();
        });
        input.requestFocus();
        dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }
    void render(){
        ReturnNotification.restoreIfMissing(this);
        root.removeAllViews();
        box=root;
        boolean quick=ReturnNotification.quickReturn(this);
        String warning=RideRoute.warning(this,quick);
        boolean clock=new Intent(AlarmClock.ACTION_SET_TIMER).resolveActivity(getPackageManager())!=null;
        NotificationManager nm=getSystemService(NotificationManager.class);
        NotificationChannel ch=Build.VERSION.SDK_INT>=26?nm.getNotificationChannel(ReturnNotification.CHANNEL):null;
        boolean enabled=nm.areNotificationsEnabled() && (ch==null || ch.getImportance()!=0);
        label("骑车 / 还车"+RideRoute.SUFFIX+"",28,INK);
        card();
        Button duration=new Button(this);
        duration.setText("倒计时时长　　"+minutes(this)+" 分钟　›");
        duration.setTextColor(GREEN);
        duration.setTextSize(17);
        duration.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffe3f4ef));
        duration.setOnClickListener(v->editMinutes());
        box.addView(duration);
        Switch toggle=new Switch(this);
        toggle.setText("快捷还车");
        toggle.setTextColor(INK);
        toggle.setTextSize(17);
        toggle.setMinHeight(dp(48));
        toggle.setChecked(quick);
        toggle.setOnCheckedChangeListener((v,on)->{
            ReturnNotification.setQuickReturn(this,on);
            render();
        });
        box.addView(toggle);
        label(quick?"扫码后再点快捷方式，打开"+RideRoute.DEST+"。":"每次点击都打开"+RideRoute.SCAN+"并计时，不显示还车通知。",14,MUTED);
        RideRoute.settings(this,box,quick);
        if(warning!=null || !clock){
            card();
            if(warning!=null) label(warning,15,MUTED);
            if(!clock) label("未检测到计时入口，请检查系统时钟。",15,MUTED);
        }
        card();
        label("添加快捷方式",18,INK);
        label("任选一种，也可以两个都加。",15,MUTED);

        if(Build.VERSION.SDK_INT>=26 && getSystemService(ShortcutManager.class).isRequestPinShortcutSupported())
            button("添加「"+RideRoute.NAME+"」到桌面",true,this::pin);
        else label("当前桌面不支持添加，请使用控制中心磁贴。",15,MUTED);
        android.view.View divider=new android.view.View(this);
        divider.setBackgroundColor(0xffdce7e8);
        LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(-1,dp(1));
        line.setMargins(0,dp(12),0,dp(10));
        box.addView(divider,line);
        label("添加到控制中心",16,GREEN);
        label("下拉控制中心，点「自定义」或「编辑」。长按下方的「骑车 / 还车"+RideRoute.SUFFIX+"」磁贴，拖到上方常用区，点「完成」。",15,MUTED);
        card();
        label("怎么用",18,INK);
        label("点桌面「"+RideRoute.NAME+"」或控制中心「骑车"+RideRoute.SUFFIX+"」，打开"+RideRoute.SCAN+"，同时启动 "+minutes(this)+" 分钟倒计时。",15,MUTED);
        if(!quick) return;
        label("到达后",16,GREEN);
        label("磁贴已变为「还车"+RideRoute.SUFFIX+"」。点它或再点桌面「"+RideRoute.NAME+"」，打开"+RideRoute.DEST+"，确认还车。",15,MUTED);
        if(enabled){
            label("也可以点通知栏的「还车」打开"+RideRoute.DEST+"。",14,MUTED);
        } else {
            button("开启通知栏还车入口（可选）",false,this::notifications);
        }
    }
    private void notifications(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0
                && (!prefs.getBoolean("asked",false)||shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))){
            prefs.edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);
        } else if(Build.VERSION.SDK_INT>=26){
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        } else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
    }
    private void pin(){
        ShortcutInfo info=new ShortcutInfo.Builder(this,"ride_toggle")
                .setShortLabel(RideRoute.NAME).setIcon(Icon.createWithResource(this,R.drawable.bike_app))
                .setIntent(RideRoute.entry(this).setAction(Intent.ACTION_VIEW)).build();
        if(!getSystemService(ShortcutManager.class).requestPinShortcut(info,null))
            hint("请允许本应用创建桌面快捷方式，或使用控制中心磁贴");
    }
}

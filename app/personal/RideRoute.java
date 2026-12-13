package local.scantimer;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

final class RideRoute {
    static final String SCAN="微信扫一扫", DEST="微信「美团骑行」", NAME="骑还车 Pro", SUFFIX=" Pro";
    static String warning(Context c,boolean quick){
        if(c.getPackageManager().getLaunchIntentForPackage("com.tencent.mm")==null) return "请先安装微信";
        return quick && back(c)==null ? "请先添加微信美团骑行快捷方式，并用个人版脚本配置还车入口。" : null;
    }
    static Intent scan() {
        return new Intent("com.tencent.mm.action.BIZSHORTCUT")
                .setClassName("com.tencent.mm", "com.tencent.mm.ui.LauncherUI")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("LauncherUI.From.Scaner.Shortcut", true);
    }

    static Intent back(Context c) {
        SharedPreferences shortcut = c.getSharedPreferences(ConfigureRideActivity.PREFERENCES, Context.MODE_PRIVATE);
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
    static boolean automatic(Context c){
        return c.getSharedPreferences("setup",0).getBoolean("httpReturn",false);
    }
    private static String key(Context c){
        SharedPreferences p=c.getSharedPreferences("setup",0);
        String k=p.getString("entry",null);
        if(k==null){
            k=java.util.UUID.randomUUID().toString();
            p.edit().putString("entry",k).apply();
        }
        return k;
    }
    static Intent entry(Context c){
        return new Intent(c,ScanActivity.class).putExtra("entry",key(c));
    }
    static void afterLaunch(android.app.Activity a,boolean returning){
        GkdClient.cancel();
        if(!returning || !automatic(a)) return;
        if(key(a).equals(a.getIntent().getStringExtra("entry"))){
            GkdClient.start(a);
        } else android.widget.Toast.makeText(a,"自动还车未启动，请手动还车",1).show();
    }
    static void settings(SetupActivity a,android.widget.LinearLayout box,boolean quick){
        if(!quick){
            a.getSharedPreferences("setup",0).edit().putBoolean("httpReturn",false).apply();
            GkdClient.cancel();
            return;
        }
        android.widget.Switch toggle=new android.widget.Switch(a);
        toggle.setText("自动还车 · GKD");
        toggle.setTextSize(17);
        toggle.setTextColor(0xff132f3a);
        toggle.setMinHeight((int)(48*a.getResources().getDisplayMetrics().density));
        toggle.setChecked(automatic(a));
        box.addView(toggle);
        toggle.setOnCheckedChangeListener((v,on)->{
            if(!on){
                GkdClient.cancel();
                a.getSharedPreferences("setup",0).edit().putBoolean("httpReturn",false).apply();
                a.render();
                return;
            }
            new android.app.AlertDialog.Builder(a).setTitle("开启自动还车？")
                .setMessage("停车后再点还车。Pro 将在 "+(GkdClient.WINDOW_MS/1000.0)+" 秒内通过本机 GKD 查找并点击一次还车，可能直接关锁。跳广告由 GKD 规则处理。请核实结果。")
                .setNegativeButton("取消",(d,i)->a.render()).setOnCancelListener(d->a.render())
                .setPositiveButton("开启",(d,i)->{
                    a.getSharedPreferences("setup",0).edit().putBoolean("httpReturn",true).apply();
                    if(android.os.Build.VERSION.SDK_INT>=26){
                        android.content.pm.ShortcutManager sm=a.getSystemService(android.content.pm.ShortcutManager.class);
                        try {
                            if(!sm.getPinnedShortcuts().isEmpty())
                                sm.updateShortcuts(java.util.Collections.singletonList(new android.content.pm.ShortcutInfo.Builder(a,"ride_toggle")
                                  .setIntent(entry(a).setAction(Intent.ACTION_VIEW)).build()));
                        } catch(RuntimeException ignored){}
                    }
                    a.render();
                }).show();
        });
        a.label("需要 GKD 无障碍和 HTTP 服务（8888）。请仅在可信网络使用。",14,0xff465e68);
        a.button("测试 GKD 联动",false,()->GkdClient.demo(a));
        String last=a.getSharedPreferences("setup",0).getString("lastGkd",null);
        if(toggle.isChecked() && last!=null)a.label("上次自动还车 · "+last,14,0xff465e68);
        a.button("打开微信检测骑行页（只读）",false,()->GkdClient.inspect(a));
        String probe=a.getSharedPreferences("setup",0).getString("probeGkd",null);
        if(probe!=null)a.label("上次检测 · "+probe,14,0xff465e68);
    }
}

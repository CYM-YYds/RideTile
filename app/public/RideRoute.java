package local.scantimer;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

final class RideRoute {
    static final String SCAN="美团单车扫码页", DEST="美团单车", NAME="骑还车", SUFFIX="";
    static String warning(Context c,boolean quick){
        return scan().resolveActivity(c.getPackageManager())==null ? "请安装或更新美团 App。" : null;
    }
    static Intent scan(){ return page("scan"); }
    static Intent back(Context c){ return page("home"); }
    private static Intent page(String path){
        return new Intent(Intent.ACTION_VIEW, Uri.parse("imeituan://www.meituan.com/bike/"+path))
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage("com.sankuai.meituan")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    static Intent entry(Context c){ return new Intent(c,ScanActivity.class); }
    static void afterLaunch(android.app.Activity a,boolean returning){}
    static void settings(SetupActivity a,android.widget.LinearLayout box,boolean quick){}
}

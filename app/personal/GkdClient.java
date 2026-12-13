package local.scantimer;

import android.app.*;
import android.content.Context;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONObject;

final class GkdClient {
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static final AtomicInteger epoch=new AtomicInteger();
    private static final String WX=" <<n [id^='com.tencent.mm:id/']";
    // WeChat changes the component prefix between builds of the mini program.
    private static final String PANEL=" <<n [id$='--riding-bottom-panel'] >n TextView[text='骑行时长'][visibleToUser=true]"+WX;
    private static final String BUTTON="@TextView[text='还车'][visibleToUser=true][width>450][height>50]"+PANEL;
    // Inline ads also have an 广告 label. Block on the visible skip control, including its accessibility description.
    private static final String BLOCK="[visibleToUser=true][text*='跳过' || text*='跳過' || desc*='跳过' || desc*='跳過' || text*='调度费' || text*='拍照还车' || text*='确认还车' || text*='立即支付' || text*='继续骑行' || text*='无法还车' || text*='禁止还车']";
    private static final String DEMO="!("+BLOCK+" <<n [parent=null]) && (@Button[text='模拟还车 · Pro 测试'] <<n [id='android:id/content'] <<n [parent=null])";
    // Evaluate both branches at the window root. The last branch returns the marked button.
    // The actual click repeats this check, including the absence of blocking dialogs.
    private static final String SAFE_BUTTON="!("+BLOCK+" <<n [parent=null]) && ("+BUTTON+" <<n [parent=null])";
    final int id=epoch.incrementAndGet();
    // OriginOS can freeze even a short foreground service ~6 s after switching to WeChat.
    static final int WINDOW_MS=RideCheckWindow.WINDOW_MS;
    private final long started=SystemClock.elapsedRealtime();
    private final long end=started+WINDOW_MS;
    private final Context app;
    private final boolean test;
    final boolean probe;
    private int replies,errors,busy,hits;
    private String failure="";
    static void inspect(Activity a){
        android.content.Intent target=RideRoute.back(a);
        GkdClient client=new GkdClient(a,false,true);
        if(target==null){client.message("请先配置微信还车入口");return;}
        try{a.startActivity(target);GkdCheckService.submit(a,client);}
        catch(android.content.ActivityNotFoundException | SecurityException e){client.message("无法打开微信");}
    }
    private GkdClient(Context c,boolean demo,boolean probe){app=c.getApplicationContext();test=demo;this.probe=probe;}
    static void cancel(){epoch.incrementAndGet();}
    static void start(Context c){GkdCheckService.submit(c,new GkdClient(c,false,false));}
    void unavailable(){message(probe?"系统未允许后台检测":"系统未允许自动点击，请手动还车");}
    void launch(Runnable done){
        new Thread(()->{try{run();}finally{done.run();}},"RideTile-GKD").start();
    }
    private boolean live(){
        return id==epoch.get() && SystemClock.elapsedRealtime()<end
            && !app.getSystemService(KeyguardManager.class).isKeyguardLocked()
            && app.getSystemService(PowerManager.class).isInteractive()
            && (probe || test || (RideRoute.automatic(app) && ReturnNotification.quickReturn(app)));
    }
    private static final class EngineBusy extends IOException {}
    private boolean request(String selector,boolean click) throws Exception {
        if(click && probe)throw new IllegalStateException();
        if(!live()) throw new InterruptedIOException();
        HttpURLConnection conn=(HttpURLConnection)new URL("http://127.0.0.1:8888/api/execSelector").openConnection(Proxy.NO_PROXY);
        try{
            conn.setRequestMethod("POST");
            conn.setConnectTimeout((int)Math.max(1,Math.min(450,end-SystemClock.elapsedRealtime())));
            conn.setReadTimeout((int)Math.max(1,Math.min(900,end-SystemClock.elapsedRealtime())));
            conn.setInstanceFollowRedirects(false);
            conn.setUseCaches(false);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type","application/json");
            byte[] body=new JSONObject().put("selector",selector).put("action",click?"clickCenter":"none")
                .toString().getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(body.length);
            try(OutputStream out=conn.getOutputStream()){
                if(!live())throw new InterruptedIOException();
                out.write(body);
            }
            int status=conn.getResponseCode();
            InputStream in=status>=400?conn.getErrorStream():conn.getInputStream();
            if(in==null) throw new IOException();
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            try(InputStream stream=in){
                byte[] buf=new byte[1024];
                int n;
                while((n=stream.read(buf))!=-1){
                    bytes.write(buf,0,n);
                    if(bytes.size()>16384)throw new IOException();
                }
            }
            JSONObject reply=new JSONObject(bytes.toString("UTF-8"));
            String code=reply.optString("code");
            if("TARGET_NODE_NOT_FOUND".equals(code)){replies++;return false;}
            if("INTERNAL_ERROR".equals(code) && !reply.has("result") && reply.optString("stackTrace").startsWith("java.lang.IllegalStateException: Matching engine is busy\n")){
                busy++;
                throw new EngineBusy();
            }
            if("ACCESSIBILITY_UNAVAILABLE".equals(code) || "INVALID_SELECTOR".equals(code)){
                reason="INVALID_SELECTOR".equals(code)?"GKD 不支持此规则":"请开启 GKD 无障碍服务";
                throw new IllegalStateException();
            }
            if(status!=200 || !(reply.opt("result") instanceof Boolean))throw new IOException();
            replies++;
            return reply.getBoolean("result");
        }finally{conn.disconnect();}
    }
    private String reason="未识别骑行页";
    private void message(String text){
        if(!test && epoch.get()==id){
            String detail=text+" · 匹配 "+hits+" 次，回复 "+replies+" 次，忙碌 "+busy+" 次"
                +(errors==0?"":"，异常 "+errors+" 次 "+failure)+" · "+(SystemClock.elapsedRealtime()-started)+"ms";
            android.util.Log.i("RideGkd",detail);
            app.getSharedPreferences("setup",0).edit().putString(probe?"probeGkd":"lastGkd",detail).apply();
            if(probe)try{GkdCheckService.report(app,text);}catch(SecurityException ignored){}
        }
        ui.post(()->{if(epoch.get()==id)Toast.makeText(app,text,Toast.LENGTH_LONG).show();});
    }
    private void run(){
        boolean sending=false;
        try{
            String selector=test?DEMO:SAFE_BUTTON;
            // Count the service startup time toward the first check and the overall deadline.
            long initial=started+RideCheckWindow.FIRST_CHECK_MS-SystemClock.elapsedRealtime();
            if(initial>0)Thread.sleep(initial);
            RideCheckWindow window=new RideCheckWindow();
            while(live() && end-SystemClock.elapsedRealtime()>60){
                int delay;
                try{
                    boolean found=request(selector,false);
                    if(!live())break;
                    if(found)hits++;
                    reason=found?"骑行页未稳定":"未找到可用的还车按钮，请检查骑行状态或弹窗";
                    long now=SystemClock.elapsedRealtime();
                    if(window.observe(found,now)){
                        // The deadline governs dispatch, including the last live() check before writing.
                        if(now>=end){reason="核验超时，未点击";break;}
                        if(probe){message("只读检测通过，未点击");return;}
                        reason="点击结果未知";
                        sending=true;
                        // Any timeout or malformed reply here is final. Never repeat a click request.
                        boolean ok=request(selector,true);
                        if(!test)message(ok?"已发送还车点击，请核实关锁结果":"页面已变化，请手动核实还车状态");
                        else if(!ok)message("测试按钮未命中");
                        return;
                    }
                    delay=window.nextDelay(false,found,now-started);
                }catch(EngineBusy e){
                    if(sending){reason="GKD 忙，未执行点击";break;}
                    reason="GKD 忙，尚未完成核验";
                    delay=window.nextDelay(true,false,SystemClock.elapsedRealtime()-started);
                }catch(ConnectException e){throw e;}
                catch(IOException | org.json.JSONException e){
                    failure=e.getClass().getSimpleName();errors++;
                    if(sending)break;
                    window.reset();
                    reason="GKD 查询异常";
                    delay=250;
                }
                if(end-SystemClock.elapsedRealtime()<=delay)break;
                Thread.sleep(delay);
            }
        }catch(ConnectException e){reason="无法连接 GKD，请检查 HTTP 服务";}
        catch(Exception e){failure=e.getClass().getSimpleName();errors++;}
        message(reason+(probe?"，只读检测结束":test?"，测试未完成":"，请手动核实还车状态"));
    }
    static void demo(Activity a){demo(a,true);}
    private static void demo(Activity a,boolean withAd){
        cancel();
        Button target=new Button(a);
        target.setText("模拟还车 · Pro 测试");
        target.setAllCaps(false);
        LinearLayout panel=new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        TextView ad=new TextView(a);
        ad.setText("模拟开屏广告 · 跳过 2 秒");
        ad.setGravity(android.view.Gravity.CENTER);
        if(withAd)panel.addView(ad);
        panel.addView(target);
        AlertDialog d=new AlertDialog.Builder(a).setTitle("GKD 联动测试")
            .setMessage("请勿点击测试按钮。仅在本页模拟，不操作订单。")
            .setView(panel).setNegativeButton("关闭",null)
            .setNeutralButton(withAd?"测无广告":"测有广告",(dialog,which)->{
                dialog.dismiss();
                ui.post(()->{if(!a.isFinishing() && !a.isDestroyed())demo(a,!withAd);});
            }).create();
        d.setOnDismissListener(v->cancel());
        d.show();
        GkdClient probe=new GkdClient(a,true,false);
        target.setOnClickListener(v->{
            if(epoch.get()!=probe.id)return;
            cancel();
            boolean early=ad.isShown();
            android.util.Log.i("RideGkd","模拟点击，有广告="+withAd+"，广告仍可见="+early+"，匹配="+probe.hits+"，回复="+probe.replies+"，耗时="+(SystemClock.elapsedRealtime()-probe.started)+"ms");
            target.setText(early?"测试失败 · 广告仍在显示":"测试通过 · 已收到点击");
            target.setEnabled(false);
        });
        if(withAd)target.postDelayed(()->{
            if(d.isShowing() && epoch.get()==probe.id)panel.removeView(ad);
        },1650);
        probe.launch(()->{});
    }
}

package org.chargajoe.chajajwo;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.Instrumentation.ActivityMonitor;
import android.app.Instrumentation.ActivityResult;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.kakao.vectormap.KakaoMap;
import com.kakao.vectormap.LatLng;
import com.kakao.vectormap.MapView;
import com.kakao.vectormap.camera.CameraUpdateFactory;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** UI/SDK integration checks with no account, email, quest, phone-call or backend writes. */
final class MapFeatureScenarios {
    private final Instrumentation instrumentation;
    private MapFeatureScenarios(Instrumentation instrumentation){this.instrumentation=instrumentation;}
    private MainActivity activity;private HomeMap home;private File output;
    private DirectionsActivity directions;private DirectionsPlannerActivity planner;private String touchInfo="none",linkInfo="none";
    private final ArrayList<String> passed=new ArrayList<>();
    static void run(Instrumentation instrumentation){new MapFeatureScenarios(instrumentation).run();}
    private void run(){
        Bundle result=new Bundle();
        try{
            output=new File(instrumentation.getTargetContext().getExternalFilesDir(null),"map-features-qa");output.mkdirs();
            File[] previous=output.listFiles();if(previous!=null)for(File file:previous)if(file.isFile()&&file.getName().endsWith(".png"))require(file.delete(),"Previous QA screenshot could not be cleared");
            activity=(MainActivity)instrumentation.startActivitySync(new Intent(instrumentation.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("preview_content",true));
            waitUntil(()->activity.home!=null&&get(activity.home,"map")!=null,45000,"Native map readiness");home=activity.home;
            JSONObject target=activity.campus.catalog.find("snu-1");require(target!=null,"iOS PR #15 test building missing");
            main(()->home.chooseFilter(3));SystemClock.sleep(600);
            main(()->map().moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(target.optDouble("latitude"),target.optDouble("longitude")),18)));
            awaitCamera();
            waitUntil(()->{
                Point point=map().toScreenPoint(LatLng.from(target.optDouble("latitude"),target.optDouble("longitude")));
                return point!=null&&map().getZoomLevel()==18&&!((Boolean)get(home,"moving"))
                        &&Math.abs(point.x-home.mapBox.getWidth()/2)<activity.dp(4)
                        &&Math.abs(point.y-home.mapBox.getHeight()/2)<activity.dp(4);
            },15000,"SDK camera must settle before injecting a building touch");
            waitUntil(()->activity.hasWindowFocus()&&((MapView)get(home,"mapView")).isResumed()&&map().isMapClickable(),15000,"Native map input readiness");
            instrumentation.waitForIdleSync();
            Bitmap readyFrame=mapFrame();readyFrame.recycle();capture("00-map-before-tap");
            Point p=value(()->map().toScreenPoint(LatLng.from(target.optDouble("latitude"),target.optDouble("longitude"))));
            int[] origin=new int[2];main(()->home.mapBox.getLocationOnScreen(origin));tap(p.x+origin[0],p.y+origin[1]);
            waitUntil(()->"building".equals(get(home,"selectedKind")),15000,"SDK tap should open building details");
            require(value(()->home.filter)==3,"Building tap changed the Food filter");require(value(()->((JSONObject)get(home,"selected")).optString("id")).equals("snu-1"),"Wrong building selected");
            capture("01-sdk-building-tap");passed.add("Real SDK map touch selects the registered building and preserves Food filter");

            main(()->find(home.sheet,"하단 목록 펼치기 또는 접기").performClick());SystemClock.sleep(700);
            checkViewport();capture("02-building-expanded");
            main(()->find(home.sheet,"상세 정보 닫기").performClick());require(value(()->home.filter)==3,"Close changed the filter");
            passed.add("Expanded building stays between header and sheet; compact controls avoid filters; close preserves filter");

            main(()->{
                home.chooseFilter(0);JSONObject quest=new JSONObject();try{quest.put("id","qa-only").put("title","UI-only selected quest").put("reward",1000).put("place","학생회관");}catch(Exception e){throw new RuntimeException(e);}home.questPreview(quest);
                ((EditText)get(home,"search")).setText("약국");find(home.results,"63동 · 학생회관").performClick();
            });SystemClock.sleep(700);require(value(()->"building".equals(get(home,"selectedKind"))),"Search did not replace quest card");
            require(value(()->find(home.sheet,"학생회관 서점(교보문고)")!=null),"Floor facilities were not rendered");
            capture("03-student-hall-normal");main(()->find(home.sheet,"하단 목록 펼치기 또는 접기").performClick());SystemClock.sleep(700);checkViewport();capture("04-student-hall-expanded");
            passed.add("Facility search replaces selected quest card and renders offline building/floor information");

            IntentFilter dialFilter=new IntentFilter(Intent.ACTION_DIAL);dialFilter.addDataScheme("tel");
            ActivityMonitor dial=instrumentation.addMonitor(dialFilter,new ActivityResult(Activity.RESULT_CANCELED,null),true);
            main(()->find(home.sheet,"전화 문의").performClick());require(dial.getHits()==1,"Published phone should open the dialer intent");instrumentation.removeMonitor(dial);passed.add("Published contact opens ACTION_DIAL; no call was made");

            main(()->home.selectBuilding(number("70"),false));SystemClock.sleep(400);require(value(()->find(home.sheet,"재개관 일정 안내")!=null),"Museum notice missing");capture("05-museum-notice");passed.add("Museum official notice and attribution render from the same catalog");

            ActivityMonitor plannerMonitor=instrumentation.addMonitor(DirectionsPlannerActivity.class.getName(),null,false);
            main(()->find(home.sheet,"건물 간 길찾기").performClick());planner=(DirectionsPlannerActivity)plannerMonitor.waitForActivityWithTimeout(10000);instrumentation.removeMonitor(plannerMonitor);
            require(planner!=null,"Planner did not open");require(value(()->planner.destination.optString("number")).equals("70"),"Destination was not preselected");
            main(()->find(planner.getWindow().getDecorView(),"출발 건물 · 건물을 선택해주세요").performClick());
            DialogAccess.pick(this,planner,"63동","63동 · 학생회관");
            require(value(()->planner.route()!=null),"Two distinct buildings should enable routing");
            main(()->find(planner.getWindow().getDecorView(),"출발·도착 바꾸기").performClick());
            require(value(()->planner.origin.optString("number")).equals("70"),"Swap did not reverse origin");
            main(()->find(planner.getWindow().getDecorView(),"대중교통").performClick());require(value(()->planner.route()).contains("/by/traffic/"),"Transport mode was not applied");capture("06-building-route-planner");
            main(()->{
                for(DirectionsURL.Transport option:DirectionsURL.Transport.values()){
                    Button b=(Button)find(planner.getWindow().getDecorView(),option.title);
                    require(b.getLayout()!=null&&b.getLayout().getLineCount()==1&&b.getLayout().getEllipsisCount(0)==0,"Transport label wraps or is truncated: "+option.title);
                    require(b.getPaint().measureText(b.getText().toString())<=b.getWidth()-b.getCompoundPaddingLeft()-b.getCompoundPaddingRight()+1,"Transport label exceeds its button: "+option.title);
                }
                require(find(planner.getWindow().getDecorView(),"대중교통").isSelected(),"Visible transport selection is stale");
            });
            passed.add("Prefilled destination, offline picker, swap and transport controls update the native planner");

            IntentFilter externalFilter=new IntentFilter(Intent.ACTION_VIEW);for(String scheme:new String[]{"https","http","intent","kakaomap","market"})externalFilter.addDataScheme(scheme);
            ActivityMonitor external=instrumentation.addMonitor(externalFilter,new ActivityResult(Activity.RESULT_CANCELED,null),true);
            ActivityMonitor browserMonitor=instrumentation.addMonitor(DirectionsActivity.class.getName(),null,false);
            main(()->find(planner.getWindow().getDecorView(),"경로 보기").performClick());directions=(DirectionsActivity)browserMonitor.waitForActivityWithTimeout(15000);instrumentation.removeMonitor(browserMonitor);
            require(directions!=null,"In-app route browser did not open");waitUntil(()->directions.web!=null&&directions.web.getUrl()!=null,20000,"WebView navigation");SystemClock.sleep(1500);
            String current=value(()->directions.web.getUrl());require(DirectionsURL.inApp(current)!=null,"WebView left official map domains");
            require(value(()->directions.getIntent().getStringExtra("url")).contains("/by/traffic/"),"Route lost the chosen transport");
            require(!value(()->directions.web.getSettings().getAllowFileAccess()),"WebView file access enabled");

            // Follow the actual visible Kakao link; never synthesize or bypass its bridge URL.
            waitUntil(()->directions.web.getProgress()==100,20000,"Kakao landing page completion");
            java.util.concurrent.CountDownLatch visual=new java.util.concurrent.CountDownLatch(1);
            main(()->directions.web.postVisualStateCallback(1,new WebView.VisualStateCallback(){public void onComplete(long request){visual.countDown();}}));
            require(visual.await(5,java.util.concurrent.TimeUnit.SECONDS),"WebView visual state was not committed");
            long linkDeadline=SystemClock.elapsedRealtime()+10000;JSONObject link=null,previousLink=null;
            while(SystemClock.elapsedRealtime()<linkDeadline){
                JSONObject next=continueLink(directions.web);
                if(next!=null&&previousLink!=null&&Math.abs(next.getDouble("screenX")-previousLink.getDouble("screenX"))<1
                        &&Math.abs(next.getDouble("screenY")-previousLink.getDouble("screenY"))<1
                        &&next.getString("url").equals(previousLink.getString("url"))){link=next;break;}
                previousLink=next;SystemClock.sleep(250);
            }
            require(link!=null,"Kakao's visible continue-without-install link did not have stable bounds");
            linkInfo=link.toString();capture("07-in-app-directions");
            tap((float)link.getDouble("screenX"),(float)link.getDouble("screenY"));
            waitUntil(()->directions.web.getUrl()!=null&&"m.map.kakao.com".equals(Uri.parse(directions.web.getUrl()).getHost()),15000,"Kakao web route page did not stay in app");
            SystemClock.sleep(1000);current=value(()->directions.web.getUrl());capture("08-web-route-after-landing");

            main(()->require(directions.web.getWebViewClient().shouldOverrideUrlLoading(directions.web,new Request("intent://route#Intent;scheme=kakaomap;end")),"External app scheme was not blocked"));
            require(external.getHits()==0,"Directions launched an external app/browser");instrumentation.removeMonitor(external);
            String routePage=current;
            main(()->directions.web.getWebViewClient().onReceivedHttpError(directions.web,new Request(routePage),new WebResourceResponse("text/plain","UTF-8",503,"QA injected failure",Collections.emptyMap(),new java.io.ByteArrayInputStream(new byte[0]))));
            require(value(()->((View)get(directions,"error")).getVisibility())==View.VISIBLE,"Network failure did not show retry state");capture("09-directions-error");
            main(()->find(directions.getWindow().getDecorView(),"다시 시도").performClick());SystemClock.sleep(300);require(value(()->directions.web)!=null,"Retry lost browser");
            main(directions::finish);SystemClock.sleep(500);main(planner::finish);
            passed.add("Official directions stay in WebView; external schemes are blocked; error/retry and close work");

            result.putString("status","passed");result.putStringArrayList("checks",passed);result.putString("last_web_url",current);
            result.putString("limits","Native map overlays/coordinates were checked; basemap/network availability and actual route interaction after Kakao landing require separate field verification.");
            instrumentation.finish(Activity.RESULT_OK,result);
        }catch(Throwable failure){
            result.putStringArrayList("checks",passed);result.putString("touch",touchInfo);result.putString("continue_link",linkInfo);
            try{if(directions!=null&&directions.web!=null)result.putString("last_web_url",value(()->directions.web.getUrl()));}catch(Throwable ignored){}
            try{result.putString("map_state",value(()->{
                JSONObject target=activity.campus.catalog.find("snu-1");Point p=map().toScreenPoint(LatLng.from(target.optDouble("latitude"),target.optDouble("longitude")));
                LatLng inverse=p==null?null:map().fromScreenPoint(p.x,p.y);
                return "active="+get(home,"active")+", focus="+activity.hasWindowFocus()+", resumed="+((MapView)get(home,"mapView")).isResumed()
                        +", clickable="+map().isMapClickable()+", selected="+get(home,"selectedKind")+", targetPoint="+p+", inverse="+inverse
                        +", density="+activity.getResources().getDisplayMetrics().density+", mapScale="+map().getMapDpScale()
                        +", engine="+((MapView)get(home,"mapView")).getEngineState();
            }));}catch(Throwable ignored){}
            try{capture("failure");}catch(Exception ignored){}
            android.util.Log.e("MapFeaturesQA","Map feature verification failed",failure);result.putString("status","failed");result.putString("error",android.util.Log.getStackTraceString(failure));instrumentation.finish(Activity.RESULT_CANCELED,result);
        }
    }
    private void checkViewport() throws Exception {
        waitUntil(()->map().getPadding().getTop()==(Integer)get(home,"mapTopInset")
                &&map().getPadding().getBottom()==(Integer)get(home,"mapBottomInset"),15000,"SDK must acknowledge current card padding");
        instrumentation.waitForIdleSync();awaitCamera();
        try{waitUntil(()->{
            JSONObject b=(JSONObject)get(home,"selected");Point point=map().toScreenPoint(LatLng.from(b.optDouble("latitude"),b.optDouble("longitude")));
            return point!=null&&point.y>home.top.getBottom()&&point.y<home.sheet.getTop();
        },15000,"Selected building did not settle into the visible map viewport");}
        catch(AssertionError failure){
            try{capture("viewport-failed");}catch(Exception ignored){}
            String geometry=value(()->{
                JSONObject b=(JSONObject)get(home,"selected");Point point=map().toScreenPoint(LatLng.from(b.optDouble("latitude"),b.optDouble("longitude")));
                return "point="+point+", headerBottom="+home.top.getBottom()+", sheetTop="+home.sheet.getTop()
                        +", mapHeight="+home.mapBox.getHeight()+", viewport="+map().getViewport()
                        +", padding="+map().getPadding().getTop()+"/"+map().getPadding().getBottom()
                        +", expectedPadding="+get(home,"mapTopInset")+"/"+get(home,"mapBottomInset");
            });
            throw new AssertionError(failure.getMessage()+" ("+geometry+")",failure);
        }
        main(()->{
            JSONObject b=(JSONObject)get(home,"selected");Point p=map().toScreenPoint(LatLng.from(b.optDouble("latitude"),b.optDouble("longitude")));
            require(p.y>home.top.getBottom(),"Selected building is behind search controls");require(p.y<home.sheet.getTop(),"Selected building is behind detail sheet");
            LinearLayout zoom=(LinearLayout)get(home,"zoomControls");require(zoom.getTop()>=home.top.getBottom(),"Zoom controls overlap filters");require(zoom.getBottom()<=home.sheet.getTop(),"Zoom controls overlap sheet");
            Rect marker=new Rect(p.x-activity.dp(18),p.y-activity.dp(44),p.x+activity.dp(18),p.y+activity.dp(2));
            View locator=(View)get(home,"locate");
            require(!Rect.intersects(marker,new Rect(zoom.getLeft(),zoom.getTop(),zoom.getRight(),zoom.getBottom())),"Zoom controls cover the selected marker");
            require(!Rect.intersects(marker,new Rect(locator.getLeft(),locator.getTop(),locator.getRight(),locator.getBottom())),"Location control covers the selected marker");
            require(map().getRouteLineManager().getLayer().getAllRouteLines().length==0,"Shuttle route line was restored");
        });
        awaitMarkerFrame();
    }
    private JSONObject number(String n){return activity.campus.catalog.all().stream().filter(b->n.equals(b.optString("number"))).findFirst().orElseThrow();}
    private JSONObject continueLink(WebView web) throws Exception {
        String script="(function(){if(document.readyState!=='complete')return null;var a=Array.from(document.querySelectorAll('a,button')).find(function(e){return /설치없이\\s*지도보기/.test(e.textContent||'');});if(!a)return null;var r=a.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2,h=document.elementFromPoint(cx,cy);return r.width>0&&r.height>0&&cx>0&&cx<innerWidth&&cy>0&&cy<innerHeight&&h&&(h===a||a.contains(h))?{x:cx/innerWidth,y:cy/innerHeight,url:location.href,href:a.getAttribute('href'),vw:innerWidth,vh:innerHeight}:null;})()";
        String[] response=new String[1];java.util.concurrent.CountDownLatch completed=new java.util.concurrent.CountDownLatch(1);
        main(()->web.evaluateJavascript(script,result->{response[0]=result;completed.countDown();}));
        if(!completed.await(2,java.util.concurrent.TimeUnit.SECONDS)||response[0]==null||response[0].equals("null"))return null;
        JSONObject link=new JSONObject(response[0]);
        return value(()->{
            if(web.isLayoutRequested()||directions.getWindow().getDecorView().isLayoutRequested())return null;
            int[] origin=new int[2];web.getLocationOnScreen(origin);Rect visible=new Rect();if(!web.getGlobalVisibleRect(visible))return null;
            try{
                double x=origin[0]+link.getDouble("x")*web.getWidth(),y=origin[1]+link.getDouble("y")*web.getHeight();
                if(!visible.contains((int)x,(int)y))return null;
                return link.put("screenX",x).put("screenY",y).put("webWidth",web.getWidth()).put("webHeight",web.getHeight()).put("webTop",origin[1]);
            }catch(Exception e){throw new RuntimeException(e);}
        });
    }
    private KakaoMap map(){return (KakaoMap)get(home,"map");}
    private void awaitCamera() throws Exception {
        java.util.concurrent.CountDownLatch completed=new java.util.concurrent.CountDownLatch(1);
        main(()->map().getCameraPosition(position->completed.countDown()));
        require(completed.await(15,java.util.concurrent.TimeUnit.SECONDS),"SDK camera completion callback timed out");
    }
    private void tap(float x,float y){
        long now=SystemClock.uptimeMillis();
        MotionEvent.PointerProperties pointer=new MotionEvent.PointerProperties();pointer.id=0;pointer.toolType=MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords coords=new MotionEvent.PointerCoords();coords.x=x;coords.y=y;coords.pressure=1;coords.size=1;
        MotionEvent.PointerProperties[] properties={pointer};MotionEvent.PointerCoords[] points={coords};
        MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,1,properties,points,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0),up=null;
        touchInfo="x="+x+", y="+y+", tool=FINGER, duration=100ms";
        try{
            require(instrumentation.getUiAutomation().injectInputEvent(down,true),"Touch down was rejected");
            SystemClock.sleep(100);
            coords.pressure=0;up=MotionEvent.obtain(now,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,1,properties,points,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
            require(instrumentation.getUiAutomation().injectInputEvent(up,true),"Touch up was rejected");
            instrumentation.waitForIdleSync();
        }finally{down.recycle();if(up!=null)up.recycle();}
    }
    private Bitmap mapFrame() throws Exception {
        android.view.SurfaceView surface=value(()->((MapView)get(home,"mapView")).getSurfaceView());
        require(value(()->surface!=null&&surface.getWidth()>0&&surface.getHeight()>0&&surface.getHolder().getSurface().isValid()),"Native map surface is not ready");
        Bitmap frame=Bitmap.createBitmap(value(surface::getWidth),value(surface::getHeight),Bitmap.Config.ARGB_8888);
        java.util.concurrent.CountDownLatch complete=new java.util.concurrent.CountDownLatch(1);int[] status={-1};
        main(()->android.view.PixelCopy.request(surface,frame,code->{status[0]=code;complete.countDown();},new android.os.Handler(android.os.Looper.getMainLooper())));
        require(complete.await(5,java.util.concurrent.TimeUnit.SECONDS),"Native map frame timed out");
        if(status[0]!=android.view.PixelCopy.SUCCESS){frame.recycle();throw new AssertionError("Native map frame copy failed: "+status[0]);}
        return frame;
    }
    private void awaitMarkerFrame() throws Exception {
        long end=SystemClock.elapsedRealtime()+15000;
        while(SystemClock.elapsedRealtime()<end){
            Bitmap frame=mapFrame();
            try{
                Point point=value(()->{JSONObject b=(JSONObject)get(home,"selected");return map().toScreenPoint(LatLng.from(b.optDouble("latitude"),b.optDouble("longitude")));});
                if(point!=null){
                    int found=0,left=Math.max(0,point.x-activity.dp(18)),right=Math.min(frame.getWidth(),point.x+activity.dp(18));
                    int top=Math.max(0,point.y-activity.dp(44)),bottom=Math.min(frame.getHeight(),point.y);
                    for(int y=top;y<bottom;y++)for(int x=left;x<right;x++){
                        int c=frame.getPixel(x,y),r=android.graphics.Color.red(c),g=android.graphics.Color.green(c),b=android.graphics.Color.blue(c);
                        if(r<125&&g>95&&g<190&&b>85&&b<185&&g-r>35&&Math.abs(g-b)<45)found++;
                    }
                    if(found>=activity.dp(8)*activity.dp(8))return;
                }
            }finally{frame.recycle();}
            SystemClock.sleep(200);
        }
        throw new AssertionError("Selected building marker was not rendered in the native map surface");
    }
    private void capture(String name) throws Exception {
        if(!name.equals("failure")&&!name.endsWith("failed"))awaitAppFrame();
        Bitmap bitmap=instrumentation.getUiAutomation().takeScreenshot();require(bitmap!=null,"Screenshot missing");
        try(FileOutputStream file=new FileOutputStream(new File(output,name+".png"))){bitmap.compress(Bitmap.CompressFormat.PNG,100,file);}finally{bitmap.recycle();}
    }
    private void awaitAppFrame() throws Exception {
        Activity front=directions!=null&&!directions.isFinishing()?directions:planner!=null&&!planner.isFinishing()?planner:activity;
        waitUntil(front::hasWindowFocus,5000,"Capture requires the app's foreground window");
        java.util.concurrent.CountDownLatch drawn=new java.util.concurrent.CountDownLatch(1);
        main(()->{
            View decor=front.getWindow().getDecorView();
            if(android.os.Build.VERSION.SDK_INT>=29&&decor.isHardwareAccelerated())decor.getViewTreeObserver().registerFrameCommitCallback(drawn::countDown);
            else decor.postOnAnimation(()->decor.postOnAnimation(drawn::countDown));
            decor.invalidate();
        });
        require(drawn.await(5,java.util.concurrent.TimeUnit.SECONDS),"App frame was not committed before capture");
    }
    private interface Value<T>{T get();}
    private void main(Runnable action){Throwable[] error=new Throwable[1];instrumentation.runOnMainSync(()->{try{action.run();}catch(Throwable failure){error[0]=failure;}});if(error[0]!=null)throw new RuntimeException(error[0]);}
    @SuppressWarnings("unchecked") private <T>T value(Value<T> get){Object[] result=new Object[1];main(()->result[0]=get.get());return (T)result[0];}
    private void waitUntil(Value<Boolean> condition,long timeout,String message){long end=SystemClock.elapsedRealtime()+timeout;while(SystemClock.elapsedRealtime()<end){if(value(condition))return;SystemClock.sleep(100);}throw new AssertionError(message);}
    private static Object get(Object object,String name){try{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(Exception e){throw new RuntimeException(e);}}
    private static View find(View root,String text){
        if(text.contentEquals(root.getContentDescription()==null?"":root.getContentDescription()))return root;
        if(root instanceof TextView&&text.contentEquals(((TextView)root).getText()))return root;
        if(root instanceof ViewGroup)for(int i=0;i<((ViewGroup)root).getChildCount();i++){View match=find(((ViewGroup)root).getChildAt(i),text);if(match!=null)return match;}
        return null;
    }
    private static void require(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    private static final class Request implements WebResourceRequest {
        private final Uri url;Request(String address){url=Uri.parse(address);}
        @Override public Uri getUrl(){return url;}@Override public boolean isForMainFrame(){return true;}@Override public boolean isRedirect(){return false;}@Override public boolean hasGesture(){return true;}@Override public String getMethod(){return "GET";}@Override public Map<String,String> getRequestHeaders(){return Collections.emptyMap();}
    }
    private static final class DialogAccess {
        static void pick(MapFeatureScenarios runner,DirectionsPlannerActivity planner,String query,String result){
            android.app.Dialog picker=(android.app.Dialog)get(planner,"picker");View root=picker.getWindow().getDecorView();
            runner.main(()->{firstEdit(root).setText(query);View option=find(root,result);require(option!=null,"Picker result missing");option.performClick();});
        }
        private static EditText firstEdit(View root){if(root instanceof EditText)return (EditText)root;if(root instanceof ViewGroup)for(int i=0;i<((ViewGroup)root).getChildCount();i++){EditText result=firstEdit(((ViewGroup)root).getChildAt(i));if(result!=null)return result;}return null;}
    }
}

package org.chargajoe.chajajwo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.widget.TextView;
import com.kakao.vectormap.KakaoMap;
import com.kakao.vectormap.LatLng;
import com.kakao.vectormap.camera.CameraUpdateFactory;
import com.kakao.vectormap.label.Label;
import com.kakao.vectormap.label.LabelLayer;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Synthetic positions live only in the test APK; the real Seoul feed may be empty overnight. */
final class CityBusScenarios {
    final Instrumentation test;HomeMap home;File output;long sequence;
    final ArrayList<String> checks=new ArrayList<>();
    CityBusScenarios(Instrumentation test){this.test=test;}
    static void run(Instrumentation test){new CityBusScenarios(test).run();}
    void run(){
        Bundle result=new Bundle();
        try{
            output=new File(test.getTargetContext().getExternalFilesDir(null),"city-bus-qa");output.mkdirs();
            MainActivity activity=(MainActivity)test.startActivitySync(new Intent(test.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("preview_content",true));
            long end=SystemClock.elapsedRealtime()+30000;
            while(SystemClock.elapsedRealtime()<end){if(value(()->activity.home!=null&&get(activity.home,"map")!=null))break;SystemClock.sleep(200);}
            home=activity.home;require(home!=null&&value(()->get(home,"map")!=null),"Native Kakao map ready");
            test.runOnMainSync(()->{home.chooseFilter(4);disableNetwork();});SystemClock.sleep(1200);capture("01-live-source-status");
            test.runOnMainSync(()->{
                checks.add("Cleared "+labels().size()+" live source labels before synthetic replay");
                // The initial map may receive real buses before the first filter tap.
                // Preserve the live capture above and isolate the three test vehicles.
                states().replaceAll((key,state)->new CityBusState(state.route));
                for(CityBusState state:states().values())apply(state,latitude(state),126.952,0);
                home.renderCityBuses();
            });SystemClock.sleep(1000);
            Map<String,Label> original=value(()->new HashMap<>(labels()));require(original.size()==3,"Three numbered city bus labels appear immediately; got "+original.size());
            require(!value(()->numberLayer().isVisible()),"Route numbers hidden at overview zoom");
            zoom(17);require(value(()->numbers().size())==3&&value(()->numberLayer().isVisible()),"Show separate numbered badges at zoom 17");
            Map<String,Label> originalNumbers=value(()->new HashMap<>(numbers()));
            capture("02-three-green-numbered-buses");checks.add("Three compact vehicle sprites and upright numbered badges above the basemap at zoom 17");
            zoom(14);require(!value(()->((LabelLayer)get(home,"cityBusLayer")).isVisible()),"Vehicles hidden below iOS zoom threshold");
            zoom(17);sameLabels(original);require(value(()->originalNumbers.equals(numbers())),"Zoom must retain badge instances");
            test.runOnMainSync(()->home.select("citybus:5511:123456789"));SystemClock.sleep(400);
            String detail=value(()->((TextView)get(home,"cityBusText")).getText().toString());require(detail.contains("서울74사1234")&&detail.contains("중앙대학교 방면"),"Tapped vehicle exposes plate and direction");capture("03-tapped-5511");checks.add("Marker tap opens a compact vehicle detail card");
            Label moving=original.get("5511:123456789");
            LatLng initial=value(moving::getPosition);
            // Use a later source timestamp after a plausible movement interval.
            SystemClock.sleep(1100);
            test.runOnMainSync(()->apply(states().get("5511"),37.460,126.95245,0));
            // The iOS heading rule waits for five displayed metres before turning.
            // Wait for that distance, while staying well inside the ten-second glide.
            long turningDeadline=SystemClock.elapsedRealtime()+4500;
            while(SystemClock.elapsedRealtime()<turningDeadline&&Math.abs(value(moving::getRotation))<=.2f)SystemClock.sleep(150);
            LatLng middle=value(moving::getPosition);
            require(Math.abs(middle.longitude-initial.longitude)>.00001&&Math.abs(middle.longitude-126.95245)>.00005,"The same label glides through an intermediate position");
            require(value(()->Math.abs(moving.getRotation()))>.2f,"Vehicle turns with movement");
            require(Math.abs(value(()->originalNumbers.get("5511:123456789").getRotation()))<.001f,"Badge stays upright during a glide");
            sameLabels(original);capture("03b-during-glide");checks.add("Accepted movement keeps the visible labels and rotates only the vehicle");
            test.runOnMainSync(()->{
                for(CityBusState state:states().values())state.fail();home.cityBusSummary();
                home.chooseFilter(0);disableNetwork();home.chooseFilter(4);disableNetwork();
            });SystemClock.sleep(400);sameLabels(original);require(value(()->routeStatus("5511").getText().toString().contains("마지막 확인")),"Errors shown honestly");checks.add("Transient errors and All/Bus changes retain fresh native label identity");
            test.runOnMainSync(()->{home.chooseFilter(3);disableNetwork();});SystemClock.sleep(200);require(!value(()->((LabelLayer)get(home,"cityBusLayer")).isVisible()),"Food filter hides city vehicles");
            test.runOnMainSync(()->{home.chooseFilter(4);disableNetwork();home.stop();home.start();disableNetwork();});SystemClock.sleep(400);sameLabels(original);checks.add("Other filters and pause/resume hide, restore and preserve fresh positions");
            test.runOnMainSync(()->{
                Map<String,CityBusState> states=states();for(String key:new ArrayList<>(states.keySet())){
                    CityBusState replacement=new CityBusState(states.get(key).route);states.put(key,replacement);apply(replacement,37.460,126.952,91);
                }
            });SystemClock.sleep(300);require(value(()->labels().isEmpty()),"Expired positions removed");capture("04-expired-no-fake-positions");checks.add("Expired observations disappear without fabricated fallback vehicles");
            test.runOnMainSync(()->{for(CityBusState state:states().values())apply(state,latitude(state),126.952,0);});SystemClock.sleep(400);require(value(()->labels().size()==3),"Fresh observations recover");capture("05-recovered");checks.add("All routes recover on independent fresh observations");
            result.putString("status","passed");result.putStringArrayList("checks",checks);result.putString("screenshots",output.getAbsolutePath());result.putString("limits","Marker replay uses test-only coordinates. The initial live capture depends on current service.");
        }catch(Throwable e){result.putString("status","failed");result.putString("error",android.util.Log.getStackTraceString(e));android.util.Log.e("CityBusQA","Native verification failed",e);}
        test.finish("passed".equals(result.getString("status"))?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }
    private static double latitude(CityBusState state){return 37.460+(state.route.number.equals("5516")?.00065:state.route.number.equals("5513")?-.00065:0);}
    private void zoom(int level){
        test.runOnMainSync(()->((KakaoMap)get(home,"map")).moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(37.460,126.952),level)));
        long deadline=SystemClock.elapsedRealtime()+8000;
        while(SystemClock.elapsedRealtime()<deadline){
            if(value(()->((KakaoMap)get(home,"map")).getZoomLevel()==level)){SystemClock.sleep(750);return;}
            SystemClock.sleep(180);
        }
        throw new AssertionError("Native map reaches zoom "+level);
    }
    void apply(CityBusState state,double lat,double lng,double age){
        double now=SystemClock.elapsedRealtime()/1000.0;long source=System.currentTimeMillis()-(long)(age*1000);
        state.accept(new CityBusFeed.Snapshot(System.currentTimeMillis()+(++sequence),Collections.singletonList(new CityBusFeed.Vehicle(state.route,"123456789","서울74사1234","중앙대학교",lat,lng,source,now-age))));home.cityBusSummary();
    }
    void disableNetwork(){
        home.cancelCityBuses();home.cancelShuttleRequest();((Handler)get(home,"clock")).removeCallbacks((Runnable)get(home,"poll"));set(home,"requesting",true);set(home,"cityBusPolling",true);
    }
    @SuppressWarnings("unchecked") Map<String,CityBusState> states(){return (Map<String,CityBusState>)get(home,"cityBuses");}
    @SuppressWarnings("unchecked") Map<String,Label> labels(){return (Map<String,Label>)get(home,"cityBusLabels");}
    @SuppressWarnings("unchecked") Map<String,Label> numbers(){return (Map<String,Label>)get(home,"cityBusNumbers");}
    @SuppressWarnings("unchecked") TextView routeStatus(String number){return ((Map<String,TextView>)get(home,"cityRouteStatus")).get(number);}
    LabelLayer numberLayer(){return (LabelLayer)get(home,"cityBusNumberLayer");}
    void sameLabels(Map<String,Label> original){Map<String,Label> actual=value(()->new HashMap<>(labels()));require(actual.keySet().equals(original.keySet()),"Stable route/vehicle keys");for(String key:original.keySet())require(original.get(key)==actual.get(key),"Reused SDK label "+key);}
    interface Value<T>{T get();}
    <T>T value(Value<T> code){Object[] result={null};test.runOnMainSync(()->result[0]=code.get());return (T)result[0];}
    static Object get(Object target,String name){try{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(Exception e){throw new RuntimeException(e);}}
    static void set(Object target,String name,Object value){try{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}catch(Exception e){throw new RuntimeException(e);}}
    static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    boolean greenMarkersRendered(Bitmap image){
        List<Point> centers=value(()->{
            List<Point> points=new ArrayList<>();int[] origin=new int[2];home.mapBox.getLocationOnScreen(origin);
            KakaoMap map=(KakaoMap)get(home,"map");
            for(Label label:numbers().values()){
                Point p=map.toScreenPoint(label.getPosition());if(p==null)continue;
                // The marker must be in the actual uncovered map, not behind a sheet.
                int bottom=home.sheet.isShown()?home.sheet.getTop():home.view.getHeight();
                if(p.x<home.a.dp(24)||p.x>home.view.getWidth()-home.a.dp(24)||p.y<home.top.getBottom()+home.a.dp(20)||p.y>bottom-home.a.dp(32))return Collections.emptyList();
                points.add(new Point(p.x+origin[0],p.y+origin[1]));
            }
            return points;
        });
        if(centers.size()!=3)return false;
        for(Point p:centers){
            int green=0;for(int y=Math.max(0,p.y+home.a.dp(15));y<Math.min(image.getHeight(),p.y+home.a.dp(32));y++)for(int x=Math.max(0,p.x-home.a.dp(22));x<Math.min(image.getWidth(),p.x+home.a.dp(22));x++){
                int color=image.getPixel(x,y);if(Math.abs(((color>>16)&255)-22)<8&&Math.abs(((color>>8)&255)-132)<8&&Math.abs((color&255)-72)<8)green++;
            }
            if(green<home.a.dp(6)*home.a.dp(6))return false;
        }
        return true;
    }
    void capture(String name)throws Exception{
        test.waitForIdleSync();boolean verify=name.startsWith("02-")||name.startsWith("03")||name.startsWith("05-");Bitmap image=null;boolean rendered=false;
        for(int attempt=0;attempt<(verify?30:1);attempt++){
            SystemClock.sleep(350);if(image!=null)image.recycle();image=test.getUiAutomation().takeScreenshot();require(image!=null,"Native screenshot");
            if(!verify||greenMarkersRendered(image)){rendered=true;break;}
        }
        try(FileOutputStream out=new FileOutputStream(new File(output,name+".png"))){image.compress(Bitmap.CompressFormat.PNG,100,out);}image.recycle();
        require(rendered,"All three numbered green markers must be visibly rendered above basemap tiles in the uncovered viewport: "+name);
    }
}

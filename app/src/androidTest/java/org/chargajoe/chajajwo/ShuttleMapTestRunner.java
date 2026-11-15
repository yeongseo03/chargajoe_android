package org.chargajoe.chajajwo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import com.kakao.vectormap.KakaoMap;
import com.kakao.vectormap.label.Label;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;

/** Disposable emulator QA. Captured schematic fixtures live only in the test APK. */
public final class ShuttleMapTestRunner extends Instrumentation {
    private MainActivity activity;
    private HomeMap home;
    private long snapshotSequence;
    private File output;
    private final List<String> passed=new ArrayList<>();
    private boolean mapFeatures;

    @Override public void onCreate(Bundle arguments){super.onCreate(arguments);mapFeatures=arguments!=null&&"maps".equals(arguments.getString("scenario"));start();}
    @Override public void onStart(){
        if(mapFeatures){MapFeatureScenarios.run(this);return;}
        Bundle result=new Bundle();
        try{
            output=new File(getTargetContext().getExternalFilesDir(null),"shuttle-qa");output.mkdirs();
            activity=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("preview_content",true));
            waitForMap();home=activity.home;
            SystemClock.sleep(1500);capture("01-live-empty-source");
            runOnMainSync(()->{
                disableNetwork();home.chooseFilter(4);disableNetwork();
                tracker().clear();set("shuttle",new ShuttleState(tracker()));
                apply(captured());
            });
            SystemClock.sleep(7000);
            Map<String,Label> original=labels();require(original.size()==6,"Six captured vehicles must render");
            require(onMain(()->markers().keySet().stream().filter(id->id.startsWith("stop:")).count())==14,"All 14 stop pins must remain");
            require(onMain(()->((KakaoMap)get(home,"map")).getRouteLineManager().getLayer().getAllRouteLines().length)==0,"No shuttle route line should be created");
            capture("02-replay-six-vehicles-stops-only");passed.add("Six replay vehicle labels and 14 stop labels present; no SDK route line");
            assertNoConcealedVehicles();
            assertEveryVehicleRepresented();
            assertRenderedVehicles();

            runOnMainSync(()->apply(new JSONArray()));SystemClock.sleep(250);assertSameLabels(original);
            runOnMainSync(()->{JSONArray rows=captured();try{rows.getJSONObject(0).put("y",341);}catch(Exception e){throw new RuntimeException(e);}apply(rows);});
            SystemClock.sleep(250);assertSameLabels(original);
            runOnMainSync(()->state().fail());SystemClock.sleep(250);assertSameLabels(original);
            capture("03-replay-missing-outlier-and-error");passed.add("Missing rows, jump and failed request retain the same fresh SDK labels");

            runOnMainSync(()->{apply(captured());home.chooseFilter(0);disableNetwork();});
            SystemClock.sleep(500);assertSameLabels(original);
            require(onMain(()->markers().keySet().stream().filter(id->id.startsWith("stop:")).count())==14,"All view must retain 14 stop pins after zooming out");
            capture("04-home-stops-without-route-line");
            runOnMainSync(()->{home.chooseFilter(4);disableNetwork();});
            SystemClock.sleep(300);assertSameLabels(original);
            runOnMainSync(()->{home.chooseFilter(1);home.chooseFilter(4);disableNetwork();});
            SystemClock.sleep(300);assertSameLabels(original);
            passed.add("All/Shuttle and other filter round trips preserve vehicle identity");

            runOnMainSync(()->{apply(captured());home.stop();home.start();disableNetwork();});
            SystemClock.sleep(400);assertSameLabels(original);passed.add("Short map lifecycle pause/resume retains fresh positions");

            double before=onMain(()->labelsUnsafe().get("4531").getPosition().getLatitude());
            runOnMainSync(()->{JSONArray rows=captured();try{rows.getJSONObject(0).put("y",198);}catch(Exception e){throw new RuntimeException(e);}apply(rows);});
            SystemClock.sleep(5500);assertSameLabels(original);
            double after=onMain(()->labelsUnsafe().get("4531").getPosition().getLatitude());
            require(Math.abs(after-before)>.00001,"Confirmed movement must reach the SDK label");
            capture("05-replay-confirmed-movement");passed.add("Confirmed coordinate change moves SDK label while preserving identity");

            runOnMainSync(()->state().fail());
            // No more snapshots: expiry is measured from the last accepted observation.
            SystemClock.sleep(15000);require(labels().isEmpty(),"Expired vehicles must disappear after 20 seconds");
            capture("06-replay-expired-positions");passed.add("Stale positions expire and stop masquerading as live locations");

            runOnMainSync(()->apply(captured()));SystemClock.sleep(1800);require(labels().size()==6,"Fresh feed must recover after expiry");
            // The SDK uploads icon textures asynchronously; capture the rendered recovery,
            // rather than only the Java label collection immediately after creation.
            assertEveryVehicleRepresented();
            Map<String,Label> recovered=labels();
            for(String id:original.keySet())require(original.get(id)!=recovered.get(id),"Expired native label must not be reused: "+id);
            assertRenderedVehicles();
            capture("07-replay-recovered");passed.add("Fresh observations recover after expiry");
            result.putString("status","passed");result.putStringArrayList("checks",new ArrayList<>(passed));
            result.putString("limits","Vehicle scenarios use captured test-only schematic fixtures; real GPS and weekday operation were not field-tested.");
            result.putString("screenshots",output.getAbsolutePath());finish(Activity.RESULT_OK,result);
        }catch(Throwable e){
            android.util.Log.e("ShuttleMapQA","Native shuttle QA failed",e);
            result.putString("status","failed");result.putString("error",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);
        }
    }
    private void waitForMap() throws Exception {
        for(int i=0;i<150;i++){
            if(onMain(()->activity.home!=null&&get(activity.home,"map")!=null&&activity.home.view.getWidth()>0))return;
            SystemClock.sleep(200);
        }
        throw new AssertionError("Kakao map did not become ready");
    }
    private void disableNetwork(){
        home.cancelShuttleRequest();((Handler)get(home,"clock")).removeCallbacks((Runnable)get(home,"poll"));set("requesting",true);
    }
    private JSONArray captured(){
        try{return new JSONArray("[{id:'4531',x:195,y:193},{id:'4521',x:195,y:294},{id:'4525',x:195,y:294},{id:'4526',x:195,y:294},{id:'4536',x:195,y:346},{id:'4524',x:116,y:193}]");}
        catch(Exception e){throw new RuntimeException(e);}
    }
    private void apply(JSONArray rows){
        try{double now=SystemClock.elapsedRealtime()/1000.0;state().accept(new ShuttleFeed.Snapshot(System.currentTimeMillis()+(++snapshotSequence),now,rows,0),now);home.shuttleSummary();}
        catch(Exception e){throw new RuntimeException(e);}
    }
    private CircularTracker tracker(){return (CircularTracker)get(home,"tracker");}
    private ShuttleState state(){return (ShuttleState)get(home,"shuttle");}
    @SuppressWarnings("unchecked") private Map<String,Label> labelsUnsafe(){return (Map<String,Label>)get(home,"vehicles");}
    @SuppressWarnings("unchecked") private Map<String,Label> markers(){return (Map<String,Label>)get(home,"markers");}
    private Map<String,Label> labels(){return onMain(()->new HashMap<>(labelsUnsafe()));}
    private void assertSameLabels(Map<String,Label> original){
        Map<String,Label> actual=labels();require(actual.keySet().equals(original.keySet()),"Vehicle ID set changed unexpectedly");
        for(String id:original.keySet())require(original.get(id)==actual.get(id),"Vehicle label recreated: "+id);
    }
    private void assertNoConcealedVehicles(){
        List<com.kakao.vectormap.LatLng> visible=onMain(()->{
            List<com.kakao.vectormap.LatLng> points=new ArrayList<>();
            for(Label label:labelsUnsafe().values())if(label.isShow())points.add(label.getPosition());
            return points;
        });
        for(int i=0;i<visible.size();i++)for(int j=i+1;j<visible.size();j++){
            com.kakao.vectormap.LatLng a=visible.get(i),b=visible.get(j);
            require(Math.abs(a.getLatitude()-b.getLatitude())+Math.abs(a.getLongitude()-b.getLongitude())>.000001,
                "Vehicles at the same coordinate conceal each other; show their count in a shared marker");
        }
        passed.add("Co-located vehicles are represented without concealing one another");
    }
    @SuppressWarnings("unchecked") private void assertEveryVehicleRepresented(){
        Map<String,Integer> counts=onMain(()->new HashMap<>((Map<String,Integer>)get(home,"vehicleCounts")));
        require(counts.values().stream().mapToInt(Integer::intValue).sum()==6,"Marker counts must represent all six vehicles");
        require(counts.containsValue(3),"The three co-located vehicles must have a visible 3-vehicle marker");
        Map<String,Boolean> visibility=onMain(()->{
            Map<String,Boolean> shown=new HashMap<>();
            for(Map.Entry<String,Label> entry:labelsUnsafe().entrySet())shown.put(entry.getKey(),entry.getValue().isShow());
            return shown;
        });
        for(String id:counts.keySet())require(visibility.get(id)==(counts.get(id)>0),"Group visibility must match its count: "+id);
    }
    @SuppressWarnings("unchecked") private void assertRenderedVehicles(){
        List<int[]> samples=onMain(()->{
            List<int[]> points=new ArrayList<>();int[] origin=new int[2];home.mapBox.getLocationOnScreen(origin);
            Map<String,Integer> counts=(Map<String,Integer>)get(home,"vehicleCounts");
            KakaoMap map=(KakaoMap)get(home,"map");
            for(Map.Entry<String,Label> entry:labelsUnsafe().entrySet()){
                int count=counts.getOrDefault(entry.getKey(),0);if(count==0)continue;
                android.graphics.Point point=map.toScreenPoint(entry.getValue().getPosition());
                int span=count>1?home.vehicleIcon(count).getWidth()/2-activity.dp(8):activity.dp(14);
                points.add(new int[]{origin[0]+point.x,origin[1]+point.y,span});
            }
            return points;
        });
        Bitmap screenshot=getUiAutomation().takeScreenshot();require(screenshot!=null,"Rendered vehicle screenshot unavailable");
        try{
            for(int[] point:samples)require(blueNear(screenshot,point[0]-point[2],point[1])&&blueNear(screenshot,point[0]+point[2],point[1]),
                "Vehicle exists in Java but its native icon/count is missing at "+point[0]+","+point[1]);
        }finally{screenshot.recycle();}
    }
    private boolean blueNear(Bitmap image,int x,int y){
        int expected=UiActivity.BLUE;
        for(int dx=-2;dx<=2;dx++)for(int dy=-2;dy<=2;dy++){
            int px=x+dx,py=y+dy;if(px<0||py<0||px>=image.getWidth()||py>=image.getHeight())continue;
            int color=image.getPixel(px,py);
            if(Math.abs(android.graphics.Color.red(color)-android.graphics.Color.red(expected))<25
                &&Math.abs(android.graphics.Color.green(color)-android.graphics.Color.green(expected))<25
                &&Math.abs(android.graphics.Color.blue(color)-android.graphics.Color.blue(expected))<25)return true;
        }
        return false;
    }
    private interface Value<T>{T get();}
    @SuppressWarnings("unchecked") private <T>T onMain(Value<T> value){
        Object[] result=new Object[1];runOnMainSync(()->result[0]=value.get());return (T)result[0];
    }
    private static Object get(Object object,String name){
        try{Field field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(object);}catch(Exception e){throw new RuntimeException(e);}
    }
    private void set(String name,Object value){
        try{Field field=HomeMap.class.getDeclaredField(name);field.setAccessible(true);field.set(home,value);}catch(Exception e){throw new RuntimeException(e);}
    }
    private void capture(String name) throws Exception {
        Bitmap screenshot=getUiAutomation().takeScreenshot();require(screenshot!=null,"Screenshot unavailable");
        try(FileOutputStream file=new FileOutputStream(new File(output,name+".png"))){screenshot.compress(Bitmap.CompressFormat.PNG,100,file);}finally{screenshot.recycle();}
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}

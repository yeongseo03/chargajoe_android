package org.chargajoe.chajajwo;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;

/** First-party, opt-in measurement. No location, query text, fingerprint or admin key. */
final class AppAnalytics implements Application.ActivityLifecycleCallbacks {
    private static final String FILE="analytics-queue-v1.bin",PREFS="analytics-consent-v1";
    private final SupabaseApi api; private final SessionVault vault; private final SharedPreferences preferences;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService storage=Executors.newSingleThreadExecutor(),network=Executors.newSingleThreadExecutor();
    private final AtomicBoolean sending=new AtomicBoolean();
    final AnalyticsState state=new AnalyticsState("android",BuildConfig.VERSION_NAME,BuildConfig.DEBUG?"qa":"production");
    private final Map<Activity,String> screens=new WeakHashMap<>();
    private Activity active;private volatile long persistenceGeneration;private volatile boolean enabled;private long retryAfter;private int failures;
    volatile int deliveredEvents;volatile long lastDeliveredAt;private boolean promptShowing;
    private final Runnable heartbeat=new Runnable(){public void run(){if(state.foreground){state.tick(elapsed(),wall());persist();flush();main.postDelayed(this,30_000);}}};
    AppAnalytics(Application app,SupabaseApi api){
        this.api=api;vault=new SessionVault(app);preferences=app.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
        state.identity(api.userId(),elapsed(),wall());state.consent(preferences.getBoolean("allowed",false),elapsed(),wall());enabled=state.consent;
        if(enabled)state.restore(vault.read(FILE),wall());
        api.analyticsIdentityListener=()->main.post(()->{state.identity(api.userId(),elapsed(),wall());persist();flush();});
        app.registerActivityLifecycleCallbacks(this);
    }
    private static long elapsed(){return SystemClock.elapsedRealtime();}private static long wall(){return System.currentTimeMillis();}
    boolean allowed(){return preferences.getBoolean("allowed",false);}boolean chosen(){return preferences.contains("allowed");}
    void setConsent(boolean allow){
        preferences.edit().putBoolean("allowed",allow).apply();enabled=allow;persistenceGeneration++;state.consent(allow,elapsed(),wall());
        persist();if(allow)flush();
    }
    void screen(Activity activity,String name){screens.put(activity,name);if(active==activity){state.screen(name,elapsed(),wall());persist();flush();}}
    String defaultScreen(Activity a){
        if(a instanceof MainActivity)return ((MainActivity)a).analyticsScreen();
        if(a instanceof AnalyticsSettingsActivity)return "settings";
        if(a instanceof BuildingActivity)return a.getIntent().getBooleanExtra("cafes",false)?"cafes":"building";
        if(a instanceof StudyRoomsActivity||a instanceof StudyRoomWebActivity)return "studyrooms";
        if(a instanceof DirectionsActivity||a instanceof DirectionsPlannerActivity)return "directions";
        if(a instanceof TreasureActivity)return "treasure";return "other";
    }
    private boolean preview(Activity a){return BuildConfig.DEBUG&&a.getIntent().getBooleanExtra("preview_content",false);}
    @Override public void onActivityResumed(Activity a){
        active=a;if(preview(a))return;
        state.identity(api.userId(),elapsed(),wall());state.resume(screens.getOrDefault(a,defaultScreen(a)),elapsed(),wall());persist();flush();
        main.removeCallbacks(heartbeat);main.postDelayed(heartbeat,30_000);
        if(a instanceof MainActivity&&!chosen()&&!promptShowing)a.getWindow().getDecorView().post(()->{if(!a.isFinishing()&&active==a&&!chosen())prompt(a);});
    }
    @Override public void onActivityPaused(Activity a){if(active!=a)return;main.removeCallbacks(heartbeat);state.pause(elapsed(),wall());persist();flush();active=null;}
    private void prompt(Activity a){
        promptShowing=true;
        new AlertDialog.Builder(a).setTitle("더 나은 찾아줘를 위한 선택")
            .setMessage("화면 조회, 앱이 전면에 있는 이용시간, 앱 버전과 임의 방문 ID를 90일 동안 분석해 서비스를 개선합니다. 로그인하면 회원 ID와 연결됩니다. 위치·검색어·화면 내용은 보내지 않습니다.\n\n동의하지 않아도 모든 기능을 이용할 수 있고, 찾아줘 설정에서 언제든 바꿀 수 있습니다.")
            .setNegativeButton("허용 안 함",(d,w)->setConsent(false)).setPositiveButton("선택 동의",(d,w)->setConsent(true))
            .setCancelable(false).setOnDismissListener(d->promptShowing=false).show();
    }
    private void persist(){
        final long generation=persistenceGeneration;
        if(!enabled){storage.execute(()->vault.clear(FILE));return;}
        try{final JSONObject snapshot=state.persisted();storage.execute(()->{if(enabled&&generation==persistenceGeneration)try{vault.save(FILE,snapshot);}catch(Exception ignored){}});}catch(Exception ignored){}
    }
    void flush(){
        if(!enabled||elapsed()<retryAfter||!sending.compareAndSet(false,true))return;
        List<AnalyticsState.Event> events=state.batch(wall());if(events.isEmpty()){sending.set(false);return;}
        String owner=state.owner;JSONArray payload=new JSONArray();List<String> ids=new ArrayList<>();
        try{for(AnalyticsState.Event e:events){payload.put(e.payload());ids.add(e.id);}}catch(Exception e){sending.set(false);return;}
        network.execute(()->{SupabaseApi.AnalyticsDelivery result=api.analyticsIngest(payload,owner);main.post(()->{
            sending.set(false);
            if(result!=SupabaseApi.AnalyticsDelivery.RETRY){state.acknowledge(ids);failures=0;retryAfter=0;if(result==SupabaseApi.AnalyticsDelivery.ACCEPTED){deliveredEvents+=ids.size();lastDeliveredAt=wall();}persist();if(state.queued()>0)flush();}
            else{failures=Math.min(6,failures+1);retryAfter=elapsed()+Math.min(120_000,2000L*(1L<<failures));}
        });});
    }
    @Override public void onActivityDestroyed(Activity a){screens.remove(a);if(active==a){state.pause(elapsed(),wall());active=null;persist();}}
    @Override public void onActivityCreated(Activity a,Bundle b){} @Override public void onActivityStarted(Activity a){}
    @Override public void onActivityStopped(Activity a){} @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
}

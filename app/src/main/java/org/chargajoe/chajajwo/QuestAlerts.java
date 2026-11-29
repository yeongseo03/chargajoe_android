package org.chargajoe.chajajwo;

import android.Manifest;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.time.ZonedDateTime;
import java.util.*;
import org.json.*;

/**
 * Quiet quest notifications without a push server (docs/quest/README.md §6).
 * A 15-minute network job compares quest_feed snapshots on the device. Nearby alerts are
 * opt-in, capped per day, silent during the user's own classes and quiet hours, and the
 * timetable never leaves the phone. FCM replaces the polling once the server pipeline exists.
 */
public final class QuestAlerts {
    static final String NEARBY="quest_nearby",PROGRESS="quest_progress",DEAL="quest_deal";
    static final int JOB_ID=4107,RUN_ID=4108,DEAL_ID=4109,NEARBY_ID=4110;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("quest-alerts",0);}
    static boolean nearbyOn(Context c){return prefs(c).getBoolean("nearby",false);}
    static int minReward(Context c){return prefs(c).getInt("minReward",2000);}
    static boolean asked(Context c){return prefs(c).getBoolean("asked",false);}

    static void channels(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);if(m==null)return;
        NotificationChannel nearby=new NotificationChannel(NEARBY,"근처 부탁",NotificationManager.IMPORTANCE_DEFAULT);nearby.setDescription("내 동선과 겹치는 새 부탁 · 하루 최대 3개");
        NotificationChannel progress=new NotificationChannel(PROGRESS,"진행 중인 퀘스트",NotificationManager.IMPORTANCE_LOW);progress.setDescription("수락한 퀘스트의 단계");progress.setShowBadge(false);
        NotificationChannel deal=new NotificationChannel(DEAL,"내 부탁·사례",NotificationManager.IMPORTANCE_DEFAULT);deal.setDescription("수락·전달 확인·사례 약정");
        m.createNotificationChannels(Arrays.asList(nearby,progress,deal));
    }
    static boolean allowed(Context c){return Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;}

    static void schedule(Context c){
        channels(c);JobScheduler js=c.getSystemService(JobScheduler.class);if(js==null)return;
        for(JobInfo j:js.getAllPendingJobs())if(j.getId()==JOB_ID)return;
        js.schedule(new JobInfo.Builder(JOB_ID,new ComponentName(c,Job.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60*1000L).setPersisted(true).build());
    }

    static PendingIntent open(Context c,String questId){
        Intent i=new Intent(c,MainActivity.class).putExtra("questTab",true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);if(questId!=null)i.putExtra("quest",questId);
        return PendingIntent.getActivity(c,questId==null?0:questId.hashCode(),i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void post(Context c,int id,String channel,String title,String text,String questId,boolean ongoing){
        if(!allowed(c))return;NotificationManager m=c.getSystemService(NotificationManager.class);if(m==null)return;channels(c);
        Notification.Builder b=new Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_launcher_monochrome).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setColor(UiActivity.TEAL).setContentIntent(open(c,questId)).setAutoCancel(!ongoing).setOngoing(ongoing).setOnlyAlertOnce(true);
        m.notify(id,b.build());
    }

    /** One updating notification for the runner: 수락 → 픽업 → 전달 → 확인. */
    static void run(Context c,JSONObject q,int step){
        if(!allowed(c))return;NotificationManager m=c.getSystemService(NotificationManager.class);if(m==null)return;channels(c);
        if(step<=0||step>=4){m.cancel(RUN_ID);return;}
        String[] labels={"","수락했어요 · 픽업하러 가요","픽업했어요 · 전달지로 이동 중","전달했어요 · 의뢰인 확인을 기다려요"};
        String dropoff=q.optString("building",q.optString("place"));long deadline=q.optLong("deadline_ms");
        String text=dropoff+(deadline>0?" · "+QuestModel.clock(deadline)+"까지":"")+String.format(Locale.KOREA," · %,d원",q.optInt("reward"));
        Notification.Builder b=new Notification.Builder(c,PROGRESS).setSmallIcon(R.drawable.ic_launcher_monochrome).setContentTitle(labels[step]).setContentText(text).setColor(UiActivity.TEAL).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open(c,q.optString("id")));
        if(Build.VERSION.SDK_INT>=36){
            Notification.ProgressStyle style=new Notification.ProgressStyle().setProgressSegments(Arrays.asList(new Notification.ProgressStyle.Segment(1).setColor(UiActivity.TEAL),new Notification.ProgressStyle.Segment(1).setColor(UiActivity.TEAL),new Notification.ProgressStyle.Segment(1).setColor(UiActivity.TEAL)));
            style.setProgress(step-1).setStyledByProgress(true);b.setStyle(style);
        }else b.setProgress(3,step-1,false);
        m.notify(RUN_ID,b.build());
    }

    public static final class Job extends JobService {
        private Thread worker;
        @Override public boolean onStartJob(JobParameters params){
            worker=new Thread(()->{try{check(getApplicationContext());}catch(Exception ignored){}jobFinished(params,false);});worker.start();return true;
        }
        @Override public boolean onStopJob(JobParameters params){if(worker!=null)worker.interrupt();return true;}
    }

    static void check(Context c) throws Exception {
        SupabaseApi api=((ChajajwoApplication)c.getApplicationContext()).account();
        if(!api.ready()||!allowed(c))return;
        SharedPreferences p=prefs(c);SharedPreferences.Editor e=p.edit();
        JSONArray mine=api.array("quest_feed",CampusData.params("p_mine",true),true);
        for(int i=0;i<mine.length();i++){
            JSONObject q=QuestModel.parse(mine.getJSONObject(i));String id=q.optString("id");
            String state=q.optBoolean("is_mine")?q.optString("status")+"/"+q.optInt("participants"):q.optString("my_participation_status");
            String before=p.getString("s:"+id,null);e.putString("s:"+id,state);
            if(before==null||before.equals(state))continue;
            if(q.optBoolean("is_mine"))post(c,DEAL_ID,DEAL,"내 부탁에 소식이 있어요",q.optString("title")+" · 앱에서 진행 상황을 확인해 주세요",id,false);
            else if(state.equals("approved")){post(c,DEAL_ID,DEAL,"전달 완료! 감사 스탬프 +1",String.format(Locale.KOREA,"%s · 사례 %,d원은 의뢰인이 직접 송금해요",q.optString("title"),q.optInt("reward")),id,false);run(c,q,4);}
        }
        if(p.getBoolean("nearby",false)&&!quiet(c,ZonedDateTime.now(QuestModel.SEOUL))){
            String today=java.time.LocalDate.now(QuestModel.SEOUL).toString();int sent=today.equals(p.getString("day",""))?p.getInt("sent",0):0;
            if(sent<3){
                Set<String> seen=new HashSet<>(p.getStringSet("seen",new HashSet<>()));List<JSONObject> fresh=new ArrayList<>();
                JSONArray all=api.array("quest_feed",CampusData.params("p_mine",false),true);
                for(int i=0;i<all.length();i++){JSONObject q=QuestModel.parse(all.getJSONObject(i));
                    if(q.optBoolean("is_mine")||!q.optString("status").equals("open")||q.optInt("reward")<p.getInt("minReward",2000)||!seen.add(q.optString("id")))continue;
                    long left=QuestModel.minutesLeft(q.optLong("deadline_ms"),System.currentTimeMillis());if(left>=0&&left<10)continue;fresh.add(q);}
                if(fresh.size()==1){JSONObject q=fresh.get(0);post(c,NEARBY_ID,NEARBY,String.format(Locale.KOREA,"%s · %,d원",q.optString("place"),q.optInt("reward")),q.optString("title"),q.optString("id"),false);sent++;}
                else if(fresh.size()>1){post(c,NEARBY_ID,NEARBY,"새 부탁 "+fresh.size()+"개","가장 높은 사례 "+String.format(Locale.KOREA,"%,d원",fresh.stream().mapToInt(q->q.optInt("reward")).max().orElse(0)),null,false);sent++;}
                if(seen.size()>300)seen.clear();e.putStringSet("seen",seen).putString("day",today).putInt("sent",sent);
            }
        }
        e.apply();
    }
    /** Quiet hours 23–08 and, unless disabled, the user's own class times. */
    static boolean quiet(Context c,ZonedDateTime now){
        int h=now.getHour();if(h>=23||h<8)return true;
        if(!prefs(c).getBoolean("classQuiet",true))return false;
        int day=CampusPlanner.weekday(now),minute=h*60+now.getMinute();
        for(JSONObject k:new CampusPlanner(c).classes())if(k.optInt("weekday")==day&&k.optInt("startMinute")<=minute&&minute<k.optInt("endMinute"))return true;
        return false;
    }
}

package org.chargajoe.chajajwo;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import org.json.JSONObject;

/** Cancels visits created by older APKs without touching timetable/favorite data. */
final class RetiredVisitReminders {
    static final String MIGRATED="visit-reminders-retired-v1";
    static void clear(Context context){
        SharedPreferences prefs=context.getSharedPreferences("campus-planner",0);
        if(prefs.getBoolean(MIGRATED,false))return;
        try{
            JSONObject data=new JSONObject(prefs.getString("cj_campus_planner_v1","{}"));
            AlarmManager alarms=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
            NotificationManager notifications=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
            for(JSONObject task:PlaceDirectory.rows(data.optJSONArray("tasks"))){
                String id=task.optString("id");if(id.isEmpty())continue;
                Intent intent=new Intent().setClassName(context.getPackageName(),context.getPackageName()+".VisitReminderReceiver")
                    .setAction("org.chargajoe.VISIT").setData(Uri.parse("chargajoe-visit:"+id));
                PendingIntent alarm=PendingIntent.getBroadcast(context,0,intent,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
                if(alarm!=null){alarms.cancel(alarm);alarm.cancel();}
                notifications.cancel(id,0);
                Intent open=new Intent(context,MainActivity.class).setAction("visit:"+id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
                PendingIntent tap=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
                if(tap!=null)tap.cancel();
                task.put("reminderEnabled",false);
            }
            notifications.deleteNotificationChannel("campus-visits");
            prefs.edit().putString("cj_campus_planner_v1",data.toString()).putBoolean(MIGRATED,true).commit();
        }catch(Exception error){android.util.Log.w("CampusPlanner","Retired reminder cleanup will retry on next launch",error);}
    }
}

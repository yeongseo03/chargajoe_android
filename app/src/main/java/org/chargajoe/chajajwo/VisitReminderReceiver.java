package org.chargajoe.chajajwo;

import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.JSONObject;

public final class VisitReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){CampusPlanner planner=new CampusPlanner(context);if(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())||Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())){planner.restoreReminders();return;}String id=intent.getStringExtra("task");for(JSONObject t:planner.tasks())if(t.optString("id").equals(id)&&t.optBoolean("reminderEnabled")&&!t.optBoolean("completed")){
        NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);nm.createNotificationChannel(new NotificationChannel("campus-visits","방문 알림",NotificationManager.IMPORTANCE_DEFAULT));
        Intent open=new Intent(context,MainActivity.class).putExtra("visit_building",t.optString("buildingID")).setAction("visit:"+id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent action=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(context,"campus-visits").setSmallIcon(R.drawable.ic_map_pin).setContentTitle("방문할 시간이에요").setContentText(t.optString("title")+(t.optString("location").isEmpty()?"":" · "+t.optString("location"))).setContentIntent(action).setAutoCancel(true).build();
        if(Build.VERSION.SDK_INT<33||context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED)nm.notify(id,0,n);
        try{t.put("reminderEnabled",false);}catch(Exception ignored){}planner.replaceTask(t);break;
    }}
}

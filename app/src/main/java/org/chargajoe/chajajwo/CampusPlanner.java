package org.chargajoe.chajajwo;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Seoul-local planner, matching CampusPlanning's half-open intervals. */
final class CampusPlanner {
    private final Context context;private JSONObject data;
    CampusPlanner(Context c){context=c.getApplicationContext();try{data=new JSONObject(context.getSharedPreferences("campus-planner",0).getString("cj_campus_planner_v1","{}"));}catch(Exception e){data=new JSONObject();}}
    static final class Range {final int start,end;Range(int a,int b){start=a;end=b;}String label(){return time(start)+" – "+time(end);}}
    static String time(int minute){return String.format(Locale.KOREA,"%02d:%02d",minute/60,minute%60);}
    static int nowMinute(){ZonedDateTime now=ZonedDateTime.now(AppData.SEOUL);return now.getHour()*60+now.getMinute();}
    static int weekday(ZonedDateTime date){return date.getDayOfWeek().getValue()%7+1;}
    static String day(int d){return new String[]{"일","월","화","수","목","금","토"}[Math.floorMod(d-1,7)];}
    static String dateLabel(long millis){return Instant.ofEpochMilli(millis).atZone(AppData.SEOUL).format(DateTimeFormatter.ofPattern("M월 d일 (E) HH:mm",Locale.KOREAN));}
    static boolean validClass(JSONObject c){return c!=null&&!c.optString("title").trim().isEmpty()&&c.optString("title").length()<=80&&c.optInt("weekday")>=1&&c.optInt("weekday")<=7&&c.optInt("startMinute",-1)>=0&&c.optInt("startMinute")<1440&&c.optInt("endMinute")<=1440&&c.optInt("endMinute")>c.optInt("startMinute");}
    static boolean validTask(JSONObject t){return t!=null&&!t.optString("title").trim().isEmpty()&&t.optString("title").length()<=120&&t.has("due")&&Double.isFinite(t.optDouble("due"));}
    List<JSONObject> classes(){List<JSONObject> out=PlaceDirectory.rows(data.optJSONArray("classes"));out.removeIf(c->!validClass(c));out.sort(Comparator.comparingInt((JSONObject c)->c.optInt("weekday")).thenComparingInt(c->c.optInt("startMinute")));return out;}
    List<JSONObject> tasks(){List<JSONObject> out=PlaceDirectory.rows(data.optJSONArray("tasks"));out.removeIf(t->!validTask(t));out.sort(Comparator.comparingLong(t->t.optLong("due")));return out;}
    List<JSONObject> tasks(JSONObject b,boolean completed){List<JSONObject> out=tasks();out.removeIf(t->!t.optString("buildingID").equals(b.optString("id"))||t.optBoolean("completed")!=completed);return out;}
    boolean favorite(JSONObject b){return PlaceDirectory.strings(data.optJSONArray("favoriteBuildings")).contains(b.optString("id"));}
    void toggleFavorite(JSONObject b){Set<String> ids=new HashSet<>(PlaceDirectory.strings(data.optJSONArray("favoriteBuildings")));if(!ids.add(b.optString("id")))ids.remove(b.optString("id"));put("favoriteBuildings",new JSONArray(ids));save();}
    void put(String key,Object value){try{data.put(key,value);}catch(JSONException e){throw new IllegalArgumentException(e);}}
    void save(){context.getSharedPreferences("campus-planner",0).edit().putString("cj_campus_planner_v1",data.toString()).apply();}
    static boolean conflicts(JSONObject candidate,List<JSONObject> classes){for(JSONObject c:classes)if(validClass(c)&&!c.optString("id").equals(candidate.optString("id"))&&c.optInt("weekday")==candidate.optInt("weekday")&&candidate.optInt("startMinute")<c.optInt("endMinute")&&c.optInt("startMinute")<candidate.optInt("endMinute"))return true;return false;}
    boolean upsertClass(JSONObject c){if(!validClass(c)||conflicts(c,classes()))return false;List<JSONObject> values=classes();values.removeIf(v->v.optString("id").equals(c.optString("id")));values.add(c);put("classes",new JSONArray(values));save();return true;}
    void removeClass(String id){List<JSONObject> values=classes();values.removeIf(v->v.optString("id").equals(id));put("classes",new JSONArray(values));save();}
    void upsertTask(JSONObject t){if(!validTask(t))return;cancel(t.optString("id"));try{t.put("reminderEnabled",false);}catch(Exception ignored){}List<JSONObject> values=tasks();values.removeIf(v->v.optString("id").equals(t.optString("id")));values.add(t);put("tasks",new JSONArray(values));save();}
    void complete(JSONObject t){try{t.put("completed",!t.optBoolean("completed"));if(t.optBoolean("completed")){cancel(t.optString("id"));t.put("reminderEnabled",false);}}catch(Exception ignored){}replaceTask(t);}
    void replaceTask(JSONObject t){List<JSONObject> values=tasks();values.removeIf(v->v.optString("id").equals(t.optString("id")));values.add(t);put("tasks",new JSONArray(values));save();}
    void removeTask(String id){cancel(id);List<JSONObject> values=tasks();values.removeIf(t->t.optString("id").equals(id));put("tasks",new JSONArray(values));save();}
    PendingIntent alarm(String id){Intent intent=new Intent(context,VisitReminderReceiver.class).setAction("org.chargajoe.VISIT").setData(Uri.parse("chargajoe-visit:"+id)).putExtra("task",id);return PendingIntent.getBroadcast(context,0,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    void cancel(String id){((AlarmManager)context.getSystemService(Context.ALARM_SERVICE)).cancel(alarm(id));((NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(id,0);}
    String toggleReminder(JSONObject t){if(t.optBoolean("reminderEnabled")){cancel(t.optString("id"));try{t.put("reminderEnabled",false);}catch(Exception ignored){}replaceTask(t);return "";}if(t.optBoolean("completed"))return "완료한 할 일에는 알림을 설정할 수 없어요.";if(t.optLong("due")<=System.currentTimeMillis()+60000)return "알림은 1분 이후 시간으로 설정해 주세요.";NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);if(!nm.areNotificationsEnabled())return "알림이 꺼져 있어요. Android 설정에서 찾아줘 알림을 허용해 주세요.";try{AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);if(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms())am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t.optLong("due"),alarm(t.optString("id")));else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t.optLong("due"),alarm(t.optString("id")));t.put("reminderEnabled",true);replaceTask(t);return Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()?"방문 알림을 켰어요. 정확한 알림 권한이 없으면 절전 상태에서 알림이 늦어질 수 있어요.":"";}catch(Exception e){return "알림을 저장하지 못했어요. 잠시 후 다시 시도해 주세요.";}}
    void restoreReminders(){for(JSONObject t:tasks())if(t.optBoolean("reminderEnabled")){
        if(t.optBoolean("completed")||t.optLong("due")<=System.currentTimeMillis()){cancel(t.optString("id"));try{t.put("reminderEnabled",false);}catch(Exception ignored){}replaceTask(t);continue;}
        try{AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);if(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms())am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t.optLong("due"),alarm(t.optString("id")));else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t.optLong("due"),alarm(t.optString("id")));}catch(SecurityException ignored){}
    }}

    static List<Range> freeRanges(List<JSONObject> classes,int day,Range window,int minimum){List<Range> out=new ArrayList<>();if(day<1||day>7||window.start<0||window.end>1440||window.start>=window.end||minimum<=0)return out;List<JSONObject> sorted=new ArrayList<>(classes);sorted.removeIf(c->!validClass(c)||c.optInt("weekday")!=day||c.optInt("endMinute")<=window.start||c.optInt("startMinute")>=window.end);sorted.sort(Comparator.comparingInt(c->c.optInt("startMinute")));int cursor=window.start;for(JSONObject c:sorted){if(c.optInt("startMinute")-cursor>=minimum)out.add(new Range(cursor,Math.min(c.optInt("startMinute"),window.end)));cursor=Math.max(cursor,c.optInt("endMinute"));}if(window.end-cursor>=minimum)out.add(new Range(cursor,window.end));return out;}
    static List<Range> parseHours(String text){List<Range> out=new ArrayList<>();Matcher m=Pattern.compile("(\\d{1,2}):(\\d{2})\\s*[-–~]\\s*(\\d{1,2}):(\\d{2})").matcher(text);while(m.find()){int a=Integer.parseInt(m.group(1)),b=Integer.parseInt(m.group(2)),c=Integer.parseInt(m.group(3)),d=Integer.parseInt(m.group(4));int start=a*60+b,end=c*60+d;if(b<60&&d<60&&start<end&&end<=1440)out.add(new Range(start,end));}return out;}
    static List<Range> visitRanges(List<JSONObject> classes,int day,List<Range> hours,int after){List<Range> sorted=new ArrayList<>(hours);sorted.removeIf(r->r.start<0||r.end>1440||r.start>=r.end);sorted.sort(Comparator.comparingInt(r->r.start));List<Range> merged=new ArrayList<>();for(Range r:sorted){if(!merged.isEmpty()&&r.start<=merged.get(merged.size()-1).end){Range old=merged.remove(merged.size()-1);merged.add(new Range(old.start,Math.max(old.end,r.end)));}else merged.add(r);}List<Range> result=new ArrayList<>();for(Range r:merged)result.addAll(freeRanges(classes,day,new Range(Math.max(after,r.start),r.end),30));return result;}
    static JSONObject nextClass(List<JSONObject> classes,ZonedDateTime date){int day=weekday(date),minute=date.getHour()*60+date.getMinute();return classes.stream().filter(c->validClass(c)&&c.optInt("weekday")==day&&c.optInt("startMinute")>minute).min(Comparator.comparingInt(c->c.optInt("startMinute"))).orElse(null);}
}

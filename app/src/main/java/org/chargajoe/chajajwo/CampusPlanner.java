package org.chargajoe.chajajwo;

import android.content.*;
import java.time.*;
import java.util.*;
import org.json.*;

/** Device-local timetable and building favorites. */
final class CampusPlanner {
    private final Context context;private JSONObject data;
    CampusPlanner(Context c){context=c.getApplicationContext();try{data=new JSONObject(context.getSharedPreferences("campus-planner",0).getString("cj_campus_planner_v1","{}"));}catch(Exception e){data=new JSONObject();}}
    static String time(int minute){return String.format(Locale.KOREA,"%02d:%02d",minute/60,minute%60);}
    static int weekday(ZonedDateTime date){return date.getDayOfWeek().getValue()%7+1;}
    static String day(int d){return new String[]{"일","월","화","수","목","금","토"}[Math.floorMod(d-1,7)];}
    static boolean validClass(JSONObject c){return c!=null&&!c.optString("title").trim().isEmpty()&&c.optString("title").length()<=80&&c.optInt("weekday")>=1&&c.optInt("weekday")<=7&&c.optInt("startMinute",-1)>=0&&c.optInt("startMinute")<1440&&c.optInt("endMinute")<=1440&&c.optInt("endMinute")>c.optInt("startMinute");}
    List<JSONObject> classes(){List<JSONObject> out=PlaceDirectory.rows(data.optJSONArray("classes"));out.removeIf(c->!validClass(c));out.sort(Comparator.comparingInt((JSONObject c)->c.optInt("weekday")).thenComparingInt(c->c.optInt("startMinute")));return out;}
    boolean favorite(JSONObject b){return PlaceDirectory.strings(data.optJSONArray("favoriteBuildings")).contains(b.optString("id"));}
    void toggleFavorite(JSONObject b){Set<String> ids=new HashSet<>(PlaceDirectory.strings(data.optJSONArray("favoriteBuildings")));if(!ids.add(b.optString("id")))ids.remove(b.optString("id"));put("favoriteBuildings",new JSONArray(ids));save();}
    void put(String key,Object value){try{data.put(key,value);}catch(JSONException e){throw new IllegalArgumentException(e);}}
    void save(){context.getSharedPreferences("campus-planner",0).edit().putString("cj_campus_planner_v1",data.toString()).apply();}
    static boolean conflicts(JSONObject candidate,List<JSONObject> classes){for(JSONObject c:classes)if(validClass(c)&&!c.optString("id").equals(candidate.optString("id"))&&c.optInt("weekday")==candidate.optInt("weekday")&&candidate.optInt("startMinute")<c.optInt("endMinute")&&c.optInt("startMinute")<candidate.optInt("endMinute"))return true;return false;}
    boolean upsertClass(JSONObject c){if(!validClass(c)||conflicts(c,classes()))return false;List<JSONObject> values=classes();values.removeIf(v->v.optString("id").equals(c.optString("id")));values.add(c);put("classes",new JSONArray(values));save();return true;}
    void removeClass(String id){List<JSONObject> values=classes();values.removeIf(v->v.optString("id").equals(id));put("classes",new JSONArray(values));save();}
    static JSONObject nextClass(List<JSONObject> classes,ZonedDateTime date){int day=weekday(date),minute=date.getHour()*60+date.getMinute();return classes.stream().filter(c->validClass(c)&&c.optInt("weekday")==day&&c.optInt("startMinute")>minute).min(Comparator.comparingInt(c->c.optInt("startMinute"))).orElse(null);}
}

package org.chargajoe.chajajwo;

import android.content.Context;
import android.location.Location;
import java.util.*;
import org.json.JSONObject;

final class TreasureStore {
    static final double RADIUS=50;
    private final android.content.SharedPreferences prefs;
    final List<JSONObject> all;
    TreasureStore(Context c){prefs=c.getSharedPreferences("campus-treasures",0);all=PlaceDirectory.rows(PlaceDirectory.array(c,"landmarks.json"));}
    JSONObject find(String id){for(JSONObject t:all)if(t.optString("id").equals(id))return t;return null;}
    Set<String> collected(){return new HashSet<>(prefs.getStringSet("collectedLandmarks",Collections.emptySet()));}
    int count(){Set<String> ids=collected();int count=0;for(JSONObject t:all)if(ids.contains(t.optString("id")))count++;return count;}
    boolean has(JSONObject t){return collected().contains(t.optString("id"));}
    void collect(JSONObject t){Set<String> ids=collected();ids.add(t.optString("id"));prefs.edit().putStringSet("collectedLandmarks",ids).apply();}
    static double distance(JSONObject t,double lat,double lng){return Math.hypot((lat-t.optDouble("latitude"))*111195,(lng-t.optDouble("longitude"))*111195*Math.cos(Math.toRadians(t.optDouble("latitude"))));}
    static boolean nearby(JSONObject t,double lat,double lng){return BuildingCatalog.validCoordinate(lat,lng)&&distance(t,lat,lng)<=RADIUS;}
    List<JSONObject> nearby(Location location){List<JSONObject> out=new ArrayList<>();if(location==null)return out;for(JSONObject t:all)if(!has(t)&&nearby(t,location.getLatitude(),location.getLongitude()))out.add(t);out.sort(Comparator.comparingDouble(t->distance(t,location.getLatitude(),location.getLongitude())));return out;}
    static String grade(JSONObject t){switch(t.optString("grade")){case "rare":return "희귀";case "legendary":return "전설";default:return "일반";}}
    static int color(JSONObject t){switch(t.optString("grade")){case "rare":return 0xFF2F6FE4;case "legendary":return 0xFFB8860B;default:return 0xFF7C838C;}}
}

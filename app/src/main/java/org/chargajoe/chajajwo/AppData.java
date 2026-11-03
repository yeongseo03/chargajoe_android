package org.chargajoe.chajajwo;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** iOS Store/DiningData 기반의 기기 저장 체험 자료. 서버 제출은 별도 SupabaseApi에서 명시적으로 처리한다. */
final class AppData {
    static final String[] KINDS = {"지갑", "전자기기", "학생증", "우산", "의류", "가방", "기타"};
    static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    static final String ENDPOINT = BuildConfig.MEALS_ENDPOINT;
    final Context context;
    final List<Place> places = new ArrayList<>();
    final List<Item> items = new ArrayList<>();
    final List<Lost> lost = new ArrayList<>();
    final List<Claim> claims = new ArrayList<>();
    final Set<String> claimed = new HashSet<>();
    JSONObject dining = new JSONObject();
    final Map<String,List<JSONObject>> menuIndex=new HashMap<>();

    static final class Place {
        String id, type, name, building, storage;
        double lat, lng;
        Place(String id, String type, String name, double lat, double lng, String building, String storage) {
            this.id=id; this.type=type; this.name=name; this.lat=lat; this.lng=lng;
            this.building=building; this.storage=storage;
        }
    }
    static final class Item {
        String id, hub, kind, title, feat, found, photo;
        long at;
        Item(JSONObject j) {
            id=j.optString("id"); hub=j.optString("hub"); kind=j.optString("kind");
            title=j.optString("title"); feat=j.optString("feat"); found=j.optString("found");
            photo=j.optString("photo"); at=j.optLong("at");
        }
        JSONObject json() {
            JSONObject j=new JSONObject();
            try { j.put("id",id); j.put("hub",hub); j.put("kind",kind); j.put("title",title);
                j.put("feat",feat); j.put("found",found); j.put("photo",photo); j.put("at",at); } catch(Exception ignored) {}
            return j;
        }
    }
    static final class Lost {
        String id, kind, place, date, feat;
        Lost(JSONObject j) { id=j.optString("id"); kind=j.optString("kind"); place=j.optString("place"); date=j.optString("date"); feat=j.optString("feat"); }
        JSONObject json() { JSONObject j=new JSONObject(); try { j.put("id",id); j.put("kind",kind); j.put("place",place); j.put("date",date); j.put("feat",feat); } catch(Exception ignored) {} return j; }
    }
    static final class Claim {
        String id, itemId, title, hub, secret, contact;
        long at; boolean done;
        Claim(JSONObject j) { id=j.optString("id"); itemId=j.optString("itemId"); title=j.optString("title"); hub=j.optString("hub"); secret=j.optString("secret"); contact=j.optString("contact"); at=j.optLong("at"); done=j.optBoolean("done"); }
        JSONObject json() { JSONObject j=new JSONObject(); try { j.put("id",id); j.put("itemId",itemId); j.put("title",title); j.put("hub",hub); j.put("secret",secret); j.put("contact",contact); j.put("at",at); j.put("done",done); } catch(Exception ignored) {} return j; }
    }

    AppData(Context context) {
        this.context=context.getApplicationContext();
        try (InputStream in=context.getAssets().open("meals.json")) { dining=validDining(new JSONObject(read(in))); } catch(Exception ignored) {}
        buildPlaces();
        try (InputStream in=context.openFileInput("meals-cache.json")) {
            JSONObject cached=validDining(new JSONObject(read(in)));
            if (cached.optString("generatedAt").compareTo(dining.optString("generatedAt"))>0) dining=cached;
        } catch(Exception ignored) {}
        indexMenus();
    }
    void indexMenus(){
        menuIndex.clear();JSONArray menus=dining.optJSONArray("menus");
        if(menus!=null)for(int i=0;i<menus.length();i++){JSONObject m=menus.optJSONObject(i);if(m!=null)menuIndex.computeIfAbsent(m.optString("building"),k->new ArrayList<>()).add(m);}
    }
    static String read(InputStream in) throws Exception {
        ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] b=new byte[8192]; int n;
        while((n=in.read(b))!=-1) out.write(b,0,n);
        return out.toString(StandardCharsets.UTF_8.name());
    }
    static JSONObject validDining(JSONObject j) {
        return j.optInt("schemaVersion")==1 && j.optJSONArray("restaurants")!=null && j.optJSONArray("menus")!=null && j.optJSONArray("menus").length()>0 ? j : new JSONObject();
    }
    void updateDining(JSONObject fresh) {
        fresh=validDining(fresh);
        if (fresh.length()==0 || fresh.optString("generatedAt").compareTo(dining.optString("generatedAt"))<0) return;
        try {
            JSONArray dates=dining.optJSONArray("dates"),newDates=fresh.optJSONArray("dates");
            if(dates!=null&&newDates!=null&&newDates.length()<dates.length()){
                Set<String> replaced=new HashSet<>();for(int i=0;i<newDates.length();i++)replaced.add(newDates.optString(i));
                JSONArray merged=new JSONArray(),old=dining.optJSONArray("menus"),current=fresh.optJSONArray("menus");
                for(int i=0;i<old.length();i++){JSONObject m=old.optJSONObject(i);if(m.isNull("date")||!replaced.contains(m.optString("date")))merged.put(m);}
                for(int i=0;i<current.length();i++)merged.put(current.optJSONObject(i));
                fresh.put("dates",dates).put("menus",merged);
            }
        }catch(Exception ignored){}
        dining=fresh;indexMenus();
        try { AtomicFile file=new AtomicFile(new File(context.getFilesDir(),"meals-cache.json"));
            java.io.FileOutputStream out=file.startWrite();
            try { out.write(fresh.toString().getBytes(StandardCharsets.UTF_8)); file.finishWrite(out); }
            catch(Exception e) { file.failWrite(out); }
        } catch(Exception ignored) {}
    }
    void buildPlaces() {
        // iOS처럼 번들 식당 목록을 건물 단위로 묶는다. 새 식당 건물은 앱 업데이트 시 반영된다.
        Map<String,List<JSONObject>> groups=new LinkedHashMap<>(); JSONArray rs=dining.optJSONArray("restaurants");
        if(rs!=null) for(int i=0;i<rs.length();i++) {
            JSONObject r=rs.optJSONObject(i); if(r==null || r.isNull("latitude") || r.isNull("longitude")) continue;
            String b=r.optString("building"); if(b.isEmpty()) continue;
            groups.computeIfAbsent(b,k->new ArrayList<>()).add(r);
        }
        for(Map.Entry<String,List<JSONObject>> e:groups.entrySet()) {
            JSONObject first=e.getValue().get(0); String b=e.getKey();
            Set<String> heads=new HashSet<>();
            for(JSONObject restaurant:e.getValue()){
                String unit=restaurant.optString("unit").trim();heads.add(unit.isEmpty()?unit:unit.split("\\s+")[0]);
            }
            String name=e.getValue().size()==1?first.optString("unit"):heads.size()==1?heads.iterator().next():first.optString("buildingName",b);
            if(b.equals("75-1동")) name="75-1 식당가";
            places.add(new Place("meal-"+b,"food",name,first.optDouble("latitude"),first.optDouble("longitude"),b,""));
        }

    }
    Place place(String id) { for(Place p:places) if(p.id.equals(id)) return p; return places.isEmpty()?null:places.get(0); }
    List<Place> hubs() { List<Place> r=new ArrayList<>(); for(Place p:places) if(p.type.equals("hub")) r.add(p); return r; }
    List<Item> visibleItems() { List<Item> r=new ArrayList<>(); for(Item i:items) if(!claimed.contains(i.id)) r.add(i); r.sort((a,b)->Long.compare(b.at,a.at)); return r; }
    List<Item> hubItems(String hub) { List<Item> r=new ArrayList<>(); for(Item i:visibleItems()) if(i.hub.equals(hub)) r.add(i); return r; }
    List<Item> matches() {
        List<Item> r=new ArrayList<>(); for(Item i:visibleItems()) for(Lost l:lost) {
            try { long earliest=LocalDate.parse(l.date).minusDays(3).atStartOfDay(SEOUL).toInstant().toEpochMilli();
                if(i.kind.equals(l.kind) && i.at>=earliest) {r.add(i);break;} } catch(Exception ignored) {}
        } return r;
    }
    void loadLocal() {
        try(InputStream in=context.openFileInput("private-data.json")) {
            JSONObject j=new JSONObject(read(in)); readArray(j.optJSONArray("items"), items, Item::new);
            readArray(j.optJSONArray("lost"), lost, Lost::new); readArray(j.optJSONArray("claims"), claims, Claim::new);
            JSONArray a=j.optJSONArray("claimed"); if(a!=null) for(int i=0;i<a.length();i++) claimed.add(a.optString(i));
        } catch(Exception ignored) {}
    }
    interface Factory<T> { T create(JSONObject j); }
    static <T> void readArray(JSONArray a,List<T> into,Factory<T> factory) { if(a!=null) for(int i=0;i<a.length();i++) { JSONObject j=a.optJSONObject(i); if(j!=null) into.add(factory.create(j)); } }
    void save() {
        JSONObject j=new JSONObject(); JSONArray ia=new JSONArray(),la=new JSONArray(),ca=new JSONArray(),da=new JSONArray();
        for(Item i:items) ia.put(i.json()); for(Lost l:lost) la.put(l.json()); for(Claim c:claims) ca.put(c.json()); for(String id:claimed) da.put(id);
        try { j.put("items",ia); j.put("lost",la); j.put("claims",ca); j.put("claimed",da);
            AtomicFile file=new AtomicFile(new File(context.getFilesDir(),"private-data.json")); java.io.FileOutputStream out=file.startWrite();
            try {out.write(j.toString().getBytes(StandardCharsets.UTF_8)); file.finishWrite(out);} catch(Exception e){file.failWrite(out);}
        } catch(Exception ignored) {}
    }
    void eraseAll() { items.clear(); lost.clear(); claims.clear(); claimed.clear(); save(); }
    List<JSONObject> menus(Place p,LocalDate date,String meal,boolean court) {
        List<JSONObject> result=new ArrayList<>(); Set<String> seen=new HashSet<>();
        if(p==null) return result;
        for(JSONObject m:menuIndex.getOrDefault(p.building,Collections.emptyList())) { if((!m.isNull("date") && !m.optString("date").isEmpty() && !date.toString().equals(m.optString("date")))) continue;
            String unit=m.optString("unit"); boolean isCourt=isFoodCourt(unit); if(isCourt!=court || (!court && !meal.equals(m.optString("meal")))) continue;
            String key=unit+"|"+m.optString("name")+"|"+m.optInt("priceWon"); if(seen.add(key)) result.add(m);
        } return result;
    }
    boolean hasFoodCourt(Place p) { JSONArray a=dining.optJSONArray("restaurants"); if(a!=null) for(int i=0;i<a.length();i++){JSONObject j=a.optJSONObject(i); if(j!=null && p.building.equals(j.optString("building")) && isFoodCourt(j.optString("unit"))) return true;} return false; }
    static boolean isFoodCourt(String u) {return u.equals("버거운버거") || u.startsWith("4층 푸드코드 ") || u.startsWith("220동식당 ");}
    static String stall(String u) {return u.replaceFirst("^4층 푸드코드 ","").replaceFirst("^220동식당 ","");}
    String hours(Place p,LocalDate day,String meal,Boolean court) {
        JSONArray rs=dining.optJSONArray("restaurants"); Set<String> ranges=new TreeSet<>(); boolean closed=false, anyRange=false;
        Pattern time=Pattern.compile("(\\d{1,2})\\s*:\\s*(\\d{2})\\s*-\\s*(\\d{1,2})\\s*:\\s*(\\d{2})");
        if(rs!=null) for(int i=0;i<rs.length();i++) {
            JSONObject r=rs.optJSONObject(i);if(r==null||!p.building.equals(r.optString("building"))||court!=null&&isFoodCourt(r.optString("unit"))!=court)continue;
            String schedule=day.getDayOfWeek()==DayOfWeek.SUNDAY?r.optString("holidayHours"):day.getDayOfWeek()==DayOfWeek.SATURDAY?r.optString("saturdayHours"):r.optString("weekdayHours");
            closed|=schedule.contains("휴관");Matcher m=time.matcher(schedule.replaceAll("\\([^)]*\\)"," "));
            while(m.find()){anyRange=true;int start=Integer.parseInt(m.group(1));if(meal!=null && ((meal.equals("BREAKFAST")&&start>=10)||(meal.equals("LUNCH")&&(start<10||start>=16))||(meal.equals("DINNER")&&start<16)))continue;
                ranges.add(String.format(java.util.Locale.KOREAN,"%02d:%s–%02d:%s",start,m.group(2),Integer.parseInt(m.group(3)),m.group(4)));}
        }
        if(!ranges.isEmpty())return String.join(meal==null?" ":" · ",ranges);
        if(meal!=null && anyRange)return "운영 없음";
        return closed?"휴무":"업데이트 필요";
    }
}

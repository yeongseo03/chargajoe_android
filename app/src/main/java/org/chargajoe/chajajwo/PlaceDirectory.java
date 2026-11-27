package org.chargajoe.chajajwo;

import android.content.Context;
import java.util.*;
import org.json.*;

/** Offline joins use official building numbers; no guessed shop coordinates. */
final class PlaceDirectory {
    static final String[] KINDS={"약국","편의점","카페","식당","은행·ATM","서점·문구","건강·의료","기타 시설"};
    final BuildingCatalog catalog;
    final List<JSONObject> labs,venues,photos;
    final List<Amenity> amenities=new ArrayList<>();
    static List<JSONObject> rows(JSONArray array){List<JSONObject> out=new ArrayList<>();if(array!=null)for(int i=0;i<array.length();i++){JSONObject o=array.optJSONObject(i);if(o!=null)out.add(o);}return out;}
    static JSONArray array(Context c,String file){try{return new JSONArray(CampusData.read(c,file));}catch(Exception e){return new JSONArray();}}
    static JSONObject object(Context c,String file){try{return new JSONObject(CampusData.read(c,file));}catch(Exception e){return new JSONObject();}}
    static String str(JSONObject o,String key){return BuildingCatalog.text(o,key);}
    static String first(String... values){for(String s:values)if(s!=null&&!s.isEmpty())return s;return "";}
    PlaceDirectory(Context c,BuildingCatalog catalog){
        this.catalog=catalog;Set<String> numbers=new HashSet<>();for(JSONObject b:catalog.all())numbers.add(str(b,"number"));
        labs=rows(object(c,"research_labs.json").optJSONArray("labs"));labs.removeIf(o->!numbers.contains(str(o,"buildingNumber")));
        venues=rows(object(c,"campus_venues.json").optJSONArray("venues"));venues.removeIf(o->!numbers.contains(str(o,"buildingNumber")));
        photos=rows(array(c,"building_photos.json"));Map<String,JSONObject> info=new HashMap<>();
        for(JSONObject o:rows(object(c,"campus_amenity_details.json").optJSONArray("facilities")))info.put(str(o,"facilityID"),o);
        for(JSONObject b:catalog.all()){
            JSONObject details=b.optJSONObject("details");if(details==null)continue;
            for(JSONObject f:rows(details.optJSONArray("facilities"))){
                JSONObject supplement=info.get(str(f,"id"));if(supplement!=null&&!str(supplement,"buildingNumber").equals(str(b,"number")))supplement=null;
                JSONObject venue=null;for(JSONObject v:venues(b)){
                    List<String> aliases=strings(v.optJSONArray("aliases"));aliases.add(str(v,"name"));
                    if(aliases.stream().anyMatch(alias->BuildingCatalog.normalize(alias).equals(BuildingCatalog.normalize(str(f,"name"))))){venue=v;break;}
                }amenities.add(new Amenity(b,f,supplement,venue));
            }
        }
        amenities.sort((a,b)->{int n=natural(BuildingCatalog.title(a.building),BuildingCatalog.title(b.building));if(n!=0)return n;n=Integer.compare(floorOrder(a.floor()),floorOrder(b.floor()));return n==0?natural(a.name(),b.name()):n;});
    }
    private static final ThreadLocal<java.text.Collator> COLLATOR=ThreadLocal.withInitial(()->java.text.Collator.getInstance(Locale.KOREAN));
    static int natural(String a,String b){java.text.Collator collator=COLLATOR.get();java.util.regex.Pattern p=java.util.regex.Pattern.compile("\\d+|\\D+");java.util.regex.Matcher x=p.matcher(a),y=p.matcher(b);while(x.find()&&y.find()){String s=x.group(),t=y.group();int n;if(Character.isDigit(s.charAt(0))&&Character.isDigit(t.charAt(0)))n=new java.math.BigInteger(s).compareTo(new java.math.BigInteger(t));else n=collator.compare(s,t);if(n!=0)return n;}return collator.compare(a,b);}
    static List<String> strings(JSONArray a){List<String> out=new ArrayList<>();if(a!=null)for(int i=0;i<a.length();i++)out.add(a.optString(i));return out;}
    static boolean matches(String query,String... fields){List<String> values=new ArrayList<>();for(String f:fields)values.add(BuildingCatalog.normalize(f));for(String term:query.trim().split("\\s+")){String key=BuildingCatalog.normalize(term);if(!key.isEmpty()&&values.stream().noneMatch(v->v.contains(key)))return false;}return true;}
    static String kind(String category){switch(category){case "약국":case "편의점":case "카페":return category;case "식당":case "채식식당":return "식당";case "은행":case "ATM":return "은행·ATM";case "서점":case "문구":case "기념품":return "서점·문구";case "건강":case "병원":return "건강·의료";default:return "기타 시설";}}
    static int floorOrder(String floor){String n=floor.replaceAll("[^0-9]","");if(n.isEmpty())return Integer.MAX_VALUE;try{return Integer.parseInt(n)*(floor.contains("지하")||floor.toUpperCase(Locale.ROOT).startsWith("B")?-1:1);}catch(Exception e){return Integer.MAX_VALUE;}}
    List<JSONObject> labs(JSONObject building){List<JSONObject> out=new ArrayList<>();for(JSONObject l:labs)if(str(l,"buildingNumber").equals(str(building,"number")))out.add(l);return out;}
    List<JSONObject> venues(JSONObject building){List<JSONObject> out=new ArrayList<>();for(JSONObject v:venues)if(str(v,"buildingNumber").equals(str(building,"number")))out.add(v);return out;}
    JSONObject photo(JSONObject b){for(JSONObject p:photos)if(str(p,"buildingID").equals(str(b,"id")))return p;return null;}
    List<Amenity> inBuilding(JSONObject b,String kind){List<Amenity> out=new ArrayList<>();for(Amenity a:amenities)if(str(a.building,"id").equals(str(b,"id"))&&(kind==null||a.kind().equals(kind)))out.add(a);return out;}
    List<Amenity> search(String query){List<Amenity> out=new ArrayList<>();if(query.trim().isEmpty()||query.trim().matches("[0-9동\\-]+"))return out;for(Amenity a:amenities)if(a.matches(query))out.add(a);String key=BuildingCatalog.normalize(query);out.sort((a,b)->Boolean.compare(BuildingCatalog.normalize(b.name()).equals(key),BuildingCatalog.normalize(a.name()).equals(key)));return out;}
    List<Amenity> browse(String kind){List<Amenity> out=new ArrayList<>();for(Amenity a:amenities)if(kind==null?Arrays.asList("약국","편의점","카페").contains(a.kind()):a.kind().equals(kind))out.add(a);return out;}
    List<String> floors(JSONObject b){Set<String> floors=new HashSet<>();for(Amenity a:inBuilding(b,null))floors.add(a.floor());for(JSONObject l:labs(b))floors.add(str(l,"floor"));for(JSONObject v:venues(b))floors.add(str(v,"floor"));List<String> out=new ArrayList<>(floors);out.sort((a,c)->{int n=Integer.compare(floorOrder(a),floorOrder(c));return n==0?natural(a,c):n;});return out;}
    static String menuImage(String asset){if(!asset.startsWith("menu_photos/")||asset.contains(".."))return "";String name=asset.substring(asset.lastIndexOf('/')+1);return "PlaceMenu-"+name.replaceFirst("\\.[^.]+$","");}
    static final class Amenity {
        final JSONObject building,facility,info,venue;
        Amenity(JSONObject b,JSONObject f,JSONObject i,JSONObject v){building=b;facility=f;info=i;venue=v;}
        String id(){return str(facility,"id");} String name(){return first(str(info,"displayName"),str(venue,"name"),str(facility,"name"));}
        String kind(){return PlaceDirectory.kind(str(facility,"category"));}
        String floor(){return first(str(venue,"floor"),str(facility,"floor"),"층 정보 미등록");}
        String location(){return str(building,"name")+" · "+BuildingCatalog.numberLabel(building)+" "+floor().replace("지상","");}
        String phone(){return first(str(info,"phone"),str(venue,"phone"));}
        String hours(){return first(str(info,"weekdayHours"),str(venue,"weekdayHours"));}
        String source(){return first(str(info,"sourceURL"),str(venue,"sourceURL"),"https://map.snu.ac.kr/");}
        String checked(){return first(str(info,"checkedAt"),str(venue,"checkedAt"),str(building.optJSONObject("details"),"checkedAt"));}
        boolean matches(String query){List<String> f=new ArrayList<>(Arrays.asList(name(),str(facility,"name"),str(facility,"category"),kind(),str(building,"name"),str(building,"number"),BuildingCatalog.numberLabel(building),floor()));if(info!=null)f.addAll(strings(info.optJSONArray("aliases")));if(venue!=null)f.addAll(strings(venue.optJSONArray("aliases")));return PlaceDirectory.matches(query,f.toArray(new String[0]));}
    }
}

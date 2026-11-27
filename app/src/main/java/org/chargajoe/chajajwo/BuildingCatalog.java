package org.chargajoe.chajajwo;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Offline building/facility search shared by the home map and route picker. */
final class BuildingCatalog {
    final JSONArray rows=new JSONArray();
    private final Collator collator=Collator.getInstance(Locale.KOREAN);
    BuildingCatalog(JSONArray source){
        for(int i=0;i<source.length();i++){
            JSONObject b=source.optJSONObject(i);
            if(b!=null&&validCoordinate(b.optDouble("latitude"),b.optDouble("longitude"))
                    &&b.optDouble("latitude")>=37.4&&b.optDouble("latitude")<=37.51
                    &&b.optDouble("longitude")>=126.9&&b.optDouble("longitude")<=127.0)rows.put(b);
        }
    }
    static String text(JSONObject object,String key){return object==null||object.isNull(key)?"":object.optString(key,"");}
    static String numberLabel(JSONObject b){String n=text(b,"number");return n.isEmpty()?"캠퍼스 장소":n+"동";}
    static String title(JSONObject b){return text(b,"number").isEmpty()?text(b,"name"):numberLabel(b)+" · "+text(b,"name");}
    static String normalize(String value){
        return Normalizer.normalize(Normalizer.normalize(value,Normalizer.Form.NFKC),Normalizer.Form.NFD)
                .replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("\\s","");
    }
    List<JSONObject> all(){List<JSONObject> out=new ArrayList<>();for(int i=0;i<rows.length();i++)out.add(rows.optJSONObject(i));out.sort(this::compare);return out;}
    JSONObject find(String id){for(int i=0;i<rows.length();i++)if(text(rows.optJSONObject(i),"id").equals(id))return rows.optJSONObject(i);return null;}
    List<JSONObject> search(String query){return search(query,true);}
    List<JSONObject> searchBuildings(String query){return search(query,false);}
    private List<JSONObject> search(String query,boolean includeFacilities){
        List<String> terms=new ArrayList<>();for(String term:Normalizer.normalize(query,Normalizer.Form.NFKC).trim().split("\\s+")){String key=normalize(term);if(!key.isEmpty())terms.add(key);}
        List<JSONObject> result=new ArrayList<>();if(terms.isEmpty())return result;
        for(int i=0;i<rows.length();i++){
            JSONObject b=rows.optJSONObject(i),details=b.optJSONObject("details");List<String> fields=new ArrayList<>();
            fields.add(normalize(text(b,"number")));fields.add(normalize(text(b,"number")+"동"));fields.add(normalize(text(b,"name")));
            JSONArray facilities=details==null?null:details.optJSONArray("facilities");
            if(includeFacilities&&facilities!=null)for(int j=0;j<facilities.length();j++)fields.add(normalize(text(facilities.optJSONObject(j),"name")));
            String english=text(details,"englishName");List<String> englishWords=new ArrayList<>();for(String word:english.split("[^\\p{L}]+"))englishWords.add(normalize(word));
            if(terms.stream().allMatch(term->fields.stream().anyMatch(field->field.contains(term))||(term.matches("[a-z]{1,2}")?englishWords.contains(term):normalize(english).contains(term))))result.add(b);
        }
        String key=normalize(query);
        result.sort((a,b)->{boolean ae=exact(a,key),be=exact(b,key);return ae!=be?(ae?-1:1):compare(a,b);});return result;
    }
    private static boolean exact(JSONObject b,String query){String n=text(b,"number");return !n.isEmpty()&&(normalize(n).equals(query)||normalize(n+"동").equals(query));}
    private int compare(JSONObject a,JSONObject b){
        if(text(a,"number").isEmpty()!=text(b,"number").isEmpty())return text(a,"number").isEmpty()?1:-1;
        int order=PlaceDirectory.natural(title(a),title(b));return order!=0?order:text(a,"id").compareTo(text(b,"id"));
    }
    JSONObject nearest(double latitude,double longitude,double metres){
        if(!validCoordinate(latitude,longitude)||!Double.isFinite(metres)||metres<0)return null;
        JSONObject best=null;double distance=metres;
        for(int i=0;i<rows.length();i++){
            JSONObject b=rows.optJSONObject(i);double d=distance(latitude,longitude,b.optDouble("latitude"),b.optDouble("longitude"));
            if(d<distance||(d==distance&&(best==null||text(b,"id").compareTo(text(best,"id"))<0))){best=b;distance=d;}
        }return best;
    }
    static boolean validCoordinate(double latitude,double longitude){return Double.isFinite(latitude)&&Double.isFinite(longitude)&&latitude>=-90&&latitude<=90&&longitude>=-180&&longitude<=180;}
    static double distance(double lat,double lng,double otherLat,double otherLng){
        double dy=Math.toRadians(otherLat-lat),dx=Math.toRadians(otherLng-lng)*Math.cos(Math.toRadians((otherLat+lat)/2));return 6371000*Math.hypot(dx,dy);
    }
}

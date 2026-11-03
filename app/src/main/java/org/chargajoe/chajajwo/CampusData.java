package org.chargajoe.chajajwo;

import android.content.Context;
import org.json.*;
import java.io.InputStream;
import java.util.*;

final class CampusData {
    final JSONArray buildings, fallbackCenters;
    final JSONObject contract;
    final QuestStore quests;
    CampusData(Context c) throws Exception {
        buildings=array(c,"campus_buildings.json");fallbackCenters=array(c,"centers.json");
        contract=new JSONObject(read(c,"ios-contract.json"));quests=new QuestStore(array(c,"quests.json"));
    }
    static String read(Context c,String name) throws Exception {
        try(InputStream in=c.getAssets().open(name)){return AppData.read(in);}
    }
    static JSONArray array(Context c,String name) throws Exception {return new JSONArray(read(c,name));}
    List<JSONObject> search(String value) {
        String q=normalize(value); List<JSONObject> out=new ArrayList<>();
        if(q.isEmpty())return out;
        for(int i=0;i<buildings.length();i++) {
            JSONObject b=buildings.optJSONObject(i);
            String number=normalize(b.optString("number")),name=normalize(b.optString("name"));
            boolean matches=true;
            for(String term:value.trim().split("\\s+")){String token=normalize(term);if(!number.contains(token)&&!name.contains(token)){matches=false;break;}}
            if(matches)out.add(b);
        }
        out.sort(Comparator.comparingInt(b->normalize(b.optString("number")).equals(q)?0:1));
        return out;
    }
    static String normalize(String v){return v.toLowerCase(Locale.ROOT).replace(" ","").replace("동","");}
    static String title(JSONObject b){return b.optString("number")+"동 · "+b.optString("name");}
    static JSONObject params(Object... values) {
        JSONObject j=new JSONObject();
        try{for(int i=0;i<values.length;i+=2)j.put((String)values[i],values[i+1]==null?JSONObject.NULL:values[i+1]);}
        catch(JSONException e){throw new IllegalArgumentException(e);}return j;
    }
}

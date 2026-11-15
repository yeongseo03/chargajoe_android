package org.chargajoe.chajajwo;

import android.content.Context;
import org.json.*;
import java.io.InputStream;
import java.util.*;

final class CampusData {
    final JSONArray buildings, fallbackCenters;
    final BuildingCatalog catalog;
    final JSONObject contract;
    final QuestStore quests;
    CampusData(Context c) throws Exception {
        catalog=new BuildingCatalog(array(c,"campus_buildings.json"));buildings=catalog.rows;fallbackCenters=array(c,"centers.json");
        contract=new JSONObject(read(c,"ios-contract.json"));quests=new QuestStore(new JSONArray());
    }
    static String read(Context c,String name) throws Exception {
        try(InputStream in=c.getAssets().open(name)){return AppData.read(in);}
    }
    static JSONArray array(Context c,String name) throws Exception {return new JSONArray(read(c,name));}
    List<JSONObject> search(String value) {
        return catalog.search(value);
    }
    static String normalize(String v){return BuildingCatalog.normalize(v);}
    static String title(JSONObject b){return BuildingCatalog.title(b);}
    static JSONObject params(Object... values) {
        JSONObject j=new JSONObject();
        try{for(int i=0;i<values.length;i+=2)j.put((String)values[i],values[i+1]==null?JSONObject.NULL:values[i+1]);}
        catch(JSONException e){throw new IllegalArgumentException(e);}return j;
    }
}

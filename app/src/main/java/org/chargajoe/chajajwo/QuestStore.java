package org.chargajoe.chajajwo;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

/** Verified server feed plus pure geometry helpers. Demo fixtures are never used at runtime. */
final class QuestStore {
    final List<JSONObject> quests = new ArrayList<>();
    final Map<String,String> progress = new HashMap<>();
    QuestStore(JSONArray rows) { for(int i=0;i<rows.length();i++) quests.add(rows.optJSONObject(i)); }
    void clear(){quests.clear();progress.clear();}
    JSONObject find(String id) {
        for (JSONObject quest : quests) if (quest.optString("id").equals(id)) return quest;
        return null;
    }
    void replace(JSONArray rows) throws Exception {
        List<JSONObject> mapped=new ArrayList<>();
        for(int i=0;i<rows.length();i++)mapped.add(normalize(rows.getJSONObject(i)));
        clear();quests.addAll(mapped);
        for(JSONObject q:mapped){String state=q.optString("my_participation_status");if(!state.isEmpty()&&!state.equals("null"))progress.put(q.getString("id"),state);}
    }
    static JSONObject normalize(JSONObject source) throws Exception {
        JSONObject q=new JSONObject(source.toString()),point=q.getJSONObject("coordinate");
        q.put("latitude",point.getDouble("latitude"));q.put("longitude",point.getDouble("longitude"));
        if(!valid(q)||!AuthContract.uuid(q.getString("id")))throw new IllegalArgumentException("퀘스트 응답을 확인할 수 없어요.");
        return q;
    }
    static boolean valid(JSONObject q) {
        return q!=null && !q.optString("title").trim().isEmpty() && q.optInt("reward")>0 && q.optInt("reward")<=1_000_000
            && Double.isFinite(q.optDouble("latitude")) && Math.abs(q.optDouble("latitude"))<=90
            && Double.isFinite(q.optDouble("longitude")) && Math.abs(q.optDouble("longitude"))<=180;
    }
    static boolean recommendable(JSONObject q) {
        return valid(q) && "open".equals(q.optString("status")) && !q.optBoolean("is_mine")
                && (!participating(q) || "resultReward".equals(q.optString("mode"))
                    && "rejected".equals(q.optString("my_participation_status")));
    }

    static boolean participating(JSONObject q) {
        String status = q.optString("my_participation_status");
        return !q.isNull("my_participation_status") && !status.isEmpty() && !"null".equals(status);
    }

    static boolean canSubmit(JSONObject q) {
        return valid(q) && !q.optBoolean("is_mine") && (
                "firstCome".equals(q.optString("mode")) && "assigned".equals(q.optString("status"))
                    && q.optString("my_participation_status").matches("accepted|rejected")
                || recommendable(q) && "resultReward".equals(q.optString("mode")));
    }
    static String locationLabel(JSONObject q,String field){
        String place=q.optString(field);int meters=q.optInt("distance",-1);
        return meters<0?place:place+" · "+meters+"m";
    }
    static String category(JSONObject q) {
        switch(q.optString("category")) {case "printDelivery": return "인쇄·전달";case "lost":return "분실물 찾기";default:return "심부름";}
    }
    static String mode(JSONObject q) {return q.optString("mode").equals("firstCome")?"선착순 1명":"결과 보상";}
    static double[] point(JSONObject q,int zoom) {
        double scale=256*Math.pow(2,Math.min(21,Math.max(0,zoom)));
        double lat=Math.toRadians(Math.max(-85.05112878,Math.min(85.05112878,q.optDouble("latitude"))));
        return new double[]{(q.optDouble("longitude")+180)/360*scale,(1-Math.log(Math.tan(lat)+1/Math.cos(lat))/Math.PI)/2*scale};
    }
    static List<List<JSONObject>> groups(List<JSONObject> quests,int zoom) {
        List<JSONObject> sorted=new ArrayList<>(quests);sorted.sort(Comparator.comparing(q->q.optString("id")));
        List<List<JSONObject>> groups=new ArrayList<>();
        double radius=zoom<=16?48:zoom==17?80:132, scale=256*Math.pow(2,Math.min(21,Math.max(0,zoom)));
        for(JSONObject q:sorted) {
            if(!valid(q))continue;
            double[] p=point(q,zoom);List<JSONObject> into=null;
            for(List<JSONObject> group:groups) {
                boolean fits=true;
                for(JSONObject member:group) {
                    double[] a=point(member,zoom);double dx=Math.abs(p[0]-a[0]);
                    if(Math.hypot(Math.min(dx,scale-dx),p[1]-a[1])>radius){fits=false;break;}
                }
                if(fits){into=group;break;}
            }
            if(into==null){into=new ArrayList<>();groups.add(into);}into.add(q);
        }
        return groups;
    }
}

package org.chargajoe.chajajwo;

import org.json.JSONObject;
import java.time.*;
import java.util.*;

/**
 * Quest v2 presentation model (docs/quest/README.md).
 * The current server stores one place per quest. Until quest_create_v2 exists, the pickup
 * point, deadline and expense cap travel as short labelled header lines at the top of
 * p_details so iOS and older builds still show readable text. Server v2 fields win when present.
 */
final class QuestModel {
    static final String PICKUP="[픽업] ",DEADLINE="[마감] ",EXPENSE="[실비] ";
    static final ZoneId SEOUL=ZoneId.of("Asia/Seoul");

    static String compose(String pickupName,String pickupDetail,String pickupId,ZonedDateTime deadline,int expense,String body){
        StringBuilder s=new StringBuilder();
        if(pickupName!=null&&!pickupName.trim().isEmpty()){
            s.append(PICKUP).append(clean(pickupName));
            if(pickupDetail!=null&&!pickupDetail.trim().isEmpty())s.append(" · ").append(clean(pickupDetail));
            if(pickupId!=null&&pickupId.matches("[A-Za-z0-9-]{1,40}"))s.append(" #").append(pickupId);
            s.append('\n');
        }
        if(deadline!=null)s.append(DEADLINE).append(deadline.withZoneSameInstant(SEOUL).toOffsetDateTime().withNano(0)).append('\n');
        if(expense>0)s.append(EXPENSE).append(String.format(Locale.KOREA,"최대 %,d원",Math.min(expense,10000))).append('\n');
        if(s.length()>0)s.append('\n');
        return s.append(body==null?"":body.trim()).toString();
    }
    private static String clean(String v){return v.replace('\n',' ').replace("#","").trim();}

    /** Adds pickup_name, pickup_detail, pickup_id, deadline_ms, expense and body. Never throws. */
    static JSONObject parse(JSONObject source){
        JSONObject q;try{q=new JSONObject(source.toString());}catch(Exception e){return source;}
        String details=source.optString("details");List<String> rest=new ArrayList<>();boolean header=true;
        String pickupName="",pickupDetail="",pickupId="";long deadline=0;int expense=0;
        for(String line:details.split("\n",-1)){
            if(header&&line.startsWith(PICKUP)){
                String v=line.substring(PICKUP.length());int hash=v.lastIndexOf(" #");
                if(hash>=0){pickupId=v.substring(hash+2).trim();v=v.substring(0,hash);}
                int dot=v.indexOf(" · ");pickupName=(dot>=0?v.substring(0,dot):v).trim();pickupDetail=dot>=0?v.substring(dot+3).trim():"";continue;
            }
            if(header&&line.startsWith(DEADLINE)){try{deadline=OffsetDateTime.parse(line.substring(DEADLINE.length()).trim()).toInstant().toEpochMilli();}catch(Exception ignored){}continue;}
            if(header&&line.startsWith(EXPENSE)){String digits=line.replaceAll("[^0-9]","");if(!digits.isEmpty()&&digits.length()<7)expense=Integer.parseInt(digits);continue;}
            if(header&&line.trim().isEmpty()&&rest.isEmpty())continue;
            header=false;rest.add(line);
        }
        try{
            if(!source.optString("pickup_building_id").isEmpty())pickupId=source.optString("pickup_building_id");
            if(!source.optString("pickup_detail").isEmpty())pickupDetail=source.optString("pickup_detail");
            if(!source.optString("deadline_at").isEmpty())try{deadline=OffsetDateTime.parse(source.optString("deadline_at")).toInstant().toEpochMilli();}catch(Exception ignored){}
            q.put("pickup_name",pickupName);q.put("pickup_detail",pickupDetail);q.put("pickup_id",pickupId);
            q.put("deadline_ms",deadline);q.put("expense",expense);q.put("body",String.join("\n",rest).trim());
        }catch(Exception ignored){}
        return q;
    }

    static double distance(double lat,double lng,double otherLat,double otherLng){
        double r=6371000,p1=Math.toRadians(lat),p2=Math.toRadians(otherLat),dp=p2-p1,dl=Math.toRadians(otherLng-lng);
        double h=Math.sin(dp/2)*Math.sin(dp/2)+Math.cos(p1)*Math.cos(p2)*Math.sin(dl/2)*Math.sin(dl/2);
        return 2*r*Math.asin(Math.min(1,Math.sqrt(h)));
    }
    /** Campus slopes and detours: straight line × 1.3. Always shown as an estimate. */
    static int walkMeters(double lat,double lng,double otherLat,double otherLng){
        if(!valid(lat,lng)||!valid(otherLat,otherLng))return -1;
        return (int)Math.round(distance(lat,lng,otherLat,otherLng)*1.3/10)*10;
    }
    static int walkMinutes(int meters){return meters<0?-1:Math.max(1,(int)Math.ceil(meters/75.0));}
    static boolean valid(double lat,double lng){return Double.isFinite(lat)&&Double.isFinite(lng)&&Math.abs(lat)<=90&&Math.abs(lng)<=180&&!(lat==0&&lng==0);}

    /** {low, middle, high} in won, rounded to 500. */
    static int[] suggestedReward(int meters,long minutesLeft){
        int base=1500+Math.max(0,meters-200)*3+(minutesLeft>0&&minutesLeft<=30?1000:0);
        int mid=Math.max(1000,(int)Math.round(base/500.0)*500);
        return new int[]{Math.max(500,mid-500),mid,mid+500};
    }

    /** Extra walking minutes when doing the quest on the way to the next class (or back to here). */
    static int detourMinutes(double[] me,double[] pickup,double[] dropoff,double[] next){
        if(me==null||dropoff==null)return Integer.MAX_VALUE;
        double[] start=pickup==null?dropoff:pickup,end=next==null?me:next;
        int via=leg(me,start)+leg(start,dropoff)+leg(dropoff,end),direct=leg(me,end);
        return via<0||direct<0?Integer.MAX_VALUE:Math.max(0,walkMinutes(via)-walkMinutes(direct));
    }
    private static int leg(double[] a,double[] b){return walkMeters(a[0],a[1],b[0],b[1]);}

    static String clock(long epochMs){return epochMs<=0?"":Instant.ofEpochMilli(epochMs).atZone(SEOUL).toLocalTime().toString().substring(0,5);}
    static long minutesLeft(long epochMs,long now){return epochMs<=0?-1:(epochMs-now)/60000;}
    static String template(JSONObject q){switch(q.optString("category")){case "printDelivery":return "인쇄·전달";case "lost":return "분실물 찾기";default:return "심부름";}}

    /** Runner-side local steps; the server owns accepted / submitted / approved. */
    static int step(JSONObject q,boolean pickedUp){
        String part=q.optString("my_participation_status");
        if(part.equals("approved"))return 4;
        if(part.equals("submitted"))return 3;
        if(part.equals("accepted"))return pickedUp?2:1;
        return 0;
    }
}

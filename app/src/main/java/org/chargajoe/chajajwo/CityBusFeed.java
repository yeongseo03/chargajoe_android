package org.chargajoe.chajajwo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleSupplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Seoul's public map feed supplies WGS84 positions, separately from shuttle estimates. */
final class CityBusFeed {
    static final int GREEN=0xFF168448;
    static final double STALE_SECONDS=90;
    static final long POLL_MILLIS=20_000;
    static final ZoneId SEOUL=ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter VEHICLE_TIME=DateTimeFormatter.ofPattern("uuuuMMddHHmmss").withResolverStyle(ResolverStyle.STRICT);
    static final class Route {
        final String number,id;
        Route(String number,String id){this.number=number;this.id=id;}
        String endpoint(){return "https://bus.go.kr/sbus/bus/selectBusposByRtid.do?routeId="+id+"&isLowBus=N";}
    }
    static final List<Route> ROUTES=java.util.Collections.unmodifiableList(java.util.Arrays.asList(
            new Route("5511","100100250"),new Route("5516","100100253"),new Route("5513","100100251")));
    static final class Vehicle {
        final Route route;
        final String id,plate,direction;
        final double lat,lng,observedAt;
        final long sourceMillis;
        Vehicle(Route route,String id,String plate,String direction,double lat,double lng,long sourceMillis,double observedAt){
            this.route=route;this.id=id;this.plate=plate;this.direction=direction;this.lat=lat;this.lng=lng;this.sourceMillis=sourceMillis;this.observedAt=observedAt;
        }
        String key(){return route.number+":"+id;}
        double age(double now){return Math.max(0,now-observedAt);}
    }
    static final class Snapshot {
        final long checkedAtMillis;
        final List<Vehicle> vehicles;
        Snapshot(long checkedAtMillis,List<Vehicle> vehicles){this.checkedAtMillis=checkedAtMillis;this.vehicles=vehicles;}
    }
    static Snapshot parse(Route route,JSONObject json,long referenceMillis,double receivedAt) throws JSONException {
        JSONObject response=json.getJSONObject("ResponseVO");
        if(response.getInt("code")!=0)throw new JSONException("City bus source error");
        long checkedAt;
        try{checkedAt=LocalDateTime.parse(response.getString("timestamp")).atZone(SEOUL).toInstant().toEpochMilli();}
        catch(Exception e){throw new JSONException("Invalid city bus response timestamp");}
        double responseAge=(referenceMillis-checkedAt)/1000.0;
        if(responseAge< -5||responseAge>=STALE_SECONDS)throw new JSONException("Expired city bus response");
        JSONArray rows=response.getJSONObject("data").getJSONArray("resultList");
        if(rows.length()>256)throw new JSONException("Oversized city bus snapshot");
        List<Vehicle> vehicles=new ArrayList<>();Set<String> ids=new HashSet<>();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            try{
                if(!route.id.equals(row.optString("rtId"))||!"1".equals(row.optString("isrunyn")))continue;
                String id=row.optString("vehId");if(!id.matches("[0-9]{1,12}"))continue;
                double lat=row.getDouble("posY"),lng=row.getDouble("posX");
                if(!Double.isFinite(lat)||!Double.isFinite(lng)||lat<37||lat>38||lng<126||lng>128)continue;
                long source=LocalDateTime.parse(row.getString("dataTm"),VEHICLE_TIME).atZone(SEOUL).toInstant().toEpochMilli();
                double age=(referenceMillis-source)/1000.0;
                if(age< -5||age>=STALE_SECONDS||!ids.add(id))continue;
                vehicles.add(new Vehicle(route,id,row.optString("plainNo"),row.optString("adirection"),lat,lng,source,receivedAt-Math.max(0,age)));
            }catch(Exception ignored){/* One malformed vehicle must not hide other routes or vehicles. */}
        }
        if(rows.length()>0&&vehicles.isEmpty())throw new JSONException("No current city bus positions");
        return new Snapshot(checkedAt,vehicles);
    }
    static final class Request {
        private final Route route;private final DoubleSupplier clock;
        private volatile boolean cancelled;private HttpURLConnection connection;
        Request(Route route,DoubleSupplier clock){this.route=route;this.clock=clock;}
        synchronized void cancel(){cancelled=true;if(connection!=null)connection.disconnect();}
        private void checkCancelled() throws IOException {if(cancelled)throw new IOException("City bus request cancelled");}
        Snapshot fetch() throws Exception {
            checkCancelled();HttpURLConnection conn=(HttpURLConnection)new URL(route.endpoint()).openConnection();
            synchronized(this){if(cancelled){conn.disconnect();throw new IOException("City bus request cancelled");}connection=conn;}
            try{
                conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);conn.setConnectTimeout(7000);conn.setReadTimeout(7000);
                conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("Cache-Control","no-cache, no-store");
                conn.setRequestProperty("Referer","https://bus.go.kr/app/");
                if(conn.getResponseCode()!=200)throw new IOException("City bus HTTP "+conn.getResponseCode());
                long reference=conn.getHeaderFieldDate("Date",System.currentTimeMillis())+Math.max(0,conn.getHeaderFieldInt("Age",0))*1000L;
                double headersAt=clock.getAsDouble();ByteArrayOutputStream body=new ByteArrayOutputStream();
                try(InputStream in=conn.getInputStream()){
                    byte[] buffer=new byte[4096];int n;
                    while((n=in.read(buffer))!=-1){checkCancelled();if(body.size()+n>262144)throw new IOException("Oversized city bus response");body.write(buffer,0,n);}
                }
                checkCancelled();double receivedAt=clock.getAsDouble();reference+=(long)(Math.max(0,receivedAt-headersAt)*1000);
                return parse(route,new JSONObject(body.toString(StandardCharsets.UTF_8.name())),reference,receivedAt);
            }finally{synchronized(this){if(connection==conn)connection=null;}conn.disconnect();}
        }
    }
}

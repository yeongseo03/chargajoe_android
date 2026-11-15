package org.chargajoe.chajajwo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.function.DoubleSupplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Transport and snapshot validation, independent of the map and rendering clock. */
final class ShuttleFeed {
    static final String ENDPOINT="https://chajajwo-web-mu.vercel.app/api/shuttle?route=41946";
    static final class Snapshot {
        final long checkedAtMillis;
        final double observedAt;
        final JSONArray vehicles;
        final int rejectedRows;
        Snapshot(long checkedAtMillis,double observedAt,JSONArray vehicles,int rejectedRows){
            this.checkedAtMillis=checkedAtMillis;this.observedAt=observedAt;this.vehicles=vehicles;this.rejectedRows=rejectedRows;
        }
    }

    static Snapshot parse(JSONObject feed,long referenceMillis,double receivedAt) throws JSONException {
        if(!"41946".equals(feed.optString("routeId")))throw new JSONException("Unexpected shuttle route");
        long checkedAt;
        try{checkedAt=Instant.parse(feed.getString("checkedAt")).toEpochMilli();}
        catch(Exception e){throw new JSONException("Invalid shuttle timestamp");}
        double age=(referenceMillis-checkedAt)/1000.0;
        if(age< -5 || age>=CircularTracker.STALE)throw new JSONException("Expired shuttle snapshot");
        JSONArray rows=feed.getJSONArray("vehicles"),valid=new JSONArray();
        if(rows.length()>128)throw new JSONException("Oversized shuttle snapshot");
        Set<String> ids=new HashSet<>();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);
            if(CircularTracker.validVehicle(row)&&ids.add(row.optString("id")))valid.put(row);
        }
        if(rows.length()>0&&valid.length()==0)throw new JSONException("No valid shuttle rows");
        return new Snapshot(checkedAt,receivedAt-Math.max(0,age),valid,rows.length()-valid.length());
    }

    /** Each request owns its connection; cancelling an old generation cannot cancel a new one. */
    static final class Request {
        private final DoubleSupplier clock;
        private volatile boolean cancelled;
        private HttpURLConnection connection;
        Request(DoubleSupplier clock){this.clock=clock;}
        synchronized void cancel(){cancelled=true;if(connection!=null)connection.disconnect();}
        private void checkCancelled() throws IOException {if(cancelled)throw new IOException("Shuttle request cancelled");}
        Snapshot fetch() throws Exception {
            checkCancelled();
            HttpURLConnection conn=(HttpURLConnection)new URL(ENDPOINT).openConnection();
            synchronized(this){if(cancelled){conn.disconnect();throw new IOException("Shuttle request cancelled");}connection=conn;}
            try{
                conn.setUseCaches(false);conn.setRequestProperty("Cache-Control","no-cache, no-store");
                conn.setRequestProperty("Accept","application/json");conn.setConnectTimeout(7000);conn.setReadTimeout(7000);
                if(conn.getResponseCode()!=200)throw new IOException("Shuttle HTTP "+conn.getResponseCode());
                ByteArrayOutputStream body=new ByteArrayOutputStream();
                try(InputStream in=conn.getInputStream()){
                    byte[] buffer=new byte[4096];int length;
                    while((length=in.read(buffer))!=-1){checkCancelled();if(body.size()+length>65536)throw new IOException("Oversized shuttle response");body.write(buffer,0,length);}
                }
                checkCancelled();
                long reference=conn.getHeaderFieldDate("Date",System.currentTimeMillis());
                // The server clock avoids false expiry on phones whose wall clock is incorrect.
                // A cached response's Age must count towards its actual age as well.
                reference+=Math.max(0,conn.getHeaderFieldInt("Age",0))*1000L;
                return parse(new JSONObject(body.toString(StandardCharsets.UTF_8.name())),reference,clock.getAsDouble());
            }finally{
                synchronized(this){if(connection==conn)connection=null;}
                conn.disconnect();
            }
        }
    }
}

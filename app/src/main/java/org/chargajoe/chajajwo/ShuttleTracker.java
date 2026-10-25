package org.chargajoe.chajajwo;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Matches the operator's schematic coordinates to its schematic route. They are not GPS. */
final class ShuttleTracker {
    static final class Stop {
        final String name;
        final double x,y;
        Stop(JSONObject json) {
            name=json.optString("name");
            JSONArray point=json.optJSONArray("diagram");
            x=point.optDouble(0); y=point.optDouble(1);
        }
    }
    static final class Route {
        final String id,label;
        final List<Stop> stops=new ArrayList<>();
        final double[] cumulative;
        final double length;
        Route(JSONObject json) {
            id=json.optString("routeId"); label=json.optString("label");
            JSONArray rows=json.optJSONArray("stops");
            for(int i=0;i<rows.length();i++)stops.add(new Stop(rows.optJSONObject(i)));
            cumulative=new double[stops.size()+1];
            for(int i=0;i<stops.size();i++){
                Stop a=stops.get(i),b=stops.get((i+1)%stops.size());
                cumulative[i+1]=cumulative[i]+Math.hypot(b.x-a.x,b.y-a.y);
            }
            length=cumulative[stops.size()];
        }
        double[] point(double distance) {
            if(stops.isEmpty())return new double[]{0,0};
            double d=((distance%length)+length)%length;
            for(int i=0;i<stops.size();i++)if(d<=cumulative[i+1]){
                Stop a=stops.get(i),b=stops.get((i+1)%stops.size());
                double t=(d-cumulative[i])/Math.max(.001,cumulative[i+1]-cumulative[i]);
                return new double[]{a.x+(b.x-a.x)*t,a.y+(b.y-a.y)*t};
            }
            return new double[]{stops.get(0).x,stops.get(0).y};
        }
        String nextStop(double distance) {
            double d=((distance%length)+length)%length;
            for(int i=1;i<cumulative.length;i++)if(d<cumulative[i]-1)return stops.get(i%stops.size()).name;
            return stops.get(0).name;
        }
    }
    static final class Bus {
        final String id;
        double x,y;
        double observed,from;
        long movedAt,animationAt,seenAt;
        int changes;
        Bus(String id,double x,double y){this.id=id;this.x=x;this.y=y;}
        double display(long now){
            double t=Math.max(0,Math.min(1,(now-animationAt)/1200.0));
            t=t*t*(3-2*t);
            return from+(observed-from)*t;
        }
    }
    private final Map<String,Bus> buses=new HashMap<>();
    private String activeRoute="";
    long checkedAt;

    List<Bus> buses(){return new ArrayList<>(buses.values());}
    boolean isRoute(String id){return activeRoute.equals(id);}
    void update(Route route,JSONObject response,long now){
        if(!activeRoute.equals(route.id)){buses.clear();activeRoute=route.id;}
        checkedAt=now; // Server checkedAt is a fetch time, not the operator's GPS timestamp.
        JSONArray rows=response.optJSONArray("vehicles");
        if(rows==null)return;
        Map<String,Bus> next=new HashMap<>();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            String id=row.optString("id");double x=row.optDouble("x",Double.NaN),y=row.optDouble("y",Double.NaN);
            if(id.isEmpty()||!Double.isFinite(x)||!Double.isFinite(y))continue;
            Bus old=buses.get(id);
            Projection match=project(route,x,y,old==null?Double.NaN:old.observed);
            if(match==null||match.error>24)continue;
            Bus bus=new Bus(id,x,y);
            if(old==null){bus.observed=match.distance;bus.from=match.distance;bus.movedAt=now;bus.animationAt=now;}
            else{
                bus.observed=old.observed;bus.from=old.display(now);bus.movedAt=old.movedAt;
                bus.animationAt=old.animationAt;bus.changes=old.changes;
                if(Math.hypot(x-old.x,y-old.y)>=.7){
                    double forward=match.distance-old.observed;
                    while(forward< -route.length*.5)forward+=route.length;
                    while(forward>route.length*.5)forward-=route.length;
                    // Ignore backwards schematic jitter; reject an impossible jump until confirmed.
                    double elapsed=Math.max(1,(now-old.movedAt)/1000.0);
                    if(forward>=-5&&forward<=Math.max(28,elapsed*7+16)){
                        bus.observed=Math.max(old.observed,old.observed+forward);
                        bus.from=forward>38?bus.observed:old.display(now);
                        bus.movedAt=now;bus.animationAt=now;bus.changes++;
                    }else{bus.x=old.x;bus.y=old.y;}
                }
            }
            bus.seenAt=now;next.put(id,bus);
        }
        buses.clear();buses.putAll(next);
    }
    private static final class Projection {
        double distance,error,score;
        Projection(double d,double e,double s){distance=d;error=e;score=s;}
    }
    private static Projection project(Route route,double x,double y,double previous){
        Projection best=null;
        for(int i=0;i<route.stops.size();i++){
            Stop a=route.stops.get(i),b=route.stops.get((i+1)%route.stops.size());
            double dx=b.x-a.x,dy=b.y-a.y,denom=dx*dx+dy*dy;
            if(denom<.01)continue;
            double t=Math.max(0,Math.min(1,((x-a.x)*dx+(y-a.y)*dy)/denom));
            double error=Math.hypot(x-a.x-t*dx,y-a.y-t*dy);
            double raw=route.cumulative[i]+t*Math.sqrt(denom),distance=raw;
            double score=error;
            if(Double.isFinite(previous)){
                distance=raw+Math.round((previous-raw)/route.length)*route.length;
                if(distance<previous-route.length*.5)distance+=route.length;
                if(distance>previous+route.length*.5)distance-=route.length;
                double delta=distance-previous;
                score+=delta< -5?25+Math.abs(delta)*.3:Math.max(0,delta-75)*.15;
            }
            if(best==null||score<best.score)best=new Projection(distance,error,score);
        }
        return best;
    }
}

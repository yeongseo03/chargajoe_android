package org.chargajoe.chajajwo;

import org.json.*;
import java.time.Instant;
import java.util.*;

/** Port of upstream Core/CircularShuttle.swift. All clocks are monotonic seconds. */
final class CircularTracker {
    static final double STALE=20, INTERPOLATION=5, MAX_INTERPOLATION=30;
    static final class Point {
        final double lat,lng;
        Point(double lat,double lng){this.lat=lat;this.lng=lng;}
        double distance(Point p){return Math.hypot((p.lat-lat)*111195,(p.lng-lng)*111195*Math.cos(Math.toRadians(lat)));}
        double bearing(Point p){return Math.atan2((p.lng-lng)*Math.cos(Math.toRadians(lat)),p.lat-lat);}
    }
    static final class Position {
        String id,nextStop;Point point;double bearing,movementAge;int changes;
    }
    private static final class Bus {
        String id;double x,y,diagram,road,fromRoad,animationAt,movedAt,seenAt,duration=5;int changes;boolean visible=true;
        double display(double now){return fromRoad+(road-fromRoad)*Math.max(0,Math.min(1,(now-animationAt)/duration));}
    }
    final JSONArray stops;
    private final List<Point> roadPoints=new ArrayList<>();
    private final List<Double> roadDistances=new ArrayList<>(),diagramDistances=new ArrayList<>(),roadStarts=new ArrayList<>(),roadLengths=new ArrayList<>();
    private Map<String,Bus> buses=new HashMap<>();
    int heldCount;
    CircularTracker(JSONObject route) throws JSONException {
        stops=route.getJSONArray("stops");JSONArray segments=route.getJSONArray("segments");
        if(!route.getString("routeId").equals("41946") || stops.length()<2 || stops.length()!=segments.length())throw new JSONException("Invalid route");
        diagramDistances.add(0.0);roadDistances.add(0.0);double start=0;
        for(int i=0;i<stops.length();i++) {
            JSONArray a=stops.getJSONObject(i).getJSONArray("diagram"), b=stops.getJSONObject((i+1)%stops.length()).getJSONArray("diagram");
            diagramDistances.add(last(diagramDistances)+Math.hypot(b.getDouble(0)-a.getDouble(0),b.getDouble(1)-a.getDouble(1)));
            JSONArray segment=segments.getJSONArray(i);double length=0;Point previous=null;
            for(int j=0;j<segment.length();j++){
                JSONArray c=segment.getJSONArray(j);Point p=new Point(c.getDouble(0),c.getDouble(1));
                if(previous!=null)length+=previous.distance(p);previous=p;roadPoints.add(p);
            }
            roadStarts.add(start);roadLengths.add(length);start+=length;
            if(i+1<segments.length()){JSONArray p=segments.getJSONArray(i+1).getJSONArray(0);start+=previous.distance(new Point(p.getDouble(0),p.getDouble(1)));}
        }
        for(int i=1;i<roadPoints.size();i++)roadDistances.add(last(roadDistances)+roadPoints.get(i-1).distance(roadPoints.get(i)));
    }
    static double last(List<Double> a){return a.get(a.size()-1);}
    double totalRoad(){return last(roadDistances);}
    double totalDiagram(){return last(diagramDistances);}
    static double mod(double d,double total){double r=d%total;return r<0?r+total:r;}
    int segment(double distance){double d=mod(distance,totalDiagram());for(int i=1;i<diagramDistances.size();i++)if(d<=diagramDistances.get(i))return i-1;return 0;}
    double roadDistance(double distance) {
        int i=segment(distance);double t=(mod(distance,totalDiagram())-diagramDistances.get(i))/Math.max(.001,diagramDistances.get(i+1)-diagramDistances.get(i));
        return Math.floor(distance/totalDiagram())*totalRoad()+roadStarts.get(i)+roadLengths.get(i)*t;
    }
    Point coordinate(double distance) {
        double d=mod(distance,totalRoad());int i=1;
        while(i<roadDistances.size()-1 && d>roadDistances.get(i))i++;
        Point a=roadPoints.get(i-1),b=roadPoints.get(i);double t=(d-roadDistances.get(i-1))/Math.max(Double.MIN_VALUE,roadDistances.get(i)-roadDistances.get(i-1));
        return new Point(a.lat+(b.lat-a.lat)*t,a.lng+(b.lng-a.lng)*t);
    }
    private double[] project(double x,double y,Double previous) throws JSONException {
        double[] best=null;
        for(int i=0;i<stops.length();i++) {
            JSONArray a=stops.getJSONObject(i).getJSONArray("diagram"),b=stops.getJSONObject((i+1)%stops.length()).getJSONArray("diagram");
            double dx=b.getDouble(0)-a.getDouble(0),dy=b.getDouble(1)-a.getDouble(1),len=dx*dx+dy*dy;if(len<=.01)continue;
            double t=Math.max(0,Math.min(1,((x-a.getDouble(0))*dx+(y-a.getDouble(1))*dy)/len));
            double error=Math.hypot(x-a.getDouble(0)-t*dx,y-a.getDouble(1)-t*dy),distance=diagramDistances.get(i)+t*Math.sqrt(len),score=error;
            if(previous!=null){
                distance+=Math.floor((previous-distance)/totalDiagram()+.5)*totalDiagram();
                if(distance<previous-totalDiagram()*.5)distance+=totalDiagram();
                if(distance>previous+totalDiagram()*.5)distance-=totalDiagram();
                double delta=distance-previous;score+=delta< -5?25+Math.abs(delta)*.3:Math.max(0,delta-75)*.15;
            }
            if(best==null || score<best[2])best=new double[]{distance,error,score};
        }return best;
    }
    static boolean validVehicle(JSONObject row) {
        double x=row.optDouble("x"),y=row.optDouble("y");
        return row.optString("id").matches("[A-Za-z0-9_.:-]{1,64}") && Double.isFinite(x)&&Double.isFinite(y)&&x>=90&&x<=220&&y>=20&&y<=420;
    }
    static boolean validFeed(JSONObject feed,long nowMillis) {
        try{double age=(nowMillis-Instant.parse(feed.getString("checkedAt")).toEpochMilli())/1000.0;
            if(!feed.optString("routeId").equals("41946") || age< -5 || age>20)return false;
            JSONArray rows=feed.getJSONArray("vehicles");for(int i=0;i<rows.length();i++)if(!validVehicle(rows.getJSONObject(i)))return false;return true;
        }catch(Exception e){return false;}
    }
    void update(JSONArray rows,double now) throws JSONException {
        Map<String,Bus> next=new HashMap<>();heldCount=0;
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);if(!validVehicle(row))continue;String id=row.getString("id");if(next.containsKey(id))continue;
            double x=row.getDouble("x"),y=row.getDouble("y");Bus old=buses.get(id);
            if(old!=null && now-old.seenAt>=STALE)old=null;
            double[] match=project(x,y,old==null?null:old.diagram);
            if(match==null || match[1]>24){if(old!=null){old.visible=false;next.put(id,old);}heldCount++;continue;}
            if(old==null){
                Bus b=new Bus();b.id=id;b.x=x;b.y=y;b.diagram=match[0];b.road=roadDistance(match[0]);b.fromRoad=b.road;b.animationAt=now;b.movedAt=now;b.seenAt=now;next.put(id,b);continue;
            }
            Bus b=old;b.visible=true;
            if(Math.hypot(x-b.x,y-b.y)>=.7) {
                double delta=match[0]-b.diagram,road=roadDistance(Math.max(b.diagram,match[0])),seconds=Math.max(1,now-b.movedAt);
                if(delta< -5 || delta>Math.max(28,seconds*7+16) || road-b.road>seconds*15+35){b.visible=false;heldCount++;next.put(id,b);continue;}
                if(road-b.road>.01) {
                    b.fromRoad=b.display(now);b.duration=Math.min(MAX_INTERPOLATION,Math.max(INTERPOLATION,seconds));
                    b.diagram=Math.max(b.diagram,match[0]);b.road=road;b.animationAt=now;b.movedAt=now;b.changes++;b.x=x;b.y=y;
                }
            }
            b.seenAt=now;next.put(id,b);
        }buses=next;
    }
    List<Position> positions(double now) {
        List<Position> out=new ArrayList<>();
        for(Bus b:buses.values())if(b.visible && now-b.seenAt<STALE) {
            double d=b.display(now),road=mod(d,totalRoad());int i=0;
            for(int j=0;j<roadStarts.size();j++)if(roadStarts.get(j)<=road)i=j;
            double t=Math.min(1,Math.max(0,(road-roadStarts.get(i))/Math.max(.001,roadLengths.get(i))));
            Position p=new Position();p.id=b.id;p.point=coordinate(d);p.bearing=p.point.bearing(coordinate(d+5));
            p.nextStop=stops.optJSONObject((i+(t>.999?2:1))%stops.length()).optString("name");
            p.movementAge=b.changes>0?Math.max(0,now-b.movedAt):-1;p.changes=b.changes;out.add(p);
        }out.sort(Comparator.comparing(p->p.id));return out;
    }
    void clear(){buses.clear();heldCount=0;}
}

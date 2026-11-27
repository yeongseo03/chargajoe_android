package org.chargajoe.chajajwo;

import org.json.*;
import java.util.*;

/** Projects operator schematic observations onto the road. All clocks are monotonic seconds. */
final class CircularTracker {
    static final double STALE=20, INTERPOLATION=1, MAX_INTERPOLATION=5;
    static final class Point {
        final double lat,lng;
        Point(double lat,double lng){this.lat=lat;this.lng=lng;}
        double distance(Point p){return Math.hypot((p.lat-lat)*111195,(p.lng-lng)*111195*Math.cos(Math.toRadians(lat)));}
        double bearing(Point p){return Math.atan2((p.lng-lng)*Math.cos(Math.toRadians(lat)),p.lat-lat);}
    }
    static final class Position {
        String id,nextStop;Point point;double bearing,movementAge,observationAge;int changes;boolean lastKnown;
    }
    private static final class Bus {
        String id;double x,y,diagram,road,fromRoad,animationAt,movedAt,seenAt,duration=5;
        double candidateDiagram,candidateRoad,candidateAt,candidateSeenAt;int changes,candidateCount;boolean held;
        double display(double now){return fromRoad+(road-fromRoad)*Math.max(0,Math.min(1,(now-animationAt)/duration));}
    }
    final JSONArray stops;
    private final List<Point> roadPoints=new ArrayList<>();
    private final List<Double> roadDistances=new ArrayList<>(),diagramDistances=new ArrayList<>(),roadStarts=new ArrayList<>(),roadLengths=new ArrayList<>();
    private final Map<String,Bus> buses=new HashMap<>();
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
        if(row==null)return false;
        double x=row.optDouble("x"),y=row.optDouble("y");
        return row.optString("id").matches("[A-Za-z0-9_.:-]{1,64}") && Double.isFinite(x)&&Double.isFinite(y)&&x>=90&&x<=220&&y>=20&&y<=420;
    }
    static boolean validFeed(JSONObject feed,long nowMillis) {
        try{ShuttleFeed.parse(feed,nowMillis,0);return true;}catch(Exception e){return false;}
    }
    void update(JSONArray rows,double now) throws JSONException {
        update(rows,now,now);
    }
    void update(JSONArray rows,double now,double observedAt) throws JSONException {
        // A missing row, a bad row and a failed request are not evidence that a bus disappeared.
        // Only a new accepted observation renews the per-vehicle expiry.
        buses.values().removeIf(b->now-b.seenAt>=STALE);
        for(Bus b:buses.values())b.held=true;
        Set<String> seen=new HashSet<>();heldCount=0;
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);if(!validVehicle(row))continue;String id=row.getString("id");if(!seen.add(id))continue;
            double x=row.getDouble("x"),y=row.getDouble("y");Bus old=buses.get(id);
            double[] match=project(x,y,old==null?null:old.diagram);
            if(match==null || match[1]>24){if(old!=null)old.candidateCount=0;heldCount++;continue;}
            if(old==null){
                buses.put(id,newBus(id,x,y,match[0],now,observedAt));continue;
            }
            Bus b=old;
            if(Math.hypot(x-b.x,y-b.y)>=.7) {
                double delta=match[0]-b.diagram,road=roadDistance(Math.max(b.diagram,match[0])),seconds=Math.max(1,now-b.movedAt);
                if(delta< -5 || delta>Math.max(28,seconds*7+16) || road-b.road>seconds*15+35){
                    // Quarantine a jump while keeping the last good marker. Three independent,
                    // consistent observations can re-anchor a coarse/reset operator position.
                    double candidateRoad=roadDistance(match[0]);
                    if(b.candidateCount>0 && now-b.candidateSeenAt<=10 && Math.abs(candidateRoad-b.candidateRoad)<=Math.max(60,(now-b.candidateSeenAt)*15))b.candidateCount++;
                    else{b.candidateCount=1;b.candidateAt=now;}
                    b.candidateDiagram=match[0];b.candidateRoad=candidateRoad;b.candidateSeenAt=now;
                    if(b.candidateCount>=3 && now-b.candidateAt>=10)buses.put(id,newBus(id,x,y,b.candidateDiagram,now,observedAt));
                    else heldCount++;
                    continue;
                }
                if(road-b.road>.01) {
                    // Smooth for at most one poll, rather than staying up to 30 seconds behind
                    // a newly confirmed point after the operator repeated a parked position.
                    b.fromRoad=b.display(now);b.duration=Math.min(MAX_INTERPOLATION,Math.max(INTERPOLATION,now-b.seenAt));
                    b.diagram=Math.max(b.diagram,match[0]);b.road=road;b.animationAt=now;b.movedAt=now;b.changes++;b.x=x;b.y=y;
                }
            }
            b.candidateCount=0;b.held=false;b.seenAt=observedAt;
        }
    }
    private Bus newBus(String id,double x,double y,double diagram,double now,double observedAt){
        Bus b=new Bus();b.id=id;b.x=x;b.y=y;b.diagram=diagram;b.road=roadDistance(diagram);b.fromRoad=b.road;b.animationAt=now;b.movedAt=now;b.seenAt=observedAt;return b;
    }
    List<Position> positions(double now) {
        List<Position> out=new ArrayList<>();
        for(Bus b:buses.values())if(now-b.seenAt<STALE&&now-b.movedAt<180) {
            double d=b.display(now),road=mod(d,totalRoad());int i=0;
            for(int j=0;j<roadStarts.size();j++)if(roadStarts.get(j)<=road)i=j;
            double t=Math.min(1,Math.max(0,(road-roadStarts.get(i))/Math.max(.001,roadLengths.get(i))));
            Position p=new Position();p.id=b.id;p.point=coordinate(d);p.bearing=p.point.bearing(coordinate(d+5));
            p.nextStop=stops.optJSONObject((i+(t>.999?2:1))%stops.length()).optString("name");
            p.movementAge=b.changes>0?Math.max(0,now-b.movedAt):-1;p.changes=b.changes;
            p.observationAge=Math.max(0,now-b.seenAt);p.lastKnown=b.held||p.observationAge>=10;out.add(p);
        }out.sort(Comparator.comparing(p->p.id));return out;
    }
    void clear(){buses.clear();heldCount=0;}
}

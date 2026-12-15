package org.chargajoe.chajajwo;

import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.chargajoe.chajajwo.CircularTracker.Point;

/** Interpolates accepted observations for the map. Source positions and expiry stay in CityBusState. */
final class CityBusMotion {
    private static final double MAX_ROAD_METERS=600;
    private static final double MAX_DIRECT_METERS=300;
    private final Map<String,Path> paths=new HashMap<>();
    private final Map<String,Glide> glides=new HashMap<>();

    CityBusMotion(JSONObject file){
        JSONObject routes=file.optJSONObject("routes");
        if(routes==null)return;
        for(CityBusFeed.Route route:CityBusFeed.ROUTES){
            Path path=Path.read(routes.optJSONArray(route.number));
            if(path!=null)paths.put(route.number,path);
        }
    }

    Point position(CityBusFeed.Vehicle vehicle,double now){
        String key=vehicle.key();
        Glide old=glides.get(key);
        Point observed=new Point(vehicle.lat,vehicle.lng);
        if(old!=null&&old.observed.lat==observed.lat&&old.observed.lng==observed.lng)return old.position(now);

        Path path=paths.get(vehicle.route.number);
        Glide next;
        if(old==null){
            double start=path==null?Double.NaN:path.locate(observed,Double.NaN);
            next=Double.isFinite(start)?new Glide(observed,now,path,start,0):new Glide(observed,observed,now);
        }else{
            Point here=old.position(now);
            double start=Double.NaN;
            if(path!=null)start=old.path==path?old.pathDistance(now):path.locate(here,Double.NaN);
            double target=Double.isFinite(start)?path.locate(observed,start):Double.NaN;
            double advance=Double.isFinite(target)?path.forward(start,target):Double.NaN;
            if(advance<=MAX_ROAD_METERS)next=new Glide(observed,now,path,start,advance);
            else next=new Glide(here.distance(observed)>MAX_DIRECT_METERS?observed:here,observed,now);
        }
        glides.put(key,next);
        return next.position(now);
    }

    void retain(java.util.Set<String> active){glides.keySet().retainAll(active);}

    private static final class Glide {
        final Point observed,from;
        final double began,start,advance;
        final Path path;

        Glide(Point from,Point observed,double began){
            this.from=from;this.observed=observed;this.began=began;
            path=null;start=0;advance=0;
        }

        Glide(Point observed,double began,Path path,double start,double advance){
            this.observed=observed;this.began=began;this.path=path;this.start=start;this.advance=advance;
            from=null;
        }

        double progress(double now){return Math.min(1,Math.max(0,(now-began)*1000/CityBusFeed.POLL_MILLIS));}
        double pathDistance(double now){return start+advance*progress(now);}
        Point position(double now){return path==null?lerp(from,observed,progress(now)):path.coordinate(pathDistance(now));}
    }

    private static Point lerp(Point from,Point to,double t){
        return new Point(from.lat+(to.lat-from.lat)*t,from.lng+(to.lng-from.lng)*t);
    }

    private static final class Path {
        final Point[] points;
        final double[] starts;
        final double length;

        private Path(Point[] points){
            this.points=points;
            starts=new double[points.length];
            for(int i=1;i<points.length;i++)starts[i]=starts[i-1]+points[i-1].distance(points[i]);
            length=starts[points.length-1]+points[points.length-1].distance(points[0]);
        }

        static Path read(JSONArray rows){
            if(rows==null||rows.length()<2)return null;
            Point[] points=new Point[rows.length()];
            for(int i=0;i<points.length;i++){
                JSONArray row=rows.optJSONArray(i);
                if(row==null||row.length()!=2)return null;
                double lat=row.optDouble(0),lng=row.optDouble(1);
                if(!BuildingCatalog.validCoordinate(lat,lng))return null;
                points[i]=new Point(lat,lng);
            }
            Path path=new Path(points);
            return path.length>0?path:null;
        }

        double forward(double from,double to){
            double delta=(to-from)%length;
            return delta<0?delta+length:delta;
        }

        Point coordinate(double distance){
            double position=forward(0,distance);
            int low=0,high=starts.length-1;
            while(low<high){int mid=(low+high+1)/2;if(starts[mid]<=position)low=mid;else high=mid-1;}
            int next=(low+1)%points.length;
            double segment=(next==0?length:starts[next])-starts[low];
            return lerp(points[low],points[next],segment==0?0:(position-starts[low])/segment);
        }

        double locate(Point observed,double hint){
            double cos=Math.cos(Math.toRadians(observed.lat));
            double best=Double.POSITIVE_INFINITY,match=Double.NaN;
            for(int i=0;i<points.length;i++){
                Point a=points[i],b=points[(i+1)%points.length];
                double ax=(a.lng-observed.lng)*111195*cos,ay=(a.lat-observed.lat)*111195;
                double dx=(b.lng-a.lng)*111195*cos,dy=(b.lat-a.lat)*111195;
                double squared=dx*dx+dy*dy;
                double t=squared==0?0:Math.max(0,Math.min(1,-(ax*dx+ay*dy)/squared));
                double offset=Math.hypot(ax+dx*t,ay+dy*t);
                if(offset>40)continue;
                double along=starts[i]+Math.sqrt(squared)*t;
                double forward=Double.isFinite(hint)?forward(hint,along):0;
                double score=offset+.25*(forward>length-50?2*(length-forward):forward);
                if(score<best){best=score;match=along;}
            }
            return match;
        }
    }
}

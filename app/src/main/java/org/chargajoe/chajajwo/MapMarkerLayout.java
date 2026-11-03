package org.chargajoe.chajajwo;

import java.util.*;

/** Screen-space port of iOS MapMarkerLayout. Geographic coordinates never change. */
final class MapMarkerLayout {
    static final class Rect {
        final double x,y,w,h;
        Rect(double x,double y,double w,double h){this.x=x;this.y=y;this.w=w;this.h=h;}
        Rect offset(double dx,double dy){return new Rect(x+dx,y+dy,w,h);}
        Rect expand(double gap){return new Rect(x-gap,y-gap,w+2*gap,h+2*gap);}
        boolean intersects(Rect r){return x<r.x+r.w&&x+w>r.x&&y<r.y+r.h&&y+h>r.y;}
        boolean contains(Rect r){return r.x>=x&&r.y>=y&&r.x+r.w<=x+w&&r.y+r.h<=y+h;}
        double overlap(Rect r){return Math.max(0,Math.min(x+w,r.x+r.w)-Math.max(x,r.x))*Math.max(0,Math.min(y+h,r.y+r.h)-Math.max(y,r.y));}
    }
    static final class Marker {
        String id;Rect rect;int priority;
        Marker(String id,Rect rect,int priority){this.id=id;this.rect=rect;this.priority=priority;}
    }
    static Map<String,double[]> place(List<Marker> markers,List<Rect> obstacles,Rect viewport,double gap){
        List<Rect> occupied=new ArrayList<>();for(Rect r:obstacles)if(r.intersects(viewport))occupied.add(r.expand(gap));
        List<Marker> sorted=new ArrayList<>(markers);sorted.sort((a,b)->a.priority==b.priority?a.id.compareTo(b.id):Integer.compare(b.priority,a.priority));
        Map<String,double[]> result=new LinkedHashMap<>();
        for(Marker m:sorted){
            Rect base=m.rect;boolean collides=occupied.stream().anyMatch(base::intersects);
            if(!base.intersects(viewport)||!collides){result.put(m.id,new double[]{0,0});if(base.intersects(viewport))occupied.add(base.expand(gap));continue;}
            Set<Double> xs=new TreeSet<>(Arrays.asList(0.0,viewport.x+4-base.x,viewport.x+viewport.w-4-base.x-base.w));
            Set<Double> ys=new TreeSet<>(Arrays.asList(0.0,viewport.y+4-base.y,viewport.y+viewport.h-4-base.y-base.h));
            for(Rect r:occupied){xs.add(r.x-base.x-base.w-1);xs.add(r.x+r.w-base.x+1);ys.add(r.y-base.y-base.h-1);ys.add(r.y+r.h-base.y+1);}
            List<double[]> candidates=new ArrayList<>();
            for(double x:xs)for(double y:ys){double dx=Math.rint(x),dy=Math.rint(y);if(viewport.expand(-3).contains(base.offset(dx,dy)))candidates.add(new double[]{dx,dy});}
            candidates.sort((a,b)->{int c=Double.compare(a[0]*a[0]+a[1]*a[1],b[0]*b[0]+b[1]*b[1]);if(c==0)c=Double.compare(a[1],b[1]);return c==0?Double.compare(a[0],b[0]):c;});
            double[] best={0,0};double bestOverlap=Double.POSITIVE_INFINITY;
            for(double[] d:candidates){Rect r=base.offset(d[0],d[1]);double overlap=0;for(Rect o:occupied)overlap+=r.overlap(o);if(overlap<bestOverlap){best=d;bestOverlap=overlap;}if(overlap==0)break;}
            result.put(m.id,best);occupied.add(base.offset(best[0],best[1]).expand(gap));
        }return result;
    }
}

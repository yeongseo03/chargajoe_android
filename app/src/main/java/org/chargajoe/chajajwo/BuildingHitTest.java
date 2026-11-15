package org.chargajoe.chajajwo;

import java.util.List;

/** PR #15: both a 32dp screen radius and a 45m geographic limit must pass. */
final class BuildingHitTest {
    static final class Target {
        final String id;final double lat,lng,x,y;
        Target(String id,double lat,double lng,double x,double y){this.id=id;this.lat=lat;this.lng=lng;this.x=x;this.y=y;}
    }
    static String select(double x,double y,double lat,double lng,int zoom,List<Target> targets){
        if(zoom<15||!Double.isFinite(x)||!Double.isFinite(y)||!BuildingCatalog.validCoordinate(lat,lng))return null;
        Target best=null;double nearest=32;
        for(Target target:targets){
            if(!BuildingCatalog.validCoordinate(target.lat,target.lng)||!Double.isFinite(target.x)||!Double.isFinite(target.y)
                    ||BuildingCatalog.distance(lat,lng,target.lat,target.lng)>45)continue;
            double d=Math.hypot(target.x-x,target.y-y);
            if(d<nearest||(d==nearest&&(best==null||target.id.compareTo(best.id)<0))){best=target;nearest=d;}
        }return best==null?null:best.id;
    }
    static int sheetHeight(int requested,int mapHeight,int topObstruction,int minimumMap){
        return mapHeight<=0?requested:Math.min(requested,Math.max(0,mapHeight-topObstruction-minimumMap));
    }
}

package org.chargajoe.chajajwo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Per-route observations retain their original lifetime through errors and filter changes. */
final class CityBusState {
    final CityBusFeed.Route route;
    private final Map<String,CityBusFeed.Vehicle> vehicles=new LinkedHashMap<>();
    long checkedAtMillis;private boolean received,failed;
    CityBusState(CityBusFeed.Route route){this.route=route;}
    boolean accept(CityBusFeed.Snapshot snapshot){
        if(received&&snapshot.checkedAtMillis<=checkedAtMillis)return false;
        for(CityBusFeed.Vehicle next:snapshot.vehicles){
            if(!route.id.equals(next.route.id))continue;
            CityBusFeed.Vehicle previous=vehicles.get(next.id);
            if(previous!=null){
                if(next.sourceMillis<=previous.sourceMillis)continue;
                double seconds=(next.sourceMillis-previous.sourceMillis)/1000.0;
                if(new CircularTracker.Point(previous.lat,previous.lng).distance(new CircularTracker.Point(next.lat,next.lng))>60+45*seconds)continue;
            }
            vehicles.put(next.id,next);
        }
        checkedAtMillis=snapshot.checkedAtMillis;received=true;failed=false;return true;
    }
    void fail(){failed=true;}
    List<CityBusFeed.Vehicle> positions(double now){
        vehicles.values().removeIf(v->v.age(now)>=CityBusFeed.STALE_SECONDS);
        return new ArrayList<>(vehicles.values());
    }
    boolean lastKnown(CityBusFeed.Vehicle v,double now){return failed||v.sourceMillis<checkedAtMillis-30_000||v.age(now)>=30;}
    String status(double now){
        List<CityBusFeed.Vehicle> current=positions(now);
        if(!current.isEmpty())return current.size()+"대"+(current.stream().anyMatch(v->lastKnown(v,now))?" · 갱신 지연 · 마지막 확인 위치":" · 실시간 위치");
        if(failed)return "위치를 불러오지 못했어요 · 재연결 중";
        return received?"제공된 차량 위치가 없어요":"실시간 위치 확인 중";
    }
}

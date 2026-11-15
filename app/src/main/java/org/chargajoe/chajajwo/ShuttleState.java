package org.chargajoe.chajajwo;

import java.util.List;
import org.json.JSONException;

/** Main-thread session state survives UI/filter changes without renewing stale observations. */
final class ShuttleState {
    final CircularTracker tracker;
    long checkedAtMillis;
    private boolean received,failed;
    private int sourceCount;
    ShuttleState(CircularTracker tracker){this.tracker=tracker;}

    boolean accept(ShuttleFeed.Snapshot snapshot,double now) throws JSONException {
        // A cached/replayed or out-of-order response is not a fresh observation.
        if(received&&snapshot.checkedAtMillis<=checkedAtMillis)return false;
        tracker.update(snapshot.vehicles,now,snapshot.observedAt);
        checkedAtMillis=snapshot.checkedAtMillis;sourceCount=snapshot.vehicles.length();received=true;failed=false;return true;
    }
    void fail(){failed=true;}
    boolean lastKnown(CircularTracker.Position position){return failed||position.lastKnown;}
    String status(List<CircularTracker.Position> positions){
        if(!positions.isEmpty()){
            for(CircularTracker.Position p:positions)if(lastKnown(p))return "위치 갱신 지연 · 마지막 확인 위치";
            return "교내순환 · 운행사 제공 추정 위치";
        }
        if(failed)return "실시간 위치를 불러오지 못했어요";
        if(!received)return "실시간 위치 확인 중";
        if(sourceCount==0)return "현재 제공되는 차량 위치가 없어요";
        return "위치 갱신이 지연되고 있어요";
    }
    String badge(List<CircularTracker.Position> positions){
        if(!positions.isEmpty()){
            for(CircularTracker.Position p:positions)if(lastKnown(p))return "셔틀 "+positions.size()+"대 · 갱신 지연";
            return "셔틀 "+positions.size()+"대";
        }
        return !received&&!failed?"셔틀 확인 중":failed?"셔틀 재연결 중":sourceCount==0?"셔틀 위치 없음":"셔틀 갱신 지연";
    }
}

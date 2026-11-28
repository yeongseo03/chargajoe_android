package org.chargajoe.chajajwo;

import java.time.Instant;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class CityBusTest {
    static final long EPOCH=Instant.parse("2026-11-28T16:12:00Z").toEpochMilli();
    final CityBusFeed.Route route=CityBusFeed.ROUTES.get(0);
    JSONObject bus(String time) throws Exception {
        return new JSONObject().put("rtId",100100250).put("vehId",123456789).put("plainNo","서울74사1234")
                .put("adirection","중앙대학교").put("posX",126.952).put("posY",37.460).put("isrunyn","1").put("dataTm",time);
    }
    JSONObject response(String timestamp,JSONArray rows) throws Exception {
        return new JSONObject().put("ResponseVO",new JSONObject().put("code",0).put("timestamp",timestamp)
                .put("data",new JSONObject().put("resultList",rows)));
    }
    CityBusFeed.Snapshot snapshot(int second,String time,double now) throws Exception {
        return CityBusFeed.parse(route,response(String.format("2026-11-29T01:12:%02d.000",second),new JSONArray().put(bus(time))),EPOCH+second*1000,now);
    }
    void reject(JSONObject feed) throws Exception {
        try{CityBusFeed.parse(route,feed,EPOCH,0);fail("Invalid snapshot accepted");}catch(org.json.JSONException expected){}
    }
    @Test public void threeVerifiedSeoulRoutesUseHttpsWithoutEmbeddedKeys(){
        assertEquals("5511",route.number);assertEquals("100100250",route.id);
        assertEquals("5516",CityBusFeed.ROUTES.get(1).number);assertEquals("100100253",CityBusFeed.ROUTES.get(1).id);
        assertEquals("5513",CityBusFeed.ROUTES.get(2).number);assertEquals("100100251",CityBusFeed.ROUTES.get(2).id);
        for(CityBusFeed.Route r:CityBusFeed.ROUTES)assertTrue(r.endpoint().startsWith("https://bus.go.kr/"));
    }
    @Test public void numericIdsAndSeoulMidnightSourceTimeUseActualCoordinates() throws Exception {
        CityBusFeed.Snapshot s=snapshot(0,"20261129011145",100);CityBusFeed.Vehicle v=s.vehicles.get(0);
        assertEquals(EPOCH,s.checkedAtMillis);assertEquals(EPOCH-15000,v.sourceMillis);assertEquals(15,v.age(100),.001);
        assertEquals("5511:123456789",v.key());assertEquals(37.460,v.lat,0);assertEquals(126.952,v.lng,0);assertEquals("중앙대학교",v.direction);
    }
    @Test public void invalidRowsAndOtherRoutesCannotPolluteValidPositions() throws Exception {
        JSONArray rows=new JSONArray().put(bus("20261129011200")).put(bus("20261129011200"))
                .put(bus("20261129011200").put("rtId",100100253)).put(bus("20261129011200").put("posY",0))
                .put(bus("20261129011200").put("isrunyn","0")).put(JSONObject.NULL);
        assertEquals(1,CityBusFeed.parse(route,response("2026-11-29T01:12:00",rows),EPOCH,0).vehicles.size());
        reject(response("2026-11-29T01:12:00",new JSONArray().put(bus("bad"))));
    }
    @Test public void errorAndStaleResponseCannotMasqueradeAsEmptySuccess() throws Exception {
        JSONObject failed=response("2026-11-29T01:12:00",new JSONArray());failed.getJSONObject("ResponseVO").put("code",-2);reject(failed);
        reject(response("2026-11-29T01:10:30",new JSONArray()));reject(response("2026-11-29T01:12:06",new JSONArray()));
        reject(response("invalid",new JSONArray()));
        assertTrue(CityBusFeed.parse(route,response("2026-11-29T01:12:00",new JSONArray()),EPOCH,0).vehicles.isEmpty());
    }
    @Test public void staleFutureAndInvalidVehicleTimesAreRejected() throws Exception {
        for(String time:new String[]{"20261129011030","20261129011206","20260230011200"})
            reject(response("2026-11-29T01:12:00",new JSONArray().put(bus(time))));
    }
    @Test public void stationaryGpsAppearsImmediatelyAndReplayedObservationNeverRenewsAge() throws Exception {
        CityBusState state=new CityBusState(route);assertTrue(state.accept(snapshot(0,"20261129011200",0)));
        assertEquals(1,state.positions(0).size());CityBusFeed.Vehicle original=state.positions(0).get(0);
        assertTrue(state.accept(snapshot(20,"20261129011200",20)));assertSame(original,state.positions(20).get(0));
        assertFalse(state.accept(snapshot(0,"20261129011200",20)));assertTrue(state.positions(90).isEmpty());
    }
    @Test public void freshUnchangedGpsIsIndependentObservationWithoutInventingMotion() throws Exception {
        CityBusState state=new CityBusState(route);state.accept(snapshot(0,"20261129011200",0));state.accept(snapshot(20,"20261129011220",20));
        CityBusFeed.Vehicle v=state.positions(95).get(0);assertEquals(37.460,v.lat,0);assertEquals(75,v.age(95),0);
        assertTrue(state.positions(110).isEmpty());
    }
    @Test public void missingRowsAndErrorsRetainOnlyOriginalRemainingLifetime() throws Exception {
        CityBusState state=new CityBusState(route);state.accept(snapshot(0,"20261129011200",0));
        state.accept(CityBusFeed.parse(route,response("2026-11-29T01:12:20",new JSONArray()),EPOCH+20000,20));state.fail();
        assertEquals(1,state.positions(30).size());assertTrue(state.status(30).contains("마지막 확인"));
        assertTrue(state.positions(90).isEmpty());assertTrue(state.status(90).contains("불러오지"));
    }
    @Test public void oneRouteFailureDoesNotChangeOtherRoutesOrCollideVehicleIds() throws Exception {
        CityBusState a=new CityBusState(route),b=new CityBusState(CityBusFeed.ROUTES.get(1));a.accept(snapshot(0,"20261129011200",0));
        JSONObject row=bus("20261129011200").put("rtId",100100253);
        b.accept(CityBusFeed.parse(b.route,response("2026-11-29T01:12:00",new JSONArray().put(row)),EPOCH,0));a.fail();
        assertTrue(a.lastKnown(a.positions(1).get(0),1));assertFalse(b.lastKnown(b.positions(1).get(0),1));
        assertNotEquals(a.positions(1).get(0).key(),b.positions(1).get(0).key());
    }
    @Test public void outlierAndOlderVehicleDataCannotMoveOrRenewMarker() throws Exception {
        CityBusState state=new CityBusState(route);state.accept(snapshot(0,"20261129011200",0));
        JSONObject jumped=bus("20261129011205").put("posX",127.5);
        state.accept(CityBusFeed.parse(route,response("2026-11-29T01:12:05",new JSONArray().put(jumped)),EPOCH+5000,5));
        assertEquals(126.952,state.positions(5).get(0).lng,0);assertEquals(EPOCH,state.positions(5).get(0).sourceMillis);
        state.accept(snapshot(20,"20261129011159",20));assertEquals(EPOCH,state.positions(20).get(0).sourceMillis);
        state.accept(snapshot(25,"20261129011225",25));assertEquals(EPOCH+25000,state.positions(25).get(0).sourceMillis);
    }
    @Test public void oversizedResponseAndCancelledRequestAreRejected() throws Exception {
        JSONArray rows=new JSONArray();for(int i=0;i<257;i++)rows.put(bus("20261129011200"));reject(response("2026-11-29T01:12:00",rows));
        CityBusFeed.Request request=new CityBusFeed.Request(route,()->0);request.cancel();
        try{request.fetch();fail("Cancelled request executed");}catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("cancelled"));}
    }
}

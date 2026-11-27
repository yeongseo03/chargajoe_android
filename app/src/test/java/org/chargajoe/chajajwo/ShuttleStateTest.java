package org.chargajoe.chajajwo;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class ShuttleStateTest {
    static final long EPOCH=Instant.parse("2026-11-15T06:00:00Z").toEpochMilli();
    CircularTracker tracker() throws Exception {
        return new CircularTracker(new JSONObject(new String(Files.readAllBytes(Paths.get("src/main/assets/circular_route.json")),StandardCharsets.UTF_8)));
    }
    JSONArray bus(String id,double x,double y) throws Exception {return new JSONArray().put(new JSONObject().put("id",id).put("x",x).put("y",y));}
    JSONArray bus(double y) throws Exception {return bus("100",195,y);}
    JSONObject feed(long seconds,JSONArray rows) throws Exception {
        return new JSONObject().put("routeId","41946").put("checkedAt",Instant.ofEpochMilli(EPOCH+seconds*1000).toString()).put("vehicles",rows);
    }
    void accept(ShuttleState s,long seconds,JSONArray rows) throws Exception {s.accept(ShuttleFeed.parse(feed(seconds,rows),EPOCH+seconds*1000,seconds),seconds);}

    @Test public void missingRowsHoldEachVehicleIndependentlyWithoutBlinking() throws Exception {
        CircularTracker t=tracker();JSONArray both=bus(136).put(bus("200",116,188).getJSONObject(0));t.update(both,0);
        CircularTracker.Point original=t.positions(0).get(0).point;
        t.update(bus("200",116,188),5);assertEquals(2,t.positions(5).size());assertTrue(t.positions(5).get(0).lastKnown);
        t.update(new JSONArray(),10);assertEquals(2,t.positions(10).size());
        t.update(both,15);assertEquals(2,t.positions(15).size());assertEquals(0,original.distance(t.positions(15).get(0).point),.001);
        t.update(bus("200",116,188),30);assertEquals(2,t.positions(30).size());
        assertEquals("100 expires from its own last observation",1,t.positions(35).size());assertEquals("200",t.positions(35).get(0).id);
    }
    @Test public void oneOutlierKeepsLastGoodPointAndRecoversOnNextGoodObservation() throws Exception {
        CircularTracker t=tracker();t.update(bus(136),0);CircularTracker.Point before=t.positions(0).get(0).point;
        t.update(bus(341),5);assertEquals(1,t.positions(5).size());assertEquals(0,before.distance(t.positions(5).get(0).point),.001);assertTrue(t.positions(5).get(0).lastKnown);
        t.update(bus(136),10);assertFalse(t.positions(10).get(0).lastKnown);assertEquals(0,before.distance(t.positions(10).get(0).point),.001);
    }
    @Test public void persistentResetReanchorsOnlyAfterIndependentConfirmation() throws Exception {
        CircularTracker t=tracker();t.update(bus(341),0);CircularTracker.Point before=t.positions(0).get(0).point;
        t.update(bus(136),5);t.update(bus(136),10);assertEquals(0,before.distance(t.positions(10).get(0).point),.001);
        t.update(bus(136),15);assertFalse(t.positions(15).get(0).lastKnown);assertTrue(before.distance(t.positions(15).get(0).point)>1000);
        assertEquals("A correction is not fabricated reverse driving",0,t.positions(15).get(0).changes);
    }
    @Test public void offRouteAndMalformedRowsDoNotEraseGoodVehiclesOrRenewExpiry() throws Exception {
        CircularTracker t=tracker();t.update(bus(136),0);
        t.update(new JSONArray().put(JSONObject.NULL).put(new JSONObject().put("id","100").put("x",Double.MAX_VALUE).put("y",136)),5);
        assertEquals(1,t.positions(5).size());
        t.update(bus("100",155,200),10);assertEquals(1,t.positions(10).size());assertTrue(t.positions(10).get(0).lastKnown);
        assertTrue(t.positions(20).isEmpty());
    }
    @Test public void partialBadFeedStillUpdatesOtherVehicles() throws Exception {
        JSONArray rows=bus(136).put(new JSONObject().put("id","bad").put("x","NaN").put("y",100)).put(JSONObject.NULL);
        ShuttleFeed.Snapshot snapshot=ShuttleFeed.parse(feed(0,rows),EPOCH,0);
        assertEquals(1,snapshot.vehicles.length());assertEquals(2,snapshot.rejectedRows);
        ShuttleState s=new ShuttleState(tracker());s.accept(snapshot,0);assertEquals(1,s.tracker.positions(0).size());
    }
    @Test public void repeatedSnapshotAndOldResponseCannotKeepVehicleAliveOrRewindIt() throws Exception {
        ShuttleState s=new ShuttleState(tracker());accept(s,0,bus(136));
        assertFalse(s.accept(ShuttleFeed.parse(feed(0,bus(136)),EPOCH+15000,15),15));
        assertTrue(s.tracker.positions(20).isEmpty());accept(s,25,bus(188));
        assertFalse(s.accept(ShuttleFeed.parse(feed(24,bus(136)),EPOCH+26000,26),26));assertEquals(EPOCH+25000,s.checkedAtMillis);
    }
    @Test public void responseAgeConsumesRemainingPerVehicleLifetime() throws Exception {
        ShuttleState s=new ShuttleState(tracker());s.accept(ShuttleFeed.parse(feed(0,bus(136)),EPOCH+15000,100),100);
        assertEquals(15,s.tracker.positions(100).get(0).observationAge,.001);
        assertTrue(s.tracker.positions(100).get(0).lastKnown);assertTrue(s.tracker.positions(105).isEmpty());
    }
    @Test public void requestFailureKeepsFreshDataAndThenExpiresWithHonestStatus() throws Exception {
        ShuttleState s=new ShuttleState(tracker());accept(s,0,bus(136));s.fail();
        assertEquals(1,s.tracker.positions(5).size());assertTrue(s.status(s.tracker.positions(5)).contains("마지막 확인"));
        assertTrue(s.badge(s.tracker.positions(5)).contains("갱신 지연"));
        assertTrue(s.tracker.positions(20).isEmpty());assertEquals("실시간 위치를 불러오지 못했어요",s.status(s.tracker.positions(20)));
        accept(s,25,bus(188));assertFalse(s.lastKnown(s.tracker.positions(25).get(0)));
    }
    @Test public void emptyFeedUsesGracePeriodThenShowsNoLocationsWithoutClaimingServiceStatus() throws Exception {
        ShuttleState s=new ShuttleState(tracker());accept(s,0,bus(136));accept(s,5,new JSONArray());
        assertTrue(s.status(s.tracker.positions(5)).contains("마지막 확인"));
        assertEquals("제공된 차량 위치가 없어요",s.status(s.tracker.positions(20)));
        assertEquals("셔틀 위치 없음",s.badge(s.tracker.positions(20)));
    }
    @Test public void unchangedIndependentObservationsDoNotInventMovement() throws Exception {
        ShuttleState s=new ShuttleState(tracker());accept(s,0,bus(136));CircularTracker.Point p=s.tracker.positions(0).get(0).point;
        for(int time=5;time<=120;time+=5){accept(s,time,bus(136));assertEquals(0,p.distance(s.tracker.positions(time).get(0).point),.0001);assertEquals(0,s.tracker.positions(time).get(0).changes);}
    }
    @Test public void interpolationFollowsLoopSeamInsteadOfTakingLongWayRound() throws Exception {
        CircularTracker t=tracker();JSONObject last=t.stops.getJSONObject(13),first=t.stops.getJSONObject(0);JSONArray xy=last.getJSONArray("diagram");
        t.update(bus("100",xy.getDouble(0),xy.getDouble(1)),0);
        for(int time=5;time<30;time+=5)t.update(bus("100",xy.getDouble(0),xy.getDouble(1)),time);
        JSONArray destination=first.getJSONArray("diagram");t.update(bus("100",destination.getDouble(0),destination.getDouble(1)),30);
        CircularTracker.Point previous=t.positions(30).get(0).point;
        for(int frame=1;frame<=100;frame++){CircularTracker.Point p=t.positions(30+frame*.05).get(0).point;assertTrue(previous.distance(p)<10);previous=p;}
        JSONArray geo=first.getJSONArray("geo");assertTrue(previous.distance(new CircularTracker.Point(geo.getDouble(0),geo.getDouble(1)))<35);
    }
    @Test public void duplicateVehicleIdsCannotCreateTwoMarkers() throws Exception {
        ShuttleFeed.Snapshot snapshot=ShuttleFeed.parse(feed(0,bus(136).put(bus(188).getJSONObject(0))),EPOCH,0);
        assertEquals(1,snapshot.vehicles.length());assertEquals(1,snapshot.rejectedRows);
    }
    @Test public void cancelledRequestNeverOpensNetwork() throws Exception {
        ShuttleFeed.Request request=new ShuttleFeed.Request(()->0);request.cancel();
        try{request.fetch();fail("Cancelled request executed");}catch(java.io.IOException expected){assertTrue(expected.getMessage().contains("cancelled"));}
    }
    @Test public void parkedVehicleExpiresAfterThreeMinutesWithoutInventingMovement() throws Exception {
        CircularTracker t=tracker();t.update(bus(136),0);t.update(bus(138),5);
        for(int time=10;time<=180;time+=5)t.update(bus(138),time);
        assertEquals(1,t.positions(184).size());t.update(bus(138),185);assertTrue(t.positions(185).isEmpty());
        t.update(bus(140),190);assertEquals(1,t.positions(190).size());assertTrue(t.positions(190).get(0).changes>0);
    }
}

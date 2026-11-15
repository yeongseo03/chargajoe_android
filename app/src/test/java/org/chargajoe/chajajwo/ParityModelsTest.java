package org.chargajoe.chajajwo;

import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public class ParityModelsTest {
    JSONObject route() throws Exception{return new JSONObject(new String(Files.readAllBytes(Paths.get("src/main/assets/circular_route.json")),java.nio.charset.StandardCharsets.UTF_8));}
    JSONArray quests() throws Exception{return new JSONArray(new String(Files.readAllBytes(Paths.get("src/main/assets/quests.json")),java.nio.charset.StandardCharsets.UTF_8));}
    JSONArray bus(double y)throws Exception{return new JSONArray().put(new JSONObject().put("id","100").put("x",195).put("y",y));}
    @Test public void serverFeedReplacesAtomicallyAndClearsAccountState()throws Exception{
        QuestStore store=new QuestStore(new JSONArray());
        JSONObject row=new JSONObject().put("id","11111111-1111-4111-8111-111111111111").put("title","서버 퀘스트").put("reward",1000).put("coordinate",new JSONObject().put("latitude",37.46).put("longitude",126.95)).put("my_participation_status","accepted");
        store.replace(new JSONArray().put(row));assertEquals(37.46,store.quests.get(0).getDouble("latitude"),.00001);assertEquals("accepted",store.progress.get(row.getString("id")));
        try{store.replace(new JSONArray().put(new JSONObject(row.toString()).put("coordinate",new JSONObject())));fail();}catch(Exception expected){}
        assertEquals(1,store.quests.size());store.clear();assertTrue(store.quests.isEmpty());assertTrue(store.progress.isEmpty());
    }
    @Test public void everyQuestSurvivesEveryZoomAndInputOrder()throws Exception{
        QuestStore s=new QuestStore(quests());
        for(int z=10;z<=21;z++){
            List<List<JSONObject>> groups=QuestStore.groups(s.quests,z);assertEquals(6,groups.stream().mapToInt(List::size).sum());
            List<JSONObject> reversed=new ArrayList<>(s.quests);Collections.reverse(reversed);
            assertEquals(signature(groups),signature(QuestStore.groups(reversed,z)));
        }
    }
    String signature(List<List<JSONObject>> groups){StringBuilder s=new StringBuilder();for(List<JSONObject> g:groups){s.append("[");for(JSONObject q:g)s.append(q.optString("id"));s.append("]");}return s.toString();}
    @Test public void colocatedQuestsRemainAccessibleAtMaximumZoom()throws Exception{
        JSONObject q=quests().getJSONObject(0),copy=new JSONObject(q.toString()).put("id","duplicate");
        List<List<JSONObject>> groups=QuestStore.groups(Arrays.asList(q,copy),21);assertEquals(1,groups.size());assertEquals(2,groups.get(0).size());
    }
    @Test public void mapOffsetsAvoidFoodAndEachOtherWithoutDroppingMarkers(){
        MapMarkerLayout.Rect food=new MapMarkerLayout.Rect(180,180,100,40),viewport=new MapMarkerLayout.Rect(0,0,600,600);
        List<MapMarkerLayout.Marker> markers=Arrays.asList(new MapMarkerLayout.Marker("q2",new MapMarkerLayout.Rect(180,180,100,40),0),new MapMarkerLayout.Marker("q1",new MapMarkerLayout.Rect(180,180,100,40),1));
        Map<String,double[]> positions=MapMarkerLayout.place(markers,List.of(food),viewport,8);assertEquals(2,positions.size());
        List<MapMarkerLayout.Rect> occupied=new ArrayList<>(List.of(food.expand(8)));
        for(String id:positions.keySet()){double[] d=positions.get(id);MapMarkerLayout.Rect placed=new MapMarkerLayout.Rect(180,180,100,40).offset(d[0],d[1]);
            assertTrue(viewport.contains(placed));for(MapMarkerLayout.Rect previous:occupied)assertFalse(previous.intersects(placed));occupied.add(placed.expand(8));}
        assertEquals(180,food.x,.001);
    }
    @Test public void routeHasFourteenAccurateStopAnchors()throws Exception{
        CircularTracker t=new CircularTracker(route());assertEquals(14,t.stops.length());assertTrue(t.totalRoad()>4000&&t.totalRoad()<12000);
        for(int i=0;i<t.stops.length();i++){
            JSONObject stop=t.stops.getJSONObject(i);JSONArray xy=stop.getJSONArray("diagram"),geo=stop.getJSONArray("geo");
            t.clear();t.update(new JSONArray().put(new JSONObject().put("id","1").put("x",xy.getDouble(0)).put("y",xy.getDouble(1))),0);
            assertTrue(stop.getString("name"),t.positions(0).get(0).point.distance(new CircularTracker.Point(geo.getDouble(0),geo.getDouble(1)))<35);
        }
    }
    @Test public void unchangedFeedDoesNotInventMovementAndStaleVehiclesDisappear()throws Exception{
        CircularTracker t=new CircularTracker(route());t.update(bus(136),0);CircularTracker.Point start=t.positions(0).get(0).point;
        assertEquals(-1,t.positions(0).get(0).movementAge,0);assertEquals("농생대",t.positions(0).get(0).nextStop);
        t.update(bus(136),5);assertEquals(0,start.distance(t.positions(6).get(0).point),.0001);assertTrue(t.positions(25).isEmpty());
        t.update(new JSONArray(),6);assertEquals(1,t.positions(6).size());assertTrue(t.positions(6).get(0).lastKnown);assertTrue(t.positions(25).isEmpty());
    }
    @Test public void framesRemainContinuousAcrossFeedRetargets()throws Exception{
        CircularTracker t=new CircularTracker(route());t.update(bus(136),0);t.update(bus(138),5);CircularTracker.Point previous=t.positions(5).get(0).point;
        for(int frame=1;frame<=200;frame++){
            double now=5+frame*.05;if(frame==100){CircularTracker.Point before=t.positions(now).get(0).point;t.update(bus(140),now);assertEquals(0,before.distance(t.positions(now).get(0).point),.0001);}
            CircularTracker.Point p=t.positions(now).get(0).point;assertTrue(previous.distance(p)>.001);assertTrue(previous.distance(p)<2);assertTrue(p.lat<previous.lat);previous=p;
        }
    }
    @Test public void coarseRepeatedUpdatesKeepMovingThenStopAtConfirmedPoint()throws Exception{
        CircularTracker t=new CircularTracker(route());t.update(bus(136),0);CircularTracker.Point origin=t.positions(0).get(0).point;
        for(int time=5;time<30;time+=5)t.update(bus(136),time);t.update(bus(188),30);assertEquals(0,origin.distance(t.positions(30).get(0).point),.0001);
        CircularTracker.Point previous=origin;
        for(int time=31;time<=35;time++){
            CircularTracker.Point p=t.positions(time).get(0).point;if(time%5==0){t.update(bus(188),time);assertEquals(0,p.distance(t.positions(time).get(0).point),.0001);}
            assertTrue(previous.distance(p)>1);previous=p;
        }
        assertEquals(0,previous.distance(t.positions(40).get(0).point),.0001);assertTrue(t.positions(55).isEmpty());
    }
    @Test public void jitterAndInvalidJumpsCannotTeleportVehicle()throws Exception{
        CircularTracker t=new CircularTracker(route());t.update(bus(136),0);t.update(bus(138),5);CircularTracker.Point valid=t.positions(10).get(0).point;
        t.update(bus(136),10);assertEquals(0,valid.distance(t.positions(12).get(0).point),.0001);
        t.update(bus(239),15);assertEquals(1,t.positions(15).size());assertTrue(t.positions(15).get(0).lastKnown);assertEquals(0,valid.distance(t.positions(15).get(0).point),.0001);assertEquals(1,t.heldCount);
    }
    @Test public void feedRejectsOtherRoutesStaleTimesAndInvalidIds()throws Exception{
        long now=System.currentTimeMillis();JSONObject feed=new JSONObject().put("routeId","41946").put("checkedAt",Instant.ofEpochMilli(now).toString()).put("vehicles",bus(136));
        assertTrue(CircularTracker.validFeed(feed,now));assertFalse(CircularTracker.validFeed(feed,now+21000));
        assertFalse(CircularTracker.validFeed(new JSONObject(feed.toString()).put("routeId","41841"),now));
        feed.getJSONArray("vehicles").getJSONObject(0).put("id","<unsafe>");assertFalse(CircularTracker.validFeed(feed,now));
    }
    @Test public void operatorSnapshotsAnimateMovingBusWithoutMovingParkedBuses()throws Exception{
        // Coarse coordinates captured from the public operator feed on 2026-11-09.
        JSONArray first=new JSONArray("[{id:'4531',x:195,y:193},{id:'4521',x:195,y:294},{id:'4525',x:195,y:294},{id:'4526',x:195,y:294},{id:'4536',x:195,y:346},{id:'4524',x:116,y:193}]");
        CircularTracker t=new CircularTracker(route());t.update(first,0);assertEquals(6,t.positions(0).size());
        Map<String,CircularTracker.Point> initial=new HashMap<>();for(CircularTracker.Position p:t.positions(0))initial.put(p.id,p.point);
        for(int time=5;time<=35;time+=5)t.update(first,time);
        JSONArray next=new JSONArray(first.toString());next.getJSONObject(0).put("y",244);t.update(next,40);
        assertEquals(6,t.positions(40).size());double moved=0;
        for(CircularTracker.Position p:t.positions(45)){
            double distance=initial.get(p.id).distance(p.point);
            if(p.id.equals("4531")){moved=distance;assertEquals(1,p.changes);}
            else assertEquals("Unchanged operator coordinates must not invent movement",0,distance,.001);
        }
        assertTrue("Confirmed movement should interpolate between operator updates",moved>1);
        assertTrue(t.positions(61).isEmpty());
    }
}

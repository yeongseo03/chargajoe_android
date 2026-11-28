package org.chargajoe.chajajwo;

import org.json.*;
import org.junit.Test;
import java.time.*;
import java.util.*;
import static org.junit.Assert.*;

public class CampusPlannerTest {
    JSONObject lesson(String id,int day,int start,int end)throws Exception{return new JSONObject().put("id",id).put("title","수업").put("weekday",day).put("startMinute",start).put("endMinute",end);}
    @Test public void touchingClassesDoNotConflictButOverlapDoes()throws Exception{List<JSONObject> classes=Arrays.asList(lesson("a",2,540,600));assertFalse(CampusPlanner.conflicts(lesson("b",2,600,660),classes));assertTrue(CampusPlanner.conflicts(lesson("b",2,599,660),classes));assertFalse(CampusPlanner.conflicts(lesson("a",2,540,610),classes));assertFalse(CampusPlanner.conflicts(lesson("b",3,550,590),classes));}
    @Test public void rejectsInvalidAndOvernightClasses()throws Exception{assertTrue(CampusPlanner.validClass(lesson("a",1,1380,1440)));assertFalse(CampusPlanner.validClass(lesson("a",0,540,600)));assertFalse(CampusPlanner.validClass(lesson("a",2,600,540)));assertFalse(CampusPlanner.validClass(lesson("a",2,600,600)));assertFalse(CampusPlanner.validClass(lesson("a",2,540,600).put("title"," ")));}
    @Test public void nextClassUsesSeoulWeekdayAndStrictlyFutureStart()throws Exception{ZonedDateTime monday=ZonedDateTime.of(2026,11,30,10,0,0,0,ZoneId.of("Asia/Seoul"));List<JSONObject> classes=Arrays.asList(lesson("started",2,600,660),lesson("next",2,660,720),lesson("tomorrow",3,550,600));assertEquals("next",CampusPlanner.nextClass(classes,monday).getString("id"));assertNull(CampusPlanner.nextClass(classes,monday.plusHours(3)));assertEquals(2,CampusPlanner.weekday(monday));}
    @Test public void facilitySearchUsesEveryTokenAndUnicodeNormalization(){assertTrue(PlaceDirectory.matches("파스쿠찌 111","파스쿠찌","111동"));assertFalse(PlaceDirectory.matches("파스쿠찌 301","파스쿠찌","111동"));assertTrue(PlaceDirectory.matches("ＧＳ２５","GS25"));assertEquals(-2,PlaceDirectory.floorOrder("지하2층"));assertTrue(PlaceDirectory.natural("75-1동","301동")<0);assertEquals("",PlaceDirectory.menuImage("../private.png"));assertEquals("PlaceMenu-cafe109-desserts",PlaceDirectory.menuImage("menu_photos/cafe109-desserts.jpg"));}
    @Test public void treasureProximityIsBoundedAtFiftyMetres()throws Exception{JSONObject t=new JSONObject().put("latitude",37.46630).put("longitude",126.94835);assertTrue(TreasureStore.nearby(t,37.46630+49/111195.0,126.94835));assertFalse(TreasureStore.nearby(t,37.46630+51/111195.0,126.94835));assertFalse(TreasureStore.nearby(t,Double.NaN,126.94835));}
}

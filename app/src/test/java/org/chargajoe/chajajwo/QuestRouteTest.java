package org.chargajoe.chajajwo;

import static org.junit.Assert.*;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class QuestRouteTest {
    private static final ZonedDateTime MONDAY=ZonedDateTime.parse("2026-12-14T09:00:00+09:00[Asia/Seoul]");

    @Test public void routeUsesWeekdayAndConsecutiveKnownBuildings() throws Exception {
        JSONObject unknown=lesson("미등록", "", 2, 660, 700);
        List<JSONObject> classes=Arrays.asList(lesson("월1","1",2,540,600),unknown,
                lesson("월3","2",2,780,840),lesson("화1","1",3,540,600),lesson("화2","2",3,660,720));
        QuestRoute route=QuestRoute.next(classes,catalog(),MONDAY);
        assertNotNull(route);
        assertEquals(MONDAY.plusDays(1).plusHours(1),route.departure);
        assertEquals(60,route.availableMinutes);
        assertNull(QuestRoute.next(classes.subList(0,3),catalog(),MONDAY));
    }

    @Test public void ranksShortDetoursAndIgnoresClosedOwnOrParticipatedQuests() throws Exception {
        QuestRoute route=QuestRoute.next(Arrays.asList(lesson("시작","1",2,540,600),lesson("도착","2",2,665,720)),catalog(),MONDAY);
        JSONObject onPath=quest("on",37.4605,126.9520);
        JSONObject nearby=quest("near",37.4605,126.9512);
        JSONObject far=quest("far",37.4605,126.9480);
        JSONObject closed=quest("closed",37.4605,126.9520).put("status","completed");
        JSONObject own=quest("mine",37.4605,126.9520).put("is_mine",true);
        JSONObject submitted=quest("submitted",37.4605,126.9520).put("my_participation_status","submitted");
        List<QuestRoute.Match> matches=route.matches(Arrays.asList(nearby,closed,own,submitted,far,onPath));
        assertEquals(2,matches.size());
        assertSame(onPath,matches.get(0).quest);
        assertEquals(0,matches.get(0).offsetMeters);
        assertTrue(matches.get(1).extraMeters>0);
    }

    @Test public void reducedTimeInActiveGapRejectsDetoursAndDoesNotBridgeToThePast() throws Exception {
        List<JSONObject> classes=Arrays.asList(lesson("시작","1",2,540,600),lesson("도착","2",2,620,680));
        QuestRoute route=QuestRoute.next(classes,catalog(),MONDAY.plusHours(1).plusMinutes(8));
        assertEquals(12,route.availableMinutes);
        assertEquals(1,route.matches(Arrays.asList(quest("on",37.4605,126.9520),quest("off",37.4605,126.9511))).size());
        QuestRoute next=QuestRoute.next(classes,catalog(),MONDAY.plusHours(2));
        assertEquals(MONDAY.plusWeeks(1).plusHours(1),next.departure);
    }

    @Test public void fieldVisitFollowsResultSubmissionEligibility() throws Exception {
        JSONObject quest=quest("state",37.4605,126.9520);
        assertTrue(QuestStore.canSubmit(quest));
        assertFalse(QuestStore.canSubmit(quest.put("my_participation_status","submitted")));
        assertTrue(QuestStore.canSubmit(quest.put("my_participation_status","rejected")));
        quest.put("mode","firstCome").put("my_participation_status",JSONObject.NULL);
        assertFalse(QuestStore.canSubmit(quest));
        assertTrue(QuestStore.canSubmit(quest.put("status","assigned").put("my_participation_status","accepted")));
        assertFalse(QuestStore.canSubmit(quest.put("status","completed")));
    }

    private static JSONObject lesson(String title,String building,int weekday,int start,int end) throws Exception {
        return new JSONObject().put("title",title).put("buildingNumber",building).put("weekday",weekday).put("startMinute",start).put("endMinute",end);
    }

    private static BuildingCatalog catalog() throws Exception {
        return new BuildingCatalog(new JSONArray().put(new JSONObject().put("id","from").put("number","1").put("latitude",37.460).put("longitude",126.952))
                .put(new JSONObject().put("id","to").put("number","2").put("latitude",37.461).put("longitude",126.952)));
    }

    private static JSONObject quest(String id,double lat,double lng) throws Exception {
        return new JSONObject().put("id",id).put("title",id).put("latitude",lat).put("longitude",lng).put("reward",1000).put("status","open").put("mode","resultReward");
    }
}

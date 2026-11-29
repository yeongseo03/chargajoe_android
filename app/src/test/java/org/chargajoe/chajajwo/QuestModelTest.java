package org.chargajoe.chajajwo;
import org.junit.Test;
import org.json.*;
import java.time.*;
import static org.junit.Assert.*;
public class QuestModelTest {
 @Test public void headerRoundTripKeepsBodyReadable()throws Exception{
  ZonedDateTime deadline=ZonedDateTime.of(2026,11,30,14,50,0,0,QuestModel.SEOUL);
  String details=QuestModel.compose("중앙도서관 관정관","6층 프린터","snu-62-1",deadline,1200,"흑백 A4 단면 12장이에요.");
  assertTrue(details.startsWith("[픽업] 중앙도서관 관정관 · 6층 프린터 #snu-62-1\n[마감] "));
  JSONObject q=QuestModel.parse(new JSONObject().put("details",details));
  assertEquals("중앙도서관 관정관",q.getString("pickup_name"));assertEquals("6층 프린터",q.getString("pickup_detail"));assertEquals("snu-62-1",q.getString("pickup_id"));
  assertEquals(deadline.toInstant().toEpochMilli(),q.getLong("deadline_ms"));assertEquals(1200,q.getInt("expense"));assertEquals("흑백 A4 단면 12장이에요.",q.getString("body"));
  assertEquals("14:50",QuestModel.clock(q.getLong("deadline_ms")));
 }
 @Test public void legacyDetailsStayUntouched()throws Exception{
  JSONObject q=QuestModel.parse(new JSONObject().put("details","수업 자료를 출력해 주세요.\n[픽업] 본문 속 문구"));
  assertEquals("",q.getString("pickup_name"));assertEquals(0,q.getLong("deadline_ms"));assertTrue(q.getString("body").endsWith("[픽업] 본문 속 문구"));
 }
 @Test public void composeStripsInjectedMarkersAndCapsExpense()throws Exception{
  String d=QuestModel.compose("A\n[마감] 2026-01-01T00:00+09:00","#evil","bad id!",null,50000,"본문");
  JSONObject q=QuestModel.parse(new JSONObject().put("details",d));
  assertEquals(0,q.getLong("deadline_ms"));assertEquals("",q.getString("pickup_id"));assertEquals(10000,q.getInt("expense"));assertEquals("본문",q.getString("body"));
 }
 @Test public void rewardSuggestionMatchesDesignExample(){
  int m=QuestModel.walkMeters(37.45903,126.95247,37.46353,126.95092);
  assertTrue(m>600&&m<700);assertEquals(9,QuestModel.walkMinutes(m));
  int[] s=QuestModel.suggestedReward(m,40);assertEquals(3000,s[1]);assertEquals(2500,s[0]);assertEquals(3500,s[2]);
  assertEquals(4000,QuestModel.suggestedReward(m,20)[1]);assertEquals(1500,QuestModel.suggestedReward(0,-1)[1]);
 }
 @Test public void detourIsZeroWhenQuestLiesOnTheWay(){
  double[] me={37.45903,126.95247},next={37.46353,126.95092};
  assertEquals(0,QuestModel.detourMinutes(me,me,next,next));
  assertTrue(QuestModel.detourMinutes(me,new double[]{37.4526,126.9521},next,next)>5);
  assertEquals(Integer.MAX_VALUE,QuestModel.detourMinutes(null,null,next,next));
 }
 @Test public void runnerStepsFollowServerParticipation()throws Exception{
  assertEquals(0,QuestModel.step(new JSONObject(),false));
  assertEquals(1,QuestModel.step(new JSONObject().put("my_participation_status","accepted"),false));
  assertEquals(2,QuestModel.step(new JSONObject().put("my_participation_status","accepted"),true));
  assertEquals(3,QuestModel.step(new JSONObject().put("my_participation_status","submitted"),true));
  assertEquals(4,QuestModel.step(new JSONObject().put("my_participation_status","approved"),false));
 }
}

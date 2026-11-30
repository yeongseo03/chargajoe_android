package org.chargajoe.chajajwo;
import static org.junit.Assert.*;
import java.util.*;
import org.json.JSONObject;
import org.junit.Test;
public final class AnalyticsStateTest {
    final long wall=1_795_975_200_000L;
    AnalyticsState enabled(){AnalyticsState s=new AnalyticsState("android","1.1.3","qa");s.consent(true,0,wall);s.resume("home",0,wall);return s;}
    @Test public void noConsentMeansNoIdentifierOrEvents(){AnalyticsState s=new AnalyticsState("android","1","qa");s.resume("home",0,wall);s.tick(60_000,wall+60_000);assertEquals(0,s.queued());assertEquals("",s.visitor);}
    @Test public void foregroundTimeExcludesBackgroundAndRepeatedScreens(){AnalyticsState s=enabled();s.tick(10_000,wall+10_000);s.screen("home",10_000,wall+10_000);s.pause(12_000,wall+12_000);s.tick(72_000,wall+72_000);s.resume("dining",72_000,wall+72_000);s.tick(77_000,wall+77_000);assertEquals(17,s.batch(wall+77_000).stream().mapToInt(e->e.seconds).sum());assertEquals(2,s.batch(wall+77_000).stream().filter(e->e.name.equals("screen_view")).count());}
    @Test public void thirtyMinutesStartsNewSession(){AnalyticsState s=enabled();String first=s.session;s.pause(1000,wall+1000);s.resume("home",1_801_001,wall+1_801_001);assertNotEquals(first,s.session);}
    @Test public void identityChangeDropsOldQueueAndDoesNotSendUserId()throws Exception{AnalyticsState s=enabled();String old=s.visitor;s.identity("member-a",2000,wall+2000);assertNotEquals(old,s.visitor);assertTrue(s.batch(wall+2000).stream().allMatch(e->e.owner.equals("member-a")));JSONObject p=s.batch(wall+2000).get(0).payload();assertFalse(p.has("user_id"));assertEquals("qa",p.getString("environment"));}
    @Test public void optOutPurgesIdentifiersAndPendingRecords(){AnalyticsState s=enabled();s.consent(false,10_000,wall+10_000);s.tick(20_000,wall+20_000);assertEquals(0,s.queued());assertEquals("",s.visitor);assertEquals("",s.session);}
    @Test public void acknowledgementNeverRemovesNewGenerationEvents(){AnalyticsState s=enabled();List<String> ids=new ArrayList<>();for(AnalyticsState.Event e:s.batch(wall))ids.add(e.id);s.identity("other",1000,wall+1000);int count=s.queued();s.acknowledge(ids);assertEquals(count,s.queued());}
    @Test public void offlineRetriesKeepIdsAndExpireAfter24Hours()throws Exception{AnalyticsState s=enabled();String id=s.batch(wall).get(0).id;JSONObject saved=s.persisted();AnalyticsState t=new AnalyticsState("android","1.1.3","qa");t.consent(true,0,wall);t.restore(saved,wall+1000);assertEquals(id,t.batch(wall+1000).get(0).id);assertEquals(0,t.batch(wall+AnalyticsState.MAX_AGE+1).size());}
    @Test public void delayedTimerCannotAddAnUnboundedDuration(){AnalyticsState s=enabled();s.tick(600_000,wall+600_000);assertEquals(60,s.batch(wall+600_000).stream().mapToInt(e->e.seconds).sum());}
}

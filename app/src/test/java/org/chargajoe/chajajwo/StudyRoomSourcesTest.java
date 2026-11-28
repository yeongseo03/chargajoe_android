package org.chargajoe.chajajwo;

import org.junit.Test;
import static org.junit.Assert.*;

public class StudyRoomSourcesTest {
    @Test public void officialSourcesHaveWorkingNavigationPolicies(){
        assertEquals(4,StudyRoomSources.ALL.size());
        for(StudyRoomSources.Source source:StudyRoomSources.ALL){assertTrue(source.name,StudyRoomSources.allowed(source.url));assertFalse(source.hours.isEmpty());}
        assertTrue(StudyRoomSources.find("kwanjeong").login);
        assertEquals("kwanjeong",StudyRoomSources.find(null).id);
        assertEquals("kwanjeong",StudyRoomSources.forBuilding("62-1"));
        assertEquals("kwanjeong",StudyRoomSources.forBuilding("62"));
        assertNull(StudyRoomSources.forBuilding("85")); // College building is not the library (#81).
        assertNull(StudyRoomSources.forBuilding("63"));
    }
    @Test public void schoolSsoAndCalendarRoutesWork(){
        assertTrue(StudyRoomSources.schoolBrowser(StudyRoomSources.find("kwanjeong").url));
        assertFalse(StudyRoomSources.schoolBrowser(StudyRoomSources.find("dental").url));
        assertFalse(StudyRoomSources.schoolBrowser("https://k-rsv.snu.ac.kr.evil.example/"));
        assertTrue(StudyRoomSources.allowed("https://nsso.snu.ac.kr/sso/auth"));
        assertTrue(StudyRoomSources.allowed("https://k-rsv.snu.ac.kr:443/NEW_SNU_BOOKING/pc"));
        assertTrue(StudyRoomSources.allowed("https://calendar.google.com/calendar/embed?mode=WEEK"));
    }
    @Test public void untrustedLinksCannotEnterTheOfficialBrowser(){
        for(String url:new String[]{null,"", "javascript:alert(1)","intent://login", "file:///sdcard/test.html",
            "http://k-rsv.snu.ac.kr/", "https://k-rsv.snu.ac.kr.evil.example/", "https://evilsnu.ac.kr/",
            "https://k-rsv.snu.ac.kr@evil.example/", "https://evil@k-rsv.snu.ac.kr/",
            "https://k-rsv.snu.ac.kr:8443/", "https://calendar.google.com.evil.example/calendar/",
            "https://calendar.google.com/", "https://example.com/"})assertFalse(String.valueOf(url),StudyRoomSources.allowed(url));
    }
    @Test public void roomQueriesFindTheDirectory(){
        assertTrue(StudyRoomSources.matches("스터디룸 예약"));assertTrue(StudyRoomSources.matches("관정"));
        assertTrue(StudyRoomSources.matches("공동 학습실"));assertFalse(StudyRoomSources.matches(""));assertFalse(StudyRoomSources.matches("식당"));
    }
}

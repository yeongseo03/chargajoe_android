package org.chargajoe.chajajwo;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class MapFeaturesTest {
    BuildingCatalog catalog() throws Exception {return new BuildingCatalog(new JSONArray(new String(Files.readAllBytes(Paths.get("src/main/assets/campus_buildings.json")),StandardCharsets.UTF_8)));}
    JSONObject number(BuildingCatalog catalog,String number){return catalog.all().stream().filter(b->number.equals(BuildingCatalog.text(b,"number"))).findFirst().orElseThrow();}
    final DirectionsURL.Endpoint hall=new DirectionsURL.Endpoint("63동 · 학생회관",37.459,126.9502),library=new DirectionsURL.Endpoint("62동 · 중앙도서관",37.4598,126.9525);
    @Test public void allBuildingsAndOfficialFacilitySourcesRemainAvailableOffline() throws Exception {
        BuildingCatalog catalog=catalog();assertEquals(251,catalog.rows.length());Set<String> ids=new HashSet<>();int facilities=0;
        for(JSONObject b:catalog.all()){
            assertTrue(ids.add(b.getString("id")));JSONObject details=b.getJSONObject("details");assertFalse(details.getString("summary").isEmpty());assertFalse(details.getString("usage").isEmpty());
            JSONArray rows=details.getJSONArray("facilities");facilities+=rows.length();Set<String> facilityIds=new HashSet<>();for(int i=0;i<rows.length();i++)assertTrue(facilityIds.add(rows.getJSONObject(i).getString("id")));
            JSONArray sources=details.getJSONArray("sources");assertTrue(sources.length()>0);
            for(int i=0;i<sources.length();i++){JSONObject source=sources.getJSONObject(i);URI url=new URI(source.getString("url"));assertEquals("https",url.getScheme());assertTrue(url.getHost().equals("snu.ac.kr")||url.getHost().endsWith(".snu.ac.kr"));assertFalse(source.getString("checkedAt").isEmpty());}
        }assertEquals(646,facilities);
    }
    @Test public void facilityEnglishAndExactNumberQueriesShareTheCompleteCatalog() throws Exception {
        BuildingCatalog catalog=catalog();JSONObject hall=number(catalog,"63");String id=hall.getString("id");
        assertEquals(id,catalog.search("63동").get(0).getString("id"));assertEquals(id,catalog.search("６３동").get(0).getString("id"));
        assertTrue(catalog.search("약국").stream().anyMatch(b->id.equals(b.optString("id"))));assertTrue(catalog.search("STUDENT CENTER").stream().anyMatch(b->id.equals(b.optString("id"))));
        assertTrue(catalog.search("학생회관 약국").stream().anyMatch(b->id.equals(b.optString("id"))));assertTrue(catalog.search("학생회관 존재하지않는시설").isEmpty());assertTrue(catalog.search("  ").isEmpty());
    }
    @Test public void phoneFloorsMuseumNoticeAndDormCorrectionMatchTheRequestedData() throws Exception {
        BuildingCatalog catalog=catalog();JSONObject details=number(catalog,"63").getJSONObject("details");JSONArray facilities=details.getJSONArray("facilities");boolean bookstore=false;
        for(int i=0;i<facilities.length();i++){JSONObject f=facilities.getJSONObject(i);if(f.getString("name").contains("서점")){assertEquals("지상2층",f.getString("floor"));bookstore=true;}}
        assertTrue(bookstore);assertEquals("tel:028805192",BuildingDetails.phone(details.getString("phone")));assertNull(BuildingDetails.phone("확인되지 않은 연락처"));
        assertTrue(number(catalog,"70").getJSONObject("details").getJSONArray("notices").length()>0);assertFalse(number(catalog,"901").getString("name").contains("대학원"));
    }
    @Test public void originalIdentitiesAndCoordinatesDoNotDriftDuringEnrichment() throws Exception {
        JSONArray old=new JSONArray(new String(Files.readAllBytes(Paths.get("../upstream/ios/Chajajwo/Core/Resources/campus_buildings.json")),StandardCharsets.UTF_8));BuildingCatalog catalog=catalog();
        assertEquals(old.length(),catalog.rows.length());
        for(int i=0;i<old.length();i++){JSONObject before=old.getJSONObject(i),after=catalog.find(before.getString("id"));assertNotNull(after);assertEquals(before.getDouble("latitude"),after.getDouble("latitude"),0);assertEquals(before.getDouble("longitude"),after.getDouble("longitude"),0);}
    }
    @Test public void legacyOptionalDetailsAndMissingBuildingNumbersStayReadable() throws Exception {
        BuildingCatalog catalog=new BuildingCatalog(new JSONArray("[{id:'legacy',name:'기존 장소',latitude:37.46,longitude:126.95,number:null}]"));
        assertEquals("기존 장소",BuildingCatalog.title(catalog.find("legacy")));assertEquals("캠퍼스 장소",BuildingCatalog.numberLabel(catalog.find("legacy")));assertEquals(1,catalog.search("기존").size());
    }
    @Test public void mapHitsRequireBothScreenAndGeographicBounds() {
        List<BuildingHitTest.Target> targets=Arrays.asList(new BuildingHitTest.Target("near",37.46,126.95,100,100),new BuildingHitTest.Target("far",37.47,126.95,100,100));
        assertEquals("near",BuildingHitTest.select(100,100,37.46,126.95,15,targets));assertEquals("near",BuildingHitTest.select(132,100,37.46,126.95,15,targets));
        assertNull(BuildingHitTest.select(133,100,37.46,126.95,15,targets));assertNull(BuildingHitTest.select(100,100,37.461,126.95,15,targets));assertNull(BuildingHitTest.select(100,100,37.46,126.95,14,targets));
        assertNull(BuildingHitTest.select(Double.NaN,100,37.46,126.95,18,targets));assertNull(BuildingHitTest.select(100,100,Double.NaN,126.95,18,targets));
    }
    @Test public void equalMapHitsUseStableIdOrderAndInvalidTargetsNeverMatch() {
        List<BuildingHitTest.Target> targets=Arrays.asList(new BuildingHitTest.Target("b",37.46,126.95,100,100),new BuildingHitTest.Target("a",37.46,126.95,100,100),new BuildingHitTest.Target("invalid",37.46,126.95,Double.POSITIVE_INFINITY,100));
        assertEquals("a",BuildingHitTest.select(100,100,37.46,126.95,18,targets));Collections.reverse(targets);assertEquals("a",BuildingHitTest.select(100,100,37.46,126.95,18,targets));
    }
    @Test public void poiMatchingDoesNotSelectDistantOrInvalidLocations() throws Exception {
        BuildingCatalog catalog=catalog();JSONObject hall=number(catalog,"63");assertEquals(hall,catalog.nearest(hall.getDouble("latitude"),hall.getDouble("longitude"),0));
        assertNull(catalog.nearest(37.5,126.9,45));assertNull(catalog.nearest(Double.NaN,126.95,45));assertNull(catalog.nearest(37.46,126.95,-1));
    }
    @Test public void expandedSheetReservesVisibleMapSpaceAtShortHeights() {
        assertEquals(500,BuildingHitTest.sheetHeight(580,800,200,100));assertEquals(300,BuildingHitTest.sheetHeight(580,600,200,100));assertEquals(360,BuildingHitTest.sheetHeight(360,800,200,100));
        assertEquals(0,BuildingHitTest.sheetHeight(580,250,200,100));
    }
    @Test public void routeKeepsBothEndpointsAndDefaultsToDocumentedTransportValues() throws Exception {
        for(DirectionsURL.Transport mode:DirectionsURL.Transport.values()){
            String route=DirectionsURL.route(hall,library,mode);assertTrue(route.contains("/link/by/"+mode.value+"/"));assertEquals(route,DirectionsURL.inApp(route));
            assertTrue(URLDecoder.decode(route,"UTF-8").contains("63동 · 학생회관,37.459,126.9502/62동 · 중앙도서관,37.4598,126.9525"));
        }
        assertTrue(URLDecoder.decode(DirectionsURL.route(library,hall,DirectionsURL.Transport.TRAFFIC),"UTF-8").contains("중앙도서관,37.4598,126.9525/63동"));
    }
    @Test public void sameOrInvalidEndpointsCannotGenerateARoute() {
        assertNull(DirectionsURL.route(hall,hall,DirectionsURL.Transport.WALK));assertNull(DirectionsURL.route(hall,new DirectionsURL.Endpoint("다른 이름",hall.lat,hall.lng),DirectionsURL.Transport.WALK));
        assertNull(DirectionsURL.route(hall,new DirectionsURL.Endpoint(" ",37.46,126.95),DirectionsURL.Transport.WALK));assertNull(DirectionsURL.route(hall,null,DirectionsURL.Transport.WALK));
        for(double[] p:new double[][]{{Double.NaN,126.95},{Double.POSITIVE_INFINITY,126.95},{90.01,126.95},{37.46,-180.01}})assertNull(DirectionsURL.destination("건물",p[0],p[1]));
    }
    @Test public void punctuationCannotChangeRouteStructureOrIntroduceParameters() throws Exception {
        String name="식당, 1/2층?출발=#도착% & +";String address=DirectionsURL.destination(name,37.46,126.95);URI url=new URI(address);
        assertNull(url.getQuery());assertNull(url.getFragment());assertEquals(3,url.getRawPath().chars().filter(c->c=='/').count());assertEquals(2,url.getRawPath().chars().filter(c->c==',').count());assertTrue(URLDecoder.decode(address,"UTF-8").contains(name));
    }
    @Test public void officialMobileAndLegacyMapPagesRemainInApp() {
        for(String address:Arrays.asList("https://map.kakao.com/link/to/test","https://applink.map.kakao.com/route?ep=37.46%2C126.95","https://m.map.kakao.com/actions/routeView#!/walk","https://place.map.kakao.com/123","https://map.daum.net/"))assertEquals(address,DirectionsURL.inApp(address));
        assertEquals("https://m.map.kakao.com/actions/routeView?end=campus#!/walk",DirectionsURL.inApp("http://m.map.kakao.com:80/actions/routeView?end=campus#!/walk"));
    }
    @Test public void externalSchemesStoresCredentialsAndLookalikeDomainsAreBlocked() {
        for(String address:Arrays.asList("kakaomap://route","intent://route#Intent;scheme=kakaomap;end","market://details?id=net.daum.android.map","https://play.google.com/store/apps/details?id=net.daum.android.map","https://apps.apple.com/app/id304608425","https://map.kakao.com.example.org/route","https://fakemap.kakao.com/","https://map.kakao.com@evil.example/","https://user@map.kakao.com/","https://map.kakao.com:8443/","file:///etc/passwd","javascript:alert(1)","about:blank","https://map.kakao.com\\@evil.example/"))assertNull(address,DirectionsURL.inApp(address));
    }
}

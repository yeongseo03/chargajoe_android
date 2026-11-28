package org.chargajoe.chajajwo;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class DiningMenuPolicyTest {
    List<JSONObject> bundled() throws Exception {
        JSONArray rows=new JSONObject(new String(Files.readAllBytes(Paths.get("src/main/assets/meals.json")),StandardCharsets.UTF_8)).getJSONArray("menus");
        List<JSONObject> result=new ArrayList<>();for(int i=0;i<rows.length();i++)result.add(rows.getJSONObject(i));return result;
    }
    @Test public void hiddenRestaurantsKeepTheirSourceDataButExposeNoMenus() throws Exception {
        List<JSONObject> source=bundled();int original=source.size();
        for(String building:Arrays.asList("101동","220동","30-2동")){
            List<JSONObject> rows=new ArrayList<>();for(JSONObject row:source)if(building.equals(row.optString("building")))rows.add(row);
            assertFalse("Fixture must contain "+building,rows.isEmpty());assertTrue(DiningMenuPolicy.visible(building,rows).isEmpty());
        }
        assertEquals(original,source.size());assertFalse(DiningMenuPolicy.hidesMenus("63동"));
    }
    @Test public void legacyDureFeedRetainsSelfCornerButRemovesMisclassifiedOrderDishes() throws Exception {
        List<JSONObject> source=new ArrayList<>();for(JSONObject row:bundled())if(row.optString("unit").startsWith("두레미담"))source.add(row);
        assertTrue(source.stream().anyMatch(row->row.optInt("priceWon")==14000));
        List<JSONObject> shown=DiningMenuPolicy.visible("75-1동",source);
        assertFalse(shown.isEmpty());assertTrue(shown.size()<source.size());
        assertTrue(shown.stream().allMatch(row->row.optString("unit").contains("셀프")&&row.isNull("priceWon")));
        assertTrue(shown.stream().anyMatch(row->row.optString("name").equals("그린샐러드")));
        assertFalse(shown.stream().anyMatch(row->row.optString("name").equals("고등어 소금구이")));
    }
    @Test public void explicitSectionsOverrideLegacyPriceFallback() throws Exception {
        JSONObject self=new JSONObject().put("unit","두레미담").put("section","<셀프코너>").put("name","직화제육볶음").put("priceWon",7700);
        JSONObject order=new JSONObject().put("unit","두레미담 셀프코너").put("section","주문식 메뉴").put("name","소갈비탕").put("priceWon",JSONObject.NULL);
        assertEquals(Collections.singletonList(self),DiningMenuPolicy.visible("75-1동",Arrays.asList(self,order)));
    }
    @Test public void otherCafeteriasAndFoodCourtTenantsAreUnaffected() throws Exception {
        List<JSONObject> rows=Arrays.asList(new JSONObject().put("unit","학생회관식당").put("name","제육덮밥").put("priceWon",5500),new JSONObject().put("unit","4층 푸드코드 토끼정").put("name","카레").put("priceWon",JSONObject.NULL));
        assertEquals(rows,DiningMenuPolicy.visible("75-1동",rows));
    }
    @Test public void blankOrPunctuationOnlyFeedRowsAreNotMenus() throws Exception {
        JSONObject dish=new JSONObject().put("unit","자하연식당").put("name","비빔밥");
        assertEquals(Collections.singletonList(dish),DiningMenuPolicy.visible("109동",Arrays.asList(new JSONObject().put("name",":"),new JSONObject().put("name"," "),new JSONObject().put("name","*"),dish)));
    }
}

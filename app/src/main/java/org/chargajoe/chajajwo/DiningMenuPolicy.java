package org.chargajoe.chajajwo;

import java.util.*;
import org.json.JSONObject;

/** Dining-tab presentation only; shared menus and the map catalog stay intact. */
final class DiningMenuPolicy {
    private static final java.util.regex.Pattern MENU_TEXT=java.util.regex.Pattern.compile("[\\p{L}\\p{N}]");
    private DiningMenuPolicy(){}
    static boolean hidesMenus(String building){return Arrays.asList("101동","220동","30-2동").contains(building);}
    static List<JSONObject> visible(String building,List<JSONObject> source){
        List<JSONObject> result=new ArrayList<>();if(hidesMenus(building))return result;
        for(JSONObject row:source){
            if(!MENU_TEXT.matcher(row.optString("name")).find())continue;
            String unit=row.optString("unit").replaceAll("\\s+","");
            if(unit.startsWith("버거운버거")||unit.startsWith("220동식당")||unit.startsWith("공대간이식당"))continue;
            if(unit.startsWith("두레미담")){
                String section=row.optString("section").replaceAll("\\s+","");
                if(section.isEmpty())section=row.optString("sectionName").replaceAll("\\s+","");
                if(!section.isEmpty()){
                    if(!section.contains("셀프"))continue;
                }else{
                    if(!unit.contains("셀프"))continue;
                    // Legacy normalized data loses the <주문식 메뉴> heading:
                    // its individually priced order dishes retain the self-corner
                    // unit. Self-corner side dishes have null prices in that feed.
                    // Prefer explicit section metadata when a future feed supplies it.
                    String name=row.optString("name");
                    if(!row.isNull("priceWon")&&!name.contains("셀프")&&!name.contains("뷔페"))continue;
                }
            }
            result.add(row);
        }
        return result;
    }
}

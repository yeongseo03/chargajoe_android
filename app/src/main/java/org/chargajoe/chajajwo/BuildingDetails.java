package org.chargajoe.chajajwo;

import android.content.Intent;
import android.net.Uri;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** PR #16's attributed information, combined with PR #15 dining links and PR #14 routes. */
final class BuildingDetails {
    static String phone(String value){
        Matcher match=Pattern.compile("0\\d{1,2}[- ]\\d{3,4}[- ]\\d{4}").matcher(value);
        return match.find()?"tel:"+match.group().replaceAll("\\D",""):null;
    }
    static String https(String value){
        try{URI url=new URI(value);return "https".equals(url.getScheme())&&url.getHost()!=null&&url.getRawUserInfo()==null?value:null;}catch(Exception e){return null;}
    }
    static void render(MainActivity a,LinearLayout content,JSONObject b){
        JSONObject details=b.optJSONObject("details");
        LinearLayout actions=a.row();
        addAction(a,actions,"카카오맵",()->a.open(DirectionsURL.map(b)));
        addAction(a,actions,"길찾기",()->a.home.directions(BuildingCatalog.title(b),b.optDouble("latitude"),b.optDouble("longitude")));
        content.addView(actions);LinearLayout more=a.row();
        addAction(a,more,"건물 간 길찾기",()->DirectionsPlannerActivity.open(a,b));
        String telephone=phone(BuildingCatalog.text(details,"phone"));
        if(telephone!=null)addAction(a,more,"전화 문의",()->{try{a.startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse(telephone)));}catch(Exception e){a.toast("연결할 앱을 찾을 수 없어요");}});
        content.addView(more);
        if(details!=null){
            a.gap(content,14);TextView category=a.text(BuildingCatalog.text(details,"category"),12,UiActivity.TEAL,true);content.addView(category);
            paragraph(a,content,BuildingCatalog.text(details,"summary"));paragraph(a,content,BuildingCatalog.text(details,"address"));
            JSONArray notices=details.optJSONArray("notices");
            if(notices!=null)for(int i=0;i<notices.length();i++){
                JSONObject notice=notices.optJSONObject(i);if(notice==null)continue;LinearLayout card=a.card(content);card.setBackground(a.shape(0xFFFFF2E6,12));
                card.addView(a.text(BuildingCatalog.text(notice,"title"),15,UiActivity.INK,true));paragraph(a,card,BuildingCatalog.text(notice,"body"));
                link(a,card,"공식 공지 · "+BuildingCatalog.text(notice,"checkedAt"),BuildingCatalog.text(notice,"sourceURL"));
            }
            a.section(content,"층별 시설");JSONArray facilities=details.optJSONArray("facilities");
            if(facilities==null||facilities.length()==0)a.note(content,"공식 지도에 등록된 층별 시설 정보가 없습니다.");
            else for(int i=0;i<facilities.length();i++){
                JSONObject facility=facilities.optJSONObject(i);if(facility==null)continue;LinearLayout row=a.row();row.setPadding(0,a.dp(8),0,a.dp(8));
                String floor=BuildingCatalog.text(facility,"floor");TextView floorText=a.text(floor.isEmpty()?"층 미등록":floor,12,UiActivity.TEAL,true);row.addView(floorText,new LinearLayout.LayoutParams(a.dp(78),-2));
                LinearLayout names=a.column();names.addView(a.text(BuildingCatalog.text(facility,"name"),14,UiActivity.INK,false));a.gap(names,4);names.addView(a.text(BuildingCatalog.text(facility,"category"),11,UiActivity.SUB,false));row.addView(names,new LinearLayout.LayoutParams(0,-2,1));content.addView(row);a.divider(content,UiActivity.LINE);
            }
            a.section(content,"이용 안내");paragraph(a,content,BuildingCatalog.text(details,"usage"));
            if(!BuildingCatalog.text(details,"phone").isEmpty())paragraph(a,content,"문의 · "+BuildingCatalog.text(details,"phone"));
            link(a,content,"운영기관 홈페이지",BuildingCatalog.text(details,"website"));
            JSONArray access=details.optJSONArray("accessibility");
            if(access!=null&&access.length()>0){a.section(content,"접근성 · 공식 지도 등록 정보");for(int i=0;i<access.length();i++)paragraph(a,content,access.optString(i));}
        }else{a.note(content,"상세정보는 서울대학교 공식 캠퍼스맵에서 확인해주세요.");link(a,content,"서울대학교 캠퍼스맵","https://map.snu.ac.kr/");}
        a.section(content,"위치 정보");paragraph(a,content,BuildingCatalog.numberLabel(b));
        paragraph(a,content,String.format(java.util.Locale.KOREA,"위도 %.5f · 경도 %.5f",b.optDouble("latitude"),b.optDouble("longitude")));
        boolean diningHeader=false;
        for(AppData.Place place:a.dining.places)if(!BuildingCatalog.text(b,"number").isEmpty()&&BuildingCatalog.numberLabel(b).equals(place.building)){
            if(!diningHeader){a.section(content,"이 건물의 식당");diningHeader=true;}
            a.action(content,place.name,()->a.home.showFood(place));
        }
        a.section(content,"정보 출처");
        if(BuildingCatalog.text(b,"source").equals("openstreetmap"))link(a,content,"지도 좌표 © OpenStreetMap contributors","https://www.openstreetmap.org/copyright");
        JSONArray sources=details==null?null:details.optJSONArray("sources");
        if(sources!=null)for(int i=0;i<sources.length();i++){
            JSONObject source=sources.optJSONObject(i);if(source==null)continue;
            link(a,content,BuildingCatalog.text(source,"title")+" · 확인 "+BuildingCatalog.text(source,"checkedAt"),BuildingCatalog.text(source,"url"));
        }
        if(sources==null||sources.length()==0)link(a,content,"출처: 서울대학교 캠퍼스 지도","https://map.snu.ac.kr/");
        if(details!=null)a.note(content,"시설·연락처 확인일 "+BuildingCatalog.text(details,"checkedAt"));
    }
    private static void addAction(UiActivity a,LinearLayout row,String title,Runnable action){
        Button button=a.button(title,0xFFE4F3F1,UiActivity.TEAL,action);button.setTextSize(14);button.setPadding(a.dp(6),0,a.dp(6),0);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,a.dp(48),1);p.setMargins(a.dp(2),a.dp(4),a.dp(2),0);row.addView(button,p);
    }
    private static void paragraph(UiActivity a,LinearLayout parent,String value){if(value.isEmpty())return;TextView text=a.text(value,14,UiActivity.SUB,false);text.setTextIsSelectable(true);text.setLineSpacing(a.dp(3),1);text.setPadding(0,a.dp(5),0,a.dp(5));parent.addView(text);}
    private static void link(UiActivity a,LinearLayout parent,String title,String address){String safe=https(address);if(safe==null)return;Button b=a.button(title,0,UiActivity.TEAL,()->a.open(safe));b.setTextSize(13);b.setMinHeight(a.dp(44));parent.addView(b,new LinearLayout.LayoutParams(-1,-2));}
}

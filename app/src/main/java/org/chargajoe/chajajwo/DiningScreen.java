package org.chargajoe.chajajwo;

import android.app.AlertDialog;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import org.json.*;

final class DiningScreen {
    final MainActivity a;final LinearLayout view,controls,list;LocalDate date=LocalDate.now(AppData.SEOUL);
    int meal=1,price;boolean onlyOpen,onlyFavorites;String query="";
    final Set<String> favorites;
    DiningScreen(MainActivity a){
        this.a=a;favorites=new HashSet<>(Arrays.asList(a.getPreferences(0).getString("cj_favorite_restaurants","").split("\\|")));
        view=a.column();LinearLayout header=a.page();a.title(header,"식당");EditText search=a.input(header,"식당 또는 메뉴 검색",false);
        search.addTextChangedListener(QuestScreen.watch(()->{query=search.getText().toString();renderList();}));controls=a.column();header.addView(controls);view.addView(header);
        list=a.page();view.addView(a.scroll(list),new LinearLayout.LayoutParams(-1,0,1));render();
    }
    void render(){
        controls.removeAllViews();LinearLayout r=a.row();r.addView(a.button("‹",()->changeDate(-1)));
        TextView day=a.text(date.format(DateTimeFormatter.ofPattern("M월 d일 (E)",Locale.KOREAN)),15,UiActivity.INK,true);day.setGravity(17);r.addView(day,new LinearLayout.LayoutParams(0,a.dp(44),1));
        r.addView(a.button("›",()->changeDate(1)));r.addView(a.button("오늘",()->{date=LocalDate.now(AppData.SEOUL);render();}));controls.addView(r);
        a.chips(controls,new String[]{"아침","점심","저녁"},meal,i->{meal=i;render();});a.chips(controls,new String[]{"전체 가격","5천원 이하","7천원 이하","1만원 이하"},price,i->{price=i;render();});
        LinearLayout toggles=a.row();CheckBox open=new CheckBox(a);open.setText("운영 중");open.setChecked(onlyOpen);open.setEnabled(date.equals(LocalDate.now(AppData.SEOUL)));open.setOnCheckedChangeListener((b,c)->{onlyOpen=c;renderList();});toggles.addView(open);
        CheckBox saved=new CheckBox(a);saved.setText("즐겨찾기");saved.setChecked(onlyFavorites);saved.setOnCheckedChangeListener((b,c)->{onlyFavorites=c;renderList();});toggles.addView(saved);controls.addView(toggles);renderList();
    }
    void changeDate(int delta){LocalDate next=date.plusDays(delta),today=LocalDate.now(AppData.SEOUL);if(next.isBefore(today.minusDays(30))||next.isAfter(today.plusDays(14)))return;date=next;if(!date.equals(today))onlyOpen=false;render();}
    List<JSONObject> menus(AppData.Place p){
        List<JSONObject> rows=new ArrayList<>(a.dining.menus(p,date,new String[]{"BREAKFAST","LUNCH","DINNER"}[meal],false));rows.addAll(a.dining.menus(p,date,"",true));
        int limit=new int[]{0,5000,7000,10000}[price];if(limit>0)rows.removeIf(m->m.isNull("priceWon")||m.optInt("priceWon")>limit);return rows;
    }
    boolean isOpen(AppData.Place p){
        String hours=a.dining.hours(p,LocalDate.now(AppData.SEOUL),null,null);Matcher m=Pattern.compile("(\\d{2}):(\\d{2})[–-](\\d{2}):(\\d{2})").matcher(hours);
        int now=LocalTime.now(AppData.SEOUL).getHour()*60+LocalTime.now(AppData.SEOUL).getMinute();
        while(m.find()){int start=Integer.parseInt(m.group(1))*60+Integer.parseInt(m.group(2)),end=Integer.parseInt(m.group(3))*60+Integer.parseInt(m.group(4));if(now>=start&&now<end)return true;}return false;
    }
    void renderList(){
        list.removeAllViews();if(a.dining==null)return;List<AppData.Place> rows=new ArrayList<>();
        for(AppData.Place p:a.dining.places){
            List<JSONObject> dishes=menus(p);if(onlyFavorites&&!favorites.contains(p.id)||onlyOpen&&!isOpen(p)||price>0&&dishes.isEmpty())continue;
            StringBuilder haystack=new StringBuilder(p.name);for(JSONObject m:dishes)haystack.append(m.optString("name")).append(m.optString("unit"));
            if(!haystack.toString().toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT)))continue;rows.add(p);
        }
        rows.sort((x,y)->{boolean a=menus(x).isEmpty(),b=menus(y).isEmpty();return a==b?x.name.compareTo(y.name):a?1:-1;});a.note(list,"서울대 관악캠퍼스 · 식당 "+rows.size()+"곳");
        for(AppData.Place p:rows){LinearLayout c=a.card(list);a.section(c,p.name);a.note(c,p.building+" · "+(isOpen(p)?"운영 중":"운영시간 확인"));
            for(JSONObject m:menus(p))menu(c,m);if(menus(p).isEmpty())a.note(c,"등록된 메뉴가 없어요");
            LinearLayout actions=a.row();actions.addView(a.button(favorites.contains(p.id)?"★ 즐겨찾기":"☆ 즐겨찾기",()->toggle(p)),new LinearLayout.LayoutParams(0,a.dp(44),1));
            actions.addView(a.button("상세",()->detail(p)),new LinearLayout.LayoutParams(0,a.dp(44),1));c.addView(actions);
        }if(rows.isEmpty())a.note(list,"조건에 맞는 식당이 없어요. 검색어나 필터를 바꿔보세요.");
    }
    void toggle(AppData.Place p){if(!favorites.add(p.id))favorites.remove(p.id);a.getPreferences(0).edit().putString("cj_favorite_restaurants",String.join("|",favorites)).apply();renderList();}
    void menu(LinearLayout c,JSONObject m){a.note(c,AppData.stall(m.optString("unit"))+" · "+m.optString("name")+(m.isNull("priceWon")?"":String.format(Locale.KOREA," · %,d원",m.optInt("priceWon"))));}
    void detail(AppData.Place p){
        LinearLayout c=a.page();a.note(c,date.toString()+" · "+p.building);for(String[] meal:new String[][]{{"BREAKFAST","아침"},{"LUNCH","점심"},{"DINNER","저녁"}}){
            a.section(c,meal[1]+" · "+a.dining.hours(p,date,meal[0],false));List<JSONObject> rows=a.dining.menus(p,date,meal[0],false);for(JSONObject m:rows)menu(c,m);if(rows.isEmpty())a.note(c,"등록된 메뉴가 없어요");
        }
        List<JSONObject> court=a.dining.menus(p,date,"",true);if(a.dining.hasFoodCourt(p)){a.section(c,"푸드코트 · "+a.dining.hours(p,date,null,true));for(JSONObject m:court)menu(c,m);}
        a.note(c,"운영시간 기준 · 공휴일과 임시 휴무는 매장 안내를 확인하세요.\n식단 갱신: "+a.dining.dining.optString("generatedAt","오프라인 저장본"));
        AlertDialog d=a.dialog(p.name,c);a.action(c,"지도에서 보기",()->{d.dismiss();a.showTab("home");a.home.focus(p.lat,p.lng);});a.action(c,"길찾기",()->a.home.directions(p.name,p.lat,p.lng));d.show();
    }
}

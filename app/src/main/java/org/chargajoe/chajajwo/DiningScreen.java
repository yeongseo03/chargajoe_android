package org.chargajoe.chajajwo;

import android.app.AlertDialog;
import android.widget.*;
import android.view.*;
import android.graphics.Typeface;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import org.json.*;

final class DiningScreen {
    final MainActivity a;final LinearLayout view,controls,list;LocalDate date=LocalDate.now(AppData.SEOUL);
    int meal=1,price;boolean onlyOpen,onlyFavorites;String query="";
    final String favoriteKey;final Set<String> favorites;final EditText search;final android.icu.text.RuleBasedCollator names=(android.icu.text.RuleBasedCollator)android.icu.text.Collator.getInstance(Locale.KOREAN);
    DiningScreen(MainActivity a){
        this.a=a;names.setNumericCollation(true);favoriteKey="cj_favorite_restaurants_"+a.service.userId();favorites=new HashSet<>(Arrays.asList(a.getPreferences(0).getString(favoriteKey,"").split("\\|")));
        view=a.column();view.setBackgroundColor(UiActivity.WHITE);Button today=a.button("오늘",0,0xFFC4500F,()->{date=LocalDate.now(AppData.SEOUL);render();});today.setPadding(0,0,0,0);
        android.widget.FrameLayout toolbar=new android.widget.FrameLayout(a);TextView toolbarTitle=a.text("식당",17,UiActivity.INK,true);toolbarTitle.setGravity(Gravity.CENTER);toolbar.addView(toolbarTitle,new android.widget.FrameLayout.LayoutParams(-1,-1));toolbar.addView(a.iconButton(R.drawable.ic_chevron_left,"지도",UiActivity.TEAL,()->a.showTab("home")),new android.widget.FrameLayout.LayoutParams(a.dp(44),a.dp(44),Gravity.LEFT));LinearLayout right=a.row();right.addView(today,new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));Button cafes=a.button("카페",0,UiActivity.TEAL,()->BuildingActivity.cafes(a));cafes.setPadding(0,0,0,0);right.addView(cafes,new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));toolbar.addView(right,new android.widget.FrameLayout.LayoutParams(a.dp(88),a.dp(44),Gravity.RIGHT));view.addView(toolbar,new LinearLayout.LayoutParams(-1,a.dp(44)));
        controls=a.column();controls.setPadding(a.dp(16),a.dp(8),a.dp(16),a.dp(14));view.addView(controls);
        LinearLayout searchHolder=a.column();search=a.searchField(searchHolder,"식당이나 메뉴 검색",UiActivity.BG);searchHolder.removeView(search);search.getLayoutParams().height=a.dp(44);
        search.addTextChangedListener(QuestScreen.watch(()->{query=search.getText().toString();renderList();}));
        a.divider(view,UiActivity.LINE);list=a.page();view.addView(a.scroll(list),new LinearLayout.LayoutParams(-1,0,1));render();
    }
    void render(){
        controls.removeAllViews();LinearLayout r=a.row();r.setBackground(a.shape(UiActivity.BG,12));r.addView(a.iconButton(R.drawable.ic_chevron_left,"전날 식단",UiActivity.TEAL,()->changeDate(-1)),new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));
        TextView day=a.text(date.format(DateTimeFormatter.ofPattern("M월 d일 (E)",Locale.KOREAN)),17,UiActivity.INK,true);day.setGravity(17);r.addView(day,new LinearLayout.LayoutParams(0,a.dp(44),1));
        r.addView(a.iconButton(R.drawable.ic_chevron_right,"다음날 식단",UiActivity.TEAL,()->changeDate(1)),new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));controls.addView(r);a.gap(controls,14);
        LinearLayout meals=a.row();String[] names={"아침","점심","저녁"};int[] icons={R.drawable.ic_sunrise,R.drawable.ic_sun,R.drawable.ic_moon};
        for(int i=0;i<names.length;i++){final int index=i;boolean on=meal==i;Button b=a.button(names[i],on?0x80FDD3B8:0,on?0xFFC4500F:UiActivity.SUB,()->{meal=index;render();});b.setTextSize(15);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setPadding(0,a.dp(10),0,a.dp(10));b.setBackground(a.shape(on?0x80FDD3B8:0,12));b.setCompoundDrawables(null,a.icon(icons[i],23,on?0xFFC4500F:UiActivity.SUB),null,null);b.setCompoundDrawablePadding(a.dp(6));b.setSelected(on);meals.addView(b,new LinearLayout.LayoutParams(0,a.dp(70),1));}controls.addView(meals);a.gap(controls,14);
        controls.addView(search);a.gap(controls,14);HorizontalScrollView sc=new HorizontalScrollView(a);sc.setHorizontalScrollBarEnabled(false);LinearLayout toggles=a.row();sc.addView(toggles);
        Button open=filterButton("지금 운영 중",R.drawable.ic_clock,onlyOpen,()->{onlyOpen=!onlyOpen;render();});open.setEnabled(date.equals(LocalDate.now(AppData.SEOUL)));open.setAlpha(open.isEnabled()?1f:.45f);toggles.addView(open,new LinearLayout.LayoutParams(-2,a.dp(36)));
        Button saved=filterButton("즐겨찾기",R.drawable.ic_star,onlyFavorites,()->{onlyFavorites=!onlyFavorites;render();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(36));lp.leftMargin=a.dp(8);toggles.addView(saved,lp);
        Button prices=filterButton(price==0?"가격":price==1?"6,000원 이하":"8,000원 이하",R.drawable.ic_chevron_down,price!=0,()->new AlertDialog.Builder(a).setTitle("메뉴 가격").setSingleChoiceItems(new String[]{"모든 가격","6,000원 이하","8,000원 이하"},price,(d,which)->{price=which;d.dismiss();render();}).setNegativeButton("닫기",null).show());LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-2,a.dp(36));pp.leftMargin=a.dp(8);toggles.addView(prices,pp);controls.addView(sc);renderList();
    }
    Button filterButton(String title,int icon,boolean selected,Runnable run){Button b=a.button(title,selected?0xFFFDD3B8:UiActivity.BG,selected?0xFFC4500F:UiActivity.INK,run);b.setTextSize(12);b.setPadding(a.dp(12),0,a.dp(12),0);a.leadingIcon(b,icon,13,selected?0xFFC4500F:UiActivity.SUB);b.setSelected(selected);return b;}
    void changeDate(int delta){LocalDate next=date.plusDays(delta),today=LocalDate.now(AppData.SEOUL);if(next.isBefore(today.minusDays(30))||next.isAfter(today.plusDays(14)))return;date=next;if(!date.equals(today))onlyOpen=false;render();}
    List<JSONObject> menus(AppData.Place p){
        List<JSONObject> rows=new ArrayList<>(a.dining.menus(p,date,new String[]{"BREAKFAST","LUNCH","DINNER"}[meal],false));rows.addAll(a.dining.menus(p,date,"",true));
        int limit=new int[]{0,6000,8000}[price];if(limit>0)rows.removeIf(m->m.isNull("priceWon")||m.optInt("priceWon")>limit);return rows;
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
        rows.sort((x,y)->{boolean a=menus(x).isEmpty(),b=menus(y).isEmpty();return a==b?names.compare(x.name,y.name):a?1:-1;});
        LinearLayout count=a.row();count.addView(a.text("서울대 관악캠퍼스",12,UiActivity.SUB,false),new LinearLayout.LayoutParams(0,-2,1));count.addView(a.text("식당 "+rows.size()+"곳",12,UiActivity.INK,true));list.addView(count);
        for(AppData.Place p:rows){LinearLayout c=a.card(list);c.setPadding(a.dp(16),a.dp(16),a.dp(16),a.dp(16));c.setBackground(a.shape(UiActivity.WHITE,18));LinearLayout header=a.row();header.setGravity(Gravity.TOP);LinearLayout names=a.column();names.addView(a.text(p.name,20,UiActivity.INK,true));a.gap(names,7);
            LinearLayout meta=a.row();if(date.equals(LocalDate.now(AppData.SEOUL))){String hours=a.dining.hours(p,date,null,null);String status=isOpen(p)?"운영 중":hours.contains("휴무")||hours.contains("휴관")?"휴무":hours.matches(".*\\d{2}:\\d{2}.*")?"운영 종료":"업데이트 필요";TextView badge=a.text(status,12,isOpen(p)?UiActivity.TEAL:UiActivity.SUB,false);badge.setPadding(a.dp(8),a.dp(2),a.dp(8),a.dp(2));badge.setBackground(a.shape(isOpen(p)?0x1F0F7F74:0x1F6B767D,8));meta.addView(badge);}
            TextView building=a.text(p.building,12,UiActivity.SUB,false);building.setPadding(a.dp(6),0,0,0);meta.addView(building);names.addView(meta);header.addView(names,new LinearLayout.LayoutParams(0,-2,1));
            Button favorite=a.iconButton(R.drawable.ic_star,p.name+(favorites.contains(p.id)?" 즐겨찾기 해제":" 즐겨찾기 추가"),0xFFC4500F,()->toggle(p));if(favorites.contains(p.id))favorite.setBackground(a.shape(0x40FDD3B8,12));favorite.setSelected(favorites.contains(p.id));header.addView(favorite,new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));
            header.addView(a.iconButton(R.drawable.ic_map,p.name+" 지도에서 보기",UiActivity.TEAL,()->{a.showTab("home");a.home.showFood(p);}),new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));c.addView(header);a.gap(c,12);
            TextView hours=a.text(a.dining.hours(p,date,null,null).replace('-', '–'),12,UiActivity.SUB,false);a.leadingIcon(hours,R.drawable.ic_clock,13,UiActivity.SUB);c.addView(hours);a.gap(c,12);a.divider(c,0xB3F26B1D);a.gap(c,12);
            List<JSONObject> dishes=menus(p);String unit=null;for(JSONObject m:dishes){String current=m.optString("unit");if(!current.equals(unit)){if(unit!=null)a.gap(c,20);c.addView(a.text(AppData.stall(current)+(AppData.isFoodCourt(current)?" · 상시 메뉴":""),12,UiActivity.SUB,true));a.gap(c,12);unit=current;}else a.gap(c,12);menu(c,m);}if(dishes.isEmpty()){a.gap(c,12);c.addView(a.text("이 날짜에 등록된 "+new String[]{"아침","점심","저녁"}[meal]+" 메뉴가 없어요",15,UiActivity.SUB,false));a.gap(c,12);}
            c.setOnClickListener(v->detail(p));
        }if(rows.isEmpty())a.note(list,"조건에 맞는 식당이 없어요. 검색어나 필터를 바꿔보세요.");
    }
    void toggle(AppData.Place p){if(!favorites.add(p.id))favorites.remove(p.id);a.getPreferences(0).edit().putString(favoriteKey,String.join("|",favorites)).apply();renderList();}
    void importFavorites(){favorites.addAll(Arrays.asList(a.getPreferences(0).getString("cj_favorite_restaurants","").split("\\|")));favorites.remove("");a.getPreferences(0).edit().putString(favoriteKey,String.join("|",favorites)).remove("cj_favorite_restaurants").apply();renderList();}
    void menu(LinearLayout c,JSONObject m){LinearLayout row=a.row();row.setGravity(Gravity.TOP);row.setPadding(0,a.dp(3),0,a.dp(3));TextView name=a.text(m.optString("name"),15,UiActivity.INK,false);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1);np.rightMargin=a.dp(12);row.addView(name,np);TextView price=a.text(m.isNull("priceWon")?"가격 미공개":String.format(Locale.KOREA,"%,d원",m.optInt("priceWon")),15,UiActivity.SUB,false);price.setSingleLine(true);price.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));price.setFontFeatureSettings("tnum");row.addView(price,new LinearLayout.LayoutParams(-2,-2));c.addView(row);}
    void detail(AppData.Place p){
        LinearLayout c=a.page();a.note(c,date.toString()+" · "+p.building);for(String[] meal:new String[][]{{"BREAKFAST","아침"},{"LUNCH","점심"},{"DINNER","저녁"}}){
            a.section(c,meal[1]+" · "+a.dining.hours(p,date,meal[0],false));List<JSONObject> rows=a.dining.menus(p,date,meal[0],false);for(JSONObject m:rows)menu(c,m);if(rows.isEmpty())a.note(c,"등록된 메뉴가 없어요");
        }
        List<JSONObject> court=a.dining.menus(p,date,"",true);if(a.dining.hasFoodCourt(p)){a.section(c,"푸드코트 · "+a.dining.hours(p,date,null,true));for(JSONObject m:court)menu(c,m);}
        a.note(c,"운영시간 기준 · 공휴일과 임시 휴무는 매장 안내를 확인하세요.\n식단 갱신: "+a.dining.dining.optString("generatedAt","오프라인 저장본"));
        AlertDialog d=a.dialog(p.name,c);a.action(c,"지도에서 보기",()->{d.dismiss();a.showTab("home");a.home.focus(p.lat,p.lng);});a.action(c,"길찾기",()->a.home.directions(p.name,p.lat,p.lng));d.show();
    }
}

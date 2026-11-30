package org.chargajoe.chajajwo;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Compact menu comparison, with tab-scoped menu visibility. */
final class DiningScreen {
    static final int ACCENT=0xFFC4500F, SELECTED=ACCENT, FIELD=0xFFF6F6F4, INK=0xFF191919;
    static final String[] MEALS={"BREAKFAST","LUNCH","DINNER"}, LABELS={"아침","점심","저녁"};
    final MainActivity a;
    final LinearLayout view,controls,list;
    final ScrollView scroll;
    LocalDate date=LocalDate.now(AppData.SEOUL);
    int meal=1,price;
    boolean onlyOpen,onlyFavorites;
    String query="";
    final String favoriteKey;
    final Set<String> favorites;
    final EditText search;
    final android.icu.text.RuleBasedCollator names=(android.icu.text.RuleBasedCollator)android.icu.text.Collator.getInstance(Locale.KOREAN);

    DiningScreen(MainActivity a){
        this.a=a;names.setNumericCollation(true);
        favoriteKey="cj_favorite_restaurants_"+a.service.userId();
        favorites=new HashSet<>(Arrays.asList(a.getPreferences(0).getString(favoriteKey,"").split("\\|")));
        view=a.column();view.setBackgroundColor(UiActivity.WHITE);
        LinearLayout header=a.row();header.setPadding(a.dp(16),a.dp(16),a.dp(10),a.dp(12));
        LinearLayout title=a.column();title.addView(a.text("식당",30,INK,true));a.gap(title,6);
        title.addView(a.text("서울대 관악캠퍼스",13,UiActivity.SUB,false));
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        header.addView(a.iconButton(R.drawable.ic_circle_user_round,"찾아줘 설정",UiActivity.SUB,()->AnalyticsSettingsActivity.open(a)),new LinearLayout.LayoutParams(a.dp(48),a.dp(48)));
        header.addView(a.iconButton(R.drawable.ic_search,"식당 검색",UiActivity.SUB,this::focusSearch),new LinearLayout.LayoutParams(a.dp(48),a.dp(48)));
        Button cafes=a.button("카페",0,UiActivity.TEAL,()->BuildingActivity.cafes(a));
        cafes.setTextSize(11);cafes.setPadding(a.dp(8),0,a.dp(8),0);
        cafes.setCompoundDrawables(null,a.icon(R.drawable.ic_cafe,24,UiActivity.TEAL),null,null);cafes.setCompoundDrawablePadding(a.dp(3));
        header.addView(cafes,new LinearLayout.LayoutParams(a.dp(48),a.dp(52)));view.addView(header);
        LinearLayout body=a.column();body.setBackgroundColor(UiActivity.WHITE);
        controls=a.column();controls.setPadding(a.dp(16),a.dp(8),a.dp(16),a.dp(8));body.addView(controls);
        LinearLayout holder=a.column();search=a.searchField(holder,"식당이나 메뉴 검색",FIELD);holder.removeView(search);
        search.setTextSize(15);search.setHintTextColor(0xFF626A70);search.setPadding(a.dp(14),0,a.dp(12),0);
        search.addTextChangedListener(QuestScreen.watch(()->{query=search.getText().toString();if(a.tab.equals("dining"))a.trackScreen(query.isEmpty()?"dining":"search");renderList();}));
        list=a.column();list.setPadding(a.dp(16),0,a.dp(16),a.dp(24));body.addView(list);
        scroll=a.scroll(body);view.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));render();
    }
    void focusSearch(){
        scroll.smoothScrollTo(0,0);search.requestFocus();
        search.post(()->((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT));
    }
    boolean compact(){return a.getResources().getConfiguration().screenWidthDp<360||a.getResources().getConfiguration().fontScale>1.15f;}
    void render(){
        controls.removeAllViews();
        LinearLayout dateMeals=compact()?a.column():a.row();dateMeals.setBackground(a.shape(FIELD,12));
        Button day=a.button(date.format(DateTimeFormatter.ofPattern("MM.dd (E)",Locale.KOREAN)),0,INK,this::pickDate);
        day.setTextSize(15);day.setTypeface(Typeface.DEFAULT,Typeface.BOLD);day.setPadding(a.dp(12),0,a.dp(8),0);
        day.setCompoundDrawables(null,null,a.icon(R.drawable.ic_chevron_down,16,UiActivity.SUB),null);day.setCompoundDrawablePadding(a.dp(8));
        day.setContentDescription(date.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 E요일",Locale.KOREAN))+" 날짜 선택");
        dateMeals.addView(day,compact()?new LinearLayout.LayoutParams(-1,a.dp(48)):new LinearLayout.LayoutParams(0,a.dp(48),1.05f));
        LinearLayout meals=a.row();meals.setPadding(a.dp(4),a.dp(4),a.dp(4),a.dp(4));
        for(int i=0;i<LABELS.length;i++){
            final int index=i;boolean selected=meal==i;
            Button b=a.button(LABELS[i],selected?SELECTED:0,selected?UiActivity.WHITE:UiActivity.SUB,()->{meal=index;render();});
            b.setTextSize(14);b.setPadding(0,0,0,0);b.setSelected(selected);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            meals.addView(b,new LinearLayout.LayoutParams(0,a.dp(48),1));
        }
        dateMeals.addView(meals,compact()?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));
        controls.addView(dateMeals);a.gap(controls,12);
        controls.addView(search,new LinearLayout.LayoutParams(-1,a.dp(48)));a.gap(controls,8);
        HorizontalScrollView chips=new HorizontalScrollView(a);chips.setHorizontalScrollBarEnabled(false);
        LinearLayout filters=a.row();chips.addView(filters);
        addFilter(filters,filterButton("전체",0,!onlyOpen&&!onlyFavorites&&price==0,()->{onlyOpen=false;onlyFavorites=false;price=0;render();}));
        addFilter(filters,filterButton("즐겨찾기",R.drawable.ic_star,onlyFavorites,()->{onlyFavorites=!onlyFavorites;render();}));
        addFilter(filters,filterButton(price==0?"가격":price==1?"6,000원 이하":"8,000원 이하",R.drawable.ic_chevron_down,price!=0,this::pickPrice));
        Button open=filterButton("지금 운영 중",R.drawable.ic_clock,onlyOpen,()->{onlyOpen=!onlyOpen;render();});
        open.setEnabled(date.equals(LocalDate.now(AppData.SEOUL)));open.setAlpha(open.isEnabled()?1f:.45f);addFilter(filters,open);
        controls.addView(chips);renderList();
    }
    void addFilter(LinearLayout row,Button button){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(48));lp.rightMargin=a.dp(8);row.addView(button,lp);}
    Button filterButton(String title,int icon,boolean selected,Runnable action){
        Button b=a.button(title,selected?SELECTED:FIELD,selected?UiActivity.WHITE:INK,action);
        b.setTextSize(14);b.setPadding(a.dp(14),0,a.dp(14),0);b.setSelected(selected);
        if(icon!=0)a.leadingIcon(b,icon,17,selected?UiActivity.WHITE:UiActivity.SUB);return b;
    }
    void pickPrice(){
        new AlertDialog.Builder(a).setTitle("메뉴 가격").setSingleChoiceItems(new String[]{"모든 가격","6,000원 이하","8,000원 이하"},price,(d,which)->{price=which;d.dismiss();render();}).setNegativeButton("닫기",null).show();
    }
    void pickDate(){
        DatePickerDialog picker=new DatePickerDialog(a,(v,y,m,d)->setDate(LocalDate.of(y,m+1,d)),date.getYear(),date.getMonthValue()-1,date.getDayOfMonth());
        LocalDate today=LocalDate.now(AppData.SEOUL);
        picker.getDatePicker().setMinDate(today.minusDays(30).atStartOfDay(AppData.SEOUL).toInstant().toEpochMilli());
        picker.getDatePicker().setMaxDate(today.plusDays(14).atStartOfDay(AppData.SEOUL).toInstant().toEpochMilli());
        picker.setButton(android.content.DialogInterface.BUTTON_NEUTRAL,"오늘",(d,w)->setDate(today));picker.show();
    }
    void setDate(LocalDate next){
        LocalDate today=LocalDate.now(AppData.SEOUL);if(next.isBefore(today.minusDays(30))||next.isAfter(today.plusDays(14)))return;
        date=next;if(!date.equals(today))onlyOpen=false;render();
    }
    void changeDate(int delta){setDate(date.plusDays(delta));}
    List<JSONObject> menus(AppData.Place p){
        List<JSONObject> rows=visibleMenus(p,MEALS[meal],false);rows.addAll(visibleMenus(p,"",true));
        int limit=new int[]{0,6000,8000}[price];if(limit>0)rows.removeIf(m->m.isNull("priceWon")||m.optInt("priceWon")>limit);return rows;
    }
    List<JSONObject> visibleMenus(AppData.Place p,String selectedMeal,boolean court){
        return DiningMenuPolicy.visible(p.building,a.dining.menus(p,date,selectedMeal,court));
    }
    boolean isOpen(AppData.Place p){
        String hours=a.dining.hours(p,LocalDate.now(AppData.SEOUL),null,null);
        Matcher m=Pattern.compile("(\\d{2}):(\\d{2})[–-](\\d{2}):(\\d{2})").matcher(hours);
        LocalTime time=LocalTime.now(AppData.SEOUL);int now=time.getHour()*60+time.getMinute();
        while(m.find()){int start=Integer.parseInt(m.group(1))*60+Integer.parseInt(m.group(2)),end=Integer.parseInt(m.group(3))*60+Integer.parseInt(m.group(4));if(now>=start&&now<end)return true;}return false;
    }
    void renderList(){
        list.removeAllViews();if(a.dining==null)return;
        List<AppData.Place> rows=new ArrayList<>();Map<String,List<JSONObject>> dishesById=new HashMap<>();
        String needle=query.trim().toLowerCase(Locale.ROOT);
        for(AppData.Place p:a.dining.places){
            List<JSONObject> dishes=menus(p);
            if(onlyFavorites&&!favorites.contains(p.id)||onlyOpen&&!isOpen(p)||price>0&&dishes.isEmpty())continue;
            StringBuilder text=new StringBuilder(p.name).append(p.building);
            for(JSONObject m:dishes)text.append(m.optString("name")).append(m.optString("unit"));
            if(!text.toString().toLowerCase(Locale.ROOT).contains(needle))continue;
            rows.add(p);dishesById.put(p.id,dishes);
        }
        rows.sort((x,y)->{boolean xe=dishesById.get(x.id).isEmpty(),ye=dishesById.get(y.id).isEmpty();return xe==ye?names.compare(x.name,y.name):xe?1:-1;});
        LinearLayout heading=a.row();heading.setPadding(0,a.dp(14),0,a.dp(8));
        heading.addView(a.text(LABELS[meal]+" 메뉴",21,INK,true),new LinearLayout.LayoutParams(0,-2,1));
        heading.addView(a.text("식당 "+rows.size()+"곳",12,UiActivity.SUB,false));list.addView(heading);
        for(AppData.Place p:rows){
            List<JSONObject> dishes=dishesById.get(p.id);
            LinearLayout section=a.column();section.setPadding(0,a.dp(12),0,a.dp(14));
            section.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x14C4500F),a.shape(UiActivity.WHITE,0),null));
            LinearLayout header=a.row();LinearLayout name=a.column();name.addView(a.text(p.name,18,INK,true));a.gap(name,6);
            name.addView(a.text(p.building+" · "+a.dining.hours(p,date,MEALS[meal],null),12,UiActivity.SUB,false));
            header.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            Button favorite=a.iconButton(favorites.contains(p.id)?R.drawable.ic_star_filled:R.drawable.ic_star,p.name+(favorites.contains(p.id)?" 즐겨찾기 해제":" 즐겨찾기 추가"),favorites.contains(p.id)?ACCENT:UiActivity.SUB,()->toggle(p));
            favorite.setSelected(favorites.contains(p.id));header.addView(favorite,new LinearLayout.LayoutParams(a.dp(48),a.dp(48)));
            header.addView(a.image(R.drawable.ic_chevron_right,16,UiActivity.SUB),new LinearLayout.LayoutParams(a.dp(20),a.dp(24)));section.addView(header);a.gap(section,6);
            if(DiningMenuPolicy.hidesMenus(p.building))a.note(section,"위치와 운영시간만 안내해요");
            else if(dishes.isEmpty())a.note(section,"등록된 "+LABELS[meal]+" 메뉴가 없어요");
            else{
                List<JSONObject> preview=new ArrayList<>(dishes);
                if(!needle.isEmpty())preview.sort(Comparator.comparing(m->!(m.optString("name")+m.optString("unit")).toLowerCase(Locale.ROOT).contains(needle)));
                for(int i=0;i<Math.min(2,preview.size());i++)menu(section,preview.get(i));
                if(dishes.size()>2){TextView more=a.text("메뉴 "+(dishes.size()-2)+"개 더보기",12,UiActivity.SUB,false);more.setPadding(0,a.dp(6),0,0);section.addView(more);}
            }
            section.setOnClickListener(v->detail(p));section.setFocusable(true);list.addView(section);a.divider(list,UiActivity.LINE);
        }
        if(rows.isEmpty()){
            a.gap(list,28);a.note(list,"조건에 맞는 식당이 없어요");a.note(list,"검색어나 필터를 바꿔보세요.");
            Button reset=a.button("검색·필터 초기화",FIELD,ACCENT,()->{onlyFavorites=false;onlyOpen=false;price=0;search.setText("");render();});list.addView(reset,new LinearLayout.LayoutParams(-1,a.dp(48)));
        }
    }
    void toggle(AppData.Place p){if(!favorites.add(p.id))favorites.remove(p.id);a.getPreferences(0).edit().putString(favoriteKey,String.join("|",favorites)).apply();renderList();}
    void importFavorites(){favorites.addAll(Arrays.asList(a.getPreferences(0).getString("cj_favorite_restaurants","").split("\\|")));favorites.remove("");a.getPreferences(0).edit().putString(favoriteKey,String.join("|",favorites)).remove("cj_favorite_restaurants").apply();renderList();}
    void menu(LinearLayout parent,JSONObject m){
        LinearLayout row=a.row();row.setGravity(Gravity.TOP);row.setPadding(0,a.dp(5),0,a.dp(5));
        TextView name=a.text(m.optString("name"),15,INK,false);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1);np.rightMargin=a.dp(12);row.addView(name,np);
        TextView cost=a.text(m.isNull("priceWon")?"가격 미공개":String.format(Locale.KOREA,"%,d원",m.optInt("priceWon")),14,m.isNull("priceWon")?UiActivity.SUB:INK,!m.isNull("priceWon"));
        cost.setFontFeatureSettings("tnum");cost.setMaxWidth(a.dp(compact()?92:110));row.addView(cost,new LinearLayout.LayoutParams(-2,-2));parent.addView(row);
    }
    void menuGroup(LinearLayout parent,List<JSONObject> rows){
        String previous=null;for(JSONObject m:rows){String unit=m.optString("unit");if(!unit.equals(previous)){a.gap(parent,10);parent.addView(a.text(AppData.stall(unit),12,UiActivity.SUB,true));previous=unit;}menu(parent,m);}
    }
    void detail(AppData.Place p){
        a.trackScreen("dining_detail");
        LinearLayout c=a.column();c.setPadding(a.dp(20),a.dp(8),a.dp(20),a.dp(20));
        a.note(c,date.format(DateTimeFormatter.ofPattern("M월 d일 (E)",Locale.KOREAN))+" · "+p.building);
        if(DiningMenuPolicy.hidesMenus(p.building)){
            a.section(c,"운영시간");a.note(c,a.dining.hours(p,date,null,null));a.note(c,"위치와 운영시간만 안내해요");
        }else{
            for(int i=0;i<MEALS.length;i++){
                a.section(c,LABELS[i]+" · "+a.dining.hours(p,date,MEALS[i],false));
                List<JSONObject> rows=visibleMenus(p,MEALS[i],false);menuGroup(c,rows);if(rows.isEmpty())a.note(c,"등록된 메뉴가 없어요");
            }
            List<JSONObject> court=visibleMenus(p,"",true);
            if(!court.isEmpty()){a.section(c,"푸드코트 · "+a.dining.hours(p,date,null,true));menuGroup(c,court);}
            a.note(c,"식단 갱신: "+a.dining.dining.optString("generatedAt","오프라인 저장본"));
        }
        a.note(c,"공휴일과 임시 휴무는 매장 안내를 확인하세요.");
        AlertDialog dialog=a.dialog(p.name,c);dialog.setOnDismissListener(d->a.trackScreen(query.isEmpty()?a.analyticsScreen():"search"));
        a.action(c,"지도에서 보기",()->{dialog.dismiss();a.showTab("home");a.home.showFood(p);});
        a.action(c,"길찾기",()->{dialog.dismiss();a.home.directions(p.name,p.lat,p.lng);});dialog.show();
    }
}

package org.chargajoe.chajajwo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import com.kakao.vectormap.KakaoMap;
import com.kakao.vectormap.KakaoMapReadyCallback;
import com.kakao.vectormap.LatLng;
import com.kakao.vectormap.MapLifeCycleCallback;
import com.kakao.vectormap.MapView;
import com.kakao.vectormap.camera.CameraUpdateFactory;
import com.kakao.vectormap.label.Label;
import com.kakao.vectormap.label.LabelOptions;
import com.kakao.vectormap.label.LabelStyle;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MainActivity extends Activity {
    private static final int TEAL=Color.rgb(15,127,116), ORANGE=Color.rgb(242,107,29), BLUE=Color.rgb(30,123,224);
    private static final int INK=Color.rgb(27,35,40), SUB=Color.rgb(107,118,125), BG=Color.rgb(247,249,249), WHITE=Color.WHITE;
    private static final int PICK_PHOTO=41;
    private AppData data;
    private LinearLayout root, home, other, sheet, nav, placeRow, mapFallback, mapFallbackList;
    private FrameLayout body, mapBox;
    private View activePage;
    private TextView mapStatus;
    private MapView mapView;
    private KakaoMap kakaoMap;
    private final Map<String,Label> pins=new HashMap<>();
    private final Map<String,Button> filterButtons=new HashMap<>(), navButtons=new HashMap<>();
    private String tab="home", filter="all", kindFilter="전체", selected, selectedItem, photoBase64="";
    private LocalDate menuDate=LocalDate.now(AppData.SEOUL), lostDate=menuDate;
    private EditText search;
    private Button photoButton;
    private boolean expanded=false;
    private long lastDiningFetch=0;
    private int screenTransition=0;
    private boolean backRegistered=false;
    private final OnBackInvokedCallback modernBack=this::handleBackNavigation;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        data=new AppData(this);
        selected=data.places.isEmpty()?"":data.places.get(0).id;
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(WHITE);
        root=vertical(); root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            int top=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.statusBars()).top:insets.getSystemWindowInsetTop();
            int bottom=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.navigationBars()).bottom:insets.getSystemWindowInsetBottom();
            v.setPadding(0,top,0,bottom); return insets;
        });
        setContentView(root);
        body=new FrameLayout(this);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        home=vertical(); home.setBackgroundColor(BG); body.addView(home,new FrameLayout.LayoutParams(-1,-1));
        activePage=home;
        nav=horizontal(); nav.setBackgroundColor(WHITE); root.addView(nav,new LinearLayout.LayoutParams(-1,dp(64)));
        buildHome(); buildNav(); refreshDining();
    }
    @Override protected void onResume() {super.onResume(); if(mapView!=null && !BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) mapView.resume(); refreshDining();}
    @Override protected void onPause() {if(mapView!=null && !BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) mapView.pause(); super.onPause();}
    @Override protected void onDestroy() {if(mapView!=null && !BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) mapView.finish();super.onDestroy();}
    @Override public void onBackPressed() {handleBackNavigation();}
    private void handleBackNavigation() {
        if(!tab.equals("home")) {showTab("home");return;}
        if(expanded) {expanded=false;selectedItem=null;drawSheetAnimated();updateBackHandler();return;}
        finish();
    }
    private void updateBackHandler() {
        if(Build.VERSION.SDK_INT<33)return;
        boolean needsBack=expanded||!tab.equals("home");
        if(needsBack && !backRegistered) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT,modernBack);
            backRegistered=true;
        } else if(!needsBack && backRegistered) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(modernBack);
            backRegistered=false;
        }
    }

    private void buildHome() {
        home.removeAllViews();
        LinearLayout top=vertical(); top.setPadding(dp(16),dp(8),dp(16),dp(8)); top.setBackgroundColor(BG); home.addView(top);
        LinearLayout row=horizontal(); row.setGravity(Gravity.CENTER_VERTICAL); top.addView(row);
        TextView brand=text("⌕  찾아줘",22,INK,true); row.addView(brand,new LinearLayout.LayoutParams(0,dp(44),1));
        Button campus=button("서울대 관악캠퍼스",WHITE,INK); row.addView(campus); campus.setOnClickListener(v->toast("현재 서울대 관악캠퍼스만 지원해요"));
        Button bell=button("♧",WHITE,INK); row.addView(bell); bell.setOnClickListener(v->{int n=data.matches().size();toast(n==0?"새 알림이 없어요":"비슷한 항목 "+n+"건이 있어요");if(n>0)showTab("report");});
        search=new EditText(this); search.setSingleLine(true); search.setTextSize(15); search.setHint("장소나 분실물을 검색하세요");
        search.setBackground(bg(WHITE,14)); search.setPadding(dp(14),0,dp(14),0); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(48)); sp.topMargin=dp(8); top.addView(search,sp);
        search.setImeOptions(3); search.setOnEditorActionListener((v,action,event)->{search();return true;});
        HorizontalScrollView chips=new HorizontalScrollView(this); chips.setHorizontalScrollBarEnabled(false); LinearLayout cr=horizontal(); chips.addView(cr);
        for(String[] c:new String[][]{{"all","전체"},{"hub","보관 거점"},{"food","식당"},{"stop","셔틀"}}) {
            Button b=button(c[1],filter.equals(c[0])?TEAL:WHITE,filter.equals(c[0])?WHITE:INK);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,dp(38)); cp.rightMargin=dp(8); cr.addView(b,cp);
            filterButtons.put(c[0],b);
            b.setOnClickListener(v->setFilter(c[0]));
        }
        LinearLayout.LayoutParams chp=new LinearLayout.LayoutParams(-1,dp(46)); chp.topMargin=dp(8); top.addView(chips,chp);
        mapBox=new FrameLayout(this); home.addView(mapBox,new LinearLayout.LayoutParams(-1,0,1));
        mapStatus=text(BuildConfig.KAKAO_NATIVE_KEY.isEmpty()
            ?"현재 지도를 표시할 수 없어요.\n아래 장소와 식단은 사용할 수 있어요."
            :"지도를 불러오는 중이에요…",16,SUB,false);
        mapStatus.setGravity(Gravity.CENTER); mapStatus.setBackgroundColor(BG);
        if(BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) {
            showMapFallback("현재 지도를 표시할 수 없어요.\n아래 장소를 선택해 살펴볼 수 있어요.");
        } else {
            if(mapView==null) {
                mapView=new MapView(this);
                mapBox.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
                mapBox.addView(mapStatus,new FrameLayout.LayoutParams(-1,-1));
                mapView.start(new MapLifeCycleCallback() {
                    @Override public void onMapDestroy() {kakaoMap=null; pins.clear();}
                    @Override public void onMapError(Exception error) { Log.e("ChajajwoMap","Kakao map error",error); runOnUiThread(()->{
                        showMapFallback("지도를 불러오지 못했어요.\n아래 장소를 선택해 살펴볼 수 있어요.");
                    }); }
                },new KakaoMapReadyCallback() {
                    @Override public void onMapReady(KakaoMap map) {
                        kakaoMap=map; createPins();
                        map.setOnLabelClickListener((m,layer,label)->{Object id=label.getTag(); if(id instanceof String) select((String)id,null); return true;});
                        runOnUiThread(()->{
                            if(mapFallback!=null)mapFallback.setVisibility(View.GONE);
                            mapStatus.animate().alpha(0).setDuration(180).withEndAction(()->mapStatus.setVisibility(View.GONE)).start();
                        });
                    }
                    @Override public LatLng getPosition() {return LatLng.from(37.4590,126.9520);}
                    @Override public int getZoomLevel() {return 14;}
                });
                mapView.setFinishManually(true);
            } else {
                if(mapView.getParent() instanceof ViewGroup) ((ViewGroup)mapView.getParent()).removeView(mapView);
                mapBox.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
                if(mapFallback!=null)mapBox.addView(mapFallback,new FrameLayout.LayoutParams(-1,-1));
                else mapBox.addView(mapStatus,new FrameLayout.LayoutParams(-1,-1));
                if(kakaoMap!=null)mapStatus.setVisibility(View.GONE);
            }
        }
        // 지도 로고를 가리지 않도록 장소 선택 목록과 카드를 지도 바깥에 둔다.
        HorizontalScrollView placeStrip=new HorizontalScrollView(this); placeStrip.setHorizontalScrollBarEnabled(false); placeRow=horizontal(); placeRow.setPadding(dp(12),dp(4),dp(12),dp(4)); placeStrip.addView(placeRow);
        updatePlaceStrip();
        home.addView(placeStrip,new LinearLayout.LayoutParams(-1,dp(50)));
        sheet=vertical(); sheet.setPadding(dp(16),dp(12),dp(16),dp(12)); sheet.setBackground(bg(WHITE,20)); home.addView(sheet);
        drawSheet(); updatePins();
    }
    private void setFilter(String next) {
        if(filter.equals(next))return;
        filter=next;
        for(Map.Entry<String,Button> entry:filterButtons.entrySet()) {
            boolean active=entry.getKey().equals(next);
            entry.getValue().setBackground(bg(active?TEAL:WHITE,12));
            entry.getValue().setTextColor(active?WHITE:INK);
        }
        updatePins(); updatePlaceStrip(); updateMapFallback();
    }
    private void showMapFallback(String message) {
        if(mapStatus.getParent()!=mapFallback && mapStatus.getParent() instanceof ViewGroup)
            ((ViewGroup)mapStatus.getParent()).removeView(mapStatus);
        if(mapFallback==null) {
            mapFallback=vertical(); mapFallback.setBackgroundColor(BG);
            mapFallback.setPadding(dp(16),dp(12),dp(16),0);
            mapStatus.setGravity(Gravity.CENTER_VERTICAL); mapStatus.setPadding(dp(8),0,dp(8),0);
            mapFallback.addView(mapStatus,new LinearLayout.LayoutParams(-1,dp(76)));
            TextView heading=text("장소 둘러보기",18,INK,true);
            LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(48)); hp.topMargin=dp(8);
            mapFallback.addView(heading,hp);
            ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
            mapFallbackList=vertical(); scroll.addView(mapFallbackList);
            mapFallback.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        }
        if(mapStatus.getParent()==null)mapFallback.addView(mapStatus,0,new LinearLayout.LayoutParams(-1,dp(76)));
        if(mapFallback.getParent()==null)mapBox.addView(mapFallback,new FrameLayout.LayoutParams(-1,-1));
        mapFallback.setVisibility(View.VISIBLE); mapFallback.setAlpha(1);
        mapStatus.setAlpha(1); mapStatus.setVisibility(View.VISIBLE); mapStatus.setText(message);
        updateMapFallback();
    }
    private void updateMapFallback() {
        if(mapFallbackList==null)return;
        mapFallbackList.removeAllViews();
        for(AppData.Place p:data.places) {
            if(!filter.equals("all")&&!filter.equals(p.type))continue;
            Button b=button(symbol(p.type)+"  "+p.name,WHITE,typeColor(p.type));
            b.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT); b.setPadding(dp(16),0,dp(16),0);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(54)); lp.bottomMargin=dp(8);
            mapFallbackList.addView(b,lp); b.setOnClickListener(v->select(p.id,null));
        }
    }
    private void updatePlaceStrip() {
        if(placeRow==null)return;
        placeRow.removeAllViews();
        for(AppData.Place p:data.places) {
            if(!filter.equals("all")&&!filter.equals(p.type))continue;
            Button b=button(p.name,WHITE,typeColor(p.type));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(42)); lp.rightMargin=dp(8);
            placeRow.addView(b,lp); b.setOnClickListener(v->select(p.id,null));
        }
        if(placeRow.getParent() instanceof HorizontalScrollView)
            ((HorizontalScrollView)placeRow.getParent()).smoothScrollTo(0,0);
    }
    private void createPins() {
        if(kakaoMap==null)return; pins.clear();
        for(AppData.Place p:data.places) {
            int icon=p.type.equals("hub")?R.drawable.pin_hub:p.type.equals("stop")?R.drawable.pin_stop:R.drawable.pin_food;
            LabelOptions o=LabelOptions.from(LatLng.from(p.lat,p.lng)).setStyles(LabelStyle.from(icon)).setTag(p.id).setClickable(true);
            Label l=kakaoMap.getLabelManager().getLayer().addLabel(o); if(l!=null)pins.put(p.id,l);
        } updatePins();
    }
    private void updatePins() { for(AppData.Place p:data.places){Label l=pins.get(p.id);if(l!=null){if(filter.equals("all")||filter.equals(p.type))l.show();else l.hide();}} }
    private void select(String id,String itemId) {
        boolean alreadyHome=tab.equals("home");
        selected=id; selectedItem=itemId; expanded=true; menuDate=LocalDate.now(AppData.SEOUL);
        AppData.Place p=data.place(id); if(kakaoMap!=null&&p!=null)kakaoMap.moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(p.lat,p.lng),16));
        showTab("home"); if(alreadyHome)drawSheetAnimated();else drawSheet(); updateBackHandler();
    }
    private void search() {
        String q=search.getText().toString().trim(); if(q.isEmpty())return;
        for(AppData.Place p:data.places) if(p.name.contains(q)){setFilter("all");select(p.id,null);return;}
        for(AppData.Item i:data.visibleItems()) if((i.title+i.kind+i.feat+i.found).contains(q)){setFilter("all");select(i.hub,i.id);return;}
        toast("'"+q+"' 검색 결과가 없어요");
    }
    private void drawSheet() {
        if(sheet==null)return; sheet.removeAllViews(); AppData.Place p=data.place(selected); if(p==null)return;
        if(!expanded) {
            Button peek=button(symbol(p.type)+"  "+p.name+"  ›",WHITE,INK); sheet.addView(peek,new LinearLayout.LayoutParams(-1,dp(56)));peek.setOnClickListener(v->{expanded=true;drawSheetAnimated();updateBackHandler();});return;
        }
        LinearLayout header=horizontal();header.setGravity(Gravity.CENTER_VERTICAL);sheet.addView(header);
        TextView title=text(symbol(p.type)+"  "+(selectedItem==null?p.name:itemTitle(selectedItem)),19,INK,true);header.addView(title,new LinearLayout.LayoutParams(0,dp(42),1));
        Button close=button("✕",WHITE,SUB);header.addView(close);close.setOnClickListener(v->{expanded=false;selectedItem=null;drawSheetAnimated();updateBackHandler();});
        ScrollView scroll=new ScrollView(this); LinearLayout body=vertical();scroll.addView(body);sheet.addView(scroll,new LinearLayout.LayoutParams(-1,dp(p.type.equals("food")?318:270)));
        if(p.type.equals("food")) drawFood(body,p); else if(p.type.equals("stop")) drawStop(body,p); else drawHub(body,p);
    }
    private void drawSheetAnimated() {
        if(home!=null && home.isLaidOut() && ValueAnimator.areAnimatorsEnabled()) {
            AutoTransition transition=new AutoTransition();
            transition.setDuration(200); transition.setInterpolator(new DecelerateInterpolator());
            TransitionManager.beginDelayedTransition(home,transition);
        }
        drawSheet();
    }
    private void drawFood(LinearLayout body,AppData.Place p) {
        note(body,"운영시간 기준 · 공휴일과 임시 휴무는 매장 안내를 확인하세요");
        LinearLayout dates=horizontal();dates.setGravity(Gravity.CENTER_VERTICAL);body.addView(dates);
        Button prev=button("‹",WHITE,INK);dates.addView(prev);prev.setOnClickListener(v->{menuDate=menuDate.minusDays(1);drawSheetAnimated();});
        TextView day=text(menuDate.format(DateTimeFormatter.ofPattern("M월 d일 (E)",Locale.KOREAN)),15,INK,true);day.setGravity(Gravity.CENTER);dates.addView(day,new LinearLayout.LayoutParams(0,dp(42),1));
        Button today=button("오늘",WHITE,ORANGE);dates.addView(today);today.setOnClickListener(v->{menuDate=LocalDate.now(AppData.SEOUL);drawSheetAnimated();});
        Button next=button("›",WHITE,INK);dates.addView(next);next.setOnClickListener(v->{menuDate=menuDate.plusDays(1);drawSheetAnimated();});
        for(String[] meal:new String[][]{{"BREAKFAST","아침"},{"LUNCH","점심"},{"DINNER","저녁"}}) {
            List<JSONObject> menus=data.menus(p,menuDate,meal[0],false);
            if(menus.isEmpty() && data.hasFoodCourt(p))continue;
            section(body,meal[1]+"  "+data.hours(p,menuDate,meal[0],false)); if(menus.isEmpty())note(body,"등록된 메뉴가 없어요"); else for(JSONObject m:menus) menuRow(body,m,false);
        }
        List<JSONObject> court=data.menus(p,menuDate,"",true);if(data.hasFoodCourt(p)) {section(body,"푸드코트  "+data.hours(p,menuDate,null,true));if(court.isEmpty())note(body,"등록된 메뉴가 없어요");else for(JSONObject m:court)menuRow(body,m,true);}
        note(body,"식단은 제공처 사정에 따라 바뀔 수 있어요 · 갱신 "+data.dining.optString("generatedAt","오프라인 저장본"));
        LinearLayout actions=horizontal();body.addView(actions);Button found=button("분실물 보기",ORANGE,WHITE);actions.addView(found,new LinearLayout.LayoutParams(0,dp(48),1));found.setOnClickListener(v->showTab("found"));
        Button route=button("길찾기",WHITE,ORANGE);actions.addView(route,new LinearLayout.LayoutParams(0,dp(48),1));route.setOnClickListener(v->directions(p));
    }
    private void menuRow(LinearLayout body,JSONObject m,boolean court) {
        String price=m.isNull("priceWon")?"":String.format(Locale.KOREA," · %,d원",m.optInt("priceWon"));
        String unit=court?AppData.stall(m.optString("unit")):m.optString("unit");
        note(body,unit+"  "+m.optString("name")+price);
    }
    private void drawStop(LinearLayout body,AppData.Place p) {
        note(body,"운행 시간은 예시입니다. 실시간 도착 정보가 아닙니다.");
        for(int i=0;i<p.next.length;i++) note(body,(i==0?"다음 셔틀":(i+1)+"번째 셔틀")+" · 예시 "+p.next[i]+"분");
        Button route=button("길찾기",WHITE,TEAL);body.addView(route,new LinearLayout.LayoutParams(-1,dp(48)));route.setOnClickListener(v->directions(p));
    }
    private void drawHub(LinearLayout body,AppData.Place p) {
        if(selectedItem!=null) {AppData.Item item=findItem(selectedItem);if(item!=null){drawItem(body,p,item);return;}}
        note(body,"위치 참고: "+p.storage+" · 실제 보관 여부는 현장에서 확인하세요.");
        List<AppData.Item> list=data.hubItems(p.id); if(list.isEmpty())note(body,"이 기기에 저장된 습득물이 없어요");
        for(AppData.Item i:list)itemRow(body,i,()->select(i.hub,i.id));
    }
    private void drawItem(LinearLayout body,AppData.Place p,AppData.Item i) {
        photo(body,i.photo,160);note(body,"습득 장소: "+i.found);note(body,"습득 시각: "+time(i.at));note(body,"보관 위치 참고: "+p.storage);note(body,"특징: "+i.feat);
        boolean requested=false;for(AppData.Claim c:data.claims)if(c.itemId.equals(i.id))requested=true;
        if(requested)note(body,"이 기기에 확인 요청 초안이 저장되어 있어요. 운영팀에 자동 전달되지는 않습니다.");
        else {Button claim=button("내 물건이에요",TEAL,WHITE);body.addView(claim,new LinearLayout.LayoutParams(-1,dp(50)));claim.setOnClickListener(v->claimDialog(i));}
    }
    private void claimDialog(AppData.Item i) {
        LinearLayout form=form(); note(form,"사진에 없는 특징과 연락처를 입력하세요. 현재 요청은 이 기기에만 저장됩니다.");
        EditText secret=input(form,"사진에 없는 특징",false), email=input(form,"연락처 (학교 메일)",false);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("수령 확인 요청").setView(form).setNegativeButton("취소",null).setPositiveButton("저장",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String s=secret.getText().toString().trim(),e=email.getText().toString().trim();
            if(s.isEmpty()||!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()){toast("특징과 올바른 메일 주소를 입력해 주세요");return;}
            JSONObject j=new JSONObject();try{j.put("id",java.util.UUID.randomUUID().toString());j.put("itemId",i.id);j.put("title",i.title);j.put("hub",i.hub);j.put("secret",s);j.put("contact",e);j.put("at",System.currentTimeMillis());j.put("done",false);}catch(Exception jsonError){}
            data.claims.add(0,new AppData.Claim(j));data.save();dialog.dismiss();drawSheet();toast("이 기기에 요청을 저장했어요");
        })); dialog.show();
    }
    private void directions(AppData.Place p) {String url="https://map.kakao.com/link/to/"+Uri.encode(p.name)+","+p.lat+","+p.lng;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("길찾기 앱을 열 수 없어요");}}

    private void showTab(String next) {
        if(next.equals(tab))return;
        View outgoing=activePage;
        LinearLayout incoming;
        if(next.equals("home")) incoming=home;
        else {
            incoming=vertical(); incoming.setBackgroundColor(BG);
            body.addView(incoming,new FrameLayout.LayoutParams(-1,-1));
            other=incoming;
        }
        tab=next;
        if(!next.equals("home"))drawOther();
        activePage=incoming;
        updateNav();
        updateBackHandler();
        int transitionId=++screenTransition;
        for(int i=body.getChildCount()-1;i>=0;i--) {
            View child=body.getChildAt(i);
            child.animate().cancel();
            if(child!=home && child!=outgoing && child!=incoming)body.removeView(child);
        }
        outgoing.setAlpha(1); outgoing.setTranslationX(0);
        incoming.setVisibility(View.VISIBLE);
        if(!ValueAnimator.areAnimatorsEnabled() || !body.isLaidOut()) {
            incoming.setAlpha(1); incoming.setTranslationX(0);
            if(outgoing==home)home.setVisibility(View.GONE);else body.removeView(outgoing);
            return;
        }
        incoming.setAlpha(0); incoming.setTranslationX(dp(18)); incoming.bringToFront();
        incoming.animate().alpha(1).translationX(0).setDuration(220)
            .setInterpolator(new DecelerateInterpolator()).start();
        outgoing.animate().alpha(0).translationX(-dp(10)).setDuration(180)
            .setInterpolator(new DecelerateInterpolator()).withEndAction(()->{
                if(transitionId!=screenTransition)return;
                if(outgoing==home)home.setVisibility(View.GONE);else body.removeView(outgoing);
                outgoing.setAlpha(1); outgoing.setTranslationX(0);
            }).start();
    }
    private void buildNav() {
        nav.removeAllViews(); navButtons.clear();
        for(String[] t:new String[][]{{"home","⌂\n홈"},{"found","▣\n분실물 발견"},{"report","▤\n내 분실 신고"},{"me","◉\n내 정보"}}) {
            Button b=button(t[1],WHITE,tab.equals(t[0])?TEAL:SUB);
            b.setTextSize(12); nav.addView(b,new LinearLayout.LayoutParams(0,-1,1));
            navButtons.put(t[0],b); b.setOnClickListener(v->showTab(t[0]));
        }
    }
    private void updateNav() {
        for(Map.Entry<String,Button> entry:navButtons.entrySet()) {
            Button b=entry.getValue(); boolean selected=entry.getKey().equals(tab);
            b.setTextColor(selected?TEAL:SUB);
            b.animate().scaleX(selected?1.04f:1).scaleY(selected?1.04f:1).setDuration(160).start();
        }
    }
    private void drawOther() {
        other.removeAllViews();ScrollView sc=new ScrollView(this);other.addView(sc,new LinearLayout.LayoutParams(-1,-1));LinearLayout content=vertical();content.setPadding(dp(16),dp(14),dp(16),dp(24));sc.addView(content);
        if(tab.equals("found"))drawFound(content);else if(tab.equals("report"))drawReport(content);else drawMe(content);
    }
    private void drawFound(LinearLayout c) {
        title(c,"분실물 발견");note(c,"이 기기에 등록된 습득물만 보여요. 다른 사용자와 공유되지 않습니다.");
        HorizontalScrollView hv=new HorizontalScrollView(this);LinearLayout kinds=horizontal();hv.addView(kinds);c.addView(hv);
        for(String k:concat("전체",AppData.KINDS)){Button b=button(k,kindFilter.equals(k)?TEAL:WHITE,kindFilter.equals(k)?WHITE:INK);kinds.addView(b);b.setOnClickListener(v->{kindFilter=k;drawOther();});}
        List<AppData.Item> list=data.visibleItems();int count=0;for(AppData.Item i:list)if(kindFilter.equals("전체")||kindFilter.equals(i.kind)){itemRow(c,i,()->select(i.hub,i.id));count++;}
        if(count==0)note(c,"등록된 분실물이 없어요");
    }
    private void drawReport(LinearLayout c) {
        title(c,"내 분실 신고"); note(c,"신고와 매칭 결과는 이 기기에만 저장됩니다. 운영팀이나 다른 사용자에게 전송되지 않습니다.");
        section(c,"분실 신고 등록");Spinner kind=spinner(c,AppData.KINDS);EditText place=input(c,"잃어버린 곳",false);EditText feat=input(c,"특징 (색상, 브랜드 등)",false);
        Button date=button("분실일: "+lostDate,WHITE,INK);c.addView(date);date.setOnClickListener(v->datePicker(date));
        Button submit=button("신고 저장",TEAL,WHITE);c.addView(submit,new LinearLayout.LayoutParams(-1,dp(50)));submit.setOnClickListener(v->{String p=place.getText().toString().trim();if(p.isEmpty()){toast("잃어버린 곳을 입력해 주세요");return;}
            JSONObject j=new JSONObject();try{j.put("id",java.util.UUID.randomUUID().toString());j.put("kind",kind.getSelectedItem().toString());j.put("place",p);j.put("date",lostDate.toString());j.put("feat",feat.getText().toString().trim());}catch(Exception ignored){}
            data.lost.add(0,new AppData.Lost(j));data.save();drawOther();toast("이 기기에 신고를 저장했어요");});
        section(c,"찾은 후보 "+data.matches().size()+"건");if(data.matches().isEmpty())note(c,"아직 같은 종류의 습득물이 없어요");for(AppData.Item i:data.matches())itemRow(c,i,()->select(i.hub,i.id));
        section(c,"내 신고 "+data.lost.size()+"건");if(data.lost.isEmpty())note(c,"등록한 신고가 없어요");
        for(AppData.Lost l:data.lost){LinearLayout r=horizontal();c.addView(r);TextView t=text(l.kind+" · "+l.place+" · "+l.date,15,INK,true);r.addView(t,new LinearLayout.LayoutParams(0,dp(50),1));Button del=button("삭제",WHITE,SUB);r.addView(del);del.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("이 신고를 삭제할까요?").setNegativeButton("취소",null).setPositiveButton("삭제",(d,w)->{data.lost.remove(l);data.save();drawOther();}).show());}
        section(c,"수령 확인 요청 "+data.claims.size()+"건");if(data.claims.isEmpty())note(c,"저장된 요청이 없어요");
        for(AppData.Claim claim:data.claims){note(c,claim.title+" · "+time(claim.at)+(claim.done?" · 수령 완료":" · 이 기기에만 저장됨"));if(!claim.done){Button done=button("수령 완료 체크",WHITE,TEAL);c.addView(done);done.setOnClickListener(v->{claim.done=true;data.claimed.add(claim.itemId);data.save();drawOther();});}}
    }
    private void datePicker(Button target) {LocalDate d=lostDate;new DatePickerDialog(this,(view,y,m,day)->{LocalDate chosen=LocalDate.of(y,m+1,day);if(chosen.isAfter(LocalDate.now(AppData.SEOUL))){toast("미래 날짜는 선택할 수 없어요");return;}lostDate=chosen;target.setText("분실일: "+chosen);},d.getYear(),d.getMonthValue()-1,d.getDayOfMonth()).show();}
    private void drawMe(LinearLayout c) {
        title(c,"내 정보");note(c,"가입 계정이 없는 로컬 버전입니다. 사진·신고·연락처는 이 기기에만 저장됩니다.");
        section(c,"습득물 등록");note(c,"공개 등록이 아닙니다. 신분증과 카드 번호가 보이는 사진은 선택하지 마세요.");
        photoButton=button(photoBase64.isEmpty()?"사진 선택":"사진 선택됨",WHITE,TEAL);c.addView(photoButton);photoButton.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(Intent.createChooser(i,"사진 선택"),PICK_PHOTO);});
        EditText name=input(c,"물건 이름",false);Spinner kind=spinner(c,AppData.KINDS);EditText feat=input(c,"사진에 보이는 특징",false);EditText found=input(c,"습득 장소",false);
        List<AppData.Place> hubs=data.hubs();String[] names=new String[hubs.size()];for(int i=0;i<hubs.size();i++)names[i]=hubs.get(i).name;Spinner hub=spinner(c,names);
        Button add=button("이 기기에 등록",TEAL,WHITE);c.addView(add,new LinearLayout.LayoutParams(-1,dp(52)));add.setOnClickListener(v->{String n=name.getText().toString().trim(),f=found.getText().toString().trim();if(n.isEmpty()||f.isEmpty()||hubs.isEmpty()){toast("이름과 습득 장소를 입력해 주세요");return;}
            JSONObject j=new JSONObject();try{j.put("id",java.util.UUID.randomUUID().toString());j.put("hub",hubs.get(hub.getSelectedItemPosition()).id);j.put("kind",kind.getSelectedItem().toString());j.put("title",n);j.put("feat",feat.getText().toString().trim());j.put("found",f);j.put("photo",photoBase64);j.put("at",System.currentTimeMillis());}catch(Exception ignored){}
            data.items.add(0,new AppData.Item(j));data.save();photoBase64="";drawOther();toast("이 기기에 등록했어요");});
        section(c,"내가 등록한 습득물 "+data.items.size()+"건");if(data.items.isEmpty())note(c,"아직 등록한 항목이 없어요");for(AppData.Item i:data.items)itemRow(c,i,()->select(i.hub,i.id));
        section(c,"데이터 관리");Button erase=button("이 기기의 모든 데이터 삭제",WHITE,ORANGE);c.addView(erase);erase.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("모든 데이터 삭제").setMessage("등록한 습득물, 신고, 요청 및 사진을 이 기기에서 삭제합니다.").setNegativeButton("취소",null).setPositiveButton("삭제",(d,w)->{data.eraseAll();photoBase64="";drawOther();}).show());
        Button privacy=button("개인정보 처리 안내",WHITE,TEAL);c.addView(privacy);privacy.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("개인정보 처리 안내")
            .setMessage("찾아줘 Android는 계정 없이 동작합니다. 사용자가 입력한 사진, 습득물, 분실 신고, 수령 요청 및 연락처는 이 기기의 앱 전용 저장소에 저장됩니다. 사진은 축소·재인코딩해 메타데이터를 제거합니다. 이 데이터는 자동으로 운영팀이나 다른 사용자에게 전송되지 않으며, 위의 '모든 데이터 삭제'에서 지울 수 있습니다. 식단은 찾아줘 웹 API에서 받아 캐시하고, 지도 표시에는 카카오 지도 서비스와 통신합니다.")
            .setPositiveButton("확인",null).show());
    }
    @Override protected void onActivityResult(int req,int result,Intent intent) {super.onActivityResult(req,result,intent);if(req!=PICK_PHOTO||result!=RESULT_OK||intent==null||intent.getData()==null)return;
        try {photoBase64=readPhoto(intent.getData());toast("사진을 선택했어요. 메타데이터는 저장하지 않아요");if(photoButton!=null)photoButton.setText("사진 선택됨");}
        catch(Exception e){toast("사진을 읽을 수 없어요");}}
    private String readPhoto(Uri uri) throws Exception {
        BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,options);}
        options.inJustDecodeBounds=false;options.inSampleSize=1;
        while(Math.max(options.outWidth/options.inSampleSize,options.outHeight/options.inSampleSize)>960) options.inSampleSize*=2;
        Bitmap raw;try(InputStream in=getContentResolver().openInputStream(uri)){raw=BitmapFactory.decodeStream(in,null,options);}if(raw==null)throw new IllegalArgumentException();
        int orientation;try(InputStream in=getContentResolver().openInputStream(uri)){orientation=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);}catch(Exception e){orientation=ExifInterface.ORIENTATION_NORMAL;}
        Matrix matrix=new Matrix();switch(orientation){case ExifInterface.ORIENTATION_ROTATE_90:matrix.postRotate(90);break;case ExifInterface.ORIENTATION_ROTATE_180:matrix.postRotate(180);break;case ExifInterface.ORIENTATION_ROTATE_270:matrix.postRotate(270);break;default:break;}
        Bitmap rotated=orientation==ExifInterface.ORIENTATION_NORMAL?raw:Bitmap.createBitmap(raw,0,0,raw.getWidth(),raw.getHeight(),matrix,true);
        if(rotated!=raw)raw.recycle();double scale=Math.min(1.0,480.0/Math.max(rotated.getWidth(),rotated.getHeight()));
        Bitmap small=Bitmap.createScaledBitmap(rotated,Math.max(1,(int)(rotated.getWidth()*scale)),Math.max(1,(int)(rotated.getHeight()*scale)),true);
        ByteArrayOutputStream out=new ByteArrayOutputStream();small.compress(Bitmap.CompressFormat.JPEG,75,out);
        if(small!=rotated)small.recycle();rotated.recycle();return Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
    }
    private void refreshDining() {long now=System.currentTimeMillis();if(now-lastDiningFetch<600_000)return;lastDiningFetch=now;
        new Thread(()->{HttpURLConnection conn=null;try{conn=(HttpURLConnection)new URL(AppData.ENDPOINT).openConnection();conn.setConnectTimeout(10000);conn.setReadTimeout(20000);if(conn.getResponseCode()!=200)return;
            JSONObject fresh=new JSONObject(AppData.read(conn.getInputStream()));runOnUiThread(()->{data.updateDining(fresh);if(tab.equals("home"))drawSheet();});
        }catch(Exception e){Log.d("ChajajwoDining","Offline snapshot retained");}finally{if(conn!=null)conn.disconnect();}}).start();}

    private AppData.Item findItem(String id){for(AppData.Item i:data.visibleItems())if(i.id.equals(id))return i;return null;}
    private String itemTitle(String id){AppData.Item i=findItem(id);return i==null?"습득물":i.title;}
    private void itemRow(LinearLayout parent,AppData.Item i,Runnable action){LinearLayout row=horizontal();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(6),dp(8),dp(6));row.setBackground(bg(WHITE,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(72));lp.bottomMargin=dp(8);parent.addView(row,lp);
        if(i.photo!=null&&!i.photo.isEmpty()){ImageView image=new ImageView(this);try{byte[] bytes=Base64.decode(i.photo,Base64.DEFAULT);image.setImageBitmap(BitmapFactory.decodeByteArray(bytes,0,bytes.length));}catch(Exception ignored){}image.setScaleType(ImageView.ScaleType.CENTER_CROP);row.addView(image,new LinearLayout.LayoutParams(dp(52),dp(52)));}
        TextView label=text(i.title+"\n"+(data.place(i.hub)==null?"":data.place(i.hub).name)+" · "+time(i.at),15,INK,true);LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(0,-2,1);tlp.leftMargin=dp(12);row.addView(label,tlp);TextView arrow=text("›",22,SUB,false);row.addView(arrow);row.setOnClickListener(v->action.run());}
    private void photo(LinearLayout parent,String encoded,int height){if(encoded==null||encoded.isEmpty())return;try{byte[] b=Base64.decode(encoded,Base64.DEFAULT);ImageView im=new ImageView(this);im.setImageBitmap(BitmapFactory.decodeByteArray(b,0,b.length));im.setScaleType(ImageView.ScaleType.CENTER_CROP);parent.addView(im,new LinearLayout.LayoutParams(-1,dp(height)));}catch(Exception ignored){}}
    private static String[] concat(String first,String[] rest){String[] a=new String[rest.length+1];a[0]=first;System.arraycopy(rest,0,a,1,rest.length);return a;}
    private static String time(long ms){return DateTimeFormatter.ofPattern("M월 d일 HH:mm",Locale.KOREAN).withZone(AppData.SEOUL).format(Instant.ofEpochMilli(ms));}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);return l;}
    private LinearLayout form(){LinearLayout f=vertical();f.setPadding(dp(20),dp(8),dp(20),dp(8));return f;}
    private GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button button(String s,int background,int foreground){Button b=new Button(this);b.setText(s);b.setTextSize(14);b.setAllCaps(false);b.setTextColor(foreground);b.setBackground(bg(background,12));b.setMinimumHeight(0);b.setMinHeight(0);return b;}
    private void title(LinearLayout p,String s){TextView t=text(s,26,INK,true);p.addView(t,new LinearLayout.LayoutParams(-1,dp(52)));}
    private void section(LinearLayout p,String s){TextView t=text(s,17,INK,true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(44));lp.topMargin=dp(14);p.addView(t,lp);}
    private void note(LinearLayout p,String s){TextView t=text(s,14,SUB,false);t.setPadding(dp(4),dp(5),dp(4),dp(5));p.addView(t,new LinearLayout.LayoutParams(-1,-2));}
    private EditText input(LinearLayout p,String hint,boolean multiline){EditText e=new EditText(this);e.setTextSize(15);e.setHint(hint);e.setSingleLine(!multiline);e.setPadding(dp(12),0,dp(12),0);e.setBackground(bg(WHITE,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(multiline?80:52));lp.bottomMargin=dp(8);p.addView(e,lp);return e;}
    private Spinner spinner(LinearLayout p,String[] options){Spinner s=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,options);s.setAdapter(adapter);s.setBackground(bg(WHITE,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.bottomMargin=dp(8);p.addView(s,lp);return s;}
    private static String symbol(String type){return type.equals("hub")?"●":type.equals("food")?"♨":"▣";}
    private static int typeColor(String type){return type.equals("hub")?TEAL:type.equals("food")?ORANGE:BLUE;}
}

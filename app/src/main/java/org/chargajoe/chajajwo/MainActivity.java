package org.chargajoe.chajajwo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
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
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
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
import org.json.JSONArray;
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
    private SupabaseApi service;
    private JSONArray publicItems=new JSONArray(), serverCases=new JSONArray(), serverClaims=new JSONArray();
    private boolean serverLoading=false;
    private long lastServerFetch=0;
    private int serviceEpoch=0;
    private String serverError="";
    private LinearLayout root, home, other, sheet, nav, placeRow, mapFallback, mapFallbackList;
    private HorizontalScrollView placeStrip;
    private FrameLayout body, mapBox;
    private View activePage;
    private TextView mapStatus;
    private MapView mapView;
    private KakaoMap kakaoMap;
    private final Map<String,Label> pins=new HashMap<>();
    private final Map<String,Button> filterButtons=new HashMap<>(), navButtons=new HashMap<>();
    private final Map<String,ShuttleTracker.Route> shuttleRoutes=new HashMap<>();
    private final ShuttleTracker shuttleTracker=new ShuttleTracker();
    private final Handler shuttleHandler=new Handler(Looper.getMainLooper());
    private String shuttleRouteId="41946",shuttleError="";
    private boolean shuttlePending=false;
    private ShuttleDiagramView shuttleDiagram;
    private TextView shuttleStatus;
    private LinearLayout shuttleVehicleList;
    private final Runnable shuttleTick=new Runnable(){@Override public void run(){if(!tab.equals("shuttle"))return;refreshShuttle();shuttleHandler.postDelayed(this,5000);}};
    private String tab="home", filter="all", kindFilter="전체", selected, selectedItem, photoBase64="";
    private String lostPlaceDraft="", lostDescriptionDraft="";
    private int lostKindDraft=0;
    private boolean reportDraftDirty=false;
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
        service=new SupabaseApi(this);
        loadShuttleRoutes();
        selected=null;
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
        nav=horizontal(); nav.setBackgroundColor(WHITE);nav.setElevation(dp(8));nav.setPadding(dp(5),dp(4),dp(5),dp(4)); root.addView(nav,new LinearLayout.LayoutParams(-1,dp(68)));
        buildHome(); buildNav(); refreshDining(); refreshServerData(true);
    }
    @Override protected void onResume() {super.onResume(); if(mapView!=null && !BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) mapView.resume(); refreshDining(); if(service!=null)refreshServerData(false);if(tab.equals("shuttle"))startShuttlePolling();}
    @Override protected void onPause() {shuttleHandler.removeCallbacks(shuttleTick);if(mapView!=null && !BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) mapView.pause(); super.onPause();}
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
        TextView brand=text("찾아줘",21,INK,true); brand.setSingleLine(true);
        row.addView(brand,new LinearLayout.LayoutParams(0,dp(44),1));
        Button campus=button("서울대",WHITE,INK); campus.setTextSize(12);
        row.addView(campus,new LinearLayout.LayoutParams(dp(76),dp(44)));
        campus.setOnClickListener(v->toast("현재 서울대 관악캠퍼스만 지원해요"));
        Button bell=button("알림",WHITE,INK); bell.setTextSize(12);
        row.addView(bell,new LinearLayout.LayoutParams(dp(52),dp(44)));
        bell.setOnClickListener(v->{int n=data.matches().size();toast(n==0?"새 알림이 없어요":"비슷한 항목 "+n+"건이 있어요");if(n>0)showTab("report");});
        search=new EditText(this); search.setSingleLine(true); search.setTextSize(15); search.setHint("장소나 분실물을 검색하세요");search.setHintTextColor(0xFF88969B);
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
                            if(placeStrip!=null)placeStrip.setVisibility(View.VISIBLE);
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
        placeStrip=new HorizontalScrollView(this); placeStrip.setHorizontalScrollBarEnabled(false); placeRow=horizontal(); placeRow.setPadding(dp(12),dp(4),dp(12),dp(4)); placeStrip.addView(placeRow);
        updatePlaceStrip();
        if(mapFallback!=null && mapFallback.getVisibility()==View.VISIBLE)placeStrip.setVisibility(View.GONE);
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
        if(placeStrip!=null)placeStrip.setVisibility(View.GONE);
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
        if(sheet==null)return;
        sheet.removeAllViews();
        if(selected==null||selected.isEmpty()){sheet.setVisibility(View.GONE);return;}
        AppData.Place p=data.place(selected); if(p==null){sheet.setVisibility(View.GONE);return;}
        sheet.setVisibility(View.VISIBLE);
        if(!expanded) {
            Button peek=button(symbol(p.type)+"  "+p.name+"  ›",WHITE,INK); sheet.addView(peek,new LinearLayout.LayoutParams(-1,dp(56)));peek.setOnClickListener(v->{expanded=true;drawSheetAnimated();updateBackHandler();});return;
        }
        LinearLayout header=horizontal();header.setGravity(Gravity.CENTER_VERTICAL);sheet.addView(header);
        TextView title=text(symbol(p.type)+"  "+(selectedItem==null?p.name:itemTitle(selectedItem)),19,INK,true);header.addView(title,new LinearLayout.LayoutParams(0,dp(42),1));
        Button close=button("✕",WHITE,SUB);header.addView(close);close.setOnClickListener(v->{expanded=false;selected=null;selectedItem=null;drawSheetAnimated();updateBackHandler();});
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
        note(body,"운행사 노선도 좌표로 셔틀 위치를 확인할 수 있어요. 실제 GPS 위치나 도착시간은 제공되지 않습니다.");
        Button live=button("셔틀 위치 보기",TEAL,WHITE);
        body.addView(live,new LinearLayout.LayoutParams(-1,dp(48)));
        live.setOnClickListener(v->showTab("shuttle"));
        Button route=button("공식 노선·운행시간",WHITE,TEAL);
        body.addView(route,new LinearLayout.LayoutParams(-1,dp(48)));
        route.setOnClickListener(v->openPolicy("https://www.snu.ac.kr/about/gwanak/shuttles/campus_shuttles"));
    }
    private void drawHub(LinearLayout body,AppData.Place p) {
        if(selectedItem!=null) {AppData.Item item=findItem(selectedItem);if(item!=null){drawItem(body,p,item);return;}}
        note(body,"이 거점은 기기 체험용입니다. 실제 보관 장소나 인계 장소가 아닙니다.");
        List<AppData.Item> list=data.hubItems(p.id); if(list.isEmpty())note(body,"이 기기에 저장된 습득물이 없어요");
        for(AppData.Item i:list)itemRow(body,i,()->select(i.hub,i.id));
    }
    private void drawItem(LinearLayout body,AppData.Place p,AppData.Item i) {
        photo(body,i.photo,160);note(body,"습득 장소: "+i.found);note(body,"습득 시각: "+time(i.at));note(body,"체험용 기록 · 실제 보관처가 아닙니다");note(body,"특징: "+i.feat);
        boolean requested=false;for(AppData.Claim c:data.claims)if(c.itemId.equals(i.id))requested=true;
        if(requested)note(body,"이 기기에 확인 요청 초안이 저장되어 있어요. 운영팀에 자동 전달되지는 않습니다.");
        else {Button claim=button("체험 수령 요청 저장",TEAL,WHITE);body.addView(claim,new LinearLayout.LayoutParams(-1,dp(50)));claim.setOnClickListener(v->claimDialog(i));}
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
        shuttleHandler.removeCallbacks(shuttleTick);
        if(next.equals("shuttle"))startShuttlePolling();
        if(next.equals("found")||next.equals("report"))refreshServerData(false);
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
        for(String[] t:new String[][]{{"home","홈"},{"found","습득물"},{"shuttle","셔틀"},{"report","분실 신고"},{"me","내 정보"}}) {
            boolean selected=t[0].equals(tab);
            Button b=button(t[1],selected?0xFFE7F5F2:WHITE,selected?TEAL:SUB);
            b.setTextSize(11);b.setPadding(0,0,0,0);b.setGravity(Gravity.CENTER);b.setCompoundDrawablePadding(dp(3));
            Drawable icon=getDrawable(navIcon(t[0])).mutate();icon.setTint(selected?TEAL:SUB);b.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);
            nav.addView(b,new LinearLayout.LayoutParams(0,-1,1));
            navButtons.put(t[0],b); b.setOnClickListener(v->showTab(t[0]));
        }
    }
    private void updateNav() {
        for(Map.Entry<String,Button> entry:navButtons.entrySet()) {
            Button b=entry.getValue(); boolean selected=entry.getKey().equals(tab);
            b.setTextColor(selected?TEAL:SUB);
            Drawable icon=b.getCompoundDrawables()[1];if(icon!=null)icon.setTint(selected?TEAL:SUB);
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7F74),bg(selected?0xFFE7F5F2:WHITE,14),null));
            b.animate().scaleX(selected?1.02f:1).scaleY(selected?1.02f:1).setDuration(160).start();
        }
    }
    private int navIcon(String id){
        switch(id){case "found":return R.drawable.ic_nav_found;case "shuttle":return R.drawable.ic_nav_shuttle;
            case "report":return R.drawable.ic_nav_report;case "me":return R.drawable.ic_nav_me;default:return R.drawable.ic_nav_home;}
    }
    private void drawOther() {
        other.removeAllViews();ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setClipToPadding(false);other.addView(sc,new LinearLayout.LayoutParams(-1,-1));LinearLayout content=vertical();content.setPadding(dp(18),dp(18),dp(18),dp(32));sc.addView(content);
        if(tab.equals("found"))drawFound(content);else if(tab.equals("report"))drawReport(content);else if(tab.equals("shuttle"))drawShuttle(content);else drawMe(content);
    }
    private void loadShuttleRoutes(){
        try{
            JSONObject circular;
            try(InputStream in=getAssets().open("shuttle-route.json")){circular=new JSONObject(AppData.read(in));}
            ShuttleTracker.Route route=new ShuttleTracker.Route(circular);shuttleRoutes.put(route.id,route);
            JSONArray others;
            try(InputStream in=getAssets().open("shuttle-routes.json")){others=new JSONArray(AppData.read(in));}
            for(int i=0;i<others.length();i++){
                route=new ShuttleTracker.Route(others.getJSONObject(i));shuttleRoutes.put(route.id,route);
            }
        }catch(Exception error){Log.e("ChajajwoShuttle","Route data unavailable",error);}
    }
    private void drawShuttle(LinearLayout content){
        title(content,"실시간 셔틀");
        note(content,"운행사 노선도에서 확인된 위치를 표시합니다. GPS 좌표나 정확한 도착시간이 아닙니다.");
        HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
        LinearLayout choices=horizontal();choices.setPadding(0,dp(12),0,dp(12));strip.addView(choices);
        for(String id:new String[]{"41946","41841","41842","41843"}){
            ShuttleTracker.Route route=shuttleRoutes.get(id);if(route==null)continue;
            boolean active=id.equals(shuttleRouteId);
            Button choice=button(route.label,active?TEAL:WHITE,active?WHITE:INK);
            choice.setContentDescription(route.label+(active?", 선택됨":""));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(44));lp.rightMargin=dp(8);choices.addView(choice,lp);
            choice.setOnClickListener(v->{shuttleRouteId=id;drawOther();refreshShuttle();});
        }
        content.addView(strip,new LinearLayout.LayoutParams(-1,dp(72)));
        shuttleStatus=text("위치를 확인하는 중이에요",14,INK,true);
        shuttleStatus.setPadding(dp(14),0,dp(14),0);shuttleStatus.setBackground(bg(0xFFE8F5F2,13));
        content.addView(shuttleStatus,new LinearLayout.LayoutParams(-1,dp(48)));
        shuttleDiagram=new ShuttleDiagramView(this);
        LinearLayout.LayoutParams diagramParams=new LinearLayout.LayoutParams(-1,dp(300));diagramParams.topMargin=dp(12);
        shuttleDiagram.setBackground(bg(WHITE,20));content.addView(shuttleDiagram,diagramParams);
        note(content,"● 노선도에서 확인한 위치 · 차량 좌표가 바뀔 때만 부드럽게 이동합니다.");
        section(content,"운행 차량");
        shuttleVehicleList=vertical();content.addView(shuttleVehicleList);
        Button official=button("서울대 공식 셔틀 안내 열기  ↗",WHITE,TEAL);
        LinearLayout.LayoutParams officialParams=new LinearLayout.LayoutParams(-1,dp(48));officialParams.topMargin=dp(18);content.addView(official,officialParams);
        official.setOnClickListener(v->openPolicy("https://shuttlebus.snu.ac.kr/mobile/arround/arroundList.action"));
        renderShuttle();
    }
    private void startShuttlePolling(){
        shuttleHandler.removeCallbacks(shuttleTick);
        if(!tab.equals("shuttle"))return;
        shuttleHandler.post(shuttleTick);
    }
    private void refreshShuttle(){
        if(shuttlePending||!tab.equals("shuttle")||!shuttleRoutes.containsKey(shuttleRouteId))return;
        shuttlePending=true;final String routeId=shuttleRouteId;
        new Thread(()->{
            HttpURLConnection connection=null;JSONObject snapshot=null;String error="";
            try{
                connection=(HttpURLConnection)new URL("https://chajajwo-web-mu.vercel.app/api/shuttle?route="+routeId).openConnection();
                connection.setConnectTimeout(7000);connection.setReadTimeout(7000);connection.setUseCaches(false);
                if(connection.getResponseCode()!=200)throw new IllegalStateException("HTTP "+connection.getResponseCode());
                try(InputStream in=connection.getInputStream()){snapshot=new JSONObject(AppData.read(in));}
                if(!routeId.equals(snapshot.optString("routeId"))||snapshot.optJSONArray("vehicles")==null)throw new IllegalStateException("Invalid snapshot");
            }catch(Exception e){error="위치 연결이 지연되고 있어요";Log.w("ChajajwoShuttle","Feed unavailable",e);}
            finally{if(connection!=null)connection.disconnect();}
            final JSONObject result=snapshot;final String message=error;
            runOnUiThread(()->{
                shuttlePending=false;
                if(isFinishing()||isDestroyed())return;
                if(!routeId.equals(shuttleRouteId)){if(tab.equals("shuttle"))refreshShuttle();return;}
                shuttleError=message;
                if(result!=null)shuttleTracker.update(shuttleRoutes.get(routeId),result,SystemClock.elapsedRealtime());
                if(tab.equals("shuttle"))renderShuttle();
            });
        }).start();
    }
    private void renderShuttle(){
        ShuttleTracker.Route route=shuttleRoutes.get(shuttleRouteId);
        if(route==null||shuttleDiagram==null||shuttleStatus==null||shuttleVehicleList==null)return;
        List<ShuttleTracker.Bus> buses=shuttleTracker.isRoute(shuttleRouteId)?shuttleTracker.buses():new ArrayList<>();
        long now=SystemClock.elapsedRealtime();
        boolean current=shuttleTracker.isRoute(shuttleRouteId)&&shuttleTracker.checkedAt>0&&now-shuttleTracker.checkedAt<20000&&shuttleError.isEmpty();
        shuttleDiagram.setData(route,current?buses:new ArrayList<>());
        shuttleStatus.setText(!shuttleError.isEmpty()?shuttleError:!current?"위치를 확인하는 중이에요":buses.isEmpty()?"현재 조회된 운행 차량이 없어요":buses.size()+"대 위치 확인 · 5초 간격 조회");
        shuttleVehicleList.removeAllViews();
        if(!current||buses.isEmpty()){note(shuttleVehicleList,current?"운행 시간과 차량 배치에 따라 표시되지 않을 수 있어요.":"연결이 복구되면 최근 위치를 다시 확인합니다.");return;}
        for(ShuttleTracker.Bus bus:buses){
            LinearLayout card=vertical();card.setPadding(dp(16),dp(10),dp(16),dp(10));card.setBackground(bg(WHITE,15));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(70));lp.bottomMargin=dp(8);shuttleVehicleList.addView(card,lp);
            TextView heading=text("차량 "+bus.id+"  ·  다음 "+route.nextStop(bus.observed),15,INK,true);card.addView(heading);
            long age=Math.max(0,(now-bus.movedAt)/1000);
            String movement=bus.changes==0?"위치 첫 확인 · 이동 여부 미확인":age<12?"운행사 위치 변화를 최근 확인":age<60?"마지막 이동 확인 "+age+"초 전 · 현재 정차 여부 불명":"마지막 이동 확인 "+Math.round(age/60.0)+"분 전 · 위치 신뢰도 낮음";
            TextView detail=text(movement,12,bus.changes>0&&age<20?TEAL:SUB,false);
            card.addView(detail);
        }
    }
    private void drawFound(LinearLayout c) {
        title(c,"분실물 발견");
        Button refresh=button("공개 목록 새로고침",WHITE,TEAL);
        c.addView(refresh,new LinearLayout.LayoutParams(-1,dp(44)));
        refresh.setOnClickListener(v->refreshServerData(true));
        if(!service.configured())note(c,"서버 설정이 없어 공개 습득물을 불러올 수 없어요.");
        else if(serverLoading)note(c,"공개 습득물을 불러오는 중이에요…");
        else if(!serverError.isEmpty())note(c,serverError);
        HorizontalScrollView hv=new HorizontalScrollView(this);LinearLayout kinds=horizontal();hv.addView(kinds);c.addView(hv);
        for(String k:concat("전체",AppData.KINDS)){Button b=button(k,kindFilter.equals(k)?TEAL:WHITE,kindFilter.equals(k)?WHITE:INK);kinds.addView(b);b.setOnClickListener(v->{kindFilter=k;drawOther();});}
        section(c,"운영팀 공개 습득물");int count=0;
        for(int n=0;n<publicItems.length();n++){JSONObject item=publicItems.optJSONObject(n);if(item==null)continue;
            String category=item.optString("category");if(!matchesServerCategory(kindFilter,category))continue;
            Button row=button(item.optString("title")+" · "+item.optString("place"),WHITE,INK);
            c.addView(row,new LinearLayout.LayoutParams(-1,dp(56)));row.setOnClickListener(v->showServerItem(item));count++;
        }
        if(count==0&&!serverLoading&&serverError.isEmpty()){
            note(c,"현재 공개된 습득물이 없어요. 분실했다면 신고를 남길 수 있어요.");
            Button report=button("분실 신고하기",TEAL,WHITE);
            c.addView(report,new LinearLayout.LayoutParams(-1,dp(48)));
            report.setOnClickListener(v->showTab("report"));
        }
        section(c,"이 기기의 체험 항목");note(c,"여기에 등록한 물건은 서버에 공개되지 않으며 수령 요청도 운영팀에 전달되지 않아요.");
        List<AppData.Item> list=data.visibleItems();count=0;for(AppData.Item i:list)if(kindFilter.equals("전체")||kindFilter.equals(i.kind)){itemRow(c,i,()->select(i.hub,i.id));count++;}
        if(count==0)note(c,"이 기기에 저장된 항목이 없어요.");
    }
    private void drawReport(LinearLayout c) {
        title(c,"내 분실 신고");note(c,service.signedIn()?"서버에 접수된 내 신고와 수령 요청을 확인할 수 있어요.":"서버 신고를 제출하려면 로그인해 주세요.");
        section(c,"분실 신고 등록");Spinner kind=spinner(c,AppData.KINDS);EditText place=input(c,"잃어버린 곳",false);EditText feat=input(c,"특징 (색상, 브랜드 등)",false);
        kind.setSelection(lostKindDraft);place.setText(lostPlaceDraft);feat.setText(lostDescriptionDraft);
        kind.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent,View view,int position,long id) {
                if(position!=lostKindDraft){lostKindDraft=position;reportDraftDirty=true;}
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        watchDraft(place,true);watchDraft(feat,false);
        Button date=button("분실일: "+lostDate,WHITE,INK);c.addView(date);date.setOnClickListener(v->datePicker(date));
        Button submit=button("서버에 분실 신고 접수",TEAL,WHITE);c.addView(submit,new LinearLayout.LayoutParams(-1,dp(50)));submit.setOnClickListener(v->{String p=place.getText().toString().trim(),description=feat.getText().toString().trim();
            if(p.length()<2||p.length()>200||description.length()>2000){toast("분실 장소는 2~200자, 특징은 2000자 이내로 입력해 주세요");return;}
            String category=kind.getSelectedItem().toString();LocalDate dateValue=lostDate;submit.setEnabled(false);
            if(!service.signedIn()) {
                authDialog(false,()->submitLostCase(category,p,dateValue,description,submit));
                submit.setEnabled(true);
                return;
            }
            submitLostCase(category,p,dateValue,description,submit);
        });
        section(c,"서버에 접수된 내 신고 "+serverCases.length()+"건");if(serverCases.length()==0)note(c,"접수된 신고가 없어요.");
        for(int n=0;n<serverCases.length();n++){JSONObject item=serverCases.optJSONObject(n);if(item!=null)note(c,item.optString("title")+" · "+item.optString("last_seen_place")+" · "+item.optString("status"));}
        section(c,"서버 수령 요청 "+serverClaims.length()+"건");if(serverClaims.length()==0)note(c,"접수된 수령 요청이 없어요.");
        for(int n=0;n<serverClaims.length();n++){JSONObject item=serverClaims.optJSONObject(n);if(item!=null){JSONObject found=item.optJSONObject("found_items");note(c,(found==null?"습득물":found.optString("title"))+" · "+item.optString("status"));}}
        section(c,"이전 기기 저장 신고 "+data.lost.size()+"건");note(c,"이 기록은 서버에 제출되지 않았어요. 필요한 항목만 직접 제출하세요.");
        for(AppData.Lost l:data.lost){note(c,l.kind+" · "+l.place+" · "+l.date);Button upload=button("이 신고를 서버에 접수",WHITE,TEAL);c.addView(upload);upload.setOnClickListener(v->uploadLegacyCase(l,upload));}
        section(c,"이전 기기 저장 수령 요청 "+data.claims.size()+"건");note(c,"이 요청들은 서버 습득물과 연결되지 않아 자동 제출할 수 없어요.");
        for(AppData.Claim claim:data.claims){note(c,claim.title+" · "+time(claim.at)+(claim.done?" · 수령 완료":" · 이 기기에만 저장됨"));if(!claim.done){Button done=button("수령 완료 체크",WHITE,TEAL);c.addView(done);done.setOnClickListener(v->{claim.done=true;data.claimed.add(claim.itemId);data.save();drawOther();});}}
    }
    private void submitLostCase(String category,String place,LocalDate date,String description,Button submit) {
        submit.setEnabled(false);
        runServerTask(()->service.createCase(category,place,date,description),
            ()->{lostPlaceDraft="";lostDescriptionDraft="";lostKindDraft=0;reportDraftDirty=false;
                refreshServerData(true);toast("서버에 신고를 접수했어요");},
            ()->submit.setEnabled(true));
    }
    private void uploadLegacyCase(AppData.Lost lost,Button upload) {
        if(!service.signedIn()) {
            authDialog(false,()->uploadLegacyCase(lost,upload),"로그인 후 선택한 기기 저장 신고를 서버에 접수합니다.");
            return;
        }
        upload.setEnabled(false);
        LocalDate parsed;
        try{parsed=LocalDate.parse(lost.date);}catch(Exception e){parsed=LocalDate.now(AppData.SEOUL);}
        final LocalDate date=parsed;
        runServerTask(()->service.createCase(lost.kind,lost.place,date,lost.feat),
            ()->{data.lost.remove(lost);data.save();refreshServerData(true);toast("서버에 접수했어요");},
            ()->upload.setEnabled(true));
    }
    private void watchDraft(EditText field,boolean place) {
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) {
                if(place)lostPlaceDraft=s.toString();else lostDescriptionDraft=s.toString();
                reportDraftDirty=true;
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }
    private void datePicker(Button target) {LocalDate d=lostDate;new DatePickerDialog(this,(view,y,m,day)->{LocalDate chosen=LocalDate.of(y,m+1,day);if(chosen.isAfter(LocalDate.now(AppData.SEOUL))){toast("미래 날짜는 선택할 수 없어요");return;}lostDate=chosen;target.setText("분실일: "+chosen);},d.getYear(),d.getMonthValue()-1,d.getDayOfMonth()).show();}
    private void drawMe(LinearLayout c) {
        title(c,"내 정보");section(c,"계정");
        if(!service.configured())note(c,"Supabase 서버 설정이 없습니다. 빌드 설정을 확인해 주세요.");
        else if(service.signedIn()) {note(c,"로그인: "+service.email());Button logout=button("로그아웃",WHITE,TEAL);c.addView(logout);logout.setOnClickListener(v->runServerTask(()->service.signOut(),()->{serviceEpoch++;serverLoading=false;lastServerFetch=0;serverCases=new JSONArray();serverClaims=new JSONArray();drawOther();toast("로그아웃했어요");},null));
            Button delete=button("계정 및 서버 데이터 삭제",WHITE,ORANGE);c.addView(delete);delete.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("계정 삭제").setMessage("계정과 연결된 서버 신고·수령 요청이 삭제됩니다. 이 기기의 체험 항목은 아래에서 별도로 삭제할 수 있어요.").setNegativeButton("취소",null).setPositiveButton("계정 삭제",(d,w)->runServerTask(()->service.deleteAccount(),()->{serviceEpoch++;serverLoading=false;lastServerFetch=0;serverCases=new JSONArray();serverClaims=new JSONArray();drawOther();toast("계정이 삭제되었어요");},null)).show());
        } else {Button login=button("이메일 로그인",TEAL,WHITE);c.addView(login);login.setOnClickListener(v->authDialog(false));
            if(BuildConfig.ENABLE_SIGNUP&&!BuildConfig.PRIVACY_URL.isEmpty()&&!BuildConfig.TERMS_URL.isEmpty()){Button signup=button("이메일 회원가입",WHITE,TEAL);c.addView(signup);signup.setOnClickListener(v->authDialog(true));}
            else note(c,"공개 정책 페이지와 운영 절차를 확인할 때까지 신규 가입은 열지 않습니다.");}
        note(c,"기기 체험 항목의 사진·연락처는 서버에 전송되지 않아요.");
        section(c,"기기 체험용 습득물");note(c,"이 기록은 관리자에게 접수되지 않습니다. 신분증과 카드 번호가 보이는 사진은 선택하지 마세요.");
        photoButton=button(photoBase64.isEmpty()?"사진 선택":"사진 선택됨",WHITE,TEAL);c.addView(photoButton);photoButton.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(Intent.createChooser(i,"사진 선택"),PICK_PHOTO);});
        EditText name=input(c,"물건 이름",false);Spinner kind=spinner(c,AppData.KINDS);EditText feat=input(c,"사진에 보이는 특징",false);EditText found=input(c,"습득 장소",false);
        List<AppData.Place> hubs=data.hubs();String[] names=new String[hubs.size()];for(int i=0;i<hubs.size();i++)names[i]=hubs.get(i).name;Spinner hub=spinner(c,names);
        Button add=button("이 기기에 체험 항목 저장",TEAL,WHITE);c.addView(add,new LinearLayout.LayoutParams(-1,dp(52)));add.setOnClickListener(v->{String n=name.getText().toString().trim(),f=found.getText().toString().trim();if(n.isEmpty()||f.isEmpty()||hubs.isEmpty()){toast("이름과 습득 장소를 입력해 주세요");return;}
            JSONObject j=new JSONObject();try{j.put("id",java.util.UUID.randomUUID().toString());j.put("hub",hubs.get(hub.getSelectedItemPosition()).id);j.put("kind",kind.getSelectedItem().toString());j.put("title",n);j.put("feat",feat.getText().toString().trim());j.put("found",f);j.put("photo",photoBase64);j.put("at",System.currentTimeMillis());}catch(Exception ignored){}
            data.items.add(0,new AppData.Item(j));data.save();photoBase64="";drawOther();
            new AlertDialog.Builder(this).setTitle("체험 항목 저장됨")
                .setMessage("이 기기에만 저장했습니다. 서버와 관리자에게는 전달되지 않았어요.")
                .setNegativeButton("닫기",null)
                .setPositiveButton("체험 목록 보기",(d,w)->showTab("found")).show();});
        section(c,"내가 등록한 습득물 "+data.items.size()+"건");if(data.items.isEmpty())note(c,"아직 등록한 항목이 없어요");for(AppData.Item i:data.items)itemRow(c,i,()->select(i.hub,i.id));
        section(c,"데이터 관리");Button erase=button("이 기기의 모든 데이터 삭제",WHITE,ORANGE);c.addView(erase);erase.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("모든 데이터 삭제").setMessage("등록한 습득물, 신고, 요청 및 사진을 이 기기에서 삭제합니다.").setNegativeButton("취소",null).setPositiveButton("삭제",(d,w)->{data.eraseAll();photoBase64="";drawOther();}).show());
        Button privacy=button("개인정보 처리방침",WHITE,TEAL);c.addView(privacy);privacy.setOnClickListener(v->openPolicy(BuildConfig.PRIVACY_URL));
        Button terms=button("이용약관",WHITE,TEAL);c.addView(terms);terms.setOnClickListener(v->openPolicy(BuildConfig.TERMS_URL));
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
    private void refreshServerData(boolean force) {
        if(!service.configured()||serverLoading)return;
        long now=System.currentTimeMillis();if(!force&&now-lastServerFetch<60_000)return;
        lastServerFetch=now;serverLoading=true;int epoch=serviceEpoch;
        if(tab.equals("found")||tab.equals("me"))drawOther();
        new Thread(()->{
            JSONArray items=new JSONArray(),cases=new JSONArray(),claims=new JSONArray();String error="";
            try {items=service.listPublicItems();if(service.signedIn()){cases=service.listMyCases();claims=service.listMyClaims();}}
            catch(Exception e){error="서버 자료를 불러오지 못했어요. 연결을 확인하고 다시 시도해 주세요.";Log.w("ChajajwoServer","Load failed",e);}
            JSONArray resultItems=items,resultCases=cases,resultClaims=claims;String resultError=error;
            runOnUiThread(()->{if(epoch!=serviceEpoch||isFinishing()||isDestroyed())return;
                if(resultError.isEmpty()){publicItems=resultItems;serverCases=resultCases;serverClaims=resultClaims;}
                serverError=resultError;serverLoading=false;
                if(!tab.equals("home")&&!(tab.equals("report")&&reportDraftDirty))drawOther();
            });
        }).start();
    }
    @FunctionalInterface private interface ServerAction {void run() throws Exception;}
    private void runServerTask(ServerAction action,Runnable success,Runnable failureUi) {
        new Thread(()->{try{action.run();runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())success.run();});}
            catch(Exception error){Log.w("ChajajwoServer","Request failed",error);runOnUiThread(()->{if(isFinishing()||isDestroyed())return;
                if(failureUi!=null)failureUi.run();
                new AlertDialog.Builder(this).setTitle("서버 요청 실패").setMessage(error.getMessage()==null?"네트워크 연결을 확인해 주세요.":error.getMessage()).setPositiveButton("확인",null).show();
            });}}).start();
    }
    private void showServerItem(JSONObject item) {
        JSONObject org=item.optJSONObject("organizations");String orgName=org==null?"운영팀":org.optString("name","운영팀");
        String detail="종류: "+item.optString("category")+"\n습득 장소: "+item.optString("place")+"\n등록 기관: "+orgName+"\n\n"+item.optString("description");
        new AlertDialog.Builder(this).setTitle(item.optString("title")).setMessage(detail).setNegativeButton("닫기",null)
            .setPositiveButton("내 물건이에요",(d,w)->claimServerItem(item)).show();
    }
    private void claimServerItem(JSONObject item) {
        if(!service.signedIn()){
            authDialog(false,()->claimServerItem(item),"로그인 후 수령 확인 요청을 작성할 수 있어요.");
            return;
        }
        LinearLayout form=form();note(form,"사진에 보이지 않는 특징을 8자 이상 적어 주세요. 서버 정책에 따라 본인 확인이 완료된 계정만 요청할 수 있어요.");
        EditText message=input(form,"물건의 고유한 특징",true);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("수령 확인 요청").setView(form).setNegativeButton("취소",null).setPositiveButton("서버에 접수",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(clicked->{String text=message.getText().toString().trim();
            if(text.length()<8||text.length()>1000){toast("특징을 8~1000자로 입력해 주세요");return;}
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            runServerTask(()->service.createClaim(item.optString("id"),text),()->{dialog.dismiss();refreshServerData(true);toast("수령 요청을 서버에 접수했어요");},()->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true));
        }));dialog.show();
    }
    private void authDialog(boolean signup) {authDialog(signup,null,null);}
    private void authDialog(boolean signup,Runnable afterLogin) {
        authDialog(signup,afterLogin,"로그인하면 작성한 분실 신고가 서버에 접수됩니다.");
    }
    private void authDialog(boolean signup,Runnable afterLogin,String pendingAction) {
        LinearLayout form=form();
        if(afterLogin!=null)note(form,pendingAction);
        EditText email=input(form,"이메일",false);email.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText password=input(form,"비밀번호 (6자 이상)",false);password.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        CheckBox consent=null;
        if(signup){note(form,"가입 후 이메일 확인 링크를 눌러야 로그인할 수 있어요.");consent=new CheckBox(this);consent.setText("이용약관 및 개인정보처리방침에 동의합니다");form.addView(consent);
            Button terms=button("이용약관 보기",WHITE,TEAL);form.addView(terms);terms.setOnClickListener(v->openPolicy(BuildConfig.TERMS_URL));
            Button privacy=button("개인정보처리방침 보기",WHITE,TEAL);form.addView(privacy);privacy.setOnClickListener(v->openPolicy(BuildConfig.PRIVACY_URL));}
        final CheckBox agreed=consent;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(signup?"이메일 회원가입":"이메일 로그인").setView(form).setNegativeButton("취소",null).setPositiveButton(signup?"가입":"로그인",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(clicked->{String e=email.getText().toString().trim(),p=password.getText().toString();
            if(!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()||p.length()<6){toast("이메일과 6자 이상의 비밀번호를 입력해 주세요");return;}
            if(signup&&(agreed==null||!agreed.isChecked())){toast("약관과 개인정보처리방침에 동의해 주세요");return;}
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            runServerTask(()->{if(signup){boolean active=service.signUp(e,p);if(!active)return;}else service.signIn(e,p);},()->{
                dialog.dismiss();serviceEpoch++;serverLoading=false;lastServerFetch=0;
                if(tab.equals("me"))drawOther();
                if(afterLogin!=null && service.signedIn())afterLogin.run();
                else refreshServerData(true);
                toast(signup?(service.signedIn()?"가입 및 로그인되었어요":"확인 메일을 보냈어요. 확인 후 로그인해 주세요."):"로그인했어요");
            },()->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true));
        }));dialog.show();
    }
    private void openPolicy(String url) {
        if(url.isEmpty()){toast("공개 정책 페이지 주소가 설정되지 않았어요");return;}
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("페이지를 열 수 없어요");}
    }
    private static boolean matchesServerCategory(String filter,String category) {
        if(filter.equals("전체")||filter.equals(category))return true;
        if(category.equals("지갑·가방"))return filter.equals("지갑")||filter.equals("가방");
        if(category.equals("의류·소품"))return filter.equals("의류");
        return category.equals("기타")&&(filter.equals("학생증")||filter.equals("우산")||filter.equals("기타"));
    }
    private void refreshDining() {long now=System.currentTimeMillis();if(now-lastDiningFetch<600_000)return;lastDiningFetch=now;
        new Thread(()->{HttpURLConnection conn=null;try{conn=(HttpURLConnection)new URL(AppData.ENDPOINT).openConnection();conn.setConnectTimeout(10000);conn.setReadTimeout(20000);if(conn.getResponseCode()!=200)return;
            JSONObject fresh=new JSONObject(AppData.read(conn.getInputStream()));runOnUiThread(()->{data.updateDining(fresh);if(tab.equals("home"))drawSheet();});
        }catch(Exception e){Log.d("ChajajwoDining","Offline snapshot retained");}finally{if(conn!=null)conn.disconnect();}}).start();}

    private AppData.Item findItem(String id){for(AppData.Item i:data.visibleItems())if(i.id.equals(id))return i;return null;}
    private String itemTitle(String id){AppData.Item i=findItem(id);return i==null?"습득물":i.title;}
    private void itemRow(LinearLayout parent,AppData.Item i,Runnable action){LinearLayout row=horizontal();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(7),dp(14),dp(7));row.setBackground(bg(WHITE,15));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(76));lp.bottomMargin=dp(9);parent.addView(row,lp);
        if(i.photo!=null&&!i.photo.isEmpty()){ImageView image=new ImageView(this);try{byte[] bytes=Base64.decode(i.photo,Base64.DEFAULT);image.setImageBitmap(BitmapFactory.decodeByteArray(bytes,0,bytes.length));}catch(Exception ignored){}image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setBackground(bg(BG,10));image.setClipToOutline(true);row.addView(image,new LinearLayout.LayoutParams(dp(54),dp(54)));}
        LinearLayout labels=vertical();LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(0,-2,1);tlp.leftMargin=dp(12);row.addView(labels,tlp);
        TextView name=text(i.title,15,INK,true);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(name);
        String place=data.place(i.hub)==null?"기기 저장 항목":data.place(i.hub).name;
        TextView meta=text(place+" · "+time(i.at),12,SUB,false);meta.setSingleLine(true);meta.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2);mp.topMargin=dp(5);labels.addView(meta,mp);
        TextView arrow=text("›",22,SUB,false);row.addView(arrow);row.setOnClickListener(v->action.run());}
    private void photo(LinearLayout parent,String encoded,int height){if(encoded==null||encoded.isEmpty())return;try{byte[] b=Base64.decode(encoded,Base64.DEFAULT);ImageView im=new ImageView(this);im.setImageBitmap(BitmapFactory.decodeByteArray(b,0,b.length));im.setScaleType(ImageView.ScaleType.CENTER_CROP);parent.addView(im,new LinearLayout.LayoutParams(-1,dp(height)));}catch(Exception ignored){}}
    private static String[] concat(String first,String[] rest){String[] a=new String[rest.length+1];a[0]=first;System.arraycopy(rest,0,a,1,rest.length);return a;}
    private static String time(long ms){return DateTimeFormatter.ofPattern("M월 d일 HH:mm",Locale.KOREAN).withZone(AppData.SEOUL).format(Instant.ofEpochMilli(ms));}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);return l;}
    private LinearLayout form(){LinearLayout f=vertical();f.setPadding(dp(20),dp(8),dp(20),dp(8));return f;}
    private GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));if(color==WHITE)g.setStroke(dp(1),0xFFE2E9EA);return g;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    private Button button(String s,int background,int foreground){Button b=new Button(this);b.setText(s);b.setTextSize(14);b.setAllCaps(false);b.setTextColor(foreground);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7F74),bg(background,12),null));b.setMinimumHeight(0);b.setMinHeight(0);return b;}
    private void title(LinearLayout p,String s){TextView t=text(s,25,INK,true);p.addView(t,new LinearLayout.LayoutParams(-1,dp(52)));}
    private void section(LinearLayout p,String s){TextView t=text(s,17,INK,true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(44));lp.topMargin=dp(14);p.addView(t,lp);}
    private void note(LinearLayout p,String s){TextView t=text(s,14,SUB,false);t.setLineSpacing(dp(2),1);t.setPadding(dp(4),dp(5),dp(4),dp(5));p.addView(t,new LinearLayout.LayoutParams(-1,-2));}
    private EditText input(LinearLayout p,String hint,boolean multiline){EditText e=new EditText(this);e.setTextSize(15);e.setHint(hint);e.setSingleLine(!multiline);e.setPadding(dp(12),0,dp(12),0);e.setBackground(bg(WHITE,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(multiline?80:52));lp.bottomMargin=dp(8);p.addView(e,lp);return e;}
    private Spinner spinner(LinearLayout p,String[] options){Spinner s=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,options);s.setAdapter(adapter);s.setBackground(bg(WHITE,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.bottomMargin=dp(8);p.addView(s,lp);return s;}
    private static String symbol(String type){return type.equals("hub")?"●":type.equals("food")?"♨":"▣";}
    private static int typeColor(String type){return type.equals("hub")?TEAL:type.equals("food")?ORANGE:BLUE;}
}

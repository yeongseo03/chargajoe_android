package org.chargajoe.chajajwo;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.*;
import android.location.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import com.kakao.vectormap.*;
import com.kakao.vectormap.camera.*;
import com.kakao.vectormap.label.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class HomeMap implements LocationListener,SensorEventListener {
    static final int QUEST_FILTER=6;
    static final int BUS_ZOOM=15, BUS_NUMBER_ZOOM=17;
    final MainActivity a;final FrameLayout view,mapBox;final LinearLayout top,sheet,filters,results;
    private MapView mapView;private KakaoMap map;private LabelLayer layer,vehicleLayer,treasureLayer;private View fallbackView;
    private final Map<String,Label> markers=new HashMap<>(),vehicles=new HashMap<>(),foxes=new HashMap<>();private long wanderedAt;
    private final Map<String,CircularTracker.Point> vehiclePoints=new HashMap<>();
    private final Map<String,JSONObject> records=new HashMap<>();
    private final Map<String,List<JSONObject>> questGroups=new HashMap<>();
    private final Map<String,Bitmap> icons=new HashMap<>();
    private final Map<String,float[]> markerSizes=new HashMap<>();
    private final List<float[]> connectors=new ArrayList<>();
    private final View lines;private Label user;
    private final Handler clock=new Handler(Looper.getMainLooper());
    private final ExecutorService shuttleNetwork=Executors.newSingleThreadExecutor();
    private ShuttleFeed.Request shuttleRequest;
    private boolean shuttlePolling;
    private final ExecutorService cityBusNetwork=Executors.newFixedThreadPool(3);
    private final Map<String,CityBusState> cityBuses=new LinkedHashMap<>();
    private final Map<String,CityBusFeed.Request> cityBusRequests=new HashMap<>();
    private final Map<String,Label> cityBusLabels=new HashMap<>();
    private final Map<String,Label> cityBusNumbers=new HashMap<>();
    private final Map<String,CircularTracker.Point> cityBusPoints=new HashMap<>();
    private final Map<String,CircularTracker.Point> cityBusHeadings=new HashMap<>();
    private final CityBusMotion cityBusMotion;
    private LabelLayer cityBusLayer,cityBusNumberLayer;
    private TextView cityBusText;private final Map<String,TextView> cityRouteStatus=new LinkedHashMap<>();
    private int cityBusGeneration;private boolean cityBusPolling;
    private final LocationManager locations;private final SensorManager sensors;
    private CircularTracker tracker;private ShuttleState shuttle;private boolean active,requesting,loadedMap,moving,requestedPermission,pendingFocus;
    private int generation,mapGeneration,detent=0,questMode;private boolean highReward;
    int filter;boolean lostOnly;String selectedId="";private String selectedKind="",status="실시간 위치 확인 중",query="";
    private JSONObject selected;private AppData.Place food;
    private Location location;private Double heading;private long lastSummaryAt;private TextView shuttleText;
    private EditText search;private long lastMapItemTapAt;private int mapTopInset=-1,mapBottomInset=-1,paddingRetries;
    private final TextView shuttleIndicator;
    final PlaceDirectory directory;final TreasureStore treasures;private String amenityKind;private TextView treasureCount;
    private final Button locate;private final LinearLayout zoomControls;
    HomeMap(MainActivity a){
        for(CityBusFeed.Route route:CityBusFeed.ROUTES)cityBuses.put(route.number,new CityBusState(route));
        cityBusMotion=new CityBusMotion(PlaceDirectory.object(a,"city_bus_paths.json"));
        this.a=a;directory=new PlaceDirectory(a,a.campus.catalog);treasures=new TreasureStore(a);view=new FrameLayout(a);view.setBackgroundColor(UiActivity.BG);mapBox=new FrameLayout(a);view.addView(mapBox,new FrameLayout.LayoutParams(-1,-1));
        locations=(LocationManager)a.getSystemService(Context.LOCATION_SERVICE);sensors=(SensorManager)a.getSystemService(Context.SENSOR_SERVICE);
        try{tracker=new CircularTracker(new JSONObject(CampusData.read(a,"circular_route.json")));shuttle=new ShuttleState(tracker);}catch(Exception e){status="노선 정보를 불러오지 못했어요";}
        mapView=new MapView(a);mapBox.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
        lines=new View(a){final Paint p=new Paint(3);@Override protected void onDraw(Canvas c){p.setColor(0x886B767D);p.setStrokeWidth(a.dp(1));for(float[] l:connectors)c.drawLine(l[0],l[1],l[2],l[3],p);}};
        mapBox.addView(lines,new FrameLayout.LayoutParams(-1,-1));
        top=a.column();top.setPadding(a.dp(16),a.dp(8),a.dp(16),0);
        LinearLayout brand=a.row();brand.setPadding(a.dp(4),a.dp(4),a.dp(12),a.dp(4));brand.setBackground(a.shape(0xF2FFFFFF,14));
        ImageView brandIcon=a.brandLogo();brand.addView(brandIcon,new LinearLayout.LayoutParams(a.dp(34),a.dp(34)));
        TextView brandText=a.text("찾아줘",20,UiActivity.INK,true);brandText.setPadding(a.dp(8),0,0,0);brand.addView(brandText);
        LinearLayout masthead=a.row();masthead.addView(brand,new LinearLayout.LayoutParams(-2,a.dp(48)));
        shuttleIndicator=a.text("셔틀 확인 중",12,UiActivity.BLUE,true);shuttleIndicator.setGravity(Gravity.CENTER);shuttleIndicator.setPadding(a.dp(10),0,a.dp(10),0);shuttleIndicator.setMaxLines(2);shuttleIndicator.setBackground(a.shape(UiActivity.WHITE,16));a.leadingIcon(shuttleIndicator,R.drawable.ic_bus_front,16,UiActivity.BLUE);
        shuttleIndicator.setFocusable(true);shuttleIndicator.setOnClickListener(v->chooseFilter(4));
        masthead.addView(new View(a),new LinearLayout.LayoutParams(0,1,1));
        boolean compactHeader=a.getResources().getConfiguration().screenWidthDp<360;
        treasureCount=a.text("0/9",13,UiActivity.TEAL,true);treasureCount.setGravity(Gravity.CENTER);treasureCount.setPadding(a.dp(8),0,a.dp(8),0);
        a.leadingIcon(treasureCount,R.drawable.ic_package,17,UiActivity.TEAL);treasureCount.setCompoundDrawablePadding(a.dp(4));treasureCount.setSingleLine(true);
        treasureCount.setBackground(a.shape(UiActivity.WHITE,12));treasureCount.setFocusable(true);treasureCount.setOnClickListener(v->openDex());
        masthead.addView(treasureCount,new LinearLayout.LayoutParams(-2,a.dp(48)));
        Button plan=a.largeText()?a.iconButton(R.drawable.ic_route,"건물 간 길찾기",UiActivity.TEAL,()->DirectionsPlannerActivity.open(a,null))
            :a.button("길찾기",UiActivity.WHITE,UiActivity.TEAL,()->DirectionsPlannerActivity.open(a,null));
        if(a.largeText())plan.setBackground(a.shape(UiActivity.WHITE,12));
        else{plan.setTextSize(compactHeader?13:15);plan.setContentDescription("건물 간 길찾기");plan.setPadding(a.dp(9),0,a.dp(9),0);a.leadingIcon(plan,R.drawable.ic_route,18,UiActivity.TEAL);plan.setCompoundDrawablePadding(a.dp(4));plan.setSingleLine(true);}
        LinearLayout.LayoutParams planParams=new LinearLayout.LayoutParams(a.largeText()?a.dp(48):-2,a.dp(48));planParams.leftMargin=a.dp(8);masthead.addView(plan,planParams);
        top.addView(masthead,new LinearLayout.LayoutParams(-1,-2));a.gap(top,8);
        search=a.clearableSearch(top,compactHeader||a.largeText()?"건물·시설 검색":"건물·카페·스터디룸 검색",UiActivity.WHITE);
        results=a.column();results.setBackground(a.shape(UiActivity.WHITE,16));ScrollView resultScroll=a.scroll(results);top.addView(resultScroll,new LinearLayout.LayoutParams(-1,0));
        filters=a.column();
        search.addTextChangedListener(QuestScreen.watch(()->{query=search.getText().toString();results.removeAllViews();
            List<JSONObject> matches=a.campus.catalog.searchBuildings(query);List<PlaceDirectory.Amenity> facilities=directory.search(query);
            if(!query.trim().isEmpty()){
                if(StudyRoomSources.matches(query))a.groupRow(results,"스터디룸 예약 시간표",R.drawable.ic_clock,()->StudyRoomsActivity.open(a,null));
                a.note(results,"검색 결과 "+(matches.size()+facilities.size()+(StudyRoomSources.matches(query)?1:0))+"개 · 시설·건물 상세 보기");
                if(!facilities.isEmpty())a.note(results,"시설 "+facilities.size());
                for(PlaceDirectory.Amenity item:facilities){Button option=a.button(item.name()+"\n"+item.location(),UiActivity.WHITE,0xFF182A30,()->openAmenity(item));option.setTextSize(14);option.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);option.setPadding(a.dp(14),a.dp(10),a.dp(14),a.dp(10));option.setContentDescription(item.name()+", "+item.location());results.addView(option,new LinearLayout.LayoutParams(-1,-2));}
                if(!matches.isEmpty())a.note(results,"건물 "+matches.size());
                for(JSONObject b:matches){Button option=a.button(b.optString("name")+" · "+BuildingCatalog.numberLabel(b),UiActivity.WHITE,UiActivity.INK,()->selectBuilding(b,false));option.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);option.setTextSize(14);option.setMinimumHeight(a.dp(52));option.setPadding(a.dp(14),a.dp(8),a.dp(14),a.dp(8));results.addView(option,new LinearLayout.LayoutParams(-1,-2));}
                if(matches.isEmpty()&&facilities.isEmpty()&&!StudyRoomSources.matches(query))a.note(results,"일치하는 건물이나 장소가 없어요");
            }
            boolean visible=!query.trim().isEmpty();results.setVisibility(visible?View.VISIBLE:View.GONE);
            filters.setVisibility(visible?View.GONE:View.VISIBLE);
            resultScroll.getLayoutParams().height=visible?a.dp(Math.min(290,72+(facilities.size()+matches.size()+(StudyRoomSources.matches(query)?1:0))*(a.largeText()?92:63))):0;
            resultScroll.requestLayout();refreshMarkers();
        }));
        a.gap(top,8);top.addView(filters);FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);view.addView(top,tp);
        sheet=a.column();sheet.setPadding(a.dp(18),0,a.dp(18),a.dp(8));sheet.setBackground(a.shape(UiActivity.WHITE,24));sheet.setElevation(a.dp(8));
        view.addView(sheet,new FrameLayout.LayoutParams(-1,a.dp(94),Gravity.BOTTOM));
        locate=a.iconButton(R.drawable.ic_navigation,"내 위치로 이동",0xFF287AF0,this::locate);locate.setBackground(a.shape(UiActivity.WHITE,26));locate.setElevation(a.dp(5));locate.setPadding(a.dp(14),a.dp(14),a.dp(14),a.dp(14));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(a.dp(52),a.dp(52),Gravity.RIGHT|Gravity.BOTTOM);lp.setMargins(0,0,a.dp(16),a.dp(110));view.addView(locate,lp);
        zoomControls=a.column();zoomControls.setBackground(a.shape(UiActivity.WHITE,12));zoomControls.setElevation(a.dp(3));zoomControls.addView(a.iconButton(R.drawable.ic_plus,"지도 확대",UiActivity.TEAL,()->zoom(1)),new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));a.divider(zoomControls,UiActivity.LINE);zoomControls.addView(a.iconButton(R.drawable.ic_minus,"지도 축소",UiActivity.TEAL,()->zoom(-1)),new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));
        FrameLayout.LayoutParams zp=new FrameLayout.LayoutParams(a.dp(44),-2,Gravity.RIGHT|Gravity.BOTTOM);zp.setMargins(0,0,a.dp(16),a.dp(170));view.addView(zoomControls,zp);
        View.OnLayoutChangeListener layout=(v,left,upper,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
            if(left==oldLeft&&upper==oldTop&&right==oldRight&&bottom==oldBottom)return;
            view.post(this::positionControls);
        };view.addOnLayoutChangeListener(layout);top.addOnLayoutChangeListener(layout);
        // A card can change height without changing either the root or header bounds.
        // Reconcile after its real layout, not only the post made before that layout.
        sheet.addOnLayoutChangeListener((v,left,upper,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
            if(left==oldLeft&&upper==oldTop&&right==oldRight&&bottom==oldBottom)return;
            view.post(()->{positionControls();focusSelectedBuilding();});
        });
        renderFilters();renderSheet();
    }
    private int drawnFilter=-1;
    void renderFilters(){
        if(drawnFilter==filter)return;
        drawnFilter=filter;
        View previous=filters.getChildAt(0);
        int scrollX=previous instanceof LinearLayout?((LinearLayout)previous).getChildAt(0).getScrollX():0;
        filters.removeAllViews();
        HorizontalScrollView scroll=new HorizontalScrollView(a);
        scroll.setHorizontalScrollBarEnabled(false);scroll.setClipToPadding(false);
        LinearLayout row=a.row();row.setPadding(0,a.dp(2),0,a.dp(2));scroll.addView(row);
        String[] names={"전체","식당","편의시설","셔틀·버스","스터디룸","의뢰 지도"};
        int[] ids={0,3,5,4,-1,QUEST_FILTER};
        int[] symbols={0,R.drawable.ic_utensils,R.drawable.ic_shopping_bag,R.drawable.ic_bus_front,R.drawable.ic_clock,R.drawable.ic_zap};
        Button selectedButton=null;
        for(int i=0;i<names.length;i++){
            int index=ids[i];boolean on=index==filter;
            int color=on?UiActivity.TEAL:UiActivity.INK;
            Button button=a.button(names[i],on?0xFFE4F3F1:UiActivity.WHITE,color,()->{
                if(index<0)StudyRoomsActivity.open(a,null);else chooseFilter(index);
            });
            if(symbols[i]!=0)a.leadingIcon(button,symbols[i],15,on?UiActivity.TEAL:UiActivity.SUB);
            button.setTextSize(13);button.setSingleLine(true);button.setSelected(on);
            button.setPadding(a.dp(10),0,a.dp(10),0);button.setCompoundDrawablePadding(a.dp(5));button.setElevation(a.dp(1));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,a.dp(48));params.rightMargin=a.dp(6);row.addView(button,params);
            if(on)selectedButton=button;
        }
        LinearLayout bar=a.row();bar.addView(scroll,new LinearLayout.LayoutParams(0,-2,1));
        Button more=a.iconButton(R.drawable.ic_grid_2x2,"지도 빠른 메뉴",UiActivity.TEAL,this::quickMenu);
        more.setBackground(a.shape(UiActivity.WHITE,14));
        LinearLayout.LayoutParams moreParams=new LinearLayout.LayoutParams(a.dp(48),a.dp(48));moreParams.leftMargin=a.dp(6);
        bar.addView(more,moreParams);filters.addView(bar);
        Button selected=selectedButton;
        scroll.post(()->{
            int x=filter==0?0:scrollX;
            if(selected!=null){x=Math.min(x,selected.getLeft());x=Math.max(x,selected.getRight()-scroll.getWidth()+a.dp(6));}
            scroll.scrollTo(x,0);
        });
    }
    private void quickMenu(){
        LinearLayout menu=a.page();
        android.app.AlertDialog dialog=a.dialog("지도 빠른 메뉴",menu);
        a.groupRow(menu,"전체",R.drawable.ic_map,()->{dialog.dismiss();chooseFilter(0);});
        a.groupRow(menu,"식당",R.drawable.ic_utensils,()->{dialog.dismiss();chooseFilter(3);});
        a.groupRow(menu,"편의시설",R.drawable.ic_shopping_bag,()->{dialog.dismiss();chooseFilter(5);});
        a.groupRow(menu,"셔틀·버스",R.drawable.ic_bus_front,()->{dialog.dismiss();chooseFilter(4);});
        a.groupRow(menu,"스터디룸",R.drawable.ic_clock,()->{dialog.dismiss();StudyRoomsActivity.open(a,null);});
        a.groupRow(menu,"의뢰 지도",R.drawable.ic_zap,()->{dialog.dismiss();chooseFilter(QUEST_FILTER);});
        dialog.show();
    }
    boolean dismissSearch(){
        if(search.length()==0)return false;
        search.setText("");search.clearFocus();return true;
    }
    void chooseFilter(int index){
        filter=index==5&&filter==5?0:index;index=filter;amenityKind=null;lostOnly=false;selected=null;selectedId="";selectedKind=index==5?"amenities":index==4?"buses":index==QUEST_FILTER?"quests":"";detent=index==5||index==4?1:0;
        shuttleText=null;renderSheet();refreshMarkers();restartShuttle();shuttleSummary();
        if(index==4&&map!=null&&map.getZoomLevel()<BUS_ZOOM)map.moveCamera(CameraUpdateFactory.zoomTo(BUS_ZOOM));
        if(index==QUEST_FILTER&&a.quests!=null)a.quests.refresh(false);
    }
    void showShuttleRoute(){
        view.post(()->{
            if(map==null||tracker==null||filter!=4)return;positionControls();List<LatLng> stops=new ArrayList<>();
            for(int i=0;i<tracker.stops.length();i++){JSONArray point=tracker.stops.optJSONObject(i).optJSONArray("geo");stops.add(LatLng.from(point.optDouble(0),point.optDouble(1)));}
            map.moveCamera(CameraUpdateFactory.fitMapPoints(stops.toArray(new LatLng[0]),a.dp(36)));
        });
    }
    void ensureMap(){
        if(loadedMap)return;loadedMap=true;if(BuildConfig.KAKAO_NATIVE_KEY.isEmpty()){fallback();return;}final int attempt=++mapGeneration;
        mapView.start(new MapLifeCycleCallback(){
            public void onMapDestroy(){if(attempt!=mapGeneration)return;map=null;layer=null;vehicleLayer=null;clearTransitLabels();treasureLayer=null;foxes.clear();markers.clear();vehicles.clear();vehiclePoints.clear();}
            public void onMapError(Exception e){android.util.Log.w("CampusMap","Map initialization failed",e);a.runOnUiThread(()->{if(attempt==mapGeneration&&!a.isDestroyed())fallback();});}
        },new KakaoMapReadyCallback(){
            public void onMapReady(KakaoMap ready){if(attempt!=mapGeneration||a.isDestroyed())return;map=ready;
                // Kakao reserves 0..999 for basemap rendering. Custom markers must stay
                // above those tiles, including after tiles arrive and after resume.
                layer=map.getLabelManager().addLayer(LabelLayerOptions.from("campus").setCompetitionType(CompetitionType.None).setZOrder(11000));
                treasureLayer=map.getLabelManager().addLayer(LabelLayerOptions.from("treasures").setCompetitionType(CompetitionType.None).setZOrder(12000));
                vehicleLayer=map.getLabelManager().addLayer(LabelLayerOptions.from("shuttle-vehicles").setCompetitionType(CompetitionType.None).setZOrder(13000));
                cityBusLayer=map.getLabelManager().addLayer(LabelLayerOptions.from("city-bus-vehicles").setCompetitionType(CompetitionType.None).setZOrder(13100));
                cityBusNumberLayer=map.getLabelManager().addLayer(LabelLayerOptions.from("city-bus-numbers").setCompetitionType(CompetitionType.None).setZOrder(13101));
                cityBusNumberLayer.setVisible(false);
                map.setOnLabelClickListener((m,l,label)->{Object tag=label.getTag();if(tag instanceof String)a.runOnUiThread(()->{lastMapItemTapAt=SystemClock.elapsedRealtime();select((String)tag);});return true;});
                map.setPoiClickable(true);
                map.setOnPoiClickListener((m,position,name,id)->a.runOnUiThread(()->{
                    JSONObject building=a.campus.catalog.nearest(position.latitude,position.longitude,45);
                    if(building!=null){lastMapItemTapAt=SystemClock.elapsedRealtime();selectBuilding(building,true);}
                }));
                // Resolve offline buildings for the entire viewport, including map
                // surfaces that do not produce a terrain/POI-specific click.
                map.setOnViewportClickListener((m,position,point)->clock.post(()->selectMapContent(position)));
                // Padding changes are asynchronous in the SDK. Focus against the applied
                // viewport, rather than the old viewport from before a card/keyboard resize.
                map.setOnPaddingChangeListener(m->view.post(()->{
                    if(map!=m||!active)return;
                    // An older acknowledgement can arrive after a newer card resize.
                    // Reconcile with current geometry before considering focus settled.
                    positionControls();focusSelectedBuilding();
                }));
                // A cold start or display resize can deliver the native viewport after
                // the first padding request. Retry against that confirmed viewport.
                map.setOnViewportChangeListener((m,bounds)->view.post(()->{
                    if(map!=m)return;positionControls();focusSelectedBuilding();
                }));
                map.setOnCameraMoveStartListener((m,g)->moving=true);
                map.setOnCameraMoveEndListener((m,p,g)->a.runOnUiThread(()->{moving=false;refreshMarkers();}));
                a.runOnUiThread(()->{if(attempt!=mapGeneration||a.isDestroyed())return;mapView.setContentDescription("서울대 캠퍼스 지도");clearFallback();zoomControls.setVisibility(View.VISIBLE);locate.setVisibility(View.VISIBLE);refreshMarkers();updateUser();positionControls();if("quest".equals(selectedKind)&&selected!=null)focus(selected.optDouble("latitude"),selected.optDouble("longitude"));});
            }
            public LatLng getPosition(){return LatLng.from(37.4600,126.9520);}
            public int getZoomLevel(){return 15;}
        });
        mapView.setFinishManually(true);
    }
    void clearFallback(){if(fallbackView!=null){mapBox.removeView(fallbackView);fallbackView=null;}}
    void retryMap(){
        clearTransitLabels();
        ++mapGeneration;loadedMap=false;map=null;layer=null;vehicleLayer=null;user=null;moving=false;mapTopInset=-1;mapBottomInset=-1;
        markers.clear();vehicles.clear();vehiclePoints.clear();markerSizes.clear();connectors.clear();lines.invalidate();
        MapView previous=mapView;previous.finish();mapBox.removeView(previous);
        mapView=new MapView(a);mapBox.addView(mapView,0,new FrameLayout.LayoutParams(-1,-1));
        clearFallback();
        LinearLayout loading=a.page();a.note(loading,"지도를 다시 연결하고 있어요…");fallbackView=loading;
        FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(-1,-1);fp.topMargin=a.dp(170);fp.bottomMargin=a.dp(100);mapBox.addView(fallbackView,fp);
        ensureMap();if(active)mapView.resume();
    }
    private void clearTransitLabels(){
        cityBusLayer=null;cityBusNumberLayer=null;cityBusLabels.clear();cityBusNumbers.clear();cityBusPoints.clear();cityBusHeadings.clear();
    }
    void fallback(){
        clearFallback();zoomControls.setVisibility(View.GONE);locate.setVisibility(View.GONE);
        LinearLayout c=a.page();a.note(c,"현재 지도 연결에 문제가 있어요. 다시 시도하거나 아래 장소 목록을 이용해주세요.");
        a.action(c,"지도 다시 불러오기",this::retryMap);
        for(AppData.Place p:a.dining.places)a.action(c,p.name,()->a.restaurants().detail(p));
        a.action(c,"캠퍼스 편의시설",()->chooseFilter(5));a.action(c,"교내 카페",()->BuildingActivity.cafes(a));for(JSONObject b:a.campus.catalog.all())a.action(c,BuildingCatalog.title(b),()->selectBuilding(b,true));
        FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(-1,-1);fp.topMargin=a.dp(170);fp.bottomMargin=a.dp(100);fallbackView=a.scroll(c);mapBox.addView(fallbackView,fp);
    }
    void drawIcon(Canvas c,int resource,int color,float x,float y,float size){
        android.graphics.drawable.Drawable d=a.getDrawable(resource).mutate();d.setTint(color);d.setBounds((int)x,(int)y,(int)(x+size),(int)(y+size));d.draw(c);
    }
    Bitmap vehicleIcon(boolean city){
        String key=city?"green-vehicle":"campus-vehicle";
        if(icons.containsKey(key))return icons.get(key);
        int width=a.dp(18),height=a.dp(27);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);Paint paint=new Paint(3);
        try(java.io.InputStream stream=a.getAssets().open("media/CampusShuttle.png")){
            Bitmap original=BitmapFactory.decodeStream(stream);
            if(original==null)throw new java.io.IOException("Vehicle artwork unavailable");
            if(city)paint.setColorFilter(new LightingColorFilter(CityBusFeed.GREEN,0));
            canvas.drawBitmap(original,null,new Rect(0,0,width,height),paint);
            original.recycle();
        }catch(java.io.IOException ignored){drawIcon(canvas,R.drawable.ic_bus_front,city?CityBusFeed.GREEN:UiActivity.BLUE,0,a.dp(4),width);}
        icons.put(key,bitmap);return bitmap;
    }
    Bitmap cityBusNumber(String number){
        String key="citybus:"+number;if(icons.containsKey(key))return icons.get(key);
        Paint p=new Paint(3);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(a.dp(11));
        int width=(int)Math.ceil(p.measureText(number))+a.dp(12),height=a.dp(32),top=a.dp(15);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bitmap);
        p.setColor(UiActivity.WHITE);c.drawRoundRect(0,top,width,height,a.dp(9),a.dp(9),p);
        p.setColor(CityBusFeed.GREEN);float border=a.dp(1);c.drawRoundRect(border,top+border,width-border,height-border,a.dp(8),a.dp(8),p);
        p.setColor(UiActivity.WHITE);p.setTextAlign(Paint.Align.CENTER);c.drawText(number,width/2f,(top+height)/2f-(p.ascent()+p.descent())/2,p);
        icons.put(key,bitmap);return bitmap;
    }
    Bitmap buildingIcon(){
        String key="building";if(icons.containsKey(key))return icons.get(key);
        Bitmap image=Bitmap.createBitmap(a.dp(36),a.dp(44),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(image);Paint p=new Paint(3);
        p.setColor(UiActivity.TEAL);c.drawCircle(a.dp(18),a.dp(18),a.dp(17),p);Path tip=new Path();tip.moveTo(a.dp(10),a.dp(30));tip.lineTo(a.dp(26),a.dp(30));tip.lineTo(a.dp(18),a.dp(43));tip.close();c.drawPath(tip,p);
        drawIcon(c,R.drawable.ic_map_pin,UiActivity.WHITE,a.dp(8),a.dp(7),a.dp(20));icons.put(key,image);return image;
    }
    Bitmap placePin(int resource,String name,int color){
        String key="place:"+resource+name;if(icons.containsKey(key))return icons.get(key);Paint p=new Paint(3);p.setTextSize(a.dp(11));p.setTypeface(Typeface.DEFAULT_BOLD);int w=a.dp(30);if(!name.isEmpty())w=Math.max(w,(int)p.measureText(name)+a.dp(14));int h=a.dp(name.isEmpty()?32:54);Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        Bitmap asset=BitmapFactory.decodeResource(a.getResources(),resource);c.drawBitmap(asset,null,new RectF((w-a.dp(26))/2f,0,(w+a.dp(26))/2f,a.dp(32)),p);
        if(!name.isEmpty()){p.setColor(UiActivity.WHITE);c.drawRoundRect(1,a.dp(34),w-1,h-a.dp(2),a.dp(9),a.dp(9),p);p.setColor((color&0xFFFFFF)|0x80000000);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(a.dp(1));c.drawRoundRect(1,a.dp(34),w-1,h-a.dp(2),a.dp(9),a.dp(9),p);p.setStyle(Paint.Style.FILL);p.setColor(0xFF1B2328);p.setTextAlign(Paint.Align.CENTER);c.drawText(name,w/2f,a.dp(43)-(p.ascent()+p.descent())/2,p);}icons.put(key,b);return b;
    }
    Bitmap questPin(JSONObject q,int count,int zoom,boolean selected){
        int level=selected?18:zoom;String key="quest:"+q.optString("id")+":"+count+":"+level+":"+selected;if(icons.containsKey(key))return icons.get(key);
        int width=count>1?44:level<=14?32:level<=16?44:level==17?106:144,height=count>1?44:level<=14?32:level<=16?52:level==17?48:66;
        Bitmap b=Bitmap.createBitmap(a.dp(width),a.dp(height),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(a.dp(100)/100f,a.dp(100)/100f);Paint p=new Paint(3);int color=QuestScreen.accent(q);p.setTypeface(Typeface.DEFAULT_BOLD);
        if(count>1){p.setColor(0xFFE4F3F1);c.drawCircle(22,22,16,p);p.setColor(0x400F7F74);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);c.drawCircle(22,22,16,p);p.setStyle(Paint.Style.FILL);p.setColor(UiActivity.TEAL);p.setTextSize(14);p.setTextAlign(Paint.Align.CENTER);c.drawText(""+count,22,22-(p.ascent()+p.descent())/2,p);}
        else if(level<=16){float r=level<=14?12:17,cx=width/2f,cy=level<=14?16:22;p.setColor(color);c.drawCircle(cx,cy,r,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(level<=14?2:3);p.setColor(UiActivity.WHITE);c.drawCircle(cx,cy,r,p);p.setStyle(Paint.Style.FILL);drawIcon(c,QuestScreen.symbol(q),UiActivity.WHITE,cx-(level<=14?6:8.5f),cy-(level<=14?6:8.5f),level<=14?12:17);
            if(level>14){p.setColor(color);Path tip=new Path();tip.moveTo(cx-5,39);tip.lineTo(cx+5,39);tip.lineTo(cx,47);tip.close();c.drawPath(tip,p);}}
        else{float left=5,top=6,right=width-5,bottom=height-16;p.setColor(selected?color:UiActivity.WHITE);c.drawRoundRect(left,top,right,bottom,12,12,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(color);c.drawRoundRect(left,top,right,bottom,12,12,p);p.setStyle(Paint.Style.FILL);int fg=selected?UiActivity.WHITE:color;drawIcon(c,QuestScreen.symbol(q),fg,14,(top+bottom)/2-8,16);p.setColor(fg);p.setTextAlign(Paint.Align.LEFT);
            if(level>=18){p.setTextSize(10);String name=q.optString("place");while(p.measureText(name)>width-53&&name.length()>1)name=name.substring(0,name.length()-1);c.drawText(name,37,22,p);p.setTextSize(12);c.drawText(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),37,39,p);}else{p.setTextSize(12);c.drawText(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),36,25,p);}p.setColor(color);Path tip=new Path();tip.moveTo(width/2f-5,bottom);tip.lineTo(width/2f+5,bottom);tip.lineTo(width/2f,bottom+8);tip.close();c.drawPath(tip,p);}
        icons.put(key,b);return b;
    }
    Bitmap dot(int color){String key="dot:"+color;if(icons.containsKey(key))return icons.get(key);Bitmap b=Bitmap.createBitmap(a.dp(31),a.dp(31),Bitmap.Config.ARGB_8888);Paint p=new Paint(3);p.setColor(color);new Canvas(b).drawCircle(a.dp(15.5f),a.dp(15.5f),a.dp(5.5f),p);icons.put(key,b);return b;}
    Label marker(String id,double lat,double lng,Bitmap bitmap,float anchor){return marker(id,lat,lng,bitmap,.5f,anchor);}
    Label marker(String id,double lat,double lng,Bitmap bitmap,float anchorX,float anchor){
        Label label=layer.addLabel(LabelOptions.from(id,LatLng.from(lat,lng)).setStyles(LabelStyle.from(bitmap).setApplyDpScale(false).setAnchorPoint(anchorX,anchor)).setTag(id).setClickable(true).setRank(id.equals(selectedId)?10000:100));
        markers.put(id,label);markerSizes.put(id,new float[]{bitmap.getWidth(),bitmap.getHeight(),anchor});return label;
    }
    void refreshMarkers(){
        renderFilters();if(map==null||layer==null)return;
        for(Label label:markers.values())label.remove();markers.clear();markerSizes.clear();records.clear();questGroups.clear();
        if(!lostOnly&&(filter==0||filter==3)&&map.getZoomLevel()>=14)for(AppData.Place p:a.dining.places){Bitmap b=placePin(R.drawable.pin_food,p.name,UiActivity.BERRY);marker("food:"+p.id,p.lat,p.lng,b,a.dp(30)/(float)b.getHeight());}
        if(!lostOnly&&(filter==0||filter==4)&&tracker!=null)for(int i=0;i<tracker.stops.length();i++){
            JSONObject s=tracker.stops.optJSONObject(i);JSONArray geo=s.optJSONArray("geo");marker("stop:"+i,geo.optDouble(0),geo.optDouble(1),placePin(R.drawable.pin_stop,"",UiActivity.BLUE),.925f);records.put("stop:"+i,s);
        }
        if(selectedKind.equals("building")&&selected!=null)marker("building:"+selected.optString("id"),selected.optDouble("latitude"),selected.optDouble("longitude"),buildingIcon(),.98f);
        if(filter==5&&map.getZoomLevel()>=14){Map<String,List<PlaceDirectory.Amenity>> groups=new LinkedHashMap<>();for(PlaceDirectory.Amenity item:directory.browse(amenityKind))groups.computeIfAbsent(item.building.optString("id"),key->new ArrayList<>()).add(item);for(List<PlaceDirectory.Amenity> group:groups.values()){PlaceDirectory.Amenity first=group.get(0);JSONObject b=first.building;String caption=map.getZoomLevel()>=17?(group.size()==1?first.name():b.optString("name")):"";Bitmap pin=amenityIcon(first.kind(),group.size(),caption);marker("amenity:"+b.optString("id"),b.optDouble("latitude"),b.optDouble("longitude"),pin,a.dp(25)/(float)pin.getWidth(),.5f);}}
        if(filter==QUEST_FILTER)refreshQuestMarkers();
        refreshTreasures();
        layoutMarkers();
    }
    private void refreshQuestMarkers(){
        int zoom=map.getZoomLevel();
        List<JSONObject> visible=new ArrayList<>();
        for(JSONObject quest:a.campus.quests.quests){
            if(QuestStore.valid(quest)&&quest.optString("status").matches("open|assigned"))visible.add(quest);
        }
        if("quest".equals(selectedKind)&&QuestStore.valid(selected)){
            String id=selected.optString("id");
            visible.removeIf(row->id.equals(row.optString("id")));
            addQuestMarker(Collections.singletonList(selected),zoom,true);
        }
        for(List<JSONObject> group:QuestStore.groups(visible,zoom))addQuestMarker(group,zoom,false);
    }
    private void addQuestMarker(List<JSONObject> group,int zoom,boolean focused){
        JSONObject first=group.get(0);
        String id="quest:"+first.optString("id")+"-";
        questGroups.put(id,group);
        double latitude=0,longitude=0;
        for(JSONObject quest:group){latitude+=quest.optDouble("latitude");longitude+=quest.optDouble("longitude");}
        Bitmap pin=questPin(first,group.size(),zoom,focused);
        marker(id,latitude/group.size(),longitude/group.size(),pin,group.size()>1||!focused&&zoom<=14?.5f:.86f);
    }
    void questFeedChanged(){
        if(filter!=QUEST_FILTER)return;
        if("quest".equals(selectedKind)&&selected!=null){
            JSONObject current=a.campus.quests.find(selected.optString("id"));
            if(current!=null)selected=current;
        }
        renderSheet();refreshMarkers();
    }
    void addRecords(JSONArray rows,String prefix,int color,String symbol){
        for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);String id=prefix+row.optString("id");records.put(id,row);
            marker(id,row.optDouble("latitude"),row.optDouble("longitude"),dot(color),.5f);
        }
    }
    void layoutMarkers(){
        if(map==null||view.getWidth()==0)return;List<MapMarkerLayout.Marker> quests=new ArrayList<>();List<MapMarkerLayout.Rect> obstacles=new ArrayList<>();
        float density=a.getResources().getDisplayMetrics().density;
        for(Map.Entry<String,Label> entry:markers.entrySet()){
            String id=entry.getKey();Point p=map.toScreenPoint(entry.getValue().getPosition());if(p==null)continue;float[] size=markerSizes.get(id);
            MapMarkerLayout.Rect r=new MapMarkerLayout.Rect((p.x-size[0]/2)/density,(p.y-size[1]*size[2])/density,size[0]/density,size[1]/density);
            if(id.startsWith("quest:"))quests.add(new MapMarkerLayout.Marker(id,r,id.equals(selectedId)?1:0));
            // iOS avoids restaurant footprints only, with the midpoint of the plain 32pt pin.
            else if(id.startsWith("food:"))obstacles.add(new MapMarkerLayout.Rect(r.x,p.y/density-16,r.w,r.h));
        }
        Map<String,double[]> offsets=MapMarkerLayout.place(quests,obstacles,new MapMarkerLayout.Rect(0,0,view.getWidth()/density,view.getHeight()/density),8);
        connectors.clear();
        for(Map.Entry<String,double[]> entry:offsets.entrySet()){
            Label label=markers.get(entry.getKey());double[] off=entry.getValue();float dx=(float)(off[0]*density),dy=(float)(off[1]*density);label.changePixelOffset(dx,dy);
            if(Math.hypot(off[0],off[1])>1){Point p=map.toScreenPoint(label.getPosition());connectors.add(new float[]{p.x,p.y,p.x+dx,p.y+dy});}
        }lines.invalidate();
    }
    void refreshTreasures(){if(treasureLayer==null)return;Set<String> ids=new HashSet<>();for(JSONObject t:treasures.nearby(location)){String id=t.optString("id");ids.add(id);if(!foxes.containsKey(id))foxes.put(id,treasureLayer.addLabel(LabelOptions.from("treasure:"+id,LatLng.from(t.optDouble("latitude"),t.optDouble("longitude"))).setStyles(LabelStyle.from(foxIcon()).setApplyDpScale(false).setAnchorPoint(.5f,.9f)).setRank(600).setTag("treasure:"+id).setClickable(true)));}for(String id:new ArrayList<>(foxes.keySet()))if(!ids.contains(id))foxes.remove(id).remove();}
    void openDex(){Intent intent=new Intent(a,TreasureActivity.class);if(location!=null){intent.putExtra("latitude",location.getLatitude());intent.putExtra("longitude",location.getLongitude());}a.startActivity(intent);}
    void openAmenity(PlaceDirectory.Amenity item){focusBuilding(item.building,true);BuildingActivity.open(a,item.building,item.kind(),item.id());}
    Bitmap amenityIcon(String kind,int count,String caption){String key="amenity:"+kind+":"+count+":"+caption;Bitmap cached=icons.get(key);if(cached!=null)return cached;Paint p=new Paint(3);p.setTextSize(a.dp(12));p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));String label=caption;while(p.measureText(label)>a.dp(140)&&label.length()>1)label=label.substring(0,label.length()-1);int width=a.dp(caption.isEmpty()?50:59)+(int)(caption.isEmpty()?0:p.measureText(label)),height=a.dp(50);Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(image);p.setColor(UiActivity.WHITE);c.drawRoundRect(a.dp(5),a.dp(5),width-a.dp(5),height-a.dp(5),a.dp(20),a.dp(20),p);p.setColor(AmenityStyle.color(kind));c.drawCircle(a.dp(25),a.dp(25),a.dp(17),p);drawIcon(c,AmenityStyle.icon(kind),UiActivity.WHITE,a.dp(16),a.dp(16),a.dp(18));if(!label.isEmpty()){p.setColor(UiActivity.INK);c.drawText(label,a.dp(48),a.dp(29),p);}if(count>1){p.setColor(UiActivity.WHITE);c.drawCircle(a.dp(41),a.dp(10),a.dp(9),p);p.setColor(AmenityStyle.color(kind));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(a.dp(10));c.drawText(String.valueOf(count),a.dp(41),a.dp(13.5f),p);}icons.put(key,image);return image;}

    Bitmap foxIcon(){Bitmap cached=icons.get("treasure-fox");if(cached!=null)return cached;Bitmap image=Bitmap.createBitmap(a.dp(64),a.dp(76),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(image);Bitmap art=AssetImages.bitmap(a,"ARFox",a.dp(80));if(art!=null)c.drawBitmap(art,null,new RectF(a.dp(5),0,a.dp(59),a.dp(63)),new Paint(3));Paint p=new Paint(3);p.setColor(0xFF00866B);c.drawOval(a.dp(8),a.dp(64),a.dp(56),a.dp(72),p);icons.put("treasure-fox",image);return image;}
    void select(String id){
        if(id.startsWith("treasure:")){JSONObject treasure=treasures.find(id.substring(9));if(treasure!=null&&treasures.nearby(location).contains(treasure)){Intent intent=new Intent(a,TreasureActivity.class).putExtra("treasure",treasure.optString("id")).putExtra("latitude",location.getLatitude()).putExtra("longitude",location.getLongitude());a.startActivity(intent);}return;}
        if(id.startsWith("amenity:")){JSONObject b=a.campus.catalog.find(id.substring(8));selectBuilding(b,true);return;}
        if(id.startsWith("building:")){JSONObject b=a.campus.catalog.find(id.substring(9));if(b!=null)selectBuilding(b,true);return;}
        selectedId=id;food=null;
        if(id.startsWith("citybus:")){selected=null;selectedKind="citybus";detent=1;renderSheet();return;}
        if(id.startsWith("bus:")){selected=null;selectedKind="stop";detent=1;renderSheet();return;}
        if(id.startsWith("quest:")){
            List<JSONObject> group=questGroups.get(id);if(group==null)return;
            if(group.size()>1){if(map.getZoomLevel()<21){double lat=0,lng=0;for(JSONObject q:group){lat+=q.optDouble("latitude");lng+=q.optDouble("longitude");}map.moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(lat/group.size(),lng/group.size()),map.getZoomLevel()+1));return;}
                String[] titles=new String[group.size()];for(int i=0;i<titles.length;i++)titles[i]=group.get(i).optString("title");
                new AlertDialog.Builder(a).setTitle("이 장소의 퀘스트 "+group.size()+"개").setItems(titles,(d,index)->questPreview(group.get(index))).show();return;
            }questPreview(group.get(0));return;
        }
        if(id.startsWith("food:")){food=a.dining.place(id.substring(5));selectedKind="food";selected=null;}
        else {selected=records.get(id);selectedKind=id.startsWith("stop:")?"stop":"lost";}
        detent=1;renderSheet();refreshMarkers();
    }
    void selectBuilding(JSONObject building,boolean preserveFilter){if(building==null)return;focusBuilding(building,preserveFilter);BuildingActivity.open(a,building);}
    private void focusBuilding(JSONObject building,boolean preserveFilter){
        if(building==null)return;pendingFocus=false;selected=building;food=null;selectedKind="building";selectedId="building:"+building.optString("id");detent=1;
        if(!preserveFilter){filter=0;lostOnly=false;}
        search.setText("");search.clearFocus();((android.view.inputmethod.InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);
        renderSheet();refreshMarkers();restartShuttle();view.post(this::focusSelectedBuilding);
    }
    private void focusSelectedBuilding(){if(active&&map!=null&&selectedKind.equals("building")&&selected!=null&&map.getPadding().getTop()==mapTopInset&&map.getPadding().getBottom()==mapBottomInset)map.moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(selected.optDouble("latitude"),selected.optDouble("longitude")),Math.max(17,map.getZoomLevel())),CameraAnimation.from(300));}
    private final Runnable settlePadding=new Runnable(){public void run(){
        if(!active||map==null||mapTopInset<0||mapBottomInset<0)return;
        Padding applied=map.getPadding();
        if(applied.getTop()==mapTopInset&&applied.getBottom()==mapBottomInset){focusSelectedBuilding();return;}
        // The SDK can ignore a request during a native viewport/lifecycle change.
        // Retry only the latest geometry, with a finite budget and no camera motion
        // until the SDK confirms it. stop() cancels this alongside other map work.
        if(paddingRetries++>=12)return;
        map.setPadding(0,mapTopInset,0,mapBottomInset);clock.postDelayed(this,250);
    }};
    private void selectMapContent(LatLng coordinate){
        if(!active||map==null||SystemClock.elapsedRealtime()-lastMapItemTapAt<250)return;
        if(coordinate==null)return;Point point=map.toScreenPoint(coordinate);if(point==null)return;
        // Project the touch and catalog through the same SDK camera/pixel space.
        float density=a.getResources().getDisplayMetrics().density;List<BuildingHitTest.Target> targets=new ArrayList<>();
        for(int i=0;i<a.campus.buildings.length();i++){
            JSONObject b=a.campus.buildings.optJSONObject(i);Point p=map.toScreenPoint(LatLng.from(b.optDouble("latitude"),b.optDouble("longitude")));
            if(p!=null)targets.add(new BuildingHitTest.Target(b.optString("id"),b.optDouble("latitude"),b.optDouble("longitude"),p.x/density,p.y/density));
        }
        String id=BuildingHitTest.select(point.x/density,point.y/density,coordinate.latitude,coordinate.longitude,map.getZoomLevel(),targets);
        if(id!=null){lastMapItemTapAt=SystemClock.elapsedRealtime();selectBuilding(a.campus.catalog.find(id),true);}
        else{selected=null;food=null;selectedKind=filter==QUEST_FILTER?"quests":"";selectedId="";detent=0;renderSheet();refreshMarkers();}
    }
    void showQuestOnMap(JSONObject quest){
        if(!a.tab.equals("home"))a.showTab("home");
        if(filter!=QUEST_FILTER)chooseFilter(QUEST_FILTER);
        questPreview(quest);
        search.setText("");search.clearFocus();
        focus(quest.optDouble("latitude"),quest.optDouble("longitude"));
    }
    boolean canVisit(JSONObject quest){
        if(location==null||!location.hasAccuracy()||location.getAccuracy()>50)return false;
        long age=SystemClock.elapsedRealtimeNanos()-location.getElapsedRealtimeNanos();
        return age>=0&&age<=30_000_000_000L&&TreasureStore.nearby(quest,location.getLatitude(),location.getLongitude());
    }
    void questPreview(JSONObject q){selected=q;selectedKind="quest";selectedId="quest:"+q.optString("id")+"-";detent=1;renderSheet();refreshMarkers();}
    void showFood(AppData.Place place){food=place;selected=null;selectedKind="food";selectedId="food:"+place.id;filter=0;lostOnly=false;detent=1;focus(place.lat,place.lng);renderSheet();refreshMarkers();}
    void renderSheet(){
        shuttleText=null;cityBusText=null;cityRouteStatus.clear();sheet.removeAllViews();sheet.setPadding(a.dp(18),0,a.dp(18),a.dp(8));
        FrameLayout.LayoutParams sp=(FrameLayout.LayoutParams)sheet.getLayoutParams();sp.setMargins(0,0,0,0);
        if(selectedKind.equals("citybus")){renderCityBusCard(sp);return;}
        boolean preview=selectedKind.equals("quest")&&selected!=null;
        if(preview){
            sheet.setPadding(a.dp(16),a.dp(12),a.dp(16),a.dp(12));sp.setMargins(a.dp(12),0,a.dp(12),a.dp(12));sp.height=-2;sheet.setLayoutParams(sp);sheet.setVisibility(View.VISIBLE);
            int color=QuestScreen.accent(selected);LinearLayout row=a.row();ImageView icon=a.image(QuestScreen.symbol(selected),22,color);icon.setBackground(a.shape((color&0xFFFFFF)|0x19000000,12));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(40),a.dp(40));ip.rightMargin=a.dp(10);row.addView(icon,ip);
            LinearLayout names=a.column();TextView title=a.text(selected.optString("title"),15,UiActivity.INK,true);title.setMaxLines(2);names.addView(title);a.gap(names,4);names.addView(a.text(QuestStore.locationLabel(selected,"place"),12,UiActivity.SUB,false));row.addView(names,new LinearLayout.LayoutParams(0,-2,1));row.addView(a.iconButton(R.drawable.ic_x,"퀘스트 미리보기 닫기",UiActivity.SUB,this::closeSheet),new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));sheet.addView(row);a.gap(sheet,12);
            JSONObject quest=selected;
            LinearLayout footer=a.row();footer.addView(a.text(String.format(Locale.KOREA,"%,d원",quest.optInt("reward")),20,color,true),new LinearLayout.LayoutParams(0,-2,1));Button detail=a.button("의뢰 상세",UiActivity.TEAL,UiActivity.WHITE,()->a.quests.detail(quest));footer.addView(detail,new LinearLayout.LayoutParams(-2,a.dp(48)));sheet.addView(footer);
            if(QuestStore.canSubmit(quest))a.groupRow(sheet,"AR로 현장 확인",R.drawable.ic_package,()->{
                if(!a.quests.beginVisit(quest))a.toast("정확한 위치를 허용한 뒤 의뢰 장소 50m 안에서 다시 눌러 주세요.");
            });
            view.post(this::positionControls);return;
        }
        if(selectedKind.equals("quests")){
            sheet.setPadding(a.dp(16),a.dp(8),a.dp(16),a.dp(8));sp.height=-2;
            sheet.setLayoutParams(sp);sheet.setVisibility(View.VISIBLE);
            a.groupRow(sheet,"캠퍼스 퀘스트 목록",R.drawable.ic_zap,()->a.showTab("quests"));
            if(a.quests!=null)a.note(sheet,a.quests.mapStatus());
            view.post(this::positionControls);return;
        }
        if(selectedKind.isEmpty()||selectedKind.equals("building")){sheet.setVisibility(View.GONE);sp.height=0;sheet.setLayoutParams(sp);view.post(this::positionControls);return;}
        sheet.setVisibility(View.VISIBLE);
        FrameLayout grip=new FrameLayout(a);View pill=new View(a);pill.setBackground(a.shape(0xFFD4D9DC,2));grip.addView(pill,new FrameLayout.LayoutParams(a.dp(40),a.dp(4),Gravity.CENTER));grip.setContentDescription("하단 목록 펼치기 또는 접기");grip.setFocusable(true);grip.setOnClickListener(v->{detent=detent==2?1:detent+1;renderSheet();});sheet.addView(grip,new LinearLayout.LayoutParams(-1,a.dp(20)));
        final float[] down={0};View.OnTouchListener drag=(v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN)down[0]=e.getRawY();if(e.getAction()==MotionEvent.ACTION_UP){float delta=e.getRawY()-down[0];if(Math.abs(delta)>a.dp(12)){detent=Math.max(0,Math.min(2,detent+(delta<0?1:-1)));renderSheet();return true;}v.performClick();return true;}return true;};grip.setOnTouchListener(drag);a.gap(sheet,12);
        String title=selectedKind.equals("building")&&selected!=null?selected.optString("name"):selectedKind.equals("food")&&food!=null?food.name:selectedKind.equals("lost")&&selected!=null?selected.optString("name",selected.optString("title")):selectedKind.equals("stop")?(selected==null?"교내순환 셔틀":selected.optString("name","교내순환 셔틀")):selectedKind.equals("amenities")?"캠퍼스 편의시설":selectedKind.equals("buses")?"셔틀·시내버스":selectedKind.equals("citybus")?selectedId.split(":")[1]+"번 시내버스":"";
        LinearLayout header=a.row();LinearLayout names=a.column();names.addView(a.text(title,20,UiActivity.INK,true));a.gap(names,3);names.addView(a.text(selectedKind.equals("building")&&selected!=null?BuildingCatalog.numberLabel(selected):selectedKind.equals("stop")?"교내순환 · 약 5초 간격으로 갱신":selectedKind.equals("amenities")?"건물과 층까지 한눈에":selectedKind.equals("food")?a.restaurants().date.toString():selectedKind.isEmpty()?"내 주변에 등록된 퀘스트":"캠퍼스 위치 안내",12,UiActivity.SUB,false));header.addView(names,new LinearLayout.LayoutParams(0,-2,1));
        if(selectedKind.isEmpty()){Button all=a.button("전체 보기",UiActivity.TEAL,UiActivity.WHITE,()->a.showTab("quests"));all.setTextSize(15);all.setTypeface(Typeface.DEFAULT,Typeface.BOLD);a.leadingIcon(all,R.drawable.ic_arrow_right,17,UiActivity.WHITE);header.addView(all,new LinearLayout.LayoutParams(-2,a.dp(44)));}
        else header.addView(a.iconButton(R.drawable.ic_x,"상세 정보 닫기",UiActivity.SUB,this::closeSheet),new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));
        names.setOnTouchListener(drag);sheet.addView(header,new LinearLayout.LayoutParams(-1,selectedKind.equals("stop")||selectedKind.equals("building")||selectedKind.equals("buses")||selectedKind.equals("citybus")?-2:a.dp(44)));
        if(detent>0){a.gap(sheet,12);LinearLayout c=a.column();sheet.addView(a.scroll(c),new LinearLayout.LayoutParams(-1,0,1));
            if(selectedKind.equals("amenities"))amenitySheet(c);
            else if(selectedKind.equals("food")&&food!=null)foodSheet(c);
            else if(selectedKind.equals("buses")){
                TextView legend=a.text("교내순환 셔틀",14,UiActivity.INK,true);a.leadingIcon(legend,R.drawable.ic_bus_front,16,UiActivity.BLUE);c.addView(legend);a.gap(c,4);
                shuttleText=a.text(status,13,UiActivity.SUB,false);shuttleText.setLineSpacing(a.dp(3),1);c.addView(shuttleText);
                a.gap(c,10);a.divider(c,UiActivity.LINE);a.gap(c,10);cityBusSheet(c);
                a.groupRow(c,"셔틀 정류장 전체 보기",R.drawable.ic_map_pin,this::showShuttleRoute);shuttleSummary();
            }
            else if(selectedKind.equals("stop")){a.action(c,"셔틀 정류장 전체 보기",this::showShuttleRoute);if(selected!=null&&selected.optJSONArray("geo")!=null){JSONArray geo=selected.optJSONArray("geo");a.action(c,"정류장 길찾기",()->directions(selected.optString("name"),geo.optDouble(0),geo.optDouble(1)));}shuttleText=a.text(status,14,UiActivity.SUB,false);shuttleText.setLineSpacing(a.dp(5),1);c.addView(shuttleText);shuttleSummary();}
            else if(selectedKind.equals("lost")&&selected!=null){
                a.note(c,selected.optString("building",selected.optString("location_name"))+" "+selected.optString("room"));a.note(c,selected.optString("custody_note",selected.optString("description")));
                JSONObject record=selected;String id=selectedId;
                a.action(c,"상세 보기",()->{if(id.startsWith("center:")){LinearLayout info=a.page();a.lostFound.center(info,record);a.dialog("분실물센터",info).show();}else a.lostFound.detail(record,id.startsWith("found:"));});
            }else{
                LinearLayout modes=a.row();String[] labels={"전체","선착순","결과 보상"};
                for(int i=0;i<labels.length;i++){final int index=i;Button b=a.button(labels[i],questMode==i?0xFFE4F3F1:UiActivity.BG,questMode==i?UiActivity.TEAL:UiActivity.SUB,()->{questMode=index;renderSheet();});b.setTextSize(12);b.setPadding(a.dp(10),0,a.dp(10),0);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-2,a.dp(32));mp.rightMargin=a.dp(6);modes.addView(b,mp);}
                View space=new View(a);modes.addView(space,new LinearLayout.LayoutParams(0,1,1));Button sort=a.button(highReward?"보상순":"가까운순",0,UiActivity.SUB,()->{highReward=!highReward;renderSheet();});sort.setTextSize(12);sort.setPadding(0,0,0,0);a.leadingIcon(sort,R.drawable.ic_arrow_up_down,14,UiActivity.SUB);modes.addView(sort,new LinearLayout.LayoutParams(-2,a.dp(32)));c.addView(modes);
                List<JSONObject> qs=new ArrayList<>(a.campus.quests.quests);qs.removeIf(q->questMode==1&&!q.optString("mode").equals("firstCome")||questMode==2&&!q.optString("mode").equals("resultReward"));
                qs.sort((x,y)->highReward?Integer.compare(y.optInt("reward"),x.optInt("reward")):Integer.compare(x.optInt("distance"),y.optInt("distance")));
                for(JSONObject q:qs){a.quests.compactRow(c,q);a.divider(c,UiActivity.LINE);}
            }
        }
        int height=a.dp(detent==0?100:detent==1?(selectedKind.equals("amenities")?380:selectedKind.equals("food")?400:selectedKind.equals("buses")||selectedKind.equals("citybus")?360:300):580);if(view.getHeight()>0&&detent==2)height=Math.min(height,(int)(view.getHeight()*.72));
        sp.height=height;sheet.setLayoutParams(sp);view.post(this::positionControls);
    }
    void amenitySheet(LinearLayout c){
        a.chips(c,new String[]{"전체","약국","편의점","카페"},amenityKind==null?0:Arrays.asList("약국","편의점","카페").indexOf(amenityKind)+1,n->{amenityKind=n==0?null:new String[]{"약국","편의점","카페"}[n-1];renderSheet();refreshMarkers();});
        List<PlaceDirectory.Amenity> items=directory.browse(amenityKind);for(PlaceDirectory.Amenity item:items){Button row=a.button(item.name()+"\n"+item.location(),0,UiActivity.INK,()->openAmenity(item));row.setTextSize(14);row.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);row.setPadding(0,a.dp(14),0,a.dp(14));c.addView(row,new LinearLayout.LayoutParams(-1,-2));a.divider(c,UiActivity.LINE);}a.note(c,items.size()+"곳 · 지도 표시는 시설이 있는 건물 위치예요");
    }
    void foodSheet(LinearLayout c){
        DiningScreen d=a.restaurants();
        LinearLayout dates=a.row();dates.addView(a.button("‹",()->{d.changeDate(-1);renderSheet();}));TextView date=a.text(d.date.toString(),15,UiActivity.INK,true);date.setGravity(17);dates.addView(date,new LinearLayout.LayoutParams(0,a.dp(44),1));dates.addView(a.button("›",()->{d.changeDate(1);renderSheet();}));c.addView(dates);
        for(String[] meal:new String[][]{{"BREAKFAST","아침"},{"LUNCH","점심"},{"DINNER","저녁"}}){a.section(c,meal[1]+" · "+a.dining.hours(food,d.date,meal[0],false));List<JSONObject> rows=a.dining.menus(food,d.date,meal[0],false);for(JSONObject m:rows)d.menu(c,m);if(rows.isEmpty())a.note(c,"등록된 메뉴가 없어요");}
        if(a.dining.hasFoodCourt(food)){a.section(c,"푸드코트");for(JSONObject m:a.dining.menus(food,d.date,"",true))d.menu(c,m);}
        a.action(c,"식당 탭에서 보기",()->a.showTab("dining"));a.action(c,"길찾기",()->directions(food.name,food.lat,food.lng));
    }
    void positionControls(){
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)locate.getLayoutParams();lp.bottomMargin=(sheet.getVisibility()==View.VISIBLE?sheet.getHeight()+((FrameLayout.LayoutParams)sheet.getLayoutParams()).bottomMargin:0)+a.dp(16);locate.setLayoutParams(lp);
        int clearHeight=view.getHeight()-top.getBottom()-(sheet.getVisibility()==View.VISIBLE?sheet.getHeight():0);boolean compact=clearHeight<a.dp(210);
        zoomControls.setOrientation(compact?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        zoomControls.getChildAt(1).setLayoutParams(new LinearLayout.LayoutParams(compact?a.dp(1):-1,compact?-1:a.dp(1)));
        FrameLayout.LayoutParams zp=(FrameLayout.LayoutParams)zoomControls.getLayoutParams();zp.width=a.dp(compact?89:44);zp.height=a.dp(compact?44:89);zp.gravity=Gravity.RIGHT|Gravity.BOTTOM;zp.leftMargin=0;zp.rightMargin=a.dp(compact?78:16);zp.bottomMargin=lp.bottomMargin+(compact?a.dp(4):a.dp(62));
        // Keep the horizontally centered selection clear of the compact controls.
        if(compact&&view.getWidth()/2+a.dp(22)>view.getWidth()-zp.rightMargin-zp.width){zp.gravity=Gravity.LEFT|Gravity.BOTTOM;zp.leftMargin=a.dp(16);zp.rightMargin=0;}
        zoomControls.setLayoutParams(zp);
        if(map!=null){
            boolean building=selectedKind.equals("building"),inset=filter==4||building;int bottom=inset&&sheet.getVisibility()==View.VISIBLE?sheet.getHeight():0,topInset=inset?top.getBottom()+(building?a.dp(12):0):0;
            boolean changed=topInset!=mapTopInset||bottom!=mapBottomInset;
            boolean applied=map.getPadding().getTop()==topInset&&map.getPadding().getBottom()==bottom;
            if(changed)paddingRetries=0;
            mapTopInset=topInset;mapBottomInset=bottom;
            clock.removeCallbacks(settlePadding);
            if(changed||!applied){map.setPadding(0,topInset,0,bottom);if(active)clock.postDelayed(settlePadding,250);}
            map.getLogo().setPosition(MapGravity.LEFT|MapGravity.BOTTOM,a.dp(10),inset?a.dp(16):lp.bottomMargin);layoutMarkers();
        }
    }
    boolean closeSheet(){if(selectedKind.equals("citybus")){closeCityBusCard();return true;}boolean was=detent>0||!selectedKind.isEmpty()||lostOnly,preserve=selectedKind.equals("building");selected=null;food=null;selectedKind="";selectedId="";if(!preserve){lostOnly=false;filter=0;}detent=0;if(filter==5){filter=0;amenityKind=null;}renderSheet();refreshMarkers();restartShuttle();return was;}
    void zoom(int delta){if(map!=null)map.moveCamera(CameraUpdateFactory.zoomTo(Math.max(10,Math.min(21,map.getZoomLevel()+delta))));}
    void focus(double lat,double lng){if(map!=null)map.moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(lat,lng),18));}
    void directions(String title,double lat,double lng){DirectionsActivity.open(a,DirectionsURL.destination(title,lat,lng),title);}
    void chooseBuilding(UiActivity.Done<JSONObject> selected){
        LinearLayout c=a.page();EditText search=a.input(c,"건물 이름 또는 동 번호 검색",false);LinearLayout results=a.column();c.addView(results);AlertDialog d=a.dialog("건물 선택",c);
        Runnable render=()->{results.removeAllViews();List<JSONObject> matches=search.getText().toString().trim().isEmpty()?allBuildings():a.campus.search(search.getText().toString());
            for(JSONObject b:matches)a.action(results,CampusData.title(b),()->{selected.accept(b);d.dismiss();});};
        search.addTextChangedListener(QuestScreen.watch(render));render.run();d.show();
    }
    List<JSONObject> allBuildings(){return a.campus.catalog.all();}
    void start(){if(active)return;active=true;paddingRetries=0;ensureMap();mapView.resume();treasureCount.setText(treasures.count()+"/9");treasureCount.setContentDescription("보물 도감, 9개 중 "+treasures.count()+"개 발견");refreshMarkers();startLocation();restartShuttle();clock.post(frame);view.post(this::positionControls);view.post(this::focusSelectedBuilding);}
    void stop(){
        cancelCityBuses();setLayerVisible(cityBusLayer,false);setLayerVisible(cityBusNumberLayer,false);
        active=false;generation++;cancelShuttleRequest();pendingFocus=false;clock.removeCallbacksAndMessages(null);locations.removeUpdates(this);sensors.unregisterListener(this);location=null;heading=null;
        if(user!=null){user.remove();user=null;}if(vehicleLayer!=null)vehicleLayer.setVisible(false);if(loadedMap)mapView.pause();
    }
    void destroy(){stop();++mapGeneration;shuttleNetwork.shutdownNow();cityBusNetwork.shutdownNow();mapView.finish();}
    boolean trackCityBuses(){return active&&!lostOnly&&(filter==0||filter==4);}
    void cancelCityBuses(){
        cityBusGeneration++;cityBusPolling=false;clock.removeCallbacks(cityBusPoll);
        for(CityBusFeed.Request request:cityBusRequests.values())request.cancel();cityBusRequests.clear();
    }
    void restartCityBuses(){
        if(!trackCityBuses()){cancelCityBuses();setLayerVisible(cityBusLayer,false);setLayerVisible(cityBusNumberLayer,false);return;}
        // Preserve in-flight requests and the existing 20-second cadence across All/Bus changes.
        if(!cityBusPolling){cityBusPolling=true;clock.post(cityBusPoll);}
    }
    private final Runnable cityBusPoll=new Runnable(){public void run(){
        if(!trackCityBuses()){cityBusPolling=false;return;}final int generation=cityBusGeneration;
        for(CityBusState state:cityBuses.values()){
            if(cityBusRequests.containsKey(state.route.number))continue;
            CityBusFeed.Request request=new CityBusFeed.Request(state.route,()->SystemClock.elapsedRealtime()/1000.0);cityBusRequests.put(state.route.number,request);
            cityBusNetwork.execute(()->{
                CityBusFeed.Snapshot snapshot=null;
                try{snapshot=request.fetch();}catch(Exception e){android.util.Log.w("CityBus","Route "+state.route.number+" unavailable: "+e.getClass().getSimpleName());}
                CityBusFeed.Snapshot result=snapshot;a.runOnUiThread(()->{
                    if(generation!=cityBusGeneration||cityBusRequests.get(state.route.number)!=request||!trackCityBuses())return;
                    cityBusRequests.remove(state.route.number);if(result==null)state.fail();else state.accept(result);cityBusSummary();
                });
            });
        }
        clock.postDelayed(this,CityBusFeed.POLL_MILLIS);
    }};
    void renderCityBuses(){
        if(map==null||cityBusLayer==null||cityBusNumberLayer==null||!trackCityBuses())return;
        boolean visible=map.getZoomLevel()>=BUS_ZOOM;
        boolean numbers=map.getZoomLevel()>=BUS_NUMBER_ZOOM;
        if(!numbers)setLayerVisible(cityBusNumberLayer,false);
        if(!visible)setLayerVisible(cityBusLayer,false);
        double now=SystemClock.elapsedRealtime()/1000.0;
        Set<String> seen=new HashSet<>();
        for(CityBusState state:cityBuses.values())for(CityBusFeed.Vehicle vehicle:state.positions(now)){
            String key=vehicle.key();seen.add(key);
            CircularTracker.Point point=cityBusMotion.position(vehicle,now);
            if(!visible)continue;
            Label label=cityBusLabels.get(key),number=cityBusNumbers.get(key);
            CircularTracker.Point previous=cityBusPoints.get(key);
            if(label==null){
                label=addBusLabel(cityBusLayer,"citybus:"+key,"citybus:"+key,point,vehicleIcon(true),.5f,true);
                cityBusLabels.put(key,label);cityBusPoints.put(key,point);cityBusHeadings.put(key,point);
            }else if(previous.distance(point)>.05){
                LatLng location=LatLng.from(point.lat,point.lng);
                label.moveTo(location);
                if(number!=null)number.moveTo(location);
                cityBusPoints.put(key,point);
                CircularTracker.Point heading=cityBusHeadings.get(key);
                if(heading.distance(point)>5){label.rotateTo((float)heading.bearing(point));cityBusHeadings.put(key,point);}
            }
            if(numbers&&number==null){
                number=addBusLabel(cityBusNumberLayer,"citybus-number:"+key,"citybus:"+key,point,cityBusNumber(vehicle.route.number),0,false);
                cityBusNumbers.put(key,number);
            }
        }
        for(String key:new ArrayList<>(cityBusLabels.keySet()))if(!seen.contains(key)){
            cityBusLabels.remove(key).remove();cityBusPoints.remove(key);cityBusHeadings.remove(key);
            Label number=cityBusNumbers.remove(key);if(number!=null)number.remove();
        }
        cityBusMotion.retain(seen);
        setLayerVisible(cityBusLayer,visible);setLayerVisible(cityBusNumberLayer,numbers);
    }
    private Label addBusLabel(LabelLayer layer,String id,String tag,CircularTracker.Point point,Bitmap bitmap,float anchorY,boolean rotate){
        LabelOptions options=LabelOptions.from(id,LatLng.from(point.lat,point.lng))
                .setStyles(LabelStyle.from(bitmap).setApplyDpScale(false).setAnchorPoint(.5f,anchorY)).setTag(tag).setClickable(true);
        if(rotate)options.setTransform(TransformMethod.AbsoluteRotation);
        return layer.addLabel(options);
    }
    private static void setLayerVisible(LabelLayer layer,boolean visible){
        if(layer!=null&&layer.isVisible()!=visible)layer.setVisible(visible);
    }
    private TextView routeBadge(String number){
        TextView badge=a.text(number,13,UiActivity.WHITE,true);badge.setGravity(Gravity.CENTER);
        badge.setPadding(a.dp(8),a.dp(3),a.dp(8),a.dp(3));badge.setBackground(a.shape(CityBusFeed.GREEN,14));
        return badge;
    }
    private void renderCityBusCard(FrameLayout.LayoutParams params){
        params.setMargins(a.dp(12),0,a.dp(12),a.dp(12));params.height=-2;
        sheet.setLayoutParams(params);sheet.setVisibility(View.VISIBLE);sheet.setPadding(a.dp(16),a.dp(8),a.dp(16),a.dp(12));
        LinearLayout header=a.row();header.addView(routeBadge(selectedId.split(":")[1]));
        TextView title=a.text("서울 시내버스",17,UiActivity.INK,true);title.setPadding(a.dp(10),0,0,0);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        header.addView(a.iconButton(R.drawable.ic_x,"버스 정보 닫기",UiActivity.SUB,this::closeCityBusCard),new LinearLayout.LayoutParams(a.dp(44),a.dp(48)));
        sheet.addView(header);
        cityBusText=a.text("",14,UiActivity.INK,false);cityBusText.setLineSpacing(a.dp(4),1);sheet.addView(cityBusText);
        a.note(sheet,"서울시 제공 위치 · 90초가 지나면 숨겨요");
        cityBusSummary();view.post(this::positionControls);
    }
    private void closeCityBusCard(){
        selectedId="";selected=null;selectedKind=filter==4?"buses":"";detent=filter==4?1:0;renderSheet();
    }
    void cityBusSheet(LinearLayout content){
        content.addView(a.text("서울 시내버스",14,UiActivity.INK,true));a.gap(content,6);
        for(CityBusState state:cityBuses.values()){
            LinearLayout row=a.row();row.setMinimumHeight(a.dp(34));row.addView(routeBadge(state.route.number));
            TextView text=a.text("",13,UiActivity.SUB,false);text.setPadding(a.dp(10),a.dp(3),0,a.dp(3));
            row.addView(text,new LinearLayout.LayoutParams(0,-2,1));content.addView(row);cityRouteStatus.put(state.route.number,text);
        }
        cityBusSummary();
    }
    void cityBusSummary(){
        if(cityBusText==null&&cityRouteStatus.isEmpty())return;
        double now=SystemClock.elapsedRealtime()/1000.0;
        for(CityBusState state:cityBuses.values()){
            TextView statusView=cityRouteStatus.get(state.route.number);
            if(statusView!=null)setTextIfChanged(statusView,state.status(now));
        }
        if(cityBusText==null)return;
        for(CityBusState state:cityBuses.values())for(CityBusFeed.Vehicle vehicle:state.positions(now)){
            if(!selectedId.equals("citybus:"+vehicle.key()))continue;
            StringBuilder info=new StringBuilder();
            if(!vehicle.plate.isEmpty())info.append(vehicle.plate).append('\n');
            if(!vehicle.direction.isEmpty())info.append(vehicle.direction).append(" 방면\n");
            if(state.lastKnown(vehicle,now))info.append("마지막 확인 위치 · ");
            int age=(int)vehicle.age(now);info.append(age-age%5).append("초 전 위치");
            setTextIfChanged(cityBusText,info.toString());return;
        }
        setTextIfChanged(cityBusText,"이 차량의 최신 위치가 없어요.");
    }
    private static void setTextIfChanged(TextView view,String text){if(!text.contentEquals(view.getText()))view.setText(text);}
    boolean trackShuttle(){return active&&!lostOnly&&(filter==0||filter==4)&&tracker!=null;}
    void cancelShuttleRequest(){if(shuttleRequest!=null)shuttleRequest.cancel();shuttleRequest=null;requesting=false;shuttlePolling=false;}
    void restartShuttle(){
        restartCityBuses();
        // Filtering and short pauses preserve the session; age is measured from the source,
        // so returning to the map can never make an old coordinate fresh again.
        if(trackShuttle()){if(!shuttlePolling){shuttlePolling=true;clock.post(poll);}return;}
        clock.removeCallbacks(poll);
        generation++;cancelShuttleRequest();if(vehicleLayer!=null)vehicleLayer.setVisible(false);shuttleIndicator.setVisibility(View.GONE);
    }
    private final Runnable poll=()->{if(trackShuttle())fetchShuttle();};
    void fetchShuttle(){
        if(requesting||!trackShuttle())return;requesting=true;int id=generation;
        ShuttleFeed.Request request=new ShuttleFeed.Request(()->SystemClock.elapsedRealtime()/1000.0);shuttleRequest=request;
        shuttleNetwork.execute(()->{ShuttleFeed.Snapshot snapshot=null;
            try{snapshot=request.fetch();}catch(Exception e){android.util.Log.w("CampusShuttle","Shuttle snapshot unavailable: "+e.getClass().getSimpleName());}
            ShuttleFeed.Snapshot result=snapshot;a.runOnUiThread(()->{
                if(id!=generation||request!=shuttleRequest||!trackShuttle())return;
                requesting=false;shuttleRequest=null;
                try{if(result==null)shuttle.fail();else shuttle.accept(result,SystemClock.elapsedRealtime()/1000.0);}
                catch(Exception e){shuttle.fail();}
                shuttleSummary();
                // Exactly one request at a time; schedule the next poll after completion.
                clock.removeCallbacks(poll);clock.postDelayed(poll,5000);
            });
        });
    }
    List<CircularTracker.Position> movingPositions(){List<CircularTracker.Position> result=new ArrayList<>(tracker.positions(SystemClock.elapsedRealtime()/1000.0));result.removeIf(p->p.changes==0);return result;}
    void shuttleSummary(){
        cityBusSummary();
        List<CircularTracker.Position> positions=tracker==null?Collections.emptyList():movingPositions();
        if(shuttle!=null)status=shuttle.status(positions);
        shuttleIndicator.setVisibility(!lostOnly&&(filter==0||filter==4)?View.VISIBLE:View.GONE);
        String badge=shuttle==null?"셔틀 연결 오류":shuttle.badge(positions);
        setTextIfChanged(shuttleIndicator,badge);shuttleIndicator.setContentDescription(badge+" · "+status+" · 자세히 보기");
        if(shuttleText==null)return;
        StringBuilder info=new StringBuilder(status);
        if(!positions.isEmpty())info.append("\n운행사 노선도 기반 추정 위치");
        if(selectedKind.equals("stop"))for(CircularTracker.Position p:positions){
            info.append("\n다음 ").append(p.nextStop);
            if(shuttle.lastKnown(p))info.append(" · 마지막 확인 위치");
        }
        setTextIfChanged(shuttleText,info.toString());
    }
    final Runnable frame=new Runnable(){public void run(){if(!active)return;
        renderCityBuses();
        if(map!=null&&vehicleLayer!=null&&trackShuttle()){
            boolean visible=map.getZoomLevel()>=BUS_ZOOM;
            Set<String> seen=new HashSet<>();for(CircularTracker.Position p:movingPositions()){
                seen.add(p.id);if(!visible)continue;
                Label label=vehicles.get(p.id);if(label==null){label=addBusLabel(vehicleLayer,"bus:"+p.id,"bus:"+p.id,p.point,vehicleIcon(false),.5f,true);vehicles.put(p.id,label);}
                CircularTracker.Point previous=vehiclePoints.get(p.id);
                if(previous==null||previous.distance(p.point)>.05){label.moveTo(LatLng.from(p.point.lat,p.point.lng));vehiclePoints.put(p.id,p.point);}
                if(Math.abs(Math.IEEEremainder(p.bearing-label.getRotation(),2*Math.PI))>.02)label.rotateTo((float)p.bearing);
            }for(String id:new ArrayList<>(vehicles.keySet()))if(!seen.contains(id)){vehicles.remove(id).remove();vehiclePoints.remove(id);}
            // Prune expired labels before exposing the layer on return from a pause/filter.
            setLayerVisible(vehicleLayer,visible);
        }long now=SystemClock.elapsedRealtime();if(now-wanderedAt>=2600){wanderedAt=now;for(Map.Entry<String,Label> e:foxes.entrySet()){JSONObject t=treasures.find(e.getKey());if(t==null)continue;double radius=3+Math.random()*9,angle=Math.random()*2*Math.PI;e.getValue().moveTo(LatLng.from(t.optDouble("latitude")+radius*Math.cos(angle)/111000,t.optDouble("longitude")+radius*Math.sin(angle)/(111000*Math.cos(Math.toRadians(t.optDouble("latitude"))))),2400);}}if(now-lastSummaryAt>=1000){lastSummaryAt=now;shuttleSummary();}if(moving)layoutMarkers();clock.postDelayed(this,50);
    }};
    Bitmap locationIcon(){
        String key="location:"+(heading!=null);if(icons.containsKey(key))return icons.get(key);Bitmap b=Bitmap.createBitmap(a.dp(80),a.dp(80),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(a.dp(100)/100f,a.dp(100)/100f);Paint p=new Paint(3);if(heading!=null){p.setColor(0x3D1F78F5);Path wedge=new Path();wedge.moveTo(40,40);wedge.lineTo(19,9);wedge.quadTo(40,-1,61,9);wedge.close();c.drawPath(wedge,p);}p.setColor(UiActivity.WHITE);c.drawCircle(40,40,10.5f,p);p.setColor(0xFF1F78F5);c.drawCircle(40,40,9,p);icons.put(key,b);return b;
    }
    void startLocation(){
        if(!active)return;
        if(a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            if(!requestedPermission){requestedPermission=true;a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},7);}return;
        }
        try{
            if(a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED&&locations.isProviderEnabled(LocationManager.GPS_PROVIDER))locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,3,this);
            if(locations.isProviderEnabled(LocationManager.NETWORK_PROVIDER))locations.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,1000,3,this);
            Sensor sensor=sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);if(sensor!=null)sensors.registerListener(this,sensor,SensorManager.SENSOR_DELAY_UI);
        }catch(SecurityException e){a.toast("위치 접근 권한을 확인해주세요");}
    }
    void permissionResult(){startLocation();}
    void locate(){
        if(location!=null){focus(location.getLatitude(),location.getLongitude());return;}
        if(a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            if(a.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)){a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},7);}
            else a.confirm("위치 접근 권한","설정에서 위치 접근을 허용해주세요.",()->a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.getPackageName()))));return;
        }pendingFocus=true;startLocation();a.toast("현재 위치를 확인하고 있어요.");
    }
    public void onLocationChanged(Location fix){
        double age=Math.abs(System.currentTimeMillis()-fix.getTime())/1000.0;if(!active||age>30||!fix.hasAccuracy()||fix.getAccuracy()>5000||!Double.isFinite(fix.getLatitude())||!Double.isFinite(fix.getLongitude()))return;
        // A location fix only changes the user arrow and nearby treasures.
        // Rebuilding map labels here flashes stops and forces the SDK to relayout the map.
        location=fix;updateUser();refreshTreasures();if(pendingFocus){pendingFocus=false;focus(fix.getLatitude(),fix.getLongitude());}
    }
    void updateUser(){
        if(map==null||layer==null||location==null)return;
        if(user==null)user=layer.addLabel(LabelOptions.from("user",LatLng.from(location.getLatitude(),location.getLongitude())).setStyles(LabelStyle.from(locationIcon()).setApplyDpScale(false).setAnchorPoint(.5f,.5f)).setTransform(TransformMethod.AbsoluteRotation).setClickable(false));
        user.moveTo(LatLng.from(location.getLatitude(),location.getLongitude()));if(heading!=null)user.rotateTo(heading.floatValue());
    }
    public void onSensorChanged(SensorEvent event){
        if(!active||event.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE){heading=null;return;}
        float[] matrix=new float[9],angles=new float[3];SensorManager.getRotationMatrixFromVector(matrix,event.values);SensorManager.getOrientation(matrix,angles);
        double radians=angles[0];if(location!=null){GeomagneticField magnetic=new GeomagneticField((float)location.getLatitude(),(float)location.getLongitude(),(float)location.getAltitude(),System.currentTimeMillis());radians+=Math.toRadians(magnetic.getDeclination());}
        heading=radians;updateUser();
    }
    public void onAccuracyChanged(Sensor sensor,int accuracy){}
    public void onProviderDisabled(String provider){if(active)a.toast("기기의 위치 서비스가 꺼져 있어요.");}
    public void onProviderEnabled(String provider){}
    public void onStatusChanged(String provider,int status,Bundle extras){}
}

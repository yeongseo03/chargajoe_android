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
import com.kakao.vectormap.route.*;
import java.net.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class HomeMap implements LocationListener,SensorEventListener {
    final MainActivity a;final FrameLayout view,mapBox;final LinearLayout top,sheet,filters,results;
    private MapView mapView;private KakaoMap map;private LabelLayer layer;private View fallbackView;
    private final Map<String,Label> markers=new HashMap<>(),vehicles=new HashMap<>();
    private final Map<String,JSONObject> records=new HashMap<>();
    private final Map<String,List<JSONObject>> questGroups=new HashMap<>();
    private final Map<String,Bitmap> icons=new HashMap<>();
    private final Map<String,float[]> markerSizes=new HashMap<>();
    private final List<float[]> connectors=new ArrayList<>();
    private final View lines;private Label user;private RouteLine routeLine;
    private final Handler clock=new Handler(Looper.getMainLooper());
    private final ExecutorService shuttleNetwork=Executors.newSingleThreadExecutor();
    private final LocationManager locations;private final SensorManager sensors;
    private CircularTracker tracker;private boolean active,requesting,loadedMap,moving,requestedPermission,pendingFocus;
    private int generation,mapGeneration,detent=0,questMode;private boolean highReward;
    int filter;boolean lostOnly;String selectedId="";private String selectedKind="",status="실시간 위치 확인 중",query="";
    private JSONObject selected;private AppData.Place food;
    private Location location;private Double heading;private long queriedAt;private TextView shuttleText;
    private final Button locate;private final LinearLayout zoomControls;
    HomeMap(MainActivity a){
        this.a=a;view=new FrameLayout(a);view.setBackgroundColor(UiActivity.BG);mapBox=new FrameLayout(a);view.addView(mapBox,new FrameLayout.LayoutParams(-1,-1));
        locations=(LocationManager)a.getSystemService(Context.LOCATION_SERVICE);sensors=(SensorManager)a.getSystemService(Context.SENSOR_SERVICE);
        try{tracker=new CircularTracker(new JSONObject(CampusData.read(a,"circular_route.json")));}catch(Exception e){status="노선 정보를 불러오지 못했어요";}
        mapView=new MapView(a);mapBox.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
        lines=new View(a){final Paint p=new Paint(3);@Override protected void onDraw(Canvas c){p.setColor(0x886B767D);p.setStrokeWidth(a.dp(1));for(float[] l:connectors)c.drawLine(l[0],l[1],l[2],l[3],p);}};
        mapBox.addView(lines,new FrameLayout.LayoutParams(-1,-1));
        top=a.column();top.setPadding(a.dp(16),a.dp(8),a.dp(16),0);
        LinearLayout brand=a.row();brand.addView(a.text("찾아줘",23,UiActivity.INK,true),new LinearLayout.LayoutParams(0,a.dp(42),1));brand.addView(a.button("서울대",UiActivity.WHITE,UiActivity.TEAL,()->a.toast("서울대 관악캠퍼스")));top.addView(brand);
        EditText search=a.input(top,"건물 이름 또는 동 번호 검색",false);results=a.column();results.setBackground(a.shape(UiActivity.WHITE,16));ScrollView resultScroll=a.scroll(results);top.addView(resultScroll,new LinearLayout.LayoutParams(-1,0));
        search.addTextChangedListener(QuestScreen.watch(()->{query=search.getText().toString();results.removeAllViews();
            List<JSONObject> matches=a.campus.search(query);
            for(JSONObject b:matches){Button option=a.button(CampusData.title(b),UiActivity.WHITE,UiActivity.INK,()->{search.setText("");selected=b;selectedKind="building";selectedId="";detent=1;focus(b.optDouble("latitude"),b.optDouble("longitude"));renderSheet();((android.view.inputmethod.InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);});
                results.addView(option,new LinearLayout.LayoutParams(-1,a.dp(44)));}
            results.setVisibility(matches.isEmpty()?View.GONE:View.VISIBLE);resultScroll.getLayoutParams().height=matches.isEmpty()?0:a.dp(Math.min(220,matches.size()*44));resultScroll.requestLayout();refreshMarkers();
        }));
        filters=a.column();top.addView(filters);FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);view.addView(top,tp);
        sheet=a.column();sheet.setPadding(a.dp(18),a.dp(6),a.dp(18),a.dp(10));sheet.setBackground(a.shape(UiActivity.WHITE,24));sheet.setElevation(a.dp(8));
        view.addView(sheet,new FrameLayout.LayoutParams(-1,a.dp(94),Gravity.BOTTOM));
        locate=a.button("◎",UiActivity.WHITE,UiActivity.TEAL,this::locate);locate.setContentDescription("현재 위치로 이동");
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(a.dp(48),a.dp(48),Gravity.RIGHT|Gravity.BOTTOM);lp.setMargins(0,0,a.dp(14),a.dp(110));view.addView(locate,lp);
        zoomControls=a.column();zoomControls.addView(a.button("+",UiActivity.WHITE,UiActivity.INK,()->zoom(1)));zoomControls.addView(a.button("−",UiActivity.WHITE,UiActivity.INK,()->zoom(-1)));
        FrameLayout.LayoutParams zp=new FrameLayout.LayoutParams(a.dp(48),-2,Gravity.RIGHT|Gravity.TOP);zp.setMargins(0,a.dp(180),a.dp(14),0);view.addView(zoomControls,zp);
        renderFilters();renderSheet();
    }
    void renderFilters(){
        filters.removeAllViews();a.chips(filters,new String[]{"전체","퀘스트","분실물","식당","셔틀"},filter,index->{
            filter=index;lostOnly=index==2;selected=null;selectedId="";selectedKind="";detent=0;renderFilters();renderSheet();refreshMarkers();restartShuttle();
        });
    }
    void ensureMap(){
        if(loadedMap)return;loadedMap=true;final int attempt=++mapGeneration;
        mapView.start(new MapLifeCycleCallback(){
            public void onMapDestroy(){if(attempt!=mapGeneration)return;map=null;layer=null;markers.clear();vehicles.clear();}
            public void onMapError(Exception e){android.util.Log.w("CampusMap","Map initialization failed",e);a.runOnUiThread(()->{if(attempt==mapGeneration&&!a.isDestroyed())fallback();});}
        },new KakaoMapReadyCallback(){
            public void onMapReady(KakaoMap ready){if(attempt!=mapGeneration||a.isDestroyed())return;map=ready;layer=map.getLabelManager().addLayer(LabelLayerOptions.from("campus").setCompetitionType(CompetitionType.None).setZOrder(100));
                map.setOnLabelClickListener((m,l,label)->{Object tag=label.getTag();if(tag instanceof String)a.runOnUiThread(()->select((String)tag));return true;});
                map.setOnCameraMoveStartListener((m,g)->moving=true);
                map.setOnCameraMoveEndListener((m,p,g)->a.runOnUiThread(()->{moving=false;refreshMarkers();}));
                a.runOnUiThread(()->{if(attempt!=mapGeneration||a.isDestroyed())return;clearFallback();zoomControls.setVisibility(View.VISIBLE);locate.setVisibility(View.VISIBLE);drawRoute();refreshMarkers();updateUser();positionControls();});
            }
            public LatLng getPosition(){return LatLng.from(37.45925,126.9506);}
            public int getZoomLevel(){return 15;}
        });
        mapView.setFinishManually(true);
    }
    void clearFallback(){if(fallbackView!=null){mapBox.removeView(fallbackView);fallbackView=null;}}
    void retryMap(){
        ++mapGeneration;loadedMap=false;map=null;layer=null;routeLine=null;user=null;moving=false;
        markers.clear();vehicles.clear();markerSizes.clear();connectors.clear();lines.invalidate();
        MapView previous=mapView;previous.finish();mapBox.removeView(previous);
        mapView=new MapView(a);mapBox.addView(mapView,0,new FrameLayout.LayoutParams(-1,-1));
        clearFallback();
        LinearLayout loading=a.page();a.note(loading,"지도를 다시 연결하고 있어요…");fallbackView=loading;
        FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(-1,-1);fp.topMargin=a.dp(170);fp.bottomMargin=a.dp(100);mapBox.addView(fallbackView,fp);
        ensureMap();if(active)mapView.resume();
    }
    void fallback(){
        clearFallback();zoomControls.setVisibility(View.GONE);locate.setVisibility(View.GONE);
        LinearLayout c=a.page();a.note(c,"현재 지도 연결에 문제가 있어요. 다시 시도하거나 아래 장소 목록을 이용해주세요.");
        a.action(c,"지도 다시 불러오기",this::retryMap);
        for(AppData.Place p:a.dining.places)a.action(c,p.name,()->a.restaurants().detail(p));
        for(JSONObject q:a.campus.quests.quests)a.action(c,q.optString("title"),()->a.quests.detail(q));
        a.action(c,"공식 분실물센터 안내",()->a.showTab("lostFound"));
        FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(-1,-1);fp.topMargin=a.dp(170);fp.bottomMargin=a.dp(100);fallbackView=a.scroll(c);mapBox.addView(fallbackView,fp);
    }
    Bitmap icon(String value,int color){
        String key=value+color;Bitmap cached=icons.get(key);if(cached!=null)return cached;
        Paint p=new Paint(3);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(a.dp(13));
        int width=Math.max(a.dp(32),Math.min(a.dp(190),(int)p.measureText(value)+a.dp(24))),height=a.dp(36);
        Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        p.setColor(UiActivity.WHITE);c.drawRoundRect(1,1,width-1,height-1,a.dp(15),a.dp(15),p);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(a.dp(2));c.drawRoundRect(1,1,width-1,height-1,a.dp(15),a.dp(15),p);
        p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);c.drawText(value,width/2f,height/2f-(p.ascent()+p.descent())/2,p);
        icons.put(key,b);return b;
    }
    Label marker(String id,double lat,double lng,String text,int color){
        Bitmap bitmap=icon(text,color);Label label=layer.addLabel(LabelOptions.from(id,LatLng.from(lat,lng)).setStyles(LabelStyle.from(bitmap).setApplyDpScale(false).setAnchorPoint(.5f,1f)).setTag(id).setClickable(true).setRank(id.equals(selectedId)?10000:100));
        markers.put(id,label);markerSizes.put(id,new float[]{bitmap.getWidth(),bitmap.getHeight()});return label;
    }
    void refreshMarkers(){
        renderFilters();if(map==null||layer==null)return;
        if(routeLine!=null){if(!lostOnly&&(filter==0||filter==4))routeLine.show();else routeLine.hide();}
        for(Label label:markers.values())label.remove();markers.clear();markerSizes.clear();records.clear();questGroups.clear();
        if(!lostOnly&&(filter==0||filter==3))for(AppData.Place p:a.dining.places)marker("food:"+p.id,p.lat,p.lng,map.getZoomLevel()>=16?"♨ "+p.name:"♨",UiActivity.BERRY);
        if(!lostOnly&&(filter==0||filter==4)&&tracker!=null)for(int i=0;i<tracker.stops.length();i++){
            JSONObject s=tracker.stops.optJSONObject(i);JSONArray geo=s.optJSONArray("geo");marker("stop:"+i,geo.optDouble(0),geo.optDouble(1),"▣",UiActivity.BLUE);records.put("stop:"+i,s);
        }
        if((lostOnly||filter==0)&&a.lostFound!=null){
            addRecords(a.lostFound.centers,"center:",UiActivity.TEAL,"●");if(a.service.signedIn()){addRecords(a.lostFound.found,"found:",UiActivity.TEAL,"□");addRecords(a.lostFound.lost,"lost:",0xFF1E7BE0,"?");}
        }
        if(!lostOnly&&(filter==0||filter==1)){
            List<JSONObject> rows=new ArrayList<>();for(JSONObject q:a.campus.quests.quests)if((q.optString("title")+q.optString("place")+q.optString("building")).contains(query.trim()))rows.add(q);
            for(List<JSONObject> group:QuestStore.groups(rows,map.getZoomLevel())){
                double lat=0,lng=0;StringBuilder id=new StringBuilder("quest:");for(JSONObject q:group){lat+=q.optDouble("latitude");lng+=q.optDouble("longitude");id.append(q.optString("id")).append("-");}
                JSONObject q=group.get(0);String title=group.size()>1?""+group.size():map.getZoomLevel()<=14?"·":map.getZoomLevel()<=16?"ϟ":map.getZoomLevel()==17?String.format(Locale.KOREA,"%,d원",q.optInt("reward")):q.optString("place")+" · "+String.format(Locale.KOREA,"%,d원",q.optInt("reward"));
                marker(id.toString(),lat/group.size(),lng/group.size(),title,UiActivity.TEAL);questGroups.put(id.toString(),group);
            }
        }layoutMarkers();
    }
    void addRecords(JSONArray rows,String prefix,int color,String symbol){
        for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);String id=prefix+row.optString("id");records.put(id,row);
            marker(id,row.optDouble("latitude"),row.optDouble("longitude"),symbol+(map.getZoomLevel()>=17?" "+row.optString("name",row.optString("title")):""),color);
        }
    }
    void drawRoute(){
        if(map==null||routeLine!=null)return;
        try{
            JSONArray segments=new JSONObject(CampusData.read(a,"circular_route.json")).getJSONArray("segments");
            List<RouteLineSegment> lines=new ArrayList<>();
            for(int i=0;i<segments.length();i++){
                List<LatLng> points=new ArrayList<>();JSONArray part=segments.getJSONArray(i);
                for(int j=0;j<part.length();j++){JSONArray p=part.getJSONArray(j);points.add(LatLng.from(p.getDouble(0),p.getDouble(1)));}
                lines.add(RouteLineSegment.from(points,RouteLineStyle.from(4,0x88365FC7)));
            }
            routeLine=map.getRouteLineManager().getLayer().addRouteLine(RouteLineOptions.from("circular-road",lines));
        }catch(Exception e){android.util.Log.w("CampusMap","Circular route unavailable",e);}
    }
    void layoutMarkers(){
        if(map==null||view.getWidth()==0)return;List<MapMarkerLayout.Marker> quests=new ArrayList<>();List<MapMarkerLayout.Rect> obstacles=new ArrayList<>();
        for(Map.Entry<String,Label> entry:markers.entrySet()){
            String id=entry.getKey();Point p=map.toScreenPoint(entry.getValue().getPosition());if(p==null)continue;float[] size=markerSizes.get(id);
            MapMarkerLayout.Rect r=new MapMarkerLayout.Rect(p.x-size[0]/2,p.y-size[1],size[0],size[1]);
            if(id.startsWith("quest:"))quests.add(new MapMarkerLayout.Marker(id,r,id.equals(selectedId)?1:0));else obstacles.add(r);
        }
        Map<String,double[]> offsets=MapMarkerLayout.place(quests,obstacles,new MapMarkerLayout.Rect(0,top.getHeight(),view.getWidth(),Math.max(1,view.getHeight()-top.getHeight()-sheet.getHeight())),a.dp(8));
        connectors.clear();
        for(Map.Entry<String,double[]> entry:offsets.entrySet()){
            Label label=markers.get(entry.getKey());double[] off=entry.getValue();label.changePixelOffset((float)off[0],(float)off[1]);
            if(Math.hypot(off[0],off[1])>1){Point p=map.toScreenPoint(label.getPosition());connectors.add(new float[]{p.x,p.y,(float)(p.x+off[0]),(float)(p.y+off[1])});}
        }lines.invalidate();
    }
    void select(String id){
        selectedId=id;food=null;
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
    void questPreview(JSONObject q){selected=q;selectedKind="quest";selectedId="quest:"+q.optString("id")+"-";detent=1;renderSheet();refreshMarkers();}
    void renderSheet(){
        sheet.removeAllViews();LinearLayout header=a.row();Button handle=a.button("━",UiActivity.WHITE,UiActivity.SUB,()->{detent=(detent+1)%3;renderSheet();});
        handle.setContentDescription("하단 목록 펼치기 또는 접기");sheet.addView(handle,new LinearLayout.LayoutParams(-1,a.dp(24)));
        final float[] down={0};handle.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN)down[0]=e.getY();if(e.getAction()==MotionEvent.ACTION_UP){float delta=e.getY()-down[0];if(Math.abs(delta)>a.dp(12)){detent=Math.max(0,Math.min(2,detent+(delta<0?1:-1)));renderSheet();return true;}v.performClick();return true;}return true;});
        String title=selectedKind.equals("quest")&&selected!=null?selected.optString("title"):selectedKind.equals("building")&&selected!=null?CampusData.title(selected):selectedKind.equals("food")&&food!=null?food.name:selectedKind.equals("lost")&&selected!=null?selected.optString("name",selected.optString("title")):selectedKind.equals("stop")?"교내순환 셔틀":lostOnly?"분실물 위치 안내":"내 주변 퀘스트 "+a.campus.quests.quests.size();
        header.addView(a.text(title,17,UiActivity.INK,true),new LinearLayout.LayoutParams(0,-2,1));
        header.addView(a.button("×",UiActivity.WHITE,UiActivity.SUB,()->closeSheet()));sheet.addView(header);
        if(detent>0){LinearLayout c=a.column();sheet.addView(a.scroll(c),new LinearLayout.LayoutParams(-1,0,1));
            if(selectedKind.equals("quest")&&selected!=null){a.note(c,QuestStore.mode(selected)+" · "+selected.optInt("reward")+"원 · 학생회관 기준 "+selected.optInt("distance")+"m");a.action(c,"상세 보기",()->a.quests.detail(selected));}
            else if(selectedKind.equals("building")&&selected!=null){a.note(c,"캠퍼스 건물 대표 좌표");a.action(c,"길찾기",()->directions(selected.optString("name"),selected.optDouble("latitude"),selected.optDouble("longitude")));}
            else if(selectedKind.equals("food")&&food!=null)foodSheet(c);
            else if(selectedKind.equals("stop")||filter==4){shuttleText=a.text(status,14,UiActivity.SUB,false);c.addView(shuttleText);shuttleSummary();}
            else if(selectedKind.equals("lost")&&selected!=null){
                a.note(c,selected.optString("building",selected.optString("location_name"))+" "+selected.optString("room"));a.note(c,selected.optString("custody_note",selected.optString("description")));
                JSONObject record=selected;String id=selectedId;
                a.action(c,"상세 보기",()->{if(id.startsWith("center:")){LinearLayout info=a.page();a.lostFound.center(info,record);a.dialog("분실물센터",info).show();}else a.lostFound.detail(record,id.startsWith("found:"));});
            }else if(lostOnly)a.action(c,"분실물 목록 보기",()->a.showTab("lostFound"));
            else{
                a.note(c,"학생회관 기준 · 시연 퀘스트");a.action(c,"전체 보기",()->a.showTab("quests"));
                a.chips(c,new String[]{"전체","선착순","결과 보상"},questMode,i->{questMode=i;renderSheet();});
                a.action(c,highReward?"보상 높은순":"가까운순",()->{highReward=!highReward;renderSheet();});
                List<JSONObject> qs=new ArrayList<>(a.campus.quests.quests);qs.removeIf(q->questMode==1&&!q.optString("mode").equals("firstCome")||questMode==2&&!q.optString("mode").equals("resultReward"));
                qs.sort((x,y)->highReward?Integer.compare(y.optInt("reward"),x.optInt("reward")):Integer.compare(x.optInt("distance"),y.optInt("distance")));
                for(JSONObject q:qs)a.action(c,q.optString("title")+" · "+q.optInt("reward")+"원",()->a.quests.detail(q));
                a.action(c,"퀘스트 등록",()->a.quests.create());a.action(c,"내 퀘스트",()->a.quests.myQuests());
            }
        }else a.note(sheet,selectedKind.isEmpty()?"학생회관 기준 · 위로 펼쳐서 살펴보세요":"위로 펼쳐 상세 정보를 확인하세요.");
        int height=a.dp(detent==0?105:detent==1?280:470);if(view.getHeight()>0)height=Math.min(height,(int)(view.getHeight()*.7));
        FrameLayout.LayoutParams sp=(FrameLayout.LayoutParams)sheet.getLayoutParams();sp.height=height;sheet.setLayoutParams(sp);view.post(this::positionControls);
    }
    void foodSheet(LinearLayout c){
        DiningScreen d=a.restaurants();
        LinearLayout dates=a.row();dates.addView(a.button("‹",()->{d.changeDate(-1);renderSheet();}));TextView date=a.text(d.date.toString(),15,UiActivity.INK,true);date.setGravity(17);dates.addView(date,new LinearLayout.LayoutParams(0,a.dp(44),1));dates.addView(a.button("›",()->{d.changeDate(1);renderSheet();}));c.addView(dates);
        for(String[] meal:new String[][]{{"BREAKFAST","아침"},{"LUNCH","점심"},{"DINNER","저녁"}}){a.section(c,meal[1]+" · "+a.dining.hours(food,d.date,meal[0],false));List<JSONObject> rows=a.dining.menus(food,d.date,meal[0],false);for(JSONObject m:rows)d.menu(c,m);if(rows.isEmpty())a.note(c,"등록된 메뉴가 없어요");}
        if(a.dining.hasFoodCourt(food)){a.section(c,"푸드코트");for(JSONObject m:a.dining.menus(food,d.date,"",true))d.menu(c,m);}
        a.action(c,"식당 탭에서 보기",()->a.showTab("dining"));a.action(c,"길찾기",()->directions(food.name,food.lat,food.lng));
    }
    void positionControls(){
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)locate.getLayoutParams();lp.bottomMargin=sheet.getHeight()+a.dp(16);locate.setLayoutParams(lp);
        if(map!=null){map.getLogo().setPosition(Gravity.LEFT|Gravity.BOTTOM,a.dp(10),sheet.getHeight()+a.dp(10));layoutMarkers();}
    }
    boolean closeSheet(){boolean was=detent>0||!selectedKind.isEmpty()||lostOnly;selected=null;food=null;selectedKind="";selectedId="";lostOnly=false;filter=0;detent=0;renderSheet();refreshMarkers();restartShuttle();return was;}
    void zoom(int delta){if(map!=null)map.moveCamera(CameraUpdateFactory.zoomTo(Math.max(10,Math.min(21,map.getZoomLevel()+delta))));}
    void focus(double lat,double lng){if(map!=null)map.moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(lat,lng),18));}
    void directions(String title,double lat,double lng){a.open("https://map.kakao.com/link/to/"+android.net.Uri.encode(title)+","+lat+","+lng);}
    void chooseBuilding(UiActivity.Done<JSONObject> selected){
        LinearLayout c=a.page();EditText search=a.input(c,"건물 이름 또는 동 번호 검색",false);LinearLayout results=a.column();c.addView(results);AlertDialog d=a.dialog("건물 선택",c);
        Runnable render=()->{results.removeAllViews();List<JSONObject> matches=search.getText().toString().trim().isEmpty()?allBuildings():a.campus.search(search.getText().toString());
            for(JSONObject b:matches)a.action(results,CampusData.title(b),()->{selected.accept(b);d.dismiss();});};
        search.addTextChangedListener(QuestScreen.watch(render));render.run();d.show();
    }
    List<JSONObject> allBuildings(){List<JSONObject> rows=new ArrayList<>();for(int i=0;i<a.campus.buildings.length();i++)rows.add(a.campus.buildings.optJSONObject(i));rows.sort(Comparator.comparing(b->b.optString("name")));return rows;}
    void start(){if(active)return;active=true;ensureMap();mapView.resume();startLocation();restartShuttle();clock.post(frame);}
    void stop(){
        active=false;generation++;requesting=false;pendingFocus=false;clock.removeCallbacksAndMessages(null);locations.removeUpdates(this);sensors.unregisterListener(this);location=null;heading=null;
        if(user!=null){user.remove();user=null;}if(tracker!=null)tracker.clear();for(Label l:vehicles.values())l.remove();vehicles.clear();if(loadedMap)mapView.pause();
    }
    void destroy(){stop();++mapGeneration;shuttleNetwork.shutdownNow();mapView.finish();}
    boolean trackShuttle(){return active&&!lostOnly&&(filter==0||filter==4)&&tracker!=null;}
    void restartShuttle(){clock.removeCallbacks(poll);generation++;requesting=false;if(tracker!=null)tracker.clear();for(Label label:vehicles.values())label.remove();vehicles.clear();if(trackShuttle())clock.post(poll);}
    private final Runnable poll=new Runnable(){public void run(){if(!trackShuttle())return;fetchShuttle();clock.postDelayed(this,5000);}};
    void fetchShuttle(){
        if(requesting)return;requesting=true;int id=generation;
        shuttleNetwork.execute(()->{JSONObject feed=null;String error=null;HttpURLConnection conn=null;
            try{conn=(HttpURLConnection)new URL("https://chajajwo-web-mu.vercel.app/api/shuttle?route=41946").openConnection();conn.setUseCaches(false);conn.setConnectTimeout(7000);conn.setReadTimeout(7000);if(conn.getResponseCode()!=200)throw new Exception();
                try(java.io.InputStream in=conn.getInputStream()){feed=new JSONObject(AppData.read(in));}if(!CircularTracker.validFeed(feed,System.currentTimeMillis()))throw new Exception();
            }catch(Exception e){error="실시간 위치를 불러오지 못했어요";}finally{if(conn!=null)conn.disconnect();}
            JSONObject result=feed;String message=error;a.runOnUiThread(()->{if(id!=generation||!active)return;requesting=false;
                try{if(message!=null)throw new Exception();tracker.update(result.getJSONArray("vehicles"),SystemClock.elapsedRealtime()/1000.0);queriedAt=Instant.parse(result.getString("checkedAt")).toEpochMilli();
                    status=result.getJSONArray("vehicles").length()==0?"제공된 차량 위치가 없어요":tracker.positions(SystemClock.elapsedRealtime()/1000.0).isEmpty()?"위치 신뢰도 확인 중":"교내순환 · 실시간 기반 추정 위치";
                }catch(Exception e){tracker.clear();status="실시간 위치를 불러오지 못했어요";}shuttleSummary();
            });
        });
    }
    void shuttleSummary(){if(shuttleText==null)return;StringBuilder s=new StringBuilder(status+"\n운행사 노선도 기반 추정 위치 · 실제 GPS와 도착시간이 아닙니다.");
        if(queriedAt>0)s.append("\n서버 조회: ").append(Instant.ofEpochMilli(queriedAt).atZone(AppData.SEOUL).toLocalTime().withNano(0));
        if(tracker!=null)for(CircularTracker.Position p:tracker.positions(SystemClock.elapsedRealtime()/1000.0))s.append("\n차량 ").append(p.id).append(" · 다음 ").append(p.nextStop).append(p.movementAge<0?" · 이동 확인 대기":" · 마지막 이동 확인 "+(int)p.movementAge+"초 전");
        shuttleText.setText(s.toString());
    }
    final Runnable frame=new Runnable(){public void run(){if(!active)return;
        if(map!=null&&layer!=null&&trackShuttle()){
            Set<String> seen=new HashSet<>();for(CircularTracker.Position p:tracker.positions(SystemClock.elapsedRealtime()/1000.0)){
                seen.add(p.id);Label label=vehicles.get(p.id);if(label==null){label=layer.addLabel(LabelOptions.from("bus:"+p.id,LatLng.from(p.point.lat,p.point.lng)).setStyles(LabelStyle.from(icon("▣",UiActivity.BLUE)).setApplyDpScale(false).setAnchorPoint(.5f,.5f)).setTransform(TransformMethod.AbsoluteRotation).setClickable(false));vehicles.put(p.id,label);}
                label.moveTo(LatLng.from(p.point.lat,p.point.lng));label.rotateTo((float)p.bearing);
            }for(String id:new ArrayList<>(vehicles.keySet()))if(!seen.contains(id)){vehicles.remove(id).remove();}
        }if(moving)layoutMarkers();clock.postDelayed(this,50);
    }};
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
        location=fix;updateUser();if(pendingFocus){pendingFocus=false;focus(fix.getLatitude(),fix.getLongitude());}
    }
    void updateUser(){
        if(map==null||layer==null||location==null)return;
        if(user==null)user=layer.addLabel(LabelOptions.from("user",LatLng.from(location.getLatitude(),location.getLongitude())).setStyles(LabelStyle.from(icon("▲",0xFF1E7BE0)).setApplyDpScale(false).setAnchorPoint(.5f,.5f)).setTransform(TransformMethod.AbsoluteRotation).setClickable(false));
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

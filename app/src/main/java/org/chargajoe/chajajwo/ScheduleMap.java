package org.chargajoe.chajajwo;

import android.graphics.*;
import android.view.Gravity;
import android.widget.*;
import com.kakao.vectormap.*;
import com.kakao.vectormap.camera.*;
import com.kakao.vectormap.label.*;
import org.json.JSONObject;

/** Geographic preview only: never invent a walking path or travel time. */
final class ScheduleMap extends FrameLayout {
    final MapView mapView;private final UiActivity activity;
    ScheduleMap(UiActivity a,JSONObject from,JSONObject to){super(a);activity=a;setBackground(a.shape(BuildingActivity.MINT,18));setClipToOutline(true);setContentDescription("선택한 건물과 다음 수업 건물 위치");mapView=new MapView(a);addView(mapView,new LayoutParams(-1,-1));mapView.setFinishManually(true);
        mapView.start(new MapLifeCycleCallback(){public void onMapDestroy(){}public void onMapError(Exception e){a.runOnUiThread(()->{mapView.setVisibility(GONE);TextView t=a.text("지도 연결을 확인해 주세요. 아래 길찾기에서 위치를 확인할 수 있어요.",14,UiActivity.SUB,false);t.setGravity(Gravity.CENTER);t.setPadding(a.dp(20),0,a.dp(20),0);addView(t,new LayoutParams(-1,-1));});}},new KakaoMapReadyCallback(){public void onMapReady(KakaoMap map){LabelLayer layer=map.getLabelManager().addLayer(LabelLayerOptions.from("schedule").setCompetitionType(CompetitionType.None));add(layer,from,BuildingActivity.GREEN);if(to!=null)add(layer,to,UiActivity.BLUE);if(to==null)map.moveCamera(CameraUpdateFactory.newCenterPosition(LatLng.from(from.optDouble("latitude"),from.optDouble("longitude")),16));else map.moveCamera(CameraUpdateFactory.fitMapPoints(new LatLng[]{LatLng.from(from.optDouble("latitude"),from.optDouble("longitude")),LatLng.from(to.optDouble("latitude"),to.optDouble("longitude"))},a.dp(50)));map.getLogo().setPosition(MapGravity.LEFT|MapGravity.BOTTOM,a.dp(8),a.dp(8));}public LatLng getPosition(){return LatLng.from(from.optDouble("latitude"),from.optDouble("longitude"));}public int getZoomLevel(){return 16;}});mapView.resume();
    }
    void add(LabelLayer layer,JSONObject b,int color){String name=b.optString("name");int width=activity.dp(Math.min(200,Math.max(90,name.length()*12+24))),height=activity.dp(44);Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bitmap);Paint p=new Paint(3);p.setColor(color);c.drawRoundRect(0,0,width,height,activity.dp(12),activity.dp(12),p);p.setColor(UiActivity.WHITE);p.setTextSize(activity.dp(13));p.setTextAlign(Paint.Align.CENTER);while(p.measureText(name)>width-activity.dp(10)&&name.length()>1)name=name.substring(0,name.length()-1);c.drawText(name,width/2f,activity.dp(27),p);layer.addLabel(LabelOptions.from(b.optString("id"),LatLng.from(b.optDouble("latitude"),b.optDouble("longitude"))).setStyles(LabelStyle.from(bitmap).setApplyDpScale(false).setAnchorPoint(.5f,1)));}
    void resume(){mapView.resume();}void pause(){mapView.pause();}void close(){mapView.finish();}
}

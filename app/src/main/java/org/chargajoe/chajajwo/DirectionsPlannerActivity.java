package org.chargajoe.chajajwo;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import org.json.JSONObject;

/** Building-to-building routing, with an offline searchable endpoint catalog. */
public final class DirectionsPlannerActivity extends UiActivity {
    BuildingCatalog catalog;JSONObject origin,destination;DirectionsURL.Transport mode=DirectionsURL.Transport.WALK;
    private LinearLayout shell;private Dialog picker;
    static void open(Context context,JSONObject destination){
        Intent intent=new Intent(context,DirectionsPlannerActivity.class);
        if(destination!=null)intent.putExtra("destination_id",BuildingCatalog.text(destination,"id"));context.startActivity(intent);
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        try{catalog=new BuildingCatalog(CampusData.array(this,"campus_buildings.json"));}
        catch(Exception e){catalog=new BuildingCatalog(new org.json.JSONArray());}
        destination=catalog.find(saved==null?getIntent().getStringExtra("destination_id"):saved.getString("destination_id"));
        if(saved==null)origin=catalog.find(getIntent().getStringExtra("origin_id"));
        if(saved!=null){origin=catalog.find(saved.getString("origin_id"));try{mode=DirectionsURL.Transport.valueOf(saved.getString("mode","WALK"));}catch(Exception ignored){}}
        shell=column();insetScreen(shell);render();
    }
    String route(){return origin!=null&&destination!=null&&!BuildingCatalog.text(origin,"id").equals(BuildingCatalog.text(destination,"id"))?DirectionsURL.route(DirectionsURL.Endpoint.building(origin),DirectionsURL.Endpoint.building(destination),mode):null;}
    static void open(Context context,JSONObject origin,JSONObject destination){context.startActivity(new Intent(context,DirectionsPlannerActivity.class).putExtra("origin_id",BuildingCatalog.text(origin,"id")).putExtra("destination_id",BuildingCatalog.text(destination,"id")));}
    void render(){
        shell.removeAllViews();Button close=button("닫기",this::finish);close.setPadding(0,0,0,0);toolbar(shell,"건물 간 길찾기",null,close);
        LinearLayout page=page();shell.addView(scroll(page),new LinearLayout.LayoutParams(-1,0,1));
        section(page,"어디에서 어디로 갈까요?");
        endpoint(page,true);endpoint(page,false);
        Button swap=action(page,"출발·도착 바꾸기",()->{JSONObject previous=origin;origin=destination;destination=previous;render();});swap.setEnabled(origin!=null||destination!=null);
        TextView hint=text(origin!=null&&destination!=null&&route()==null?"출발지와 도착지가 같아요. 서로 다른 위치의 건물을 선택해주세요.":"건물 이름이나 동 번호로 검색할 수 있어요.",14,origin!=null&&destination!=null&&route()==null?ORANGE:SUB,false);hint.setPadding(0,dp(12),0,dp(10));page.addView(hint);
        if(catalog.rows.length()==0)note(page,"건물 목록을 불러오지 못했어요. 앱을 다시 실행한 뒤 확인해주세요.");
        section(page,"이동 수단");LinearLayout modes=row();
        for(DirectionsURL.Transport option:DirectionsURL.Transport.values()){
            Button b=button(option.title,mode==option?TEAL:WHITE,mode==option?WHITE:INK,()->{mode=option;render();});
            b.setTextSize(14);b.setSingleLine(true);b.setPadding(dp(6),0,dp(6),0);
            b.setSelected(mode==option);modes.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
        }page.addView(modes);
        LinearLayout footer=column();footer.setPadding(dp(16),dp(8),dp(16),dp(16));
        Button show=action(footer,"경로 보기",()->DirectionsActivity.open(this,route(),BuildingCatalog.title(origin)+" → "+BuildingCatalog.title(destination)));
        show.setEnabled(route()!=null);show.setAlpha(show.isEnabled()?1:.45f);shell.addView(footer);
    }
    private void endpoint(LinearLayout page,boolean start){
        JSONObject b=start?origin:destination;String title=start?"출발 건물":"도착 건물";
        section(page,title);Button select=button(b==null?"건물을 선택해주세요":BuildingCatalog.title(b),WHITE,b==null?SUB:INK,()->choose(start));
        select.setContentDescription(title+" · "+select.getText());page.addView(select,new LinearLayout.LayoutParams(-1,dp(64)));
    }
    private void choose(boolean start){
        picker=new Dialog(this);picker.requestWindowFeature(Window.FEATURE_NO_TITLE);LinearLayout layout=column();layout.setPadding(dp(16),dp(12),dp(16),dp(12));
        Button cancel=button("취소",()->picker.dismiss());cancel.setPadding(0,0,0,0);toolbar(layout,(start?"출발 건물":"도착 건물")+" 선택",null,cancel);
        EditText query=searchField(layout,"건물 이름 또는 동 번호",BG);LinearLayout results=column();ScrollView list=scroll(results);layout.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        Runnable refresh=()->{
            results.removeAllViews();List<JSONObject> matches=query.getText().toString().trim().isEmpty()?catalog.all():catalog.search(query.getText().toString());
            if(matches.isEmpty())note(results,catalog.rows.length()==0?"건물 목록을 불러오지 못했어요":"검색 결과가 없어요. 다른 이름이나 동 번호로 검색해주세요.");
            for(JSONObject b:matches){
                Button option=button(BuildingCatalog.title(b),WHITE,INK,()->{if(start)origin=b;else destination=b;picker.dismiss();render();});option.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                JSONObject selected=start?origin:destination;option.setSelected(selected!=null&&BuildingCatalog.text(b,"id").equals(BuildingCatalog.text(selected,"id")));
                results.addView(option,new LinearLayout.LayoutParams(-1,dp(56)));divider(results,LINE);
            }
        };query.addTextChangedListener(QuestScreen.watch(refresh));refresh.run();picker.setContentView(layout);picker.show();
        if(picker.getWindow()!=null)picker.getWindow().setLayout(-1,-1);
    }
    @Override public void onSaveInstanceState(Bundle saved){super.onSaveInstanceState(saved);saved.putString("origin_id",BuildingCatalog.text(origin,"id"));saved.putString("destination_id",BuildingCatalog.text(destination,"id"));saved.putString("mode",mode.name());}
    @Override public void onDestroy(){if(picker!=null)picker.dismiss();super.onDestroy();}
}

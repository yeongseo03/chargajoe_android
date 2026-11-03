package org.chargajoe.chajajwo;

import android.app.*;
import android.text.*;
import android.widget.*;
import java.util.*;
import org.json.*;

final class QuestScreen {
    final MainActivity a;final LinearLayout view,list,controls;
    String query="";int category=0,mode=0;boolean highReward;
    QuestScreen(MainActivity a){
        this.a=a;view=a.column();LinearLayout header=a.page();a.title(header,"퀘스트");a.note(header,"오가는 길에, 작은 도움\n캠퍼스의 부탁을 해결하고 보상을 받아보세요");
        LinearLayout buttons=a.row();buttons.addView(a.button("내 퀘스트",this::myQuests),new LinearLayout.LayoutParams(0,a.dp(44),1));buttons.addView(a.button("+ 등록",this::create),new LinearLayout.LayoutParams(0,a.dp(44),1));header.addView(buttons);
        EditText search=a.input(header,"퀘스트·장소 검색",false);search.addTextChangedListener(watch(()->{query=search.getText().toString();renderList();}));
        controls=a.column();header.addView(controls);view.addView(header);list=a.page();view.addView(a.scroll(list),new LinearLayout.LayoutParams(-1,0,1));render();
    }
    static TextWatcher watch(Runnable changed){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){changed.run();}public void afterTextChanged(Editable e){}};}
    void render(){
        controls.removeAllViews();a.chips(controls,new String[]{"전체","인쇄·전달","분실물 찾기","심부름"},category,i->{category=i;render();});
        a.chips(controls,new String[]{"전체","선착순","결과 보상"},mode,i->{mode=i;render();});
        a.action(controls,highReward?"보상 높은순 ↕":"가까운순 ↕",()->{highReward=!highReward;render();});renderList();
    }
    List<JSONObject> rows(){
        List<JSONObject> result=new ArrayList<>();String[] cats={"","printDelivery","lost","errand"},modes={"","firstCome","resultReward"};
        for(JSONObject q:a.campus.quests.quests){
            if(category>0&&!q.optString("category").equals(cats[category])||mode>0&&!q.optString("mode").equals(modes[mode]))continue;
            if(!(q.optString("title")+q.optString("place")+q.optString("building")).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT).trim()))continue;result.add(q);
        }
        result.sort((x,y)->{int c=highReward?Integer.compare(y.optInt("reward"),x.optInt("reward")):0;if(c==0)c=Integer.compare(x.optInt("distance"),y.optInt("distance"));return c==0?x.optString("id").compareTo(y.optString("id")):c;});return result;
    }
    void renderList(){
        list.removeAllViews();List<JSONObject> rows=rows();a.note(list,"퀘스트 "+rows.size()+"개");for(JSONObject q:rows)card(list,q);
        if(rows.isEmpty())a.note(list,"조건에 맞는 퀘스트가 없어요. 검색어나 필터를 바꿔보세요.");
        a.note(list,"학생회관 기준 거리 · 시연 퀘스트\n등록·수락·제출 기록은 앱 실행 중에만 유지돼요.");
    }
    void card(LinearLayout parent,JSONObject q){
        LinearLayout c=a.card(parent);a.note(c,QuestStore.category(q)+" · "+QuestStore.mode(q));a.section(c,q.optString("title"));a.note(c,q.optString("place")+" · "+q.optInt("distance")+"m");
        String state=a.campus.quests.progress.get(q.optString("id"));a.note(c,state==null?"완료 보상":state.equals("accepted")?"수락 완료":"결과 확인 대기");
        c.addView(a.text(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),23,UiActivity.TEAL,true));c.setOnClickListener(v->detail(q));c.setContentDescription(q.optString("title")+", "+q.optInt("reward")+"원");c.setFocusable(true);
    }
    void detail(JSONObject q){
        LinearLayout c=a.page();a.note(c,QuestStore.category(q)+" · "+QuestStore.mode(q));a.title(c,q.optString("title"));a.note(c,q.optString("building")+" · 학생회관 기준 "+q.optInt("distance")+"m");
        a.section(c,String.format(Locale.KOREA,"완료 보상 %,d원",q.optInt("reward")));a.note(c,q.optString("details"));a.note(c,"요청자 · "+q.optString("requester"));a.note(c,"시연 기능 · 실제 매칭·결제·보상 지급은 연결되지 않았어요.");
        AlertDialog d=a.dialog("퀘스트 상세",c);String state=a.campus.quests.progress.get(q.optString("id"));
        if(state!=null)a.note(c,state.equals("accepted")?"수락 완료":"결과 확인 대기");
        else if(q.optString("mode").equals("firstCome"))a.action(c,"퀘스트 수락",()->{if(a.campus.quests.accept(q)){d.dismiss();renderList();detail(q);}});
        else{EditText result=a.input(c,"발견 위치와 결과를 10자 이상 적어주세요",true);a.action(c,"결과 제출",()->{if(!a.campus.quests.submit(q,result.getText().toString())){a.toast("결과를 10자 이상 입력해주세요");return;}d.dismiss();renderList();detail(q);});}
        a.action(c,"지도에서 보기",()->{d.dismiss();a.showTab("home");a.home.focus(q.optDouble("latitude"),q.optDouble("longitude"));a.home.questPreview(q);});d.show();
    }
    void myQuests(){
        LinearLayout c=a.page();for(JSONObject q:a.campus.quests.quests)if(a.campus.quests.progress.containsKey(q.optString("id"))||q.optString("requester").equals("나"))card(c,q);
        if(c.getChildCount()==0)a.note(c,"아직 참여하거나 등록한 퀘스트가 없어요.");a.dialog("내 퀘스트",c).show();
    }
    void create(){
        LinearLayout c=a.page();a.note(c,"시연 등록 · 새 퀘스트와 참여 기록은 앱 실행 중에만 유지됩니다.");
        EditText title=a.input(c,"부탁 제목",false);Spinner category=a.choice(c,new String[]{"인쇄·전달","분실물 찾기","심부름"});Spinner mode=a.choice(c,new String[]{"선착순 1명","결과 보상"});
        EditText reward=a.input(c,"보상 금액 (1~1,000,000원)",false);reward.setInputType(2);EditText details=a.input(c,"자세한 부탁 내용",true);final JSONObject[] building={null};
        TextView selected=a.text("선택한 건물 없음",14,UiActivity.SUB,false);c.addView(selected);
        a.action(c,"건물 선택",()->a.home.chooseBuilding(b->{building[0]=b;selected.setText(CampusData.title(b));}));
        AlertDialog d=a.dialog("퀘스트 등록",c);
        a.action(c,"등록",()->{try{
            if(building[0]==null)throw new IllegalArgumentException("건물을 선택해주세요");JSONObject b=building[0];
            JSONObject q=CampusData.params("id",UUID.randomUUID().toString(),"title",title.getText().toString().trim(),"category",new String[]{"printDelivery","lost","errand"}[category.getSelectedItemPosition()],
                "mode",mode.getSelectedItemPosition()==0?"firstCome":"resultReward","reward",Integer.parseInt(reward.getText().toString()),"place",b.optString("name"),"building",CampusData.title(b),
                "latitude",b.optDouble("latitude"),"longitude",b.optDouble("longitude"),"details",details.getText().toString(),"requester","나",
                "distance",(int)new CircularTracker.Point(37.45925,126.9506).distance(new CircularTracker.Point(b.optDouble("latitude"),b.optDouble("longitude"))));
            if(!QuestStore.valid(q)||details.getText().toString().trim().isEmpty())throw new IllegalArgumentException("제목과 보상 금액을 확인해주세요");
            a.campus.quests.quests.add(0,q);renderList();a.home.refreshMarkers();d.dismiss();
        }catch(Exception e){a.toast(e instanceof NumberFormatException?"보상 금액을 입력해주세요":e.getMessage());}});d.show();
    }
}

package org.chargajoe.chajajwo;

import android.app.*;
import android.text.*;
import android.widget.*;
import android.view.*;
import android.graphics.Typeface;
import java.util.*;
import org.json.*;

final class QuestScreen {
    final MainActivity a;final LinearLayout view,list,controls;
    String query="";int category=0,mode=0;boolean highReward;
    QuestScreen(MainActivity a){
        this.a=a;view=a.column();view.setBackgroundColor(UiActivity.BG);
        a.toolbar(view,"퀘스트",a.iconButton(R.drawable.ic_inbox,"내 퀘스트",UiActivity.TEAL,this::myQuests),a.iconButton(R.drawable.ic_plus,"등록",UiActivity.TEAL,this::create));
        LinearLayout searchBox=a.column();searchBox.setPadding(a.dp(16),0,a.dp(16),a.dp(14));
        EditText search=a.searchField(searchBox,"퀘스트·장소 검색",0xFFE4E4EA);view.addView(searchBox);
        search.addTextChangedListener(watch(()->{query=search.getText().toString();renderList();}));
        LinearLayout body=a.page();body.setPadding(a.dp(20),a.dp(8),a.dp(20),a.dp(24));
        body.addView(a.text("오가는 길에, 작은 도움",22,UiActivity.INK,true));a.gap(body,8);
        body.addView(a.text("캠퍼스의 부탁을 해결하고 보상을 받아보세요",15,UiActivity.SUB,false));a.gap(body,24);
        controls=a.column();body.addView(controls);list=a.column();body.addView(list);view.addView(a.scroll(body),new LinearLayout.LayoutParams(-1,0,1));render();
    }
    static TextWatcher watch(Runnable changed){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){changed.run();}public void afterTextChanged(Editable e){}};}
    void render(){
        controls.removeAllViews();HorizontalScrollView scroll=new HorizontalScrollView(a);scroll.setHorizontalScrollBarEnabled(false);LinearLayout cats=a.row();scroll.addView(cats);
        String[] labels={"전체","인쇄·전달","분실물 찾기","심부름"};int[] icons={R.drawable.ic_grid_2x2,R.drawable.ic_printer,R.drawable.ic_binoculars,R.drawable.ic_shopping_bag};
        for(int i=0;i<labels.length;i++){final int index=i;Button b=a.button(labels[i],category==i?UiActivity.TEAL:UiActivity.WHITE,category==i?UiActivity.WHITE:UiActivity.TEAL,()->{category=index;render();});b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);a.leadingIcon(b,icons[i],18,category==i?UiActivity.WHITE:UiActivity.TEAL);b.setSelected(category==i);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(44));lp.rightMargin=a.dp(8);cats.addView(b,lp);}controls.addView(scroll);a.gap(controls,20);
        a.segments(controls,new String[]{"전체","선착순","결과 보상"},mode,i->{mode=i;render();});a.gap(controls,20);renderList();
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
        list.removeAllViews();List<JSONObject> rows=rows();LinearLayout summary=a.row();summary.addView(a.text("퀘스트 "+rows.size()+"개",17,UiActivity.INK,true),new LinearLayout.LayoutParams(0,a.dp(22),1));
        Button sort=a.button(highReward?"보상 높은순":"가까운순",0,UiActivity.SUB,()->{highReward=!highReward;renderList();});sort.setPadding(a.dp(6),0,0,0);a.leadingIcon(sort,R.drawable.ic_arrow_up_down,18,UiActivity.SUB);summary.addView(sort,new LinearLayout.LayoutParams(-2,a.dp(22)));list.addView(summary);for(JSONObject q:rows)card(list,q);
        if(rows.isEmpty())a.note(list,"조건에 맞는 퀘스트가 없어요. 검색어나 필터를 바꿔보세요.");
        a.note(list,"학생회관 기준 거리 · 시연 퀘스트\n등록·수락·제출 기록은 앱 실행 중에만 유지돼요.");
    }
    void card(LinearLayout parent,JSONObject q){
        int color=accent(q);LinearLayout c=a.column();android.graphics.drawable.GradientDrawable bg=a.shape(UiActivity.WHITE,22);bg.setStroke(a.dp(1),(color&0x00FFFFFF)|0x20000000);c.setBackground(bg);c.setClipToOutline(true);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=a.dp(16);parent.addView(c,cp);
        LinearLayout head=a.row();head.setPadding(a.dp(16),a.dp(16),a.dp(16),a.dp(16));head.setBackground(a.shape((color&0x00FFFFFF)|0x17000000,22));
        ImageView symbol=a.image(symbol(q),26,color);symbol.setBackground(a.shape(UiActivity.WHITE,16));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(54),a.dp(54));ip.rightMargin=a.dp(12);head.addView(symbol,ip);
        LinearLayout labels=a.column();labels.addView(a.text(QuestStore.category(q),15,color,true));a.gap(labels,4);labels.addView(a.text(QuestStore.mode(q),12,color,false));head.addView(labels,new LinearLayout.LayoutParams(0,-2,1));head.addView(a.image(R.drawable.ic_arrow_up_right,19,color),new LinearLayout.LayoutParams(a.dp(20),a.dp(24)));c.addView(head);
        LinearLayout body=a.column();body.setPadding(a.dp(18),a.dp(18),a.dp(18),a.dp(18));TextView title=a.text(q.optString("title"),17,UiActivity.INK,true);title.setLineSpacing(a.dp(3),1);body.addView(title);a.gap(body,12);
        TextView place=a.text(q.optString("place")+" · "+q.optInt("distance")+"m",12,UiActivity.SUB,false);a.leadingIcon(place,R.drawable.ic_map_pin,14,UiActivity.SUB);body.addView(place);a.gap(body,12);
        String state=a.campus.quests.progress.get(q.optString("id"));LinearLayout footer=a.row();footer.addView(a.text(state==null?"완료 보상":state.equals("accepted")?"수락 완료":"결과 확인 대기",12,UiActivity.SUB,false),new LinearLayout.LayoutParams(0,-2,1));footer.addView(a.text(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),20,color,true));body.addView(footer);c.addView(body);
        c.setOnClickListener(v->detail(q));c.setContentDescription(q.optString("title")+", "+q.optInt("reward")+"원");c.setFocusable(true);
    }
    static int accent(JSONObject q){return q.optString("category").equals("lost")?0xFF1E7BE0:q.optString("category").equals("errand")?0xFFAD5B20:UiActivity.TEAL;}
    static int symbol(JSONObject q){return q.optString("category").equals("lost")?R.drawable.ic_binoculars:q.optString("category").equals("errand")?R.drawable.ic_shopping_bag:R.drawable.ic_printer;}
    void compactRow(LinearLayout parent,JSONObject q){
        LinearLayout row=a.row();row.setGravity(Gravity.TOP);row.setPadding(0,a.dp(14),0,a.dp(14));ImageView symbol=a.image(symbol(q),20,accent(q));symbol.setBackground(a.shape(UiActivity.BG,13));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(45),a.dp(45));ip.rightMargin=a.dp(12);row.addView(symbol,ip);
        LinearLayout body=a.column();TextView title=a.text(q.optString("title"),15,UiActivity.INK,true);title.setMaxLines(2);body.addView(title);a.gap(body,6);body.addView(a.text(q.optString("place")+" · "+q.optInt("distance")+"m",12,UiActivity.SUB,false));a.gap(body,6);LinearLayout foot=a.row();foot.addView(a.text(QuestStore.mode(q),11,accent(q),true),new LinearLayout.LayoutParams(0,-2,1));foot.addView(a.text(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),15,UiActivity.TEAL,true));body.addView(foot);row.addView(body,new LinearLayout.LayoutParams(0,-2,1));row.setContentDescription(q.optString("title"));row.setFocusable(true);row.setOnClickListener(v->detail(q));parent.addView(row);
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

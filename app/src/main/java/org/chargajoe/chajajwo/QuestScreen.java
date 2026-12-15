package org.chargajoe.chajajwo;

import android.app.*;
import android.text.*;
import android.widget.*;
import android.view.*;
import android.graphics.Typeface;
import java.util.*;
import org.json.*;

final class QuestScreen {
    final MainActivity a;final LinearLayout view,list,controls,recommendations;
    private final Set<String> visited = new HashSet<>();
    private JSONObject pendingVisit;
    String query="";int category=0,mode=0;boolean highReward;
    QuestScreen(MainActivity a){
        this.a=a;view=a.column();view.setBackgroundColor(UiActivity.BG);
        a.toolbar(view,"캠퍼스 퀘스트",a.iconButton(R.drawable.ic_inbox,"내 퀘스트",UiActivity.TEAL,this::myQuests),a.iconButton(R.drawable.ic_plus,"퀘스트 의뢰하기",UiActivity.TEAL,this::create));
        LinearLayout searchBox=a.column();searchBox.setPadding(a.dp(16),0,a.dp(16),a.dp(14));
        EditText search=a.searchField(searchBox,"퀘스트·장소 검색",0xFFE4E4EA);view.addView(searchBox);
        search.addTextChangedListener(watch(()->{query=search.getText().toString();renderList();}));
        LinearLayout body=a.page();body.setPadding(a.dp(20),a.dp(8),a.dp(20),a.dp(24));
        LinearLayout shortcuts=a.card(body);
        a.groupRow(shortcuts,"보물 도감 열기",R.drawable.ic_package,()->a.home.openDex());
        a.divider(shortcuts,UiActivity.LINE);
        a.groupRow(shortcuts,"의뢰 위치 지도",R.drawable.ic_map_pin,()->{a.showTab("home");a.home.chooseFilter(HomeMap.QUEST_FILTER);});
        a.divider(shortcuts,UiActivity.LINE);
        a.groupRow(shortcuts,"퀘스트 의뢰하기",R.drawable.ic_plus,this::create);
        recommendations=a.column();body.addView(recommendations);
        controls=a.column();body.addView(controls);list=a.column();body.addView(list);view.addView(a.scroll(body),new LinearLayout.LayoutParams(-1,0,1));render();
    }
    static TextWatcher watch(Runnable changed){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){changed.run();}public void afterTextChanged(Editable e){}};}
    private boolean loading,mutating;private long loaded;private String error="";
    void refresh(boolean force){
        if(loading||!force&&loaded>0&&android.os.SystemClock.elapsedRealtime()-loaded<30000)return;
        loading=true;renderList();if(a.home!=null)a.home.questFeedChanged();
        String user=a.service.userId();boolean signedIn=a.service.signedIn();
        a.async(()->a.service.array("quest_feed",CampusData.params("p_mine",false),signedIn),rows->{
            if(a.quests!=this||!user.equals(a.service.userId()))return;
            try{a.campus.quests.replace(rows);error="";loaded=android.os.SystemClock.elapsedRealtime();}
            catch(Exception e){error=e.getMessage();}
            loading=false;renderList();if(a.home!=null)a.home.questFeedChanged();
        },message->{if(a.quests!=this||!user.equals(a.service.userId()))return;loading=false;error=message;renderList();if(a.home!=null)a.home.questFeedChanged();});
    }
    String mapStatus(){
        if(loading)return "의뢰를 불러오는 중이에요";
        if(!error.isEmpty())return "최신 의뢰를 확인하지 못했어요";
        return "지도에서 핀을 누르면 의뢰 내용을 볼 수 있어요";
    }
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
        renderRecommendations();
        list.removeAllViews();List<JSONObject> rows=rows();LinearLayout summary=a.row();summary.addView(a.text("퀘스트 "+rows.size()+"개",17,UiActivity.INK,true),new LinearLayout.LayoutParams(0,a.dp(22),1));
        Button sort=a.button(highReward?"보상 높은순":"가까운순",0,UiActivity.SUB,()->{highReward=!highReward;renderList();});sort.setPadding(a.dp(6),0,0,0);a.leadingIcon(sort,R.drawable.ic_arrow_up_down,18,UiActivity.SUB);summary.addView(sort,new LinearLayout.LayoutParams(-2,a.dp(22)));list.addView(summary);for(JSONObject q:rows)card(list,q);
        if(rows.isEmpty()&&!loading&&error.isEmpty())a.note(list,a.campus.quests.quests.isEmpty()?"아직 등록된 의뢰가 없어요.":"조건에 맞는 퀘스트가 없어요.");
        a.note(list,"학생회관 기준 거리 · 서버에 등록된 퀘스트");if(loading)a.note(list,"불러오는 중…");if(!error.isEmpty()){a.note(list,error);a.action(list,"다시 불러오기",()->refresh(true));}
    }
    private void renderRecommendations(){
        recommendations.removeAllViews();
        LinearLayout card=a.card(recommendations);
        a.section(card,"수업 사이 추천 퀘스트");
        QuestRoute route=QuestRoute.next(new CampusPlanner(a).classes(),a.campus.catalog,java.time.ZonedDateTime.now(AppData.SEOUL));
        if(route==null){
            a.note(card,"같은 요일에 연달아 듣는 수업 두 개의 시간과 건물을 저장하면 이동 중 들를 만한 의뢰를 보여드려요.");
        }else{
            a.note(card,String.format(Locale.KOREA,"%d/%d %s요일 %s · %d분 여유",route.departure.getMonthValue(),route.departure.getDayOfMonth(),CampusPlanner.day(CampusPlanner.weekday(route.departure)),CampusPlanner.time(route.departure.getHour()*60+route.departure.getMinute()),route.availableMinutes));
            a.note(card,route.from.optString("name")+" → "+route.to.optString("name"));
            if(loading||!error.isEmpty())a.note(card,loading?"추천할 의뢰를 불러오는 중이에요.":"최신 의뢰를 가져오면 추천을 확인할 수 있어요.");
            else {
                List<QuestRoute.Match> matches=route.matches(a.campus.quests.quests);
                if(matches.isEmpty())a.note(card,"이 동선 주변에서 참여할 수 있는 의뢰가 없어요.");
                for(QuestRoute.Match match:matches.subList(0,Math.min(3,matches.size()))){
                    a.divider(card,UiActivity.LINE);
                    compactRow(card,match.quest,"동선에서 직선 약 "+match.offsetMeters+"m");
                }
                if(!matches.isEmpty())a.note(card,"건물 위치 기준 · 실제 도보 시간은 길찾기에서 확인");
            }
        }
        a.groupRow(card,"내 시간표",R.drawable.ic_clock,()->PlannerActivity.openTimetable(a));
    }
    void card(LinearLayout parent,JSONObject q){
        int color=accent(q);LinearLayout c=a.column();android.graphics.drawable.GradientDrawable bg=a.shape(UiActivity.WHITE,22);bg.setStroke(a.dp(1),(color&0x00FFFFFF)|0x20000000);c.setBackground(bg);c.setClipToOutline(true);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=a.dp(16);parent.addView(c,cp);
        LinearLayout head=a.row();head.setPadding(a.dp(16),a.dp(16),a.dp(16),a.dp(16));head.setBackground(a.shape((color&0x00FFFFFF)|0x17000000,22));
        ImageView symbol=a.image(symbol(q),26,color);symbol.setBackground(a.shape(UiActivity.WHITE,16));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(54),a.dp(54));ip.rightMargin=a.dp(12);head.addView(symbol,ip);
        LinearLayout labels=a.column();labels.addView(a.text(QuestStore.category(q),15,color,true));a.gap(labels,4);labels.addView(a.text(QuestStore.mode(q),12,color,false));head.addView(labels,new LinearLayout.LayoutParams(0,-2,1));head.addView(a.image(R.drawable.ic_arrow_up_right,19,color),new LinearLayout.LayoutParams(a.dp(20),a.dp(24)));c.addView(head);
        LinearLayout body=a.column();body.setPadding(a.dp(18),a.dp(18),a.dp(18),a.dp(18));TextView title=a.text(q.optString("title"),17,UiActivity.INK,true);title.setLineSpacing(a.dp(3),1);body.addView(title);a.gap(body,12);
        TextView place=a.text(QuestStore.locationLabel(q,"place"),12,UiActivity.SUB,false);a.leadingIcon(place,R.drawable.ic_map_pin,14,UiActivity.SUB);body.addView(place);a.gap(body,12);
        String state=a.campus.quests.progress.get(q.optString("id"));LinearLayout footer=a.row();footer.addView(a.text(state==null?"완료 보상":state.equals("accepted")?"수락 완료":state.equals("approved")?"결과 승인":"결과 확인 대기",12,UiActivity.SUB,false),new LinearLayout.LayoutParams(0,-2,1));footer.addView(a.text(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),20,color,true));body.addView(footer);c.addView(body);
        c.setOnClickListener(v->detail(q));c.setContentDescription(q.optString("title")+", "+q.optInt("reward")+"원");c.setFocusable(true);
    }
    static int accent(JSONObject q){return q.optString("category").equals("lost")?0xFF1E7BE0:q.optString("category").equals("errand")?0xFFAD5B20:UiActivity.TEAL;}
    static int symbol(JSONObject q){return q.optString("category").equals("lost")?R.drawable.ic_binoculars:q.optString("category").equals("errand")?R.drawable.ic_shopping_bag:R.drawable.ic_printer;}
    void compactRow(LinearLayout parent,JSONObject q){compactRow(parent,q,QuestStore.locationLabel(q,"place"));}
    private void compactRow(LinearLayout parent,JSONObject q,String location){
        LinearLayout row=a.row();row.setGravity(Gravity.TOP);row.setPadding(0,a.dp(14),0,a.dp(14));ImageView symbol=a.image(symbol(q),20,accent(q));symbol.setBackground(a.shape(UiActivity.BG,13));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(45),a.dp(45));ip.rightMargin=a.dp(12);row.addView(symbol,ip);
        LinearLayout body=a.column();TextView title=a.text(q.optString("title"),15,UiActivity.INK,true);title.setMaxLines(2);body.addView(title);a.gap(body,6);body.addView(a.text(location,12,UiActivity.SUB,false));a.gap(body,6);LinearLayout foot=a.row();foot.addView(a.text(QuestStore.mode(q),11,accent(q),true),new LinearLayout.LayoutParams(0,-2,1));foot.addView(a.text(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),15,UiActivity.TEAL,true));body.addView(foot);row.addView(body,new LinearLayout.LayoutParams(0,-2,1));row.setContentDescription(q.optString("title")+", "+location);row.setFocusable(true);row.setOnClickListener(v->detail(q));parent.addView(row);
    }
    void detail(JSONObject q){
        LinearLayout c=a.page();a.note(c,QuestStore.category(q)+" · "+QuestStore.mode(q));a.title(c,q.optString("title"));
        a.note(c,QuestStore.locationLabel(q,"building"));a.section(c,String.format(Locale.KOREA,"완료 보상 %,d원",q.optInt("reward")));
        a.note(c,q.optString("details"));if(!q.isNull("requester")&&!q.optString("requester").isEmpty())a.note(c,"요청자 · "+q.optString("requester"));a.note(c,"보상은 이용자끼리 직접 계좌송금합니다. 앱의 송금 신고는 은행 이체 확인이 아닙니다.");
        AlertDialog d=a.dialog("퀘스트 상세",c);String state=q.optString("status"),part=q.optString("my_participation_status");boolean mine=q.optBoolean("is_mine");
        if(mine){
            a.action(c,"제출 결과 확인",()->results(q));
            if(state.equals("open"))a.action(c,"의뢰 취소",()->a.confirm("의뢰를 취소할까요?","진행 중인 참여가 있으면 서버에서 취소를 제한합니다.",()->mutate("quest_cancel",CampusData.params("p_quest_id",q.optString("id")),d)));
        }else{
            if(q.optString("mode").equals("firstCome")&&QuestStore.recommendable(q))
                a.action(c,"퀘스트 수락",()->transactionConsent(()->mutate("quest_accept",CampusData.params("p_quest_id",q.optString("id")),d)));
            if(QuestStore.canSubmit(q)){
                if(visited.contains(q.optString("id")))a.note(c,"게임에서 현장 확인을 마쳤어요. 해결한 내용을 제출해 주세요.");
                else a.action(c,"AR로 현장 확인 · 선택",()->{
                    if(!a.tab.equals("home")||!a.home.canVisit(q)){d.dismiss();a.home.showQuestOnMap(q);a.toast("의뢰 위치 50m 안에서 AR 확인을 열 수 있어요.");}
                    else if(beginVisit(q))d.dismiss();
                });
                if(!a.service.ready())a.action(c,"로그인하고 결과 제출",()->a.requireQuestAccount(()->{}));
                else submitForm(c,q,d);
            }
        }
        if(!part.isEmpty()&&!part.equals("null")){a.note(c,"내 참여 · "+part);a.action(c,"내 제출 결과 확인",()->results(q));}
        a.action(c,"나의 거래",this::transactions);
        a.action(c,"지도에서 보기",()->{d.dismiss();a.home.showQuestOnMap(q);});
        a.action(c,"의뢰 장소 길찾기",()->a.home.directions(q.optString("place"),q.optDouble("latitude"),q.optDouble("longitude")));
        d.show();
    }
    private void submitForm(LinearLayout card,JSONObject quest,AlertDialog dialog){
        EditText result=a.input(card,"발견 위치와 결과를 10자 이상 적어주세요",true);
        result.setSaveEnabled(false);
        a.action(card,"결과 제출",()->{
            String text=result.getText().toString().trim();
            if(text.codePointCount(0,text.length())<10){a.toast("결과를 10자 이상 입력해주세요.");return;}
            transactionConsent(()->mutate("quest_submit",CampusData.params("p_quest_id",quest.optString("id"),"p_result",text),dialog));
        });
    }
    boolean beginVisit(JSONObject quest){
        if(!QuestStore.canSubmit(quest)||pendingVisit!=null||!a.home.canVisit(quest))return false;
        pendingVisit=quest;
        TreasureActivity.openQuest(a,quest);
        return true;
    }
    void finishVisit(int result,android.content.Intent data){
        JSONObject expected=pendingVisit;
        pendingVisit=null;
        if(result!=Activity.RESULT_OK||data==null||expected==null)return;
        String id=expected.optString("id");
        if(!id.equals(data.getStringExtra("visitedQuest")))return;
        JSONObject current=a.campus.quests.find(id);
        if(current==null)current=expected;
        if(!QuestStore.canSubmit(current))return;
        visited.add(id);
        detail(current);
    }
    void mutate(String rpc,JSONObject params,AlertDialog dialog){
        a.requireQuestAccount(()->{
            if(mutating)return;
            mutating=true;
            a.async(()->a.service.rpc(rpc,params),ok->{
                mutating=false;
                if(a.quests!=this)return;
                a.dismissDialogs();refresh(true);a.toast("서버에 기록했어요.");
            },error->{mutating=false;if(a.quests==this)a.toast(error);});
        });
    }
    void results(JSONObject q){
        a.requireAccount(()->a.async(()->a.service.array("quest_results",CampusData.params("p_quest_id",q.optString("id")),true),rows->{
            LinearLayout c=a.page();if(rows.length()==0)a.note(c,"제출된 결과가 없어요.");AlertDialog d=a.dialog("제출 결과",c);
            for(int i=0;i<rows.length();i++){JSONObject result=rows.optJSONObject(i);if(result==null)continue;LinearLayout item=a.card(c);a.section(item,result.optString("nickname"));a.note(item,result.optString("status"));
                if(!result.isNull("result_text"))a.note(item,result.optString("result_text"));
                if(q.optBoolean("is_mine")&&result.optString("status").equals("submitted")){
                    a.action(item,"이 결과 승인",()->transactionConsent(()->a.confirm("이 결과를 승인할까요?","등록 보상액을 이 수행자에게 직접 지급하는 약정이 기록됩니다.",()->mutate("quest_review",CampusData.params("p_participation_id",result.optString("id"),"p_accept",true),d))));
                    a.action(item,"결과 반려",()->mutate("quest_review",CampusData.params("p_participation_id",result.optString("id"),"p_accept",false),d));
                }
            }d.show();
        }));
    }
    void myQuests(){
        a.requireAccount(()->a.async(()->a.service.array("quest_feed",CampusData.params("p_mine",true),true),rows->{
            LinearLayout c=a.page();if(rows.length()==0)a.note(c,"아직 참여하거나 등록한 퀘스트가 없어요.");
            for(int i=0;i<rows.length();i++)try{card(c,QuestStore.normalize(rows.getJSONObject(i)));}catch(Exception e){a.note(c,"일부 퀘스트를 확인할 수 없어요.");}
            a.action(c,"나의 거래",this::transactions);a.dialog("내 퀘스트",c).show();
        }));
    }
    void create(){a.requireQuestAccount(()->transactionConsent(this::createForm));}
    void createForm(){
        LinearLayout c=a.page();a.note(c,"등록·참여·보상 약정은 서버에 기록됩니다. 실제 보상은 상대방에게 직접 송금합니다.");
        EditText title=a.input(c,"부탁 제목",false);Spinner category=a.choice(c,new String[]{"인쇄·전달","분실물 찾기","심부름"}),mode=a.choice(c,new String[]{"선착순 1명","결과 보상"});
        EditText reward=a.input(c,"보상 금액 (1~1,000,000원)",false);reward.setInputType(2);EditText details=a.input(c,"자세한 부탁 내용",true);final JSONObject[] building={null};
        TextView selected=a.text("선택한 건물 없음",14,UiActivity.SUB,false);c.addView(selected);a.action(c,"건물 선택",()->a.home.chooseBuilding(b->{building[0]=b;selected.setText(CampusData.title(b));}));
        AlertDialog d=a.dialog("퀘스트 등록",c);
        a.action(c,"등록",()->{try{
            if(building[0]==null)throw new IllegalArgumentException("건물을 선택해주세요.");int amount=Integer.parseInt(reward.getText().toString());
            if(amount<1||amount>1000000||title.getText().toString().trim().isEmpty()||details.getText().toString().trim().isEmpty())throw new IllegalArgumentException("제목·내용·보상 금액을 확인해주세요.");
            JSONObject b=building[0];mutate("quest_create",CampusData.params("p_title",title.getText().toString().trim(),"p_details",details.getText().toString().trim(),"p_category",new String[]{"printDelivery","lost","errand"}[category.getSelectedItemPosition()],
                "p_mode",mode.getSelectedItemPosition()==0?"firstCome":"resultReward","p_reward",amount,"p_place",b.optString("name"),"p_building",CampusData.title(b),"p_latitude",b.optDouble("latitude"),"p_longitude",b.optDouble("longitude")),d);
        }catch(Exception e){a.toast(e instanceof NumberFormatException?"보상 금액을 입력해주세요.":e.getMessage());}});d.show();
    }
    void transactionConsent(Runnable next){
        a.requireQuestAccount(()->a.async(()->{a.service.loadPolicies();a.service.loadAccount();return a.service.details().optBoolean("transaction_consent");},has->{
            if(!a.service.ready()){a.accountChanged();return;}if(has){next.run();return;}
            LinearLayout c=a.page();a.note(c,"거래와 직접 계좌송금 안내를 확인해 주세요.");Set<String> choices=new HashSet<>();boolean[] age={false};
            Button go=a.button("동의하고 계속",()->{});a.accounts.consentRows(c,"transaction",false,choices,age,new ArrayList<>(),()->go.setEnabled(a.accounts.all("transaction",choices)));c.addView(go);go.setEnabled(false);
            AlertDialog d=a.dialog("퀘스트 거래 안내",c);go.setOnClickListener(v->{go.setEnabled(false);a.async(()->{a.service.acceptTransactionPolicies();return true;},ok->{d.dismiss();next.run();},error->{a.toast(error);go.setEnabled(true);});});d.show();
        }));
    }
    void transactions(){
        a.requireAccount(()->a.async(()->a.service.array("quest_my_transactions",new JSONObject(),true),rows->{
            LinearLayout c=a.page();a.note(c,"앱은 은행 이체를 실행하거나 입금 성공 여부를 확인하지 않습니다.");if(rows.length()==0)a.note(c,"아직 보상 약정이 없어요.");
            for(int i=0;i<rows.length();i++){JSONObject t=rows.optJSONObject(i);if(t==null)continue;LinearLayout item=a.card(c);a.section(item,t.optString("title"));a.note(item,String.format(Locale.KOREA,"%,d원 · %s",t.optInt("amount"),transactionStatus(t.optString("status"))));a.action(item,"거래 확인 · "+t.optString("counterparty"),()->transaction(t));}
            a.dialog("나의 거래",c).show();
        }));
    }
    static String transactionStatus(String state){switch(state){case "awaiting_transfer":return "직접 송금 대기";case "transfer_reported":return "송금 신고 · 입금 확인 대기";case "received":return "입금 확인 완료";case "disputed":return "이의 확인 중";default:return "거래 확인";}}
    void transaction(JSONObject t){
        LinearLayout c=a.page();a.title(c,t.optString("title"));a.section(c,String.format(Locale.KOREA,"%,d원",t.optInt("amount")));a.note(c,transactionStatus(t.optString("status")));a.note(c,"거래 상대 · "+t.optString("counterparty"));a.note(c,"거래 번호 · "+t.optString("id"));
        a.note(c,"실제 송금은 은행 앱에서 직접 진행합니다. 송금 신고 후 수취인이 실제 입금을 확인해야 완료됩니다.");AlertDialog d=a.dialog("직접 송금 확인",c);
        if(t.optBoolean("has_transfer_details"))a.action(c,"이 거래의 계좌 안내 보기",()->a.async(()->a.service.rpc("quest_transfer_details",CampusData.params("p_transaction_id",t.optString("id"))),raw->{
            if(!(raw instanceof JSONObject)){a.toast("공유된 계좌 안내가 없어요.");return;}JSONObject bank=(JSONObject)raw;LinearLayout form=a.page();a.note(form,bank.optString("bank_name"));a.note(form,bank.optString("holder_name"));TextView number=a.text(bank.optString("account_number"),18,UiActivity.INK,true);number.setTextIsSelectable(true);form.addView(number);a.dialog("거래 당사자 전용 계좌 안내",form).show();
        }));
        if(t.optBoolean("am_payer")&&t.optString("status").equals("awaiting_transfer"))
            a.action(c,"송금했다고 기록",()->transactionConsent(()->a.confirm("직접 송금을 완료했나요?","실제로 은행에서 이체한 후 기록하세요. 이 버튼은 돈을 보내지 않습니다.",()->mutate("quest_transfer_report",CampusData.params("p_transaction_id",t.optString("id")),d))));
        if(!t.optBoolean("am_payer")){
            if(t.optString("status").equals("awaiting_transfer"))a.action(c,"이 거래에 계좌 안내 제공",()->transferDetails(t,d));
            if(t.optBoolean("has_transfer_details"))a.action(c,"계좌 안내 제공 철회",()->a.confirm("계좌 제공을 철회할까요?","이 거래에 공유한 계좌 안내를 삭제합니다.",()->mutate("quest_remove_transfer_details",CampusData.params("p_transaction_id",t.optString("id")),d)));
            if(t.optString("status").equals("transfer_reported"))a.action(c,"실제 입금 확인",()->transactionConsent(()->a.confirm("실제 입금을 확인했나요?","은행 거래 내역에서 보상액 수령을 확인한 뒤 진행하세요.",()->mutate("quest_transfer_confirm",CampusData.params("p_transaction_id",t.optString("id")),d))));
        }
        if(t.optString("status").matches("awaiting_transfer|transfer_reported"))a.action(c,"이의 제기",()->{
            LinearLayout form=a.page();EditText reason=a.input(form,"사유를 10~1000자로 적어주세요",true);AlertDialog report=a.dialog("거래 이의 제기",form);a.action(form,"사유 기록",()->{String text=reason.getText().toString().trim();int count=text.codePointCount(0,text.length());if(count<10||count>1000){a.toast("사유를 10~1000자로 적어주세요.");return;}report.dismiss();mutate("quest_dispute",CampusData.params("p_transaction_id",t.optString("id"),"p_reason",text),d);});report.show();
        });d.show();
    }
    void transferDetails(JSONObject t,AlertDialog transaction){
        transactionConsent(()->{
            LinearLayout c=a.page();a.note(c,"이 거래의 송금자에게만 은행명·예금주·계좌번호를 제공합니다. 제공은 선택이며 언제든 철회할 수 있어요.");
            EditText bank=a.input(c,"은행명",false),holder=a.input(c,"예금주",false),number=a.input(c,"계좌번호",false);number.setInputType(2);
            for(EditText input:new EditText[]{bank,holder,number}){input.setSaveEnabled(false);input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);}
            JSONObject policy=a.accounts.findPolicy("transfer_disclosure");if(policy==null){a.toast("계좌 제공 안내를 다시 불러와 주세요.");return;}
            a.action(c,"계좌 제공 안내 전문 보기",()->a.accounts.policy(policy));CheckBox consent=new CheckBox(a);consent.setText("이 거래 상대방에게 계좌 안내를 제공하는 데 동의합니다");c.addView(consent);
            AlertDialog d=a.dialog("선택 · 계좌 안내 제공",c);Button save=a.action(c,"이 거래에만 제공",()->{});save.setEnabled(false);consent.setOnCheckedChangeListener((v,checked)->save.setEnabled(checked));
            save.setOnClickListener(v->{String account=number.getText().toString().replaceAll("[- ]","");if(!account.matches("[0-9]{6,20}")||bank.getText().toString().trim().isEmpty()||holder.getText().toString().trim().isEmpty()){a.toast("은행명·예금주·계좌번호를 확인해 주세요.");return;}
                if(!consent.isChecked())return;final String bankName=bank.getText().toString().trim(),holderName=holder.getText().toString().trim();save.setEnabled(false);
                a.async(()->a.service.rpc("quest_save_transfer_details",CampusData.params("p_transaction_id",t.optString("id"),"p_bank",bankName,"p_holder",holderName,"p_account",account,"p_version",policy.optString("version"),"p_agreed",true)),ok->{bank.setText("");holder.setText("");number.setText("");a.dismissDialogs();transactions();},error->{a.toast(error);save.setEnabled(consent.isChecked());});
            });d.setOnDismissListener(v->{bank.setText("");holder.setText("");number.setText("");});d.show();
        });
    }
}

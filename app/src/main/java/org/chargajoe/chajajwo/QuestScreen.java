package org.chargajoe.chajajwo;

import android.Manifest;
import android.app.*;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.time.ZonedDateTime;
import java.util.*;
import org.json.*;

/**
 * Quest v2 (docs/quest/README.md): ticket cards with pickup → dropoff, a two-step composer,
 * a runner progress screen and one-tap delivery confirmation. Calm by default: no coloured
 * header blocks, one primary action per screen, celebration only when a delivery completes.
 */
final class QuestScreen {
    static final int CORAL=0xFFE9634A,CHIP=0xFFF2F4F5,TEAL_SOFT=0xFFE4F3F1;
    final MainActivity a;final LinearLayout view,list,controls,banner;
    String query="";int category=0,page=0;
    private boolean loading;private long loaded;private String error="";
    private JSONArray mine=new JSONArray();private boolean mineLoaded;
    private final List<Dialog> open=new ArrayList<>();
    QuestScreen(MainActivity a){
        this.a=a;view=a.column();view.setBackgroundColor(UiActivity.BG);
        a.toolbar(view,"퀘스트",a.iconButton(R.drawable.ic_bell,"퀘스트 알림 설정",UiActivity.INK,this::alertSettings),a.iconButton(R.drawable.ic_plus,"부탁하기",UiActivity.TEAL,this::create));
        LinearLayout searchBox=a.column();searchBox.setPadding(a.dp(16),0,a.dp(16),a.dp(10));
        EditText search=a.searchField(searchBox,"부탁·건물 검색",0xFFE4E4EA);view.addView(searchBox);
        search.addTextChangedListener(watch(()->{query=search.getText().toString();renderList();}));
        LinearLayout body=a.column();body.setPadding(a.dp(16),a.dp(4),a.dp(16),a.dp(28));
        banner=a.column();body.addView(banner);controls=a.column();body.addView(controls);list=a.column();body.addView(list);
        view.addView(a.scroll(body),new LinearLayout.LayoutParams(-1,0,1));render();
    }
    static TextWatcher watch(Runnable changed){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){changed.run();}public void afterTextChanged(Editable e){}};}
    void closeAll(){for(Dialog d:new ArrayList<>(open))if(d.isShowing())d.dismiss();open.clear();}

    // ---------- data ----------
    void refresh(boolean force){
        if(!a.service.ready()){renderList();return;}
        if(loading||!force&&System.currentTimeMillis()-loaded<30000)return;loading=true;
        a.async(()->new JSONArray[]{a.service.array("quest_feed",CampusData.params("p_mine",false),a.service.signedIn()),a.service.array("quest_feed",CampusData.params("p_mine",true),true)},rows->{
            try{a.campus.quests.replace(rows[0]);mine=rows[1];mineLoaded=true;error="";loaded=System.currentTimeMillis();syncRunNotification();}
            catch(Exception e){error=e.getMessage();}
            loading=false;renderList();if(a.home!=null)a.home.refreshMarkers();
        },message->{loading=false;error=message;renderList();});
    }
    List<JSONObject> mineRows(){List<JSONObject> out=new ArrayList<>();for(int i=0;i<mine.length();i++)try{out.add(QuestModel.parse(QuestStore.normalize(mine.getJSONObject(i))));}catch(Exception ignored){}return out;}
    JSONObject active(){for(JSONObject q:mineRows()){String p=q.optString("my_participation_status");if(!q.optBoolean("is_mine")&&(p.equals("accepted")||p.equals("submitted")))return q;}return null;}
    boolean pickedUp(JSONObject q){return QuestAlerts.prefs(a).getBoolean("picked:"+q.optString("id"),false);}
    void syncRunNotification(){JSONObject q=active();if(q!=null)QuestAlerts.run(a,q,QuestModel.step(q,pickedUp(q)));else QuestAlerts.run(a,new JSONObject(),0);}
    int stamps(){return QuestAlerts.prefs(a).getInt("stamps",0);}

    double[] me(){return a.home==null?null:a.home.userPoint();}
    double[] pickup(JSONObject q){JSONObject b=a.campus.catalog.find(q.optString("pickup_id"));return b==null?null:new double[]{b.optDouble("latitude"),b.optDouble("longitude")};}
    double[] dropoff(JSONObject q){return QuestModel.valid(q.optDouble("latitude"),q.optDouble("longitude"))?new double[]{q.optDouble("latitude"),q.optDouble("longitude")}:null;}
    JSONObject nextClass(){
        JSONObject k=CampusPlanner.nextClass(new CampusPlanner(a).classes(),ZonedDateTime.now(QuestModel.SEOUL));if(k==null)return null;
        for(JSONObject b:a.campus.catalog.all())if(b.optString("number").equals(k.optString("buildingNumber")))try{return new JSONObject(k.toString()).put("lat",b.optDouble("latitude")).put("lng",b.optDouble("longitude")).put("buildingName",b.optString("name"));}catch(Exception ignored){}
        return k;
    }
    int detour(JSONObject q,double[] me,JSONObject next){return QuestModel.detourMinutes(me,pickup(q),dropoff(q),next!=null&&next.has("lat")?new double[]{next.optDouble("lat"),next.optDouble("lng")}:null);}
    int walk(JSONObject q){double[] from=pickup(q);if(from==null)from=me();double[] to=dropoff(q);if(from==null||to==null)return -1;return QuestModel.walkMeters(from[0],from[1],to[0],to[1]);}

    // ---------- main page ----------
    void render(){
        controls.removeAllViews();
        a.segments(controls,new String[]{"둘러보기","내 활동"},page,i->{page=i;render();});a.gap(controls,14);
        if(page==0){
            HorizontalScrollView scroll=new HorizontalScrollView(a);scroll.setHorizontalScrollBarEnabled(false);LinearLayout cats=a.row();scroll.addView(cats);
            String[] labels={"전체","인쇄·전달","분실물","심부름"};
            for(int i=0;i<labels.length;i++){final int index=i;boolean on=category==i;Button b=a.button(labels[i],on?UiActivity.INK:UiActivity.WHITE,on?UiActivity.WHITE:UiActivity.INK,()->{category=index;render();});b.setTextSize(13);b.setPadding(a.dp(14),0,a.dp(14),0);b.setElevation(0);b.setSelected(on);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,a.dp(36));lp.rightMargin=a.dp(6);cats.addView(b,lp);}
            controls.addView(scroll);a.gap(controls,6);
        }
        renderList();
    }
    List<JSONObject> rows(){
        List<JSONObject> result=new ArrayList<>();String[] cats={"","printDelivery","lost","errand"};
        for(JSONObject raw:a.campus.quests.quests){JSONObject q=QuestModel.parse(raw);
            if(q.optBoolean("is_mine")||category>0&&!q.optString("category").equals(cats[category]))continue;
            if(!(q.optString("title")+q.optString("place")+q.optString("building")+q.optString("pickup_name")).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT).trim()))continue;result.add(q);}
        double[] me=me();JSONObject next=nextClass();Map<String,Integer> cost=new HashMap<>();for(JSONObject q:result)cost.put(q.optString("id"),detour(q,me,next));
        result.sort((x,y)->{int c=Integer.compare(cost.get(x.optString("id")),cost.get(y.optString("id")));if(c==0)c=Integer.compare(x.optInt("distance"),y.optInt("distance"));return c==0?x.optString("id").compareTo(y.optString("id")):c;});
        return result;
    }
    void renderList(){
        list.removeAllViews();banner.removeAllViews();
        if(!a.service.ready()){emptyState("로그인하면 캠퍼스의 부탁을 보고 올릴 수 있어요","로그인",()->a.requireAccount(()->{}));return;}
        JSONObject run=active();
        if(run!=null)activeBanner(run);
        if(page==1){renderMine();return;}
        if(!QuestAlerts.asked(a))optInCard();
        List<JSONObject> rows=rows();JSONObject next=nextClass();
        LinearLayout summary=a.row();summary.setPadding(a.dp(2),a.dp(10),a.dp(2),0);
        summary.addView(a.text(rows.isEmpty()?"":"부탁 "+rows.size()+"개",15,UiActivity.INK,true),new LinearLayout.LayoutParams(0,-2,1));
        if(next!=null&&next.has("buildingName"))summary.addView(a.text(next.optString("buildingName")+" "+CampusPlanner.time(next.optInt("startMinute"))+" 동선순",12,UiActivity.SUB,false));
        else if(me()!=null)summary.addView(a.text("가까운순",12,UiActivity.SUB,false));
        list.addView(summary);
        for(JSONObject q:rows)card(list,q);
        if(rows.isEmpty()&&!loading)emptyState(error.isEmpty()?"지금은 올라온 부탁이 없어요":"부탁을 불러오지 못했어요",error.isEmpty()?"부탁하기":"다시 불러오기",error.isEmpty()?this::create:()->refresh(true));
        if(loading)a.note(list,"불러오는 중…");
    }
    void emptyState(String message,String action,Runnable run){
        LinearLayout c=a.column();c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(a.dp(16),a.dp(48),a.dp(16),a.dp(24));
        ImageView icon=a.image(R.drawable.ic_zap,28,UiActivity.TEAL);icon.setBackground(a.shape(TEAL_SOFT,28));c.addView(icon,new LinearLayout.LayoutParams(a.dp(56),a.dp(56)));a.gap(c,14);
        TextView t=a.text(message,15,UiActivity.SUB,false);t.setGravity(Gravity.CENTER);c.addView(t);a.gap(c,16);
        Button b=a.button(action,TEAL_SOFT,UiActivity.TEAL,run);b.setPadding(a.dp(20),0,a.dp(20),0);b.setElevation(0);c.addView(b,new LinearLayout.LayoutParams(-2,a.dp(44)));list.addView(c);
    }
    void optInCard(){
        LinearLayout c=a.column();c.setBackground(a.shape(UiActivity.WHITE,18));c.setPadding(a.dp(16),a.dp(14),a.dp(16),a.dp(12));
        TextView t=a.text("가는 길에 생긴 부탁만 조용히 알려드릴까요?",14,UiActivity.INK,true);c.addView(t);a.gap(c,4);
        c.addView(a.text("하루 최대 3개 · 수업 중·밤에는 울리지 않아요",12,UiActivity.SUB,false));a.gap(c,10);
        LinearLayout r=a.row();Button no=a.button("괜찮아요",0,UiActivity.SUB,()->{QuestAlerts.prefs(a).edit().putBoolean("asked",true).apply();renderList();});no.setElevation(0);
        Button yes=a.button("알림 받기",TEAL_SOFT,UiActivity.TEAL,()->{setNearby(true);renderList();});yes.setElevation(0);
        r.addView(new View(a),new LinearLayout.LayoutParams(0,1,1));r.addView(no,new LinearLayout.LayoutParams(-2,a.dp(38)));LinearLayout.LayoutParams yp=new LinearLayout.LayoutParams(-2,a.dp(38));yp.leftMargin=a.dp(6);r.addView(yes,yp);c.addView(r);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=a.dp(10);banner.addView(c,lp);
    }
    void activeBanner(JSONObject q){
        int step=QuestModel.step(q,pickedUp(q));String[] labels={"","픽업하러 가는 중","전달하러 가는 중","의뢰인 확인 대기","완료"};
        LinearLayout c=a.row();c.setBackground(a.shape(UiActivity.INK,18));c.setPadding(a.dp(16),a.dp(12),a.dp(12),a.dp(12));
        LinearLayout t=a.column();t.addView(a.text(labels[Math.min(step,4)],12,0xB3FFFFFF,true));a.gap(t,2);TextView title=a.text(q.optString("title"),15,UiActivity.WHITE,true);title.setMaxLines(1);title.setEllipsize(TextUtils.TruncateAt.END);t.addView(title);
        c.addView(t,new LinearLayout.LayoutParams(0,-2,1));c.addView(a.text(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),15,UiActivity.WHITE,true));c.addView(a.image(R.drawable.ic_chevron_right,18,UiActivity.WHITE),new LinearLayout.LayoutParams(a.dp(24),a.dp(24)));
        c.setOnClickListener(v->run(q));c.setContentDescription("진행 중인 퀘스트 "+q.optString("title"));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=a.dp(10);banner.addView(c,lp);
    }
    void renderMine(){
        if(!mineLoaded){a.note(list,loading?"불러오는 중…":"내 활동을 불러오지 못했어요.");if(!loading)a.action(list,"다시 불러오기",()->refresh(true));return;}
        List<JSONObject> doing=new ArrayList<>(),asked=new ArrayList<>();
        for(JSONObject q:mineRows())(q.optBoolean("is_mine")?asked:doing).add(q);
        LinearLayout stats=a.row();stats.setPadding(a.dp(2),a.dp(12),a.dp(2),a.dp(4));
        stats.addView(a.text("감사 스탬프 "+stamps()+"개",13,UiActivity.SUB,true),new LinearLayout.LayoutParams(0,-2,1));
        Button deals=a.button("나의 거래",0,UiActivity.TEAL,this::transactions);deals.setElevation(0);deals.setTextSize(13);deals.setPadding(0,0,0,0);stats.addView(deals,new LinearLayout.LayoutParams(-2,a.dp(32)));list.addView(stats);
        heading("내가 하는 부탁");if(doing.isEmpty())a.note(list,"수락한 부탁이 여기에 모여요.");for(JSONObject q:doing)card(list,q);
        heading("내가 올린 부탁");if(asked.isEmpty())a.note(list,"아직 올린 부탁이 없어요.");for(JSONObject q:asked)card(list,q);
    }
    void heading(String t){TextView h=a.text(t,13,UiActivity.SUB,true);h.setPadding(a.dp(4),a.dp(18),0,0);list.addView(h);}

    // ---------- ticket ----------
    static int accent(JSONObject q){return q.optString("category").equals("lost")?0xFF1E7BE0:q.optString("category").equals("errand")?0xFFAD5B20:UiActivity.TEAL;}
    static int symbol(JSONObject q){return q.optString("category").equals("lost")?R.drawable.ic_binoculars:q.optString("category").equals("errand")?R.drawable.ic_shopping_bag:R.drawable.ic_printer;}
    void card(LinearLayout parent,JSONObject raw){
        JSONObject q=QuestModel.parse(raw);int color=accent(q);
        LinearLayout c=a.column();c.setBackground(a.shape(UiActivity.WHITE,20));c.setPadding(a.dp(16),a.dp(14),a.dp(16),a.dp(14));
        LinearLayout head=a.row();ImageView icon=a.image(symbol(q),16,color);icon.setBackground(a.shape((color&0xFFFFFF)|0x1A000000,9));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(28),a.dp(28));ip.rightMargin=a.dp(8);head.addView(icon,ip);
        head.addView(a.text(QuestModel.template(q)+" · "+QuestStore.mode(q),12,color,true),new LinearLayout.LayoutParams(0,-2,1));
        String state=stateLabel(q);if(!state.isEmpty()){TextView s=a.text(state,11,UiActivity.INK,true);s.setBackground(a.shape(CHIP,8));s.setPadding(a.dp(8),a.dp(3),a.dp(8),a.dp(3));head.addView(s);}
        c.addView(head);a.gap(c,10);
        TextView title=a.text(q.optString("title"),16,UiActivity.INK,true);title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);c.addView(title);a.gap(c,10);
        route(c,q,false);a.gap(c,12);
        LinearLayout foot=a.row();foot.setGravity(Gravity.CENTER_VERTICAL);LinearLayout metas=a.row();
        int m=walk(q);if(m>0)meta(metas,R.drawable.ic_route,"도보 "+QuestModel.walkMinutes(m)+"분",false);
        long dl=q.optLong("deadline_ms");long left=QuestModel.minutesLeft(dl,System.currentTimeMillis());if(dl>0)meta(metas,R.drawable.ic_clock,left>=0&&left<=30?left+"분 남음":QuestModel.clock(dl)+"까지",left>=0&&left<=30);
        foot.addView(metas,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout money=a.column();money.setGravity(Gravity.END);money.addView(a.text(String.format(Locale.KOREA,"%,d원",q.optInt("reward")),18,UiActivity.TEAL,true));if(q.optInt("expense")>0)money.addView(a.text("+ 실비",11,UiActivity.SUB,false));foot.addView(money);
        c.addView(foot);
        c.setOnClickListener(v->openQuest(q));c.setFocusable(true);c.setContentDescription(q.optString("title")+", "+QuestModel.template(q)+", 사례 "+q.optInt("reward")+"원");
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=a.dp(10);parent.addView(c,cp);
    }
    String stateLabel(JSONObject q){
        if(q.optBoolean("is_mine")){String s=q.optString("status");return s.equals("open")?(q.optInt("participants")>0?"참여 "+q.optInt("participants"):"대기 중"):s.equals("cancelled")?"취소":s.equals("completed")||s.equals("closed")?"완료":"진행 중";}
        switch(q.optString("my_participation_status")){case "accepted":return "수행 중";case "submitted":return "확인 대기";case "approved":return "완료";case "rejected":return "반려";default:return "";}
    }
    void openQuest(JSONObject q){String p=q.optString("my_participation_status");if(!q.optBoolean("is_mine")&&(p.equals("accepted")||p.equals("submitted")||p.equals("approved"))&&!q.optString("category").equals("lost"))run(q);else detail(q);}
    void meta(LinearLayout parent,int icon,String label,boolean hot){
        TextView t=a.text(label,12,hot?0xFFC2481C:0xFF3F4A50,true);a.leadingIcon(t,icon,13,hot?0xFFC2481C:0xFF3F4A50);t.setCompoundDrawablePadding(a.dp(4));t.setBackground(a.shape(hot?0xFFFFF1E8:CHIP,8));t.setPadding(a.dp(8),a.dp(4),a.dp(8),a.dp(4));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.rightMargin=a.dp(6);parent.addView(t,lp);
    }
    void route(LinearLayout parent,JSONObject q,boolean large){
        boolean lost=q.optString("category").equals("lost");
        if(!q.optString("pickup_name").isEmpty())stop(parent,"P",UiActivity.TEAL,large?"픽업":null,q.optString("pickup_name"),q.optString("pickup_detail"),large);
        stop(parent,lost?"!":"D",lost?accent(q):CORAL,large?(lost?"잃어버린 곳":"전달"):null,q.optString("place"),q.optString("building"),large);
    }
    void stop(LinearLayout parent,String mark,int color,String label,String name,String detail,boolean large){
        LinearLayout r=a.row();r.setGravity(Gravity.TOP);r.setPadding(0,a.dp(3),0,a.dp(3));
        TextView dot=a.text(mark,10,UiActivity.WHITE,true);dot.setGravity(Gravity.CENTER);dot.setBackground(a.shape(color,9));LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(a.dp(18),a.dp(18));dp.rightMargin=a.dp(10);dp.topMargin=a.dp(large?14:1);r.addView(dot,dp);
        LinearLayout t=a.column();if(label!=null)t.addView(a.text(label,11,UiActivity.SUB,true));
        TextView n=a.text(name,large?15:13,UiActivity.INK,true);n.setMaxLines(1);n.setEllipsize(TextUtils.TruncateAt.END);t.addView(n);
        if(large&&!detail.isEmpty()&&!detail.equals(name))t.addView(a.text(detail,12,UiActivity.SUB,false));
        r.addView(t,new LinearLayout.LayoutParams(0,-2,1));parent.addView(r);
    }
    /** Compact row for the home map sheet. */
    void compactRow(LinearLayout parent,JSONObject q){card(parent,q);}

    // ---------- full-screen sheets ----------
    Dialog screen(String title,LinearLayout body,View bottom){
        Dialog d=new Dialog(a,android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        LinearLayout root=a.column();root.setBackgroundColor(UiActivity.BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{int top=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.statusBars()).top:insets.getSystemWindowInsetTop();int bot=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.navigationBars()|WindowInsets.Type.ime()).bottom:insets.getSystemWindowInsetBottom();v.setPadding(0,top,0,bot);return insets;});
        LinearLayout bar=a.row();bar.setPadding(a.dp(6),a.dp(4),a.dp(16),a.dp(4));bar.addView(a.iconButton(R.drawable.ic_chevron_left,"닫기",UiActivity.INK,d::dismiss),new LinearLayout.LayoutParams(a.dp(44),a.dp(48)));
        bar.addView(a.text(title,17,UiActivity.INK,true),new LinearLayout.LayoutParams(0,-2,1));root.addView(bar);
        body.setPadding(a.dp(16),a.dp(4),a.dp(16),a.dp(24));root.addView(a.scroll(body),new LinearLayout.LayoutParams(-1,0,1));
        if(bottom!=null){LinearLayout dock=a.row();dock.setPadding(a.dp(16),a.dp(8),a.dp(16),a.dp(14));dock.addView(bottom,new LinearLayout.LayoutParams(-1,a.dp(54)));root.addView(dock);}
        d.setContentView(root);Window w=d.getWindow();if(w!=null){w.setLayout(-1,-1);w.setStatusBarColor(UiActivity.BG);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);}
        open.add(d);d.setOnDismissListener(x->open.remove(d));d.show();return d;
    }
    Button primary(String label,Runnable run){Button b=a.button(label,UiActivity.TEAL,UiActivity.WHITE,run);b.setTextSize(16);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setElevation(0);b.setBackground(a.shape(UiActivity.TEAL,16));return b;}
    LinearLayout box(LinearLayout parent){LinearLayout c=a.column();c.setBackground(a.shape(UiActivity.WHITE,20));c.setPadding(a.dp(18),a.dp(16),a.dp(18),a.dp(16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=a.dp(12);parent.addView(c,lp);return c;}

    void detail(JSONObject raw){
        JSONObject q=QuestModel.parse(raw);boolean mineQuest=q.optBoolean("is_mine");String state=q.optString("status"),part=q.optString("my_participation_status");
        LinearLayout body=a.column();LinearLayout t=box(body);
        LinearLayout head=a.row();head.addView(a.text(QuestModel.template(q)+" · "+QuestStore.mode(q),12,accent(q),true),new LinearLayout.LayoutParams(0,-2,1));
        long dl=q.optLong("deadline_ms"),left=QuestModel.minutesLeft(dl,System.currentTimeMillis());if(dl>0){TextView m=a.text(left<0?"마감 지남":left<=60?"마감 "+left+"분 남음":QuestModel.clock(dl)+" 마감",12,0xFFC2481C,true);m.setBackground(a.shape(0xFFFFF1E8,8));m.setPadding(a.dp(8),a.dp(3),a.dp(8),a.dp(3));head.addView(m);}
        t.addView(head);a.gap(t,10);TextView title=a.text(q.optString("title"),20,UiActivity.INK,true);title.setLineSpacing(a.dp(2),1);t.addView(title);a.gap(t,12);route(t,q,true);
        int walk=walk(q);if(walk>0){a.gap(t,12);View cut=new View(a);cut.setBackgroundColor(UiActivity.LINE);t.addView(cut,new LinearLayout.LayoutParams(-1,a.dp(1)));a.gap(t,10);
            t.addView(a.text("도보 약 "+QuestModel.walkMinutes(walk)+"분 · "+walk+"m (추정)",13,UiActivity.SUB,true));}
        LinearLayout money=box(body);LinearLayout mr=a.row();mr.addView(a.text("사례",13,UiActivity.SUB,true));TextView amount=a.text(String.format(Locale.KOREA,"  %,d원",q.optInt("reward")),24,UiActivity.TEAL,true);mr.addView(amount);money.addView(mr);
        a.gap(money,4);money.addView(a.text((q.optInt("expense")>0?String.format(Locale.KOREA,"+ 실비 최대 %,d원 (영수증 금액 그대로) · ",q.optInt("expense")):"")+"완료 후 의뢰인이 직접 송금해요",12,UiActivity.SUB,false));
        if(!q.optString("body").isEmpty()){LinearLayout d=box(body);TextView text=a.text(q.optString("body"),15,UiActivity.INK,false);text.setLineSpacing(a.dp(4),1);d.addView(text);}
        LinearLayout who=box(body);who.addView(a.text(q.optString("requester",q.optString("requester_nickname","의뢰인")),14,UiActivity.INK,true));a.gap(who,2);who.addView(a.text("학교 계정 · 보상은 앱이 보관하지 않고 이용자끼리 직접 주고받아요",12,UiActivity.SUB,false));
        Button[] cta={null};Dialog[] d={null};
        if(mineQuest){
            if(state.equals("open")||q.optInt("participants")>0)cta[0]=primary("전달 확인하기",()->confirmDelivery(q));
            if(state.equals("open")){LinearLayout r=box(body);Button cancel=a.button("부탁 취소",0,0xFFC2481C,()->a.confirm("부탁을 취소할까요?","진행 중인 참여가 있으면 서버에서 취소를 제한합니다.",()->mutate("quest_cancel",CampusData.params("p_quest_id",q.optString("id")),()->{if(d[0]!=null)d[0].dismiss();})));cancel.setElevation(0);r.addView(cancel);}
        }else if(q.optString("mode").equals("resultReward")&&(state.equals("open")||part.equals("accepted"))){
            LinearLayout r=box(body);r.addView(a.text("찾았다면 위치와 특징을 남겨주세요",14,UiActivity.INK,true));EditText result=a.input(r,"발견 위치와 결과를 10자 이상",true);result.setSaveEnabled(false);
            cta[0]=primary("결과 보내기",()->{String text=result.getText().toString().trim();if(text.codePointCount(0,text.length())<10){a.toast("결과를 10자 이상 입력해주세요.");return;}transactionConsent(()->mutate("quest_submit",CampusData.params("p_quest_id",q.optString("id"),"p_result",text),()->{if(d[0]!=null)d[0].dismiss();a.toast("결과를 보냈어요. 의뢰인이 확인하면 알려드려요.");}));});
        }else if(state.equals("open")&&(part.isEmpty()||part.equals("null")))
            cta[0]=primary("가는 길에 할게요",()->transactionConsent(()->mutate("quest_accept",CampusData.params("p_quest_id",q.optString("id")),()->{if(d[0]!=null)d[0].dismiss();askNotifications();JSONObject accepted=copy(q,"my_participation_status","accepted");run(accepted);})));
        LinearLayout map=a.row();map.setPadding(0,a.dp(14),0,0);Button onMap=a.button("지도에서 보기",0,UiActivity.TEAL,()->{closeAll();a.showTab("home");if(a.home!=null){a.home.focus(q.optDouble("latitude"),q.optDouble("longitude"));a.home.questPreview(q);}});onMap.setElevation(0);map.addView(onMap);body.addView(map);
        d[0]=screen(mineQuest?"내 부탁":"부탁",body,cta[0]);
    }
    static JSONObject copy(JSONObject q,String key,Object value){try{return new JSONObject(q.toString()).put(key,value);}catch(Exception e){return q;}}

    // ---------- runner ----------
    void run(JSONObject raw){
        JSONObject q=QuestModel.parse(raw);int step=QuestModel.step(q,pickedUp(q));
        if(step==4&&!QuestAlerts.prefs(a).getBoolean("celebrated:"+q.optString("id"),false)){complete(q,true);return;}
        LinearLayout body=a.column();LinearLayout s=box(body);stepper(s,step);
        String[] heads={"","픽업하러 가요","전달하러 가요","의뢰인 확인을 기다려요","전달 완료"};
        a.gap(s,16);s.addView(a.text(heads[Math.max(1,Math.min(step,4))],20,UiActivity.INK,true));a.gap(s,4);
        long dl=q.optLong("deadline_ms");s.addView(a.text((dl>0?QuestModel.clock(dl)+"까지 · ":"")+String.format(Locale.KOREA,"사례 %,d원",q.optInt("reward")),13,UiActivity.SUB,false));
        LinearLayout t=box(body);t.addView(a.text(q.optString("title"),16,UiActivity.INK,true));a.gap(t,10);route(t,q,true);
        LinearLayout tip=box(body);tip.setBackground(a.shape(TEAL_SOFT,20));
        tip.addView(a.text(step==3?"의뢰인이 ‘받았어요’를 누르면 완료되고 감사 스탬프가 쌓여요. 위치는 공유되지 않아요.":"공용 공간(로비·정문)에서 전달하고, 실비 영수증은 사진으로 남겨두세요.",13,0xFF24524D,false));
        Dialog[] d={null};Button cta=null;
        if(step==1){
            double[] p=pickup(q);LinearLayout r=a.row();r.setPadding(0,a.dp(12),0,0);Button nav=a.button("픽업 장소 길찾기",0,UiActivity.TEAL,()->{if(p!=null&&a.home!=null)a.home.directions(q.optString("pickup_name"),p[0],p[1]);else if(a.home!=null)a.home.directions(q.optString("place"),q.optDouble("latitude"),q.optDouble("longitude"));});nav.setElevation(0);r.addView(nav);body.addView(r);
            cta=primary("픽업했어요",()->{QuestAlerts.prefs(a).edit().putBoolean("picked:"+q.optString("id"),true).apply();QuestAlerts.run(a,q,2);if(d[0]!=null)d[0].dismiss();run(q);renderList();});
        }else if(step==2){
            LinearLayout r=a.row();r.setPadding(0,a.dp(12),0,0);Button nav=a.button("전달 장소 길찾기",0,UiActivity.TEAL,()->{if(a.home!=null)a.home.directions(q.optString("place"),q.optDouble("latitude"),q.optDouble("longitude"));});nav.setElevation(0);r.addView(nav);body.addView(r);
            cta=primary("전달했어요",()->a.confirm("전달했나요?","의뢰인에게 전달 확인을 요청해요. 의뢰인이 확인하면 완료돼요.",()->{String text="전달 완료 · "+q.optString("building",q.optString("place"))+" · "+QuestModel.clock(System.currentTimeMillis())+"에 전달했어요";
                transactionConsent(()->mutate("quest_submit",CampusData.params("p_quest_id",q.optString("id"),"p_result",text),()->{QuestAlerts.run(a,q,3);if(d[0]!=null)d[0].dismiss();run(copy(q,"my_participation_status","submitted"));}));}));
        }else if(step==3)cta=primary("새로고침",()->{if(d[0]!=null)d[0].dismiss();refresh(true);a.toast("확인되면 알림과 배너로 알려드려요.");});
        d[0]=screen("진행 중",body,cta);
    }
    void stepper(LinearLayout parent,int step){
        String[] labels={"수락","픽업","전달","확인"};LinearLayout r=a.row();r.setGravity(Gravity.CENTER_VERTICAL);
        for(int i=0;i<labels.length;i++){
            boolean done=step>i+1||step==4,current=step==i+1&&step<4;
            LinearLayout c=a.column();c.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView dot=a.text(done?"✓":"",12,UiActivity.WHITE,true);dot.setGravity(Gravity.CENTER);GradientDrawable g=a.shape(done?UiActivity.TEAL:UiActivity.WHITE,13);if(!done)g.setStroke(a.dp(current?3:2),current?UiActivity.TEAL:0xFFCFD5D8);dot.setBackground(g);c.addView(dot,new LinearLayout.LayoutParams(a.dp(26),a.dp(26)));
            a.gap(c,6);c.addView(a.text(labels[i],11,current?UiActivity.TEAL:done?UiActivity.INK:UiActivity.SUB,true));r.addView(c,new LinearLayout.LayoutParams(a.dp(48),-2));
            if(i<labels.length-1){View line=new View(a);line.setBackgroundColor(step>i+1?UiActivity.TEAL:UiActivity.LINE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,a.dp(3),1);lp.bottomMargin=a.dp(18);r.addView(line,lp);}
        }
        parent.addView(r);
    }
    /** The reward moment reuses the treasure-hunt chest; money stays plainly worded. */
    void complete(JSONObject q,boolean runner){
        SharedPreferences prefs=QuestAlerts.prefs(a);String key="celebrated:"+q.optString("id");
        if(runner&&!prefs.getBoolean(key,false))prefs.edit().putBoolean(key,true).putInt("stamps",prefs.getInt("stamps",0)+1).apply();
        if(runner)QuestAlerts.run(a,q,0);
        LinearLayout c=a.column();c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(a.dp(24),a.dp(28),a.dp(24),a.dp(20));c.setBackgroundColor(0xFF17251C);
        ImageView chest=AssetImages.view(a,"ARChest",170,false);chest.setBackgroundColor(0);c.addView(chest,new LinearLayout.LayoutParams(a.dp(190),a.dp(160)));a.gap(c,10);
        c.addView(a.text(runner?"감사 스탬프 +1":"고마움을 전했어요",14,TreasureActivity.GOLD,true));a.gap(c,8);
        TextView h=a.text(runner?"전달 완료!":"부탁 완료!",28,UiActivity.WHITE,true);h.setGravity(Gravity.CENTER);c.addView(h);a.gap(c,10);
        TextView m=a.text(String.format(Locale.KOREA,runner?"사례 %,d원은 의뢰인이 직접 송금해요.\n입금되면 ‘나의 거래’에서 확인해 주세요.":"사례 %,d원을 해결사에게 직접 송금하고\n‘나의 거래’에서 송금했다고 기록해 주세요.",q.optInt("reward")),14,0xDDFFFFFF,false);m.setGravity(Gravity.CENTER);m.setLineSpacing(a.dp(4),1);c.addView(m);a.gap(c,22);
        Dialog d=new Dialog(a,android.R.style.Theme_DeviceDefault_NoActionBar);
        Button deals=a.button("나의 거래",TreasureActivity.CORAL,TreasureActivity.CREAM,()->{d.dismiss();transactions();});deals.setElevation(0);deals.setBackground(a.shape(TreasureActivity.CORAL,26));c.addView(deals,new LinearLayout.LayoutParams(-1,a.dp(52)));
        Button ok=a.button("확인",0,UiActivity.WHITE,d::dismiss);ok.setElevation(0);c.addView(ok,new LinearLayout.LayoutParams(-1,a.dp(48)));
        d.setContentView(c);Window w=d.getWindow();if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawableResource(android.R.color.transparent);}
        c.setAlpha(0);c.setScaleX(.92f);c.setScaleY(.92f);open.add(d);d.setOnDismissListener(x->{open.remove(d);renderList();});d.show();c.animate().alpha(1).scaleX(1).scaleY(1).setDuration(320).start();
        chest.performHapticFeedback(Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.CONTEXT_CLICK);
    }

    // ---------- requester confirmation ----------
    void confirmDelivery(JSONObject q){
        a.requireAccount(()->a.async(()->a.service.array("quest_results",CampusData.params("p_quest_id",q.optString("id")),true),rows->{
            LinearLayout body=a.column();JSONObject pending=null;
            for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null)continue;if(pending==null&&r.optString("status").equals("submitted"))pending=r;
                LinearLayout item=box(body);item.addView(a.text(r.optString("nickname"),14,UiActivity.INK,true));a.gap(item,2);item.addView(a.text(resultStatus(r.optString("status")),12,UiActivity.SUB,false));
                if(!r.isNull("result_text")){a.gap(item,8);item.addView(a.text(r.optString("result_text"),14,UiActivity.INK,false));}
                if(r.optString("status").equals("submitted")){Button reject=a.button("아직 못 받았어요",0,0xFFC2481C,()->mutate("quest_review",CampusData.params("p_participation_id",r.optString("id"),"p_accept",false),this::closeAll));reject.setElevation(0);item.addView(reject);}
            }
            if(rows.length()==0){LinearLayout e=box(body);e.addView(a.text("아직 전달 소식이 없어요. 해결사가 ‘전달했어요’를 누르면 여기서 확인해요.",14,UiActivity.SUB,false));}
            final JSONObject chosen=pending;Dialog[] d={null};
            Button cta=chosen==null?null:primary(q.optString("mode").equals("resultReward")?"이 결과로 완료하기":"받았어요 · 완료하기",()->transactionConsent(()->a.confirm("완료할까요?","등록한 사례를 이 해결사에게 직접 송금하는 약정이 기록됩니다.",()->mutate("quest_review",CampusData.params("p_participation_id",chosen.optString("id"),"p_accept",true),()->{if(d[0]!=null)d[0].dismiss();complete(q,false);}))));
            d[0]=screen("전달 확인",body,cta);
        }));
    }
    static String resultStatus(String s){switch(s){case "submitted":return "전달 확인 요청";case "approved":return "완료";case "rejected":return "반려";case "accepted":return "수행 중";default:return s;}}
    void mutate(String rpc,JSONObject params,Runnable done){
        a.requireAccount(()->a.async(()->a.service.rpc(rpc,params),ok->{refresh(true);if(done!=null)done.run();}));
    }
    void mutate(String rpc,JSONObject params,AlertDialog dialog){mutate(rpc,params,()->{a.dismissDialogs();a.toast("서버에 기록했어요.");});}

    // ---------- composer ----------
    void create(){a.requireAccount(()->transactionConsent(this::chooseTemplate));}
    void chooseTemplate(){
        LinearLayout body=a.column();TextView h=a.text("어떤 부탁을 올릴까요?",22,UiActivity.INK,true);h.setPadding(a.dp(4),a.dp(8),0,a.dp(4));body.addView(h);
        body.addView(a.text("고르면 필요한 칸만 물어볼게요",13,UiActivity.SUB,false));Dialog[] d={null};
        String[][] t={{"printDelivery","인쇄·전달","출력해서 갖다주기"},{"errand","물건·카페 심부름","A에서 받아 B로 전달"},{"lost","분실물 찾기","찾으면 결과 보상"},{"custom","직접 쓰기","위에 없는 작은 부탁"}};
        int[] icons={R.drawable.ic_printer,R.drawable.ic_shopping_bag,R.drawable.ic_binoculars,R.drawable.ic_plus};
        for(int i=0;i<t.length;i++){final String[] v=t[i];LinearLayout row=a.row();row.setBackground(a.shape(UiActivity.WHITE,18));row.setPadding(a.dp(16),a.dp(14),a.dp(12),a.dp(14));
            JSONObject probe=new JSONObject();try{probe.put("category",v[0].equals("custom")?"errand":v[0]);}catch(Exception ignored){}
            ImageView ic=a.image(icons[i],20,accent(probe));ic.setBackground(a.shape((accent(probe)&0xFFFFFF)|0x1A000000,12));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(40),a.dp(40));ip.rightMargin=a.dp(12);row.addView(ic,ip);
            LinearLayout tx=a.column();tx.addView(a.text(v[1],15,UiActivity.INK,true));tx.addView(a.text(v[2],12,UiActivity.SUB,false));row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));row.addView(a.image(R.drawable.ic_chevron_right,18,UiActivity.SUB),new LinearLayout.LayoutParams(a.dp(24),a.dp(24)));
            row.setOnClickListener(x->{if(d[0]!=null)d[0].dismiss();compose(v[0]);});row.setFocusable(true);row.setContentDescription(v[1]);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=a.dp(10);body.addView(row,lp);}
        TextView ban=a.text("올릴 수 없는 부탁 · 대리출석·대리시험·과제 대행·좌석/스터디룸 맡기기·학생증 대여·의약품·주류·담배 대리구매·현금 전달",12,0xFF8C3B22,false);ban.setBackground(a.shape(0xFFFFF6F2,14));ban.setPadding(a.dp(14),a.dp(12),a.dp(14),a.dp(12));ban.setLineSpacing(a.dp(3),1);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=a.dp(16);body.addView(ban,bp);
        d[0]=screen("부탁하기",body,null);
    }
    static final String BANNED="대리\\s?출석|대리\\s?시험|과제\\s?대행|대리\\s?과제|자리\\s?맡|좌석\\s?맡|스터디룸\\s?(예약|맡)|학생증|술\\s?사|주류|담배|의약품|현금\\s?전달";
    void compose(String template){
        boolean lost=template.equals("lost"),pickupNeeded=!lost;
        JSONObject[] pickup={null},drop={null};long[] deadline={0};
        LinearLayout body=a.column();
        LinearLayout what=box(body);what.addView(label(lost?"무엇을 잃어버렸나요?":"부탁 한 줄"));EditText title=a.input(what,lost?"예) 흰색 에어팟 프로 케이스":template.equals("printDelivery")?"예) 수업자료 12장 출력해서 16동으로":"예) 학생회관 택배 받아서 301동으로",false);
        LinearLayout where=box(body);
        TextView pickupLabel=a.text("건물 선택",15,UiActivity.TEAL,true);EditText pickupDetail=null;
        if(pickupNeeded){where.addView(label("어디서 (픽업)"));pickupLabel.setPadding(0,a.dp(8),0,a.dp(8));where.addView(pickupLabel);pickupDetail=a.input(where,template.equals("printDelivery")?"예) 6층 프린터":"예) 1층 정문 앞",false);a.gap(where,12);}
        where.addView(label(lost?"잃어버린 곳 (근처 건물)":"어디로 (전달)"));TextView dropLabel=a.text("건물 선택",15,UiActivity.TEAL,true);dropLabel.setPadding(0,a.dp(8),0,a.dp(8));where.addView(dropLabel);EditText dropDetail=a.input(where,lost?"예) 3층 열람실 창가":"예) 1층 로비 벤치",false);
        TextView estimate=a.text("",12,UiActivity.SUB,true);where.addView(estimate);
        LinearLayout when=box(body);when.addView(label("마감"));LinearLayout chips=a.column();when.addView(chips);
        LinearLayout pay=box(body);pay.addView(label("사례"));EditText reward=a.input(pay,"사례 금액 (원)",false);reward.setInputType(InputType.TYPE_CLASS_NUMBER);TextView hint=a.text("",12,UiActivity.SUB,false);pay.addView(hint);
        EditText expense=null;if(!lost){a.gap(pay,8);pay.addView(label("실비 (선택)"));expense=a.input(pay,"인쇄비·구매액 최대 금액, 최대 10,000원",false);expense.setInputType(InputType.TYPE_CLASS_NUMBER);}
        LinearLayout more=box(body);more.addView(label("자세한 내용"));EditText details=a.input(more,lost?"특징·잃어버린 시간":"매수·옵션, 받는 방법 등",true);
        Runnable[] recalc={null};
        recalc[0]=()->{
            int m=-1;if(drop[0]!=null){double[] from=pickup[0]!=null?new double[]{pickup[0].optDouble("latitude"),pickup[0].optDouble("longitude")}:me();if(from!=null)m=QuestModel.walkMeters(from[0],from[1],drop[0].optDouble("latitude"),drop[0].optDouble("longitude"));}
            estimate.setText(m>0&&pickup[0]!=null?"도보 약 "+QuestModel.walkMinutes(m)+"분 · "+m+"m (추정)":"");
            int[] s=QuestModel.suggestedReward(Math.max(0,m),QuestModel.minutesLeft(deadline[0],System.currentTimeMillis()));
            hint.setText(String.format(Locale.KOREA,"이 거리·마감이면 보통 %,d~%,d원이에요",s[0],s[2]));
            if(reward.getText().toString().isEmpty()||reward.getTag()!=null){reward.setText(String.valueOf(s[1]));reward.setTag("auto");}
        };
        reward.addTextChangedListener(watch(()->{if(reward.hasFocus())reward.setTag(null);}));
        pickupLabel.setOnClickListener(v->a.home.chooseBuilding(b->{pickup[0]=b;pickupLabel.setText(CampusData.title(b));recalc[0].run();}));
        dropLabel.setOnClickListener(v->a.home.chooseBuilding(b->{drop[0]=b;dropLabel.setText(CampusData.title(b));recalc[0].run();}));
        List<String> names=new ArrayList<>(Arrays.asList("없음","30분 안","1시간 안","오늘 안"));JSONObject next=nextClass();ZonedDateTime now=ZonedDateTime.now(QuestModel.SEOUL);
        ZonedDateTime beforeClass=next==null?null:now.toLocalDate().atStartOfDay(QuestModel.SEOUL).plusMinutes(next.optInt("startMinute")-10);
        if(beforeClass!=null&&beforeClass.isAfter(now.plusMinutes(15)))names.add(2,"다음 수업 전 "+beforeClass.toLocalTime());
        int[] chosen={0};Runnable[] drawChips={null};
        drawChips[0]=()->{chips.removeAllViews();a.chips(chips,names.toArray(new String[0]),chosen[0],i->{chosen[0]=i;String n=names.get(i);
            deadline[0]=n.equals("없음")?0:n.equals("30분 안")?now.plusMinutes(30).toInstant().toEpochMilli():n.equals("1시간 안")?now.plusHours(1).toInstant().toEpochMilli():n.startsWith("다음 수업")?beforeClass.toInstant().toEpochMilli():now.withHour(22).withMinute(0).toInstant().toEpochMilli();
            drawChips[0].run();recalc[0].run();});};
        drawChips[0].run();recalc[0].run();
        final EditText pickupDetailF=pickupDetail,expenseF=expense;Dialog[] d={null};
        Button post=primary("올리기",()->{
            String t=title.getText().toString().trim(),body2=details.getText().toString().trim();
            if(t.isEmpty()){a.toast("부탁 한 줄을 적어주세요.");return;}
            if(drop[0]==null){a.toast(lost?"잃어버린 곳 근처 건물을 골라주세요.":"전달할 건물을 골라주세요.");return;}
            if(pickupNeeded&&pickup[0]==null&&!template.equals("custom")){a.toast("픽업할 건물을 골라주세요.");return;}
            if((t+" "+body2).matches("(?s).*("+BANNED+").*")){a.toast("올릴 수 없는 부탁이 포함되어 있어요.");return;}
            int amount;try{amount=Integer.parseInt(reward.getText().toString());}catch(Exception e){a.toast("사례 금액을 입력해주세요.");return;}
            if(amount<500||amount>50000){a.toast("사례는 500원~50,000원으로 정해주세요.");return;}
            int cap=0;if(expenseF!=null&&!expenseF.getText().toString().isEmpty())try{cap=Math.min(10000,Integer.parseInt(expenseF.getText().toString()));}catch(Exception ignored){}
            String pd=pickupDetailF==null?"":pickupDetailF.getText().toString().trim(),dd=dropDetail.getText().toString().trim();
            String composed=QuestModel.compose(pickup[0]==null?null:pickup[0].optString("name"),pd,pickup[0]==null?null:pickup[0].optString("id"),deadline[0]>0?java.time.Instant.ofEpochMilli(deadline[0]).atZone(QuestModel.SEOUL):null,cap,body2.isEmpty()?t:body2);
            JSONObject b=drop[0];
            mutate("quest_create",CampusData.params("p_title",t,"p_details",composed,"p_category",template.equals("custom")?"errand":template,"p_mode",lost?"resultReward":"firstCome","p_reward",amount,"p_place",b.optString("name"),"p_building",CampusData.title(b)+(dd.isEmpty()?"":" · "+dd),"p_latitude",b.optDouble("latitude"),"p_longitude",b.optDouble("longitude")),()->{if(d[0]!=null)d[0].dismiss();page=1;render();a.toast("부탁을 올렸어요. 수락되면 알려드려요.");askNotifications();});
        });
        d[0]=screen(lost?"분실물 찾기":"부탁 내용",body,post);
    }
    TextView label(String t){TextView l=a.text(t,13,UiActivity.SUB,true);l.setPadding(0,0,0,a.dp(2));return l;}

    // ---------- notifications ----------
    void askNotifications(){
        QuestAlerts.schedule(a);
        if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED&&!QuestAlerts.prefs(a).getBoolean("permAsked",false)){
            QuestAlerts.prefs(a).edit().putBoolean("permAsked",true).apply();a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},41);}
    }
    void setNearby(boolean on){QuestAlerts.prefs(a).edit().putBoolean("nearby",on).putBoolean("asked",true).apply();if(on)askNotifications();}
    void alertSettings(){
        LinearLayout body=a.column();SharedPreferences p=QuestAlerts.prefs(a);
        LinearLayout privacy=box(body);privacy.setBackground(a.shape(TEAL_SOFT,20));privacy.addView(a.text("시간표와 위치는 휴대폰 안에서만 써요. 앱이 15분마다 새 부탁을 확인하고, 조건에 맞을 때만 알려요.",13,0xFF24524D,false));
        LinearLayout c=box(body);
        toggle(c,"근처 부탁 알림","하루 최대 3개 · 여러 개면 한 번에 묶어서",p.getBoolean("nearby",false),this::setNearby);
        toggle(c,"수업 중엔 울리지 않기","시간표의 수업 시간과 23~08시는 조용히",p.getBoolean("classQuiet",true),on->p.edit().putBoolean("classQuiet",on).apply());
        LinearLayout m=box(body);m.addView(label("최소 사례"));int[] values={1000,2000,3000,5000};int sel=0;for(int i=0;i<values.length;i++)if(values[i]==QuestAlerts.minReward(a))sel=i;
        a.chips(m,new String[]{"1,000원","2,000원","3,000원","5,000원"},sel,i->p.edit().putInt("minReward",values[i]).apply());
        LinearLayout f=box(body);f.addView(a.text("진행·사례 알림은 거래 중에 꼭 필요해서 따로 보내요. Android 설정에서 채널별로 끌 수 있어요.",12,UiActivity.SUB,false));
        screen("퀘스트 알림",body,null);
    }
    void toggle(LinearLayout parent,String title,String sub,boolean value,java.util.function.Consumer<Boolean> changed){
        LinearLayout r=a.row();r.setPadding(0,a.dp(8),0,a.dp(8));LinearLayout t=a.column();t.addView(a.text(title,15,UiActivity.INK,true));t.addView(a.text(sub,12,UiActivity.SUB,false));r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        Switch s=new Switch(a);s.setChecked(value);s.setOnCheckedChangeListener((v,on)->changed.accept(on));s.setContentDescription(title);r.addView(s);parent.addView(r);
    }
    // ---------- transactions (unchanged contract) ----------
    void transactionConsent(Runnable next){
        a.requireAccount(()->a.async(()->{a.service.loadPolicies();a.service.loadAccount();return a.service.details().optBoolean("transaction_consent");},has->{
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

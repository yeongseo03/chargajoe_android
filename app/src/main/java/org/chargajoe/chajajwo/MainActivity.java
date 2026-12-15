package org.chargajoe.chajajwo;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.window.OnBackInvokedCallback;
import java.net.*;
import java.util.*;
import org.json.*;

public final class MainActivity extends UiActivity {
    AppData dining;
    CampusData campus;
    SupabaseApi service;
    HomeMap home;
    QuestScreen quests;
    DiningScreen restaurants;
    LostFoundScreen lostFound;
    CommunityScreen community;
    private FrameLayout content;
    private LinearLayout navigation;
    AccountScreen accounts;
    private boolean preview,authPending,returnToQuestsAfterLogin;
    private String pageUser="";
    private Runnable sessionListener;
    private AlertDialog accountDialog;
    private final Map<String,View> pages=new HashMap<>();
    private final Map<String,Button> tabs=new LinkedHashMap<>();
    String tab="home";
    private long fetchedDining;
    private final OnBackInvokedCallback back=this::back;
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        returnToQuestsAfterLogin=saved!=null&&saved.getBoolean("returnToQuestsAfterLogin");
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ChajajwoApplication application=(ChajajwoApplication)getApplication();
        dining=application.dining();service=application.account();campus=application.campus();accounts=new AccountScreen(this);
        sessionListener=()->runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())accountChanged();});service.listen(sessionListener);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,back);
        preview=BuildConfig.DEBUG&&getIntent().getBooleanExtra("preview_content",false)&&getIntent().getData()==null;
        if(preview)buildAuthenticated();
        else if(getIntent().getData()!=null)authCallback(getIntent().getData().toString());
        else {
            buildAuthenticated();
            if(saved!=null&&saved.containsKey("publicTab"))showTab(saved.getString("publicTab"));
            handlePublicIntent();
        }
    }
    void setScreen(View view){
        insetScreen(view);
    }
    @Override void onKeyboardVisibilityChanged(boolean visible){
        if(navigation!=null)navigation.setVisibility(visible?View.GONE:View.VISIBLE);
    }
    void clearPages(){
        dismissDialogs();
        if(home!=null)home.destroy();home=null;quests=null;lostFound=null;community=null;restaurants=null;content=null;navigation=null;pages.clear();tabs.clear();campus.quests.clear();pageUser="";
    }
    void showAccount(){
        if(accountDialog!=null)accountDialog.dismiss();preview=false;clearPages();setScreen(accounts.view);accounts.current();accounts.loadPolicies();
    }
    void buildAuthenticated(){
        clearPages();pageUser=service.userId();
        LinearLayout root=column();root.setBackgroundColor(WHITE);
        setScreen(root);
        content=new FrameLayout(this);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        navigation=column();navigation.setBackgroundColor(WHITE);divider(navigation,LINE);
        LinearLayout nav=row();nav.setPadding(dp(6),dp(4),dp(6),dp(4));navigation.addView(nav);root.addView(navigation);
        String[] destinations={"home","dining","quests"}, labels={"홈","식당","게임"};
        int[] icons={R.drawable.ic_house,R.drawable.ic_utensils,R.drawable.ic_zap};
        for(int i=0;i<destinations.length;i++){
            String destination=destinations[i];Button b=button(labels[i],0,SUB,()->showTab(destination));
            b.setTextSize(12);b.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
            b.setPadding(0,dp(6),0,dp(5));b.setContentDescription(labels[i]);b.setMinimumHeight(dp(52));
            b.setCompoundDrawables(null,icon(icons[i],20,SUB),null,null);b.setCompoundDrawablePadding(dp(3));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);params.setMargins(dp(4),0,dp(4),0);
            nav.addView(b,params);tabs.put(destination,b);
        }
        home=new HomeMap(this);quests=new QuestScreen(this);lostFound=new LostFoundScreen(this);community=new CommunityScreen(this);
        pages.put("home",home.view);pages.put("quests",quests.view);pages.put("lostFound",lostFound.view);
        for(View page:pages.values()){content.addView(page,new FrameLayout.LayoutParams(-1,-1));page.setVisibility(View.GONE);}
        String start=BuildConfig.DEBUG && getIntent().hasExtra("screen")?getIntent().getStringExtra("screen"):"home";
        if (returnToQuestsAfterLogin && service.ready()) {
            returnToQuestsAfterLogin=false;
            start="quests";
        }
        showTab(start);
        refreshDining();
    }
    @Override protected void onNewIntent(android.content.Intent intent){super.onNewIntent(intent);setIntent(intent);if(intent.getData()!=null)authCallback(intent.getData().toString());else handlePublicIntent();}
    void handlePublicIntent(){
        if(getIntent().getBooleanExtra("open_game",false)&&quests!=null){getIntent().removeExtra("open_game");showTab("quests");}
        String foodId=getIntent().getStringExtra("food");if(foodId!=null&&home!=null){getIntent().removeExtra("food");AppData.Place place=dining.place(foodId);if(place!=null){showTab("home");home.showFood(place);}}
    }
    void authCallback(String value){
        preview=false;authPending=true;dismissDialogs();LinearLayout loading=page();note(loading,"인증 응답을 확인하고 있어요…");if(home!=null)home.stop();setScreen(loading);
        async(()->{service.callback(value);return true;},ok->{authPending=false;getIntent().setData(null);if(service.ready())buildAuthenticated();else accountChanged();},error->{authPending=false;getIntent().setData(null);if(service.ready()){buildAuthenticated();toast(error);}else{showAccount();accounts.message=error;accounts.render();}});
    }
    void showTab(String next){
        if(!next.equals("home")&&!next.equals("dining")&&!next.equals("quests")&&!preview&&!service.ready()){auth(()->{});return;}
        if(next.equals("dining"))restaurants();
        if(!next.equals("me")&&!pages.containsKey(next))next="home";
        View current=pages.get(next);
        if(next.equals(tab)&&current!=null&&current.getVisibility()==View.VISIBLE)return;
        View focused=getCurrentFocus();
        if(focused instanceof EditText){
            getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(focused.getWindowToken(),0);
            focused.clearFocus();
        }
        if(home!=null)home.stop();
        tab=next;if(next.equals("me"))drawMe();
        for(Map.Entry<String,View> p:pages.entrySet())p.getValue().setVisibility(p.getKey().equals(next)?View.VISIBLE:View.GONE);
        for(Map.Entry<String,Button> p:tabs.entrySet()){
            boolean selected=p.getKey().equals(next),food=p.getKey().equals("dining");
            int color=selected?(food?DiningScreen.ACCENT:TEAL):SUB;
            int fill=selected?(food?0xFFFCEDE3:TEAL_WASH):WHITE;
            Button button=p.getValue();button.setTextColor(color);button.setSelected(selected);button.getCompoundDrawables()[1].setTint(color);
            button.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x160F7F74),shape(fill,14),null));
        }
        if(next.equals("home"))home.start();
        if(next.equals("lostFound"))lostFound.refresh(false);
        if(next.equals("community"))community.refresh(false);
        if(next.equals("quests"))quests.refresh(false);
    }
    DiningScreen restaurants(){if(restaurants==null){restaurants=new DiningScreen(this);content.addView(restaurants.view,new FrameLayout.LayoutParams(-1,-1));restaurants.view.setVisibility(tab.equals("dining")?View.VISIBLE:View.GONE);pages.put("dining",restaurants.view);}return restaurants;}
    void accountChanged(){
        if(!service.ready()){if(content==null||!pageUser.isEmpty())buildAuthenticated();return;}
        if(content==null||!pageUser.equals(service.userId()))buildAuthenticated();
        else{lostFound.clearPrivate();community.clearPrivate();lostFound.refresh(true);if(tab.equals("community"))community.refresh(true);if(tab.equals("me"))drawMe();}
    }
    void auth(Runnable done){auth(false,done);}
    void auth(boolean signup,Runnable done){showAccount();if(signup)accounts.switchMode("signup");}
    void requireAccount(Runnable done){if(service.ready())done.run();else auth(done);}
    void requireQuestAccount(Runnable done){
        if(service.ready())done.run();
        else {returnToQuestsAfterLogin=true;auth(done);}
    }

    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(home!=null&&tabs.containsKey(tab)&&!returnToQuestsAfterLogin)out.putString("publicTab",tab);
        out.putBoolean("returnToQuestsAfterLogin",returnToQuestsAfterLogin);
    }

    @Override protected void onActivityResult(int request,int result,android.content.Intent data){
        super.onActivityResult(request,result,data);
        if(request==TreasureActivity.QUEST_REQUEST&&quests!=null)quests.finishVisit(result,data);
    }
    void drawMe(){
        View previous=pages.remove("me");if(previous!=null)content.removeView(previous);
        LinearLayout c=page();c.setPadding(dp(20),0,dp(20),dp(24));
        largeHeader(c,"내 정보",iconButton(R.drawable.ic_refresh_cw,"내 정보 새로고침",TEAL,this::drawMe));
        JSONObject profile=service.profile();LinearLayout identity=card(c);
        section(identity,profile==null?"내 활동 허브":profile.optString("nickname","내 활동 허브"));
        note(identity,"내가 등록하고 참여한 활동을 한곳에서 확인해요.");
        section(c,"퀘스트");LinearLayout questsGroup=hubGroup(c);
        listRow(questsGroup,"등록한 퀘스트",R.drawable.ic_zap,INK,()->activityHub("quest_created"));divider(questsGroup,LINE);
        listRow(questsGroup,"수락한 퀘스트",R.drawable.ic_clipboard_check,INK,()->activityHub("quest_accepted"));divider(questsGroup,LINE);
        listRow(questsGroup,"나의 거래",R.drawable.ic_zap,TEAL,()->quests.transactions());
        section(c,"분실물 · 수령 요청");LinearLayout lostGroup=hubGroup(c);
        listRow(lostGroup,"분실 신고",R.drawable.ic_search,INK,()->activityHub("lost"));divider(lostGroup,LINE);
        listRow(lostGroup,"습득 등록",R.drawable.ic_package,INK,()->activityHub("found"));divider(lostGroup,LINE);
        listRow(lostGroup,"보낸 수령 요청",R.drawable.ic_package,INK,()->activityHub("sent"));divider(lostGroup,LINE);
        listRow(lostGroup,"받은 수령 요청",R.drawable.ic_inbox,INK,()->activityHub("received"));
        section(c,"사랑방");LinearLayout postsGroup=hubGroup(c);
        listRow(postsGroup,"내 글",R.drawable.ic_messages_square,INK,()->activityHub("posts"));divider(postsGroup,LINE);
        listRow(postsGroup,"저장한 글",R.drawable.ic_clipboard_check,INK,()->activityHub("saved"));
        section(c,"식당");LinearLayout diningGroup=hubGroup(c);
        listRow(diningGroup,"즐겨찾기 식당",R.drawable.ic_star,INK,()->activityHub("favorites"));
        gap(c,24);groupRow(c,"닉네임·계정 관리",R.drawable.ic_circle_user_round,this::accountSettings);
        note(c,"활동 목록은 열 때마다 최신 정보를 불러와요. 퀘스트 보상은 이용자끼리 직접 송금합니다.");
        View view=scroll(c);content.addView(view,new FrameLayout.LayoutParams(-1,-1));pages.put("me",view);
    }
    LinearLayout hubGroup(LinearLayout parent){LinearLayout group=column();group.setBackground(shape(WHITE,16));parent.addView(group);return group;}
    void activityHub(String kind){requireAccount(()->new ActivityHub(this,kind).show());}
    void accountSettings(){
        if(accountDialog!=null)accountDialog.dismiss();
        LinearLayout c=page();
        if(service.signedIn()){
            note(c,service.email().isEmpty()?"소셜 계정으로 로그인했어요.":service.email());JSONObject profile=service.profile();if(profile!=null)note(c,"닉네임 · "+profile.optString("nickname"));
            groupRow(c,"닉네임 변경",R.drawable.ic_circle_user_round,()->{
                LinearLayout form=page();EditText name=input(form,"닉네임 (2~20자, 한글·영문·숫자·_)",false);AlertDialog d=dialog("닉네임 변경",form);
                action(form,"저장",()->{String n=name.getText().toString().trim();if(!n.matches("[가-힣A-Za-z0-9_]{2,20}")){toast("닉네임 형식을 확인해주세요");return;}
                    async(()->{service.rpc("community_set_nickname",CampusData.params("p_nickname",n));service.prepare();return true;},ok->{d.dismiss();accountSettings();});});d.show();
            });
            groupRow(c,"차단한 회원 · 정보 기여",R.drawable.ic_clipboard_check,()->community.profile());
            groupRow(c,"로그아웃",0,()->async(()->{service.signOut();return true;},ok->accountChanged()));
            groupRow(c,"찾아줘 계정 삭제",0,()->confirm("계정을 영구 삭제할까요?","iOS와 공유하는 로그인 계정과 연결된 서버 데이터에 적용됩니다.",()->async(()->{service.deleteAccount();return true;},ok->{accountChanged();toast("계정을 삭제했어요");})));
        }else groupRow(c,"로그인 / 회원가입",R.drawable.ic_circle_user_round,()->auth(()->accountSettings()));

        gap(c,20);groupRow(c,"개인정보처리방침",0,()->accounts.policy(accounts.findPolicy("privacy")));groupRow(c,"이용약관",0,()->accounts.policy(accounts.findPolicy("terms")));accountDialog=dialog("닉네임·계정 관리",c);accountDialog.show();
    }
    void refreshDining(){
        if(System.currentTimeMillis()-fetchedDining<600000)return;
        async(()->{HttpURLConnection conn=(HttpURLConnection)new URL(AppData.ENDPOINT).openConnection();conn.setConnectTimeout(10000);conn.setReadTimeout(20000);
            try{if(conn.getResponseCode()!=200)throw new IllegalStateException("식단 연결 실패");try(java.io.InputStream in=conn.getInputStream()){return new JSONObject(AppData.read(in));}}finally{conn.disconnect();}
        },fresh->{dining.updateDining(fresh);fetchedDining=System.currentTimeMillis();if(restaurants!=null)restaurants.renderList();},error->{});
    }
    void back(){if(accounts!=null&&accounts.working)return;if(home==null){if(accounts!=null&&!accounts.mode.equals("login")&&!service.signedIn())accounts.switchMode("login");else if(returnToQuestsAfterLogin&&!authPending){returnToQuestsAfterLogin=false;buildAuthenticated();showTab("quests");}else finish();return;}if(!tab.equals("home"))showTab("home");else if(!home.dismissSearch()&&!home.closeSheet())finish();}
    @android.annotation.SuppressLint("GestureBackNavigation") // API 33+ uses the registered OnBackInvokedCallback above.
    @Override public void onBackPressed(){back();}
    @Override protected void onResume(){super.onResume();if(home!=null&&!authPending&&tab.equals("home"))home.start();if(home!=null&&dining!=null)refreshDining();if(quests!=null&&tab.equals("quests"))quests.renderList();}
    @Override protected void onPause(){if(home!=null)home.stop();super.onPause();}
    @Override protected void onDestroy(){if(home!=null)home.destroy();if(service!=null)service.unlisten(sessionListener);super.onDestroy();}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(home!=null)home.permissionResult();}
}

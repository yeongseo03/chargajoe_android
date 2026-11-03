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
    private AlertDialog accountDialog;
    private final Map<String,View> pages=new HashMap<>();
    private final Map<String,Button> tabs=new LinkedHashMap<>();
    String tab="home";
    private long fetchedDining;
    private final OnBackInvokedCallback back=this::back;
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ChajajwoApplication application=(ChajajwoApplication)getApplication();
        dining=application.dining();service=new SupabaseApi(this);campus=application.campus();
        LinearLayout root=column();root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            int top=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.statusBars()).top:insets.getSystemWindowInsetTop();
            int bottom=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.navigationBars()).bottom:insets.getSystemWindowInsetBottom();
            v.setPadding(0,top,0,bottom);return insets;
        });
        setContentView(root);
        content=new FrameLayout(this);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=row();nav.setBackgroundColor(WHITE);nav.setPadding(0,dp(9),0,dp(5));nav.setElevation(dp(1));root.addView(nav);
        String[][] destinations={{"home","⌂","홈"},{"quests","ϟ","퀘스트"},{"dining","♨","식당"},{"lostFound","□","분실물"},{"community","☏","사랑방"},{"me","○","내 정보"}};
        for(String[] entry:destinations){
            Button b=button(entry[2],0,SUB,()->showTab(entry[0]));b.setTextSize(10);b.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);b.setPadding(0,0,0,0);b.setContentDescription(entry[2]);b.setElevation(0);
            int res=entry[0].equals("home")?R.drawable.ic_house:entry[0].equals("quests")?R.drawable.ic_zap:entry[0].equals("dining")?R.drawable.ic_utensils:entry[0].equals("lostFound")?R.drawable.ic_package:entry[0].equals("community")?R.drawable.ic_messages_square:R.drawable.ic_circle_user_round;
            android.graphics.drawable.Drawable icon=icon(res,20,SUB);b.setCompoundDrawables(null,icon,null,null);b.setCompoundDrawablePadding(dp(5));
            nav.addView(b,new LinearLayout.LayoutParams(0,dp(44),1));tabs.put(entry[0],b);
        }
        home=new HomeMap(this);quests=new QuestScreen(this);lostFound=new LostFoundScreen(this);community=new CommunityScreen(this);
        pages.put("home",home.view);pages.put("quests",quests.view);pages.put("lostFound",lostFound.view);pages.put("community",community.view);
        for(View page:pages.values()){content.addView(page,new FrameLayout.LayoutParams(-1,-1));page.setVisibility(View.GONE);}
        showTab(BuildConfig.DEBUG && getIntent().hasExtra("screen")?getIntent().getStringExtra("screen"):"home");
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,back);
        async(()->{service.prepare();return true;},value->accountChanged(),error->{lostFound.error=error;lostFound.render();});
        refreshDining();
    }
    void showTab(String next){
        if(next.equals("dining"))restaurants();
        if(!next.equals("me")&&!pages.containsKey(next))next="home";
        if(home!=null)home.stop();
        tab=next;if(next.equals("me"))drawMe();
        for(Map.Entry<String,View> p:pages.entrySet())p.getValue().setVisibility(p.getKey().equals(next)?View.VISIBLE:View.GONE);
        for(Map.Entry<String,Button> p:tabs.entrySet()){boolean selected=p.getKey().equals(next);p.getValue().setTextColor(selected?TEAL:SUB);p.getValue().setSelected(selected);p.getValue().getCompoundDrawables()[1].setTint(selected?TEAL:SUB);}
        View shown=pages.get(next);shown.setAlpha(.5f);shown.animate().alpha(1).setDuration(140).start();
        if(next.equals("home")){home.start();lostFound.refresh(false);}
        if(next.equals("lostFound"))lostFound.refresh(false);
        if(next.equals("community"))community.refresh(false);
    }
    DiningScreen restaurants(){if(restaurants==null){restaurants=new DiningScreen(this);content.addView(restaurants.view,new FrameLayout.LayoutParams(-1,-1));restaurants.view.setVisibility(tab.equals("dining")?View.VISIBLE:View.GONE);pages.put("dining",restaurants.view);}return restaurants;}
    void accountChanged(){if(accountDialog!=null)accountDialog.dismiss();lostFound.clearPrivate();community.clearPrivate();lostFound.refresh(true);if(tab.equals("community"))community.refresh(true);if(tab.equals("me"))drawMe();}
    void auth(Runnable done){auth(false,done);}
    void auth(boolean signup,Runnable done){
        LinearLayout c=page();note(c,"분실물·사랑방은 iOS와 같은 계정으로 이용할 수 있어요.");
        EditText email=input(c,"이메일",false);email.setInputType(33);
        EditText password=input(c,"비밀번호 (6자 이상)",false);password.setInputType(129);
        TextView message=text("",14,SUB,false);c.addView(message);
        AlertDialog d=dialog(signup?"회원가입":"로그인",c);
        Button send=action(c,signup?"회원가입":"로그인",()->{});
        send.setOnClickListener(v->{String e=email.getText().toString().trim(),p=password.getText().toString();
            if(!e.contains("@")||p.length()<6){message.setText("이메일과 6자 이상 비밀번호를 확인해주세요.");return;}
            send.setEnabled(false);
            async(()->{if(signup)return service.signUp(e,p);service.signIn(e,p);return true;},active->{
                if(active){d.dismiss();accountChanged();done.run();}
                else{message.setText("확인 메일을 보냈어요. 메일 확인 후 로그인해주세요.");send.setEnabled(true);}
            },error->{message.setText(error);send.setEnabled(true);});
        });
        action(c,signup?"기존 계정으로 로그인":"처음이신가요? 회원가입",()->{d.dismiss();auth(!signup,done);});
        d.show();
    }
    void requireAccount(Runnable done){if(service.signedIn())done.run();else auth(done);}
    void drawMe(){
        View previous=pages.remove("me");if(previous!=null)content.removeView(previous);
        LinearLayout c=page();c.setPadding(dp(20),0,dp(20),dp(24));largeHeader(c,"내 정보",iconButton(R.drawable.ic_zap,"내 퀘스트",TEAL,()->quests.myQuests()));gap(c,24);
        TextView label=text("찾아줘",12,SUB,false);label.setPadding(dp(20),0,0,dp(6));c.addView(label);LinearLayout links=column();links.setBackground(shape(WHITE,10));
        listRow(links,"서울대 캠퍼스 지도 · 식단 · 분실물\n· 사랑방",R.drawable.ic_map,INK,null);divider(links,LINE);listRow(links,"내 분실물 신고와 의뢰 관리",R.drawable.ic_package,TEAL,()->showTab("lostFound"));divider(links,LINE);listRow(links,"사랑방 커뮤니티",R.drawable.ic_messages_square,TEAL,()->showTab("community"));c.addView(links);
        gap(c,32);TextView guide=text("안내",12,SUB,false);guide.setPadding(dp(20),0,0,dp(6));c.addView(guide);LinearLayout info=column();info.setBackground(shape(WHITE,10));TextView note=text("분실물·커뮤니티 글은 Supabase 계정으로 등록합니다. 식단과 지도는 로그인하지 않아도 이용할 수 있어요.",13,SUB,false);note.setPadding(dp(20),dp(6),dp(20),dp(6));info.addView(note);c.addView(info);
        View view=scroll(c);content.addView(view,new FrameLayout.LayoutParams(-1,-1));pages.put("me",view);
    }
    void accountSettings(){
        if(accountDialog!=null)accountDialog.dismiss();
        LinearLayout c=page();
        if(service.signedIn()){
            note(c,service.email());JSONObject profile=service.profile();if(profile!=null)note(c,"닉네임 · "+profile.optString("nickname"));
            groupRow(c,"닉네임 변경",R.drawable.ic_circle_user_round,()->{
                LinearLayout form=page();EditText name=input(form,"닉네임 (2~20자, 한글·영문·숫자·_)",false);AlertDialog d=dialog("닉네임 변경",form);
                action(form,"저장",()->{String n=name.getText().toString().trim();if(!n.matches("[가-힣A-Za-z0-9_]{2,20}")){toast("닉네임 형식을 확인해주세요");return;}
                    async(()->{service.rpc("community_set_nickname",CampusData.params("p_nickname",n));service.prepare();return true;},ok->{d.dismiss();accountSettings();});});d.show();
            });
            groupRow(c,"차단한 회원 · 정보 기여",R.drawable.ic_clipboard_check,()->community.profile());
            groupRow(c,"로그아웃",0,()->async(()->{service.signOut();return true;},ok->accountChanged()));
            groupRow(c,"사랑방 계정 삭제",0,()->confirm("계정을 영구 삭제할까요?","iOS와 공유하는 로그인 계정과 연결된 서버 데이터에 적용됩니다.",()->async(()->{service.deleteAccount();return true;},ok->{accountChanged();toast("계정을 삭제했어요");})));
        }else groupRow(c,"로그인 / 회원가입",R.drawable.ic_circle_user_round,()->auth(()->accountSettings()));

        gap(c,20);groupRow(c,"개인정보처리방침",0,()->open(BuildConfig.PRIVACY_URL));groupRow(c,"이용약관",0,()->open(BuildConfig.TERMS_URL));accountDialog=dialog("닉네임·계정 관리",c);accountDialog.show();
    }
    void refreshDining(){
        if(System.currentTimeMillis()-fetchedDining<600000)return;
        async(()->{HttpURLConnection conn=(HttpURLConnection)new URL(AppData.ENDPOINT).openConnection();conn.setConnectTimeout(10000);conn.setReadTimeout(20000);
            try{if(conn.getResponseCode()!=200)throw new IllegalStateException("식단 연결 실패");try(java.io.InputStream in=conn.getInputStream()){return new JSONObject(AppData.read(in));}}finally{conn.disconnect();}
        },fresh->{dining.updateDining(fresh);fetchedDining=System.currentTimeMillis();if(restaurants!=null)restaurants.renderList();},error->{});
    }
    void back(){if(!tab.equals("home"))showTab("home");else if(home.closeSheet()){}else finish();}
    @android.annotation.SuppressLint("GestureBackNavigation") // API 33+ uses the registered OnBackInvokedCallback above.
    @Override public void onBackPressed(){back();}
    @Override protected void onResume(){super.onResume();if(home!=null&&tab.equals("home"))home.start();if(dining!=null)refreshDining();}
    @Override protected void onPause(){if(home!=null)home.stop();super.onPause();}
    @Override protected void onDestroy(){if(home!=null)home.destroy();super.onDestroy();}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(home!=null)home.permissionResult();}
}

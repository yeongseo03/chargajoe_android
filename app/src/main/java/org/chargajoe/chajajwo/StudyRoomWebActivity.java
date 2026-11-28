package org.chargajoe.chajajwo;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.*;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import androidx.browser.customtabs.CustomTabsIntent;

/** Displays official schedules without extracting credentials, cookies or reservation records. */
public final class StudyRoomWebActivity extends UiActivity {
    WebView web;
    private String initial,title;
    private FrameLayout browser;
    private LinearLayout error;
    private TextView address,state;
    private ProgressBar progress;
    private boolean closing,failed;
    private final java.util.Set<WebView> popups=new java.util.HashSet<>();
    private final Handler clock=new Handler(Looper.getMainLooper());
    private final Runnable timeout=()->showError("공식 사이트의 응답이 늦어지고 있어요.");
    static void open(Context c,String url,String title,boolean login){
        if(!StudyRoomSources.allowed(url))return;
        if(login||StudyRoomSources.schoolBrowser(url)){
            try{new CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(c,Uri.parse(url));}
            catch(android.content.ActivityNotFoundException e){Toast.makeText(c,"학교 예약 화면을 열 브라우저가 필요해요.",Toast.LENGTH_LONG).show();}
            return;
        }
        c.startActivity(new Intent(c,StudyRoomWebActivity.class).putExtra("url",url).putExtra("title",title));
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);initial=getIntent().getStringExtra("url");title=getIntent().getStringExtra("title");
        if(!StudyRoomSources.allowed(initial)){finish();return;}
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::back);
        LinearLayout root=column();root.setBackgroundColor(WHITE);
        toolbar(root,title,iconButton(R.drawable.ic_chevron_left,"시간표 뒤로",TEAL,this::back),iconButton(R.drawable.ic_x,"시간표 닫기",SUB,this::finish));
        LinearLayout tools=column();tools.setPadding(dp(16),dp(4),dp(16),dp(6));
        address=text(Uri.parse(initial).getHost(),12,SUB,false);tools.addView(address);
        state=text(getIntent().getBooleanExtra("login",false)?"학교 로그인 후 그룹스터디룸·날짜·호실을 선택하세요.":"공식 신청 현황을 불러오고 있어요.",13,INK,false);tools.addView(state);root.addView(tools);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        browser=new FrameLayout(this);root.addView(browser,new LinearLayout.LayoutParams(-1,0,1));
        error=column();error.setPadding(dp(24),dp(24),dp(24),dp(24));browser.addView(error,new FrameLayout.LayoutParams(-1,-1));error.setVisibility(View.GONE);
        LinearLayout actions=row();actions.addView(button("새로고침",this::reload),new LinearLayout.LayoutParams(0,dp(48),1));
        actions.addView(button("브라우저로 열기",this::external),new LinearLayout.LayoutParams(0,dp(48),1));root.addView(actions);insetScreen(root);
        // Let the native loading screen attach before cold WebView initialization.
        browser.post(()->{if(closing||isFinishing()||isDestroyed()||web!=null)return;if(ensureWeb()&&(saved==null||web.restoreState(saved)==null))load(initial);});
    }
    @SuppressLint("SetJavaScriptEnabled") private void createWeb(){
        web=new WebView(this);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);s.setSafeBrowsingEnabled(true);s.setSaveFormData(false);
        s.setSupportZoom(true);s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);
        s.setSupportMultipleWindows(true);s.setJavaScriptCanOpenWindowsAutomatically(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setDownloadListener((url,agent,disposition,type,length)->toast("파일은 공식 사이트를 브라우저로 열어 확인해 주세요."));
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                if(r.isForMainFrame()&&StudyRoomSources.schoolBrowser(r.getUrl().toString())){open(StudyRoomWebActivity.this,r.getUrl().toString(),title,true);return true;}
                if(StudyRoomSources.allowed(r.getUrl().toString()))return false;
                if(r.isForMainFrame())toast("이 링크는 공식 시간표 화면에서 열 수 없어요.");return true;
            }
            @Override public void onPageStarted(WebView v,String url,Bitmap icon){
                if(!StudyRoomSources.allowed(url)){v.stopLoading();showError("허용된 공식 사이트로 연결되지 않았어요.");return;}
                failed=false;error.setVisibility(View.GONE);v.setVisibility(View.VISIBLE);progress.setVisibility(View.VISIBLE);
                address.setText(Uri.parse(url).getHost());state.setText("공식 화면을 불러오고 있어요…");clock.removeCallbacks(timeout);clock.postDelayed(timeout,30000);
            }
            @Override public void onPageFinished(WebView v,String url){
                if(failed||!StudyRoomSources.allowed(url))return;clock.removeCallbacks(timeout);progress.setVisibility(View.GONE);
                String time=LocalTime.now(ZoneId.of("Asia/Seoul")).format(DateTimeFormatter.ofPattern("HH:mm"));
                state.setText(String.format(java.util.Locale.KOREA,"공식 화면 · %s 불러옴 · 새로고침으로 갱신",time));
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())showError("네트워크 연결을 확인하고 다시 시도해 주세요.");}
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){if(r.isForMainFrame()&&e.getStatusCode()>=400)showError("공식 사이트에 연결하지 못했어요.");}
            @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){h.cancel();showError("공식 사이트의 보안 연결을 확인하지 못했어요.");}
            @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){browser.removeView(v);v.destroy();web=null;showError("시간표 화면을 다시 열어 주세요.");return true;}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView v,int value){progress.setProgress(value);}
            @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
            @Override public boolean onCreateWindow(WebView v,boolean dialog,boolean gesture,Message result){
                if(!gesture)return false;
                WebView popup=new WebView(StudyRoomWebActivity.this);
                popups.add(popup);
                popup.setWebViewClient(new WebViewClient(){
                    private boolean routed;
                    private void redirect(String url){if(routed||"about:blank".equals(url))return;routed=true;popup.stopLoading();if(StudyRoomSources.allowed(url))load(url);else toast("공식 시간표 링크만 열 수 있어요.");popups.remove(popup);popup.destroy();}
                    @Override public boolean shouldOverrideUrlLoading(WebView ignored,WebResourceRequest r){redirect(r.getUrl().toString());return true;}
                    @Override public void onPageStarted(WebView ignored,String url,Bitmap icon){redirect(url);}
                });((WebView.WebViewTransport)result.obj).setWebView(popup);result.sendToTarget();return true;
            }
        });browser.addView(web,0,new FrameLayout.LayoutParams(-1,-1));
    }
    private boolean ensureWeb(){
        try{if(web==null)createWeb();return true;}
        catch(RuntimeException e){if(web!=null){browser.removeView(web);web.destroy();web=null;}showError("이 기기에서 웹 화면을 열 수 없어요. 브라우저로 열어 주세요.");return false;}
    }
    private void load(String url){if(closing||web==null||!StudyRoomSources.allowed(url))return;if(StudyRoomSources.schoolBrowser(url)){open(this,url,title,true);return;}web.loadUrl(url);}
    private void reload(){if(!ensureWeb())return;String current=web.getUrl();load(StudyRoomSources.allowed(current)?current:initial);}
    private void external(){String url=web==null||getIntent().getBooleanExtra("login",false)?initial:web.getUrl();if(!StudyRoomSources.allowed(url))url=initial;
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("브라우저를 열 수 없어요.");}}
    private void showError(String message){
        if(closing)return;failed=true;clock.removeCallbacks(timeout);progress.setVisibility(View.GONE);state.setText("예약 현황 확인 불가");
        if(web!=null){web.stopLoading();web.setVisibility(View.INVISIBLE);}error.removeAllViews();title(error,"예약 시간을 불러오지 못했어요");
        note(error,message);note(error,"빈 방이라는 뜻이 아니에요. 새로고침하거나 브라우저로 열어 확인해 주세요.");
        if(getIntent().getBooleanExtra("login",false))action(error,"학교 로그인부터 다시 열기",()->load(initial));error.setVisibility(View.VISIBLE);
    }
    private void back(){if(web!=null&&web.canGoBack())web.goBack();else finish();}
    @SuppressLint("GestureBackNavigation") @Override public void onBackPressed(){back();}
    @Override public void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);if(web!=null)web.saveState(out);}
    @Override public void onPause(){if(web!=null)web.onPause();super.onPause();}
    @Override public void onResume(){super.onResume();if(web!=null)web.onResume();}
    @Override public void onDestroy(){closing=true;clock.removeCallbacksAndMessages(null);for(WebView popup:new java.util.ArrayList<>(popups))popup.destroy();popups.clear();if(web!=null){web.stopLoading();browser.removeView(web);web.destroy();web=null;}super.onDestroy();}
}

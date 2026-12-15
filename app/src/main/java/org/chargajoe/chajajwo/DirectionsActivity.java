package org.chargajoe.chajajwo;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.window.OnBackInvokedCallback;
import java.util.HashSet;
import java.util.Set;

/** Official map web pages stay inside this activity, including popup and legacy links. */
public final class DirectionsActivity extends UiActivity {
    WebView web;private FrameLayout browser;private LinearLayout error;
    private TextView landing,blocked;private ProgressBar loading;private Button back;
    private String initial;private boolean failed,closing,previousCookieAcceptance;
    private final Handler clock=new Handler(Looper.getMainLooper());
    private final Set<String> origins=new HashSet<>();
    private final Runnable timeout=()->showError();
    private OnBackInvokedCallback systemBack;

    static void open(Context context,String address,String title){
        String safe=DirectionsURL.inApp(address);if(safe==null)return;
        context.startActivity(new Intent(context,DirectionsActivity.class).putExtra("url",safe).putExtra("title",title));
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);initial=DirectionsURL.inApp(getIntent().getStringExtra("url"));if(initial==null){finish();return;}
        previousCookieAcceptance=CookieManager.getInstance().acceptCookie();CookieManager.getInstance().setAcceptCookie(false);
        LinearLayout shell=column();insetScreen(shell);LinearLayout bar=row();bar.setPadding(dp(6),0,dp(6),0);
        back=iconButton(R.drawable.ic_chevron_left,"길찾기 뒤로 가기",TEAL,this::navigateBack);bar.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout titles=column();titles.setPadding(0,dp(6),0,dp(6));TextView title=text("길찾기",17,INK,true);markHeading(title);titles.addView(title);
        TextView subtitle=text(getIntent().getStringExtra("title"),12,SUB,false);subtitle.setMaxLines(2);subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);titles.addView(subtitle);bar.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
        bar.addView(iconButton(R.drawable.ic_refresh_cw,"새로고침",TEAL,this::reload),new LinearLayout.LayoutParams(dp(48),dp(48)));
        bar.addView(iconButton(R.drawable.ic_x,"닫기",SUB,this::finish),new LinearLayout.LayoutParams(dp(48),dp(48)));shell.addView(bar);
        landing=text("‘설치없이 지도보기’를 선택하면 이 화면에서 경로를 확인할 수 있어요.",14,TEAL,false);landing.setPadding(dp(16),dp(12),dp(16),dp(12));landing.setBackgroundColor(0xFFE4F3F1);landing.setVisibility(View.GONE);shell.addView(landing);
        blocked=text("외부 앱으로 연결되는 기능이에요. 이 화면에서 길찾기를 계속할 수 있어요.  ×",13,SUB,false);blocked.setPadding(dp(16),dp(10),dp(16),dp(10));blocked.setOnClickListener(v->blocked.setVisibility(View.GONE));blocked.setVisibility(View.GONE);shell.addView(blocked);
        loading=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);shell.addView(loading,new LinearLayout.LayoutParams(-1,dp(3)));
        browser=new FrameLayout(this);shell.addView(browser,new LinearLayout.LayoutParams(-1,0,1));
        error=page();title(error,"길찾기를 불러오지 못했어요");note(error,"인터넷 연결을 확인하고 다시 시도해주세요.");action(error,"다시 시도",this::reload);error.setVisibility(View.GONE);
        createWebView();browser.addView(error,new FrameLayout.LayoutParams(-1,-1));
        if(Build.VERSION.SDK_INT>=33){systemBack=this::navigateBack;getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,systemBack);}
        if(saved==null||web.restoreState(saved)==null)load(initial);else updateNavigation();
    }
    @SuppressLint("SetJavaScriptEnabled") private void createWebView(){
        web=new WebView(this);web.setContentDescription("앱 내부 카카오 길찾기");WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSafeBrowsingEnabled(true);settings.setSupportMultipleWindows(true);settings.setJavaScriptCanOpenWindowsAutomatically(false);settings.setSaveFormData(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setOnLongClickListener(v->true);web.setLongClickable(false);web.setDownloadListener((url,agent,disposition,type,length)->blocked.setVisibility(View.VISIBLE));
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return navigate(request.getUrl().toString(),request.hasGesture());}
            @Override public void onPageStarted(WebView view,String url,Bitmap icon){
                if(DirectionsURL.inApp(url)==null){view.stopLoading();return;}failed=false;error.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);loading.setVisibility(View.VISIBLE);clock.removeCallbacks(timeout);clock.postDelayed(timeout,25000);remember(url);updateNavigation();
            }
            @Override public void onPageFinished(WebView view,String url){clock.removeCallbacks(timeout);loading.setVisibility(View.GONE);updateNavigation();}
            @Override public void doUpdateVisitedHistory(WebView view,String url,boolean reload){updateNavigation();}
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError failure){if(request.isForMainFrame())showError();}
            @Override public void onReceivedHttpError(WebView view,WebResourceRequest request,WebResourceResponse response){if(request.isForMainFrame()&&response.getStatusCode()>=400)showError();}
            @Override public void onReceivedSslError(WebView view,SslErrorHandler handler,SslError failure){handler.cancel();showError();}
            @Override public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail){browser.removeView(view);view.destroy();web=null;showError();return true;}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView view,int progress){loading.setProgress(progress);updateNavigation();}
            @Override public boolean onCreateWindow(WebView view,boolean dialog,boolean userGesture,Message result){
                String address=view.getHitTestResult()==null?null:view.getHitTestResult().getExtra();
                if(address!=null){navigatePopup(address);return false;}
                WebView popup=new WebView(DirectionsActivity.this);
                popup.setWebViewClient(new WebViewClient(){
                    @Override public boolean shouldOverrideUrlLoading(WebView ignored,WebResourceRequest request){navigatePopup(request.getUrl().toString());popup.destroy();return true;}
                    @Override public void onPageStarted(WebView ignored,String url,Bitmap icon){popup.stopLoading();navigatePopup(url);popup.destroy();}
                });((WebView.WebViewTransport)result.obj).setWebView(popup);result.sendToTarget();return true;
            }
        });browser.addView(web,0,new FrameLayout.LayoutParams(-1,-1));
    }
    private void remember(String address){Uri url=Uri.parse(address);origins.add("https://"+url.getHost());}
    private boolean navigate(String address,boolean gesture){
        String safe=DirectionsURL.inApp(address);
        if(safe==null){if(gesture)blocked.setVisibility(View.VISIBLE);return true;}
        remember(safe);if(!safe.equals(address)){load(safe);return true;}return false;
    }
    private void navigatePopup(String address){String safe=DirectionsURL.inApp(address);if(safe==null)blocked.setVisibility(View.VISIBLE);else load(safe);}
    private void load(String address){if(closing||DirectionsURL.inApp(address)==null)return;failed=false;error.setVisibility(View.GONE);loading.setVisibility(View.VISIBLE);web.loadUrl(address);}
    private void showError(){if(closing)return;failed=true;clock.removeCallbacks(timeout);loading.setVisibility(View.GONE);if(web!=null)web.setVisibility(View.INVISIBLE);error.setVisibility(View.VISIBLE);}
    private void reload(){
        blocked.setVisibility(View.GONE);failed=false;error.setVisibility(View.GONE);
        if(web==null)createWebView();web.setVisibility(View.VISIBLE);
        String current=DirectionsURL.inApp(web.getUrl());load(current==null?initial:current);
    }
    private void updateNavigation(){if(web==null)return;back.setEnabled(web.canGoBack());landing.setVisibility("applink.map.kakao.com".equals(Uri.parse(web.getUrl()==null?initial:web.getUrl()).getHost())?View.VISIBLE:View.GONE);}
    private void navigateBack(){if(web!=null&&web.canGoBack()){failed=false;error.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);web.goBack();}else finish();}
    // API 33+ uses the registered OnBackInvokedCallback; keep the API 26–32 fallback.
    @SuppressLint("GestureBackNavigation") @Override public void onBackPressed(){navigateBack();}
    @Override public void onSaveInstanceState(Bundle saved){super.onSaveInstanceState(saved);if(web!=null)web.saveState(saved);}
    @Override public void onPause(){if(web!=null)web.onPause();super.onPause();}
    @Override public void onResume(){super.onResume();if(web!=null)web.onResume();}
    @Override public void onDestroy(){
        closing=true;clock.removeCallbacksAndMessages(null);
        if(Build.VERSION.SDK_INT>=33&&systemBack!=null)getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(systemBack);
        if(web!=null){web.stopLoading();browser.removeView(web);web.clearHistory();web.clearCache(true);web.destroy();web=null;}
        for(String origin:origins)WebStorage.getInstance().deleteOrigin(origin);
        if(initial!=null)CookieManager.getInstance().setAcceptCookie(previousCookieAcceptance);super.onDestroy();
    }
}

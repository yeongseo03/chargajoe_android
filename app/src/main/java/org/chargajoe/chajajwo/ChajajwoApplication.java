package org.chargajoe.chajajwo;

import android.app.Application;
import com.kakao.vectormap.KakaoMapSdk;

public final class ChajajwoApplication extends Application {
    private AppAnalytics analytics;
    synchronized AppAnalytics analytics(){if(analytics==null)analytics=new AppAnalytics(this,account());return analytics;}
    private SupabaseApi account;
    synchronized SupabaseApi account(){if(account==null)account=new SupabaseApi(this);return account;}
    private CampusData campus;
    private AppData dining;
    synchronized CampusData campus() {
        if(campus==null)try{campus=new CampusData(this);}catch(Exception e){throw new IllegalStateException("Invalid bundled iOS contract",e);}
        return campus;
    }
    synchronized AppData dining(){if(dining==null)dining=new AppData(this);return dining;}
    @Override public void onCreate() {
        super.onCreate();
        RetiredVisitReminders.clear(this);
        analytics();
        if (!BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) KakaoMapSdk.init(this, BuildConfig.KAKAO_NATIVE_KEY);
    }
}

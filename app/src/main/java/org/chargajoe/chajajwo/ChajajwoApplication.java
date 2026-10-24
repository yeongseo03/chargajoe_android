package org.chargajoe.chajajwo;

import android.app.Application;
import com.kakao.vectormap.KakaoMapSdk;

public final class ChajajwoApplication extends Application {
    @Override public void onCreate() {
        super.onCreate();
        if (!BuildConfig.KAKAO_NATIVE_KEY.isEmpty()) KakaoMapSdk.init(this, BuildConfig.KAKAO_NATIVE_KEY);
    }
}

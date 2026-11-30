package org.chargajoe.chajajwo;
import android.content.*;
import android.os.Bundle;
import android.widget.*;

/** An always reachable choice for both guest and signed-in users. */
public final class AnalyticsSettingsActivity extends UiActivity {
    static void open(Context c){c.startActivity(new Intent(c,AnalyticsSettingsActivity.class));}
    @Override public void onCreate(Bundle saved){super.onCreate(saved);render();}
    private boolean deleting;
    void render(){
        AppAnalytics analytics=((ChajajwoApplication)getApplication()).analytics();
        LinearLayout root=column();toolbar(root,"찾아줘 설정",iconButton(R.drawable.ic_chevron_left,"뒤로",TEAL,this::finish),null);
        LinearLayout body=page();root.addView(scroll(body));insetScreen(root);
        section(body,"서비스 이용 분석 (선택)");
        Switch choice=new Switch(this);choice.setText("앱 이용 분석 허용");choice.setTextSize(16);choice.setChecked(analytics.allowed());choice.setPadding(0,dp(12),0,dp(12));body.addView(choice,new LinearLayout.LayoutParams(-1,dp(56)));
        note(body,"화면 조회, 전면 이용시간, 앱 버전과 임의 방문 ID를 서비스 개선에 사용합니다. 로그인하면 회원 ID와 연결됩니다. 상세 기록은 90일 동안 보관합니다.");
        note(body,"정확한 위치, 이동 경로, 검색어와 화면 내용은 수집하지 않습니다. 허용하지 않아도 모든 기능을 이용할 수 있습니다.");
        choice.setOnCheckedChangeListener((v,checked)->{analytics.setConsent(checked);toast(checked?"이용 분석을 허용했어요":"이용 분석을 중지하고 기기의 대기 기록을 지웠어요");});
        gap(body,20);groupRow(body,"개인정보처리방침",0,()->open(BuildConfig.PRIVACY_URL));
        SupabaseApi api=((ChajajwoApplication)getApplication()).account();
        if(api.signedIn()){
            section(body,"계정");groupRow(body,"로그아웃",0,()->async(()->{api.signOut();return true;},ok->render()));
            groupRow(body,"계정 영구 삭제",0,()->withdraw(api));
        }
        if(BuildConfig.DEBUG){gap(body,20);note(body,"개발 버전의 이용 기록은 연결 테스트 데이터로 구분됩니다.");}
    }
    void withdraw(SupabaseApi api){
        if(deleting)return;
        String[] codes={"not_provided","not_useful","inaccurate","difficult","privacy","alternative","other"};
        String[] labels={"선택 안 함","원하는 정보가 없어요","정보가 정확하지 않아요","사용하기 어려워요","개인정보가 걱정돼요","다른 서비스를 이용해요","기타"};int[] choice={0};
        new android.app.AlertDialog.Builder(this).setTitle("탈퇴 사유 (선택)").setSingleChoiceItems(labels,0,(d,w)->choice[0]=w).setNegativeButton("취소",null)
            .setPositiveButton("다음",(d,w)->new android.app.AlertDialog.Builder(this).setTitle("계정을 영구 삭제할까요?").setMessage("계정과 연결 기록을 복구할 수 없습니다. 사유는 삭제가 성공했을 때만 익명 통계로 저장합니다.").setNegativeButton("취소",null)
                .setPositiveButton("영구 삭제",(confirm,which)->{if(deleting)return;deleting=true;async(()->{api.deleteAccount(codes[choice[0]]);return true;},ok->{deleting=false;render();toast("계정을 삭제했어요");},error->{deleting=false;toast(error);});}).show()).show();
    }
}

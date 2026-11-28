package org.chargajoe.chajajwo;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;

/** Native directory with honest access states and live, first-party timetables. */
public final class StudyRoomsActivity extends UiActivity {
    private String selected="kwanjeong";
    static void open(Context context,String source){
        context.startActivity(new Intent(context,StudyRoomsActivity.class).putExtra("source",source));
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);selected=StudyRoomSources.find(saved==null?getIntent().getStringExtra("source"):saved.getString("source")).id;render();
    }
    void render(){
        StudyRoomSources.Source source=StudyRoomSources.find(selected);
        LinearLayout root=column();root.setBackgroundColor(WHITE);
        toolbar(root,"스터디룸 예약 현황",iconButton(R.drawable.ic_chevron_left,"뒤로",TEAL,this::finish),null);
        LinearLayout body=page();root.addView(scroll(body),new LinearLayout.LayoutParams(-1,0,1));insetScreen(root);
        title(body,"언제 비어 있는지 확인해요");
        note(body,"도서관별 공식 예약 화면에서 날짜와 호실별 시간을 확인하세요.");gap(body,12);
        String[] labels=new String[StudyRoomSources.ALL.size()];int active=0;
        for(int i=0;i<labels.length;i++){labels[i]=StudyRoomSources.ALL.get(i).name;if(StudyRoomSources.ALL.get(i).id.equals(selected))active=i;}
        chips(body,labels,active,index->{selected=StudyRoomSources.ALL.get(index).id;render();});
        LinearLayout card=card(body);title(card,source.name);note(card,source.location);
        section(card,"운영시간");card.addView(text(source.hours,20,INK,true));note(card,"공식 운영 안내 · 실제 예약 시간은 아래에서 확인");
        section(card,source.status);note(card,source.detail);note(card,source.access);
        if(source.id.equals("kwanjeong")){
            action(card,"로그인하고 방별 시간표 보기",()->StudyRoomWebActivity.open(this,source.url,source.name,true));
            note(card,"학교 로그인과 호환되는 브라우저 탭에서 열어요. 찾아줘는 학교 아이디·비밀번호를 읽거나 별도로 저장하지 않아요.");
            note(card,"매일 02:30–04:00에는 S카드 서버 점검으로 예약이 제한될 수 있어요.");
        }else if(source.id.equals("dental")){
            action(card,"공개 예약 시간표 보기",()->StudyRoomWebActivity.open(this,source.url,source.name,false));
        }else if(source.id.equals("vet")){
            action(card,"공식 신청 현황 페이지 확인",()->StudyRoomWebActivity.open(this,source.url,source.name,false));
        }
        Button phone=button("도서관 문의 · "+source.phone,()->{
            try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+source.phone)));}catch(Exception e){toast("전화 앱을 열 수 없어요");}
        });phone.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);card.addView(phone,new LinearLayout.LayoutParams(-1,dp(52)));
        LinearLayout info=card(body);section(info,"시간표 확인 방법");
        note(info,"운영시간과 예약된 시간은 달라요. 시간표를 열 때 공식 사이트에서 직접 불러오며, 새로고침으로 최신 화면을 확인할 수 있어요.");
        note(info,"로그인 필요·연결 실패·시간표 미제공 상태를 빈 방으로 표시하지 않아요. 예약 신청과 취소는 공식 시스템에서 진행해 주세요.");
        groupRow(info,"도서관 공식 시설 안내",R.drawable.ic_chevron_right,()->StudyRoomWebActivity.open(this,StudyRoomSources.GUIDE,"그룹스터디룸 공식 안내",false));
    }
    @Override public void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("source",selected);}
}

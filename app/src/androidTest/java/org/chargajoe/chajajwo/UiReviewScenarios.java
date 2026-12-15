package org.chargajoe.chajajwo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import java.io.File;
import org.json.JSONObject;

/** Runs the same layout checks at the configured emulator width and font scale. */
final class UiReviewScenarios {
    static void run(Instrumentation test){
        LatestParityScenarios qa=new LatestParityScenarios(test);
        Bundle result=new Bundle();
        try{
            qa.output=new File(test.getTargetContext().getExternalFilesDir(null),"ui-review-qa");
            qa.output.mkdirs();
            MainActivity main=(MainActivity)qa.start(MainActivity.class,new Intent().addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK));
            qa.activity=main;
            qa.waitFor(()->main.home.view.getWidth()>0,15000,"Home layout");
            View navigation=(View)LatestParityScenarios.get(main,"navigation");
            for(String label:new String[]{"홈","식당","게임"})control(qa,navigation,label);
            for(String label:new String[]{"건물 간 길찾기","지도 빠른 메뉴"})control(qa,label);
            qa.capture("01-home");
            EditText search=(EditText)LatestParityScenarios.get(main.home,"search");
            InputMethodManager ime=main.getSystemService(InputMethodManager.class);
            qa.onMain(()->{search.requestFocus();ime.showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);search.setText("관정");});
            qa.waitFor(()->imeVisible(main)&&!navigation.isShown(),8000,"Keyboard hides bottom navigation");
            control(qa,"검색어 지우기");
            qa.capture("02-home-search-ime");
            qa.click("검색어 지우기");qa.require(search.length()==0,"Clear button empties Home search");
            qa.onMain(()->ime.hideSoftInputFromWindow(search.getWindowToken(),0));
            qa.waitFor(()->!imeVisible(main)&&navigation.isShown(),8000,"Navigation returns after typing");
            qa.onMain(()->qa.find(navigation,"식당").performClick());
            for(String label:new String[]{"카페","아침","점심","저녁","전체","즐겨찾기","가격","지금 운영 중"})control(qa,label);
            qa.capture("03-dining");
            qa.click("게임");
            for(String label:new String[]{"보물 도감 열기","의뢰 위치 지도","퀘스트 의뢰하기"})control(qa,label);
            qa.capture("04-game");
            EditText quests=(EditText)qa.find("퀘스트·장소 검색");
            qa.onMain(()->quests.setText("찾을 수 없는 의뢰 01234"));
            qa.require(qa.find("수업 사이 추천 퀘스트")==null&&qa.find("보물 도감 열기")==null,"Search focuses on quest results");
            for(String label:new String[]{"심부름","선착순","결과 보상","가까운순","검색어 지우기"})control(qa,label);
            qa.capture("05-game-search");
            qa.click("검색어 지우기");qa.require(qa.find("보물 도감 열기")!=null,"Clearing search restores shortcuts");
            qa.activity=qa.start(PlannerActivity.class,new Intent().putExtra("page","timetable"));
            control(qa,"수업 추가");qa.capture("06-timetable");qa.onMain(qa.activity::finish);
            qa.activity=qa.start(StudyRoomsActivity.class,new Intent());
            TextView schedule=(TextView)control(qa,"로그인하고 방별 시간표 보기");
            qa.require(qa.onMainValue(()->schedule.getTop()<qa.find("운영시간").getTop()),"Official schedule action precedes operating hours");
            qa.capture("07-studyrooms");qa.onMain(qa.activity::finish);
            JSONObject hall=main.campus.catalog.all().stream().filter(b->"63".equals(b.optString("number"))).findFirst().orElseThrow();
            qa.activity=qa.start(BuildingActivity.class,new Intent().putExtra("building",hall.optString("id")));
            control(qa,"건물 화면 펼치기");qa.click("건물 화면 펼치기");control(qa,"건물 화면 접기");
            for(String label:new String[]{"시설정보","식당·카페·편의시설","이용 안내"})control(qa,label);
            qa.capture("08-building");
            qa.click("이용 안내");qa.require(qa.find("이용 안내").isSelected(),"Switch to building guide");
            qa.onMain(qa.activity::finish);
            qa.activity=qa.start(DirectionsPlannerActivity.class,new Intent());
            control(qa,"경로 보기");
            for(DirectionsURL.Transport choice:DirectionsURL.Transport.values()){
                View mode=qa.find(choice.title);
                qa.require(mode!=null,"Route mode "+choice.title);
                qa.onMain(()->mode.requestRectangleOnScreen(new Rect(0,0,mode.getWidth(),mode.getHeight()),true));
                control(qa,choice.title);
            }
            qa.capture("09-directions");qa.onMain(qa.activity::finish);
            result.putString("status","passed");
            result.putString("checks","Home search and IME, dining filters, game search and touch sizes, timetable, study-room hierarchy, building tabs, routing modes");
        }catch(Throwable e){
            result.putString("status","failed");
            result.putString("error",android.util.Log.getStackTraceString(e));
        }
        test.finish("passed".equals(result.getString("status"))?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }

    private static boolean imeVisible(Activity activity){
        WindowInsets insets=activity.getWindow().getDecorView().getRootWindowInsets();
        return insets!=null&&insets.isVisible(WindowInsets.Type.ime());
    }

    private static View control(LatestParityScenarios qa,String label){
        return control(qa,qa.activity.getWindow().getDecorView(),label);
    }

    private static View control(LatestParityScenarios qa,View root,String label){
        View view=qa.onMainValue(()->qa.find(root,label));qa.require(view!=null,"Missing control "+label);
        qa.onMain(()->{
            Rect visible=new Rect();
            int touch=((UiActivity)qa.activity).dp(UiActivity.TOUCH);
            qa.require(view.getGlobalVisibleRect(visible)&&visible.width()==view.getWidth()&&visible.height()==view.getHeight(),"Visible without clipping: "+label);
            qa.require(view.getWidth()>=touch&&view.getHeight()>=touch,"Minimum 48dp touch target: "+label);
            if(view instanceof TextView&&((TextView)view).length()>0){
                TextView text=(TextView)view;
                android.text.Layout layout=text.getLayout();
                qa.require(layout!=null&&layout.getHeight()<=text.getHeight()-text.getCompoundPaddingTop()-text.getCompoundPaddingBottom(),"Text fits the control: "+label);
                for(int line=0;line<layout.getLineCount();line++)qa.require(layout.getEllipsisCount(line)==0,"Full label: "+label);
            }
        });
        return view;
    }
}

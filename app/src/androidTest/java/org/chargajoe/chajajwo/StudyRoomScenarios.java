package org.chargajoe.chajajwo;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.View;
import android.webkit.WebSettings;
import android.widget.TextView;
import java.io.File;
import org.json.JSONObject;

/** Read-only navigation QA; no school login, form submission or reservations. */
final class StudyRoomScenarios {
    static void run(Instrumentation test){
        LatestParityScenarios qa=new LatestParityScenarios(test);Bundle result=new Bundle();
        try{
            qa.output=new File(test.getTargetContext().getExternalFilesDir(null),"study-room-qa");qa.output.mkdirs();
            MainActivity main=(MainActivity)qa.start(MainActivity.class,new Intent().addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK));qa.activity=main;
            qa.require(qa.find("스터디룸")!=null,"Home entry");
            Instrumentation.ActivityMonitor monitor=test.addMonitor(StudyRoomsActivity.class.getName(),null,false);
            qa.click("스터디룸");StudyRoomsActivity rooms=(StudyRoomsActivity)test.waitForMonitorWithTimeout(monitor,10000);test.removeMonitor(monitor);
            qa.require(rooms!=null,"Home → study rooms");qa.activity=rooms;test.waitForIdleSync();
            qa.require(qa.find("로그인하고 방별 시간표 보기")!=null,"Kwanjeong authenticated timetable action");
            qa.require(qa.find("매일 09:00–23:00")!=null,"Operating hours distinct from reservations");qa.capture("01-kwanjeong");
            qa.click("농학도서관");qa.require(qa.find("전화로 예약 시간 확인")!=null,"Telephone-only source");qa.capture("02-agriculture");
            qa.click("수의학도서관");qa.require(qa.find("시간표 제공 여부 확인 필요")!=null,"Unavailable schedule is unknown");qa.capture("03-veterinary");
            qa.click("치의학도서관");qa.require(qa.find("공개 예약 시간표 보기")!=null,"Public calendar source");qa.capture("04-dentistry");
            qa.passed.add("Home action; four source states; operating hours do not imply availability");
            monitor=test.addMonitor(StudyRoomWebActivity.class.getName(),null,false);qa.click("공개 예약 시간표 보기");
            StudyRoomWebActivity calendar=(StudyRoomWebActivity)test.waitForMonitorWithTimeout(monitor,10000);test.removeMonitor(monitor);
            qa.require(calendar!=null,"Public calendar in app");qa.activity=calendar;test.waitForIdleSync();
            qa.require(qa.onMainValue(()->calendar.web.getSettings().getMixedContentMode())==WebSettings.MIXED_CONTENT_NEVER_ALLOW,"No mixed content");
            qa.require(!qa.onMainValue(()->calendar.web.getSettings().getAllowFileAccess()),"No local file access");
            qa.waitFor(()->((android.widget.ProgressBar)LatestParityScenarios.get(calendar,"progress")).getVisibility()!=View.VISIBLE,40000,"Calendar load or explicit failure");
            String state=qa.onMainValue(()->((TextView)LatestParityScenarios.get(calendar,"state")).getText().toString());
            qa.passed.add("Public calendar network outcome: "+state);qa.capture("05-public-calendar");
            qa.onMain(()->{calendar.web.getSettings().setBlockNetworkLoads(true);calendar.web.loadUrl(StudyRoomSources.find("dental").url);});
            qa.waitFor(()->qa.find("예약 현황 확인 불가")!=null,10000,"Offline state");
            qa.require(qa.find("빈 방이라는 뜻이 아니에요. 새로고침하거나 브라우저로 열어 확인해 주세요.")!=null,"Failure must not report free rooms");qa.capture("06-offline");
            qa.onMain(()->calendar.web.getSettings().setBlockNetworkLoads(false));
            IntentFilter filter=new IntentFilter(Intent.ACTION_VIEW);filter.addDataScheme("https");
            Instrumentation.ActivityMonitor external=test.addMonitor(filter,new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null),true);
            qa.click("브라우저로 열기");qa.require(external.getHits()==1,"Browser fallback");test.removeMonitor(external);
            qa.passed.add("In-app calendar; secure browser settings; offline unknown state; external browser fallback");
            qa.onMain(calendar::finish);qa.activity=rooms;qa.waitFor(()->qa.find("관정도서관")!=null,10000,"Directory resumed after browser");qa.click("관정도서관");
            IntentFilter schoolFilter=new IntentFilter(Intent.ACTION_VIEW);schoolFilter.addDataScheme("https");
            Instrumentation.ActivityMonitor schoolBrowser=test.addMonitor(schoolFilter,new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null),true);
            qa.click("로그인하고 방별 시간표 보기");qa.require(schoolBrowser.getHits()==1,"School SSO uses browser tab");test.removeMonitor(schoolBrowser);
            qa.passed.add("Kwanjeong opens official HTTPS reservation URL in Custom Tab; no credentials submitted");qa.capture("07-school-browser-entry");
            qa.onMain(rooms::finish);qa.activity=main;test.waitForIdleSync();
            JSONObject library=main.campus.catalog.all().stream().filter(b->"62-1".equals(b.optString("number"))).findFirst().orElseThrow();
            BuildingActivity building=(BuildingActivity)qa.start(BuildingActivity.class,new Intent().putExtra("building",library.optString("id")));qa.activity=building;
            qa.waitFor(()->qa.find("스터디룸 예약 시간표")!=null,10000,"Building detail entry");qa.capture("08-library-building");qa.onMain(building::finish);
            qa.activity=main;qa.waitFor(()->qa.find("홈")!=null,10000,"Home resumed");qa.onMain(()->((android.widget.EditText)LatestParityScenarios.get(main.home,"search")).setText("스터디룸"));
            qa.require(qa.find("스터디룸 예약 시간표")!=null,"Search entry");qa.capture("09-search");qa.passed.add("Library building details and home search link to schedules");
            result.putString("status","passed");result.putStringArrayList("checks",qa.passed);
            result.putString("limits","Authenticated Kwanjeong room/date selector requires school login; no login or reservation submitted. Official calendars may be unavailable over emulator networking.");
        }catch(Throwable e){result.putString("status","failed");result.putString("error",android.util.Log.getStackTraceString(e));try{qa.capture("FAILED");}catch(Exception ignored){}}
        test.finish("passed".equals(result.getString("status"))?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }
}

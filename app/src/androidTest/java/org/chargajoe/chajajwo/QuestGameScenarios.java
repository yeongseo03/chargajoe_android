package org.chargajoe.chajajwo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.SystemClock;
import java.io.File;
import java.time.ZonedDateTime;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Device-only fixtures for the game and quest screen. No account or mutations are required. */
final class QuestGameScenarios {
    static void run(Instrumentation test){
        Bundle result=new Bundle();
        LatestParityScenarios qa=new LatestParityScenarios(test);
        SharedPreferences prefs=test.getTargetContext().getSharedPreferences("campus-planner",0);
        String key="cj_campus_planner_v1",original=prefs.getString(key,null);
        int treasureCount=new TreasureStore(test.getTargetContext()).count();
        try{
            qa.output=new File(test.getTargetContext().getExternalFilesDir(null),"quest-game-qa");
            qa.output.mkdirs();
            MainActivity main=(MainActivity)qa.start(MainActivity.class,new Intent().addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK));
            qa.activity=main;
            qa.waitFor(()->LatestParityScenarios.get(main.home,"map")!=null,45000,"Native map ready");
            qa.click("게임");
            qa.waitFor(()->!Boolean.TRUE.equals(LatestParityScenarios.get(main.quests,"loading")),20000,"Initial public feed terminates");
            qa.require(qa.find("캠퍼스 퀘스트")!=null&&qa.find("퀘스트 의뢰하기")!=null,"Game and request are available to guests");
            qa.require(qa.find("보물 도감 열기")!=null&&qa.find("의뢰 위치 지도")!=null,"Game links both treasure and quest map");
            qa.click("퀘스트 의뢰하기");
            qa.require(main.home==null,"Guest request requires account");
            qa.onMain(main::back);
            qa.waitFor(()->main.quests!=null&&!Boolean.TRUE.equals(LatestParityScenarios.get(main.quests,"loading")),20000,"Return to public quest screen");

            JSONObject from=building(main,"63"),to=building(main,"62-1");
            int day=CampusPlanner.weekday(ZonedDateTime.now(AppData.SEOUL).plusDays(1));
            JSONArray classes=new JSONArray().put(lesson("수업 1", "63",day,540,600)).put(lesson("수업 2","62-1",day,660,720));
            prefs.edit().putString(key,new JSONObject().put("classes",classes).toString()).commit();
            double lat=(from.optDouble("latitude")+to.optDouble("latitude"))/2;
            double lng=(from.optDouble("longitude")+to.optDouble("longitude"))/2;
            String title="도서관 앞 분실물 찾기";
            JSONObject quest=new JSONObject().put("id","e29aa676-5559-4035-8753-f63fa8937f5e").put("status","open")
                    .put("title",title).put("place","중앙도서관 앞").put("building","62-1동 · 관정도서관").put("reward",2500)
                    .put("category","lost").put("mode","resultReward").put("details","테스트용 의뢰 내용입니다.")
                    .put("coordinate",new JSONObject().put("latitude",lat).put("longitude",lng));
            qa.onMain(()->{
                try{main.campus.quests.replace(new JSONArray().put(quest));}catch(Exception e){throw new AssertionError(e);}
                set(main.quests,"loaded",SystemClock.elapsedRealtime());
                set(main.quests,"error","");
                main.quests.renderList();
            });
            qa.require(qa.find("수업 사이 추천 퀘스트")!=null&&qa.find("동선에서 직선 약 0m")!=null,"Saved timetable produces actual nearby recommendation");
            qa.capture("01-route-recommendation");

            qa.click("의뢰 위치 지도");
            HomeMap home=main.home;
            qa.waitFor(()->home.filter==HomeMap.QUEST_FILTER&&markers(home).keySet().stream().anyMatch(id->id.startsWith("quest:")),30000,"Real native quest marker");
            String marker=qa.onMainValue(()->markers(home).keySet().stream().filter(id->id.startsWith("quest:")).findFirst().orElseThrow());
            qa.onMain(()->{home.focus(lat,lng);home.select(marker);});
            qa.require(qa.find("의뢰 상세")!=null&&qa.find(title)!=null,"Marker opens the matching quest preview");
            qa.capture("02-quest-map-preview");
            qa.click("의뢰 상세");
            qa.require(inDialog(qa,"로그인하고 결과 제출"),"Guests can inspect quest results entry without writing");
            qa.onMain(main::dismissDialogs);
            JSONObject row=main.campus.quests.find(quest.optString("id"));

            qa.onMain(()->{
                ((LocationManager)LatestParityScenarios.get(home,"locations")).removeUpdates(home);
                home.onLocationChanged(fix(lat+0.002,lng));
                qa.require(!home.canVisit(row),"Distant quest cannot open AR");
                home.onLocationChanged(fix(lat,lng));
                qa.require(home.canVisit(row),"Fresh nearby location unlocks this quest");
            });
            Instrumentation.ActivityMonitor arMonitor=test.addMonitor(TreasureActivity.class.getName(),null,false);
            qa.click("AR로 현장 확인");
            Activity ar=test.waitForMonitorWithTimeout(arMonitor,10000);
            test.removeMonitor(arMonitor);
            qa.require(ar!=null,"Quest launches the shared AR camera activity");
            qa.activity=ar;
            qa.waitFor(()->qa.find("현장 확인하고 돌아가기")!=null,10000,"Field AR controls");
            qa.capture("03-quest-ar");
            qa.click("현장 확인하고 돌아가기");
            qa.activity=main;
            qa.waitFor(()->inDialog(qa,"게임에서 현장 확인을 마쳤어요. 해결한 내용을 제출해 주세요."),10000,"AR returns to matching result submission");
            qa.require(new TreasureStore(test.getTargetContext()).count()==treasureCount,"Quest visit must not increment original treasure collection");
            qa.require("open".equals(row.optString("status")),"Quest remains open until explicit server submission");
            qa.capture("04-return-to-quest");
            result.putString("status","passed");
            result.putString("checks","Public game navigation, auth gate, timetable recommendation, Kakao quest marker, near/far gate, AR visit, result handoff and unchanged treasure collection");
        }catch(Throwable error){
            result.putString("status","failed");
            result.putString("error",android.util.Log.getStackTraceString(error));
        }finally{
            if(original==null)prefs.edit().remove(key).commit();else prefs.edit().putString(key,original).commit();
        }
        test.finish("passed".equals(result.getString("status"))?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }

    private static JSONObject building(MainActivity main,String number){
        return main.campus.catalog.all().stream().filter(b->number.equals(b.optString("number"))).findFirst().orElseThrow();
    }
    private static JSONObject lesson(String title,String building,int day,int start,int end) throws Exception {
        return new JSONObject().put("title",title).put("buildingNumber",building).put("weekday",day).put("startMinute",start).put("endMinute",end);
    }
    private static Location fix(double lat,double lng){
        Location fix=new Location("instrumentation");
        fix.setLatitude(lat);fix.setLongitude(lng);fix.setAccuracy(5);
        fix.setTime(System.currentTimeMillis());fix.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        return fix;
    }
    @SuppressWarnings("unchecked") private static Map<String,?> markers(HomeMap home){return (Map<String,?>)LatestParityScenarios.get(home,"markers");}
    private static boolean inDialog(LatestParityScenarios qa,String text){
        return qa.onMainValue(()->{
            for(android.view.View view:android.view.inspector.WindowInspector.getGlobalWindowViews())if(view.isShown()&&qa.find(view,text)!=null)return true;
            return false;
        });
    }
    private static void set(Object target,String field,Object value){
        try{java.lang.reflect.Field f=target.getClass().getDeclaredField(field);f.setAccessible(true);f.set(target,value);}
        catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
}

package org.chargajoe.chajajwo;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.*;

/** Focused native QA; historical menus are loaded in memory from the real bundle. */
final class DiningUiScenarios {
    static void run(Instrumentation test){
        LatestParityScenarios qa=new LatestParityScenarios(test);Bundle result=new Bundle();
        MainActivity main=null;String saved=null;String key=null;
        try{
            qa.output=new File(test.getTargetContext().getExternalFilesDir(null),"dining-ui-qa");qa.output.mkdirs();
            main=(MainActivity)qa.start(MainActivity.class,new Intent().putExtra("screen","dining").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK));
            qa.activity=main;main.network.shutdownNow();main.network.awaitTermination(12,TimeUnit.SECONDS);
            MainActivity app=main;
            try(InputStream in=main.getAssets().open("meals.json")){
                JSONObject bundle=new JSONObject(AppData.read(in));
                qa.onMain(()->{app.dining.dining=bundle;app.dining.indexMenus();});
            }
            DiningScreen screen=main.restaurants;
            key=screen.favoriteKey;saved=main.getPreferences(0).getString(key,null);
            qa.onMain(()->{screen.date=LocalDate.parse("2026-10-30");screen.meal=1;screen.render();});
            qa.require(qa.find("점심 메뉴")!=null&&qa.find("카페")!=null,"Menu-first header and cafe entry");
            qa.capture("01-menu-comparison");
            AppData.Place hall=place(main,"63동"),dure=place(main,"75-1동");
            for(String building:Arrays.asList("101동","220동","30-2동")){
                AppData.Place p=place(main,building);
                qa.require(screen.menus(p).isEmpty(),"Hidden menu list: "+building);
                qa.onMain(()->screen.detail(p));AlertDialog dialog=lastDialog(main);
                String text=text(dialog.getWindow().getDecorView());
                qa.require(text.contains("위치와 운영시간만 안내해요")&&text.contains("지도에서 보기"),"Location retained for "+building);
                qa.require(!text.contains("푸드코트")&&!text.contains("가격 미공개"),"No hidden menu detail: "+building);
                qa.onMain(dialog::dismiss);
            }
            qa.onMain(()->screen.detail(dure));AlertDialog detail=lastDialog(main);
            String content=text(detail.getWindow().getDecorView());
            qa.require(content.contains("두레미담 셀프코너"),"Self-corner section present");
            qa.require(!content.contains("고등어 소금구이")&&!content.contains("철판주꾸미")&&!content.contains("소갈비탕"),"Order menu absent from detail");
            captureDialog(test,qa.output,"02-self-corner-detail");qa.onMain(detail::dismiss);
            qa.onMain(()->screen.search.setText("철판주꾸미"));
            qa.require(qa.find("조건에 맞는 식당이 없어요")!=null,"Hidden dish cannot match menu search");
            qa.capture("03-empty-search");
            qa.onMain(()->{screen.search.setText("");screen.favorites.remove(hall.id);screen.toggle(hall);screen.onlyFavorites=true;screen.render();});
            qa.require(qa.find(hall.name)!=null,"Favorite filter includes selected restaurant");
            qa.capture("04-favorites");
            qa.onMain(()->{screen.onlyFavorites=false;screen.price=1;screen.render();});
            for(AppData.Place p:main.dining.places)for(JSONObject row:screen.menus(p))qa.require(!row.isNull("priceWon")&&row.optInt("priceWon")<=6000,"Price filter uses disclosed prices only");
            qa.onMain(()->{screen.price=0;screen.meal=0;screen.render();});
            qa.require(qa.find("아침 메뉴")!=null,"Breakfast selection");
            qa.onMain(()->{screen.meal=2;screen.render();});
            qa.require(qa.find("저녁 메뉴")!=null,"Dinner selection");
            qa.onMain(()->{screen.meal=1;screen.onlyOpen=true;screen.setDate(LocalDate.now(AppData.SEOUL).minusDays(1));});
            qa.require(!screen.onlyOpen,"Open-now resets on a different date");
            qa.onMain(screen::pickDate);test.getUiAutomation().performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK);
            qa.onMain(()->{screen.date=LocalDate.parse("2026-10-30");screen.render();});
            qa.capture("05-final-menu-comparison");
            result.putString("status","passed");result.putString("checks","Native layout, three menu exclusions including detail, Dure self-only, hidden dish search, favorites, prices, meals and date picker");
        }catch(Throwable e){result.putString("status","failed");result.putString("error",android.util.Log.getStackTraceString(e));android.util.Log.e("DiningUIQA","Native dining scenario failed",e);try{captureDialog(test,qa.output,"FAILED");}catch(Throwable ignored){}}
        finally{if(main!=null&&key!=null){SharedPreferences.Editor edit=main.getPreferences(0).edit();if(saved==null)edit.remove(key);else edit.putString(key,saved);edit.commit();}}
        test.finish("passed".equals(result.getString("status"))?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }
    static AppData.Place place(MainActivity a,String building){return a.dining.places.stream().filter(p->building.equals(p.building)).findFirst().orElseThrow();}
    static void captureDialog(Instrumentation test,File output,String name)throws Exception{
        test.waitForIdleSync();SystemClock.sleep(350);
        android.graphics.Bitmap image=test.getUiAutomation().takeScreenshot();
        if(image==null)throw new AssertionError("Native dialog screenshot unavailable");
        try(FileOutputStream file=new FileOutputStream(new File(output,name+".png"))){image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,file);}image.recycle();
    }
    static AlertDialog lastDialog(MainActivity a)throws Exception{
        Field field=UiActivity.class.getDeclaredField("dialogs");field.setAccessible(true);List<?> dialogs=(List<?>)field.get(a);return (AlertDialog)dialogs.get(dialogs.size()-1);
    }
    static String text(View view){StringBuilder s=new StringBuilder();if(view instanceof android.widget.TextView)s.append(((android.widget.TextView)view).getText()).append('\n');if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)s.append(text(((ViewGroup)view).getChildAt(i)));return s.toString();}
}

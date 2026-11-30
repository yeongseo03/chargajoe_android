package org.chargajoe.chajajwo;

import android.accessibilityservice.AccessibilityService;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Switch;
import java.io.*;
import java.util.*;
import org.json.*;

/** Real native navigation and live first-party QA delivery; never production fixtures. */
final class AnalyticsScenarios {
    static void run(Instrumentation test){
        LatestParityScenarios qa=new LatestParityScenarios(test);Bundle result=new Bundle();
        try{
            ChajajwoApplication app=(ChajajwoApplication)test.getTargetContext().getApplicationContext();
            AppAnalytics analytics=app.analytics();
            qa.onMain(()->{analytics.setConsent(false);test.getTargetContext().getSharedPreferences("analytics-consent-v1",0).edit().remove("allowed").commit();});
            MainActivity main=(MainActivity)test.startActivitySync(new Intent(test.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));qa.activity=main;
            qa.output=new File(main.getExternalFilesDir(null),"analytics-qa");qa.output.mkdirs();
            boolean dismissed=false;
            for(int n=0;n<100&&!dismissed;n++){
                AccessibilityNodeInfo root=test.getUiAutomation().getRootInActiveWindow();
                if(root!=null)for(AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText("허용 안 함"))if(node.isClickable()){dismissed=node.performAction(AccessibilityNodeInfo.ACTION_CLICK);break;}
                SystemClock.sleep(150);
            }
            qa.require(dismissed,"Real first-launch opt-in choice must appear");
            qa.waitFor(()->main.home!=null,10000,"Public home available without consent");
            qa.require(!analytics.allowed()&&qa.onMainValue(()->analytics.state.queued()==0&&analytics.state.visitor.isEmpty()),"Decline creates no ID or event");
            Instrumentation.ActivityMonitor monitor=test.addMonitor(AnalyticsSettingsActivity.class.getName(),null,false);
            qa.click("찾아줘 설정");AnalyticsSettingsActivity settings=(AnalyticsSettingsActivity)test.waitForMonitorWithTimeout(monitor,10000);test.removeMonitor(monitor);
            qa.require(settings!=null,"Settings reachable from public home");qa.activity=settings;
            Switch consent=(Switch)qa.find("앱 이용 분석 허용");qa.require(consent!=null&&!consent.isChecked(),"Settings show declined state");qa.onMain(consent::performClick);
            qa.waitFor(()->analytics.deliveredEvents>=2,45000,"Live Supabase must acknowledge native session and view");
            qa.capture("01-consent-and-live-delivery");qa.onMain(settings::finish);qa.activity=main;test.waitForIdleSync();SystemClock.sleep(2200);
            qa.onMain(()->main.showTab("dining"));SystemClock.sleep(2200);
            qa.onMain(()->main.restaurants.search.setText("학"));SystemClock.sleep(1500);qa.onMain(()->main.restaurants.search.setText(""));
            qa.capture("02-dining-screen-live");
            test.getUiAutomation().performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
            qa.waitFor(()->!analytics.state.foreground,10000,"Background pauses measurement");
            int count=qa.onMainValue(()->analytics.state.queued());SystemClock.sleep(2200);
            qa.require(qa.onMainValue(()->analytics.state.queued())<=count,"Background cannot add usage");
            qa.onMain(()->main.startActivity(new Intent(test.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)));
            qa.waitFor(()->analytics.state.foreground,10000,"Foreground resumes measurement");
            qa.onMain(analytics::flush);qa.waitFor(()->analytics.state.queued()==0,45000,"All native foreground records delivered");
            int delivered=analytics.deliveredEvents;
            monitor=test.addMonitor(AnalyticsSettingsActivity.class.getName(),null,false);qa.click("찾아줘 설정");settings=(AnalyticsSettingsActivity)test.waitForMonitorWithTimeout(monitor,10000);test.removeMonitor(monitor);qa.activity=settings;
            Switch finalChoice=(Switch)qa.find("앱 이용 분석 허용");qa.onMain(finalChoice::performClick);
            qa.require(qa.onMainValue(()->!analytics.allowed()&&analytics.state.queued()==0&&analytics.state.visitor.isEmpty()),"Opt-out purges local queue and visitor ID");qa.capture("03-opt-out");
            JSONObject summary=new JSONObject().put("environment","qa").put("platform","android").put("acknowledged_events",delivered).put("foreground_only",true).put("opt_out_purged",true);
            try(FileOutputStream out=new FileOutputStream(new File(qa.output,"live-summary.json"))){out.write(summary.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
            result.putString("status","passed");result.putInt("acknowledged_events",delivered);result.putString("checks","First-launch decline, public settings opt-in, real home/dining/search, background exclusion, live QA delivery, opt-out purge");test.finish(Activity.RESULT_OK,result);
        }catch(Throwable error){android.util.Log.e("AnalyticsQA","Native analytics failed",error);result.putString("status","failed");result.putString("error",android.util.Log.getStackTraceString(error));test.finish(Activity.RESULT_CANCELED,result);}
    }
}

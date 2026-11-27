package org.chargajoe.chajajwo;

import android.graphics.Paint;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONObject;

/** Shared native row for building previews and the full task list. */
final class CampusTaskRow {
    static LinearLayout create(UiActivity a,CampusPlanner planner,JSONObject task,Runnable changed,Runnable remind){
        LinearLayout row=a.row();row.setGravity(Gravity.TOP);
        CheckBox done=new CheckBox(a);done.setContentDescription(task.optBoolean("completed")?"할 일 완료 취소":"할 일 완료");done.setChecked(task.optBoolean("completed"));done.setButtonTintList(android.content.res.ColorStateList.valueOf(UiActivity.TEAL));
        done.setOnCheckedChangeListener((button,checked)->{planner.complete(task);changed.run();});row.addView(done,new LinearLayout.LayoutParams(a.dp(36),a.dp(44)));
        LinearLayout labels=a.column();labels.setPadding(a.dp(8),a.dp(5),a.dp(4),a.dp(5));TextView title=a.text(task.optString("title"),15,UiActivity.INK,true);if(task.optBoolean("completed"))title.setPaintFlags(title.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);labels.addView(title);
        if(!task.optString("location").isEmpty()){a.gap(labels,5);labels.addView(a.text(task.optString("location"),12,UiActivity.SUB,false));}a.gap(labels,5);labels.addView(a.text(CampusPlanner.dateLabel(task.optLong("due")),12,UiActivity.SUB,false));row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        if(!task.optBoolean("completed")){Button bell=a.iconButton(R.drawable.ic_bell,task.optBoolean("reminderEnabled")?"방문 알림 해제":"방문 알림 설정",UiActivity.TEAL,remind);bell.setBackground(a.shape(BuildingActivity.MINT,22));row.addView(bell,new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));}
        return row;
    }
}

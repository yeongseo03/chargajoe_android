package org.chargajoe.chajajwo;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

abstract class UiActivity extends Activity {
    static final int TEAL=0xFF0F7F74,INK=0xFF1B2328,SUB=0xFF6B767D,BG=0xFFF6F8F7,WHITE=0xFFFFFFFF,BLUE=0xFF365FC7,BERRY=0xFFA63D66;
    final ExecutorService network=Executors.newSingleThreadExecutor();
    interface Job<T>{T run() throws Exception;}
    interface Done<T>{void accept(T value);}
    <T> void async(Job<T> job,Done<T> done){
        async(job,done,message->new AlertDialog.Builder(this).setTitle("확인이 필요해요").setMessage(message).setPositiveButton("확인",null).show());
    }
    <T> void async(Job<T> job,Done<T> done,Done<String> error){
        network.execute(()->{try{T value=job.run();runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())done.accept(value);});}
            catch(Exception e){String message=e.getMessage()==null?"연결 상태를 확인하고 다시 시도해주세요.":e.getMessage();
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())error.accept(message);});}});
    }
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;
    }
    void title(LinearLayout p,String value){TextView t=text(value,25,INK,true);t.setPadding(0,dp(10),0,dp(10));p.addView(t);}
    void note(LinearLayout p,String value){TextView t=text(value,14,SUB,false);t.setPadding(0,dp(5),0,dp(5));t.setLineSpacing(dp(3),1);p.addView(t);}
    void section(LinearLayout p,String value){TextView t=text(value,18,INK,true);t.setPadding(0,dp(18),0,dp(8));p.addView(t);}
    Button button(String value,Runnable action){return button(value,TEAL,WHITE,action);}
    Button button(String value,int bg,int fg,Runnable action){
        Button b=new Button(this);b.setText(value);b.setTextSize(14);b.setAllCaps(false);b.setTextColor(fg);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7F74),shape(bg,14),null));b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setPadding(dp(12),0,dp(12),0);
        b.setOnClickListener(v->action.run());return b;
    }
    Button action(LinearLayout p,String label,Runnable run){Button b=button(label,run);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(8);p.addView(b,lp);return b;}
    LinearLayout card(LinearLayout p){
        LinearLayout c=column();c.setPadding(dp(16),dp(14),dp(16),dp(14));c.setBackground(shape(WHITE,20));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);p.addView(c,lp);return c;
    }
    LinearLayout page(){
        LinearLayout p=column();p.setPadding(dp(18),dp(12),dp(18),dp(28));p.setBackgroundColor(BG);return p;
    }
    ScrollView scroll(LinearLayout p){ScrollView s=new ScrollView(this);s.setFillViewport(true);s.addView(p);return s;}
    EditText input(LinearLayout p,String hint,boolean multiline){
        EditText e=new EditText(this);e.setHint(hint);e.setTextSize(15);e.setTextColor(INK);e.setSingleLine(!multiline);
        e.setPadding(dp(12),dp(8),dp(12),dp(8));e.setBackground(shape(WHITE,12));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(multiline?100:50));lp.topMargin=dp(8);p.addView(e,lp);return e;
    }
    Spinner choice(LinearLayout p,String[] labels){
        Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(6);p.addView(s,lp);return s;
    }
    void chips(LinearLayout p,String[] labels,int selected,java.util.function.IntConsumer action){
        HorizontalScrollView sc=new HorizontalScrollView(this);sc.setHorizontalScrollBarEnabled(false);LinearLayout r=row();sc.addView(r);
        for(int i=0;i<labels.length;i++){final int index=i;Button b=button(labels[i],i==selected?TEAL:WHITE,i==selected?WHITE:TEAL,()->action.accept(index));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(44));lp.rightMargin=dp(6);r.addView(b,lp);}p.addView(sc);
    }
    AlertDialog dialog(String title,LinearLayout content){return new AlertDialog.Builder(this).setTitle(title).setView(scroll(content)).setNegativeButton("닫기",null).create();}
    void confirm(String title,String message,Runnable action){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("취소",null).setPositiveButton("확인",(d,w)->action.run()).show();}
    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("연결할 앱을 찾을 수 없어요");}}
    void toast(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    @Override protected void onDestroy(){network.shutdownNow();super.onDestroy();}
}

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
    static final int TEAL=0xFF0F7F74,INK=0xFF000000,SUB=0xFF6B767D,BG=0xFFF2F2F7,WHITE=0xFFFFFFFF,BLUE=0xFF365FC7,BERRY=0xFFA63D66,ORANGE=0xFFF26B1D,LINE=0xFFE4E6E8;
    private final java.util.List<AlertDialog> dialogs=new java.util.ArrayList<>();
    void dismissDialogs(){for(AlertDialog d:new java.util.ArrayList<>(dialogs))if(d.isShowing())d.dismiss();dialogs.clear();}
    private AlertDialog track(AlertDialog d){dialogs.add(d);d.setOnDismissListener(v->dialogs.remove(d));return d;}
    final ExecutorService network=Executors.newSingleThreadExecutor();
    interface Job<T>{T run() throws Exception;}
    interface Done<T>{void accept(T value);}
    <T> void async(Job<T> job,Done<T> done){
        async(job,done,message->track(new AlertDialog.Builder(this).setTitle("확인이 필요해요").setMessage(message).setPositiveButton("확인",null).create()).show());
    }
    <T> void async(Job<T> job,Done<T> done,Done<String> error){
        network.execute(()->{try{T value=job.run();long epoch=this instanceof MainActivity?((MainActivity)this).service.epoch():-1;runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&(!(this instanceof MainActivity)||((MainActivity)this).service.epoch()==epoch))done.accept(value);});}
            catch(Exception e){String message=e.getMessage()==null?"연결 상태를 확인하고 다시 시도해주세요.":e.getMessage();
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())error.accept(message);});}});
    }
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void insetScreen(View content){
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(WHITE);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            int top=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.statusBars()).top:insets.getSystemWindowInsetTop();
            int bottom=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.navigationBars()).bottom:insets.getSystemWindowInsetBottom();
            v.setPadding(0,top,0,bottom);return insets;
        });root.addView(content,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
    }
    LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));return t;
    }
    void title(LinearLayout p,String value){TextView t=text(value,25,INK,true);t.setPadding(0,dp(10),0,dp(10));p.addView(t);}
    void note(LinearLayout p,String value){TextView t=text(value,14,SUB,false);t.setPadding(0,dp(5),0,dp(5));t.setLineSpacing(dp(3),1);p.addView(t);}
    void section(LinearLayout p,String value){TextView t=text(value,18,INK,true);t.setPadding(0,dp(18),0,dp(8));p.addView(t);}
    Button button(String value,Runnable action){return button(value,WHITE,TEAL,action);}
    Button button(String value,int bg,int fg,Runnable action){
        Button b=new Button(this,null,0);b.setText(value);b.setTextSize(15);b.setAllCaps(false);b.setTextColor(fg);b.setIncludeFontPadding(false);b.setGravity(Gravity.CENTER);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setStateListAnimator(null);b.setElevation(0);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7F74),shape(bg,24),null));b.setPadding(dp(14),0,dp(14),0);
        b.setOnClickListener(v->action.run());return b;
    }
    Button action(LinearLayout p,String label,Runnable run){Button b=button(label,TEAL,WHITE,run);b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7F74),shape(TEAL,14),null));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(8);p.addView(b,lp);return b;}
    LinearLayout card(LinearLayout p){
        LinearLayout c=column();c.setPadding(dp(16),dp(14),dp(16),dp(14));c.setBackground(shape(WHITE,20));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);p.addView(c,lp);return c;
    }
    LinearLayout page(){
        LinearLayout p=column();p.setPadding(dp(16),dp(12),dp(16),dp(24));p.setBackgroundColor(BG);return p;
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
            b.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));b.setSelected(i==selected);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(44));lp.rightMargin=dp(8);r.addView(b,lp);}p.addView(sc);
    }
    android.graphics.drawable.Drawable icon(int res,int size,int color){Drawable d=getDrawable(res).mutate();d.setTint(color);d.setBounds(0,0,dp(size),dp(size));return d;}
    ImageView image(int res,int size,int color){ImageView v=new ImageView(this);LayerDrawable sized=new LayerDrawable(new Drawable[]{icon(res,size,color)});sized.setLayerSize(0,dp(size),dp(size));sized.setLayerGravity(0,Gravity.CENTER);v.setImageDrawable(sized);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);return v;}
    ImageView brandLogo(){
        ImageView v=new ImageView(this);v.setImageResource(R.drawable.app_logo);v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setBackground(shape(0xFF008F83,12));v.setClipToOutline(true);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;
    }
    Button iconButton(int res,String label,int color,Runnable run){Button b=button("",0,color,run);b.setContentDescription(label);b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setCompoundDrawables(icon(res,24,color),null,null,null);return b;}
    void leadingIcon(TextView t,int res,int size,int color){t.setCompoundDrawables(icon(res,size,color),null,null,null);t.setCompoundDrawablePadding(dp(8));}
    void gap(LinearLayout p,int height){p.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    void divider(LinearLayout p,int color){View d=new View(this);d.setBackgroundColor(color);p.addView(d,new LinearLayout.LayoutParams(-1,dp(1)));}
    void toolbar(LinearLayout parent,String title,Button left,Button right){
        FrameLayout bar=new FrameLayout(this);TextView label=text(title,17,INK,true);label.setGravity(Gravity.CENTER);bar.addView(label,new FrameLayout.LayoutParams(-1,-1));
        if(left!=null)bar.addView(left,new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.LEFT|Gravity.CENTER_VERTICAL));
        if(right!=null)bar.addView(right,new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.RIGHT|Gravity.CENTER_VERTICAL));
        parent.addView(bar,new LinearLayout.LayoutParams(-1,dp(44)));
    }
    void largeHeader(LinearLayout parent,String title,Button right){toolbar(parent,"",null,right);parent.addView(text(title,32,INK,true));}
    void listRow(LinearLayout parent,String label,int res,int foreground,Runnable run){
        LinearLayout row=row();row.setPadding(dp(16),dp(8),dp(16),dp(8));ImageView icon=image(res,24,0xFF007AFF);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(24),dp(24));ip.rightMargin=dp(16);row.addView(icon,ip);row.addView(text(label,17,foreground,false),new LinearLayout.LayoutParams(0,-2,1));row.setMinimumHeight(dp(44));if(run!=null){row.setOnClickListener(v->run.run());row.setContentDescription(label);row.setFocusable(true);}parent.addView(row);
    }
    EditText searchField(LinearLayout p,String hint,int color){
        EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(17);e.setTextColor(INK);e.setHintTextColor(0xFF898B90);e.setHint(hint);e.setIncludeFontPadding(false);
        e.setPadding(dp(10),0,dp(10),0);e.setBackground(shape(color,12));leadingIcon(e,R.drawable.ic_search,20,0xFF898B90);p.addView(e,new LinearLayout.LayoutParams(-1,dp(36)));return e;
    }
    void segments(LinearLayout p,String[] labels,int selected,java.util.function.IntConsumer action){
        LinearLayout r=row();r.setBackground(shape(0xFFE4E4EA,9));r.setPadding(dp(2),dp(2),dp(2),dp(2));
        for(int i=0;i<labels.length;i++){final int index=i;Button b=button(labels[i],i==selected?WHITE:0,INK,()->action.accept(index));b.setTextSize(13);b.setPadding(dp(4),0,dp(4),0);b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x11000000),shape(i==selected?WHITE:0,7),null));b.setSelected(i==selected);if(i==selected){b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setElevation(dp(1));}r.addView(b,new LinearLayout.LayoutParams(0,dp(28),1));}
        p.addView(r,new LinearLayout.LayoutParams(-1,dp(32)));
    }
    void groupRow(LinearLayout p,String label,int icon,Runnable run){
        LinearLayout r=row();r.setPadding(dp(16),0,dp(12),0);if(icon!=0){ImageView i=image(icon,20,TEAL);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(22),dp(22));ip.rightMargin=dp(12);r.addView(i,ip);}
        r.addView(text(label,16,INK,false),new LinearLayout.LayoutParams(0,dp(48),1));r.addView(image(R.drawable.ic_chevron_right,16,SUB),new LinearLayout.LayoutParams(dp(18),dp(20)));r.setBackground(new RippleDrawable(ColorStateList.valueOf(0x110F7F74),null,null));r.setOnClickListener(v->run.run());r.setContentDescription(label);r.setFocusable(true);p.addView(r);
    }
    AlertDialog dialog(String title,LinearLayout content){return track(new AlertDialog.Builder(this).setTitle(title).setView(scroll(content)).setNegativeButton("닫기",null).create());}
    void confirm(String title,String message,Runnable action){track(new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("취소",null).setPositiveButton("확인",(d,w)->action.run()).create()).show();}
    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("연결할 앱을 찾을 수 없어요");}}
    void toast(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    @Override protected void onDestroy(){dismissDialogs();network.shutdownNow();super.onDestroy();}
}

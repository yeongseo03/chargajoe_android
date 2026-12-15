package org.chargajoe.chajajwo;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

abstract class UiActivity extends Activity {
    static final int TEAL=0xFF0F7F74,INK=0xFF192525,SUB=0xFF54686B,BG=0xFFF4F7F6,WHITE=0xFFFFFFFF,BLUE=0xFF365FC7,BERRY=0xFFA63D66,ORANGE=0xFFF26B1D,LINE=0xFFDFE8E5;
    static final int TEAL_WASH=0xFFE5F3F0;
    static final int TOUCH=48;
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
        applySafeArea(root);
        if(content.getParent() instanceof ViewGroup)((ViewGroup)content.getParent()).removeView(content);
        root.addView(content,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
    }
    void applySafeArea(View root){
        root.setOnApplyWindowInsetsListener((view,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                Insets safe=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                view.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                onKeyboardVisibilityChanged(insets.isVisible(WindowInsets.Type.ime()));
            }else{
                view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
                onKeyboardVisibilityChanged(insets.getSystemWindowInsetBottom()>insets.getStableInsetBottom());
            }
            return insets;
        });
    }
    void onKeyboardVisibilityChanged(boolean visible){}
    boolean largeText(){return getResources().getConfiguration().fontScale>=1.5f;}
    LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));return t;
    }
    void markHeading(View view){if(Build.VERSION.SDK_INT>=28)view.setAccessibilityHeading(true);}
    void title(LinearLayout p,String value){TextView t=text(value,25,INK,true);markHeading(t);t.setPadding(0,dp(10),0,dp(10));p.addView(t);}
    void note(LinearLayout p,String value){TextView t=text(value,14,SUB,false);t.setPadding(0,dp(5),0,dp(5));t.setLineSpacing(dp(3),1);p.addView(t);}
    void section(LinearLayout p,String value){TextView t=text(value,18,INK,true);markHeading(t);t.setPadding(0,dp(18),0,dp(8));p.addView(t);}
    Button button(String value,Runnable action){return button(value,WHITE,TEAL,action);}
    Button button(String value,int bg,int fg,Runnable action){
        Button b=new Button(this,null,0);b.setText(value);b.setTextSize(15);b.setAllCaps(false);b.setTextColor(fg);b.setIncludeFontPadding(false);b.setGravity(Gravity.CENTER);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setStateListAnimator(null);b.setElevation(0);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220F7F74),shape(bg,24),null));b.setPadding(dp(14),0,dp(14),0);
        b.setOnClickListener(v->action.run());return b;
    }
    Button action(LinearLayout p,String label,Runnable run){
        Button b=button(label,TEAL,WHITE,run);b.setMinimumHeight(dp(TOUCH));b.setPadding(dp(14),dp(10),dp(14),dp(10));
        StateListDrawable fills=new StateListDrawable();fills.addState(new int[]{-android.R.attr.state_enabled},shape(0xFFDDE7E4,14));fills.addState(new int[]{},shape(TEAL,14));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x24FFFFFF),fills,null));
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{SUB,WHITE}));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);p.addView(b,lp);return b;
    }
    LinearLayout card(LinearLayout p){
        LinearLayout c=column();c.setPadding(dp(16),dp(14),dp(16),dp(14));GradientDrawable background=shape(WHITE,16);background.setStroke(dp(1),LINE);c.setBackground(background);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);p.addView(c,lp);return c;
    }
    LinearLayout page(){
        LinearLayout p=column();p.setPadding(dp(16),dp(12),dp(16),dp(24));p.setBackgroundColor(BG);return p;
    }
    ScrollView scroll(LinearLayout p){ScrollView s=new ScrollView(this);s.setFillViewport(true);s.setScrollbarFadingEnabled(true);s.addView(p);return s;}
    EditText input(LinearLayout p,String hint,boolean multiline){
        EditText e=new EditText(this);e.setHint(hint);e.setTextSize(15);e.setTextColor(INK);e.setHintTextColor(SUB);e.setSingleLine(!multiline);
        e.setPadding(dp(12),dp(8),dp(12),dp(8));e.setBackground(shape(WHITE,12));
        e.setMinHeight(dp(multiline?96:50));if(multiline)e.setGravity(Gravity.START|Gravity.TOP);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);p.addView(e,lp);return e;
    }
    Spinner choice(LinearLayout p,String[] labels){
        Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(6);p.addView(s,lp);return s;
    }
    void chips(LinearLayout p,String[] labels,int selected,java.util.function.IntConsumer action){
        FlowRow chips=new FlowRow(this,dp(6));
        for(int i=0;i<labels.length;i++){
            int index=i;boolean active=i==selected;
            Button b=button(labels[i],active?TEAL_WASH:WHITE,active?TEAL:INK,()->action.accept(index));
            b.setTypeface(Typeface.create("sans-serif",active?Typeface.BOLD:Typeface.NORMAL));b.setSelected(active);
            b.setTextSize(14);b.setMinimumHeight(dp(TOUCH));b.setPadding(dp(12),dp(7),dp(12),dp(7));chips.addView(b);
        }
        p.addView(chips,new LinearLayout.LayoutParams(-1,-2));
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
        LinearLayout bar=row();bar.setMinimumHeight(dp(52));
        if(left!=null||right!=null)toolbarSlot(bar,left);
        TextView label=text(title,17,INK,true);label.setGravity(Gravity.CENTER);label.setPadding(dp(4),dp(8),dp(4),dp(8));
        if(!title.isEmpty())markHeading(label);bar.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        if(left!=null||right!=null)toolbarSlot(bar,right);
        parent.addView(bar,new LinearLayout.LayoutParams(-1,-2));
    }
    private void toolbarSlot(LinearLayout bar,Button button){
        if(button!=null&&!button.getText().toString().isEmpty())button.setPadding(0,0,0,0);
        bar.addView(button==null?new View(this):button,new LinearLayout.LayoutParams(dp(TOUCH),dp(TOUCH)));
    }
    void largeHeader(LinearLayout parent,String title,Button right){toolbar(parent,"",null,right);parent.addView(text(title,32,INK,true));}
    void listRow(LinearLayout parent,String label,int res,int foreground,Runnable run){
        LinearLayout row=row();row.setPadding(dp(16),dp(8),dp(16),dp(8));ImageView icon=image(res,24,0xFF007AFF);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(24),dp(24));ip.rightMargin=dp(16);row.addView(icon,ip);row.addView(text(label,17,foreground,false),new LinearLayout.LayoutParams(0,-2,1));row.setMinimumHeight(dp(44));if(run!=null){row.setOnClickListener(v->run.run());row.setContentDescription(label);row.setFocusable(true);}parent.addView(row);
    }
    EditText searchField(LinearLayout p,String hint,int color){
        EditText e=searchInput(hint);e.setBackground(shape(color,12));p.addView(e,new LinearLayout.LayoutParams(-1,dp(TOUCH)));return e;
    }
    private EditText searchInput(String hint){
        EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(15);e.setTextColor(INK);e.setHintTextColor(SUB);e.setHint(hint);e.setIncludeFontPadding(false);
        e.setPadding(dp(12),0,dp(10),0);e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        leadingIcon(e,R.drawable.ic_search,18,SUB);return e;
    }
    EditText clearableSearch(LinearLayout parent,String hint,int color){
        LinearLayout field=row();field.setBackground(shape(color,12));
        EditText input=searchInput(hint);input.setBackground(null);field.addView(input,new LinearLayout.LayoutParams(0,dp(TOUCH),1));
        Button clear=iconButton(R.drawable.ic_x,"검색어 지우기",SUB,()->input.setText(""));
        clear.setVisibility(View.GONE);field.addView(clear,new LinearLayout.LayoutParams(dp(TOUCH),dp(TOUCH)));
        input.addTextChangedListener(QuestScreen.watch(()->clear.setVisibility(input.length()==0?View.GONE:View.VISIBLE)));
        input.setOnEditorActionListener((view,action,event)->{
            if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;
            getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);return true;
        });
        parent.addView(field,new LinearLayout.LayoutParams(-1,-2));return input;
    }
    void segments(LinearLayout p,String[] labels,int selected,java.util.function.IntConsumer action){
        LinearLayout r=row();r.setBackground(shape(0xFFEAF0EE,12));r.setPadding(dp(3),dp(3),dp(3),dp(3));
        for(int i=0;i<labels.length;i++){
            int index=i;boolean active=i==selected;
            Button b=button(labels[i],active?WHITE:0,active?TEAL:INK,()->action.accept(index));
            b.setTextSize(13);b.setMinimumHeight(dp(TOUCH));b.setPadding(dp(4),dp(6),dp(4),dp(6));
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x110F7F74),shape(active?WHITE:0,9),null));
            b.setSelected(active);if(active)b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            r.addView(b,new LinearLayout.LayoutParams(0,-1,1));
        }
        p.addView(r,new LinearLayout.LayoutParams(-1,-2));
    }
    void groupRow(LinearLayout p,String label,int icon,Runnable run){
        LinearLayout r=row();r.setMinimumHeight(dp(TOUCH));r.setPadding(dp(10),dp(8),dp(10),dp(8));if(icon!=0){ImageView i=image(icon,19,TEAL);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(22),dp(22));ip.rightMargin=dp(10);r.addView(i,ip);}
        r.addView(text(label,15,INK,false),new LinearLayout.LayoutParams(0,-2,1));r.addView(image(R.drawable.ic_chevron_right,16,SUB),new LinearLayout.LayoutParams(dp(18),dp(20)));r.setBackground(new RippleDrawable(ColorStateList.valueOf(0x110F7F74),null,null));r.setOnClickListener(v->run.run());r.setContentDescription(label);r.setFocusable(true);p.addView(r);
    }
    AlertDialog dialog(String title,LinearLayout content){return track(new AlertDialog.Builder(this).setTitle(title).setView(scroll(content)).setNegativeButton("닫기",null).create());}
    void confirm(String title,String message,Runnable action){track(new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("취소",null).setPositiveButton("확인",(d,w)->action.run()).create()).show();}
    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("연결할 앱을 찾을 수 없어요");}}
    void toast(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    @Override protected void onDestroy(){dismissDialogs();network.shutdownNow();super.onDestroy();}
}

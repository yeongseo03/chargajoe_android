package org.chargajoe.chajajwo;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.JSONObject;

/** Nine original illustrations and device-local discovery; no server state. */
public final class TreasureActivity extends UiActivity {
    static final int QUEST_REQUEST=82;
    static final int FOREST=0xFF24502F,CREAM=0xFFFBF6E4,CORAL=0xFFE9634A,GOLD=0xFFF6C744;
    TreasureStore store;private String filter="";private JSONObject treasure;private boolean opened,sound,arMode;private double latitude=Double.NaN,longitude=Double.NaN;private ArTreasureCamera camera;private FrameLayout stage;private ImageView chest;private final Handler animation=new Handler(Looper.getMainLooper());private android.media.ToneGenerator tone;
    private JSONObject quest;
    private boolean requestedCamera;

    @SuppressWarnings("deprecation") // Activity result returns to the originating native quest screen.
    static void openQuest(MainActivity activity,JSONObject quest){
        String title=quest.optString("title");
        if(title.length()>160)title=title.substring(0,160);
        Intent intent=new Intent(activity,TreasureActivity.class)
                .putExtra("questVisit",quest.optString("id")).putExtra("questTitle",title);
        activity.startActivityForResult(intent,QUEST_REQUEST);
    }

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        store=new TreasureStore(this);
        sound=getPreferences(0).getBoolean("arSoundOn",true);
        String questId=getIntent().getStringExtra("questVisit");
        if(questId!=null){
            if(!AuthContract.uuid(questId)){finish();return;}
            quest=CampusData.params("id",questId,"title",getIntent().getStringExtra("questTitle"));
            arMode=true;
            questAr();
            return;
        }
        latitude=getIntent().getDoubleExtra("latitude",Double.NaN);
        longitude=getIntent().getDoubleExtra("longitude",Double.NaN);
        treasure=store.find(getIntent().getStringExtra("treasure"));
        if(treasure!=null&&TreasureStore.nearby(treasure,latitude,longitude)){arMode=true;ar();}
        else dex();
    }

    private void questAr(){
        stage=new FrameLayout(this);
        stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xFF8FB785,0xFF25452D}));
        camera=new ArTreasureCamera(this);
        stage.addView(camera,new FrameLayout.LayoutParams(-1,-1));
        chest=AssetImages.view(this,"ARChest",190,false);
        chest.setBackgroundColor(0);
        chest.setContentDescription("현장 확인 상자");
        chest.setOnClickListener(v->completeQuestVisit());
        camera.chest=chest;
        stage.addView(chest,new FrameLayout.LayoutParams(dp(190),dp(190),Gravity.CENTER));
        stage.addView(new Reticle(),new FrameLayout.LayoutParams(dp(250),dp(250),Gravity.CENTER));

        LinearLayout overlay=column();
        overlay.setPadding(dp(18),dp(10),dp(18),dp(20));
        Button back=iconButton(R.drawable.ic_chevron_left,"뒤로",FOREST,this::finish);
        back.setBackground(shape(CREAM,24));
        overlay.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        gap(overlay,12);
        LinearLayout heading=column();
        heading.setPadding(dp(16),dp(10),dp(16),dp(10));
        heading.setBackground(shape(0xEF24502F,18));
        heading.addView(text("퀘스트 현장 확인",22,CREAM,true));
        TextView title=text(quest.optString("title"),16,CREAM,false);
        title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heading.addView(title);overlay.addView(heading);
        overlay.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        Button confirm=button("현장 확인하고 돌아가기",CORAL,CREAM,this::completeQuestVisit);
        confirm.setMinHeight(dp(56));confirm.setTextSize(18);confirm.setSingleLine(false);
        overlay.addView(confirm,new LinearLayout.LayoutParams(-1,-2));
        stage.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        insetScreen(stage);
    }

    private void completeQuestVisit(){
        if(opened||quest==null)return;
        opened=true;
        feedback(true);
        setResult(RESULT_OK,new Intent().putExtra("visitedQuest",quest.optString("id")));
        finish();
    }
    ImageView art(JSONObject t,boolean locked,int size){ImageView image=AssetImages.view(this,t.optString("art")+(locked?"-locked":""),size,false);return image;}
    FrameLayout icon(JSONObject t,boolean locked,int size){FrameLayout root=new FrameLayout(this);ImageView image=art(t,locked,size);root.addView(image,new FrameLayout.LayoutParams(-1,-1));if(locked){TextView q=text("?",Math.max(20,size/3),WHITE,true);q.setGravity(Gravity.CENTER);root.addView(q,new FrameLayout.LayoutParams(-1,-1));}root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return root;}
    void dex(){arMode=false;LinearLayout root=column();root.setBackgroundColor(WHITE);FrameLayout nav=new FrameLayout(this);TextView title=text("보물 도감",22,0xFF242B32,true);title.setGravity(Gravity.CENTER);nav.addView(title,new FrameLayout.LayoutParams(-1,dp(56)));nav.addView(iconButton(R.drawable.ic_chevron_left,"닫기",INK,this::finish),new FrameLayout.LayoutParams(dp(44),dp(56),Gravity.LEFT));TextView campus=text("서울대",17,SUB,false);campus.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(66),dp(56),Gravity.RIGHT);cp.rightMargin=dp(12);nav.addView(campus,cp);root.addView(nav);divider(root,LINE);
        LinearLayout progress=column();progress.setPadding(dp(12),dp(18),dp(12),dp(20));LinearLayout row=row();row.addView(text("발견한 보물",20,INK,true),new LinearLayout.LayoutParams(0,-2,1));row.addView(text(store.count()+" / "+store.all.size(),24,INK,true));progress.addView(row);gap(progress,14);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(store.all.size());bar.setProgress(store.count());bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFF21A678));progress.addView(bar,new LinearLayout.LayoutParams(-1,dp(6)));root.addView(progress);
        groupRow(progress,"캠퍼스 퀘스트",R.drawable.ic_zap,()->{
            startActivity(new Intent(this,MainActivity.class).putExtra("open_game",true));
            finish();
        });
        LinearLayout tabs=row();String[] grades={"","common","rare","legendary"},names={"전체","일반","희귀","전설"};for(int i=0;i<grades.length;i++){String value=grades[i];LinearLayout c=column();Button button=button(names[i],0,value.equals(filter)?0xFF21A678:SUB,()->{filter=value;dex();});button.setTextSize(19);button.setTypeface(null,value.equals(filter)?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);button.setSelected(value.equals(filter));c.addView(button,new LinearLayout.LayoutParams(-1,dp(48)));View underline=new View(this);underline.setBackgroundColor(value.equals(filter)?0xFF21A678:LINE);c.addView(underline,new LinearLayout.LayoutParams(-1,dp(3)));tabs.addView(c,new LinearLayout.LayoutParams(0,-2,1));}root.addView(tabs);
        LinearLayout list=column();list.setPadding(dp(12),dp(16),dp(12),dp(24));list.setBackgroundColor(0xFFF3F5F6);List<JSONObject> shown=new ArrayList<>();for(JSONObject t:store.all)if(filter.isEmpty()||t.optString("grade").equals(filter))shown.add(t);int columns=getResources().getConfiguration().fontScale>=1.6?2:3;int size=Math.max(70,(int)(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density-24-(columns-1)*10)/columns);
        for(int i=0;i<shown.size();i+=columns){LinearLayout r=row();r.setGravity(Gravity.TOP);for(int j=i;j<i+columns;j++){LinearLayout cell=column();cell.setGravity(Gravity.CENTER_HORIZONTAL);if(j<shown.size()){JSONObject t=shown.get(j);boolean locked=!store.has(t);FrameLayout frame=icon(t,locked,size);frame.setPadding(dp(locked?22:12),dp(locked?22:12),dp(locked?22:12),dp(locked?22:12));frame.setBackground(shape(WHITE,18));cell.addView(frame,new LinearLayout.LayoutParams(-1,dp(size)));gap(cell,12);TextView name=text(locked?"미발견":t.optString("name"),16,0xFF242B32,true);name.setGravity(Gravity.CENTER);cell.addView(name);if(locked){TextView clue=text(t.optString("clue"),14,SUB,false);clue.setMaxLines(2);clue.setGravity(Gravity.CENTER);cell.addView(clue,new LinearLayout.LayoutParams(-1,-2));}TextView grade=text(TreasureStore.grade(t),15,TreasureStore.color(t),!t.optString("grade").equals("common"));grade.setGravity(Gravity.CENTER);cell.addView(grade);cell.setContentDescription(locked?"미발견 "+TreasureStore.grade(t)+" 보물, 단서 "+t.optString("clue"):t.optString("name")+", "+TreasureStore.grade(t));cell.setFocusable(true);cell.setOnClickListener(v->detail(t));}LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),dp(18));r.addView(cell,lp);}list.addView(r);}TextView hint=text("미발견 보물을 눌러 단서를 확인하세요",14,SUB,false);hint.setGravity(Gravity.CENTER);hint.setPadding(0,dp(16),0,dp(16));list.addView(hint);root.addView(scroll(list),new LinearLayout.LayoutParams(-1,0,1));insetScreen(root);
    }
    void detail(JSONObject t){boolean done=store.has(t);LinearLayout c=page();c.setGravity(Gravity.CENTER_HORIZONTAL);c.addView(icon(t,!done,140),new LinearLayout.LayoutParams(dp(140),dp(140)));TextView title=text(done?t.optString("name"):"미발견 보물",24,INK,true);title.setGravity(Gravity.CENTER);c.addView(title);TextView grade=text(TreasureStore.grade(t),15,TreasureStore.color(t),true);c.addView(grade);gap(c,14);if(done){note(c,t.optString("place"));note(c,t.optString("blurb"));}else{section(c,"단서");note(c,t.optString("clue"));double distance=TreasureStore.distance(t,latitude,longitude);note(c,!Double.isFinite(distance)?"가까이 가면 지도에 여우가 나타나요":distance<=50?"근처예요! 지도에서 여우를 찾아 눌러보세요":distance>=1000?String.format(Locale.KOREA,"약 %.1fkm 떨어져 있어요",distance/1000):"약 "+(int)distance+"m 떨어져 있어요");}dialog("",c).show();}
    void ar(){opened=false;stage=new FrameLayout(this);stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xFF9CC78A,0xFF4F7D4A}));camera=new ArTreasureCamera(this);stage.addView(camera,new FrameLayout.LayoutParams(-1,-1));chest=AssetImages.view(this,"ARChest",190,false);chest.setBackgroundColor(0);chest.setContentDescription("보물상자 열기");chest.setOnClickListener(v->openTreasure());stage.addView(chest,new FrameLayout.LayoutParams(dp(190),dp(190),Gravity.CENTER));camera.chest=chest;stage.addView(new Reticle(),new FrameLayout.LayoutParams(dp(250),dp(250),Gravity.CENTER));
        LinearLayout overlay=column();overlay.setPadding(dp(20),dp(8),dp(20),dp(12));LinearLayout top=row();Button back=iconButton(R.drawable.ic_chevron_left,"뒤로",FOREST,this::finish);back.setBackground(shape(CREAM,26));top.addView(back,new LinearLayout.LayoutParams(dp(52),dp(52)));top.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));Button audio=iconButton(sound?android.R.drawable.ic_lock_silent_mode_off:android.R.drawable.ic_lock_silent_mode,sound?"효과음 끄기":"효과음 켜기",FOREST,()->{});audio.setBackground(shape(CREAM,26));audio.setOnClickListener(v->{sound=!sound;getPreferences(0).edit().putBoolean("arSoundOn",sound).apply();audio.setCompoundDrawables(icon(sound?android.R.drawable.ic_lock_silent_mode_off:android.R.drawable.ic_lock_silent_mode,24,FOREST),null,null,null);audio.setContentDescription(sound?"효과음 끄기":"효과음 켜기");});top.addView(audio,new LinearLayout.LayoutParams(dp(52),dp(52)));overlay.addView(top);gap(overlay,14);
        FrameLayout badge=new FrameLayout(this);ImageView background=AssetImages.view(this,"ARTitleBadge",150,false);background.setBackgroundColor(0);badge.addView(background,new FrameLayout.LayoutParams(-1,-1));TextView found=text("보물 발견!",40,FOREST,true);found.setGravity(Gravity.CENTER);FrameLayout.LayoutParams ft=new FrameLayout.LayoutParams(-1,dp(70),Gravity.BOTTOM);ft.bottomMargin=dp(4);badge.addView(found,ft);overlay.addView(badge,new LinearLayout.LayoutParams(-1,dp(145)));gap(overlay,14);TextView clue=text("단서  "+treasure.optString("clue"),16,CREAM,true);clue.setGravity(Gravity.CENTER);clue.setPadding(dp(22),dp(10),dp(22),dp(10));clue.setMaxWidth(dp(320));clue.setContentDescription("단서: "+treasure.optString("clue"));android.text.SpannableString clueText=new android.text.SpannableString("단서  "+treasure.optString("clue"));clueText.setSpan(new android.text.style.ForegroundColorSpan(GOLD),0,2,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);clue.setText(clueText);GradientDrawable clueShape=shape(FOREST,26);clueShape.setStroke(dp(2.5f),CREAM);clue.setBackground(clueShape);LinearLayout.LayoutParams clueParams=new LinearLayout.LayoutParams(-2,-2);clueParams.gravity=Gravity.CENTER_HORIZONTAL;overlay.addView(clue,clueParams);overlay.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));ImageView fox=AssetImages.view(this,"ARFox",112,false);fox.setBackgroundColor(0);overlay.addView(fox,new LinearLayout.LayoutParams(dp(118),-2));gap(overlay,14);Button open=button("보물 열기",CORAL,CREAM,this::openTreasure);open.setTextSize(30);open.setTypeface(null,android.graphics.Typeface.BOLD);open.setContentDescription("보물 열기");android.text.SpannableString openText=new android.text.SpannableString("\uFFFC 보물 열기");openText.setSpan(new android.text.style.ImageSpan(icon(R.drawable.ic_package,30,CREAM),android.text.style.ImageSpan.ALIGN_BASELINE),0,1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);open.setText(openText);GradientDrawable openShape=shape(CORAL,36);openShape.setStroke(dp(3),CREAM);open.setBackground(openShape);open.setElevation(dp(4));overlay.addView(open,new LinearLayout.LayoutParams(-1,dp(76)));TextView hint=text("상자를 탭해도 열 수 있어요",17,WHITE,true);hint.setMaxLines(1);hint.setAutoSizeTextTypeUniformWithConfiguration(12,17,1,android.util.TypedValue.COMPLEX_UNIT_SP);hint.setGravity(Gravity.CENTER);hint.setPadding(0,dp(12),0,dp(4));overlay.addView(hint);stage.addView(overlay,new FrameLayout.LayoutParams(-1,-1));insetScreen(stage);feedback(false);
    }
    void feedback(boolean success){stage.performHapticFeedback(success&&Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.CONTEXT_CLICK);if(sound){if(tone==null)try{tone=new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,55);}catch(Exception ignored){}if(tone!=null)tone.startTone(success?android.media.ToneGenerator.TONE_PROP_ACK:android.media.ToneGenerator.TONE_PROP_BEEP,160);}}
    void openTreasure(){if(opened)return;opened=true;store.collect(treasure);feedback(true);if(camera!=null)camera.pause();stage.removeAllViews();stage.setBackgroundColor(0xED17251C);LinearLayout reveal=column();reveal.setGravity(Gravity.CENTER);reveal.setPadding(dp(24),dp(16),dp(24),dp(20));ImageView art=art(treasure,false,220);art.setBackgroundColor(0);reveal.addView(art,new LinearLayout.LayoutParams(dp(220),dp(220)));TextView grade=text(TreasureStore.grade(treasure),16,TreasureStore.color(treasure),true);reveal.addView(grade);gap(reveal,14);TextView title=text(treasure.optString("name"),34,WHITE,true);title.setGravity(Gravity.CENTER);reveal.addView(title);TextView blurb=text(treasure.optString("blurb"),16,0xDDFFFFFF,false);blurb.setGravity(Gravity.CENTER);blurb.setPadding(0,dp(14),0,dp(14));reveal.addView(blurb);gap(reveal,32);TextView registered=text("보물 도감에 등록됐어요",16,GOLD,true);registered.setGravity(Gravity.CENTER);reveal.addView(registered);Button done=button("확인",CORAL,CREAM,()->{if(getIntent().hasExtra("treasure"))finish();else{arMode=false;dex();}});LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(56));bp.topMargin=dp(18);reveal.addView(done,bp);reveal.setAlpha(0);reveal.setScaleX(.7f);reveal.setScaleY(.7f);stage.addView(reveal,new FrameLayout.LayoutParams(-1,-1));reveal.animate().alpha(1).scaleX(1).scaleY(1).setStartDelay(750).setDuration(450).start();}
    final class Reticle extends View {
        final android.graphics.Paint paint=new android.graphics.Paint(3);
        Reticle(){super(TreasureActivity.this);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);paint.setColor(GOLD);paint.setStrokeWidth(dp(5));paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);float w=getWidth()-dp(3),h=getHeight()-dp(3),l=dp(34),edge=dp(3);android.graphics.Path path=new android.graphics.Path();path.moveTo(edge,l);path.lineTo(edge,edge);path.lineTo(l,edge);path.moveTo(w-l,edge);path.lineTo(w,edge);path.lineTo(w,l);path.moveTo(edge,h-l);path.lineTo(edge,h);path.lineTo(l,h);path.moveTo(w-l,h);path.lineTo(w,h);path.lineTo(w,h-l);c.drawPath(path,paint);paint.setStrokeWidth(dp(3));c.drawOval(dp(10),getHeight()/2f+dp(56),getWidth()-dp(10),getHeight()/2f+dp(102),paint);}
    }
    void resumeCamera(){if(!arMode||opened||camera==null)return;if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){if(!requestedCamera){requestedCamera=true;requestPermissions(new String[]{Manifest.permission.CAMERA},81);}return;}camera.resume();}
    @Override protected void onResume(){super.onResume();resumeCamera();}
    @Override protected void onPause(){if(camera!=null)camera.pause();super.onPause();}
    @Override protected void onDestroy(){animation.removeCallbacksAndMessages(null);if(camera!=null)camera.close();if(tone!=null)tone.release();super.onDestroy();}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] result){super.onRequestPermissionsResult(request,permissions,result);if(request==81&&result.length>0){if(result[0]==PackageManager.PERMISSION_GRANTED)resumeCamera();else toast("카메라 접근이 꺼져 있어요. Android 설정에서 허용하면 AR 화면을 이용할 수 있어요.");}}
}

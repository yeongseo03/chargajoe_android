package org.chargajoe.chajajwo;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

/** Native counterpart of AccountLoginView; no tabs or location views exist before readiness. */
final class AccountScreen {
 static final int GREEN=0xFF356C56,INK=0xFF15201C,MUTED=0xFF63706A,CANVAS=0xFFF5F7F4,FIELD=0xFFF3F6F3,LINE=0xFFCAD2CD;
 final MainActivity a;final FrameLayout view;String mode="login",email="",password="",confirmation="",nickname="",message="",emailOtp="";
 boolean working,adult;LinearLayout consentContainer;final Set<String> agreed=new HashSet<>();Button primary;EditText emailField,passwordField;final List<View> controls=new ArrayList<>();
 AccountScreen(MainActivity a){this.a=a;view=new FrameLayout(a);}
 void current(){adult=false;agreed.clear();nickname="";message="";email=a.service.signedIn()?a.service.email():"";mode=a.service.recoveryRequired()?"recovery":a.service.signedIn()&&!a.service.ready()?"onboard":"login";password="";confirmation="";emailOtp="";render();}
 void loadPolicies(){a.async(()->{a.service.loadPolicies();return true;},ok->{if(consentContainer!=null){consentContainer.removeAllViews();consents(consentContainer,"account",true,agreed,()->validate());}setWorking();},error->{message=error;render();});}
 void render(){
  controls.clear();consentContainer=null;view.removeAllViews();LinearLayout page=a.column();page.setPadding(a.dp(24),a.dp(30),a.dp(24),a.dp(28));page.setBackgroundColor(CANVAS);
  LinearLayout header=a.column();header.setGravity(Gravity.CENTER);LinearLayout brand=a.row();brand.setGravity(Gravity.CENTER);
  ImageView mark=a.brandLogo();
  brand.addView(mark,new LinearLayout.LayoutParams(a.dp(44),a.dp(44)));TextView name=a.text("찾아줘",27,INK,true);name.setPadding(a.dp(10),0,0,0);brand.addView(name);header.addView(brand);a.gap(header,22);
  String title=mode.equals("signup")?"회원가입":mode.equals("reset")||mode.equals("recovery")?"비밀번호 재설정":mode.equals("onboard")?"처음 만나는 찾아줘":mode.equals("confirm")?"메일함을 확인해 주세요":"로그인";
  TextView heading=a.text(title,21,INK,true);heading.setContentDescription(title);heading.setGravity(Gravity.CENTER);if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);header.addView(heading);page.addView(header);a.gap(page,28);
  LinearLayout card=a.column();card.setPadding(a.dp(22),a.dp(22),a.dp(22),a.dp(22));GradientDrawable bg=a.shape(UiActivity.WHITE,24);bg.setStroke(a.dp(0.5f),0x70CAD2CD);card.setBackground(bg);page.addView(card);
  if(mode.equals("confirm")){
   a.note(card,email+"로 인증 안내를 요청했어요. 가장 최근 메일의 인증번호를 입력해 주세요. 링크 인증이 되지 않아도 번호로 인증할 수 있어요.");
   EditText otp=field(card,"이메일 인증번호","메일에 표시된 숫자",emailOtp,18);otp.setSaveEnabled(false);otp.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);otp.setContentDescription("이메일 인증번호");
   otp.addTextChangedListener(watch(()->{emailOtp=otp.getText().toString();validate();}));
   addPrimary(card,"인증번호로 확인",()->{final String code=emailOtp.trim(),address=email;run(()->{a.service.verifySignup(address,code);return true;},"");});
   link(card,"인증했어요 · 로그인",()->switchMode("login"));
   link(card,"인증 메일 다시 보내기",()->{emailOtp="";run(()->{a.service.resend(email);return false;},"인증 안내를 다시 요청했어요. 이전 메일 대신 가장 최근에 받은 메일의 인증번호를 입력해 주세요.");});
  }else if(mode.equals("onboard")){
   a.note(card,a.service.email().isEmpty()?"소셜 계정으로 로그인했어요.":a.service.email());
   a.note(card,"커뮤니티와 퀘스트에서 사용할 닉네임을 정해 주세요.");
   EditText n=field(card,"닉네임","한글·영문·숫자·_ 2~20자",nickname,1);n.addTextChangedListener(watch(()->{nickname=n.getText().toString();validate();}));
   a.gap(card,18);consentContainer=a.column();card.addView(consentContainer);consents(consentContainer,"account",true,agreed,()->validate());
   addPrimary(card,"동의하고 시작하기",()->run(()->{a.service.completeOnboarding(nickname.trim(),adult);return true;},""));
   link(card,"로그아웃",()->a.async(()->{a.service.signOut();return true;},ok->a.accountChanged()));
  }else{
   if(mode.equals("reset")){a.note(card,"가입한 이메일로 재설정 안내를 보내드려요.");a.gap(card,10);}
   if(!mode.equals("recovery")){
    emailField=field(card,"이메일","name@example.com",email,33);emailField.setContentDescription("이메일 주소");emailField.addTextChangedListener(watch(()->{email=emailField.getText().toString();validate();}));a.gap(card,16);
   }
   if(!mode.equals("reset")){
    passwordField=field(card,mode.equals("signup")||mode.equals("recovery")?"비밀번호 · 10자 이상":"비밀번호",mode.equals("login")?"비밀번호":"새 비밀번호",password,129);
    passwordField.setContentDescription("계정 비밀번호");passwordField.addTextChangedListener(watch(()->{password=passwordField.getText().toString();validate();}));
    if(mode.equals("recovery")){a.gap(card,16);EditText repeat=field(card,"새 비밀번호 확인","다시 입력",confirmation,129);repeat.addTextChangedListener(watch(()->{confirmation=repeat.getText().toString();validate();}));}
    a.gap(card,6);LinearLayout links=a.row();links.setGravity(Gravity.END);
    if(mode.equals("signup"))links.addView(small("로그인으로 돌아가기",()->switchMode("login")));
    else if(mode.equals("login")){
     links.addView(small("비밀번호 찾기",()->switchMode("reset")));TextView separator=a.text(" | ",12,LINE,false);links.addView(separator);links.addView(small("회원가입",()->switchMode("signup")));
    }card.addView(links);
   }
   if(mode.equals("signup")){a.gap(card,14);consentContainer=a.column();card.addView(consentContainer);consents(consentContainer,"account",true,agreed,()->validate());}
   a.gap(card,16);
   addPrimary(card,mode.equals("signup")?"동의하고 가입하기":mode.equals("reset")?"재설정 메일 받기":mode.equals("recovery")?"비밀번호 변경":"로그인",this::submit);
   if(mode.equals("reset"))link(card,"로그인으로 돌아가기",()->switchMode("login"));
   if(mode.equals("login"))link(card,"가입 이메일 인증하기",()->{
    if(!AuthContract.email(email)){message="가입한 이메일을 먼저 입력해 주세요.";render();return;}
    emailOtp="";mode="confirm";password="";confirmation="";render();
   });
   if(mode.equals("recovery"))link(card,"취소하고 로그아웃",()->a.async(()->{a.service.signOut();return true;},ok->a.accountChanged()));
  }
  if(mode.equals("login")||mode.equals("signup")){a.gap(page,26);social(page);}
  if(!message.isEmpty()){a.gap(page,14);TextView error=a.text(message,13,0xFF9D392E,false);error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);page.addView(error);}
  a.gap(page,26);LinearLayout policies=a.row();policies.setGravity(Gravity.CENTER);
  for(String kind:new String[]{"privacy","terms"}){JSONObject p=findPolicy(kind);if(p!=null){Button read=small(kind.equals("privacy")?"개인정보 처리방침":"이용약관",()->policy(findPolicy(kind)));read.setTextColor(MUTED);read.setMaxLines(2);policies.addView(read,new LinearLayout.LayoutParams(0,-2,1));}}
  page.addView(policies,new LinearLayout.LayoutParams(-1,-2));TextView direct=a.text("퀘스트 보상은 이용자끼리 직접 송금해요.",12,MUTED,false);direct.setGravity(Gravity.CENTER);direct.setLineSpacing(a.dp(3),1);page.addView(direct,new LinearLayout.LayoutParams(-1,-2));
  ScrollView scroll=a.scroll(page);scroll.setClipToPadding(false);view.addView(scroll,new FrameLayout.LayoutParams(-1,-1));validate();setWorking();
 }
 void switchMode(String next){if(working)return;mode=next;password="";confirmation="";emailOtp="";message="";render();}
 EditText field(LinearLayout p,String label,String hint,String value,int inputType){
  p.addView(a.text(label,12,MUTED,false));a.gap(p,7);EditText e=new EditText(a);e.setSingleLine(true);e.setTextSize(15);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setHint(hint);e.setInputType(inputType);e.setText(value);
  e.setPadding(a.dp(16),0,a.dp(16),0);e.setBackground(a.shape(FIELD,14));e.setSaveEnabled(false);e.setImportantForAutofill(inputType==129?View.IMPORTANT_FOR_AUTOFILL_YES:View.IMPORTANT_FOR_AUTOFILL_AUTO);
  e.setAutofillHints(inputType==129?(mode.equals("login")?View.AUTOFILL_HINT_PASSWORD:"newPassword"):View.AUTOFILL_HINT_EMAIL_ADDRESS);
  p.addView(e,new LinearLayout.LayoutParams(-1,a.dp(54)));controls.add(e);return e;
 }
 void addPrimary(LinearLayout p,String label,Runnable action){primary=a.button(label,GREEN,UiActivity.WHITE,action);primary.setBackground(a.shape(GREEN,14));primary.setTypeface(Typeface.DEFAULT,Typeface.BOLD);p.addView(primary,new LinearLayout.LayoutParams(-1,a.dp(52)));controls.add(primary);}
 Button small(String text,Runnable action){Button b=a.button(text,0,GREEN,action);b.setTextSize(12);b.setPadding(a.dp(7),0,a.dp(7),0);b.setMinimumHeight(a.dp(44));controls.add(b);return b;}
 void link(LinearLayout p,String title,Runnable r){p.addView(small(title,r));}
 void social(LinearLayout p){
  TextView label=a.text("간편 로그인",12,MUTED,false);label.setGravity(Gravity.CENTER);p.addView(label);a.gap(p,18);
  LinearLayout row=a.row();row.setGravity(Gravity.CENTER);
  for(String provider:new String[]{"google","apple","kakao"}){
   String title=provider.equals("google")?"Google":provider.equals("apple")?"Apple":"카카오";
   LinearLayout option=a.column();option.setGravity(Gravity.CENTER);FrameLayout circle=new FrameLayout(a);GradientDrawable bg=a.shape(provider.equals("apple")?0xFF000000:provider.equals("kakao")?0xFFFEE500:UiActivity.WHITE,29);if(provider.equals("google"))bg.setStroke(a.dp(0.5f),LINE);circle.setBackground(bg);
   if(provider.equals("google")){FrameLayout crop=new FrameLayout(a);ImageView img=new ImageView(a);img.setImageResource(R.drawable.account_google);crop.addView(img,new FrameLayout.LayoutParams(a.dp(44),a.dp(44),Gravity.CENTER));circle.addView(crop,new FrameLayout.LayoutParams(a.dp(24),a.dp(24),Gravity.CENTER));}
   else{ImageView img=a.image(provider.equals("apple")?R.drawable.ic_account_apple:R.drawable.ic_account_kakao,26,provider.equals("apple")?UiActivity.WHITE:INK);circle.addView(img,new FrameLayout.LayoutParams(a.dp(26),a.dp(26),Gravity.CENTER));}
   option.addView(circle,new LinearLayout.LayoutParams(a.dp(58),a.dp(58)));a.gap(option,9);
   TextView caption=a.text(title,12,MUTED,false);caption.setGravity(Gravity.CENTER);caption.setSingleLine(true);
   // One font-scaled caption box keeps Latin/Korean fallback metrics from shifting circles or labels.
   option.addView(caption,new LinearLayout.LayoutParams(-1,a.dp(22*a.getResources().getConfiguration().fontScale)));
   option.setContentDescription(title+"로 계속하기");option.setFocusable(true);option.setOnClickListener(v->provider(provider,false));controls.add(option);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=a.dp(8);lp.rightMargin=a.dp(8);row.addView(option,lp);
  }p.addView(row,new LinearLayout.LayoutParams(-1,-2));a.gap(p,18);
  LinearLayout qr=a.row();qr.setGravity(Gravity.CENTER);GradientDrawable border=a.shape(UiActivity.WHITE,14);border.setStroke(a.dp(0.5f),LINE);qr.setBackground(border);
  ImageView symbol=a.image(R.drawable.ic_account_qr,16,MUTED);LinearLayout.LayoutParams icon=new LinearLayout.LayoutParams(a.dp(16),a.dp(16));icon.rightMargin=a.dp(8);qr.addView(symbol,icon);
  qr.addView(a.text("카카오 QR 로그인",13,MUTED,false));ImageView arrow=a.image(R.drawable.ic_chevron_right,10,MUTED);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(a.dp(10),a.dp(10));ap.leftMargin=a.dp(8);qr.addView(arrow,ap);
  qr.setContentDescription("카카오 QR 로그인");qr.setFocusable(true);qr.setOnClickListener(v->provider("kakao",true));p.addView(qr,new LinearLayout.LayoutParams(-1,a.dp(44)));controls.add(qr);
 }
 void provider(String provider,boolean qr){
  if(!a.service.policiesVerified()){a.async(()->{a.service.loadPolicies();return true;},ok->provider(provider,qr));return;}
  if(provider.equals("apple")){a.toast("Apple 로그인을 준비하고 있어요. 이메일·Google·카카오로 이용해 주세요.");return;}
  LinearLayout c=a.page();if(qr){a.note(c,"카카오 화면에서 ‘QR코드 로그인’을 선택해 주세요.");a.note(c,"다른 기기의 카카오톡으로 QR을 스캔하면 이 기기에서 인증을 이어가요. QR 메뉴는 접속 환경에 따라 보이지 않을 수 있어요.");}
  a.note(c,"계정 정보 처리와 국외 저장 안내를 확인해 주세요. 신규 회원의 동의 이력은 인증 후 계정 설정에서 기록합니다.");
  Set<String> choices=new HashSet<>();final boolean[] over19={false};List<CheckBox> boxes=new ArrayList<>();
  Button go=a.action(c,"동의하고 계속",()->{});c.removeView(go);
  consentRows(c,"account",true,choices,over19,boxes,()->go.setEnabled(a.service.policiesVerified()&&over19[0]&&all("account",choices)));
  c.addView(go);go.setEnabled(false);AlertDialog d=a.dialog(qr?"카카오 QR 로그인":"계정 정보 확인",c);
  go.setOnClickListener(v->{go.setEnabled(false);a.async(()->a.service.startOAuth(provider,qr),url->{d.dismiss();a.open(url);},error->{a.toast(error);go.setEnabled(true);});});d.show();
 }
 void consents(LinearLayout p,String context,boolean age,Set<String> choices,Runnable changed){boolean[] isAdult={adult};consentRows(p,context,age,choices,isAdult,new ArrayList<>(),()->{adult=isAdult[0];changed.run();});}
 void consentRows(LinearLayout p,String context,boolean age,Set<String> choices,boolean[] adult,List<CheckBox> boxes,Runnable changed){
  if(age){CheckBox b=new CheckBox(a);b.setText("[필수] 만 19세 이상입니다");b.setTextSize(13);b.setTextColor(INK);b.setChecked(adult[0]);b.setOnCheckedChangeListener((v,c)->{adult[0]=c;changed.run();});p.addView(b);boxes.add(b);controls.add(b);}
  JSONArray docs=a.service.policies();
  for(int i=0;i<docs.length();i++){JSONObject doc=docs.optJSONObject(i);if(doc==null||!context.equals(doc.optString("context")))continue;
   String key=doc.optString("kind")+":"+doc.optString("version")+":"+doc.optString("sha256");LinearLayout row=a.row();CheckBox b=new CheckBox(a);b.setText("[필수] "+doc.optString("title"));b.setTextSize(13);b.setTextColor(INK);b.setChecked(choices.contains(key));b.setOnCheckedChangeListener((v,c)->{if(c)choices.add(key);else choices.remove(key);changed.run();});
   row.addView(b,new LinearLayout.LayoutParams(0,-2,1));Button read=small("보기",()->policy(doc));row.addView(read,new LinearLayout.LayoutParams(a.dp(48),a.dp(48)));p.addView(row);boxes.add(b);controls.add(b);
  }
  if(!a.service.policiesVerified())link(p,"약관 다시 불러오기",this::loadPolicies);
 }
 boolean all(String context,Set<String> choices){
  if(!a.service.policiesVerified())return false;JSONArray docs=a.service.policies();int count=0;
  for(int i=0;i<docs.length();i++){JSONObject p=docs.optJSONObject(i);if(p!=null&&context.equals(p.optString("context"))){count++;if(!choices.contains(p.optString("kind")+":"+p.optString("version")+":"+p.optString("sha256")))return false;}}
  return count>0;
 }
 JSONObject findPolicy(String kind){JSONArray docs=a.service.policies();for(int i=0;i<docs.length();i++){JSONObject p=docs.optJSONObject(i);if(p!=null&&kind.equals(p.optString("kind")))return p;}return null;}
 void policy(JSONObject p){if(p==null){a.toast("약관을 다시 불러와 주세요.");return;}LinearLayout c=a.page();a.note(c,"문서 버전 "+p.optString("version"));if(p.optString("kind").equals("privacy"))a.note(c,"Android 인증 정보는 기기 Keystore로 암호화해 앱 전용 저장소에 보관합니다.");TextView body=a.text(p.optString("body"),15,INK,false);body.setTextIsSelectable(true);body.setLineSpacing(a.dp(6),1);c.addView(body);link(c,"운영자에게 문의",()->a.open("mailto:info@chargajoe.org"));a.dialog(p.optString("title"),c).show();}
 void validate(){
  if(primary==null)return;boolean enabled=!working;
  if(mode.equals("onboard"))enabled&=AuthContract.nickname(nickname.trim())&&adult&&all("account",agreed);
  else if(mode.equals("recovery"))enabled&=AuthContract.password(password)&&password.equals(confirmation);
  else if(mode.equals("confirm"))enabled&=AuthContract.email(email)&&AuthContract.emailOtp(emailOtp.trim());
  else enabled&=AuthContract.email(email)&&(mode.equals("reset")||!password.isEmpty()&&(!mode.equals("signup")||BuildConfig.ENABLE_SIGNUP&&AuthContract.password(password)&&adult&&all("account",agreed)));
  primary.setEnabled(enabled);primary.setAlpha(enabled?1:.5f);
 }
 void setWorking(){for(View v:controls)v.setEnabled(!working);validate();}
 void submit(){
  if(primary==null||!primary.isEnabled())return;
  final String attempt=mode,typedEmail=email.trim(),typedPassword=password;
  run(()->{
   if(attempt.equals("reset")){a.service.reset(typedEmail);return false;}
   if(attempt.equals("recovery")){a.service.updatePassword(typedPassword);return true;}
   if(attempt.equals("signup"))return a.service.signUp(typedEmail,typedPassword);
   a.service.signIn(typedEmail,typedPassword);return true;
  },mode.equals("reset")?"계정이 있다면 재설정 안내를 받을 수 있어요. 메일의 링크를 열어 주세요.":"");
 }
 void run(UiActivity.Job<Boolean> job,String success){
  working=true;message="";setWorking();a.async(job,active->{working=false;if(active){password="";confirmation="";emailOtp="";a.accountChanged();}
   else{if(mode.equals("signup")){mode="confirm";password="";}message=success;render();}},error->{working=false;message=error;render();});
 }
 static TextWatcher watch(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){r.run();}public void afterTextChanged(Editable e){}};}
}

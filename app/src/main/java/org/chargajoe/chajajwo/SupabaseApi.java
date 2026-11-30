package org.chargajoe.chajajwo;
import android.content.Context;
import org.json.*;
import java.io.InputStream;
import java.net.*;
import java.nio.charset.StandardCharsets;
/** Sole app-wide session owner; RPC-only access and server-owned auth UUIDs. */
final class SupabaseApi {
 private static final String SESSION="ios-supabase-session.bin",FLOW="account-pkce-flow.bin";
 private final SessionVault vault;
 private final String baseUrl=BuildConfig.SUPABASE_URL.replaceAll("/+$",""),publishableKey=BuildConfig.SUPABASE_PUBLISHABLE_KEY;
 private volatile String accessToken="",refreshToken="",userId="",email="";private volatile long expiresAt,epoch;private volatile boolean recovery;
 private volatile JSONObject profile,details;private volatile JSONArray policies;private volatile boolean policiesVerified;private volatile Runnable clearedListener;
 static final String ANALYTICS_INGEST="analytics_ingest",ANALYTICS_DELETE="analytics_account_delete";
 volatile Runnable analyticsIdentityListener;
 private void notifyAnalytics(){Runnable listener=analyticsIdentityListener;if(listener!=null)listener.run();}
 SupabaseApi(Context c){
  vault=new SessionVault(c);try{policies=new JSONArray(CampusData.read(c,"account-policies.json"));}catch(Exception ignored){policies=new JSONArray();}
  JSONObject s=vault.read(SESSION);if(s!=null&&baseUrl.equals(s.optString("server"))){accessToken=s.optString("access");refreshToken=s.optString("refresh");userId=s.optString("user");email=s.optString("email");expiresAt=s.optLong("expires");recovery=s.optBoolean("recovery");}
 }
 boolean configured(){return baseUrl.startsWith("https://")&&!publishableKey.isEmpty();}
 boolean signedIn(){return !refreshToken.isEmpty()&&!userId.isEmpty();}
 boolean ready(){return signedIn()&&!recovery&&details!=null&&details.optBoolean("ready");}
 boolean recoveryRequired(){return recovery&&signedIn();}
 long epoch(){return epoch;}String userId(){return userId;}String email(){return email;}
 JSONObject profile(){return profile;}JSONObject details(){return details;}
 JSONArray policies(){return policies;}boolean policiesVerified(){return policiesVerified;}
 void listen(Runnable r){clearedListener=r;}void unlisten(Runnable r){if(clearedListener==r)clearedListener=null;}
 synchronized void prepare()throws Exception{if(signedIn()){refreshIfNeeded();if(!recovery)loadAccount();}}
 synchronized void loadAccount()throws Exception{
  Object p=rpc("community_ensure_profile",new JSONObject());if(p instanceof JSONObject)profile=(JSONObject)p;
  Object d=rpc("account_me",new JSONObject());if(!(d instanceof JSONObject))throw new IllegalStateException("계정 설정을 확인하지 못했어요.");details=(JSONObject)d;
 }
 synchronized void loadPolicies()throws Exception{
  policiesVerified=false;JSONArray fresh=array("account_policies",new JSONObject(),false);if(!AuthContract.validPolicies(fresh)){policiesVerified=false;throw new IllegalStateException("약관 원문을 확인하지 못했어요. 다시 불러와 주세요.");}policies=fresh;policiesVerified=true;
 }
 synchronized JSONObject versions(String context)throws Exception{
  if(!policiesVerified)throw new IllegalStateException("최신 약관을 불러와 주세요.");JSONObject v=new JSONObject();
  for(int i=0;i<policies.length();i++){JSONObject p=policies.getJSONObject(i);if(context.equals(p.optString("context")))v.put(p.getString("kind"),p.getString("version"));}
  if(v.length()==0)throw new IllegalStateException("약관을 확인해 주세요.");return v;
 }
 synchronized boolean signUp(String email,String password)throws Exception{
  JSONObject f=beginFlow(false);JSONObject r=new JSONObject(request("POST","/auth/v1/signup?redirect_to="+AuthContract.encode(AuthContract.CALLBACK),new JSONObject().put("email",email).put("password",password).put("code_challenge",AuthContract.challenge(f.getString("verifier"))).put("code_challenge_method","s256"),false));
  if(r.optString("access_token").isEmpty())return false;acceptSession(r);loadAccount();return true;
 }
 synchronized void verifySignup(String email,String token)throws Exception{
  if(!AuthContract.email(email)||!AuthContract.emailOtp(token))throw new IllegalArgumentException("이메일과 메일에 표시된 인증번호를 확인해 주세요.");
  acceptSession(new JSONObject(request("POST","/auth/v1/verify",new JSONObject().put("type","signup").put("email",email.trim()).put("token",token),false)));
  vault.clear(FLOW);recovery=false;persist();loadAccount();
 }
 synchronized void signIn(String email,String password)throws Exception{
  acceptSession(new JSONObject(request("POST","/auth/v1/token?grant_type=password",new JSONObject().put("email",email).put("password",password),false)));vault.clear(FLOW);recovery=false;persist();loadAccount();
 }
 synchronized void resend(String email)throws Exception{
  JSONObject f=beginFlow(false);request("POST","/auth/v1/resend?redirect_to="+AuthContract.encode(AuthContract.CALLBACK),new JSONObject().put("type","signup").put("email",email).put("code_challenge",AuthContract.challenge(f.getString("verifier"))).put("code_challenge_method","s256"),false);
 }
 synchronized void reset(String email)throws Exception{
  JSONObject f=beginFlow(true);request("POST","/auth/v1/recover?redirect_to="+AuthContract.encode(AuthContract.CALLBACK),new JSONObject().put("email",email).put("code_challenge",AuthContract.challenge(f.getString("verifier"))).put("code_challenge_method","s256"),false);
 }
 private JSONObject beginFlow(boolean reset)throws Exception{JSONObject f=new JSONObject().put("verifier",AuthContract.verifier()).put("expires",System.currentTimeMillis()+3600000).put("recovery",reset).put("server",baseUrl);vault.save(FLOW,f);return f;}
 synchronized JSONObject providers()throws Exception{return new JSONObject(request("GET","/auth/v1/settings",null,false)).optJSONObject("external");}
 synchronized String startOAuth(String provider,boolean qr)throws Exception{
  JSONObject enabled=providers();if(enabled==null||!enabled.optBoolean(provider))throw new IllegalStateException("이 로그인 방법은 아직 준비 중이에요.");
  JSONObject f=beginFlow(false);return AuthContract.oauthUrl(baseUrl,provider,f.getString("verifier"),qr);
 }
 synchronized void callback(String uri)throws Exception{
  JSONObject f=vault.read(FLOW);boolean local=f!=null&&baseUrl.equals(f.optString("server"));
  String code=AuthContract.callbackCode(uri,local?f.optString("verifier"):"",local?f.optLong("expires"):0,System.currentTimeMillis());
  acceptSession(new JSONObject(request("POST","/auth/v1/token?grant_type=pkce",new JSONObject().put("auth_code",code).put("code_verifier",f.getString("verifier")),false)));
  recovery=f.optBoolean("recovery");persist();vault.clear(FLOW);if(!recovery)loadAccount();
 }
 synchronized void updatePassword(String password)throws Exception{
  if(!AuthContract.password(password))throw new IllegalArgumentException("비밀번호를 10자 이상 입력해 주세요.");request("PUT","/auth/v1/user",new JSONObject().put("password",password),true);recovery=false;persist();loadAccount();
 }
 synchronized void completeOnboarding(String nickname,boolean adult)throws Exception{
  if(!adult||!AuthContract.nickname(nickname))throw new IllegalArgumentException("닉네임과 만 19세 이상 확인이 필요해요.");
  rpc("account_complete_onboarding",CampusData.params("p_nickname",nickname,"p_adult",adult,"p_versions",versions("account")));loadAccount();
 }
 synchronized void acceptTransactionPolicies()throws Exception{rpc("account_accept_policies",CampusData.params("p_versions",versions("transaction"),"p_context","transaction"));loadAccount();}
 synchronized Object rpc(String name,JSONObject body)throws Exception{return rpc(name,body,true);}
 synchronized Object rpc(String name,JSONObject body,boolean auth)throws Exception{
  if(!name.matches("(?:community|lf|account|quest)_[a-z_]+"))throw new IllegalArgumentException("Unknown API");
  return new JSONTokener(request("POST","/rest/v1/rpc/"+name,body,auth)).nextValue();
 }
 synchronized JSONArray array(String name,JSONObject body,boolean auth)throws Exception{Object r=rpc(name,body,auth);if(!(r instanceof JSONArray))throw new IllegalStateException("목록 응답을 확인할 수 없어요.");return (JSONArray)r;}
 synchronized void deleteAccount()throws Exception{deleteAccount("not_provided");}
 synchronized void deleteAccount(String reason)throws Exception{request("POST","/rest/v1/rpc/"+ANALYTICS_DELETE,CampusData.params("p_confirm","찾아줘 계정 삭제","p_reason",reason),true);clearSession();}
 enum AnalyticsDelivery{ACCEPTED,RETRY,DROP}
 synchronized AnalyticsDelivery analyticsIngest(JSONArray events,String expectedOwner){
  if(!expectedOwner.equals(userId))return AnalyticsDelivery.DROP;
  try{
   if(!expectedOwner.isEmpty())refreshIfNeeded();if(!expectedOwner.equals(userId))return AnalyticsDelivery.DROP;
   JSONObject body=new JSONObject().put("p_events",events);
   try{raw("POST","/rest/v1/rpc/"+ANALYTICS_INGEST,body,expectedOwner.isEmpty()?"":accessToken);}
   catch(HttpFailure failure){if(failure.status!=401||expectedOwner.isEmpty())throw failure;expiresAt=0;refreshIfNeeded();if(!expectedOwner.equals(userId))return AnalyticsDelivery.DROP;raw("POST","/rest/v1/rpc/"+ANALYTICS_INGEST,body,accessToken);}
   return AnalyticsDelivery.ACCEPTED;
  }
  catch(HttpFailure e){return e.status==400||e.status==422?AnalyticsDelivery.DROP:AnalyticsDelivery.RETRY;}
  catch(Exception ignored){return AnalyticsDelivery.RETRY;}
 }
 synchronized void signOut(){String old=accessToken;clearSession();try{if(!old.isEmpty())raw("POST","/auth/v1/logout",new JSONObject(),old);}catch(Exception ignored){}}
 private void acceptSession(JSONObject r)throws Exception{
  JSONObject u=r.optJSONObject("user");if(u==null||!AuthContract.uuid(u.optString("id"))||r.optString("access_token").isEmpty()||r.optString("refresh_token").isEmpty())throw new IllegalStateException("로그인 응답을 확인할 수 없어요.");
  String next=u.getString("id");if(!next.equals(userId)){epoch++;profile=null;details=null;}
  accessToken=r.getString("access_token");refreshToken=r.getString("refresh_token");userId=next;email=u.isNull("email")?"":u.optString("email");expiresAt=System.currentTimeMillis()+Math.max(60,r.optLong("expires_in",3600))*1000;persist();notifyAnalytics();
 }
 private void persist()throws Exception{vault.save(SESSION,new JSONObject().put("access",accessToken).put("refresh",refreshToken).put("user",userId).put("email",email).put("expires",expiresAt).put("server",baseUrl).put("recovery",recovery));}
 private void clearSession(){epoch++;accessToken="";refreshToken="";userId="";email="";expiresAt=0;recovery=false;profile=null;details=null;vault.clear(SESSION);vault.clear(FLOW);notifyAnalytics();if(clearedListener!=null)clearedListener.run();}
 private void refreshIfNeeded()throws Exception{
  if(refreshToken.isEmpty())throw new IllegalStateException("로그인이 필요해요.");if(!accessToken.isEmpty()&&System.currentTimeMillis()<expiresAt-60000)return;
  try{acceptSession(new JSONObject(raw("POST","/auth/v1/token?grant_type=refresh_token",new JSONObject().put("refresh_token",refreshToken),"")));}
  catch(HttpFailure e){if(e.status==400||e.status==401)clearSession();throw e;}
 }
 private String request(String method,String path,JSONObject body,boolean auth)throws Exception{
  if(auth)refreshIfNeeded();try{return raw(method,path,body,auth?accessToken:"");}
  catch(HttpFailure e){if(auth&&e.status==401){expiresAt=0;refreshIfNeeded();return raw(method,path,body,accessToken);}throw e;}
 }
 private String raw(String method,String path,JSONObject body,String bearer)throws Exception{
  if(!configured())throw new IllegalStateException("서버 연결 설정이 필요해요.");HttpURLConnection c=(HttpURLConnection)new URL(baseUrl+path).openConnection();
  c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestMethod(method);c.setRequestProperty("apikey",publishableKey);c.setRequestProperty("Accept","application/json");
  if(!bearer.isEmpty())c.setRequestProperty("Authorization","Bearer "+bearer);
  try{
   if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(java.io.OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}}
   int status=c.getResponseCode();InputStream stream=status>=200&&status<300?c.getInputStream():c.getErrorStream();String response=stream==null?"":AppData.read(stream);if(status>=200&&status<300)return response;
   JSONObject e;try{e=new JSONObject(response);}catch(Exception ignored){e=new JSONObject();}
   String code=e.optString("error_code",e.optString("code")),message=e.optString("msg",e.optString("message",e.optString("error_description","서버 요청을 확인해 주세요.")));
   if(code.equals("invalid_credentials"))message="이메일 또는 비밀번호를 확인해 주세요.";if(code.equals("email_not_confirmed"))message="이메일 인증 후 로그인해 주세요.";if(status==429)message="요청이 많아요. 잠시 후 다시 시도해 주세요.";throw new HttpFailure(status,message);
  }finally{c.disconnect();}
 }
 private static final class HttpFailure extends Exception{final int status;HttpFailure(int status,String message){super(message);this.status=status;}}
}

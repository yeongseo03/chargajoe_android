package org.chargajoe.chajajwo;
import org.json.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
/** Public protocol rules, independently tested on the JVM. */
final class AuthContract {
 static final String CALLBACK="org.chargajoe.chajajwo://auth/callback";
 static String verifier(){byte[] b=new byte[32];new SecureRandom().nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
 static String challenge(String v)throws Exception{return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.US_ASCII)));}
 static String encode(String v)throws Exception{return URLEncoder.encode(v,"UTF-8");}
 static String oauthUrl(String base,String provider,String verifier,boolean qr)throws Exception{
  if(!provider.matches("google|apple|kakao"))throw new IllegalArgumentException("지원하지 않는 로그인 방법입니다.");
  URI u=new URI(base);if(!"https".equals(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null)throw new IllegalArgumentException("인증 서버 설정을 확인해 주세요.");
  String url=base.replaceAll("/+$","")+"/auth/v1/authorize?provider="+provider+"&redirect_to="+encode(CALLBACK)+"&code_challenge="+challenge(verifier)+"&code_challenge_method=s256";
  if(provider.equals("google"))url+="&scope="+encode("openid email");
  if(provider.equals("kakao")){url+="&scope=profile_nickname";if(qr)url+="&prompt=login";}return url;
 }
 static String callbackCode(String value,String verifier,long expires,long now)throws Exception{
  URI u=new URI(value);
  if(!"org.chargajoe.chajajwo".equals(u.getScheme())||!"auth".equals(u.getHost())||!"/callback".equals(u.getPath())||u.getPort()!=-1||u.getUserInfo()!=null)throw new IllegalArgumentException("올바른 인증 응답이 아닙니다.");
  java.util.Map<String,String> query=parameters(u.getRawQuery()),fragment=parameters(u.getRawFragment());
  // Never accept implicit credentials, even when mixed with a valid code or error.
  for(String key:new String[]{"access_token","refresh_token","id_token"})if(query.containsKey(key)||fragment.containsKey(key))throw new IllegalArgumentException("인증이 완료되지 않았어요. 다시 시도해 주세요.");
  for(String key:fragment.keySet())if(!java.util.Arrays.asList("sb","error","error_code","error_description").contains(key))throw new IllegalArgumentException("올바른 인증 응답이 아닙니다.");
  if(fragment.containsKey("sb")&&!fragment.get("sb").isEmpty())throw new IllegalArgumentException("올바른 인증 응답이 아닙니다.");
  // Supabase repeats PKCE errors in the query and hash. Do not render remote descriptions.
  if(query.containsKey("error")||query.containsKey("error_code")||fragment.containsKey("error")||fragment.containsKey("error_code")){
   String error=query.containsKey("error_code")?query.get("error_code"):fragment.get("error_code");
   if("otp_expired".equals(error))throw new IllegalArgumentException("인증 링크가 만료되었거나 이미 사용됐어요. 이메일·비밀번호로 로그인하거나 새 인증 메일을 요청해 주세요.");
   if("flow_state_expired".equals(error)||"flow_state_not_found".equals(error))throw new IllegalArgumentException("인증 요청이 만료됐어요. 앱에서 인증을 다시 시작해 주세요.");
   throw new IllegalArgumentException("인증이 완료되지 않았어요. 로그인 화면에서 다시 시도해 주세요.");
  }
  if(verifier==null||!verifier.matches("[A-Za-z0-9_-]{43,128}")||expires<=now||expires>now+3600000)throw new IllegalArgumentException("인증을 요청한 기기에서 다시 시도해 주세요.");
  String code=query.get("code");if(code==null||code.isEmpty()||code.length()>4096)throw new IllegalArgumentException("인증 코드를 확인하지 못했어요.");return code;
 }
 private static java.util.Map<String,String> parameters(String raw)throws Exception{
  java.util.Map<String,String> values=new java.util.HashMap<>();if(raw==null||raw.isEmpty())return values;
  for(String pair:raw.split("&",-1)){
   String[] p=pair.split("=",2);String key=URLDecoder.decode(p[0],"UTF-8"),value=p.length==2?URLDecoder.decode(p[1],"UTF-8"):"";
   if(values.put(key,value)!=null)throw new IllegalArgumentException("중복된 인증 응답입니다.");
  }return values;
 }
 static boolean uuid(String v){try{return java.util.UUID.fromString(v).toString().equalsIgnoreCase(v);}catch(Exception e){return false;}}
 static boolean email(String v){return v.trim().matches("(?i)^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$");}
 static boolean emailOtp(String v){return v!=null&&v.matches("[0-9]{6,10}");}
 static boolean password(String v){return v.codePointCount(0,v.length())>=10;}
 static boolean nickname(String v){return v.matches("[가-힣A-Za-z0-9_]{2,20}");}
 static String hash(String v)throws Exception{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.UTF_8)))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
 static boolean validPolicies(JSONArray a)throws Exception{
  if(a.length()!=5)return false;java.util.Set<String> kinds=new java.util.HashSet<>();
  for(int i=0;i<a.length();i++){JSONObject p=a.getJSONObject(i);if(!kinds.add(p.getString("kind"))||p.optString("version").isEmpty()||!hash(p.getString("body")).equals(p.getString("sha256")))return false;}
  return kinds.containsAll(java.util.Arrays.asList("terms","privacy","overseas","transaction","transfer_disclosure"));
 }
}

package org.chargajoe.chajajwo;
import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
import java.nio.file.*;
import java.net.*;
public class AuthContractTest {
 final String verifier="dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
 @Test public void pkceMatchesPublishedRfcVector()throws Exception{assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",AuthContract.challenge(verifier));assertTrue(AuthContract.verifier().matches("[A-Za-z0-9_-]{43}"));}
 @Test public void providerRequestsStayOnSharedCallbackWithMinimumScopes()throws Exception{
  String kakao=AuthContract.oauthUrl("https://example.supabase.co","kakao",verifier,true);
  assertTrue(kakao.contains("scope=profile_nickname"));assertTrue(kakao.contains("prompt=login"));assertFalse(kakao.contains("account_email"));assertFalse(kakao.contains("client_secret"));
  assertTrue(kakao.contains("redirect_to="+AuthContract.encode(AuthContract.CALLBACK)));assertFalse(AuthContract.oauthUrl("https://example.supabase.co","google",verifier,true).contains("prompt=login"));
 }
 @Test public void callbackRequiresExactDestinationAndFreshDeviceVerifier()throws Exception{
  assertEquals("code-123",AuthContract.callbackCode(AuthContract.CALLBACK+"?code=code-123",verifier,2000,1000));
  for(String uri:new String[]{"evil://auth/callback?code=x","org.chargajoe.chajajwo://evil/callback?code=x",AuthContract.CALLBACK+"/extra?code=x",AuthContract.CALLBACK+"?code=x&co%64e=y",AuthContract.CALLBACK+"#access_token=secret",AuthContract.CALLBACK+"?error=denied"}){
   try{AuthContract.callbackCode(uri,verifier,2000,1000);fail(uri);}catch(IllegalArgumentException expected){}
  }
  for(String v:new String[]{"","short"})try{AuthContract.callbackCode(AuthContract.CALLBACK+"?code=x",v,2000,1000);fail();}catch(IllegalArgumentException expected){}
  try{AuthContract.callbackCode(AuthContract.CALLBACK+"?code=x",verifier,999,1000);fail();}catch(IllegalArgumentException expected){}
 }
 @Test public void policyBodyTamperingAndMissingDocumentsFailClosed()throws Exception{
  JSONArray p=new JSONArray(new String(Files.readAllBytes(Paths.get("src/main/assets/account-policies.json")),java.nio.charset.StandardCharsets.UTF_8));assertTrue(AuthContract.validPolicies(p));
  p.getJSONObject(0).put("body",p.getJSONObject(0).getString("body")+"changed");assertFalse(AuthContract.validPolicies(p));assertFalse(AuthContract.validPolicies(new JSONArray()));
 }
 @Test public void accountInputsAndUuidAreStrict(){
  assertTrue(AuthContract.email("user@example.com"));assertFalse(AuthContract.email("not-an-address"));assertFalse(AuthContract.password("123456789"));assertTrue(AuthContract.password("1234567890"));
  assertTrue(AuthContract.nickname("테스트_회원"));assertFalse(AuthContract.nickname("사용자 이름"));assertTrue(AuthContract.uuid("11111111-1111-4111-8111-111111111111"));assertFalse(AuthContract.uuid("------------------------------------"));
 }
}

package org.chargajoe.chajajwo;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.time.LocalDate;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Shared iOS Supabase project, RPC-only data access. All methods that access the network run on a worker thread. */
final class SupabaseApi {
    private static final String KEY_ALIAS="chajajwo_supabase_session";
    private final Context context;
    private final String baseUrl, publishableKey;
    private String accessToken="";
    private volatile String refreshToken="", userId="", email="";
    private long expiresAt=0;

    SupabaseApi(Context context) {
        this.context=context.getApplicationContext();
        baseUrl=BuildConfig.SUPABASE_URL.replaceAll("/+$","");
        publishableKey=BuildConfig.SUPABASE_PUBLISHABLE_KEY;
        restoreSession();
    }
    boolean configured() {return baseUrl.startsWith("https://") && !publishableKey.isEmpty();}
    boolean signedIn() {return !refreshToken.isEmpty() && !userId.isEmpty();}
    String email() {return email;}

    synchronized boolean signUp(String email,String password) throws Exception {
        JSONObject body=new JSONObject().put("email",email).put("password",password);
        JSONObject response=new JSONObject(request("POST","/auth/v1/signup",body,false));
        if(!response.optString("access_token").isEmpty()) {
            acceptSession(response,email); ensureProfile(); return true;
        }
        return false; // Email confirmation is required.
    }
    synchronized void signIn(String email,String password) throws Exception {
        JSONObject body=new JSONObject().put("email",email).put("password",password);
        acceptSession(new JSONObject(request("POST","/auth/v1/token?grant_type=password",body,false)),email);
        ensureProfile();
    }
    synchronized void signOut() {
        try {if(!accessToken.isEmpty())request("POST","/auth/v1/logout",new JSONObject(),true);} catch(Exception ignored) {}
        clearSession();
    }
    private volatile JSONObject profile;
    JSONObject profile() { return profile; }
    synchronized void prepare() throws Exception {
        if (signedIn()) { refreshIfNeeded(); ensureProfile(); }
    }
    private void ensureProfile() throws Exception {
        Object result = rpc("community_ensure_profile", new JSONObject(), true);
        if (result instanceof JSONObject) profile=(JSONObject)result;
    }
    synchronized Object rpc(String name, JSONObject body) throws Exception { return rpc(name,body,true); }
    synchronized Object rpc(String name, JSONObject body, boolean authenticated) throws Exception {
        if (!name.matches("(?:community|lf)_[a-z_]+")) throw new IllegalArgumentException("Unknown API");
        return new JSONTokener(request("POST","/rest/v1/rpc/"+name,body,authenticated)).nextValue();
    }
    synchronized JSONArray array(String name, JSONObject body, boolean authenticated) throws Exception {
        Object result=rpc(name,body,authenticated);
        if (!(result instanceof JSONArray)) throw new IllegalStateException("목록 응답을 확인할 수 없어요");
        return (JSONArray)result;
    }
    synchronized void deleteAccount() throws Exception {
        Object ok=rpc("community_delete_account",new JSONObject().put("p_confirm","사랑방 계정 삭제"));
        if (!Boolean.TRUE.equals(ok)) throw new IllegalStateException("계정 삭제를 완료하지 못했어요");
        clearSession();
    }
    private void acceptSession(JSONObject response,String fallbackEmail) throws Exception {
        String access=response.optString("access_token"),refresh=response.optString("refresh_token");
        JSONObject user=response.optJSONObject("user");
        if(access.isEmpty()||refresh.isEmpty()||user==null||user.optString("id").isEmpty())
            throw new IllegalStateException("로그인 응답을 확인할 수 없어요");
        accessToken=access; refreshToken=refresh; userId=user.optString("id");
        email=user.optString("email",fallbackEmail);
        expiresAt=System.currentTimeMillis()+Math.max(60,response.optLong("expires_in",3600))*1000;
        saveSession();
    }
    private void refreshIfNeeded() throws Exception {
        if(refreshToken.isEmpty())throw new IllegalStateException("로그인이 필요해요");
        if(System.currentTimeMillis()<expiresAt-60_000 && !accessToken.isEmpty())return;
        JSONObject response=new JSONObject(request("POST","/auth/v1/token?grant_type=refresh_token",
            new JSONObject().put("refresh_token",refreshToken),false));
        acceptSession(response,email);
    }
    private String request(String method,String path,JSONObject body,boolean authenticated) throws Exception {
        if(!configured())throw new IllegalStateException("서버 연결 설정이 필요해요");
        if(authenticated)refreshIfNeeded();
        HttpURLConnection connection=(HttpURLConnection)new URL(baseUrl+path).openConnection();
        connection.setConnectTimeout(10000);connection.setReadTimeout(15000);
        connection.setRequestMethod(method); connection.setRequestProperty("apikey",publishableKey);
        connection.setRequestProperty("Accept","application/json");
        if(authenticated)connection.setRequestProperty("Authorization","Bearer "+accessToken);
        if(body!=null) {
            connection.setDoOutput(true); connection.setRequestProperty("Content-Type","application/json");
            byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);
            try(java.io.OutputStream out=connection.getOutputStream()){out.write(bytes);}
        }
        try {
            int status=connection.getResponseCode();
            InputStream stream=status>=200&&status<300?connection.getInputStream():connection.getErrorStream();
            String response=stream==null?"":AppData.read(stream);
            if(status>=200&&status<300)return response;
            JSONObject error;try{error=new JSONObject(response);}catch(Exception ignored){error=new JSONObject();}
            String detail=error.optString("msg",error.optString("message",error.optString("error_description","")));
            if(status==401||status==403)throw new IllegalStateException("로그인 또는 서버 권한을 확인해 주세요"+(detail.isEmpty()?"":" ("+detail+")"));
            throw new IllegalStateException("서버 요청에 실패했어요 ("+status+")"+(detail.isEmpty()?"":" · "+detail));
        } finally {connection.disconnect();}
    }
    private File sessionFile() {return new File(context.getFilesDir(),"ios-supabase-session.bin");}
    private SecretKey key() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
        SecretKey existing=(SecretKey)store.getKey(KEY_ALIAS,null);if(existing!=null)return existing;
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    private void saveSession() throws Exception {
        JSONObject session=new JSONObject().put("access",accessToken).put("refresh",refreshToken)
            .put("user",userId).put("email",email).put("expires",expiresAt).put("server",baseUrl);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());
        JSONObject sealed=new JSONObject().put("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP))
            .put("data",Base64.encodeToString(cipher.doFinal(session.toString().getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP));
        AtomicFile file=new AtomicFile(sessionFile());FileOutputStream out=file.startWrite();
        try{out.write(sealed.toString().getBytes(StandardCharsets.UTF_8));file.finishWrite(out);}
        catch(Exception error){file.failWrite(out);throw error;}
    }
    private void restoreSession() {
        if(!sessionFile().exists())return;
        try(InputStream in=new java.io.FileInputStream(sessionFile())) {
            JSONObject sealed=new JSONObject(AppData.read(in));
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(sealed.getString("iv"),Base64.NO_WRAP)));
            JSONObject session=new JSONObject(new String(cipher.doFinal(Base64.decode(sealed.getString("data"),Base64.NO_WRAP)),StandardCharsets.UTF_8));
            if (!baseUrl.equals(session.optString("server"))) {clearSession();return;}
            accessToken=session.optString("access");refreshToken=session.optString("refresh");
            userId=session.optString("user");email=session.optString("email");expiresAt=session.optLong("expires");
        } catch(Exception ignored){clearSession();}
    }
    private void clearSession() {
        accessToken="";refreshToken="";userId="";email="";expiresAt=0;profile=null;
        sessionFile().delete();
    }
}

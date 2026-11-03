package org.chargajoe.chajajwo;
import android.content.Context;
import android.security.keystore.*;
import android.util.*;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
/** Device-keystore encryption for sessions and pending PKCE verifiers. */
final class SessionVault {
 private final Context context;SessionVault(Context c){context=c.getApplicationContext();}
 private File file(String name){return new File(context.getFilesDir(),name);}
 private SecretKey key()throws Exception{
  KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);SecretKey old=(SecretKey)store.getKey("chajajwo_supabase_session",null);if(old!=null)return old;
  KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder("chajajwo_supabase_session",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());return g.generateKey();
 }
 void save(String name,JSONObject payload)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
  JSONObject sealed=new JSONObject().put("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).put("data",Base64.encodeToString(c.doFinal(payload.toString().getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP));
  AtomicFile f=new AtomicFile(file(name));FileOutputStream out=f.startWrite();try{out.write(sealed.toString().getBytes(StandardCharsets.UTF_8));f.finishWrite(out);}catch(Exception e){f.failWrite(out);throw e;}
 }
 JSONObject read(String name){
  if(!file(name).exists())return null;
  try(InputStream in=new AtomicFile(file(name)).openRead()){
   JSONObject s=new JSONObject(AppData.read(in));Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(s.getString("iv"),Base64.NO_WRAP)));
   return new JSONObject(new String(c.doFinal(Base64.decode(s.getString("data"),Base64.NO_WRAP)),StandardCharsets.UTF_8));
  }catch(Exception ignored){clear(name);return null;}
 }
 void clear(String name){new AtomicFile(file(name)).delete();}
}

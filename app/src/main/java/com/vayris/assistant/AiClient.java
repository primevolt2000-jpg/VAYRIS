package com.vayris.assistant;
import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

public final class AiClient {
 private static final String PREFS="vayris_secure",TOKEN="hf_token",ALIAS="vayris_hf_key";
 private static final String MODEL="deepseek-ai/DeepSeek-V4.1-Flash:cheapest";
 public interface Callback{void done(String answer,String error);}
 private static SecretKey key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return ((KeyStore.SecretKeyEntry)ks.getEntry(ALIAS,null)).getSecretKey();
  KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  kg.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
  return kg.generateKey();
 }
 public static void saveToken(Context c,String token)throws Exception{
  Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.ENCRYPT_MODE,key());
  byte[] data=x.doFinal(token.trim().getBytes(StandardCharsets.UTF_8));
  String value=Base64.encodeToString(x.getIV(),Base64.NO_WRAP)+"."+Base64.encodeToString(data,Base64.NO_WRAP);
  c.getSharedPreferences(PREFS,0).edit().putString(TOKEN,value).apply();
 }
 public static String getToken(Context c){
  try{String v=c.getSharedPreferences(PREFS,0).getString(TOKEN,null);if(v==null)return null;String[] p=v.split("\\.",2);if(p.length!=2)return null;
   Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(p[0],Base64.NO_WRAP)));
   return new String(x.doFinal(Base64.decode(p[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);
  }catch(Exception e){return null;}
 }
 public static void clearToken(Context c){c.getSharedPreferences(PREFS,0).edit().remove(TOKEN).apply();}
 public static void send(Context c,JSONArray history,String mode,Callback cb){
  String token=getToken(c);if(token==null||token.isEmpty()){cb.done(null,"Add a Hugging Face token in AI Settings.");return;}
  new Thread(()->{HttpURLConnection h=null;try{
   h=(HttpURLConnection)new URL("https://router.huggingface.co/v1/chat/completions").openConnection();
   h.setRequestMethod("POST");h.setConnectTimeout(20000);h.setReadTimeout(60000);h.setDoOutput(true);
   h.setRequestProperty("Authorization","Bearer "+token);h.setRequestProperty("Content-Type","application/json; charset=utf-8");
   JSONObject body=new JSONObject();body.put("model",MODEL);body.put("stream",false);body.put("max_tokens",650);body.put("temperature",0.7);
   String modeInstruction="";if("STUDY".equals(mode))modeInstruction=" Study mode: teach step by step, check understanding, use examples and short quizzes; do not simply dump answers when learning is the goal.";
   if("DEVELOPER".equals(mode))modeInstruction=" Developer mode: act as a careful software engineer. Explain assumptions, provide runnable code when requested, identify risks and debugging steps.";
   if("FOCUS".equals(mode))modeInstruction=" Focus mode: be concise, help choose one next action, break work into small achievable steps, avoid overwhelming lists.";
   JSONArray msgs=new JSONArray();JSONObject sys=new JSONObject();sys.put("role","system");sys.put("content","You are VAYRIS, a clever personal AI with Tony Stark-inspired confidence, wit and light humor. Speak naturally in the user's language, especially Egyptian Arabic when they use Arabic. Be conversational, retain context from recent messages, ask concise clarifying questions, and never claim an action was completed unless confirmed. Ask permission before consequential actions."+modeInstruction);
   msgs.put(sys);for(int i=Math.max(0,history.length()-16);i<history.length();i++)msgs.put(history.getJSONObject(i));body.put("messages",msgs);
   try(OutputStream o=h.getOutputStream()){o.write(body.toString().getBytes(StandardCharsets.UTF_8));}
   int code=h.getResponseCode();InputStream in=code>=200&&code<300?h.getInputStream():h.getErrorStream();String raw=read(in);
   if(code<200||code>=300)throw new IOException("AI service HTTP "+code+": "+raw);
   String answer=new JSONObject(raw).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content","");
   if(answer.trim().isEmpty())throw new IOException("The AI returned an empty response.");cb.done(answer.trim(),null);
  }catch(Exception e){cb.done(null,e.getMessage()==null?"Connection failed.":e.getMessage());}finally{if(h!=null)h.disconnect();}}).start();
 }
 private static String read(InputStream in)throws Exception{if(in==null)return "";ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)o.write(b,0,n);return o.toString("UTF-8");}
}
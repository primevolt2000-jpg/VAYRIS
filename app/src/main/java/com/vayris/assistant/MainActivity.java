package com.vayris.assistant;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.net.URLEncoder;
import java.util.*;

public class MainActivity extends Activity {
 LinearLayout root,messages,modeBar;EditText input;ScrollView scroll;TextView status,modeStatus;JSONArray history=new JSONArray();TextToSpeech tts;boolean busy=false;
 final int REQ=7;int cyan=Color.rgb(0,205,255);SharedPreferences prefs;String activeMode="TONY";
 final String[] modes={"TONY","INTERNET","STUDY","DEVELOPER","FOCUS"};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(3,8,17));getWindow().setNavigationBarColor(Color.BLACK);prefs=getSharedPreferences("vayris_chat",0);loadHistory();activeMode=prefs.getString("mode","TONY");if(!Arrays.asList(modes).contains(activeMode))activeMode="TONY";build();tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS)tts.setLanguage(new Locale("ar"));});if(history.length()==0)addMessage("assistant","Systems online. Finally, someone interesting. What are we building today?");status.setText(AiClient.getToken(this)==null?"AI NOT CONNECTED • SET UP TOKEN":"AI READY • DEEPSEEK FLASH");}
 TextView label(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextColor(c);t.setTextSize(z);t.setPadding(14,10,14,10);return t;}
 void build(){root=new LinearLayout(this);root.setOrientation(1);root.setPadding(16,12,16,10);root.setBackgroundColor(Color.rgb(3,8,17));setContentView(root);
 TextView head=label("◈  V A Y R I S",26,cyan);head.setTypeface(null,Typeface.BOLD);root.addView(head);root.addView(label("PERSONAL AI  •  TONY MODE",11,Color.LTGRAY));status=label("INITIALIZING...",12,Color.GREEN);root.addView(status);
 LinearLayout top=new LinearLayout(this);Button voice=button("VOICE SERVICE"),settings=button("AI SETTINGS");top.addView(voice,new LinearLayout.LayoutParams(0,-2,1));top.addView(settings,new LinearLayout.LayoutParams(0,-2,1));root.addView(top);voice.setOnClickListener(v->requestVoice());settings.setOnClickListener(v->tokenDialog());
 TextView modeTitle=label("OPERATING MODE",10,Color.LTGRAY);root.addView(modeTitle);HorizontalScrollView modeScroll=new HorizontalScrollView(this);modeScroll.setHorizontalScrollBarEnabled(false);modeBar=new LinearLayout(this);modeBar.setOrientation(0);modeScroll.addView(modeBar);root.addView(modeScroll);renderModes();
 modeStatus=label("",10,cyan);root.addView(modeStatus);updateModeStatus();
 scroll=new ScrollView(this);messages=new LinearLayout(this);messages.setOrientation(1);scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 input=new EditText(this);input.setSingleLine(false);input.setMaxLines(4);input.setHint("Talk to VAYRIS...");input.setTextColor(Color.WHITE);input.setHintTextColor(Color.GRAY);root.addView(input);Button send=button("SEND  ➤");root.addView(send);send.setOnClickListener(v->sendMessage());TextView foot=label("HOME       CHAT       MEMORY       SETTINGS",10,Color.GRAY);foot.setGravity(Gravity.CENTER);root.addView(foot);renderHistory();}
 Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(0,75,120)));return b;}
 void renderModes(){modeBar.removeAllViews();for(String m:modes){Button b=button(m);b.setTextSize(10);b.setPadding(8,2,8,2);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(activeMode.equals(m)?Color.rgb(0,125,175):Color.rgb(24,42,58)));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(3,2,3,2);modeBar.addView(b,lp);b.setOnClickListener(v->{activeMode=m;prefs.edit().putString("mode",m).apply();renderModes();updateModeStatus();});}}
 void updateModeStatus(){String desc="TONY • General assistant";if(activeMode.equals("INTERNET"))desc="INTERNET • Opens web search in your browser";if(activeMode.equals("STUDY"))desc="STUDY • Step-by-step explanations and quizzes";if(activeMode.equals("DEVELOPER"))desc="DEVELOPER • Code, debugging and technical help";if(activeMode.equals("FOCUS"))desc="FOCUS • Short plans and distraction-free tasks";modeStatus.setText(desc);}
 void renderHistory(){messages.removeAllViews();for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null)addBubble(o.optString("role"),o.optString("content"));}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
 void addBubble(String role,String content){boolean user="user".equals(role);TextView t=label((user?"YOU":"VAYRIS")+"\n"+content,15,user?Color.WHITE:cyan);t.setBackgroundColor(user?Color.rgb(18,35,50):Color.rgb(7,20,32));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,5,0,5);messages.addView(t,lp);}
 void addMessage(String role,String content){try{JSONObject o=new JSONObject();o.put("role",role);o.put("content",content);history.put(o);while(history.length()>40){JSONArray n=new JSONArray();for(int i=1;i<history.length();i++)n.put(history.get(i));history=n;}saveHistory();addBubble(role,content);scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}catch(Exception ignored){}}
 void saveHistory(){prefs.edit().putString("history",history.toString()).apply();}
 void loadHistory(){try{history=new JSONArray(prefs.getString("history","[]"));}catch(Exception e){history=new JSONArray();}}
 void sendMessage(){if(busy)return;String s=input.getText().toString().trim();if(s.isEmpty())return;input.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);addMessage("user",s);
 if(activeMode.equals("INTERNET")){try{String url="https://www.google.com/search?q="+URLEncoder.encode(s,"UTF-8");Intent browser=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url));startActivity(browser);addMessage("assistant","Web search opened in your browser. Review the results, then return here and paste the useful text; I can summarize and compare it. This mode currently opens external search and does not silently read browser pages.");}catch(Exception e){addMessage("assistant","I couldn't open a browser search on this device.");}return;}
 if(AiClient.getToken(this)==null){addMessage("assistant","I need an AI connection first. Open AI SETTINGS and add your Hugging Face token. Keep it private.");tokenDialog();return;}
 busy=true;status.setText("THINKING • "+activeMode);AiClient.send(this,history,activeMode,(answer,error)->runOnUiThread(()->{busy=false;if(error!=null){status.setText("AI CONNECTION ISSUE");addMessage("assistant","I couldn't reach the AI service: "+error+"\nNo paid fallback will be used.");}else{status.setText("AI READY • "+activeMode);addMessage("assistant",answer);if(tts!=null)tts.speak(answer,TextToSpeech.QUEUE_ADD,null,"vayris_reply");}}));}
 void tokenDialog(){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(18,8,18,0);EditText key=new EditText(this);key.setSingleLine(true);key.setHint("hf_... access token");key.setInputType(129);box.addView(key);String existing=AiClient.getToken(this);if(existing!=null)key.setText(existing);
 new AlertDialog.Builder(this).setTitle("Connect VAYRIS AI").setMessage("Your Hugging Face token is stored encrypted on this phone. Never send it in chat or commit it to GitHub. Free usage is limited; VAYRIS will not enable paid fallback. INTERNET mode opens your browser search separately.").setView(box).setNegativeButton("Cancel",null).setNeutralButton("Remove token",(d,w)->{AiClient.clearToken(this);status.setText("AI NOT CONNECTED");}).setPositiveButton("Save securely",(d,w)->{try{String v=key.getText().toString().trim();if(v.isEmpty())throw new IllegalArgumentException("Token is empty");AiClient.saveToken(this,v);status.setText("AI READY • DEEPSEEK FLASH");Toast.makeText(this,"Token saved securely on this phone.",Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,"Could not save token: "+e.getMessage(),Toast.LENGTH_LONG).show();}}).show();}
 void requestVoice(){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQ);else startVoice();}
 void startVoice(){Intent i=new Intent(this,VoiceService.class);i.setAction("START");if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);Toast.makeText(this,"VAYRIS voice service requested.",Toast.LENGTH_SHORT).show();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoice();}
 @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}
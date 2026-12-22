package com.vayris.assistant;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
 LinearLayout root,messages,modeBar;EditText input;ScrollView scroll;TextView status,modeStatus,telemetry;JSONArray history=new JSONArray();TextToSpeech tts;boolean busy=false,speakNextReply=false;
 final int REQ=7;int cyan=Color.rgb(0,205,255);SharedPreferences prefs;String activeMode="TONY";
 final String[] modes={"TONY","INTERNET","OFFLINE","STUDY","DEVELOPER","FOCUS"};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(3,8,17));getWindow().setNavigationBarColor(Color.BLACK);prefs=getSharedPreferences("vayris_chat",0);loadHistory();activeMode=prefs.getString("mode","TONY");if(!Arrays.asList(modes).contains(activeMode))activeMode="TONY";build();tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS)tts.setLanguage(new Locale("ar"));});if(history.length()==0)addMessage("assistant","Systems online. Finally, someone interesting. What are we building today?");status.setText("LOCAL COMMAND SYSTEM • READY");handleVoiceIntent(getIntent());requestCallPermissions();}
 TextView label(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextColor(c);t.setTextSize(z);t.setPadding(16,13,16,13);return t;}
 void handleVoiceIntent(Intent intent){if(intent==null)return;String command=intent.getStringExtra("voice_command");if(command!=null&&!command.trim().isEmpty()&&input!=null){intent.removeExtra("voice_command");input.setText(command);speakNextReply=true;sendMessage();}}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleVoiceIntent(intent);}
 void build(){
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(16,12,16,10);root.setBackgroundColor(Color.rgb(4,9,19));setContentView(root);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(14,13,12,13);header.setBackground(round(Color.rgb(10,24,40),22));root.addView(header,new LinearLayout.LayoutParams(-1,-2));
  TextView mark=label("V",27,Color.WHITE);mark.setTypeface(null,Typeface.BOLD);mark.setGravity(Gravity.CENTER);mark.setBackground(round(Color.rgb(0,116,158),18));header.addView(mark,new LinearLayout.LayoutParams(52,52));
  LinearLayout names=new LinearLayout(this);names.setOrientation(1);names.setPadding(12,0,0,0);header.addView(names,new LinearLayout.LayoutParams(0,-2,1));
  TextView head=label("VAYRIS",23,Color.WHITE);head.setTypeface(null,Typeface.BOLD);head.setPadding(0,0,0,1);names.addView(head);
  names.addView(label("PERSONAL ASSISTANT SYSTEM",9,Color.rgb(132,169,190)));
  status=label("INITIALIZING SYSTEM...",10,cyan);status.setPadding(0,5,0,0);names.addView(status);
  Button settings=button("⋯");settings.setTextSize(19);header.addView(settings,new LinearLayout.LayoutParams(44,46));settings.setOnClickListener(v->showSystemInfo());

  LinearLayout core=new LinearLayout(this);core.setGravity(Gravity.CENTER_VERTICAL);core.setPadding(15,12,15,12);core.setBackground(round(Color.rgb(8,31,48),20));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,12,0,8);root.addView(core,cp);
  telemetry=label("MEMORY  --     BATTERY  --     NETWORK  --",9,Color.rgb(116,202,225));
  telemetry.setTypeface(Typeface.MONOSPACE);
  telemetry.setPadding(14,10,14,10);
  telemetry.setBackground(round(Color.rgb(6,17,29),13));
  LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(-1,-2);tlp.setMargins(0,0,0,9);root.addView(telemetry,tlp);
  updateTelemetry();
  TextView reactor=label("◉",36,cyan);reactor.setGravity(Gravity.CENTER);reactor.setBackground(round(Color.rgb(7,55,77),40));core.addView(reactor,new LinearLayout.LayoutParams(62,62));
  LinearLayout coreText=new LinearLayout(this);coreText.setOrientation(1);coreText.setPadding(13,0,0,0);core.addView(coreText,new LinearLayout.LayoutParams(0,-2,1));
  TextView coreTitle=label("SYSTEM CORE",11,Color.rgb(129,192,215));coreTitle.setPadding(0,0,0,3);coreText.addView(coreTitle);
  TextView coreState=label("Ready for your command",16,Color.WHITE);coreState.setTypeface(null,Typeface.BOLD);coreState.setPadding(0,0,0,3);coreText.addView(coreState);
  coreText.addView(label("VOICE  •  LOCAL COMMANDS  •  CALL ALERTS",9,Color.rgb(105,150,174)));

  LinearLayout actions=new LinearLayout(this);actions.setPadding(0,3,0,7);root.addView(actions);
  Button voice=button("◉   VOICE");Button reminder=button("＋   REMINDER");
  actions.addView(voice,new LinearLayout.LayoutParams(0,48,1));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,48,1);rp.setMargins(8,0,0,0);actions.addView(reminder,rp);
  voice.setOnClickListener(v->requestVoice());reminder.setOnClickListener(v->reminderDialog());

  LinearLayout modePanel=new LinearLayout(this);modePanel.setGravity(Gravity.CENTER_VERTICAL);modePanel.setPadding(13,9,13,9);modePanel.setBackground(round(Color.rgb(9,20,33),15));root.addView(modePanel,new LinearLayout.LayoutParams(-1,-2));
  TextView modeDot=label("●",12,cyan);modeDot.setPadding(2,0,8,0);modePanel.addView(modeDot);
  modeStatus=label("ACTIVE MODE  •  "+activeMode,10,Color.rgb(178,218,235));modeStatus.setPadding(0,2,0,2);modePanel.addView(modeStatus);
  TextView modeHint=label("Say: VAYRIS, mode...",9,Color.rgb(103,143,165));modeHint.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);modePanel.addView(modeHint,new LinearLayout.LayoutParams(0,-2,1));
  HorizontalScrollView modeScroll=new HorizontalScrollView(this);modeScroll.setHorizontalScrollBarEnabled(false);modeBar=new LinearLayout(this);modeBar.setOrientation(LinearLayout.HORIZONTAL);modeScroll.addView(modeBar);LinearLayout.LayoutParams modeLp=new LinearLayout.LayoutParams(-1,-2);modeLp.setMargins(0,5,0,3);root.addView(modeScroll,modeLp);renderModes();

  TextView chatLabel=label("CONVERSATION",10,Color.rgb(100,155,181));chatLabel.setTypeface(null,Typeface.BOLD);chatLabel.setPadding(4,12,0,4);root.addView(chatLabel);
  scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);messages=new LinearLayout(this);messages.setOrientation(1);messages.setPadding(2,2,2,10);scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

  LinearLayout composer=new LinearLayout(this);composer.setGravity(Gravity.CENTER_VERTICAL);composer.setPadding(10,6,6,6);composer.setBackground(round(Color.rgb(12,27,42),20));LinearLayout.LayoutParams compLp=new LinearLayout.LayoutParams(-1,-2);compLp.setMargins(0,7,0,0);root.addView(composer,compLp);
  input=new EditText(this);input.setSingleLine(false);input.setMaxLines(4);input.setTextColor(Color.WHITE);input.setHintTextColor(Color.rgb(115,145,164));input.setHint("Message VAYRIS...");input.setTextSize(14);input.setBackgroundColor(Color.TRANSPARENT);input.setPadding(10,9,8,9);composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));
  Button send=button("➤");send.setTextSize(18);send.setBackground(round(Color.rgb(0,115,157),16));composer.addView(send,new LinearLayout.LayoutParams(48,48));send.setOnClickListener(v->sendMessage());
  LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);nav.setPadding(0,7,0,0);root.addView(nav,new LinearLayout.LayoutParams(-1,-2));
  String[] navNames={"⌂  HOME","◉  CHAT","▤  MEMORY","⚙  SETTINGS"};
  for(int n=0;n<navNames.length;n++){final int page=n;Button item=button(navNames[n]);item.setTextSize(9);item.setBackground(round(Color.rgb(8,24,38),13));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,42,1);np.setMargins(3,0,3,0);nav.addView(item,np);item.setOnClickListener(v->{if(page==0){scroll.smoothScrollTo(0,0);updateTelemetry();}else if(page==1){input.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(input,InputMethodManager.SHOW_IMPLICIT);}else if(page==2){showMemoryDialog();}else{showSystemInfo();}});}
  renderHistory();
 }
 Button button(String text){Button b=new Button(this);b.setText(text);b.setTextColor(Color.WHITE);b.setTextSize(12);b.setAllCaps(false);b.setBackground(round(Color.rgb(0,92,130),16));return b;}
 android.graphics.drawable.GradientDrawable round(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
 void updateTelemetry(){try{
  ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
  long used=(mi.totalMem-mi.availMem)/1024/1024;long total=mi.totalMem/1024/1024;
  Intent battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=battery==null?-1:battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1);
  android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
  boolean online=cm!=null&&cm.getActiveNetworkInfo()!=null&&cm.getActiveNetworkInfo().isConnected();
  telemetry.setText("RAM  "+used+"/"+total+" MB     BATTERY  "+(level<0?"--":level+"%")+"     LINK  "+(online?"ONLINE":"OFFLINE"));
 }catch(Exception e){if(telemetry!=null)telemetry.setText("SYSTEM CORE  •  READY");}}
 @Override protected void onResume(){super.onResume();if(telemetry!=null)updateTelemetry();}
 void renderModes(){modeBar.removeAllViews();for(String m:modes){Button b=button(m);b.setTextSize(10);b.setPadding(8,2,8,2);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(activeMode.equals(m)?Color.rgb(0,125,175):Color.rgb(24,42,58)));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(3,2,3,2);modeBar.addView(b,lp);b.setOnClickListener(v->{activeMode=m;prefs.edit().putString("mode",m).apply();renderModes();updateModeStatus();});}}
 void updateModeStatus(){modeStatus.setText("MODE  •  "+activeMode+"     |     Say: فايرس وضع المطور");}
 boolean switchModeCommand(String raw){
  String q=raw.toLowerCase(Locale.ROOT).replace("أ","ا").replace("إ","ا").replace("آ","ا").replace("ة","ه").trim();
  if(!q.startsWith("فايرس")&&!q.startsWith("vayris")&&!q.startsWith("وضع ")&&!q.startsWith("مود "))return false;
  if(!(q.contains("وضع")||q.contains("مود")||q.contains("mode")))return false;
  String m=null;
  if(q.contains("توني")||q.contains("tony")||q.contains("عام"))m="TONY";
  else if(q.contains("انترنت")||q.contains("internet")||q.contains("ويب"))m="INTERNET";
  else if(q.contains("اوفلاين")||q.contains("offline")||q.contains("بدون انترنت"))m="OFFLINE";
  else if(q.contains("دراسه")||q.contains("study"))m="STUDY";
  else if(q.contains("مطور")||q.contains("developer")||q.contains("برمجه"))m="DEVELOPER";
  else if(q.contains("تركيز")||q.contains("focus"))m="FOCUS";
  if(m==null){addMessage("assistant","حدد الوضع: توني، إنترنت، أوفلاين، دراسة، مطور، أو تركيز.");return true;}
  activeMode=m;prefs.edit().putString("mode",m).apply();updateModeStatus();addMessage("assistant","تم تفعيل وضع "+m+".");return true;
 }
 void renderHistory(){messages.removeAllViews();for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null)addBubble(o.optString("role"),o.optString("content"));}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
 void addBubble(String role,String content){boolean user="user".equals(role);TextView t=label((user?"YOU":"VAYRIS")+"\n"+content,15,user?Color.WHITE:cyan);t.setBackground(round(user?Color.rgb(18,35,50):Color.rgb(7,20,32),18));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,5,0,5);messages.addView(t,lp);}
 void addMessage(String role,String content){try{JSONObject o=new JSONObject();o.put("role",role);o.put("content",content);history.put(o);while(history.length()>40){JSONArray n=new JSONArray();for(int i=1;i<history.length();i++)n.put(history.get(i));history=n;}saveHistory();addBubble(role,content);if("assistant".equals(role)&&speakNextReply){speakNextReply=false;if(tts!=null)tts.speak(content,TextToSpeech.QUEUE_FLUSH,null,"vayris_voice_reply");}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}catch(Exception ignored){}}
 void saveHistory(){prefs.edit().putString("history",history.toString()).apply();}
 void loadHistory(){try{history=new JSONArray(prefs.getString("history","[]"));}catch(Exception e){history=new JSONArray();}}
 void sendMessage(){if(busy)return;String s=input.getText().toString().trim();if(s.isEmpty())return;input.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);addMessage("user",s);if(switchModeCommand(s))return;String q=s.toLowerCase(Locale.ROOT).trim();
  if(q.equals("مساعدة")||q.equals("help")||q.contains("الأوامر")||q.contains("الاوامر")){addMessage("assistant",offlineReply("help"));return;}
  if(activeMode.equals("INTERNET")&&(q.startsWith("ابحث ")||q.startsWith("search ")||q.startsWith("دور على "))){openWebSearch(s.replaceFirst("(?i)^(ابحث|search|دور على)\\s*",""));return;}
  if(q.contains("افتح واتساب")||q.contains("شغل واتساب")){launchApp("com.whatsapp","واتساب");return;}
  if(q.contains("افتح يوتيوب")||q.contains("شغل يوتيوب")){launchApp("com.google.android.youtube","يوتيوب");return;}
  if(q.contains("افتح الخرائط")||q.contains("افتح خرائط")){launchApp("com.google.android.apps.maps","الخرائط");return;}
  if(q.contains("افتح المتصفح")||q.contains("افتح كروم")){launchApp("com.android.chrome","المتصفح");return;}
  if(q.contains("افتح الاعدادات")){try{startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));addMessage("assistant","فتحت إعدادات الجهاز.");}catch(Exception e){addMessage("assistant","تعذر فتح إعدادات الجهاز.");}return;}
  if(q.contains("افتح الكاميرا")||q.contains("شغل الكاميرا")){try{startActivity(new Intent("android.media.action.IMAGE_CAPTURE"));addMessage("assistant","فتحت الكاميرا.");}catch(Exception e){addMessage("assistant","تعذر فتح الكاميرا.");}return;}
  if(q.contains("افتح الرسائل")||q.contains("افتح المسجات")){try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING));addMessage("assistant","فتحت الرسائل.");}catch(Exception e){addMessage("assistant","تعذر فتح تطبيق الرسائل.");}return;}
  if(q.contains("افتح الهاتف")||q.contains("افتح الاتصال")){try{startActivity(new Intent(Intent.ACTION_DIAL));addMessage("assistant","فتحت تطبيق الهاتف.");}catch(Exception e){addMessage("assistant","تعذر فتح تطبيق الهاتف.");}return;}
  if(q.contains("شغل اعلان المكالمات")||q.contains("فعل اعلان المكالمات")||q.contains("enable caller announcements")){prefs.edit().putBoolean("announce_calls",true).apply();addMessage("assistant","تم تشغيل إعلان المكالمات. تأكد من منح صلاحيات الهاتف وجهات الاتصال.");return;}
  if(q.contains("اقفل اعلان المكالمات")||q.contains("وقف اعلان المكالمات")||q.contains("disable caller announcements")){prefs.edit().putBoolean("announce_calls",false).apply();addMessage("assistant","تم إيقاف إعلان المكالمات.");return;}
  if(q.contains("الوقت")||q.contains("الساعه")||q.contains("التاريخ")||q.contains("النهارده")||q.contains("date")||q.contains("time")||q.contains("السلام عليكم")||q.equals("مرحبا")||q.equals("ازيك")||q.contains("شكرا")||q.contains("thanks")){addMessage("assistant",offlineReply(s));return;}
  if(activeMode.equals("INTERNET")){openWebSearch(s);return;}
  addMessage("assistant","الأمر وصل. أنا أنفذ الأوامر المحلية بدون AI. اكتب «مساعدة» لعرض الأوامر المتاحة.");}
void launchApp(String pkg,String name){try{Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i==null){addMessage("assistant","تطبيق "+name+" مش مثبت على الجهاز.");return;}startActivity(i);addMessage("assistant","تم فتح "+name+".");}catch(Exception e){addMessage("assistant","تعذر فتح "+name+".");}}
void showMemoryDialog(){StringBuilder out=new StringBuilder();for(int i=Math.max(0,history.length()-20);i<history.length();i++){JSONObject item=history.optJSONObject(i);if(item!=null)out.append(item.optString("role").equals("user")?"YOU: ":"VAYRIS: ").append(item.optString("content")).append("\\n\\n");}if(out.length()==0)out.append("No saved conversation yet.");new AlertDialog.Builder(this).setTitle("VAYRIS MEMORY • RECENT CHAT").setMessage(out.toString()).setPositiveButton("CLOSE",null).show();}
void showSystemInfo(){boolean enabled=prefs.getBoolean("announce_calls",true);boolean permissionOk=checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission("android.permission.READ_CALL_LOG")==PackageManager.PERMISSION_GRANTED;String info="LOCAL COMMAND ENGINE  •  ACTIVE\\nAI TOKEN  •  NOT REQUIRED\\nCALL ANNOUNCEMENTS  •  "+(enabled?"ON":"OFF")+(enabled&&!permissionOk?" • PERMISSIONS NEEDED":"")+"\\nINTERNET SEARCH  •  OPENS YOUR BROWSER";new AlertDialog.Builder(this).setTitle("VAYRIS SYSTEM").setMessage(info).setNeutralButton(enabled?"TURN CALL ALERTS OFF":"TURN CALL ALERTS ON",(d,w)->{prefs.edit().putBoolean("announce_calls",!enabled).apply();Toast.makeText(this,"Caller announcements "+(!enabled?"enabled":"disabled")+".",Toast.LENGTH_SHORT).show();}).setNegativeButton("CALL PERMISSIONS",(d,w)->{prefs.edit().putBoolean("call_permission_prompted",false).apply();requestCallPermissions();}).setPositiveButton("CLOSE",null).show();}
void openWebSearch(String query){
  try{Intent i=new Intent(Intent.ACTION_WEB_SEARCH);i.putExtra("query",query);startActivity(i);}
  catch(Exception e){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+URLEncoder.encode(query,"UTF-8"))));}catch(Exception x){addMessage("assistant","تعذر فتح المتصفح. تحقق من وجود متصفح على الجهاز.");return;}}
  addMessage("assistant","فتحت البحث على الويب في المتصفح. نتائج البحث ستظهر خارجه.");
 }
 String offlineReply(String raw){
  String q=raw.toLowerCase(Locale.ROOT).trim();
  if(q.matches(".*(السلام عليكم|ازيك|اهلا|مرحبا|hello|hi).*"))return "وعليكم السلام. VAYRIS جاهز. قل الأمر أو اكتب «مساعدة».";
  if(q.contains("الوقت")||q.contains("الساعه")||q.contains("time"))return "الوقت الآن: "+new java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date());
  if(q.contains("التاريخ")||q.contains("النهارده")||q.contains("date"))return "تاريخ اليوم: "+new java.text.SimpleDateFormat("EEEE، dd MMMM yyyy",new Locale("ar")).format(new Date());
  if(q.contains("الأوضاع")||q.contains("الاوضاع")||q.contains("help")||q.contains("مساعدة"))return "الأوامر: فايرس وضع توني / إنترنت / أوفلاين / دراسة / مطور / تركيز؛ افتح واتساب؛ افتح يوتيوب؛ افتح الخرائط؛ افتح المتصفح؛ افتح الكاميرا؛ افتح الرسائل؛ افتح الهاتف؛ شغل إعلان المكالمات؛ اقفل إعلان المكالمات؛ الوقت؛ التاريخ؛ ابحث عن ... . لا تحتاج الأوامر إلى AI أو توكين.";
  if(q.matches(".*(شكرا|متشكر|thanks).*"))return "العفو. أنا جاهز للأوامر المحلية.";
  return "أنا شغال من غير توكين. الأمر ده مش ضمن الأوامر المحلية المتاحة حاليًا. اكتب «مساعدة» لعرض اللي أقدر أنفذه.";
 }
 void searchWikipedia(String query){
  busy=true;status.setText("SEARCHING • WIKIPEDIA");
  new Thread(()->{
   HttpURLConnection h=null;String result;
   try{
    String url="https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch="+URLEncoder.encode(query,"UTF-8")+"&gsrlimit=5&prop=extracts&exintro=1&explaintext=1&exsentences=3&format=json";
    h=(HttpURLConnection)new URL(url).openConnection();h.setConnectTimeout(12000);h.setReadTimeout(18000);h.setRequestProperty("User-Agent","VAYRIS-Android/0.8.3");
    int code=h.getResponseCode();if(code<200||code>=300)throw new Exception("HTTP "+code);
    java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
    try(java.io.InputStream in=h.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
    JSONObject data=new JSONObject(out.toString("UTF-8"));JSONObject queryObj=data.optJSONObject("query");JSONObject pages=queryObj==null?null:queryObj.optJSONObject("pages");
    if(pages==null||pages.length()==0)result="لم أجد نتائج موسوعية مناسبة. جرّب كلمات بحث أوضح.";
    else{StringBuilder sb=new StringBuilder("نتائج من ويكيبيديا (ليست بحثًا شاملًا لكل الويب):\\n");java.util.Iterator<String> it=pages.keys();int count=0;while(it.hasNext()&&count++<5){JSONObject page=pages.getJSONObject(it.next());sb.append("\\n• ").append(page.optString("title")).append("\\n").append(page.optString("extract","لا يوجد ملخص.")).append("\\n");}result=sb.toString();}
   }catch(Exception e){result="تعذر البحث الآن: "+e.getMessage()+"\\nتحقق من الإنترنت وحاول مرة أخرى.";}
   finally{if(h!=null)h.disconnect();}
   final String answer=result;runOnUiThread(()->{busy=false;status.setText("INTERNET • WIKIPEDIA");addMessage("assistant",answer);});
  }).start();
 }

 void reminderDialog(){
  EditText minutes=new EditText(this);minutes.setSingleLine(true);minutes.setInputType(2);minutes.setHint("Minutes from now (e.g. 15)");
  EditText note=new EditText(this);note.setSingleLine(true);note.setHint("Reminder text");
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(24,8,24,0);box.addView(minutes);box.addView(note);
  new AlertDialog.Builder(this).setTitle("New reminder").setMessage("VAYRIS will notify you on this device.").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Schedule",(d,w)->{
   try{int m=Integer.parseInt(minutes.getText().toString().trim());String message=note.getText().toString().trim();if(m<1||m>10080||message.isEmpty())throw new IllegalArgumentException("Enter 1–10080 minutes and a reminder message.");long when=System.currentTimeMillis()+m*60000L;Intent i=new Intent(this,ReminderReceiver.class);i.putExtra("message",message);int request=(int)(System.currentTimeMillis()&0x7fffffff);PendingIntent pi=PendingIntent.getBroadcast(this,request,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);if(Build.VERSION.SDK_INT>=23)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else am.setExact(AlarmManager.RTC_WAKEUP,when,pi);saveReminderRecord(request,when,message);addMessage("assistant","Reminder scheduled in "+m+" minutes: "+message);Toast.makeText(this,"Reminder scheduled.",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,e.getMessage()==null?"Could not schedule reminder.":e.getMessage(),Toast.LENGTH_LONG).show();}
  }).show();
 }
 void saveReminderRecord(int id,long when,String message){try{JSONArray a=new JSONArray(prefs.getString("scheduled_reminders","[]"));JSONObject o=new JSONObject();o.put("id",id);o.put("when",when);o.put("message",message);a.put(o);prefs.edit().putString("scheduled_reminders",a.toString()).apply();}catch(Exception ignored){}}
 void requestCallPermissions(){if(Build.VERSION.SDK_INT>=23&&!prefs.getBoolean("call_permission_prompted",false)&&(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission("android.permission.READ_CALL_LOG")!=PackageManager.PERMISSION_GRANTED)){new AlertDialog.Builder(this).setTitle("VAYRIS caller announcements").setMessage("VAYRIS needs Phone and Contacts access to identify callers. Android may also require Call Log access to reveal the incoming number; this permission can expose recent call history. Allow only if you want caller identification.").setNegativeButton("Not now",(d,w)->prefs.edit().putBoolean("call_permission_prompted",true).apply()).setPositiveButton("Allow",(d,w)->{prefs.edit().putBoolean("call_permission_prompted",true).apply();requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE,Manifest.permission.READ_CONTACTS,"android.permission.READ_CALL_LOG"},91);}).show();}}
 void requestVoice(){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQ);else startVoice();}
 void startVoice(){Intent i=new Intent(this,VoiceService.class);i.setAction("START");if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);Toast.makeText(this,"VAYRIS voice service requested.",Toast.LENGTH_SHORT).show();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoice();}
 @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}
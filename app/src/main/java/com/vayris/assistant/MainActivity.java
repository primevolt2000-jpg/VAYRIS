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
 LinearLayout root,messages;EditText input;Button voiceControl;ScrollView scroll;TextView status,modeStatus,telemetry;JSONArray history=new JSONArray();TextToSpeech tts;boolean busy=false,speakNextReply=false;
 final int REQ=7;int cyan=Color.rgb(0,205,255);SharedPreferences prefs;String activeMode="TONY";
 final String[] modes={"TONY","INTERNET","OFFLINE","STUDY","DEVELOPER","FOCUS"};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(3,8,17));getWindow().setNavigationBarColor(Color.BLACK);prefs=getSharedPreferences("vayris_chat",0);loadHistory();activeMode=prefs.getString("mode","TONY");if(!Arrays.asList(modes).contains(activeMode))activeMode="TONY";build();tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS)tts.setLanguage(new Locale("ar","EG"));});if(history.length()==0)addMessage("assistant","Systems online. Finally, someone interesting. What are we building today?");status.setText("LOCAL COMMAND SYSTEM • READY");handleVoiceIntent(getIntent());requestCallPermissions();}
 TextView label(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextColor(c);t.setTextSize(z);t.setPadding(16,13,16,13);return t;}
 void handleVoiceIntent(Intent intent){if(intent==null)return;String command=intent.getStringExtra("voice_command");if(command!=null&&!command.trim().isEmpty()&&input!=null){intent.removeExtra("voice_command");input.setText(command);speakNextReply=true;sendMessage();}}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleVoiceIntent(intent);}
 void build(){
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(15,12,15,10);root.setBackgroundColor(Color.rgb(3,8,18));setContentView(root);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(13,12,13,12);header.setBackground(round(Color.rgb(9,23,39),22));root.addView(header,new LinearLayout.LayoutParams(-1,-2));
  TextView mark=label("V",26,Color.rgb(220,250,255));mark.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));mark.setGravity(Gravity.CENTER);mark.setBackground(round(Color.rgb(0,105,145),18));header.addView(mark,new LinearLayout.LayoutParams(54,54));
  LinearLayout names=new LinearLayout(this);names.setOrientation(1);names.setPadding(12,0,0,0);header.addView(names,new LinearLayout.LayoutParams(0,-2,1));
  TextView head=label("V A Y R I S",21,Color.WHITE);head.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));head.setPadding(0,0,0,1);names.addView(head);
  names.addView(label("مساعدك الشخصي",9,Color.rgb(107,164,190)));
  status=label("النظام شغّال  •  جاهز",9,Color.rgb(0,220,255));status.setPadding(0,5,0,0);names.addView(status);
  Button settings=button("⋮");settings.setTextSize(20);header.addView(settings,new LinearLayout.LayoutParams(43,46));settings.setOnClickListener(v->showSystemInfo());

  LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setGravity(Gravity.CENTER);hero.setPadding(14,18,14,16);hero.setBackground(round(Color.rgb(7,26,44),25));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.setMargins(0,12,0,9);root.addView(hero,hp);
  TextView core=label("◈",49,Color.rgb(0,220,255));core.setGravity(Gravity.CENTER);core.setBackground(round(Color.rgb(5,55,78),60));hero.addView(core,new LinearLayout.LayoutParams(94,94));
  TextView welcome=label("جاهز أسمعك",20,Color.WHITE);welcome.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));welcome.setGravity(Gravity.CENTER);welcome.setPadding(0,12,0,2);hero.addView(welcome);
  TextView hint=label("قول: افتح واتساب، شغّل الكاميرا، فكرني...",11,Color.rgb(127,177,199));hint.setGravity(Gravity.CENTER);hint.setPadding(0,0,0,8);hero.addView(hint);
  telemetry=label("الذاكرة --     البطارية --     الاتصال --",9,Color.rgb(119,203,224));telemetry.setGravity(Gravity.CENTER);telemetry.setTypeface(Typeface.MONOSPACE);telemetry.setBackground(round(Color.rgb(4,15,28),13));hero.addView(telemetry,new LinearLayout.LayoutParams(-1,-2));updateTelemetry();

  LinearLayout tools=new LinearLayout(this);tools.setGravity(Gravity.CENTER);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.setMargins(0,0,0,8);root.addView(tools,tp);
  voiceControl=button(prefs.getBoolean("voice_active",false)?"◉  وقف الاستماع":"◉  تشغيل الصوت");Button reminder=button("＋  تذكير");tools.addView(voiceControl,new LinearLayout.LayoutParams(0,48,1));LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(0,48,1);rlp.setMargins(8,0,0,0);tools.addView(reminder,rlp);voiceControl.setOnClickListener(v->{if(prefs.getBoolean("voice_active",false)){stopVoice();}else requestVoice();});reminder.setOnClickListener(v->reminderDialog());

  LinearLayout quick=new LinearLayout(this);quick.setOrientation(1);quick.setPadding(12,9,12,9);quick.setBackground(round(Color.rgb(7,17,30),16));root.addView(quick,new LinearLayout.LayoutParams(-1,-2));
  TextView qtitle=label("أوامر سريعة",10,Color.rgb(111,177,201));qtitle.setTypeface(null,Typeface.BOLD);qtitle.setPadding(3,0,0,5);quick.addView(qtitle);
  String[][] shortcuts={{"واتساب","افتح واتساب"},{"يوتيوب","افتح يوتيوب"},{"الكاميرا","افتح الكاميرا"},{"الخرائط","افتح الخرائط"},{"الوقت","الساعة كام"},{"الإعدادات","افتح الإعدادات"}};
  for(int row=0;row<2;row++){LinearLayout line=new LinearLayout(this);quick.addView(line);for(int col=0;col<3;col++){String[] item=shortcuts[row*3+col];Button b=button(item[0]);b.setTextSize(10);b.setBackground(round(Color.rgb(13,38,55),12));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,39,1);bp.setMargins(3,3,3,3);line.addView(b,bp);b.setOnClickListener(v->{input.setText(item[1]);sendMessage();});}}

  TextView chatLabel=label("المحادثة",11,Color.rgb(110,169,193));chatLabel.setTypeface(null,Typeface.BOLD);chatLabel.setPadding(4,12,0,4);root.addView(chatLabel);
  scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);messages=new LinearLayout(this);messages.setOrientation(1);messages.setPadding(2,2,2,10);scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout composer=new LinearLayout(this);composer.setGravity(Gravity.CENTER_VERTICAL);composer.setPadding(10,6,6,6);composer.setBackground(round(Color.rgb(11,27,43),20));LinearLayout.LayoutParams compLp=new LinearLayout.LayoutParams(-1,-2);compLp.setMargins(0,7,0,0);root.addView(composer,compLp);
  input=new EditText(this);input.setSingleLine(false);input.setMaxLines(4);input.setTextColor(Color.WHITE);input.setHintTextColor(Color.rgb(115,145,164));input.setHint("اكتب أمرك هنا...");input.setTextSize(14);input.setBackgroundColor(Color.TRANSPARENT);input.setPadding(10,9,8,9);composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));
  Button send=button("➤");send.setTextSize(18);send.setBackground(round(Color.rgb(0,128,174),16));composer.addView(send,new LinearLayout.LayoutParams(48,48));send.setOnClickListener(v->sendMessage());
  LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);nav.setPadding(0,7,0,0);root.addView(nav,new LinearLayout.LayoutParams(-1,-2));
  String[] navNames={"⌂  الرئيسية","◉  المحادثة","▤  السجل","⚙  الإعدادات"};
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
  telemetry.setText("الرام  "+used+"/"+total+" ميجا     البطارية  "+(level<0?"--":level+"%")+"     الشبكة  "+(online?"متصل":"فاصل"));
 }catch(Exception e){if(telemetry!=null)telemetry.setText("SYSTEM CORE  •  READY");}}
 @Override protected void onResume(){super.onResume();if(telemetry!=null)updateTelemetry();}
 String modeArabic(){if(activeMode.equals("TONY"))return "عام";if(activeMode.equals("INTERNET"))return "إنترنت";if(activeMode.equals("OFFLINE"))return "من غير إنترنت";if(activeMode.equals("STUDY"))return "دراسة";if(activeMode.equals("DEVELOPER"))return "مطور";if(activeMode.equals("FOCUS"))return "تركيز";return activeMode;}
 void updateModeStatus(){if(status!=null)status.setText("النظام شغّال  •  وضع "+modeArabic());}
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
  if(m==null){addMessage("assistant","تقصد وضع عام، إنترنت، من غير إنترنت، دراسة، مطور، ولا تركيز؟");return true;}
  activeMode=m;prefs.edit().putString("mode",m).apply();updateModeStatus();addMessage("assistant","تمام، فعلت وضع "+modeArabic()+".");return true;
 }
 void renderHistory(){messages.removeAllViews();for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null)addBubble(o.optString("role"),o.optString("content"));}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
 void addBubble(String role,String content){boolean user="user".equals(role);TextView t=label((user?"إنت":"فايرس")+"\n"+content,15,user?Color.WHITE:cyan);t.setBackground(round(user?Color.rgb(18,35,50):Color.rgb(7,20,32),18));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,5,0,5);messages.addView(t,lp);}
 void addMessage(String role,String content){try{JSONObject o=new JSONObject();o.put("role",role);o.put("content",content);history.put(o);while(history.length()>40){JSONArray n=new JSONArray();for(int i=1;i<history.length();i++)n.put(history.get(i));history=n;}saveHistory();addBubble(role,content);if("assistant".equals(role)&&speakNextReply){speakNextReply=false;if(tts!=null)tts.speak(content,TextToSpeech.QUEUE_FLUSH,null,"vayris_voice_reply");}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}catch(Exception ignored){}}
 void saveHistory(){prefs.edit().putString("history",history.toString()).apply();}
 void loadHistory(){try{history=new JSONArray(prefs.getString("history","[]"));}catch(Exception e){history=new JSONArray();}}
 void sendMessage(){if(busy)return;String s=input.getText().toString().trim();if(s.isEmpty())return;input.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);addMessage("user",s);if(switchModeCommand(s))return;String q=normalizeArabic(s);
  if(q.equals("مساعده")||q.equals("help")||q.contains("الاوامر")||q.contains("تقدر تعمل ايه")){addMessage("assistant",offlineReply("help"));return;}
  if(q.contains("وقف الاستماع")||q.contains("اقفل الصوت")||q.contains("اسكت يا فايرس")||q.contains("بطل تسمع")){stopVoice();addMessage("assistant","تمام، وقفت الاستماع الصوتي.");return;}
  if(q.contains("ابدأ الاستماع")||q.contains("شغل الصوت")||q.contains("اسمعني")||q.contains("ابدأ يا فايرس")){requestVoice();addMessage("assistant","شغّلت خدمة الاستماع.");return;}
  if(q.contains("شغل اعلان المكالمات")||q.contains("فعل اعلان المكالمات")){prefs.edit().putBoolean("announce_calls",true).apply();addMessage("assistant","إعلان المكالمات اتشغّل. اتأكد إنك مدي صلاحيات الهاتف وجهات الاتصال.");return;}
  if(q.contains("اقفل اعلان المكالمات")||q.contains("وقف اعلان المكالمات")){prefs.edit().putBoolean("announce_calls",false).apply();addMessage("assistant","إعلان المكالمات اتقفل.");return;}
  if(q.contains("افتح الاعدادات")||q.equals("الاعدادات")){try{startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));addMessage("assistant","فتحت إعدادات الموبايل.");}catch(Exception e){addMessage("assistant","مش قادر أفتح الإعدادات دلوقتي.");}return;}
  if(q.contains("افتح الواي فاي")||q.contains("اعدادات الواي فاي")){try{startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS));addMessage("assistant","فتحت إعدادات الواي فاي.");}catch(Exception e){addMessage("assistant","مش قادر أفتح إعدادات الواي فاي.");}return;}
  if(q.contains("افتح البلوتوث")||q.contains("اعدادات البلوتوث")){try{startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));addMessage("assistant","فتحت إعدادات البلوتوث.");}catch(Exception e){addMessage("assistant","مش قادر أفتح إعدادات البلوتوث.");}return;}
  if(q.contains("افتح الكاميرا")||q.contains("شغل الكاميرا")||q.equals("الكاميرا")){try{startActivity(new Intent("android.media.action.IMAGE_CAPTURE"));addMessage("assistant","الكاميرا اتفتحت.");}catch(Exception e){addMessage("assistant","مش قادر أفتح الكاميرا.");}return;}
  if(q.contains("افتح الرسائل")||q.contains("افتح المسجات")){try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING));addMessage("assistant","فتحت الرسائل.");}catch(Exception e){addMessage("assistant","مش لاقي تطبيق رسائل متاح.");}return;}
  if(q.contains("افتح الهاتف")||q.contains("افتح الاتصال")||q.equals("اتصال")){try{startActivity(new Intent(Intent.ACTION_DIAL));addMessage("assistant","فتحت لوحة الاتصال.");}catch(Exception e){addMessage("assistant","مش قادر أفتح الهاتف.");}return;}
  if(q.contains("افتح جهات الاتصال")||q.contains("افتح الاسماء")){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("content://contacts/people/")));addMessage("assistant","فتحت جهات الاتصال.");}catch(Exception e){addMessage("assistant","مش قادر أفتح جهات الاتصال.");}return;}
  if(q.contains("افتح المنبه")||q.contains("اضبط منبه")){try{startActivity(new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS));addMessage("assistant","فتحت المنبه.");}catch(Exception e){addMessage("assistant","مش لاقي تطبيق منبه.");}return;}
  if(q.contains("افتح الحاسبه")||q.contains("افتح الاله الحاسبه")){if(!openNamedApp("حاسبة")&&!openNamedApp("calculator"))addMessage("assistant","مش لاقي تطبيق حاسبة متثبت على الموبايل.");return;}
  if(q.contains("الوقت")||q.contains("الساعه كام")||q.equals("الساعه")||q.contains("التاريخ")||q.contains("النهارده")){addMessage("assistant",offlineReply(s));return;}
  if(q.contains("السلام عليكم")||q.equals("ازيك")||q.equals("عامل ايه")||q.equals("صباح الخير")||q.equals("مساء الخير")||q.contains("شكرا")){addMessage("assistant",offlineReply(s));return;}
  if(q.startsWith("ابحث عن ")||q.startsWith("دورلي على ")||q.startsWith("دور على ")||q.startsWith("ابحث ")){String term=s.replaceFirst("(?i)^(ابحث عن|ابحث|دورلي على|دور على)\\s*","").trim();if(!term.isEmpty()){openWebSearch(term);return;}}
  if(isNegativeLaunch(q)){addMessage("assistant","تمام، مش هفتح أي تطبيق.");return;}
  if(isLaunchRequest(q)){
   String name=q;
   String[] prefixes={"ممكن تفتحلي ","ممكن تفتح ","ممكن تشغل ","افتحلي ","افتح ","شغللي ","شغلي ","شغل ","روح على ","روح ","ادخل على ","ادخل ","هاتلي ","هات ","عايز افتح ","عاوز افتح ","نفسي افتح ","عايز اشغل ","عاوز اشغل "};
   for(String prefix:prefixes){if(name.startsWith(prefix)){name=name.substring(prefix.length()).trim();break;}}
   if(name.startsWith("تطبيق "))name=name.substring(7).trim();
   if(name.isEmpty()){addMessage("assistant","عايز تفتح أنهي تطبيق؟");return;}
   if(!openNamedApp(name))addMessage("assistant","مش لاقي تطبيق باسم "+name+" عندك. اتأكد إنه متثبت أو قول اسمه زي ما ظاهر في الموبايل.");
   return;
  }
  if(activeMode.equals("INTERNET")){openWebSearch(s);return;}
  addMessage("assistant","مش واضح لي قصدك من الأمر ده. ممكن تقول اسم التطبيق أو توصف اللي عايزني أعمله؟");
 }
 String normalizeArabic(String s){return s.toLowerCase(Locale.ROOT).replace("أ","ا").replace("إ","ا").replace("آ","ا").replace("ة","ه").replace("ى","ي").replaceAll("[ًٌٍَُِّْـ]","").replaceAll("[^\\p{L}\\p{N} ]"," ").replaceAll("\\s+"," ").trim();}
 boolean isLaunchRequest(String q){String[] p={"ممكن تفتحلي ","ممكن تفتح ","ممكن تشغل ","افتحلي ","افتح ","شغللي ","شغلي ","شغل ","روح على ","روح ","ادخل على ","ادخل ","هاتلي ","هات ","عايز افتح ","عاوز افتح ","نفسي افتح ","عايز اشغل ","عاوز اشغل "};for(String x:p)if(q.startsWith(x))return true;return false;}
 boolean isNegativeLaunch(String q){return q.startsWith("متفتحش ")||q.startsWith("ما تفتحش ")||q.startsWith("ماتفتحش ")||q.startsWith("متشغلش ")||q.startsWith("ما تشغلش ")||q.startsWith("ماتشغلش ")||q.startsWith("مش عايز افتح ")||q.startsWith("مش عاوز افتح ");}
 boolean openNamedApp(String requested){String target=normalizeArabic(requested);String[][] aliases={{"واتساب","com.whatsapp"},{"واتس","com.whatsapp"},{"واتس اب","com.whatsapp"},{"الواتس","com.whatsapp"},{"واتساب بيزنس","com.whatsapp.w4b"},{"يوتيوب","com.google.android.youtube"},{"خرائط","com.google.android.apps.maps"},{"جوجل مابس","com.google.android.apps.maps"},{"كروم","com.android.chrome"},{"جوجل كروم","com.android.chrome"},{"تيليجرام","org.telegram.messenger"},{"تلجرام","org.telegram.messenger"},{"انستجرام","com.instagram.android"},{"انستغرام","com.instagram.android"},{"انستا","com.instagram.android"},{"فيسبوك","com.facebook.katana"},{"فيس","com.facebook.katana"},{"تيك توك","com.zhiliaoapp.musically"},{"سبوتيفاي","com.spotify.music"},{"جيميل","com.google.android.gm"},{"صور جوجل","com.google.android.apps.photos"},{"جوجل فوتوز","com.google.android.apps.photos"}};for(String[] item:aliases){if(target.equals(normalizeArabic(item[0]))){Intent launch=getPackageManager().getLaunchIntentForPackage(item[1]);if(launch!=null){try{startActivity(launch);addMessage("assistant","تمام، فتحت "+item[0]+".");return true;}catch(Exception ignored){}}}}
  try{Intent query=new Intent(Intent.ACTION_MAIN,null);query.addCategory(Intent.CATEGORY_LAUNCHER);for(android.content.pm.ResolveInfo ri:getPackageManager().queryIntentActivities(query,0)){String name=normalizeArabic(ri.loadLabel(getPackageManager()).toString());if(name.equals(target)||name.startsWith(target+" ")){Intent launch=new Intent(Intent.ACTION_MAIN);launch.addCategory(Intent.CATEGORY_LAUNCHER);launch.setClassName(ri.activityInfo.packageName,ri.activityInfo.name);launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(launch);addMessage("assistant","تمام، فتحت "+ri.loadLabel(getPackageManager())+".");return true;}}}catch(Exception ignored){}return false;}
void launchApp(String pkg,String name){try{Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i==null){addMessage("assistant","تطبيق "+name+" مش مثبت على الجهاز.");return;}startActivity(i);addMessage("assistant","تم فتح "+name+".");}catch(Exception e){addMessage("assistant","تعذر فتح "+name+".");}}
void showMemoryDialog(){StringBuilder out=new StringBuilder();for(int i=Math.max(0,history.length()-20);i<history.length();i++){JSONObject item=history.optJSONObject(i);if(item!=null)out.append(item.optString("role").equals("user")?"إنت: ":"فايرس: ").append(item.optString("content")).append("\\n\\n");}if(out.length()==0)out.append("لسه مفيش محادثات محفوظة.");new AlertDialog.Builder(this).setTitle("سجل المحادثة").setMessage(out.toString()).setPositiveButton("قفل",null).show();}
void showSystemInfo(){boolean enabled=prefs.getBoolean("announce_calls",true);boolean permissionOk=checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission("android.permission.READ_CALL_LOG")==PackageManager.PERMISSION_GRANTED;String info="الأوامر المحلية  •  شغّالة\\nتوكين ذكاء اصطناعي  •  مش مطلوب\\nإعلان المكالمات  •  "+(enabled?"شغّال":"مقفول")+(enabled&&!permissionOk?" • محتاج صلاحيات":"")+"\\nالبحث  •  بيفتح المتصفح";new AlertDialog.Builder(this).setTitle("إعدادات فايرس").setMessage(info).setNeutralButton(enabled?"اقفل إعلان المكالمات":"شغّل إعلان المكالمات",(d,w)->{prefs.edit().putBoolean("announce_calls",!enabled).apply();Toast.makeText(this,!enabled?"إعلان المكالمات اتشغّل.":"إعلان المكالمات اتقفل.",Toast.LENGTH_SHORT).show();}).setNegativeButton("صلاحيات المكالمات",(d,w)->{prefs.edit().putBoolean("call_permission_prompted",false).apply();requestCallPermissions();}).setPositiveButton("قفل",null).show();}
void openWebSearch(String query){
  try{Intent i=new Intent(Intent.ACTION_WEB_SEARCH);i.putExtra("query",query);startActivity(i);}
  catch(Exception e){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+URLEncoder.encode(query,"UTF-8"))));}catch(Exception x){addMessage("assistant","تعذر فتح المتصفح. تحقق من وجود متصفح على الجهاز.");return;}}
  addMessage("assistant","فتحت البحث على الويب في المتصفح. نتائج البحث ستظهر خارجه.");
 }
 String offlineReply(String raw){
  String q=raw.toLowerCase(Locale.ROOT).trim();
  if(q.matches(".*(السلام عليكم|ازيك|عامل ايه|اهلا|مرحبا|صباح الخير|مساء الخير|hello|hi).*"))return "أهلاً بيك! أنا فايرس، سامعك. قول عايز تعمل إيه.";
  if(q.contains("الوقت")||q.contains("الساعه")||q.contains("time"))return "الساعة دلوقتي "+new java.text.SimpleDateFormat("h:mm a",new Locale("ar","EG")).format(new Date());
  if(q.contains("التاريخ")||q.contains("النهارده")||q.contains("date"))return "النهارده "+new java.text.SimpleDateFormat("EEEE d MMMM",new Locale("ar","EG")).format(new Date());
  if(q.contains("الأوضاع")||q.contains("الاوضاع")||q.contains("help")||q.contains("مساعدة"))return "قول الأمر بطريقتك، زي: افتح واتساب أو يوتيوب أو تيليجرام أو إنستجرام؛ افتح الكاميرا أو الصور أو الخرائط أو الإعدادات أو الواي فاي أو البلوتوث؛ افتح المنبه أو الحاسبة أو الرسائل أو جهات الاتصال؛ الساعة كام؛ النهارده كام؛ شغّل الاستماع؛ وقف الاستماع؛ شغّل إعلان المكالمات؛ اقفل إعلان المكالمات؛ ابحث عن أي حاجة. وتقدر تقول: فايرس وضع دراسة أو وضع تركيز أو وضع إنترنت. الأوامر دي بتشتغل من غير توكين.";
  if(q.matches(".*(شكرا|متشكر|thanks).*"))return "العفو. أنا جاهز للأوامر المحلية.";
  return "أنا فايرس، شغال من غير توكين. مش فاهم طلبك لسه؛ جرّب تقوله بطريقة أبسط أو اذكر اسم التطبيق.";
 }
 void reminderDialog(){
  EditText minutes=new EditText(this);minutes.setSingleLine(true);minutes.setInputType(2);minutes.setHint("بعد كام دقيقة؟ مثال: 15");
  EditText note=new EditText(this);note.setSingleLine(true);note.setHint("اكتب هفكّرك بإيه");
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(24,8,24,0);box.addView(minutes);box.addView(note);
  new AlertDialog.Builder(this).setTitle("تذكير جديد").setMessage("هفكّرك على الموبايل في المعاد.").setView(box).setNegativeButton("إلغاء",null).setPositiveButton("حفظ التذكير",(d,w)->{
   try{int m=Integer.parseInt(minutes.getText().toString().trim());String message=note.getText().toString().trim();if(m<1||m>10080||message.isEmpty())throw new IllegalArgumentException("اكتب عدد الدقايق والسبب.");long when=System.currentTimeMillis()+m*60000L;Intent i=new Intent(this,ReminderReceiver.class);i.putExtra("message",message);int request=(int)(System.currentTimeMillis()&0x7fffffff);PendingIntent pi=PendingIntent.getBroadcast(this,request,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);if(Build.VERSION.SDK_INT>=23)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else am.setExact(AlarmManager.RTC_WAKEUP,when,pi);saveReminderRecord(request,when,message);addMessage("assistant","تمام، هفكّرك بعد "+m+" دقيقة: "+message);Toast.makeText(this,"التذكير اتسجل.",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,e.getMessage()==null?"مقدرتش أسجل التذكير.":e.getMessage(),Toast.LENGTH_LONG).show();}
  }).show();
 }
 void saveReminderRecord(int id,long when,String message){try{JSONArray a=new JSONArray(prefs.getString("scheduled_reminders","[]"));JSONObject o=new JSONObject();o.put("id",id);o.put("when",when);o.put("message",message);a.put(o);prefs.edit().putString("scheduled_reminders",a.toString()).apply();}catch(Exception ignored){}}
 void requestCallPermissions(){if(Build.VERSION.SDK_INT>=23&&!prefs.getBoolean("call_permission_prompted",false)&&(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission("android.permission.READ_CALL_LOG")!=PackageManager.PERMISSION_GRANTED)){new AlertDialog.Builder(this).setTitle("إعلان المكالمات").setMessage("فايرس محتاج صلاحية الهاتف وجهات الاتصال عشان يقولك مين بيتصل. ممكن أندرويد يطلب كمان صلاحية سجل المكالمات عشان يظهر الرقم. وافق بس لو عايز الميزة دي.").setNegativeButton("مش دلوقتي",(d,w)->prefs.edit().putBoolean("call_permission_prompted",true).apply()).setPositiveButton("سماح",(d,w)->{prefs.edit().putBoolean("call_permission_prompted",true).apply();requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE,Manifest.permission.READ_CONTACTS,"android.permission.READ_CALL_LOG"},91);}).show();}}
 void requestVoice(){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQ);else startVoice();}
 void startVoice(){Intent i=new Intent(this,VoiceService.class);i.setAction("START");try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);prefs.edit().putBoolean("voice_active",true).apply();if(voiceControl!=null)voiceControl.setText("◉  وقف الاستماع");Toast.makeText(this,"خدمة الاستماع اشتغلت.",Toast.LENGTH_SHORT).show();}catch(Exception e){prefs.edit().putBoolean("voice_active",false).apply();addMessage("assistant","مش قادر أشغّل الاستماع دلوقتي. افتح صلاحية الميكروفون وجرب تاني.");}}
 void stopVoice(){stopService(new Intent(this,VoiceService.class));prefs.edit().putBoolean("voice_active",false).apply();if(voiceControl!=null)voiceControl.setText("◉  تشغيل الصوت");}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoice();}
 @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}
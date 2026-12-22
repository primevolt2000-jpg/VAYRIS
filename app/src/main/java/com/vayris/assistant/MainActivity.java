package com.vayris.assistant;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.ContactsContract;
import android.telephony.PhoneNumberUtils;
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
 LinearLayout root,messages;EditText input;Button voiceControl;ScrollView scroll;TextView status,modeStatus,telemetry,thinkingView;JSONArray history=new JSONArray();TextToSpeech tts;boolean busy=false,speakNextReply=false;Handler uiHandler=new Handler(Looper.getMainLooper());Runnable thinkingAnim;int thinkingFrame=0;
 final int REQ=7;int cyan=Color.rgb(0,205,255);SharedPreferences prefs;String activeMode="TONY";
 final String[] modes={"TONY","INTERNET","OFFLINE","STUDY","DEVELOPER","FOCUS"};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(33,33,33));getWindow().setNavigationBarColor(Color.rgb(33,33,33));prefs=getSharedPreferences("vayris_chat",0);loadHistory();activeMode=prefs.getString("mode","TONY");if(!Arrays.asList(modes).contains(activeMode))activeMode="TONY";build();tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS)tts.setLanguage(new Locale("ar","EG"));});handleVoiceIntent(getIntent());requestCallPermissions();}
 TextView label(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextColor(c);t.setTextSize(z);t.setPadding(16,13,16,13);return t;}
 void handleVoiceIntent(Intent intent){if(intent==null)return;String command=intent.getStringExtra("voice_command");if(command!=null&&!command.trim().isEmpty()&&input!=null){intent.removeExtra("voice_command");input.setText(command);speakNextReply=true;sendMessage();}}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleVoiceIntent(intent);}
 void build(){
  root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.rgb(10,14,22));setContentView(root);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(18,12,16,12);root.addView(header,new LinearLayout.LayoutParams(-1,68));
  TextView mark=label("V",22,Color.rgb(5,18,29));mark.setGravity(Gravity.CENTER);mark.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));mark.setBackground(round(Color.rgb(0,211,245),18));header.addView(mark,new LinearLayout.LayoutParams(42,42));
  LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding(11,0,0,0);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  TextView title=label("VAYRIS",17,Color.WHITE);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));title.setPadding(0,0,0,1);brand.addView(title);
  status=label("●  "+modeArabic()+"  /  ACTIVE",10,Color.rgb(0,211,225));status.setPadding(0,0,0,0);brand.addView(status);
  Button menu=button("⚙");menu.setTextSize(18);menu.setBackground(round(Color.rgb(27,39,54),15));header.addView(menu,new LinearLayout.LayoutParams(44,44));menu.setOnClickListener(v->showSystemInfo());
  View line=new View(this);line.setBackgroundColor(Color.rgb(28,43,59));root.addView(line,new LinearLayout.LayoutParams(-1,1));
  scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);messages=new LinearLayout(this);messages.setOrientation(1);messages.setPadding(17,18,17,20);scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(history.length()==0){
   LinearLayout welcome=new LinearLayout(this);welcome.setOrientation(1);welcome.setGravity(Gravity.CENTER);welcome.setPadding(20,0,20,24);messages.addView(welcome,new LinearLayout.LayoutParams(-1,0,1));
   TextView halo=label("V",38,Color.rgb(3,20,31));halo.setGravity(Gravity.CENTER);halo.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));halo.setBackground(round(Color.rgb(0,210,239),32));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(82,82);hp.bottomMargin=22;welcome.addView(halo,hp);
   TextView hello=label("جاهز أبدأ.",25,Color.WHITE);hello.setGravity(Gravity.CENTER);hello.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));hello.setPadding(0,0,0,6);welcome.addView(hello);
   TextView sub=label("اكتب طلبك أو استخدم الأوامر الصوتية",13,Color.rgb(153,170,188));sub.setGravity(Gravity.CENTER);welcome.addView(sub);
   LinearLayout chips=new LinearLayout(this);chips.setGravity(Gravity.CENTER);chips.setPadding(0,22,0,0);welcome.addView(chips);
   String[] suggestions={"افتح تطبيق","اعمل تذكير","الساعة كام"};for(String x:suggestions){Button chip=button(x);chip.setTextSize(11);chip.setBackground(round(Color.rgb(25,39,55),18));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,42);cp.setMargins(4,0,4,0);chips.addView(chip,cp);chip.setOnClickListener(v->{input.setText(x);sendMessage();});}
  }else renderHistory();
  LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(1);wrap.setPadding(13,10,13,9);wrap.setBackgroundColor(Color.rgb(10,14,22));root.addView(wrap,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout composer=new LinearLayout(this);composer.setGravity(Gravity.CENTER_VERTICAL);composer.setPadding(9,7,8,7);composer.setBackground(round(Color.rgb(24,34,48),23));wrap.addView(composer,new LinearLayout.LayoutParams(-1,-2));
  Button add=button("＋");add.setTextSize(21);add.setBackground(round(Color.rgb(37,53,70),18));composer.addView(add,new LinearLayout.LayoutParams(40,42));add.setOnClickListener(v->reminderDialog());
  input=new EditText(this);input.setSingleLine(false);input.setMaxLines(5);input.setTextColor(Color.WHITE);input.setHintTextColor(Color.rgb(130,148,167));input.setHint("اكتب أمرك لفايرس...");input.setTextSize(15);input.setBackgroundColor(Color.TRANSPARENT);input.setPadding(12,10,8,10);input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));
  voiceControl=button("◉");voiceControl.setTextSize(20);voiceControl.setBackground(round(Color.rgb(37,53,70),18));composer.addView(voiceControl,new LinearLayout.LayoutParams(42,42));voiceControl.setOnClickListener(v->{if(prefs.getBoolean("voice_active",false))stopVoice();else requestVoice();});
  Button send=button("↑");send.setTextSize(22);send.setBackground(round(Color.rgb(0,204,238),18));send.setTextColor(Color.rgb(4,16,25));LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(42,42);sl.setMargins(7,0,0,0);composer.addView(send,sl);send.setOnClickListener(v->sendMessage());
  input.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEND){sendMessage();return true;}return false;});
  TextView footer=label("VAYRIS  •  ON-DEVICE CONTROLS",9,Color.rgb(95,117,138));footer.setGravity(Gravity.CENTER);footer.setPadding(0,8,0,0);wrap.addView(footer);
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
 void showThinking(){thinkingFrame=0;thinkingView=label("فايرس بيحلل طلبك",12,Color.rgb(0,211,235));thinkingView.setPadding(14,12,14,12);messages.addView(thinkingView);thinkingAnim=new Runnable(){public void run(){if(thinkingView==null)return;thinkingFrame=(thinkingFrame+1)%4;String dots=thinkingFrame==0?"":thinkingFrame==1?".":thinkingFrame==2?"..":"...";thinkingView.setText("فايرس بيحلل طلبك"+dots);uiHandler.postDelayed(this,280);}};uiHandler.postDelayed(thinkingAnim,120);scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}\n void removeThinking(){if(thinkingAnim!=null)uiHandler.removeCallbacks(thinkingAnim);if(thinkingView!=null){messages.removeView(thinkingView);thinkingView=null;}}\n void renderHistory(){messages.removeAllViews();for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null)addBubble(o.optString("role"),o.optString("content"));}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
 void addBubble(String role,String content){boolean user="user".equals(role);TextView t=label(content,15,Color.rgb(236,236,236));t.setLineSpacing(3,1.0f);t.setPadding(15,12,15,12);t.setBackground(round(user?Color.rgb(48,48,48):Color.TRANSPARENT,20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(user?-2:-1,-2);if(user)lp.gravity=Gravity.RIGHT;lp.setMargins(0,7,0,7);messages.addView(t,lp);}
 void addMessage(String role,String content){try{JSONObject o=new JSONObject();o.put("role",role);o.put("content",content);history.put(o);if(history.length()==1&&messages!=null)messages.removeAllViews();while(history.length()>40){JSONArray n=new JSONArray();for(int i=1;i<history.length();i++)n.put(history.get(i));history=n;}saveHistory();addBubble(role,content);if("assistant".equals(role)&&speakNextReply){speakNextReply=false;if(tts!=null)tts.speak(content,TextToSpeech.QUEUE_FLUSH,null,"vayris_voice_reply");}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}catch(Exception ignored){}}
 void saveHistory(){prefs.edit().putString("history",history.toString()).apply();}
 void loadHistory(){try{history=new JSONArray(prefs.getString("history","[]"));}catch(Exception e){history=new JSONArray();}}
 void sendMessage(){if(busy)return;String pending=input.getText().toString().trim();if(pending.isEmpty())return;input.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);addMessage("user",pending);busy=true;showThinking();uiHandler.postDelayed(()->{removeThinking();processMessage(pending);busy=false;},520);}\n void processMessage(String s){if(s.isEmpty())return;if(switchModeCommand(s))return;String q=normalizeArabic(s);if(q.contains("فعل التحكم بالتطبيقات")||q.contains("اعدادات التحكم بالتطبيقات")){startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));addMessage("assistant","فتحت إعدادات إمكانية الوصول. اختار VAYRIS وفعّل الخدمة.");return;}if(handleAccessibilityCommand(s,q))return;if(handleComposeMessage(s,q))return;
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
  if(q.contains("السلام عليكم")||q.equals("ازيك")||q.equals("عامل ايه")||q.equals("صباح الخير")||q.equals("مساء الخير")||q.contains("شكرا")||q.contains("منور")||q.contains("نورت")||q.contains("اخبارك")||q.equals("ايه الدنيا")||q.equals("وحشتني")||q.contains("محتاج مساعده")||q.contains("انت مين")||q.contains("اسمك ايه")||q.contains("قول نكته")||q.contains("احكيلي")||q.contains("مبسوط")||q.contains("متضايق")){addMessage("assistant",offlineReply(s));return;}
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
 boolean handleAccessibilityCommand(String raw,String q){
  if(q.equals("ارجع")||q.equals("رجوع")||q.equals("ارجع للخلف")){return dispatchAccess("BACK","");}
  if(q.equals("روح للشاشه الرئيسيه")||q.equals("افتح الشاشه الرئيسيه")){return dispatchAccess("HOME","");}
  if(q.contains("اسحب لفوق")||q.contains("مرر لفوق"))return dispatchAccess("UP","");
  if(q.contains("اسحب لتحت")||q.contains("مرر لتحت"))return dispatchAccess("DOWN","");
  java.util.regex.Matcher tap=java.util.regex.Pattern.compile("(?:اضغط على|دوس على|اختار|اختارلي)\\s+(.+)$").matcher(q);
  if(tap.find()){String target=tap.group(1).trim();String t=normalizeArabic(target);if(t.contains("ارسال")||t.contains("حذف")||t.contains("شراء")||t.contains("دفع")||t.contains("نشر")||t.contains("اتصال")){new AlertDialog.Builder(this).setTitle("تأكيد الإجراء").setMessage("هل تريد بالفعل الضغط على «"+target+"» في التطبيق المفتوح؟").setNegativeButton("إلغاء",null).setPositiveButton("تأكيد",(d,w)->dispatchAccess("CLICK",target)).show();return true;}return dispatchAccess("CLICK",target);}
  java.util.regex.Matcher type=java.util.regex.Pattern.compile("(?:اكتب في التطبيق|اكتب في الخانه|اكتب)\\s+(.+)$").matcher(raw);
  if(type.find()&&(q.contains("في التطبيق")||q.contains("في الخانه")))return dispatchAccess("TYPE",type.group(1).trim());
  return false;
 }
 boolean dispatchAccess(String action,String value){
  if(VayrisAccessibilityService.instance==null){new AlertDialog.Builder(this).setTitle("تفعيل التحكم بالتطبيقات").setMessage("فعّل خدمة إمكانية الوصول الخاصة بفايرس من إعدادات أندرويد. الخدمة تستخدم فقط لتنفيذ أوامرك مثل الضغط والكتابة والتنقل داخل الشاشة.").setNegativeButton("لاحقاً",null).setPositiveButton("فتح الإعدادات",(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))).show();return true;}
  boolean ok=VayrisAccessibilityService.instance.execute(action,value);
  addMessage("assistant",ok?"نفذت الأمر على الشاشة الحالية.":"مش قادر أنفذ الأمر ده على الشاشة الحالية. اتأكد إن العنصر ظاهر ومتاح للتحكم.");
  return true;
 }
 boolean handleComposeMessage(String raw,String q){
  if(!(q.contains("واتس")||q.contains("واتساب")||q.contains("رسائل")||q.contains("مسجات")))return false;
  if(!(q.contains("اكتب")||q.contains("ابعت")||q.contains("ابعث")||q.contains("رساله")))return false;
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:اكتب|ابعت|ابعث|بعت)\\s+(?:رسالة\\s+|رساله\\s+)?(.+?)\\s+(?:ل|الى|إلى)\\s+(.+)$").matcher(raw);
  if(!m.find()){addMessage("assistant","اكتب الأمر بالشكل ده: افتح واتساب واكتب رسالة وصلت لك؟ لمحمد.");return true;}
  String body=m.group(1).trim(),contact=m.group(2).trim();
  if(body.isEmpty()||contact.isEmpty()){addMessage("assistant","محتاج نص الرسالة واسم الشخص.");return true;}
  if(checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED){addMessage("assistant","محتاج إذن جهات الاتصال عشان ألاقي "+contact+". فعّل الإذن وكرر الأمر.");requestPermissions(new String[]{Manifest.permission.READ_CONTACTS},92);return true;}
  String number=findContactNumber(contact);if(number==null){addMessage("assistant","مش لاقي رقم باسم "+contact+" في جهات الاتصال. اتأكد من الاسم أو احفظ الرقم الأول.");return true;}
  try{String digits=PhoneNumberUtils.stripSeparators(number).replace("+","");if(digits.startsWith("01")&&digits.length()==11)digits="20"+digits.substring(1);
   if(q.contains("واتس")){String url="https://wa.me/"+digits+"?text="+URLEncoder.encode(body,"UTF-8");Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));i.setPackage("com.whatsapp");startActivity(i);addMessage("assistant","فتحت محادثة "+contact+" على واتساب والرسالة جاهزة. راجعها واضغط إرسال بنفسك.");}
   else{Intent i=new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"+Uri.encode(number)));i.putExtra("sms_body",body);startActivity(i);addMessage("assistant","فتحت رسالة إلى "+contact+" والنص جاهز. راجعه واضغط إرسال بنفسك.");}
  }catch(Exception e){addMessage("assistant","ماقدرتش أفتح المحادثة. اتأكد إن التطبيق متثبت وجرب تاني.");}return true;
 }
 String findContactNumber(String name){android.database.Cursor cur=null;try{cur=getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER,ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},null,null,null);if(cur!=null){String wanted=normalizeArabic(name);while(cur.moveToNext()){String display=cur.getString(1);if(display!=null){String candidate=normalizeArabic(display);if(candidate.equals(wanted)||candidate.contains(wanted)||wanted.contains(candidate))return cur.getString(0);}}}}catch(Exception ignored){}finally{if(cur!=null)cur.close();}return null;}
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
  String q=normalizeArabic(raw);
  if(q.matches(".*(السلام عليكم|ازيك|عامل ايه|اهلا|مرحبا|صباح الخير|مساء الخير|hello|hi|منور|نورت|اخبارك|ايه الدنيا|وحشتني).*")){if(q.contains("منور")||q.contains("نورت"))return "بنورك يا باشا. موجود، قولّي محتاج إيه؟";if(q.contains("وحشتني"))return "أنا موجود كل ما تحتاجني. أخبارك إيه؟";return "أهلاً بيك! أنا فايرس، سامعك. قول عايز تعمل إيه.";}
  if(q.contains("الوقت")||q.contains("الساعه")||q.contains("time"))return "الساعة دلوقتي "+new java.text.SimpleDateFormat("h:mm a",new Locale("ar","EG")).format(new Date());
  if(q.contains("التاريخ")||q.contains("النهارده")||q.contains("date"))return "النهارده "+new java.text.SimpleDateFormat("EEEE d MMMM",new Locale("ar","EG")).format(new Date());
  if(q.contains("الاوامر")||q.contains("help")||q.contains("مساعده"))return "تقدر تفتح التطبيقات، تجهز رسالة لجهة اتصال، تفتح الكاميرا والخرائط والإعدادات، تعمل تذكير، وتسألني عن الوقت والتاريخ. مثال: افتح واتساب واكتب وصلت لك؟ لمحمد. الرسالة هتتجهز وتراجعها قبل الإرسال.";
  if(q.contains("محتاج مساعده"))return "أنا معاك. احكيلي محتاج مساعدة في إيه، أو اديني أمر أقدر أنفذه على الموبايل.";
  if(q.contains("انت مين")||q.contains("اسمك ايه"))return "أنا فايرس، مساعدك على الموبايل. أقدر أنفذ شوية أوامر محلية وأجهز رسائل وأرد على كلام بسيط من غير إنترنت.";
  if(q.contains("قول نكته"))return "مرة كمبيوتر دخل امتحان، خرج قال: الأسئلة كلها كانت خارج نطاق المعالجة!";
  if(q.contains("احكيلي"))return "تحب تسمع معلومة سريعة؟ الأخطبوط عنده ثلاثة قلوب.";
  if(q.contains("مبسوط"))return "حلو. إيه اللي حصل وخلاك مبسوط؟";
  if(q.contains("متضايق"))return "تحب تحكيلي إيه اللي مضايقك؟ أقدر أسمعك وأساعدك ترتب أفكارك.";
  if(q.matches(".*(شكرا|متشكر|تسلم|thanks).*"))return "العفو، تحت أمرك. تحب أساعدك في إيه؟";
  if(q.matches(".*(تمام|ماشي|اوكي|حاضر).*"))return "تمام. قولّي الخطوة الجاية.";
  if(q.matches(".*(زهقان|ملان|طفشان).*"))return "نقدر نرتب يومك أو نراجع هدف أو نختار نشاط بسيط. تحب نبدأ بإيه؟";
  return "أنا فايرس. أقدر أرد على التحيات والأسئلة البسيطة وأشغّل الأوامر المحلية من غير إنترنت، لكن المحادثة المفتوحة زي نماذج الذكاء الاصطناعي محتاجة نموذج محلي أو اتصال إنترنت.";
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
 void startVoice(){Intent i=new Intent(this,VoiceService.class);i.setAction("START");try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);prefs.edit().putBoolean("voice_active",true).apply();if(voiceControl!=null)voiceControl.setText("●");Toast.makeText(this,"خدمة الاستماع اشتغلت.",Toast.LENGTH_SHORT).show();}catch(Exception e){prefs.edit().putBoolean("voice_active",false).apply();addMessage("assistant","مش قادر أشغّل الاستماع دلوقتي. افتح صلاحية الميكروفون وجرب تاني.");}}
 void stopVoice(){stopService(new Intent(this,VoiceService.class));prefs.edit().putBoolean("voice_active",false).apply();if(voiceControl!=null)voiceControl.setText("🎙");}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoice();}
 @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}
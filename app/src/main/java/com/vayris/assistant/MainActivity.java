package com.vayris.assistant;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.content.ContentUris;
import android.telephony.PhoneNumberUtils;
import android.net.Uri;
import android.graphics.*;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
 LinearLayout root,messages;FrameLayout shell;EditText input;View voiceControl,voiceBubble;ScrollView scroll;TextView status,modeStatus,telemetry,thinkingView,brandTitle;FrameLayout pageHost;TextView navHome,navChat,navSettings;String currentTab="home";JSONArray history=new JSONArray(),chatIndex=new JSONArray();String activeChatId="default";boolean voiceGreetingPending=false;TextToSpeech tts;boolean busy=false,speakNextReply=false;Handler uiHandler=new Handler(Looper.getMainLooper());Runnable thinkingAnim;int thinkingFrame=0;
 final int REQ=7;int cyan=Color.rgb(0,205,255);SharedPreferences prefs;String activeMode="TONY";
 final String[] modes={"TONY","INTERNET","OFFLINE","STUDY","DEVELOPER","FOCUS"};
 String pendingComposeContact=null;boolean pendingComposeWhatsapp=false;String pendingMusicQuery=null;String pendingCallNumber=null,pendingCallName=null,pendingConfirmContact=null,pendingConfirmNumber=null,pendingConfirmBody=null;boolean pendingConfirmWhatsapp=false;AlertDialog pendingActionDialog=null;
 boolean voiceStatusRegistered=false;
 BroadcastReceiver voiceStatusReceiver=new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){
  boolean running=intent.getBooleanExtra("active",false);String message=intent.getStringExtra("message");
  if(prefs!=null)prefs.edit().putBoolean("voice_active",running).apply();
  if(voiceBubble!=null)voiceBubble.setVisibility(running?View.VISIBLE:View.GONE);
  if(running&&message!=null&&message.startsWith("فايرس بيسمعك")&&voiceGreetingPending){voiceGreetingPending=false;speak("تحت أمرك يا بويكا.");}
  if(!running&&voiceControl!=null)voiceControl.invalidate();
  if(message!=null&&!message.isEmpty()&&!message.startsWith("جاري تشغيل")&&!message.startsWith("فايرس بيسمعك")){
   if("chat".equals(currentTab)&&messages!=null)addMessage("assistant",message);
   else Toast.makeText(MainActivity.this,message,Toast.LENGTH_LONG).show();
  }
 }};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(33,33,33));getWindow().setNavigationBarColor(Color.rgb(33,33,33));prefs=getSharedPreferences("vayris_chat",0);cyan=new int[]{Color.rgb(0,205,255),Color.rgb(174,110,255),Color.rgb(70,230,170)}[Math.max(0,Math.min(2,prefs.getInt("accent_choice",0)))];activeChatId=prefs.getString("active_chat_id","default");loadChatIndex();loadHistory();if(Build.VERSION.SDK_INT>=33)registerReceiver(voiceStatusReceiver,new IntentFilter("com.vayris.assistant.VOICE_STATUS"),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(voiceStatusReceiver,new IntentFilter("com.vayris.assistant.VOICE_STATUS"));voiceStatusRegistered=true;activeMode=prefs.getString("mode","TONY");if(!Arrays.asList(modes).contains(activeMode))activeMode="TONY";build();applySystemInsets();tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS){int languageResult=tts.setLanguage(new Locale("ar","EG"));if(languageResult==TextToSpeech.LANG_MISSING_DATA||languageResult==TextToSpeech.LANG_NOT_SUPPORTED){int fallback=tts.setLanguage(new Locale("ar"));if(fallback==TextToSpeech.LANG_MISSING_DATA||fallback==TextToSpeech.LANG_NOT_SUPPORTED)tts.setLanguage(Locale.getDefault());}applySavedVoice();if(prefs.getBoolean("startup_greeting",false)&&(getIntent()==null||!getIntent().hasExtra("voice_command")))uiHandler.postDelayed(()->speak("تحت أمرك يا بويكا."),650);}});handleVoiceIntent(getIntent());}
 void showStartupIntro(){
  if(shell==null)return;FrameLayout overlay=new FrameLayout(this);overlay.setBackgroundColor(Color.rgb(2,7,18));
  LinearLayout center=new LinearLayout(this);center.setOrientation(1);center.setGravity(Gravity.CENTER);
  center.addView(new VayrisHeadView(),new LinearLayout.LayoutParams((int)dp(250),(int)dp(250)));
  TextView name=label("V A Y R I S",25,Color.WHITE);name.setGravity(Gravity.CENTER);name.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));name.setLetterSpacing(.22f);name.setPadding(0,(int)dp(16),0,(int)dp(3));center.addView(name);
  TextView boot=label("NEURAL CORE  /  INITIALIZING",9,Color.rgb(64,208,255));boot.setGravity(Gravity.CENTER);boot.setLetterSpacing(.17f);center.addView(boot);
  overlay.addView(center,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));shell.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
  overlay.setAlpha(1f);uiHandler.postDelayed(()->{if(isFinishing()||overlay.getParent()==null)return;overlay.animate().alpha(0f).setDuration(520).withEndAction(()->{if(overlay.getParent()!=null)shell.removeView(overlay);}).start();},1550);
 }
 void applySystemInsets(){
  if(Build.VERSION.SDK_INT>=30){
   getWindow().setDecorFitsSystemWindows(false);
   getWindow().setStatusBarColor(Color.TRANSPARENT);
   getWindow().setNavigationBarColor(Color.TRANSPARENT);
   root.setOnApplyWindowInsetsListener((view,insets)->{
    view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
    return insets;
   });
   root.requestApplyInsets();
  }
 }
 TextView label(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextColor(c);t.setTextSize(z);t.setPadding(16,13,16,13);return t;}
 void handleVoiceIntent(Intent intent){if(intent==null)return;String command=intent.getStringExtra("voice_command");if(command!=null&&!command.trim().isEmpty()){if(!"chat".equals(currentTab))switchTab("chat");if(input==null)return;intent.removeExtra("voice_command");input.setText(command);speakNextReply=true;sendMessage();}}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleVoiceIntent(intent);}
 void build(){
  root=new LinearLayout(this);root.setOrientation(1);root.setBackground(new ElectronBackgroundDrawable());shell=new FrameLayout(this);shell.addView(root,new FrameLayout.LayoutParams(-1,-1));setContentView(shell);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding((int)dp(18),(int)dp(8),(int)dp(18),(int)dp(8));root.addView(header,new LinearLayout.LayoutParams(-1,(int)dp(76)));
  header.addView(new NetworkMark(52),new LinearLayout.LayoutParams((int)dp(58),(int)dp(58)));
  LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding((int)dp(10),0,0,0);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  brandTitle=label(prefs.getString("assistant_name","VAYRIS"),19,Color.WHITE);brandTitle.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));brandTitle.setPadding(0,0,0,1);brand.addView(brandTitle);
  status=label("●  "+modeArabic()+"  /  SYSTEM ONLINE",9,cyan);status.setPadding(0,1,0,0);brand.addView(status);
  IconButton settings=new IconButton("core");settings.setContentDescription("إعدادات فايرس");header.addView(settings,new LinearLayout.LayoutParams((int)dp(50),(int)dp(50)));settings.setOnClickListener(v->switchTab("settings".equals(currentTab)?"chat":"settings"));
  View divider=new View(this);divider.setBackgroundColor(Color.rgb(28,43,59));root.addView(divider,new LinearLayout.LayoutParams(-1,1));
  pageHost=new FrameLayout(this);root.addView(pageHost,new LinearLayout.LayoutParams(-1,0,1));
  switchTab("chat");
  showStartupIntro();
 }
 TextView navButton(String glyph,String title){NavItem t=new NavItem(glyph,title);t.setGravity(Gravity.CENTER);t.setTextSize(10);t.setTextColor(Color.rgb(130,151,177));t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setPadding(0,(int)dp(23),0,0);return t;}
 void switchTab(String tab){
  if(pageHost==null)return;currentTab=tab;pageHost.removeAllViews();
  if("settings".equals(tab))buildSettingsPage();else buildChatPage();
 }
 void buildHomePage(){
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setVerticalScrollBarEnabled(false);
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding((int)dp(18),(int)dp(12),(int)dp(18),(int)dp(28));sc.addView(body);pageHost.addView(sc);
  LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setGravity(Gravity.CENTER);hero.setPadding((int)dp(18),(int)dp(15),(int)dp(18),(int)dp(18));
  android.graphics.drawable.GradientDrawable heroBg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(8,29,53),Color.rgb(7,17,36),Color.rgb(11,25,48)});heroBg.setCornerRadius(dp(26));heroBg.setStroke((int)dp(1),Color.argb(105,70,166,220));hero.setBackground(heroBg);hero.setElevation(dp(5));
  LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.bottomMargin=(int)dp(17);body.addView(hero,hp);
  TextView eyebrow=label("V A Y R I S   /   PERSONAL CORE",9,Color.rgb(106,193,235));eyebrow.setGravity(Gravity.CENTER);eyebrow.setLetterSpacing(.16f);eyebrow.setPadding(0,0,0,(int)dp(2));hero.addView(eyebrow);
  hero.addView(new NetworkMark(132),new LinearLayout.LayoutParams((int)dp(150),(int)dp(150)));
  TextView title=label("جاهز أساعدك",23,Color.WHITE);title.setGravity(Gravity.CENTER);title.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));title.setPadding(0,(int)dp(1),0,(int)dp(3));hero.addView(title);
  TextView sub=label("مساعدك الشخصي — أوامر وصوت وتحكم",11,Color.rgb(151,184,211));sub.setGravity(Gravity.CENTER);sub.setPadding(0,0,0,(int)dp(13));hero.addView(sub);
  LinearLayout statusStrip=new LinearLayout(this);statusStrip.setGravity(Gravity.CENTER);statusStrip.setPadding((int)dp(13),(int)dp(8),(int)dp(13),(int)dp(8));statusStrip.setBackground(round(Color.argb(150,3,13,29),18));hero.addView(statusStrip,new LinearLayout.LayoutParams(-1,-2));
  TextView local=label("●  LOCAL CORE",9,Color.rgb(113,231,194));local.setPadding((int)dp(4),0,(int)dp(11),0);statusStrip.addView(local);
  View separator=new View(this);separator.setBackgroundColor(Color.argb(75,150,194,226));statusStrip.addView(separator,new LinearLayout.LayoutParams((int)dp(1),(int)dp(14)));
  TextView free=label("NO API KEY",9,Color.rgb(127,190,237));free.setPadding((int)dp(11),0,(int)dp(4),0);statusStrip.addView(free);
  TextView section=label("اختصارات سريعة",15,Color.rgb(226,240,252));section.setTypeface(Typeface.create("sans-serif-semibold",Typeface.BOLD));section.setPadding((int)dp(3),0,0,(int)dp(10));body.addView(section);
  addHomeCard(body,"✦","ابدأ محادثة","اكتب أو اتكلم بطريقتك الطبيعية",()->switchTab("chat"));
  addHomeCard(body,"♫","شغّل الموسيقى","اطلب أغنية أو اسم فنان من Spotify أو جهازك",()->{switchTab("chat");if(input!=null){input.setText("شغل أغنية ");input.setSelection(input.length());}});
  addHomeCard(body,"▦","التطبيقات","افتح تطبيقًا أو نفّذ إجراءً على الشاشة",()->{switchTab("chat");if(input!=null){input.setText("افتح واتساب");input.setSelection(input.length());}});
  addHomeCard(body,"◷","التذكيرات","أنشئ تذكيرًا محليًا على الموبايل",()->reminderDialog());
  addHomeCard(body,"⚙","تخصيص فايرس","الصوت والشخصية والمظهر والخصوصية",()->switchTab("settings"));
  TextView note=label("الإجراءات الحساسة تحتاج تأكيدك قبل التنفيذ.",10,Color.rgb(107,137,169));note.setGravity(Gravity.CENTER);note.setPadding((int)dp(8),(int)dp(7),(int)dp(8),0);body.addView(note);
 }
 void addHomeCard(LinearLayout parent,String icon,String title,String desc,Runnable action){
  LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding((int)dp(14),(int)dp(11),(int)dp(14),(int)dp(11));
  android.graphics.drawable.GradientDrawable surface=round(Color.argb(232,10,22,40),20);surface.setStroke((int)dp(1),Color.argb(65,Color.red(cyan),Color.green(cyan),Color.blue(cyan)));card.setBackground(surface);card.setElevation(dp(3));
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,(int)dp(82));cp.bottomMargin=(int)dp(10);parent.addView(card,cp);
  card.addView(new FeatureIcon(icon),new LinearLayout.LayoutParams((int)dp(52),(int)dp(52)));
  LinearLayout words=new LinearLayout(this);words.setOrientation(1);words.setGravity(Gravity.CENTER_VERTICAL);words.setPadding((int)dp(13),0,0,0);card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  TextView h=label(title,14,Color.rgb(239,247,255));h.setTypeface(Typeface.create("sans-serif-semibold",Typeface.BOLD));h.setPadding(0,0,0,(int)dp(3));words.addView(h);
  TextView d=label(desc,10,Color.rgb(137,160,188));d.setPadding(0,0,0,0);words.addView(d);
  TextView arrow=label("‹",24,Color.rgb(83,176,225));arrow.setGravity(Gravity.CENTER);card.addView(arrow,new LinearLayout.LayoutParams((int)dp(22),-1));
  card.setClickable(true);card.setFocusable(true);card.setOnClickListener(v->action.run());
 }
 void buildChatPage(){
  LinearLayout page=new LinearLayout(this);page.setOrientation(1);pageHost.addView(page,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout chatTop=new LinearLayout(this);chatTop.setGravity(Gravity.CENTER_VERTICAL);chatTop.setPadding((int)dp(12),(int)dp(5),(int)dp(12),(int)dp(5));page.addView(chatTop,new LinearLayout.LayoutParams(-1,(int)dp(54)));
  TextView chatName=label(currentChatTitle(),15,Color.WHITE);chatName.setTypeface(Typeface.DEFAULT_BOLD);chatName.setMaxLines(1);chatName.setEllipsize(android.text.TextUtils.TruncateAt.END);chatTop.addView(chatName,new LinearLayout.LayoutParams(0,-2,1));
  TextView listBtn=label("☷",23,cyan);listBtn.setGravity(Gravity.CENTER);chatTop.addView(listBtn,new LinearLayout.LayoutParams((int)dp(42),(int)dp(42)));listBtn.setOnClickListener(v->showChatDrawer());
  TextView newBtn=label("＋",27,cyan);newBtn.setGravity(Gravity.CENTER);chatTop.addView(newBtn,new LinearLayout.LayoutParams((int)dp(42),(int)dp(42)));newBtn.setOnClickListener(v->newChat());
  TextView moreBtn=label("⋯",25,cyan);moreBtn.setGravity(Gravity.CENTER);chatTop.addView(moreBtn,new LinearLayout.LayoutParams((int)dp(42),(int)dp(42)));moreBtn.setOnClickListener(v->showChatTools());
  FrameLayout chatArea=new FrameLayout(this);page.addView(chatArea,new LinearLayout.LayoutParams(-1,0,1));
  scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);messages=new LinearLayout(this);messages.setOrientation(1);messages.setPadding((int)dp(17),(int)dp(16),(int)dp(17),(int)dp(18));scroll.addView(messages);chatArea.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
  if(history.length()==0){
   LinearLayout welcome=new LinearLayout(this);welcome.setOrientation(1);welcome.setGravity(Gravity.CENTER);welcome.setPadding((int)dp(20),0,(int)dp(20),(int)dp(18));messages.addView(welcome,new LinearLayout.LayoutParams(-1,0,1));
   welcome.addView(new NetworkMark(60),new LinearLayout.LayoutParams((int)dp(82),(int)dp(82)));
   TextView hello=label("إيه اللي نقدر نعمله؟",22,Color.WHITE);hello.setGravity(Gravity.CENTER);hello.setTypeface(Typeface.DEFAULT_BOLD);hello.setPadding(0,(int)dp(8),0,(int)dp(5));welcome.addView(hello);
   TextView hint=label("اكتب طلبك أو استخدم الميكروفون. مش لازم تحفظ صيغة معينة.",12,Color.rgb(139,160,185));hint.setGravity(Gravity.CENTER);welcome.addView(hint);
  }else renderHistory();
  LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(1);bottom.setPadding((int)dp(12),(int)dp(8),(int)dp(12),(int)dp(10));bottom.setBackgroundColor(Color.TRANSPARENT);page.addView(bottom,new LinearLayout.LayoutParams(-1,-2));
  voiceBubble=buildVoiceStage();voiceBubble.setVisibility(prefs.getBoolean("voice_active",false)?View.VISIBLE:View.GONE);FrameLayout.LayoutParams voiceLp=new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER);chatArea.addView(voiceBubble,voiceLp);LinearLayout composer=new LinearLayout(this);composer.setGravity(Gravity.CENTER_VERTICAL);composer.setPadding((int)dp(8),(int)dp(5),(int)dp(8),(int)dp(5));composer.setBackground(neonComposer());composer.setElevation(dp(9));bottom.addView(composer,new LinearLayout.LayoutParams(-1,-2));
  input=new EditText(this);input.setSingleLine(false);input.setMaxLines(4);input.setMinHeight((int)dp(48));input.setTextColor(Color.WHITE);input.setHintTextColor(Color.rgb(125,158,188));input.setHint("اكتب رسالة...");input.setTextSize(15);input.setBackgroundColor(Color.TRANSPARENT);input.setPadding((int)dp(12),(int)dp(10),(int)dp(8),(int)dp(10));input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));
  voiceControl=new IconButton("mic");composer.addView(voiceControl,new LinearLayout.LayoutParams((int)dp(44),(int)dp(46)));voiceControl.setOnClickListener(v->{if(prefs.getBoolean("voice_active",false))stopVoice();else requestVoice();});
  IconButton send=new IconButton("send");send.setAccent(true);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams((int)dp(48),(int)dp(46));sp.setMargins((int)dp(5),0,0,0);composer.addView(send,sp);send.setOnClickListener(v->sendMessage());
  input.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEND){sendMessage();return true;}return false;});
 }
 void buildSettingsPage(){
  pageHost.removeAllViews();ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setVerticalScrollBarEnabled(false);LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding((int)dp(18),(int)dp(18),(int)dp(18),(int)dp(24));sc.addView(body);pageHost.addView(sc);
  TextView title=label("الإعدادات",25,Color.WHITE);title.setTypeface(Typeface.DEFAULT_BOLD);title.setPadding((int)dp(4),0,0,(int)dp(4));body.addView(title);
  TextView desc=label("تحكّم في تجربة VAYRIS من مكان واحد.",12,Color.rgb(137,160,187));desc.setPadding((int)dp(4),0,0,(int)dp(17));body.addView(desc);
  addSettingCard(body,"◉","الحساب","البريد وتسجيل الدخول","account");addSettingCard(body,"∞","التكلفة والاستخدام","المجاني وحدود الخدمات الخارجية","cost");addSettingCard(body,"Aa","التخصيص","اسم المساعد وطريقة التعامل","personal");addSettingCard(body,"✧","الشخصية","أسلوب الرد والنبرة","personality");
  addSettingCard(body,"☼","المظهر","الألوان والخلفية والرسوم المتحركة","appearance");addSettingCard(body,"♫","الصوت واللغة","التعرّف الصوتي ولغة الأوامر","voice");
  addSettingCard(body,"▤","الذاكرة وسجل المحادثة","حفظ المحادثات ومسح السجل","memory");addSettingCard(body,"⌘","التطبيقات والتحكم","إمكانية الوصول والتحكم في الشاشة","apps");
  addSettingCard(body,"☎","الإشعارات والمكالمات","إعلان اسم المتصل","calls");addSettingCard(body,"◇","الخصوصية والأمان","الأذونات والبيانات المحلية","privacy");
  addSettingCard(body,"☷","دليل الأوامر","الأوامر والقدرات المتاحة","commands");addSettingCard(body,"▣","التطبيقات المتصلة","اختصارات وربط الخدمات المتاحة","integrations");addSettingCard(body,"ⓘ","حول VAYRIS","الإصدار ومعلومات التطبيق","about");
 }
 void addSettingCard(LinearLayout parent,String icon,String title,String subtitle,String key){
  LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding((int)dp(14),(int)dp(10),(int)dp(14),(int)dp(10));card.setBackground(round(Color.argb(232,10,22,40),19));card.setElevation(dp(2));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,(int)dp(76));lp.bottomMargin=(int)dp(9);parent.addView(card,lp);
  card.addView(new FeatureIcon(icon),new LinearLayout.LayoutParams((int)dp(48),(int)dp(48)));
  LinearLayout words=new LinearLayout(this);words.setOrientation(1);words.setGravity(Gravity.CENTER_VERTICAL);words.setPadding((int)dp(12),0,0,0);card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  TextView h=label(title,13,Color.rgb(239,247,255));h.setTypeface(Typeface.create("sans-serif-semibold",Typeface.BOLD));h.setPadding(0,0,0,(int)dp(3));words.addView(h);
  TextView s=label(subtitle,10,Color.rgb(133,155,181));s.setPadding(0,0,0,0);words.addView(s);
  TextView arrow=label("‹",22,Color.rgb(95,160,198));arrow.setGravity(Gravity.CENTER);card.addView(arrow);card.setOnClickListener(v->showSettingDetail(key));
 }
 LinearLayout buildVoiceStage(){LinearLayout stage=new LinearLayout(this);stage.setOrientation(1);stage.setGravity(Gravity.CENTER);stage.setPadding((int)dp(20),(int)dp(20),(int)dp(20),(int)dp(20));stage.setBackgroundColor(Color.argb(244,3,9,23));NetworkMark orb=new NetworkMark(150);stage.addView(orb,new LinearLayout.LayoutParams((int)dp(230),(int)dp(230)));TextView h=label("فايرس بيسمعك",21,Color.WHITE);h.setGravity(Gravity.CENTER);h.setTypeface(Typeface.DEFAULT_BOLD);stage.addView(h);TextView sub=label("اتكلم بطبيعتك",13,Color.rgb(135,190,225));sub.setGravity(Gravity.CENTER);stage.addView(sub);TextView stop=label("إيقاف الاستماع",13,Color.rgb(255,175,180));stop.setGravity(Gravity.CENTER);stop.setBackground(round(Color.rgb(54,27,42),18));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams((int)dp(180),(int)dp(48));sp.topMargin=(int)dp(24);stage.addView(stop,sp);stop.setOnClickListener(v->stopVoice());return stage;}
 void speak(String text){if(tts!=null){String style=prefs.getString("personality","tony");String spoken=personalizeReply(text,style);float rate=prefs.getFloat("speech_rate",1.0f);tts.setSpeechRate(rate);tts.setPitch(prefs.getFloat("speech_pitch",1.0f));long pauseMs=Math.min(15000L,Math.max(1800L,(long)(spoken.length()*70L/Math.max(.5f,rate)+700L)));prefs.edit().putLong("voice_pause_until",System.currentTimeMillis()+pauseMs).apply();tts.speak(spoken,TextToSpeech.QUEUE_FLUSH,null,"vayris_voice");}}
 String personalizeReply(String text,String style){String v=text;if(style.equals("chatgpt")){v=v.replace("مش واضح لي قصدك","خليني أتأكد إني فهمتك صح").replace("قولّي محتاج إيه","احكيلي محتاج إيه");}else if(style.equals("formal")){v=v.replace("يا باشا","").replace("تمام،","حسنًا،").replace("قولّي","أخبرني").replace("مش قادر","يتعذر عليّ");}else if(style.equals("calm")){v=v.replace("يا باشا","").replace("!","").replace("قول عايز تعمل إيه","أخبرني بما تحتاج");}else if(style.equals("friendly")){if(v.startsWith("تم "))v="حاضر، "+v;}else if(style.equals("firm")){v=v.replace("تحب نبدأ بإيه؟","حدد الخطوة اللي نبدأ بها.").replace("ممكن","");}return v;}
 void openTtsVoiceSettings(){try{startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA));}catch(Exception e){try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception ignored){addMessage("assistant","افتح إعدادات أندرويد ثم تحويل النص إلى كلام لتنزيل أصوات إضافية.");}}}
 void applySavedVoice(){if(tts==null)return;String name=prefs.getString("tts_voice","");if(name.isEmpty())return;try{for(android.speech.tts.Voice v:tts.getVoices())if(v.getName().equals(name)){tts.setVoice(v);break;}}catch(Exception ignored){}}
 void showVoicePicker(){if(tts==null||tts.getVoices()==null){new AlertDialog.Builder(this).setMessage("محرك تحويل النص لصوت لسه بيجهز.").setPositiveButton("حسنًا",null).show();return;}ArrayList<android.speech.tts.Voice> available=new ArrayList<>();for(android.speech.tts.Voice v:tts.getVoices())if(v.getLocale()!=null)available.add(v);Collections.sort(available,(a,b)->{boolean aa=a.getLocale().getLanguage().equals("ar"),bb=b.getLocale().getLanguage().equals("ar");if(aa!=bb)return aa?-1:1;return a.getName().compareToIgnoreCase(b.getName());});if(available.isEmpty()){new AlertDialog.Builder(this).setMessage("مفيش أصوات إضافية مثبتة. تقدر تثبّت أصوات من إعدادات تحويل النص إلى كلام في أندرويد.").setPositiveButton("حسنًا",null).show();return;}String[] labels=new String[available.size()];for(int i=0;i<labels.length;i++){android.speech.tts.Voice v=available.get(i);labels[i]=v.getName()+" — "+v.getLocale().getDisplayName();}new AlertDialog.Builder(this).setTitle("اختار صوت فايرس").setItems(labels,(d,which)->{android.speech.tts.Voice v=available.get(which);prefs.edit().putString("tts_voice",v.getName()).apply();try{tts.setVoice(v);speak("تم اختيار الصوت الجديد. تحت أمرك.");}catch(Exception ignored){} }).setNegativeButton("إلغاء",null).show();}
 void showSpeechSetting(boolean rate){String key=rate?"speech_rate":"speech_pitch";float value=prefs.getFloat(key,1.0f);LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding((int)dp(20),(int)dp(8),(int)dp(20),0);TextView valueText=label(String.format(Locale.US,"%.1fx",value),14,Color.WHITE);valueText.setGravity(Gravity.CENTER);SeekBar seek=new SeekBar(this);seek.setMax(150);seek.setProgress(Math.round((value-.5f)*100));box.addView(valueText);box.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean u){valueText.setText(String.format(Locale.US,"%.1fx",.5f+p/100f));}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});new AlertDialog.Builder(this).setTitle(rate?"سرعة الكلام":"حدة الصوت").setView(box).setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{float v=.5f+seek.getProgress()/100f;prefs.edit().putFloat(key,v).apply();speak("تم حفظ إعداد الصوت.");}).show();}
 void openIntegration(String which){try{Intent i;if(which.equals("gmail")){i=new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:"));i.putExtra(Intent.EXTRA_SUBJECT,"");}else if(which.equals("calendar")){i=new Intent(Intent.ACTION_INSERT);i.setData(android.provider.CalendarContract.Events.CONTENT_URI);}else if(which.equals("maps")){i=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="));}else if(which.equals("youtube")){i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com"));}else{String pkg=which.equals("spotify")?"com.spotify.music":which.equals("whatsapp")?"com.whatsapp":"org.telegram.messenger";i=getPackageManager().getLaunchIntentForPackage(pkg);if(i==null)throw new ActivityNotFoundException();}startActivity(i);}catch(Exception e){addMessage("assistant","التطبيق مش متاح أو مفيش تطبيق مناسب لفتح الخدمة.");}}
 void settingText(LinearLayout parent,String text){TextView t=label(text,13,Color.rgb(187,203,220));t.setPadding((int)dp(5),(int)dp(12),(int)dp(5),(int)dp(12));parent.addView(t);}
 void settingAction(LinearLayout parent,String text,Runnable action){TextView b=label(text,13,Color.WHITE);b.setGravity(Gravity.CENTER);b.setTypeface(Typeface.DEFAULT_BOLD);b.setBackground(round(Color.rgb(18,55,83),14));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,(int)dp(50));lp.topMargin=(int)dp(8);parent.addView(b,lp);b.setOnClickListener(v->action.run());}
 void showSettingDetail(String key){
  pageHost.removeAllViews();LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding((int)dp(18),(int)dp(15),(int)dp(18),(int)dp(18));pageHost.addView(page,new FrameLayout.LayoutParams(-1,-1));
  TextView back=label("‹   الإعدادات",14,cyan);back.setTypeface(Typeface.DEFAULT_BOLD);back.setPadding(0,(int)dp(5),0,(int)dp(14));page.addView(back);back.setOnClickListener(v->buildSettingsPage());
  String title="الإعدادات";if(key.equals("account"))title="الحساب";else if(key.equals("cost"))title="التكلفة والاستخدام";else if(key.equals("personal"))title="التخصيص";else if(key.equals("personality"))title="الشخصية";else if(key.equals("integrations"))title="التطبيقات المتصلة";else if(key.equals("appearance"))title="المظهر";else if(key.equals("voice"))title="الصوت واللغة";else if(key.equals("memory"))title="الذاكرة وسجل المحادثة";else if(key.equals("apps"))title="التطبيقات والتحكم";else if(key.equals("calls"))title="الإشعارات والمكالمات";else if(key.equals("privacy"))title="الخصوصية والأمان";else if(key.equals("commands"))title="دليل الأوامر";else if(key.equals("about"))title="حول VAYRIS";
  TextView heading=label(title,23,Color.WHITE);heading.setTypeface(Typeface.DEFAULT_BOLD);heading.setPadding(0,0,0,(int)dp(8));page.addView(heading);
  ScrollView sc=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(0,(int)dp(4),0,(int)dp(20));sc.addView(body);page.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  if(key.equals("cost")){settingText(body,"الأوامر المحلية وفتح التطبيقات والتذكيرات والإعدادات تعمل بدون اشتراك أو مفتاح API، ولا نضع لها حدًا يوميًا داخل فايرس.");settingText(body,"التعرف على الكلام يعتمد على خدمة أندرويد المثبتة على جهازك. قد تحتاج تنزيل حزمة لغة أو اتصالًا بالإنترنت حسب الجهاز ومزوّد الخدمة. فايرس يطلب التعرف دون اتصال، ويستخدم المحرك المحلي إذا كان متاحًا على إصدار أندرويد.");settingText(body,"المحادثة التوليدية العامة غير مضافة حاليًا. لن ندّعي أنها مجانية وغير محدودة قبل وجود حل محلي قابل للتشغيل على جهازك.");settingText(body,"الخدمات والتطبيقات الخارجية لها شروطها واستهلاك بياناتها الخاصة.");}else if(key.equals("account")){settingText(body,"تسجيل الدخول بالبريد الإلكتروني غير مفعّل في هذا الإصدار. ربط الحساب يحتاج خادم مصادقة آمن؛ لذلك لن نطلب بريدك أو كلمة مرورك قبل تجهيز الخدمة.");}
  else if(key.equals("personality")){settingText(body,"اختار أسلوب فايرس في الردود المحلية:");String[] styles={"TONY — ذكي ومباشر","CHATGPT — متعاون ومرن","هادئ — متزن ومختصر","رسمي — واضح ومحايد","ودود — بسيط وقريب","حازم — عملي ومنظم"};String[] ids={"tony","chatgpt","calm","formal","friendly","firm"};for(int i=0;i<styles.length;i++){final String id=ids[i];settingAction(body,styles[i]+(prefs.getString("personality","tony").equals(id)?"  ✓":""),()->{prefs.edit().putString("personality",id).apply();showSettingDetail("personality");});}settingText(body,"الشخصية تغيّر صياغة الردود المحلية. اكتب تعليماتك الخاصة واحفظها محليًا؛ لكن تطبيقها على إجابات مفتوحة مثل ChatGPT يحتاج نموذج ذكاء اصطناعي، وهو غير مدمج في هذا الإصدار.");EditText prompt=new EditText(this);prompt.setText(prefs.getString("custom_persona_prompt",""));prompt.setTextColor(Color.WHITE);prompt.setHintTextColor(Color.GRAY);prompt.setHint("مثال: كن مختصرًا، اسأل قبل تنفيذ أي إجراء...");prompt.setGravity(Gravity.TOP|Gravity.RIGHT);prompt.setMinLines(4);prompt.setMaxLines(8);prompt.setPadding((int)dp(12),(int)dp(10),(int)dp(12),(int)dp(10));prompt.setBackground(round(Color.rgb(18,31,49),14));body.addView(prompt,new LinearLayout.LayoutParams(-1,-2));settingAction(body,"حفظ تعليمات الشخصية",()->{prefs.edit().putString("custom_persona_prompt",prompt.getText().toString().trim()).apply();Toast.makeText(this,"تم حفظ التعليمات على الجهاز.",Toast.LENGTH_SHORT).show();});}
  else if(key.equals("integrations")){settingText(body,"اختصارات آمنة للتطبيقات الموجودة على جهازك. الربط المباشر بحسابات وخدمات خارجية عبر OAuth وخادم وسيط ميزة مستقبلية وليست مفعّلة الآن.");settingAction(body,"Gmail — كتابة رسالة",()->openIntegration("gmail"));settingAction(body,"Google Calendar — إضافة موعد",()->openIntegration("calendar"));settingAction(body,"Google Maps — البحث عن مكان",()->openIntegration("maps"));settingAction(body,"YouTube — البحث عن فيديو",()->openIntegration("youtube"));settingAction(body,"Spotify — فتح التطبيق",()->openIntegration("spotify"));settingAction(body,"WhatsApp — فتح التطبيق",()->openIntegration("whatsapp"));settingAction(body,"Telegram — فتح التطبيق",()->openIntegration("telegram"));}
  else if(key.equals("personal")){settingText(body,"اسم المساعد");EditText name=new EditText(this);name.setSingleLine(true);name.setTextColor(Color.WHITE);name.setText(prefs.getString("assistant_name","VAYRIS"));name.setHint("اسم المساعد");name.setBackground(round(Color.rgb(18,31,49),12));body.addView(name,new LinearLayout.LayoutParams(-1,(int)dp(52)));settingAction(body,"حفظ الاسم",()->{String value=name.getText().toString().trim();if(!value.isEmpty()){prefs.edit().putString("assistant_name",value).apply();if(brandTitle!=null)brandTitle.setText(value);Toast.makeText(this,"تم حفظ الاسم.",Toast.LENGTH_SHORT).show();}});}
  else if(key.equals("appearance")){settingText(body,"لون الواجهة");String[] names={"أزرق سماوي","بنفسجي","أخضر"};for(int i=0;i<names.length;i++){final int choice=i;settingAction(body,names[i]+(prefs.getInt("accent_choice",0)==i?"  ✓":""),()->{prefs.edit().putInt("accent_choice",choice).apply();cyan=new int[]{Color.rgb(0,205,255),Color.rgb(174,110,255),Color.rgb(70,230,170)}[choice];build();switchTab("settings");showSettingDetail("appearance");});}settingText(body,"الخلفية الفضائية والنجوم المتحركة تعمل تلقائيًا.");}
  else if(key.equals("voice")){settingText(body,"لو الاستماع لا يعمل: اسمح بإذن الميكروفون، وحدّث تطبيق Google أو محرك التعرف الصوتي، ونزّل حزمة العربية المصرية من إعدادات التعرف دون إنترنت. الأصوات المنطوقة تُدار من محرك تحويل النص إلى كلام في أندرويد.");settingAction(body,"اختيار صوت فايرس",()->showVoicePicker());settingAction(body,"تنزيل وإدارة أصوات إضافية",()->openTtsVoiceSettings());settingAction(body,"سرعة الكلام",()->showSpeechSetting(true));settingAction(body,"حدة الصوت",()->showSpeechSetting(false));settingAction(body,"اختبر صوت فايرس",()->speak("تحت أمرك. ده اختبار للصوت، لو سامعني يبقى تشغيل الكلام شغال."));boolean greeting=prefs.getBoolean("startup_greeting",true);settingAction(body,greeting?"إيقاف تحية بدء التشغيل":"تشغيل تحية بدء التشغيل",()->{prefs.edit().putBoolean("startup_greeting",!greeting).apply();showSettingDetail("voice");});settingAction(body,"العربية المصرية",()->{prefs.edit().putString("voice_language","ar-EG").apply();Toast.makeText(this,"تم اختيار العربية المصرية.",Toast.LENGTH_SHORT).show();});settingAction(body,"English",()->{prefs.edit().putString("voice_language","en-US").apply();Toast.makeText(this,"English selected.",Toast.LENGTH_SHORT).show();});settingAction(body,prefs.getBoolean("voice_active",false)?"إيقاف الاستماع الصوتي":"تشغيل الاستماع الصوتي",()->{if(prefs.getBoolean("voice_active",false))stopVoice();else requestVoice();});}
  else if(key.equals("memory")){boolean enabled=prefs.getBoolean("history_enabled",true);settingText(body,"حفظ المحادثات على هذا الجهاز: "+(enabled?"مفعّل":"متوقف")+". السجل محلي، وليس ذاكرة ذكية تتعلم تلقائيًا.");settingAction(body,enabled?"إيقاف حفظ المحادثات":"تشغيل حفظ المحادثات",()->{prefs.edit().putBoolean("history_enabled",!enabled).apply();if(enabled){history=new JSONArray();prefs.edit().remove("history").apply();}showSettingDetail("memory");});settingAction(body,"مسح سجل المحادثة",()->new AlertDialog.Builder(this).setTitle("مسح السجل؟").setMessage("سيتم حذف المحادثات المحفوظة على هذا الجهاز.").setNegativeButton("إلغاء",null).setPositiveButton("مسح",(d,w)->{history=new JSONArray();saveHistory();Toast.makeText(this,"تم مسح السجل.",Toast.LENGTH_SHORT).show();showSettingDetail("memory");}).show());}
  else if(key.equals("apps")){settingText(body,"التحكم في التطبيقات يحتاج تفعيل خدمة إمكانية الوصول يدويًا من أندرويد. بعض التطبيقات والشاشات الآمنة قد تمنع التحكم.");settingAction(body,"فتح إعدادات إمكانية الوصول",()->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));}
  else if(key.equals("calls")){boolean on=prefs.getBoolean("announce_calls",false);settingText(body,"إعلان اسم المتصل عند ورود مكالمة. الصلاحيات لا تُطلب إلا عند تشغيل الميزة.");settingAction(body,on?"إيقاف إعلان المكالمات":"تشغيل إعلان المكالمات",()->{if(on){prefs.edit().putBoolean("announce_calls",false).apply();showSettingDetail("calls");}else{if(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED){prefs.edit().putBoolean("announce_calls",true).apply();showSettingDetail("calls");}else requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE,Manifest.permission.READ_CONTACTS},91);}});}
  else if(key.equals("privacy")){settingText(body,"سجل المحادثة وإعداداتك محفوظة محليًا داخل التطبيق. البحث يفتح المتصفح الخارجي. لا يوجد حساب سحابي أو تسجيل دخول بالبريد متصل حاليًا.");settingAction(body,"إعدادات أذونات التطبيق",()->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));}
  else if(key.equals("commands")){settingText(body,"جرّب صياغتك الطبيعية، مثل:");settingText(body,"• افتحلي واتساب / ممكن تفتح الواتس؟ / ودّيني ليوتيوب\n• كلم ماما / رن على أحمد / عايز أتصل ببابا\n• ابعت لأمي إني وصلت / جهّز رسالة لمحمد: أنا في الطريق\n• افتح الكاميرا أو الخرائط أو الإعدادات\n• ارجع / روح للشاشة الرئيسية / اسحب لفوق\n• ابحث عن أقرب مكتبة / شغّل الاستماع / وقف الاستماع");}
  else if(key.equals("about")){settingText(body,"VAYRIS "+BuildConfig.VERSION_NAME+"\nمساعد أندرويد بأوامر محلية وتحكم صوتي. لا يتطلب اشتراكًا أو مفتاح API للأوامر المحلية، ولا يحتوي حاليًا على نموذج محادثة توليدي عام.");}
 }

 class NetworkMark extends View{
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float phase=0;boolean animating=false;Handler anim=new Handler(Looper.getMainLooper());Runnable tick=new Runnable(){public void run(){if(!animating)return;phase+=.018f;invalidate();anim.postDelayed(this,32);}};
  NetworkMark(int size){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  void startAnimation(){if(!animating){animating=true;anim.post(tick);}} void stopAnimation(){animating=false;anim.removeCallbacks(tick);}
  protected void onAttachedToWindow(){super.onAttachedToWindow();if(getWindowVisibility()==View.VISIBLE)startAnimation();}
  protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);if(v==View.VISIBLE)startAnimation();else stopAnimation();}
  protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(getWidth(),getHeight())*.34f;if(r<=0)return;
   p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x,y,r*2.15f,new int[]{Color.argb(105,0,157,255),Color.argb(28,0,93,210),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r*2.15f,p);p.setShader(null);
   c.save();c.rotate(-24,x,y);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(dp(1),r*.018f));p.setColor(Color.argb(105,89,185,255));c.drawOval(x-r*1.35f,y-r*.50f,x+r*1.35f,y+r*.50f,p);p.setStrokeWidth(Math.max(dp(.7f),r*.009f));p.setColor(Color.argb(45,117,205,255));c.drawOval(x-r*1.45f,y-r*.63f,x+r*1.45f,y+r*.63f,p);c.restore();
   float a=phase,sx1=x+(float)Math.cos(a)*r*1.22f,sy1=y+(float)Math.sin(a)*r*.46f,sx2=x+(float)Math.cos(a+Math.PI)*r*1.22f,sy2=y+(float)Math.sin(a+Math.PI)*r*.46f;
   p.setStyle(Paint.Style.FILL);p.setColor(Color.argb(70,30,166,255));c.drawCircle(sx1,sy1,r*.21f,p);c.drawCircle(sx2,sy2,r*.21f,p);
   p.setShader(new RadialGradient(x-r*.22f,y-r*.28f,r*.92f,new int[]{Color.rgb(224,249,255),Color.rgb(88,194,255),Color.rgb(12,111,221),Color.rgb(3,34,105)},new float[]{0f,.22f,.66f,1f},Shader.TileMode.CLAMP));c.drawCircle(x,y,r*.57f,p);p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(dp(1),r*.018f));p.setColor(Color.argb(125,188,235,255));c.drawCircle(x,y,r*.57f,p);
   p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(sx1-r*.035f,sy1-r*.045f,r*.25f,new int[]{Color.WHITE,Color.rgb(93,198,255),Color.rgb(0,92,205)},null,Shader.TileMode.CLAMP));c.drawCircle(sx1,sy1,r*.17f,p);p.setShader(null);p.setShader(new RadialGradient(sx2-r*.035f,sy2-r*.045f,r*.25f,new int[]{Color.WHITE,Color.rgb(93,198,255),Color.rgb(0,92,205)},null,Shader.TileMode.CLAMP));c.drawCircle(sx2,sy2,r*.17f,p);p.setShader(null);p.setColor(Color.argb(125,220,248,255));c.drawCircle(x-r*.19f,y-r*.25f,r*.09f,p);
  }
  protected void onDetachedFromWindow(){stopAnimation();super.onDetachedFromWindow();}
 }
 class NavItem extends TextView{
  String glyph;Paint ip=new Paint(Paint.ANTI_ALIAS_FLAG);NavItem(String g,String title){super(MainActivity.this);glyph=g;setText(title);setGravity(Gravity.CENTER);setIncludeFontPadding(false);}
  protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=dp(12);ip.setColor(getCurrentTextColor());ip.setStyle(Paint.Style.STROKE);ip.setStrokeWidth(dp(1.8f));ip.setStrokeCap(Paint.Cap.ROUND);ip.setStrokeJoin(Paint.Join.ROUND);Path z=new Path();
   if(glyph.equals("home")){z.moveTo(x-dp(9),y+dp(1));z.lineTo(x,y-dp(8));z.lineTo(x+dp(9),y+dp(1));z.moveTo(x-dp(6),y);z.lineTo(x-dp(6),y+dp(8));z.lineTo(x+dp(6),y+dp(8));z.lineTo(x+dp(6),y);z.moveTo(x-dp(2),y+dp(8));z.lineTo(x-dp(2),y+dp(3));z.lineTo(x+dp(2),y+dp(3));z.lineTo(x+dp(2),y+dp(8));}
   else if(glyph.equals("chat")){c.drawRoundRect(x-dp(9),y-dp(7),x+dp(9),y+dp(6),dp(3),dp(3),ip);z.moveTo(x-dp(4),y+dp(6));z.lineTo(x-dp(7),y+dp(10));z.lineTo(x+dp(1),y+dp(6));for(int i=0;i<3;i++)c.drawCircle(x-dp(4)+dp(i*4),y,dp(.8f),ip);}
   else{c.drawCircle(x,y,dp(6),ip);c.drawCircle(x,y,dp(2),ip);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(x+(float)Math.cos(a)*dp(8),y+(float)Math.sin(a)*dp(8),x+(float)Math.cos(a)*dp(10),y+(float)Math.sin(a)*dp(10),ip);}}
   c.drawPath(z,ip);
  }
 }
 class FeatureIcon extends View{
  String type;Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);FeatureIcon(String name){super(MainActivity.this);type=name;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  protected void onDraw(Canvas c){float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2;q.setStyle(Paint.Style.FILL);q.setColor(Color.argb(210,13,39,65));c.drawRoundRect(0,0,w,h,dp(15),dp(15),q);q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(dp(1));q.setColor(Color.argb(100,67,173,230));c.drawRoundRect(dp(1),dp(1),w-dp(1),h-dp(1),dp(15),dp(15),q);q.setColor(cyan);q.setStrokeWidth(dp(1.8f));q.setStrokeCap(Paint.Cap.ROUND);q.setStrokeJoin(Paint.Join.ROUND);Path z=new Path();
   if(type.contains("♫")){z.moveTo(cx+dp(4),cy-dp(9));z.lineTo(cx+dp(4),cy+dp(3));z.quadTo(cx+dp(4),cy+dp(9),cx-dp(2),cy+dp(8));z.quadTo(cx-dp(7),cy+dp(7),cx-dp(5),cy+dp(3));z.quadTo(cx-dp(3),cy+dp(1),cx+dp(4),cy+dp(3));z.moveTo(cx+dp(4),cy-dp(9));z.lineTo(cx+dp(10),cy-dp(7));c.drawPath(z,q);}
   else if(type.contains("▦")||type.contains("⌘")){for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)c.drawRoundRect(cx+dp(a*7-2.5f),cy+dp(b*7-2.5f),cx+dp(a*7+2.5f),cy+dp(b*7+2.5f),dp(1.5f),dp(1.5f),q);}
   else if(type.contains("◷")){c.drawCircle(cx,cy,dp(9),q);c.drawLine(cx,cy,cx,cy-dp(5),q);c.drawLine(cx,cy,cx+dp(5),cy+dp(3),q);}
   else if(type.contains("◉")){c.drawCircle(cx,cy-dp(4),dp(4),q);z.moveTo(cx-dp(10),cy+dp(10));z.quadTo(cx-dp(9),cy+dp(1),cx,cy+dp(1));z.quadTo(cx+dp(9),cy+dp(1),cx+dp(10),cy+dp(10));c.drawPath(z,q);}
   else if(type.contains("∞")){z.moveTo(cx,cy);z.cubicTo(cx-dp(11),cy-dp(12),cx-dp(13),cy+dp(9),cx-dp(4),cy+dp(8));z.cubicTo(cx+dp(2),cy+dp(7),cx+dp(7),cy-dp(8),cx+dp(11),cy-dp(5));z.cubicTo(cx+dp(18),cy+dp(1),cx+dp(8),cy+dp(13),cx,cy);c.drawPath(z,q);}
   else if(type.contains("Aa")){q.setStyle(Paint.Style.FILL);q.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));q.setTextSize(dp(17));c.drawText("A",cx-dp(11),cy+dp(6),q);q.setTextSize(dp(12));c.drawText("a",cx+dp(2),cy+dp(6),q);}
   else if(type.contains("✧")||type.contains("✦")){z.moveTo(cx,cy-dp(11));z.lineTo(cx+dp(3),cy-dp(3));z.lineTo(cx+dp(11),cy);z.lineTo(cx+dp(3),cy+dp(3));z.lineTo(cx,cy+dp(11));z.lineTo(cx-dp(3),cy+dp(3));z.lineTo(cx-dp(11),cy);z.lineTo(cx-dp(3),cy-dp(3));z.close();c.drawPath(z,q);c.drawCircle(cx,cy,dp(2),q);}
   else if(type.contains("☼")){c.drawCircle(cx,cy,dp(6),q);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(cx+(float)Math.cos(a)*dp(9),cy+(float)Math.sin(a)*dp(9),cx+(float)Math.cos(a)*dp(12),cy+(float)Math.sin(a)*dp(12),q);}}
   else if(type.contains("▤")){c.drawRoundRect(cx-dp(9),cy-dp(11),cx+dp(9),cy+dp(11),dp(2),dp(2),q);for(int i=-1;i<=1;i++)c.drawLine(cx-dp(5),cy+dp(i*5),cx+dp(5),cy+dp(i*5),q);}
   else if(type.contains("☎")){z.moveTo(cx-dp(8),cy-dp(9));z.quadTo(cx-dp(12),cy-dp(6),cx-dp(7),cy+dp(2));z.quadTo(cx-dp(2),cy+dp(10),cx+dp(7),cy+dp(8));z.lineTo(cx+dp(10),cy+dp(4));z.lineTo(cx+dp(5),cy);z.lineTo(cx+dp(2),cy+dp(3));z.quadTo(cx-dp(2),cy+dp(1),cx-dp(3),cy-dp(3));z.lineTo(cx,cy-dp(6));z.lineTo(cx-dp(5),cy-dp(11));z.close();c.drawPath(z,q);}
   else if(type.contains("◇")){z.moveTo(cx,cy-dp(11));z.lineTo(cx+dp(9),cy-dp(7));z.lineTo(cx+dp(8),cy+dp(3));z.quadTo(cx+dp(5),cy+dp(9),cx,cy+dp(12));z.quadTo(cx-dp(5),cy+dp(9),cx-dp(8),cy+dp(3));z.lineTo(cx-dp(9),cy-dp(7));z.close();c.drawPath(z,q);}
   else if(type.contains("☷")){for(int i=-1;i<=1;i++){float yy=cy+dp(i*6);c.drawCircle(cx-dp(9),yy,dp(1),q);c.drawLine(cx-dp(5),yy,cx+dp(9),yy,q);}}
   else if(type.contains("ⓘ")){c.drawCircle(cx,cy,dp(10),q);q.setStyle(Paint.Style.FILL);c.drawCircle(cx,cy-dp(5),dp(1.2f),q);q.setStyle(Paint.Style.STROKE);c.drawLine(cx,cy-dp(1),cx,cy+dp(6),q);}
   else if(type.contains("⚙")){c.drawCircle(cx,cy,dp(7),q);c.drawCircle(cx,cy,dp(2.5f),q);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(cx+(float)Math.cos(a)*dp(9),cy+(float)Math.sin(a)*dp(9),cx+(float)Math.cos(a)*dp(12),cy+(float)Math.sin(a)*dp(12),q);}}
   else{z.moveTo(cx,cy-dp(10));z.lineTo(cx+dp(3),cy-dp(3));z.lineTo(cx+dp(10),cy);z.lineTo(cx+dp(3),cy+dp(3));z.lineTo(cx,cy+dp(10));z.lineTo(cx-dp(3),cy+dp(3));z.lineTo(cx-dp(10),cy);z.lineTo(cx-dp(3),cy-dp(3));z.close();c.drawPath(z,q);}
  }
 }
 class ElectronBackgroundDrawable extends android.graphics.drawable.Drawable{
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float time=0;boolean scheduled=false;
 final float[][] stars=new float[92][5];final float[] nodeAngles=new float[16],nodeRadii=new float[16];
 final Runnable frame=new Runnable(){public void run(){scheduled=false;time+=.042f;invalidateSelf();scheduleFrame();}};
 ElectronBackgroundDrawable(){
  java.util.Random random=new java.util.Random(7041);
  for(int i=0;i<stars.length;i++){stars[i][0]=random.nextFloat();stars[i][1]=random.nextFloat();stars[i][2]=.45f+random.nextFloat()*1.45f;stars[i][3]=.12f+random.nextFloat()*.42f;stars[i][4]=random.nextFloat()*(float)(Math.PI*2);}
  for(int i=0;i<nodeAngles.length;i++){nodeAngles[i]=(float)(i*2.399963);nodeRadii[i]=.22f+(i%5)*.105f;}
 }
 void scheduleFrame(){if(isVisible()&&!scheduled){scheduled=true;scheduleSelf(frame,SystemClock.uptimeMillis()+42);}}
 @Override public boolean setVisible(boolean visible,boolean restart){
  boolean changed=super.setVisible(visible,restart);
  if(!visible){unscheduleSelf(frame);scheduled=false;}else scheduleFrame();
  return changed;
 }
 public void draw(Canvas c){
  Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;
  p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,w,h,new int[]{Color.rgb(2,5,17),Color.rgb(5,12,31),Color.rgb(3,8,23)},null,Shader.TileMode.CLAMP));c.drawRect(b,p);p.setShader(null);
  float max=Math.max(w,h);
  p.setShader(new RadialGradient(w*.18f,h*.24f,max*.72f,new int[]{Color.argb(66,24,45,150),Color.argb(28,0,110,174),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawRect(b,p);p.setShader(null);
  p.setShader(new RadialGradient(w*.82f,h*.70f,max*.62f,new int[]{Color.argb(48,0,104,170),Color.argb(15,34,55,150),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawRect(b,p);p.setShader(null);
  p.setShader(new RadialGradient(w*.53f,h*.43f,max*.38f,new int[]{Color.argb(17,25,92,170),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawRect(b,p);p.setShader(null);
  for(int i=0;i<stars.length;i++){
   float x=(stars[i][0]*w+time*dp(stars[i][3]))%w;
   float y=(stars[i][1]*h+time*dp(stars[i][3]*.22f))%h;
   int alpha=(int)(52+125*(.5f+.5f*(float)Math.sin(time*1.7f+stars[i][4])));
   p.setColor(Color.argb(alpha,170+(i%4)*20,205+(i%3)*15,255));
   c.drawCircle(x,y,dp(stars[i][2]),p);
   if(i%17==0){p.setColor(Color.argb(alpha/5,95,180,255));c.drawCircle(x,y,dp(stars[i][2]*3.2f),p);}
  }
  float cx=w*.5f,cy=h*.48f;
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(.65f));p.setColor(Color.argb(20,72,166,225));
  for(int i=0;i<nodeAngles.length;i++){
   float angle=nodeAngles[i]+time*.035f;float radius=dp(nodeRadii[i]*Math.min(w,h));
   float x=cx+(float)Math.cos(angle)*radius*1.9f,y=cy+(float)Math.sin(angle)*radius*2.7f;
   float nextAngle=nodeAngles[(i+1)%nodeAngles.length]+time*.035f;
   float nextRadius=dp(nodeRadii[(i+1)%nodeAngles.length]*Math.min(w,h));
   float nx=cx+(float)Math.cos(nextAngle)*nextRadius*1.9f,ny=cy+(float)Math.sin(nextAngle)*nextRadius*2.7f;
   c.drawLine(x,y,nx,ny,p);
   if(i%4==0)c.drawLine(x,y,cx,cy,p);
   p.setStyle(Paint.Style.FILL);p.setColor(Color.argb(38+(i%3)*8,55,175,240));c.drawCircle(x,y,dp(i%4==0?1.7f:1.0f),p);p.setStyle(Paint.Style.STROKE);p.setColor(Color.argb(20,72,166,225));
  }
  float cometPhase=time%420f;
  if(cometPhase<22f){
   float progress=cometPhase/22f;float x=progress*w*.82f+w*.08f;float y=h*(.16f+progress*.23f);
   p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(dp(1.3f));p.setColor(Color.argb((int)(155*(1-progress)),125,215,255));c.drawLine(x-dp(30),y-dp(11),x,y,p);
   p.setStyle(Paint.Style.FILL);p.setColor(Color.argb((int)(210*(1-progress)),220,245,255));c.drawCircle(x,y,dp(1.8f),p);
  }
  p.setShader(null);p.setStyle(Paint.Style.FILL);scheduleFrame();
 }
 public void setAlpha(int alpha){}
 public void setColorFilter(android.graphics.ColorFilter filter){}
 public int getOpacity(){return android.graphics.PixelFormat.OPAQUE;}
}
 class VayrisHeadView extends View{
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float phase=0;boolean running=false;final Handler h=new Handler(Looper.getMainLooper());final Runnable frame=new Runnable(){public void run(){if(!running)return;phase+=.055f;invalidate();h.postDelayed(this,32);}};
  VayrisHeadView(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  protected void onAttachedToWindow(){super.onAttachedToWindow();running=true;h.post(frame);}
  protected void onDetachedFromWindow(){running=false;h.removeCallbacks(frame);super.onDetachedFromWindow();}
  protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,unit=Math.min(getWidth(),getHeight())/250f;c.save();c.scale(unit,unit,x,y);float pulse=.72f+.28f*(float)Math.sin(phase);
   p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x,y,112,new int[]{Color.argb((int)(125*pulse),0,173,255),Color.argb(35,0,98,220),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,112,p);p.setShader(null);
   Path helmet=new Path();helmet.moveTo(x,y-91);helmet.cubicTo(x-54,y-94,x-78,y-58,x-75,y-9);helmet.cubicTo(x-72,y+43,x-49,y+76,x,y+88);helmet.cubicTo(x+49,y+76,x+72,y+43,x+75,y-9);helmet.cubicTo(x+78,y-58,x+54,y-94,x,y-91);helmet.close();
   p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(x-70,y-80,x+70,y+80,new int[]{Color.rgb(13,49,82),Color.rgb(4,17,37),Color.rgb(8,37,67)},null,Shader.TileMode.CLAMP));c.drawPath(helmet,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.2f);p.setColor(Color.argb((int)(210*pulse),64,207,255));p.setShadowLayer(18,0,0,Color.rgb(0,167,255));c.drawPath(helmet,p);p.clearShadowLayer();
   Path visor=new Path();visor.moveTo(x-55,y-26);visor.quadTo(x,y-52,x+55,y-26);visor.lineTo(x+45,y+15);visor.quadTo(x,y+34,x-45,y+15);visor.close();p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(2,10,25));c.drawPath(visor,p);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);p.setColor(Color.argb(220,57,202,255));p.setShadowLayer(12,0,0,Color.rgb(0,166,255));c.drawPath(visor,p);p.clearShadowLayer();
   p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x-24,y-5,16,new int[]{Color.WHITE,Color.rgb(55,217,255),Color.rgb(0,116,230)},null,Shader.TileMode.CLAMP));c.drawCircle(x-24,y-5,7*pulse,p);p.setShader(null);p.setShader(new RadialGradient(x+24,y-5,16,new int[]{Color.WHITE,Color.rgb(55,217,255),Color.rgb(0,116,230)},null,Shader.TileMode.CLAMP));c.drawCircle(x+24,y-5,7*pulse,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(Color.argb(190,93,222,255));c.drawLine(x-20,y+48,x+20,y+48,p);c.drawLine(x-12,y+57,x+12,y+57,p);c.drawLine(x-66,y+5,x-80,y+27,p);c.drawLine(x+66,y+5,x+80,y+27,p);
   p.setColor(Color.argb((int)(110*pulse),160,240,255));float scan=y-52+(phase%2.1f)/2.1f*108;c.drawLine(x-45,scan,x+45,scan,p);c.restore();
  }
 }
 class IconButton extends View{
  String kind;Paint p=new Paint(3);boolean accent=false;IconButton(String k){super(MainActivity.this);kind=k;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  void setAccent(boolean v){accent=v;invalidate();}
  protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2;float r=Math.min(w,h)*.46f;p.setStyle(Paint.Style.FILL);p.setColor(accent?Color.rgb(0,195,228):Color.rgb(25,40,57));c.drawRoundRect(0,0,w,h,dp(14),dp(14),p);p.setColor(accent?Color.rgb(4,22,34):cyan);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.8f));p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
   Path path=new Path();
   if(kind.equals("core")){Path head=new Path();head.moveTo(cx,cy-dp(13));head.cubicTo(cx-dp(10),cy-dp(13),cx-dp(12),cy-dp(4),cx-dp(10),cy+dp(4));head.quadTo(cx-dp(8),cy+dp(13),cx,cy+dp(14));head.quadTo(cx+dp(8),cy+dp(13),cx+dp(10),cy+dp(4));head.cubicTo(cx+dp(12),cy-dp(4),cx+dp(10),cy-dp(13),cx,cy-dp(13));head.close();c.drawPath(head,p);c.drawRoundRect(cx-dp(8),cy-dp(2),cx+dp(8),cy+dp(5),dp(3),dp(3),p);c.drawCircle(cx-dp(4),cy+dp(1),dp(1.2f),p);c.drawCircle(cx+dp(4),cy+dp(1),dp(1.2f),p);path.moveTo(cx-dp(4),cy+dp(9));path.quadTo(cx,cy+dp(12),cx+dp(4),cy+dp(9));c.drawPath(path,p);c.drawLine(cx-dp(13),cy-dp(3),cx-dp(10),cy+dp(4),p);c.drawLine(cx+dp(13),cy-dp(3),cx+dp(10),cy+dp(4),p);}
   else if(kind.equals("settings")){c.drawCircle(cx,cy,dp(7),p);c.drawCircle(cx,cy,dp(2.5f),p);for(int i=0;i<8;i++){double a=i*Math.PI/4;float x1=cx+(float)Math.cos(a)*dp(9),y1=cy+(float)Math.sin(a)*dp(9),x2=cx+(float)Math.cos(a)*dp(12),y2=cy+(float)Math.sin(a)*dp(12);c.drawLine(x1,y1,x2,y2,p);}}
   else if(kind.equals("mic")){c.drawRoundRect(cx-dp(5),cy-dp(12),cx+dp(5),cy+dp(5),dp(5),dp(5),p);path.moveTo(cx-dp(10),cy);path.quadTo(cx-dp(10),cy+dp(12),cx,cy+dp(12));path.quadTo(cx+dp(10),cy+dp(12),cx+dp(10),cy);c.drawPath(path,p);c.drawLine(cx,cy+dp(12),cx,cy+dp(16),p);c.drawLine(cx-dp(5),cy+dp(16),cx+dp(5),cy+dp(16),p);}
   else if(kind.equals("send")){path.moveTo(cx-dp(10),cy);path.lineTo(cx+dp(10),cy);path.moveTo(cx+dp(2),cy-dp(8));path.lineTo(cx+dp(10),cy);path.lineTo(cx+dp(2),cy+dp(8));c.drawPath(path,p);}
   else if(kind.equals("plus")){c.drawLine(cx-dp(8),cy,cx+dp(8),cy,p);c.drawLine(cx,cy-dp(8),cx,cy+dp(8),p);}
   else if(kind.equals("apps")){c.drawRoundRect(cx-dp(11),cy-dp(11),cx-dp(2),cy-dp(2),dp(2),dp(2),p);c.drawRoundRect(cx+dp(2),cy-dp(11),cx+dp(11),cy-dp(2),dp(2),dp(2),p);c.drawRoundRect(cx-dp(11),cy+dp(2),cx-dp(2),cy+dp(11),dp(2),dp(2),p);c.drawRoundRect(cx+dp(2),cy+dp(2),cx+dp(11),cy+dp(11),dp(2),dp(2),p);}
   else if(kind.equals("clock")){c.drawCircle(cx,cy,dp(10),p);c.drawLine(cx,cy,cx,cy-dp(6),p);c.drawLine(cx,cy,cx+dp(6),cy+dp(3),p);}
   else if(kind.equals("search")){c.drawCircle(cx-dp(3),cy-dp(3),dp(7),p);c.drawLine(cx+dp(2),cy+dp(2),cx+dp(10),cy+dp(10),p);}
  }
 }
 android.graphics.drawable.GradientDrawable round(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 android.graphics.drawable.GradientDrawable neonComposer(){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(8,28,48),Color.rgb(5,15,30),Color.rgb(11,24,44)});d.setCornerRadius(dp(28));d.setStroke((int)dp(1.4f),Color.argb(220,0,190,255));return d;}
 android.graphics.drawable.GradientDrawable neonBubble(boolean user){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,user?new int[]{Color.rgb(11,67,103),Color.rgb(12,39,68)}:new int[]{Color.rgb(8,23,41),Color.rgb(6,16,30)});d.setCornerRadius(dp(18));d.setStroke((int)dp(1),user?Color.argb(175,0,190,255):Color.argb(90,65,161,205));return d;}
 float dp(float x){return x*getResources().getDisplayMetrics().density;}
 float accentHue(){int v=prefs==null?0:prefs.getInt("accent_choice",0);return v==1?270f:(v==2?150f:190f);}
 void updateTelemetry(){try{
  ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
  long used=(mi.totalMem-mi.availMem)/1024/1024;long total=mi.totalMem/1024/1024;
  Intent battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=battery==null?-1:battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1);
  android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
  boolean online=cm!=null&&cm.getActiveNetworkInfo()!=null&&cm.getActiveNetworkInfo().isConnected();
  telemetry.setText("الرام  "+used+"/"+total+" ميجا     البطارية  "+(level<0?"--":level+"%")+"     الشبكة  "+(online?"متصل":"فاصل"));
 }catch(Exception e){if(telemetry!=null)telemetry.setText("SYSTEM CORE  •  READY");}}
 @Override protected void onResume(){super.onResume();if(root!=null&&root.getBackground()!=null)root.getBackground().setVisible(true,true);if(telemetry!=null)updateTelemetry();}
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
 String modeLabel(String m){if(m.equals("TONY"))return "عام";if(m.equals("INTERNET"))return "إنترنت";if(m.equals("OFFLINE"))return "أوفلاين";if(m.equals("STUDY"))return "دراسة";if(m.equals("DEVELOPER"))return "مطور";if(m.equals("FOCUS"))return "تركيز";return m;}
 void showThinking(){thinkingFrame=0;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,12,0,12);thinkingView=label("فايرس بيحلل طلبك",12,Color.rgb(0,210,236));thinkingView.setPadding(12,8,12,8);thinkingView.setBackground(round(Color.rgb(17,29,43),15));row.addView(thinkingView);messages.addView(row);thinkingAnim=new Runnable(){public void run(){if(thinkingView==null)return;thinkingFrame=(thinkingFrame+1)%4;String dots=thinkingFrame==0?"":thinkingFrame==1?".":thinkingFrame==2?"..":"...";thinkingView.setText("فايرس بيحلل طلبك"+dots);uiHandler.postDelayed(this,300);}};uiHandler.postDelayed(thinkingAnim,120);scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
 void removeThinking(){if(thinkingAnim!=null)uiHandler.removeCallbacks(thinkingAnim);if(thinkingView!=null){((android.view.ViewGroup)thinkingView.getParent()).removeView(thinkingView);thinkingView=null;}}
 void renderHistory(){messages.removeAllViews();for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null)addBubble(o.optString("role"),o.optString("content"));}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
 void addBubble(String role,String content){boolean user="user".equals(role);LinearLayout line=new LinearLayout(this);line.setGravity(user?Gravity.RIGHT:Gravity.LEFT);line.setPadding(0,5,0,5);if(!user){View badge=new NetworkMark(30);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams((int)dp(36),(int)dp(36));bp.setMargins(0,2,(int)dp(8),0);line.addView(badge,bp);}TextView t=label(content,15,Color.rgb(233,240,247));t.setLineSpacing((int)dp(3),1.0f);t.setPadding((int)dp(15),(int)dp(12),(int)dp(15),(int)dp(12));t.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels*.79f));t.setBackground(neonBubble(user));t.setElevation(dp(3));t.setOnLongClickListener(v->{android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(clipboard!=null){clipboard.setPrimaryClip(ClipData.newPlainText(user?"رسالتك":"رد VAYRIS",content));Toast.makeText(this,"تم نسخ الرسالة.",Toast.LENGTH_SHORT).show();}return true;});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(0,2,0,2);line.addView(t,lp);messages.addView(line,new LinearLayout.LayoutParams(-1,-2));}
 void addMessage(String role,String content){try{JSONObject o=new JSONObject();o.put("role",role);o.put("content",content);history.put(o);if("user".equals(role))updateChatTitle(content);if(history.length()==1&&messages!=null)messages.removeAllViews();while(history.length()>40){JSONArray n=new JSONArray();for(int i=1;i<history.length();i++)n.put(history.get(i));history=n;}saveHistory();addBubble(role,content);if("assistant".equals(role)&&speakNextReply){speakNextReply=false;speak(content);}scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}catch(Exception ignored){}}
 void saveHistory(){if(prefs.getBoolean("history_enabled",true)){prefs.edit().putString("history_"+activeChatId,history.toString()).apply();if("default".equals(activeChatId))prefs.edit().putString("history",history.toString()).apply();}else prefs.edit().remove("history_"+activeChatId).remove("history").apply();}
 void loadHistory(){if(!prefs.getBoolean("history_enabled",true)){history=new JSONArray();return;}String raw=prefs.getString("history_"+activeChatId,"default".equals(activeChatId)?prefs.getString("history","[]"):"[]");try{history=new JSONArray(raw);}catch(Exception e){history=new JSONArray();}}
 void loadChatIndex(){try{chatIndex=new JSONArray(prefs.getString("chat_index","[]"));}catch(Exception e){chatIndex=new JSONArray();}if(chatIndex.length()==0){JSONObject first=new JSONObject();try{first.put("id","default");first.put("title","محادثة جديدة");first.put("updated",System.currentTimeMillis());chatIndex.put(first);}catch(Exception ignored){}saveChatIndex();}boolean found=false;for(int i=0;i<chatIndex.length();i++)if(chatIndex.optJSONObject(i)!=null&&activeChatId.equals(chatIndex.optJSONObject(i).optString("id")))found=true;if(!found)activeChatId="default";prefs.edit().putString("active_chat_id",activeChatId).apply();}
 void saveChatIndex(){prefs.edit().putString("chat_index",chatIndex.toString()).apply();}
 String currentChatTitle(){for(int i=0;i<chatIndex.length();i++){JSONObject o=chatIndex.optJSONObject(i);if(o!=null&&activeChatId.equals(o.optString("id")))return o.optString("title","محادثة جديدة");}return "محادثة جديدة";}
 void newChat(){try{String id=UUID.randomUUID().toString().substring(0,8);JSONObject o=new JSONObject();o.put("id",id);o.put("title","محادثة جديدة");o.put("updated",System.currentTimeMillis());chatIndex.put(o);activeChatId=id;history=new JSONArray();prefs.edit().putString("active_chat_id",id).putString("history_"+id,"[]").apply();saveChatIndex();switchTab("chat");}catch(Exception e){Toast.makeText(this,"تعذر إنشاء محادثة جديدة.",Toast.LENGTH_SHORT).show();}}
 void showChatDrawer(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding((int)dp(12),(int)dp(8),(int)dp(12),(int)dp(8));
  EditText search=new EditText(this);search.setSingleLine(true);search.setTextColor(Color.WHITE);search.setHintTextColor(Color.rgb(125,149,174));search.setHint("ابحث باسم المحادثة...");search.setTextSize(13);search.setPadding((int)dp(13),(int)dp(8),(int)dp(13),(int)dp(8));search.setBackground(round(Color.rgb(18,31,49),14));box.addView(search,new LinearLayout.LayoutParams(-1,(int)dp(46)));
  ScrollView sc=new ScrollView(this);LinearLayout rows=new LinearLayout(this);rows.setOrientation(1);sc.addView(rows);
  Runnable renderRows=()->{
   rows.removeAllViews();String query=normalizeArabic(search.getText().toString());int shown=0;
   for(int i=chatIndex.length()-1;i>=0;i--){JSONObject o=chatIndex.optJSONObject(i);if(o==null)continue;String id=o.optString("id"),title=o.optString("title","محادثة جديدة");if(!chatMatchesQuery(id,title,query))continue;shown++;boolean titleMatch=normalizeArabic(title).contains(query);
    TextView item=label((id.equals(activeChatId)?"●  ":"")+title+(titleMatch?"":"  · تطابق داخل الرسائل")+"     ⋯",14,Color.WHITE);item.setBackground(round(id.equals(activeChatId)?Color.rgb(22,59,82):Color.rgb(16,29,45),14));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,(int)dp(52));lp.bottomMargin=(int)dp(6);rows.addView(item,lp);
    item.setOnClickListener(v->{activeChatId=id;prefs.edit().putString("active_chat_id",id).apply();loadHistory();switchTab("chat");});item.setOnLongClickListener(v->{showChatItemActions(id,title);return true;});
   }
   if(shown==0){TextView empty=label(query.isEmpty()?"لا توجد محادثات بعد.":"لا توجد محادثات مطابقة.",12,Color.rgb(139,160,185));empty.setGravity(Gravity.CENTER);rows.addView(empty,new LinearLayout.LayoutParams(-1,(int)dp(72)));}
  };
  renderRows.run();search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){renderRows.run();}public void afterTextChanged(android.text.Editable e){}});
  LinearLayout.LayoutParams scrollLp=new LinearLayout.LayoutParams(-1,(int)dp(310));scrollLp.topMargin=(int)dp(9);box.addView(sc,scrollLp);
  new AlertDialog.Builder(this).setTitle("محادثاتك — اضغط مطولًا للإدارة").setView(box).setPositiveButton("＋ محادثة جديدة",(dialog,which)->newChat()).setNegativeButton("إغلاق",null).show();
 }
 boolean chatMatchesQuery(String id,String title,String query){if(query.isEmpty()||normalizeArabic(title).contains(query))return true;String raw=prefs.getString("history_"+id,"default".equals(id)?prefs.getString("history","[]"):"[]");try{JSONArray saved=new JSONArray(raw);for(int i=0;i<saved.length();i++){JSONObject item=saved.optJSONObject(i);if(item!=null&&normalizeArabic(item.optString("content","")).contains(query))return true;}}catch(Exception ignored){}return false;}
  void showChatItemActions(String id,String title){new AlertDialog.Builder(this).setTitle(title).setItems(new String[]{"إعادة تسمية","حذف المحادثة"},(d,w)->{if(w==0)renameChat(id,title);else deleteChat(id,title);}).show();}
 void renameChat(String id,String oldTitle){EditText field=new EditText(this);field.setSingleLine(true);field.setText(oldTitle);field.setSelectAllOnFocus(true);new AlertDialog.Builder(this).setTitle("إعادة تسمية المحادثة").setView(field).setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{String name=field.getText().toString().trim();if(name.isEmpty())return;for(int i=0;i<chatIndex.length();i++){JSONObject o=chatIndex.optJSONObject(i);if(o!=null&&id.equals(o.optString("id"))){try{o.put("title",name);}catch(Exception ignored){}break;}}saveChatIndex();if(id.equals(activeChatId)&&"chat".equals(currentTab))switchTab("chat");showChatDrawer();}).show();}
 void deleteChat(String id,String title){new AlertDialog.Builder(this).setTitle("حذف المحادثة؟").setMessage("سيتم حذف سجل «"+title+"» من هذا الجهاز.").setNegativeButton("إلغاء",null).setPositiveButton("حذف",(d,w)->{for(int i=chatIndex.length()-1;i>=0;i--){JSONObject o=chatIndex.optJSONObject(i);if(o!=null&&id.equals(o.optString("id")))chatIndex.remove(i);}prefs.edit().remove("history_"+id).apply();if(chatIndex.length()==0){try{JSONObject fresh=new JSONObject();fresh.put("id","default");fresh.put("title","محادثة جديدة");fresh.put("updated",System.currentTimeMillis());chatIndex.put(fresh);}catch(Exception ignored){}}if(id.equals(activeChatId)){JSONObject next=chatIndex.optJSONObject(chatIndex.length()-1);activeChatId=next==null?"default":next.optString("id","default");prefs.edit().putString("active_chat_id",activeChatId).apply();loadHistory();}saveChatIndex();if("chat".equals(currentTab))switchTab("chat");showChatDrawer();}).show();}
 void showComposerTools(){String[] items={"تذكير جديد","سجل المحادثات","تعليمات الشخصية","التطبيقات المتصلة"};new AlertDialog.Builder(this).setTitle("أدوات فايرس").setItems(items,(d,w)->{if(w==0)reminderDialog();else if(w==1)showChatDrawer();else if(w==2){switchTab("settings");showSettingDetail("personality");}else{switchTab("settings");showSettingDetail("integrations");}}).show();}
 void showChatTools(){String[] items={"تعليمات الشخصية","مشاركة المحادثة","إعدادات فايرس"};new AlertDialog.Builder(this).setTitle("أدوات المحادثة").setItems(items,(d,w)->{if(w==0){switchTab("settings");showSettingDetail("personality");}else if(w==1)shareCurrentChat();else switchTab("settings");}).show();}
 void shareCurrentChat(){StringBuilder out=new StringBuilder("VAYRIS — ").append(currentChatTitle()).append("\n\n");for(int i=0;i<history.length();i++){JSONObject item=history.optJSONObject(i);if(item==null)continue;String role=item.optString("role","assistant");out.append(role.equals("user")?"أنت: ":"VAYRIS: ").append(item.optString("content","")).append("\n\n");}if(history.length()==0){Toast.makeText(this,"المحادثة فارغة.",Toast.LENGTH_SHORT).show();return;}Intent share=new Intent(Intent.ACTION_SEND);share.setType("text/plain");share.putExtra(Intent.EXTRA_SUBJECT,"محادثة VAYRIS — "+currentChatTitle());share.putExtra(Intent.EXTRA_TEXT,out.toString());startActivity(Intent.createChooser(share,"مشاركة المحادثة"));}
 void showModePicker(){new AlertDialog.Builder(this).setTitle("اختار وضع المحادثة").setItems(new String[]{"عام","إنترنت","بدون إنترنت","دراسة","مطور","تركيز"},(d,w)->{activeMode=modes[w];prefs.edit().putString("mode",activeMode).apply();updateModeStatus();if("chat".equals(currentTab))switchTab("chat");}).show();}
 void updateChatTitle(String message){if(history.length()>1)return;String title=message.trim().replaceAll("\\s+"," ");if(title.length()>28)title=title.substring(0,28)+"…";try{for(int i=0;i<chatIndex.length();i++){JSONObject o=chatIndex.optJSONObject(i);if(o!=null&&activeChatId.equals(o.optString("id"))){o.put("title",title);o.put("updated",System.currentTimeMillis());saveChatIndex();break;}}}catch(Exception ignored){}}
 void sendMessage(){if(busy)return;String pending=input.getText().toString().trim();if(pending.isEmpty())return;input.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);addMessage("user",pending);busy=true;showThinking();uiHandler.postDelayed(()->{removeThinking();processMessage(pending);busy=false;},90);}
 void processMessage(String s){if(s.isEmpty())return;s=cleanCommand(s);if(pendingComposeContact!=null){String who=pendingComposeContact;boolean wa=pendingComposeWhatsapp;pendingComposeContact=null;pendingComposeWhatsapp=false;openMessageForContact(who,s,wa);return;}if(pendingCallNumber!=null||pendingConfirmBody!=null){String decision=normalizeArabic(s);if(decision.matches("(اكد|موافق|تمام|نفذ|نفذي|ابدا|ايوه|اه|yes|confirm|نفذ الامر)")){confirmPendingAction();return;}if(decision.matches("(الغاء|الغي|لا|مش موافق|وقف|cancel|no)")){cancelPendingAction();return;}addMessage("assistant","مستني تأكيدك على الإجراء الحالي. قول «أكد» للتأكيد أو «إلغاء» للإلغاء.");return;}if(switchModeCommand(s))return;String q=normalizeArabic(s);if(q.contains("فعل التحكم بالتطبيقات")||q.contains("اعدادات التحكم بالتطبيقات")){startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));addMessage("assistant","فتحت إعدادات إمكانية الوصول. اختار VAYRIS وفعّل الخدمة.");return;}if(handleAccessibilityCommand(s,q))return;if(handleMusicCommand(s,q))return;if(handleCallCommand(s,q))return;if(handleComposeMessage(s,q))return;
  if(q.equals("مساعده")||q.equals("help")||q.contains("الاوامر")||q.contains("تقدر تعمل ايه")){switchTab("settings");showSettingDetail("commands");return;}
  if(q.contains("وقف الاستماع")||q.contains("اقفل الصوت")||q.contains("اسكت يا فايرس")||q.contains("بطل تسمع")){stopVoice();addMessage("assistant","تمام، وقفت الاستماع الصوتي.");return;}
  if(q.contains("ابدأ الاستماع")||q.contains("شغل الصوت")||q.contains("اسمعني")||q.contains("ابدأ يا فايرس")){requestVoice();addMessage("assistant","شغّلت خدمة الاستماع.");return;}
  if(q.contains("شغل اعلان المكالمات")||q.contains("فعل اعلان المكالمات")){if(prefs.getBoolean("announce_calls",false)){addMessage("assistant","إعلان المكالمات شغّال بالفعل.");return;}if(checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED){prefs.edit().putBoolean("announce_calls",true).apply();addMessage("assistant","تم تفعيل إعلان المكالمات.");}else{addMessage("assistant","هطلب إذن الهاتف وجهات الاتصال لتفعيل إعلان المكالمات.");requestPermissions(new String[]{Manifest.permission.READ_PHONE_STATE,Manifest.permission.READ_CONTACTS},91);}return;}
  if(q.contains("اقفل اعلان المكالمات")||q.contains("وقف اعلان المكالمات")){prefs.edit().putBoolean("announce_calls",false).apply();addMessage("assistant","إعلان المكالمات اتقفل.");return;}
  if(q.contains("افتح اعدادات فايرس")||q.equals("اعدادات فايرس")||q.equals("الاعدادات")){switchTab("settings");return;}if(q.contains("افتح الاعدادات")||q.equals("اعدادات الموبايل")){try{startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));addMessage("assistant","فتحت إعدادات الموبايل.");}catch(Exception e){addMessage("assistant","مش قادر أفتح الإعدادات دلوقتي.");}return;}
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
  if(q.startsWith("ابحث عن ")||q.startsWith("دورلي على ")||q.startsWith("دور على ")||q.startsWith("دورلي ")||q.startsWith("ابحث ")||q.startsWith("ابحثلي ")){String term=s.replaceFirst("(?i)^(ابحث عن|ابحث|دورلي على|دور على)\\s*","").trim();if(!term.isEmpty()){openWebSearch(term);return;}}
  if(isNegativeLaunch(q)){addMessage("assistant","تمام، مش هفتح أي تطبيق.");return;}
  if(tryNaturalAppLaunch(q))return;
  if(isLaunchRequest(q)){
   String name=q;
   String[] prefixes={"please open the ","please open ","open the ","open ","please launch ","launch the ","launch ","start the ","start ","run the ","run ","take me to ","can you open ","could you open ","can you launch ","could you launch ","abre ","abrir ","ouvre ","ouvrir ","oeffne ","öffne ","starte ","starten ","iniciar ","apri ","ac ","открой ","запусти ","打开 ","打开应用 ","開いて ","ممكن تفتحلي ","ممكن تفتح ","ممكن تشغل ","تفتحلي ","تفتح ","تشغل ","افتحلي ","افتح ","شغللي ","شغلي ","شغل ","شغلّي ","روح على ","روح ","ادخل على ","ادخل ","هاتلي ","هات ","عايز افتح ","عاوز افتح ","نفسي افتح ","عايز اشغل ","عاوز اشغل ","عايز اشغللي ","ادخلني ","دخلني ","تدخلني ","خدني ","روحلي ","اروح على ","اروح ","عايز اروح ","عاوز اروح ","نفسي اروح "};
   for(String prefix:prefixes){if(name.startsWith(prefix)){name=name.substring(prefix.length()).trim();break;}}
   if(name.startsWith("تطبيق "))name=name.substring(7).trim();
   if(name.isEmpty()){addMessage("assistant","عايز تفتح أنهي تطبيق؟");return;}
   if(!openNamedApp(name))addMessage("assistant","مش لاقي تطبيق باسم "+name+" عندك. اتأكد إنه متثبت أو قول اسمه زي ما ظاهر في الموبايل.");
   return;
  }
  if(activeMode.equals("INTERNET")){openWebSearch(s);return;}
  if(activeMode.equals("STUDY")){openWebSearch("شرح تعليمي مبسط مع أمثلة ومصادر: "+s);return;}
  if(activeMode.equals("DEVELOPER")){openWebSearch("official developer documentation and code examples: "+s);return;}
  if(activeMode.equals("FOCUS")){addMessage("assistant","وضع التركيز مفعّل. فايرس يقدر ينفّذ الأوامر المحلية ويبحث في التطبيقات، لكن لسه مفيش محرك ذكاء توليدي يقسم المهمة أو يتابعها تلقائيًا. اكتب خطوة واحدة واضحة أقدر أنفذها.");return;}
  if(activeMode.equals("OFFLINE")){addMessage("assistant","أنت في وضع أوفلاين. الأوامر المحلية شغالة، لكن السؤال ده محتاج معرفة أو بحث مش متاحين من غير نموذج ذكاء محلي.");return;}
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

boolean handleMusicCommand(String raw,String q){
 String n=normalizeArabic(raw);
 if(!MusicCommandParser.isMusicIntent(raw))return false;
 String song=MusicCommandParser.extractSongQuery(raw);
 if(song.isEmpty()||song.equals(n)){
  addMessage("assistant","عايز تشغّل إيه؟ قول اسم الأغنية أو المطرب.");
  return true;
 }
 if(song.matches("(?:واتساب|واتس|يوتيوب|انستجرام|فيسبوك|تيليجرام|تيك توك|سبوتيفاي|spotify|كروم|جوجل كروم|خرائط|جوجل مابس|جيميل)"))return false;
 String display=song;
 boolean preferLocal=n.contains("من الموبايل")||n.contains("من الجهاز")||n.contains("من الملفات")||n.contains("من المشغل")||n.contains("من المشغل المحلي");
 boolean spotifyInstalled=!preferLocal&&getPackageManager().getLaunchIntentForPackage("com.spotify.music")!=null;
 if(spotifyInstalled){
  try{
   Intent play=new Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH);
   play.setPackage("com.spotify.music");
   play.putExtra(android.app.SearchManager.QUERY,display);
   play.putExtra(Intent.EXTRA_TITLE,display);
   play.putExtra(MediaStore.EXTRA_MEDIA_FOCUS,"vnd.android.cursor.item/audio");
   play.putExtra(MediaStore.EXTRA_MEDIA_TITLE,display);
   play.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   startActivity(play);
   addMessage("assistant","بعت طلب تشغيل «"+display+"» إلى Spotify. لو التطبيق بيدعم التشغيل المباشر للطلب هيبدأ فورًا؛ وإلا هيفتح البحث لتختار النتيجة.");
   return true;
  }catch(Exception ignored){}
  try{
   Intent spotify=new Intent(Intent.ACTION_VIEW,Uri.parse("spotify:search:"+Uri.encode(display)));
   spotify.setPackage("com.spotify.music");
   spotify.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   startActivity(spotify);
   addMessage("assistant","فتحت Spotify على نتائج «"+display+"». اختار النسخة المطلوبة لو فيه أكتر من نتيجة.");
   return true;
  }catch(Exception ignored){}
 }
 String audioPermission=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":Manifest.permission.READ_EXTERNAL_STORAGE;
 if(checkSelfPermission(audioPermission)!=PackageManager.PERMISSION_GRANTED){
  pendingMusicQuery=display;
  addMessage("assistant","Spotify مش متاح. محتاج إذن مكتبة الصوت عشان أدور على الأغنية في جهازك.");
  requestPermissions(new String[]{audioPermission},95);
  return true;
 }
 searchLocalMusic(display);
 return true;
}
void searchLocalMusic(String song){
 ArrayList<String[]> tracks=new ArrayList<>();android.database.Cursor cur=null;
 try{
  String normalized=normalizeArabic(song);String[] words=normalized.split(" ");
  StringBuilder selection=new StringBuilder(MediaStore.Audio.Media.IS_MUSIC+"!=0 AND (");
  ArrayList<String> args=new ArrayList<>();
  for(int i=0;i<words.length;i++){if(words[i].length()<2)continue;if(args.size()>0)selection.append(" OR ");selection.append(MediaStore.Audio.Media.TITLE+" LIKE ? OR "+MediaStore.Audio.Media.ARTIST+" LIKE ?");args.add("%"+words[i]+"%");args.add("%"+words[i]+"%");}
  if(args.isEmpty()){selection.append(MediaStore.Audio.Media.TITLE+" LIKE ?");args.add("%"+normalized+"%");}
  selection.append(")");
  cur=getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,new String[]{MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST},selection.toString(),args.toArray(new String[0]),MediaStore.Audio.Media.TITLE+" ASC");
  if(cur!=null)while(cur.moveToNext()){
   String id=cur.getString(0),title=cur.getString(1),artist=cur.getString(2);
   boolean duplicate=false;for(String[] old:tracks)if(old[0].equals(id)){duplicate=true;break;}
   if(!duplicate)tracks.add(new String[]{id,title,artist==null?"":artist});
   if(tracks.size()>=30)break;
  }
 }catch(Exception ignored){}finally{if(cur!=null)cur.close();}
 if(tracks.isEmpty()){addMessage("assistant","ملقتش «"+song+"» في Spotify أو مكتبة الأغاني المحلية. جرّب اسم الأغنية أو اسم المطرب.");return;}
 final ArrayList<String[]> ranked=new ArrayList<>(tracks);
 Collections.sort(ranked,(x,y)->Integer.compare(musicMatchScore(y,song),musicMatchScore(x,song)));
 String wanted=normalizeArabic(song);
 if(ranked.size()==1||musicMatchScore(ranked.get(0),song)>=Math.max(3,musicMatchScore(ranked.get(1),song)+2)){
  playLocalTrack(ranked.get(0));return;
 }
 String[] labels=new String[ranked.size()];for(int i=0;i<ranked.size();i++)labels[i]=ranked.get(i)[1]+" — "+(ranked.get(i)[2].isEmpty()?"فنان غير معروف":ranked.get(i)[2]);
 new AlertDialog.Builder(this).setTitle("أنهي نتيجة تقصد؟").setItems(labels,(dialog,which)->playLocalTrack(ranked.get(which))).setNegativeButton("إلغاء",null).show();
}
int musicMatchScore(String[] track,String query){
 String q=normalizeArabic(query),title=normalizeArabic(track[1]),artist=normalizeArabic(track[2]);
 if(title.equals(q))return 100;
 if(title.contains(q))return 90;
 int score=0;for(String token:q.split(" ")){if(token.length()<2)continue;if(title.contains(token))score+=3;else if(artist.contains(token))score+=1;}
 return score;
}
void playLocalTrack(String[] track){
 try{
  Uri uri=ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,Long.parseLong(track[0]));
  Intent play=new Intent(Intent.ACTION_VIEW);play.setDataAndType(uri,"audio/*");play.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  if(play.resolveActivity(getPackageManager())!=null){startActivity(play);addMessage("assistant","بشغّل «"+track[1]+"»"+(track[2].isEmpty()?"":" للفنان "+track[2])+".");}
  else addMessage("assistant","مفيش مشغل موسيقى افتراضي متاح على الجهاز.");
 }catch(Exception e){addMessage("assistant","مش قادر أشغّل الملف ده. جرّب مشغل موسيقى مثبت على الجهاز.");}
}
boolean handleCallCommand(String raw,String q){
 String target=q.replaceFirst("^(?:عايز|عاوز|عاوزه|نفسي|ممكن|لو سمحت|من فضلك)\\s+","").trim();
 java.util.regex.Matcher m=java.util.regex.Pattern.compile("^(?:اتصل|تتصل|اتكلم|تكلم|كلم|اكلم|كلمني|رن|ترن|ارن|اعمل مكالمه|اعمل اتصال)(?:لي|ني)?\\s*(.*)$").matcher(target);
 if(!m.find())return false;
 String who=m.group(1).trim().replaceFirst("^(?:ب|على|علي|ل|مع)\\s*","").replaceFirst("\\s+(?:دلوقتي|حالا|حالاً|الان|بسرعه)$","").trim();
 if(who.isEmpty()){addMessage("assistant","أتصل بمين؟ قول الاسم أو اللقب.");return true;}
 if(checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED){addMessage("assistant","محتاج إذن جهات الاتصال عشان أحدد الشخص. وافق وكرر الأمر.");requestPermissions(new String[]{Manifest.permission.READ_CONTACTS},93);return true;}
 String aliasKey="contact_alias_"+normalizeArabic(who);String saved=prefs.getString(aliasKey,null);if(saved!=null&&!saved.isEmpty())who=saved;
 ArrayList<String[]> matches=findContactMatches(who);
 if(matches.isEmpty()){addMessage("assistant","مش لاقي جهة اتصال قريبة من «"+who+"». جرّب الاسم أو اللقب المسجل، أو اختار الشخص من جهات الاتصال.");return true;}
 if(matches.size()>1){String[] choices=new String[matches.size()];for(int i=0;i<matches.size();i++)choices[i]=matches.get(i)[1]+" — "+matches.get(i)[0];final String original=raw;new AlertDialog.Builder(this).setTitle("مين تقصد؟").setItems(choices,(d,i)->{String[] chosen=matches.get(i);prefs.edit().putString(aliasKey,chosen[1]).apply();dialContact(chosen[0],chosen[1]);}).setNegativeButton("إلغاء",null).show();addMessage("assistant","لقيت أكتر من اسم قريب. اختار الشخص الصحيح.");return true;}
 String[] found=matches.get(0);prefs.edit().putString(aliasKey,found[1]).apply();dialContact(found[0],found[1]);return true;
}
ArrayList<String[]> findContactMatches(String requested){
 ArrayList<String[]> matches=new ArrayList<>();android.database.Cursor cur=null;
 String wanted=normalizeArabic(requested),phonetic=phoneticName(requested);
 try{
  cur=getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER,ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},null,null,null);
  if(cur!=null)while(cur.moveToNext()){
   String number=cur.getString(0),name=cur.getString(1);if(number==null||name==null)continue;
   double score=contactNameScore(wanted,phonetic,name);if(score<0.70)continue;
   boolean exists=false;for(String[] old:matches)if(old[0].equals(number)){exists=true;if(score>Double.parseDouble(old[2])){old[1]=name;old[2]=Double.toString(score);}break;}
   if(!exists)matches.add(new String[]{number,name,Double.toString(score)});
  }
 }catch(Exception ignored){}finally{if(cur!=null)cur.close();}
 Collections.sort(matches,(x,y)->Double.compare(Double.parseDouble(y[2]),Double.parseDouble(x[2])));
 if(matches.size()>6)return new ArrayList<>(matches.subList(0,6));
 return matches;
}
double contactNameScore(String wanted,String wantedSound,String candidate){
 String n=normalizeArabic(candidate),sound=phoneticName(candidate);
 if(wanted.equals(n))return 1.0;
 if(!wantedSound.isEmpty()&&wantedSound.equals(sound))return 0.99;
 if(!wantedSound.isEmpty())for(String token:n.split(" "))if(token.equals(wanted)||phoneticName(token).equals(wantedSound))return 0.97;
 if(n.startsWith(wanted)||wanted.startsWith(n)||n.contains(" "+wanted+" ")||wanted.contains(" "+n+" "))return 0.86;
 int max=Math.max(wantedSound.length(),sound.length());if(max==0)return 0;
 int distance=editDistance(wantedSound,sound);double score=1.0-(double)distance/max;
 return score;
}
String phoneticName(String value){
 String n=normalizeArabic(value);StringBuilder out=new StringBuilder();
 for(int i=0;i<n.length();i++){char c=n.charAt(i);if(c==' ')continue;
  switch(c){
   case 'ا':case 'ء':case 'ع':out.append('a');break;case 'ب':out.append('b');break;case 'پ':out.append('p');break;case 'ت':case 'ط':out.append('t');break;case 'ث':out.append("th");break;case 'ج':out.append('g');break;case 'ح':case 'ه':out.append('h');break;case 'خ':out.append("kh");break;case 'د':case 'ض':out.append('d');break;case 'ذ':case 'ز':case 'ظ':out.append('z');break;case 'ر':out.append('r');break;case 'س':case 'ص':out.append('s');break;case 'ش':out.append("sh");break;case 'غ':out.append("gh");break;case 'ف':out.append('f');break;case 'ق':case 'ك':out.append('k');break;case 'ل':out.append('l');break;case 'م':out.append('m');break;case 'ن':out.append('n');break;case 'و':out.append('o');break;case 'ي':case 'ئ':out.append('y');break;case 'ؤ':out.append('o');break;default:out.append(c);
  }
 }
 return out.toString().replaceAll("[^a-z0-9]","");
}
int editDistance(String a,String b){
 int[][] d=new int[a.length()+1][b.length()+1];for(int i=0;i<=a.length();i++)d[i][0]=i;for(int j=0;j<=b.length();j++)d[0][j]=j;
 for(int i=1;i<=a.length();i++)for(int j=1;j<=b.length();j++)d[i][j]=Math.min(Math.min(d[i-1][j]+1,d[i][j-1]+1),d[i-1][j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));
 return d[a.length()][b.length()];
}
void dialNamedContact(String name){ArrayList<String[]> found=findContactMatches(name);if(found.size()==1)dialContact(found.get(0)[0],found.get(0)[1]);else if(found.size()>1){String[] choices=new String[found.size()];for(int i=0;i<found.size();i++)choices[i]=found.get(i)[1]+" — "+found.get(i)[0];new AlertDialog.Builder(this).setTitle("اختار رقم "+name).setItems(choices,(d,i)->dialContact(found.get(i)[0],found.get(i)[1])).setNegativeButton("إلغاء",null).show();}else addMessage("assistant","جهة الاتصال دي مفيش لها رقم مطابق.");}
void dialContact(String number,String name){
 pendingCallNumber=number;pendingCallName=name;
 addMessage("assistant","هتتصل بـ "+name+". قول «أكد» أو اضغط تأكيد لبدء المكالمة، أو قول «إلغاء».");
 pendingActionDialog=new AlertDialog.Builder(this).setTitle("تأكيد المكالمة").setMessage("هل تريد الاتصال بـ "+name+"؟\\n"+number).setNegativeButton("إلغاء",(d,w)->cancelPendingAction()).setPositiveButton("تأكيد",(d,w)->confirmPendingAction()).create();pendingActionDialog.show();
}
void confirmPendingAction(){
 if(pendingActionDialog!=null){try{pendingActionDialog.dismiss();}catch(Exception ignored){}pendingActionDialog=null;}
 if(pendingCallNumber!=null){confirmPendingCall();return;}
 if(pendingConfirmBody!=null){openPendingMessage();}
}
void cancelPendingAction(){
 if(pendingActionDialog!=null){try{pendingActionDialog.dismiss();}catch(Exception ignored){}pendingActionDialog=null;}
 pendingCallNumber=null;pendingCallName=null;pendingConfirmContact=null;pendingConfirmNumber=null;pendingConfirmBody=null;pendingConfirmWhatsapp=false;
 addMessage("assistant","تم إلغاء الإجراء. مش هيتبعت شيء ومش هتبدأ مكالمة.");
}
void confirmPendingCall(){
 if(pendingCallNumber==null)return;
 if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CALL_PHONE},96);addMessage("assistant","اسمح بإذن الاتصال من أندرويد لإكمال المكالمة بعد تأكيدك.");return;}
 placePendingCall();
}
void placePendingCall(){
 String number=pendingCallNumber,name=pendingCallName;pendingCallNumber=null;pendingCallName=null;
 try{startActivity(new Intent(Intent.ACTION_CALL,Uri.parse("tel:"+Uri.encode(number))));addMessage("assistant","بدأت الاتصال بـ "+name+".");}
 catch(Exception e){addMessage("assistant","أندرويد منع بدء المكالمة. افتح شاشة الاتصال يدويًا أو راجع إذن الهاتف.");}
}
 boolean handleComposeMessage(String raw,String q){
  boolean whatsapp=q.contains("واتس")||q.contains("واتساب");
  boolean messageVerb=q.contains("ابعت")||q.contains("ابعث")||q.contains("بعت")||q.contains("اكتب")||q.contains("جهز")||q.contains("راسل")||q.contains("ابعتي")||q.contains("ابعتلي")||q.contains("ابعثلي")||q.contains("بعتلي")||q.contains("اكتبلي")||q.contains("جهزلي")||q.contains("قول ل")||q.contains("بلغ")||q.contains("وصّل ل");
  boolean messaging=whatsapp||q.contains("رسائل")||q.contains("مسجات")||q.contains("رساله")||(messageVerb&&(q.contains(" ل")||q.contains(" الي")||q.contains(" الى")));
  if(!messaging||!messageVerb)return false;
  String clean=raw.replaceAll("(?i)افتح(لي)?\\s+(ال)?واتس(اب)?"," ").trim().replaceFirst("^و(?=اكتب|ابعت|ابعث|بعت|جهز)","");
  java.util.regex.Matcher first=java.util.regex.Pattern.compile("(?:اكتب|اكتبلي|ابعت|ابعتلي|ابعث|ابعثلي|بعت|بعتلي|جهز|جهزلي|راسل|بلغ|قول)\\s+(?:رسالة\\s+|رساله\\s+)?(.+?)\\s+(?:ل|الى|إلى)\\s*(.+)$").matcher(clean);
  java.util.regex.Matcher second=java.util.regex.Pattern.compile("(?:اكتب|ابعت|ابعث|بعت|جهز|راسل)\\s+(?:رسالة|رساله)\\s+(?:ل|الى|إلى)\\s*([^:،]+)\\s*[:،]\\s*(.+)$").matcher(clean);
  java.util.regex.Matcher recipientColon=java.util.regex.Pattern.compile("(?:اكتب|ابعت|ابعث|بعت|جهز|راسل)\\s+(?:رسالة\\s*)?(?:ل|الى|إلى)\\s*([^:،]+)\\s*[:،]\\s*(.+)$").matcher(clean);
  java.util.regex.Matcher recipientFirst=java.util.regex.Pattern.compile("(?:اكتب|ابعت|ابعث|بعت|جهز|راسل)\\s+(?:رساله\\s+)?(?:ل|الي|الى)\\s*(.+?)\\s+(?:اني|انني|ان|انا|محتواها|وقولها|وقول)\\s+(.+)$").matcher(q);
  String body=null,contact=null;
  if(recipientColon.find()){contact=recipientColon.group(1).trim();body=recipientColon.group(2).trim();}
  else if(recipientFirst.find()){contact=recipientFirst.group(1).trim();body=recipientFirst.group(2).trim();}
  else if(second.find()){contact=second.group(1).trim();body=second.group(2).trim();}
  else if(first.find()){body=first.group(1).trim();contact=first.group(2).trim();}
  java.util.regex.Matcher recipientOnly=java.util.regex.Pattern.compile("(?:اكتب|ابعت|ابعث|بعت|جهز)\\s+(?:رسالة|رساله)?\\s*(?:ل|الى|إلى)\\s*(.+)$").matcher(clean);
  if(contact==null&&recipientOnly.find()){pendingComposeContact=recipientOnly.group(1).trim();pendingComposeWhatsapp=whatsapp;addMessage("assistant","تمام. اكتب نص الرسالة اللي عايز تبعته لـ "+pendingComposeContact+".");return true;}
  if(contact==null||body==null||body.isEmpty()){addMessage("assistant","قولها بطريقتك، مثال: افتح واتساب واكتب رسالة وصلت البيت لأمي. أو: اكتب رسالة لأمي: أنا وصلت.");return true;}
  if(checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED){addMessage("assistant","محتاج إذن جهات الاتصال عشان أبحث عن الاسم بدقة. وافق على الإذن وكرر الأمر.");requestPermissions(new String[]{Manifest.permission.READ_CONTACTS},92);return true;}
  openMessageForContact(contact,body,whatsapp);return true;
 }
 void openMessageForContact(String contact,String body,boolean whatsapp){
  ArrayList<String[]> matches=findContactMatches(contact);
  if(matches.isEmpty()){addMessage("assistant","مش لاقي جهة اتصال قريبة من «"+contact+"». راجع الاسم أو احفظ لقبًا مطابقًا للشخص.");return;}
  if(matches.size()>1){String[] choices=new String[matches.size()];for(int i=0;i<matches.size();i++)choices[i]=matches.get(i)[1]+" — "+matches.get(i)[0];String aliasKey="contact_alias_"+normalizeArabic(contact);new AlertDialog.Builder(this).setTitle("اختار الشخص الصحيح").setItems(choices,(dialog,which)->{String[] selected=matches.get(which);prefs.edit().putString(aliasKey,selected[1]).apply();launchPreparedMessage(selected[1],selected[0],body,whatsapp);}).setNegativeButton("إلغاء",null).show();addMessage("assistant","لقيت أكتر من اسم قريب. اختار المستلم الصحيح قبل تجهيز الرسالة.");return;}
  String[] selected=matches.get(0);prefs.edit().putString("contact_alias_"+normalizeArabic(contact),selected[1]).apply();launchPreparedMessage(selected[1],selected[0],body,whatsapp);
 }
 void launchPreparedMessage(String contact,String number,String body,boolean whatsapp){
  pendingConfirmContact=contact;pendingConfirmNumber=number;pendingConfirmBody=body;pendingConfirmWhatsapp=whatsapp;
  addMessage("assistant","راجع الرسالة قبل المتابعة. المستلم: "+contact+" — القناة: "+(whatsapp?"واتساب":"الرسائل النصية")+" — النص: "+body+". قول «أكد» أو «إلغاء».");
  pendingActionDialog=new AlertDialog.Builder(this).setTitle("تأكيد الرسالة").setMessage("إلى: "+contact+"\\n\\n"+body+"\\n\\nهل تريد المتابعة؟").setNegativeButton("إلغاء",(dialog,which)->cancelPendingAction()).setPositiveButton("تأكيد",(dialog,which)->confirmPendingAction()).create();pendingActionDialog.show();
 }
 void openPendingMessage(){
  String contact=pendingConfirmContact,number=pendingConfirmNumber,body=pendingConfirmBody;boolean whatsapp=pendingConfirmWhatsapp;
  pendingConfirmContact=null;pendingConfirmNumber=null;pendingConfirmBody=null;pendingConfirmWhatsapp=false;
  try{if(whatsapp){String digits=PhoneNumberUtils.stripSeparators(number).replace("+","");if(digits.startsWith("01")&&digits.length()==11)digits="20"+digits.substring(1);String url="https://wa.me/"+digits+"?text="+URLEncoder.encode(body,"UTF-8");Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));i.setPackage("com.whatsapp");startActivity(i);addMessage("assistant","المحادثة اتفتحت والنص جاهز. اضغط إرسال داخل واتساب لإتمام الإرسال.");}
   else{Intent i=new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"+Uri.encode(number)));i.putExtra("sms_body",body);startActivity(i);addMessage("assistant","الرسالة اتجهزت. راجعها واضغط إرسال في تطبيق الرسائل.");}
  }catch(Exception e){addMessage("assistant","ماقدرتش أفتح المحادثة. اتأكد إن التطبيق متثبت وجرب تاني.");}
 }
 String cleanCommand(String s){String q=s.trim().replaceAll("^[،,.!؟\\s]+|[،,.!؟\\s]+$","");q=q.replaceFirst("(?i)^(يا\\s+)?(?:فايرس|vayris)[،,:\\s]+","");String n=normalizeArabic(q);String[] fillers={"انا عايز ","انا عاوز ","انا عاوزه ","انا محتاج ","طب ","طيب ","بص ","معلش ","ياريت ","يا ريت ","ممكن ","لو سمحت ","من فضلك ","عايز ","عاوز ","عاوزه ","نفسي ","تقدر ","ينفع ","عايزك ","عاوزك ","لو تقدر ","محتاج ","محتاجك ","ينفعلي "};boolean changed=true;while(changed){changed=false;for(String f:fillers)if(n.startsWith(normalizeArabic(f))){n=n.substring(normalizeArabic(f).length()).trim();changed=true;break;}}return n;}
 String normalizeArabic(String s){return s.toLowerCase(Locale.ROOT).replace("أ","ا").replace("إ","ا").replace("آ","ا").replace("ة","ه").replace("ى","ي").replaceAll("[ًٌٍَُِّْـ]","").replaceAll("[^\\p{L}\\p{N} ]"," ").replaceAll("\\s+"," ").trim();}
 boolean isLaunchRequest(String q){
  String[] p={"افتحلي ","افتح ","افتحي ","فتحلي ","ممكن تفتحلي ","ممكن تفتح ","ممكن تشغل ","تفتحلي ","تفتح ","تشغل ","شغللي ","شغلي ","شغل ","شغّل ","وديني ","روح على ","روح ","ادخل على ","ادخل ","هاتلي ","هات ","ابدأ ","عايز افتح ","عاوز افتح ","نفسي افتح ","عايز اشغل ","عاوز اشغل ","ادخلني ","دخلني ","تدخلني ","خدني ","روحلي ","اروح على ","اروح ","عايز اروح ","عاوز اروح ","نفسي اروح ","open ","open the ","launch ","launch the ","start ","start the ","run ","run the ","please open ","please launch ","take me to ","can you open ","could you open ","can you launch ","could you launch ","abre ","abrir ","ouvre ","ouvrir ","oeffne ","öffne ","starte ","starten ","iniciar ","apri ","ac ","открой ","запусти ","打开 ","打开应用 ","開いて "};
  for(String x:p)if(q.startsWith(x))return true;
  return false;
 }
 String normalizeAppQuery(String value){
  String n=normalizeArabic(value).replaceAll("^(please |the |my |app |application )+","").trim();
  n=n.replaceAll("^(تطبيق |برنامج )+","").replaceAll(" (app|application|program|تطبيق|الابلكيشن|ابلكيشن)$","").trim();
  return n;
 }
 String[][] appAliases(){
  return new String[][]{
   {"chatgpt","chat gpt","openai","شات جي بي تي","شات جى بى تى","شات جيبى تي","شاتجىبىتى","جات جي بي تي","جات جى بى تى","تشات جي بي تي","تشات جي بي تي","شات جي بي تي بتاع الذكاء الاصطناعي","com.openai.chatgpt"},
   {"gemini","google gemini","جيميني","جيميناي","جيمناي","جيمينى","com.google.android.apps.bard"},
   {"claude","claude ai","كلود","كلود اي اي","com.anthropic.claude"},
   {"copilot","microsoft copilot","كوبايلوت","كوبايلت","copilot ai","com.microsoft.copilot"},
   {"perplexity","perplexity ai","بيربلكسيتي","بيربلكستي","ai.perplexity.app"},
   {"whatsapp","whats app","واتساب","واتس","واتس اب","واتسآب","الواتس","الواتساب","com.whatsapp"},
   {"whatsapp business","واتساب بيزنس","واتس بيزنس","com.whatsapp.w4b"},
   {"youtube","you tube","يوتيوب","اليوتيوب","com.google.android.youtube"},
   {"instagram","insta","انستجرام","انستغرام","انستا","com.instagram.android"},
   {"facebook","fb","فيسبوك","فيس","الفيس","com.facebook.katana"},
   {"messenger","مسنجر","ماسنجر","com.facebook.orca"},
   {"telegram","تلجرام","تيليجرام","تليجرام","تيليغرام","org.telegram.messenger"},
   {"tiktok","tik tok","تيك توك","تيكتوك","com.zhiliaoapp.musically"},
   {"spotify","سبوتيفاي","سبوتفاي","com.spotify.music"},
   {"chrome","google chrome","كروم","جوجل كروم","com.android.chrome"},
   {"google","google app","جوجل","جووجل","com.google.android.googlequicksearchbox"},
   {"gmail","جيميل","جي ميل","gmail app","com.google.android.gm"},
   {"google maps","maps","خرائط جوجل","جوجل مابس","جوجل ماب","الخرائط","com.google.android.apps.maps"},
   {"google photos","photos","صور جوجل","جوجل فوتوز","com.google.android.apps.photos"},
   {"google drive","drive","جوجل درايف","درايف","com.google.android.apps.docs"},
   {"google meet","meet","جوجل ميت","ميت","com.google.android.apps.meetings"},
   {"zoom","زووم","com.zoom.us"},
   {"discord","ديسكورد","com.discord"},
   {"reddit","ريديت","com.reddit.frontpage"},
   {"x","twitter","تويتر","اكس","com.twitter.android"},
   {"snapchat","snap chat","سناب شات","سناب","com.snapchat.android"},
   {"pinterest","بينترست","com.pinterest"},
   {"netflix","نتفلكس","نيتفلكس","com.netflix.mediaclient"},
   {"amazon","amazon shopping","امازون","أمازون","com.amazon.mShop.android.shopping"},
   {"capcut","cap cut","كاب كت","كاب كات","com.lemon.lvoverseas"},
   {"vlc","vlc player","في ال سي","في ال سي بلاير","org.videolan.vlc"},
   {"notion","نوشن","so.notion.id"},
   {"microsoft teams","teams","تيمز","com.microsoft.teams"},
   {"outlook","اوتلوك","أوتلوك","com.microsoft.office.outlook"},
   {"microsoft word","word","وورد","com.microsoft.office.word"},
   {"microsoft excel","excel","اكسل","com.microsoft.office.excel"},
   {"microsoft powerpoint","powerpoint","باوربوينت","com.microsoft.office.powerpoint"},
   {"calculator","حاسبة","الحاسبة","الة حاسبة"},
   {"settings","الاعدادات","اعدادات الموبايل","ضبط"},
   {"camera","كاميرا","الكاميرا"},
   {"phone","الهاتف","تليفون","التليفون"},
   {"messages","messaging","الرسائل","المسجات"}
  };
 }
 String extractLaunchTarget(String command){
  String n=normalizeArabic(command);
  String[] prefixes={"please open the ","please open ","open the ","open ","please launch ","launch the ","launch ","start the ","start ","run the ","run ","take me to ","can you open ","could you open ","can you launch ","could you launch ","abre ","abrir ","ouvre ","ouvrir ","oeffne ","öffne ","starte ","starten ","iniciar ","apri ","ac ","открой ","запусти ","打开 ","打开应用 ","開いて ","ممكن تفتحلي ","ممكن تفتح ","ممكن تشغل ","تفتحلي ","تفتح ","تشغل ","افتحلي ","افتح ","افتحي ","فتحلي ","شغللي ","شغلي ","شغل ","وديني ","روح على ","روح ","ادخل على ","ادخل ","هاتلي ","هات ","عايز افتح ","عاوز افتح ","نفسي افتح ","عايز اشغل ","عاوز اشغل ","ادخلني ","دخلني ","تدخلني ","خدني ","روحلي ","اروح على ","اروح "};
  for(String prefix:prefixes)if(n.startsWith(prefix)){n=n.substring(prefix.length()).trim();break;}
  return normalizeAppQuery(n);
 }
 boolean tryNaturalAppLaunch(String q){
  String n=normalizeArabic(q);
  boolean action=n.matches(".*(افتح|افتحلي|افتحي|فتح|شغل|شغلي|تشغل|تفتح|وديني|روح|روحلي|ادخل|ادخلني|هات|دخلني|تدخلني|خدني|اروح|عايز اروح|عاوز اروح|launch|open|start|run|take me to|abre|abrir|ouvre|ouvrir|oeffne|öffne|starte|starten|iniciar|apri|ac|открой|запусти|打开|開いて).*");
  if(!action)return false;
  String target=extractLaunchTarget(n);
  if(target.isEmpty())return false;
  for(String[] group:appAliases()){
   for(int i=0;i<group.length-1;i++){
    String alias=normalizeAppQuery(group[i]);
    if(!alias.isEmpty()&&(target.equals(alias)||appMatchScore(target,alias)>=90)){
     String pkg=group[group.length-1];
     if(pkg.startsWith("com.")||pkg.startsWith("org.")||pkg.startsWith("ai.")||pkg.startsWith("so.")){
      Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
      if(launch!=null){try{startActivity(launch);addMessage("assistant","تمام، فتحت "+group[0]+".");return true;}catch(Exception ignored){}}
     }else if(openNamedApp(target))return true;
     addMessage("assistant","مش لاقي تطبيق "+group[0]+" متثبت على الموبايل. لو التطبيق موجود، جرّب اسمه زي ما ظاهر في قائمة التطبيقات.");
     return true;
    }
   }
  }
  return false;
 }
 boolean isNegativeLaunch(String q){return q.startsWith("متفتحش ")||q.startsWith("ما تفتحش ")||q.startsWith("ماتفتحش ")||q.startsWith("متشغلش ")||q.startsWith("ما تشغلش ")||q.startsWith("ماتشغلش ")||q.startsWith("مش عايز افتح ")||q.startsWith("مش عاوز افتح ")||q.startsWith("do not open ")||q.startsWith("dont open ")||q.startsWith("don't open ");}
 boolean openNamedApp(String requested){
  String target=normalizeAppQuery(requested);
  if(target.isEmpty())return false;
  for(String[] group:appAliases()){
   for(int i=0;i<group.length-1;i++)if(target.equals(normalizeAppQuery(group[i]))){
    String pkg=group[group.length-1];
    if(pkg.startsWith("com.")||pkg.startsWith("org.")||pkg.startsWith("ai.")||pkg.startsWith("so.")){
     Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
     if(launch!=null){try{startActivity(launch);addMessage("assistant","تمام، فتحت "+group[0]+".");return true;}catch(Exception ignored){}}
    }
   }
  }
  try{
   Intent query=new Intent(Intent.ACTION_MAIN);query.addCategory(Intent.CATEGORY_LAUNCHER);
   android.content.pm.PackageManager pm=getPackageManager();
   ArrayList<android.content.pm.ResolveInfo> apps=new ArrayList<>(pm.queryIntentActivities(query,0));
   Collections.sort(apps,(a,b)->{
    String an=normalizeAppQuery(a.loadLabel(pm).toString()),bn=normalizeAppQuery(b.loadLabel(pm).toString());
    return Integer.compare(appMatchScore(target,bn),appMatchScore(target,an));
   });
   for(android.content.pm.ResolveInfo ri:apps){
    String label=ri.loadLabel(pm).toString(),candidate=normalizeAppQuery(label);
    int score=appMatchScore(target,candidate);
    if(score>=90){
     Intent launch=new Intent(Intent.ACTION_MAIN);launch.addCategory(Intent.CATEGORY_LAUNCHER);
     launch.setClassName(ri.activityInfo.packageName,ri.activityInfo.name);launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
     startActivity(launch);addMessage("assistant","تمام، فتحت "+label+".");return true;
    }
   }
  }catch(Exception ignored){}
  return false;
 }
 int appMatchScore(String wanted,String installed){
  if(wanted==null||installed==null||wanted.isEmpty()||installed.isEmpty())return 0;
  if(wanted.equals(installed))return 100;
  if(installed.startsWith(wanted+" ")||wanted.startsWith(installed+" "))return 94;
  String compactWanted=wanted.replace(" ",""),compactInstalled=installed.replace(" ","");
  if(compactWanted.equals(compactInstalled))return 98;
  if(compactWanted.length()>=4&&compactInstalled.startsWith(compactWanted))return 91;
  if(Math.min(compactWanted.length(),compactInstalled.length())>=4&&Math.abs(compactWanted.length()-compactInstalled.length())<=2&&editDistance(compactWanted,compactInstalled)<=2)return 90;
  String[] wa=wanted.split(" "),ia=installed.split(" ");int common=0,meaningful=0;for(String w:wa){if(w.length()<3)continue;meaningful++;for(String v:ia)if(w.equals(v)||(Math.min(w.length(),v.length())>=4&&editDistance(w,v)<=1)){common++;break;}}if(meaningful>0&&common>=meaningful)return 90;
  return 0;
 }

void launchApp(String pkg,String name){try{Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i==null){addMessage("assistant","تطبيق "+name+" مش مثبت على الجهاز.");return;}startActivity(i);addMessage("assistant","تم فتح "+name+".");}catch(Exception e){addMessage("assistant","تعذر فتح "+name+".");}}
void showMemoryDialog(){StringBuilder out=new StringBuilder();for(int i=Math.max(0,history.length()-20);i<history.length();i++){JSONObject item=history.optJSONObject(i);if(item!=null)out.append(item.optString("role").equals("user")?"إنت: ":"فايرس: ").append(item.optString("content")).append("\n\n");}if(out.length()==0)out.append("لسه مفيش محادثات محفوظة.");new AlertDialog.Builder(this).setTitle("سجل المحادثة").setMessage(out.toString()).setPositiveButton("قفل",null).show();}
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
 void requestVoice(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED&&!prefs.getBoolean("notification_permission_asked",false)){prefs.edit().putBoolean("notification_permission_asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},97);return;}if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQ);else startVoice();}
 void startVoice(){voiceGreetingPending=true;if(!"chat".equals(currentTab))switchTab("chat");if(voiceBubble!=null)voiceBubble.setVisibility(View.VISIBLE);Intent i=new Intent(this,VoiceService.class);i.setAction("START");try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);prefs.edit().putBoolean("voice_active",true).apply();if(voiceControl!=null)voiceControl.invalidate();Toast.makeText(this,"جاري تشغيل الاستماع الصوتي…",Toast.LENGTH_SHORT).show();}catch(Exception e){prefs.edit().putBoolean("voice_active",false).apply();addMessage("assistant","مش قادر أشغّل الاستماع دلوقتي. افتح صلاحية الميكروفون وجرب تاني.");}}
 void stopVoice(){if(voiceBubble!=null)voiceBubble.setVisibility(View.GONE);stopService(new Intent(this,VoiceService.class));prefs.edit().putBoolean("voice_active",false).apply();if(voiceControl!=null)voiceControl.invalidate();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==97){if(g.length==0||g[0]!=PackageManager.PERMISSION_GRANTED)addMessage("assistant","إذن الإشعارات مرفوض. الاستماع قد يعمل، لكن إشعار الخدمة قد لا يظهر.");requestVoice();}else if(r==REQ){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoice();else{prefs.edit().putBoolean("voice_active",false).apply();addMessage("assistant","الميكروفون مرفوض. اسمح لفايرس باستخدام الميكروفون من إعدادات أندرويد ثم جرّب تاني.");}}else if(r==96){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)placePendingCall();else{pendingCallNumber=null;pendingCallName=null;addMessage("assistant","إذن الاتصال مرفوض، فالمكالمة لم تبدأ.");}}else if(r==95){String song=pendingMusicQuery;pendingMusicQuery=null;if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED&&song!=null)searchLocalMusic(song);else addMessage("assistant","إذن ملفات الصوت مرفوض، مش هقدر أبحث في الأغاني المحلية.");}else if(r==91){boolean granted=checkSelfPermission(Manifest.permission.READ_PHONE_STATE)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED;prefs.edit().putBoolean("announce_calls",granted).apply();Toast.makeText(this,granted?"تم تفعيل إعلان المكالمات.":"لم يتم منح صلاحيات إعلان المكالمات.",Toast.LENGTH_SHORT).show();if("settings".equals(currentTab))showSettingDetail("calls");}}
 @Override protected void onPause(){if(root!=null&&root.getBackground()!=null)root.getBackground().setVisible(false,false);super.onPause();}
 @Override protected void onDestroy(){if(voiceStatusRegistered){try{unregisterReceiver(voiceStatusReceiver);}catch(Exception ignored){}}if(tts!=null)tts.shutdown();super.onDestroy();}
}
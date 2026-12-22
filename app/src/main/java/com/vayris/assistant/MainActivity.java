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
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    LinearLayout root, messages; EditText input; TextToSpeech tts; boolean speaking=false;
    final int REQ=7;
    int cyan=Color.rgb(0,205,255);
    @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(Color.rgb(3,8,17)); getWindow().setNavigationBarColor(Color.BLACK); build();
        tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ar"));});
        add("VAYRIS","Systems online. Good to have you here. What are we working on?");
    }
    TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setPadding(14,10,14,10);return t;}
    void build(){
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(18,18,18,12);root.setBackgroundColor(Color.rgb(3,8,17));setContentView(root);
        TextView head=label("◈  V A Y R I S",27,cyan);head.setTypeface(null,Typeface.BOLD);root.addView(head);
        root.addView(label("PERSONAL AI  •  TONY MODE",11,Color.LTGRAY));
        TextView status=label("●  READY  |  WAKE WORD: “VAYRIS”",13,Color.GREEN);root.addView(status);
        TextView orb=label("       ◉\n   V A Y R I S\n  VOICE ASSISTANT",24,cyan);orb.setGravity(Gravity.CENTER);orb.setPadding(8,28,8,28);root.addView(orb);
        Button start=button("ACTIVATE BACKGROUND VOICE");root.addView(start);start.setOnClickListener(v->{
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQ);
            else startVoice();
        });
        ScrollView scroll=new ScrollView(this);messages=new LinearLayout(this);messages.setOrientation(1);scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        input=new EditText(this);input.setSingleLine(true);input.setHint("Talk to VAYRIS...");input.setTextColor(Color.WHITE);input.setHintTextColor(Color.GRAY);root.addView(input);
        Button send=button("SEND");root.addView(send);send.setOnClickListener(v->{String s=input.getText().toString().trim();if(!s.isEmpty()){input.setText("");handle(s);}});
        TextView foot=label("HOME       CHAT       MEMORY       SETTINGS",11,Color.GRAY);foot.setGravity(Gravity.CENTER);root.addView(foot);
    }
    Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(0,90,145)));return b;}
    void startVoice(){Intent i=new Intent(this,VoiceService.class);i.setAction("START");if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);add("VAYRIS","Background voice is active. Say “VAYRIS” followed by your command.");}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ&&g.length>0&&g[0]==0)startVoice();}
    void add(String who,String msg){TextView t=label(who+"\n"+msg,15,who.equals("YOU")?Color.WHITE:cyan);messages.addView(t);}
    void speak(String s){if(tts!=null)tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"vayris");}
    void handle(String s){add("YOU",s);String q=s.toLowerCase(Locale.ROOT);
        if(q.contains("واتساب")||q.contains("whatsapp")) open("com.whatsapp","WhatsApp");
        else if(q.contains("يوتيوب")||q.contains("youtube")) open("com.google.android.youtube","YouTube");
        else if(q.contains("خرائط")||q.contains("maps")) open("com.google.android.apps.maps","Maps");
        else if(q.contains("متصفح")||q.contains("browser")||q.contains("chrome")) open("com.android.chrome","Browser");
        else if(q.contains("الساعة")||q.contains("time")){String a="الوقت الآن "+new java.text.SimpleDateFormat("h:mm a",Locale.getDefault()).format(new Date());add("VAYRIS",a);speak(a);}
        else {String a="تمام، فهمت إنك بتقول: "+s+". أقدر أنفذ أوامر التطبيقات المتاحة، لكن المحادثة الذكية المتقدمة تحتاج ربط نموذج ذكاء اصطناعي.";add("VAYRIS",a);speak(a);}
    }
    void open(String pkg,String name){Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);if(launch==null){String a="مش لاقي "+name+" مثبت على الجهاز.";add("VAYRIS",a);speak(a);return;}new AlertDialog.Builder(this).setTitle("VAYRIS").setMessage("أفتح "+name+"؟").setNegativeButton("Cancel",null).setPositiveButton("Open",(d,w)->{startActivity(launch);add("VAYRIS","Opening "+name+".");}).show();}
    @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}

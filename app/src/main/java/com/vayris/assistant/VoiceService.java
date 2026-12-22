package com.vayris.assistant;

import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.*;

public class VoiceService extends Service {
    SpeechRecognizer recognizer; boolean active=false; Handler handler=new Handler(Looper.getMainLooper());
    @Override public void onCreate(){super.onCreate();createChannel();}
    void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("vayris_voice","VAYRIS voice assistant",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(c);}}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(this,"vayris_voice").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("VAYRIS active").setContentText("Say VAYRIS followed by a command").setContentIntent(pi).setOngoing(true).build();
        startForeground(82,n);active=true;listen();return START_STICKY;
    }
    void listen(){
        if(!active||!SpeechRecognizer.isRecognitionAvailable(this))return;
        if(recognizer!=null)recognizer.destroy();
        recognizer=SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener(){
            public void onReadyForSpeech(Bundle b){} public void onBeginningOfSpeech(){} public void onRmsChanged(float v){} public void onBufferReceived(byte[] b){}
            public void onEndOfSpeech(){}
            public void onError(int e){if(active)handler.postDelayed(()->listen(),1200);}
            public void onResults(Bundle b){ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty()){String s=a.get(0);String q=s.toLowerCase(Locale.ROOT);int at=q.indexOf("vayris");if(at>=0){String command=s.substring(Math.min(s.length(),at+6)).trim();if(!command.isEmpty()){Intent x=new Intent("com.vayris.COMMAND");x.setPackage(getPackageName());x.putExtra("command",command);sendBroadcast(x);}}}if(active)handler.postDelayed(()->listen(),700);}
            public void onPartialResults(Bundle b){} public void onEvent(int t,Bundle b){}
        });
        Intent r=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);r.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);r.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ar-EG");r.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"ar-EG");r.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);recognizer.startListening(r);
    }
    @Override public void onDestroy(){active=false;if(recognizer!=null)recognizer.destroy();super.onDestroy();}
    @Override public android.os.IBinder onBind(Intent i){return null;}
}

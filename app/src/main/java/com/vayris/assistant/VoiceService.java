package com.vayris.assistant;

import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.*;

public class VoiceService extends Service {
    private SpeechRecognizer recognizer;
    private boolean active=false, retryScheduled=false, warnedUnavailable=false;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private int retryDelayMs=1200;
    private int lastReportedError=-1;

    @Override public void onCreate(){super.onCreate();createChannel();}

    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel("vayris_voice","مساعد فايرس الصوتي",NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(c);
        }
    }

    private Notification.Builder notificationBuilder(){
        return Build.VERSION.SDK_INT>=26 ? new Notification.Builder(this,"vayris_voice") : new Notification.Builder(this);
    }

    private Notification makeNotification(String title,String message,boolean ongoing,int requestCode){
        Intent open=new Intent(this,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(this,requestCode,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=notificationBuilder().setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(title).setContentText(message).setContentIntent(pi).setAutoCancel(!ongoing);
        if(ongoing)b.setOngoing(true);
        return b.build();
    }

    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        startForeground(82,makeNotification("فايرس شغّال","جاري تجهيز الميكروفون والتعرف على الكلام",true,0));
        active=true;
        broadcastStatus(true,"جاري تشغيل التعرف الصوتي.");
        if(Build.VERSION.SDK_INT>=23&&checkSelfPermission("android.permission.RECORD_AUDIO")!=android.content.pm.PackageManager.PERMISSION_GRANTED){stopForUnavailable("إذن الميكروفون غير متاح. افتح VAYRIS واسمح باستخدام الميكروفون.");return START_NOT_STICKY;}
        if(!SpeechRecognizer.isRecognitionAvailable(this)){
            stopForUnavailable("خدمة التعرف على الكلام غير متاحة على الجهاز. تقدر تستخدم الأوامر المكتوبة.");
            return START_NOT_STICKY;
        }
        listen();
        return START_STICKY;
    }

    private void stopForUnavailable(String message){
        active=false;
        getSharedPreferences("vayris_chat",0).edit().putBoolean("voice_active",false).apply();
        broadcastStatus(false,message);
        if(!warnedUnavailable){warnedUnavailable=true;notifyUser(message);}
        stopSelf();
    }

    private void scheduleListen(){
        if(!active||retryScheduled)return;
        retryScheduled=true;
        int delay=retryDelayMs;
        retryDelayMs=Math.min(15000,retryDelayMs+1200);
        handler.postDelayed(()->{retryScheduled=false;listen();},delay);
    }

    private void listen(){
        if(!active)return;
        if(!SpeechRecognizer.isRecognitionAvailable(this)){
            stopForUnavailable("خدمة التعرف على الكلام غير متاحة حاليًا. الأوامر المكتوبة ما زالت تعمل.");
            return;
        }
        try{
            if(recognizer!=null){try{recognizer.cancel();recognizer.destroy();}catch(Exception ignored){}}
            if(Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){
                recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            }else{
                recognizer=SpeechRecognizer.createSpeechRecognizer(this);
            }
            recognizer.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){retryDelayMs=1200;lastReportedError=-1;broadcastStatus(true,"فايرس بيسمعك. اتكلم بطبيعتك.");NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(nm!=null)nm.notify(82,makeNotification("فايرس بيسمعك","اتكلم بطبيعتك الآن",true,0));}
                public void onBeginningOfSpeech(){}
                public void onRmsChanged(float v){}
                public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){}
                public void onError(int e){
                    if(!active)return;
                    if(e==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS){
                        stopForUnavailable("صلاحية الميكروفون غير متاحة. فعّلها من إعدادات أندرويد.");
                    }else if(e==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||e==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE){
                        stopForUnavailable("لغة التعرف الصوتي غير متاحة في محرك أندرويد. نزّل حزمة العربية من إعدادات الصوت أو جرّب English.");
                    }else{
                        if(e!=SpeechRecognizer.ERROR_NO_MATCH&&e!=SpeechRecognizer.ERROR_SPEECH_TIMEOUT&&lastReportedError!=e){lastReportedError=e;String message=describeSpeechError(e);broadcastStatus(true,message);notifyUser(message);}
                        scheduleListen();
                    }
                }
                public void onResults(Bundle b){
                    if(!active)return;
                    long pauseUntil=getSharedPreferences("vayris_chat",0).getLong("voice_pause_until",0L);
                    if(System.currentTimeMillis()<pauseUntil){scheduleListen();return;}
                    ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(a!=null&&!a.isEmpty()){
                        String s=a.get(0).trim();String q=s.toLowerCase(Locale.ROOT);
                        int at=q.indexOf("vayris");int len=6;
                        if(at<0){at=q.indexOf("فايرس");len=5;}
                        String command=at>=0?s.substring(Math.min(s.length(),at+len)).trim():s;
                        command=command.replaceFirst("^(يا\\s*)","").trim();
                        if(!command.isEmpty())runCommand(command);
                    }
                    if(active)scheduleListen();
                }
                public void onPartialResults(Bundle b){}
                public void onEvent(int t,Bundle b){}
            });
            Intent r=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            r.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            String voiceLang=getSharedPreferences("vayris_chat",0).getString("voice_language","ar-EG");
            r.putExtra(RecognizerIntent.EXTRA_LANGUAGE,voiceLang);
            r.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,voiceLang);
            r.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);
            r.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            if(Build.VERSION.SDK_INT>=23)r.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE,getPackageName());
            recognizer.startListening(r);
        }catch(Exception e){scheduleListen();}
    }

    private void runCommand(String command){
        Intent chat=new Intent(this,MainActivity.class);
        chat.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        chat.putExtra("voice_command",command);
        try{startActivity(chat);}catch(Exception e){notifyUser("سمعت أمرك. افتح فايرس عشان أنفذه.");}
    }

    private void broadcastStatus(boolean running,String message){
        Intent status=new Intent("com.vayris.assistant.VOICE_STATUS");
        status.setPackage(getPackageName());status.putExtra("active",running);status.putExtra("message",message);
        sendBroadcast(status);
    }

    private String describeSpeechError(int code){
        switch(code){
            case SpeechRecognizer.ERROR_AUDIO:return "فايرس لم يستطع الوصول إلى الميكروفون. اقفل أي تطبيق يستخدمه ثم جرّب مجددًا.";
            case SpeechRecognizer.ERROR_NETWORK:return "محرك التعرف الصوتي لم يستجب. جرّب تنزيل حزمة التعرف دون إنترنت من إعدادات Google/أندرويد.";
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:return "انتهت مهلة خدمة التعرف الصوتي. تحقق من محرك الصوت أو جرّب لاحقًا.";
            case SpeechRecognizer.ERROR_NO_MATCH:return "لم ألتقط كلامًا واضحًا. قرّب الهاتف وتحدث بوضوح.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:return "خدمة التعرف مشغولة حاليًا. فايرس هيحاول تاني.";
            case SpeechRecognizer.ERROR_SERVER:return "محرك التعرف الصوتي واجه مشكلة. راجع تحديثات تطبيق Google وحزم اللغة.";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:return "لم أسمع كلامًا. قل الأمر بعد سماع إشارة الاستعداد.";
            default:return "حصل خطأ في التعرف الصوتي (رمز "+code+"). راجع خدمة تحويل الكلام إلى نص في إعدادات أندرويد.";
        }
    }

    private void notifyUser(String message){
        Notification n=makeNotification("VAYRIS",message,false,1);
        NotificationManager manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(manager!=null)manager.notify(83,n);
    }

    @Override public void onDestroy(){
        active=false;
        broadcastStatus(false,"");
        handler.removeCallbacksAndMessages(null);
        if(recognizer!=null){try{recognizer.cancel();recognizer.destroy();}catch(Exception ignored){}recognizer=null;}
        super.onDestroy();
    }
    @Override public android.os.IBinder onBind(Intent i){return null;}
}

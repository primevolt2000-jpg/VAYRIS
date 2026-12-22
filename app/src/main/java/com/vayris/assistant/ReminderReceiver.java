package com.vayris.assistant;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.preference.PreferenceManager;
import org.json.*;

public class ReminderReceiver extends BroadcastReceiver {
 static void schedule(Context context,JSONObject item){
  try{
   int id=item.getInt("id");long when=item.getLong("when");String message=item.optString("message","VAYRIS reminder");
   if(when<=System.currentTimeMillis())return;
   Intent i=new Intent(context,ReminderReceiver.class);i.putExtra("id",id);i.putExtra("message",message);
   PendingIntent pi=PendingIntent.getBroadcast(context,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
   if(Build.VERSION.SDK_INT>=23)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else am.setExact(AlarmManager.RTC_WAKEUP,when,pi);
  }catch(Exception ignored){}
 }
 @Override public void onReceive(Context context,Intent intent){
  if(intent!=null&&Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())){
   try{JSONArray a=context.getSharedPreferences("vayris_chat",0).getString("scheduled_reminders","").isEmpty()?new JSONArray():new JSONArray(context.getSharedPreferences("vayris_chat",0).getString("scheduled_reminders","[]"));for(int n=0;n<a.length();n++)schedule(context,a.getJSONObject(n));}catch(Exception ignored){}
   return;
  }
  String message=intent==null?"VAYRIS reminder":intent.getStringExtra("message");
  if(message==null||message.trim().isEmpty())message="VAYRIS reminder";
  int id=intent==null?0:intent.getIntExtra("id",0);
  try{
   JSONArray old=new JSONArray(context.getSharedPreferences("vayris_chat",0).getString("scheduled_reminders","[]"));JSONArray keep=new JSONArray();
   for(int n=0;n<old.length();n++){JSONObject o=old.optJSONObject(n);if(o!=null&&o.optInt("id")!=id)keep.put(o);}
   context.getSharedPreferences("vayris_chat",0).edit().putString("scheduled_reminders",keep.toString()).apply();
  }catch(Exception ignored){}
  NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel("vayris_reminders","VAYRIS reminders",NotificationManager.IMPORTANCE_HIGH);nm.createNotificationChannel(ch);}
  Intent open=new Intent(context,MainActivity.class);
  PendingIntent pi=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,"vayris_reminders"):new Notification.Builder(context);
  b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("VAYRIS reminder").setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message)).setAutoCancel(true).setContentIntent(pi);
  nm.notify(id==0?(int)(System.currentTimeMillis()&0x7fffffff):id,b.build());
 }
}
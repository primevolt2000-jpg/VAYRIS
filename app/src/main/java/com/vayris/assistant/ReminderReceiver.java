package com.vayris.assistant;
import android.app.*;
import android.content.*;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context context,Intent intent){
  String message=intent==null?"VAYRIS reminder":intent.getStringExtra("message");
  if(message==null||message.trim().isEmpty())message="VAYRIS reminder";
  NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel("vayris_reminders","VAYRIS reminders",NotificationManager.IMPORTANCE_HIGH);nm.createNotificationChannel(ch);}
  Intent open=new Intent(context,MainActivity.class);
  PendingIntent pi=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,"vayris_reminders"):new Notification.Builder(context);
  b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("VAYRIS reminder").setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message)).setAutoCancel(true).setContentIntent(pi);
  nm.notify((int)(System.currentTimeMillis()&0x7fffffff),b.build());
 }
}
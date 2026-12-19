package app.myweek.planner;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class ReminderScheduler {
  static final String CHANNEL = "myweek_reminders";
  static final String PREFS = "myweek_reminders";
  static final String PREFIX = "reminder_";
  static void channel(Context c) {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
      nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Remindere Tempo",NotificationManager.IMPORTANCE_HIGH));
    }
  }
  static int code(String id) { return id.hashCode() & 0x7fffffff; }
  static void schedule(Context c,String id,String title,long when) {
    if (when <= System.currentTimeMillis()) { cancel(c,id); return; }
    c.getSharedPreferences(PREFS,0).edit().putString(PREFIX+id,title+"\n"+when).apply();
    setAlarm(c,id,when);
  }
  static void setAlarm(Context c,String id,long when) {
    AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    Intent i=new Intent(c,ReminderReceiver.class).setAction("app.myweek.planner.REMIND").putExtra("id",id);
    PendingIntent pi=PendingIntent.getBroadcast(c,code(id),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi); }
    else if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
    else am.setExact(AlarmManager.RTC_WAKEUP,when,pi);
  }
  static void cancel(Context c,String id) {
    c.getSharedPreferences(PREFS,0).edit().remove(PREFIX+id).apply();
    AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    Intent i=new Intent(c,ReminderReceiver.class).setAction("app.myweek.planner.REMIND");
    PendingIntent pi=PendingIntent.getBroadcast(c,code(id),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    am.cancel(pi); pi.cancel();
    ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(code(id));
  }
  static void restore(Context c) {
    android.content.SharedPreferences p=c.getSharedPreferences(PREFS,0);
    for(String k:p.getAll().keySet()) if(k.startsWith(PREFIX)) {
      String id=k.substring(PREFIX.length()),v=p.getString(k,""); String[] a=v.split("\n",2);
      if(a.length==2) try { long t=Long.parseLong(a[1]); if(t>System.currentTimeMillis()) setAlarm(c,id,t); else setAlarm(c,id,System.currentTimeMillis()+1000); } catch(Exception ignored) {}
    }
  }
  static void show(Context c,String id,String title) {
    channel(c); int n=code(id);
    Intent open=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent content=PendingIntent.getActivity(c,n,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Intent seen=new Intent(c,ReminderActionReceiver.class).setAction("app.myweek.planner.SEEN").putExtra("id",id);
    PendingIntent seenPi=PendingIntent.getBroadcast(c,n+1,seen,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Intent snooze=new Intent(c,ReminderActionReceiver.class).setAction("app.myweek.planner.SNOOZE").putExtra("id",id);
    PendingIntent snoozePi=PendingIntent.getBroadcast(c,n+2,snooze,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c);
    Notification notification=b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("E timpul pentru "+title+"!")
      .setContentText("Ai programat această activitate în Tempo.").setContentIntent(content)
      .setAutoCancel(false).setOngoing(true).addAction(android.R.drawable.checkbox_on_background,"Am văzut",seenPi)
      .addAction(android.R.drawable.ic_lock_idle_alarm,"Amână 5 min",snoozePi).build();
    ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(n,notification);
  }
  private ReminderScheduler() {}
}

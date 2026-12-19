package app.myweek.planner;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StepCounterService extends Service implements SensorEventListener {
  static final String PREFS = "myweek_steps";
  static final String CHANNEL = "myweek_steps_tracking";
  static final int NOTIFICATION_ID = 7102;
  private SensorManager manager;
  private Sensor sensor;
  private SharedPreferences prefs;
  private float lastRaw = -1f;
  private String activeDay;
  private boolean usingCumulativeCounter;
  private int bootCount = -1;

  static String todayKey() {
    return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
  }

  static int todaySteps(android.content.Context c) {
    return c.getSharedPreferences(PREFS, 0).getInt("day_" + todayKey(), 0);
  }

  static void start(android.content.Context c) {
    Intent i = new Intent(c, StepCounterService.class);
    if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
    else c.startService(i);
  }

  private int currentBootCount() {
    try { return Settings.Global.getInt(getContentResolver(), Settings.Global.BOOT_COUNT); }
    catch (Exception ignored) { return -1; }
  }

  @Override public void onCreate() {
    super.onCreate();
    prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
    activeDay = todayKey();
    bootCount = currentBootCount();
    int savedBoot = prefs.getInt("boot_count", -1);
    lastRaw = prefs.getFloat("last_raw", -1f);
    if (bootCount >= 0 && savedBoot != bootCount) {
      // TYPE_STEP_COUNTER resets at device boot. Never subtract readings from
      // different boot sessions, or the daily total can become wildly wrong.
      lastRaw = -1f;
      prefs.edit().putFloat("last_raw", -1f).putInt("boot_count", bootCount).apply();
    }
    createChannel();
    startForeground(NOTIFICATION_ID, notification(todaySteps(this)));
    manager = (SensorManager) getSystemService(SENSOR_SERVICE);
    if (manager != null) {
      // Prefer Android's cumulative hardware counter. It is less prone to
      // duplicate events than manually accumulating TYPE_STEP_DETECTOR.
      sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
      usingCumulativeCounter = sensor != null;
      if (sensor == null) sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
      if (sensor != null) {
        // Zero max report latency asks the HAL to deliver updates without
        // intentionally batching them for later.
        manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL, 0);
      }
    }
  }

  private void createChannel() {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
      nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Monitorizare pași", NotificationManager.IMPORTANCE_LOW));
    }
  }

  private Notification notification(int steps) {
    Intent open = new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    android.app.PendingIntent pi = android.app.PendingIntent.getActivity(this, 7102, open,
      android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
    return b.setSmallIcon(android.R.drawable.ic_menu_directions)
      .setContentTitle("Tempo · Monitorizare pași")
      .setContentText(String.format(Locale.getDefault(), "%,d pași astăzi", steps))
      .setContentIntent(pi).setOngoing(true).build();
  }

  private void saveSteps(int delta) {
    if (delta <= 0) return;
    String day = todayKey();
    activeDay = day;
    int current = prefs.getInt("day_" + day, 0);
    int updated = current + delta;
    prefs.edit().putInt("day_" + day, updated).apply();
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    nm.notify(NOTIFICATION_ID, notification(updated));
    sendBroadcast(new Intent("app.myweek.planner.STEPS_UPDATED"));
  }

  @Override public void onSensorChanged(SensorEvent event) {
    if (event.values == null || event.values.length == 0) return;
    float raw = event.values[0];
    if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
      if (lastRaw < 0f || raw < lastRaw) {
        // First reading after install/reboot is a baseline, not today's steps.
        lastRaw = raw;
        prefs.edit().putFloat("last_raw", raw).putInt("boot_count", bootCount).apply();
        return;
      }
      int delta = Math.round(raw - lastRaw);
      lastRaw = raw;
      prefs.edit().putFloat("last_raw", raw).apply();
      saveSteps(delta);
    } else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR && !usingCumulativeCounter) {
      // Detector emits one event per detected step. Do not round values into
      // arbitrary multi-step increments; count each valid event once.
      saveSteps(1);
    }
  }

  @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    return START_STICKY;
  }

  @Override public void onDestroy() {
    if (manager != null) manager.unregisterListener(this);
    super.onDestroy();
  }

  @Override public IBinder onBind(Intent intent) { return null; }
}
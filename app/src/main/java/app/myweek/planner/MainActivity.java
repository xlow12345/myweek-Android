package app.myweek.planner;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.webkit.JavascriptInterface;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.database.Cursor;

public class MainActivity extends Activity {
  private BroadcastReceiver downloadReceiver;
  private BroadcastReceiver stepReceiver;
  private android.webkit.WebView stepWebView;
  @Override public void onCreate(android.os.Bundle state) {
    super.onCreate(state);
    getWindow().setStatusBarColor(android.graphics.Color.rgb(6,5,10));
    getWindow().setNavigationBarColor(android.graphics.Color.rgb(6,5,10));
    android.webkit.WebView web = new android.webkit.WebView(this);
    stepWebView = web;
    web.setBackgroundColor(android.graphics.Color.rgb(6,5,10));
    android.webkit.WebSettings settings = web.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    settings.setDatabaseEnabled(true);
    web.addJavascriptInterface(new UpdateBridge(this), "MyWeekUpdater");
    ReminderScheduler.channel(this);
    requestExactAlarmAccess();
    if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 44);
    } else requestStepPermissionIfNeeded();
    web.setWebViewClient(new android.webkit.WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView view, android.webkit.WebResourceRequest request) {
        return openOutside(request.getUrl());
      }
      @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView view, String url) {
        return openOutside(Uri.parse(url));
      }
      private boolean openOutside(Uri uri) {
        if ("file".equals(uri.getScheme()) && uri.toString().startsWith("file:///android_asset/")) return false;
        try {
          startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) { }
        return true;
      }
    });
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
    registerDownloadReceiver();
    registerStepReceiver();
  }

  private void requestStepPermissionIfNeeded() {
    if (android.os.Build.VERSION.SDK_INT >= 29 && checkSelfPermission("android.permission.ACTIVITY_RECOGNITION") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{"android.permission.ACTIVITY_RECOGNITION"}, 45);
    } else startStepTracking();
  }

  private void startStepTracking() {
    android.hardware.SensorManager sm = (android.hardware.SensorManager) getSystemService(Context.SENSOR_SERVICE);
    if (sm != null && (sm.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER) != null || sm.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_DETECTOR) != null)) {
      try { StepCounterService.start(this); } catch (Exception ignored) { }
    }
  }

  @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    if (requestCode == 44) {
      requestStepPermissionIfNeeded();
    } else if (requestCode == 45 && grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
      startStepTracking();
    }
  }

  private void requestExactAlarmAccess() {
    if (android.os.Build.VERSION.SDK_INT >= 31) {
      android.app.AlarmManager alarms = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
      if (!alarms.canScheduleExactAlarms()) {
        android.content.SharedPreferences prefs = getSharedPreferences("myweek_permissions", MODE_PRIVATE);
        if (!prefs.getBoolean("exact_alarm_prompted", false)) {
          prefs.edit().putBoolean("exact_alarm_prompted", true).apply();
          try {
            android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
          } catch (Exception ignored) { }
        }
      }
    }
  }

  public static class UpdateBridge {
    private final Activity activity;
    UpdateBridge(Activity activity) { this.activity = activity; }

    @JavascriptInterface public void setSystemTheme(String theme) {
      final boolean light = "light".equals(theme);
      activity.runOnUiThread(() -> {
        int color = android.graphics.Color.parseColor(light ? "#F5F2FA" : "#06050A");
        activity.getWindow().setStatusBarColor(color);
        activity.getWindow().setNavigationBarColor(color);
        int flags = activity.getWindow().getDecorView().getSystemUiVisibility();
        if (light) flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        else flags &= ~(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        activity.getWindow().getDecorView().setSystemUiVisibility(flags);
        if (stepWebView != null) stepWebView.setBackgroundColor(color);
      });
    }
    @JavascriptInterface public void scheduleReminder(String id,String title,long when) { ReminderScheduler.schedule(activity,id,title,when); }
    @JavascriptInterface public void cancelReminder(String id) { ReminderScheduler.cancel(activity,id); }
    @JavascriptInterface public int getTodaySteps() { return StepCounterService.todaySteps(activity); }
    @JavascriptInterface public String getStepHistory() {
      org.json.JSONObject out = new org.json.JSONObject();
      android.content.SharedPreferences p = activity.getSharedPreferences(StepCounterService.PREFS, 0);
      for (String k : p.getAll().keySet()) if (k.startsWith("day_")) {
        try { out.put(k.substring(4), p.getInt(k, 0)); } catch (Exception ignored) { }
      }
      return out.toString();
    }
    @JavascriptInterface public boolean hasStepPermission() {
      return android.os.Build.VERSION.SDK_INT < 29 || activity.checkSelfPermission("android.permission.ACTIVITY_RECOGNITION") == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
    @JavascriptInterface public void requestStepPermission() {
      activity.runOnUiThread(() -> activity.requestPermissions(new String[]{"android.permission.ACTIVITY_RECOGNITION"}, 45));
    }
    @JavascriptInterface public boolean isStepCounterAvailable() {
      android.hardware.SensorManager sm = (android.hardware.SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
      return sm != null && (sm.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER) != null || sm.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_DETECTOR) != null);
    }
    @JavascriptInterface public void downloadAndInstall(String rawUrl, String version) {
      try {
        Uri uri = Uri.parse(rawUrl);
        String host = uri.getHost();
        if (!"https".equals(uri.getScheme()) || host == null ||
            !(host.equals("github.com") || host.equals("objects.githubusercontent.com") ||
              host.endsWith(".githubusercontent.com"))) return;

        DownloadManager.Request request = new DownloadManager.Request(uri);
        request.setMimeType("application/vnd.android.package-archive");
        request.addRequestHeader("User-Agent", "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
        request.addRequestHeader("Accept", "application/vnd.android.package-archive,application/octet-stream,*/*");
        request.setTitle("TEMPO " + version);
        request.setDescription("Se descarcă actualizarea. Apasă notificarea când se termină.");
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setAllowedOverMetered(true);
        request.setAllowedOverRoaming(true);
        request.setDestinationInExternalPublicDir(
            Environment.DIRECTORY_DOWNLOADS, "tempo-" + version + ".apk");

        DownloadManager manager = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
        manager.enqueue(request);
        activity.runOnUiThread(() ->
            android.widget.Toast.makeText(activity, "Descărcarea a început. Deschide notificarea pentru instalare.", android.widget.Toast.LENGTH_LONG).show());
      } catch (Exception e) {
        activity.runOnUiThread(() ->
            android.widget.Toast.makeText(activity, "Nu am putut porni descărcarea update-ului.", android.widget.Toast.LENGTH_LONG).show());
      }
    }
  }

  private void registerStepReceiver() {
    stepReceiver = new BroadcastReceiver() {
      @Override public void onReceive(Context context, android.content.Intent intent) {
        if (stepWebView != null) {
          stepWebView.post(() -> stepWebView.evaluateJavascript(
              "if (typeof renderSteps === 'function') renderSteps();", null));
        }
      }
    };
    IntentFilter filter = new IntentFilter("app.myweek.planner.STEPS_UPDATED");
    if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(stepReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    else registerReceiver(stepReceiver, filter);
  }

  private void registerDownloadReceiver() {
    downloadReceiver = new BroadcastReceiver() {
      @Override public void onReceive(Context context, android.content.Intent intent) {
        long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
        DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        DownloadManager.Query query = new DownloadManager.Query().setFilterById(id);
        try (Cursor cursor = manager.query(query)) {
          if (cursor != null && cursor.moveToFirst()) {
            int status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if (status == DownloadManager.STATUS_FAILED) {
              int reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
              String detail = downloadError(reason);
              android.widget.Toast.makeText(MainActivity.this, "Descărcarea a eșuat: " + detail, android.widget.Toast.LENGTH_LONG).show();
            } else if (status == DownloadManager.STATUS_SUCCESSFUL) {
              android.widget.Toast.makeText(MainActivity.this, "APK descărcat. Deschide fișierul TEMPO din Descărcări pentru instalare.", android.widget.Toast.LENGTH_LONG).show();
            }
          }
        } catch (Exception ignored) { }
      }
    };
    IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
    if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(downloadReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    else registerReceiver(downloadReceiver, filter);
  }

  private String downloadError(int reason) {
    switch (reason) {
      case DownloadManager.ERROR_CANNOT_RESUME: return "conexiunea nu poate fi reluată";
      case DownloadManager.ERROR_DEVICE_NOT_FOUND: return "spațiul de stocare nu este disponibil";
      case DownloadManager.ERROR_FILE_ERROR: return "eroare la salvarea fișierului";
      case DownloadManager.ERROR_HTTP_DATA_ERROR: return "eroare la transferul datelor";
      case DownloadManager.ERROR_INSUFFICIENT_SPACE: return "nu există suficient spațiu liber";
      case DownloadManager.ERROR_TOO_MANY_REDIRECTS: return "prea multe redirecționări de la GitHub";
      case DownloadManager.ERROR_UNHANDLED_HTTP_CODE: return "GitHub a returnat un răspuns HTTP neașteptat";
      case DownloadManager.ERROR_UNKNOWN: return "eroare necunoscută (Android Download Manager)";
      default: return "cod Android " + reason;
    }
  }

  @Override protected void onResume() {
    super.onResume();
    if (stepWebView != null) stepWebView.post(() -> stepWebView.evaluateJavascript(
        "if (typeof renderSteps === 'function') renderSteps();", null));
  }

  @Override protected void onDestroy() {
    if (stepReceiver != null) {
      try { unregisterReceiver(stepReceiver); } catch (Exception ignored) { }
      stepReceiver = null;
    }
    stepWebView = null;
    if (downloadReceiver != null) {
      try { unregisterReceiver(downloadReceiver); } catch (Exception ignored) { }
      downloadReceiver = null;
    }
    super.onDestroy();
  }

  @Override public void onBackPressed() {
    super.onBackPressed();
  }
}
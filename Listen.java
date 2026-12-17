package com.jarvis.v2;
import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import android.view.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class Listen extends Service {
  SpeechRecognizer sr; TextToSpeech tts; View orb;
  Handler h = new Handler(Looper.getMainLooper());
  long awakeUntil; boolean busy;
  Handler m = new Handler(Looper.getMainLooper());
  boolean muted;

  // recognizer ki beep band: music, system, notification
  void mute(boolean on) {
    m.removeCallbacksAndMessages(null);
    if (on == muted) return;
    muted = on;
    AudioManager a = getSystemService(AudioManager.class);
    for (int st : new int[]{AudioManager.STREAM_MUSIC, AudioManager.STREAM_SYSTEM, AudioManager.STREAM_NOTIFICATION}) {
      try { a.adjustStreamVolume(st, on ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0); }
      catch (Exception e) {}
    }
  }

  public IBinder onBind(Intent i) { return null; }

  public void onCreate() {
    super.onCreate();
    getSystemService(NotificationManager.class).createNotificationChannel(
      new NotificationChannel("j", "Jarvis", NotificationManager.IMPORTANCE_LOW));
    startForeground(1, new Notification.Builder(this, "j").setContentTitle("Jarvis sun raha hai")
      .setSmallIcon(android.R.drawable.ic_btn_speak_now).build());
    tts = new TextToSpeech(this, s -> {});
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      public void onStart(String id) {}
      public void onDone(String id) { h.post(() -> resume()); }
      public void onError(String id) { h.post(() -> resume()); }
    });
    sr = SpeechRecognizer.createSpeechRecognizer(this);
    sr.setRecognitionListener(new RecognitionListener() {
      public void onResults(Bundle b) {
        mute(false);
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r != null && !r.isEmpty()) heard(r.get(0).toLowerCase()); else again();
      }
      public void onError(int e) { m.postDelayed(() -> mute(false), 500); again(); }
      public void onReadyForSpeech(Bundle b) {}
      public void onBeginningOfSpeech() {}
      public void onRmsChanged(float v) {}
      public void onBufferReceived(byte[] b) {}
      public void onEndOfSpeech() {}
      public void onPartialResults(Bundle b) {}
      public void onEvent(int t, Bundle b) {}
    });
    listen();
  }

  void listen() {
    if (busy) return;
    // gaana ya video chal raha ho to ruk jao, warna uski aawaz bhi band ho jayegi
    if (!muted && getSystemService(AudioManager.class).isMusicActive()) { h.postDelayed(this::listen, 3000); return; }
    mute(true);
    sr.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE, getSharedPreferences("j", 0).getBoolean("hi", false) ? "hi-IN" : "en-IN"));
  }
  void again() { h.removeCallbacksAndMessages(null); h.postDelayed(this::listen, 700); }
  void resume() { busy = false; hide(); again(); }

  void heard(String s) {
    String w = s.contains("jarvis") ? "jarvis" : s.contains("जार्विस") ? "जार्विस" : null;
    if (w == null && System.currentTimeMillis() > awakeUntil) { again(); return; }
    String c = w == null ? s : s.substring(s.indexOf(w) + w.length()).trim();
    show();
    if (c.isEmpty()) { awakeUntil = System.currentTimeMillis() + 10000; say("Yes sir"); return; }
    awakeUntil = 0;
    run(c);
  }

  void run(String c) {
    AudioManager a = getSystemService(AudioManager.class);
    if (c.startsWith("laptop ")) { busy = true; new Thread(() -> reply(laptop(c.substring(7)))).start(); }
    else if (Extra.handle(this, c)) return;
    else if (c.contains("volume up") || c.contains("आवाज़ बढ़") || c.contains("आवाज बढ़")) { a.adjustStreamVolume(3, 1, 1); say("Volume up"); }
    else if (c.contains("volume down") || c.contains("आवाज़ कम") || c.contains("आवाज कम")) { a.adjustStreamVolume(3, -1, 1); say("Volume down"); }
    else if (c.contains("time") || c.contains("टाइम")) say(new java.text.SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
    else if (c.startsWith("open ")) say(open(c.substring(5)) ? "Opening " + c.substring(5) : "App nahi mila");
    else if (c.startsWith("search ")) { go(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(c.substring(7))))); say("Searching"); }
    else { busy = true; new Thread(() -> reply(ask(c))).start(); }
  }

  boolean open(String name) {
    Intent m = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    for (android.content.pm.ResolveInfo r : getPackageManager().queryIntentActivities(m, 0))
      if (r.loadLabel(getPackageManager()).toString().toLowerCase().replace(" ", "").contains(name.replace(" ", ""))) {
        go(getPackageManager().getLaunchIntentForPackage(r.activityInfo.packageName));
        return true;
      }
    return false;
  }
  void go(Intent i) { if (i != null) startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }

  String read(HttpURLConnection u) throws Exception {
    try (InputStream in = u.getInputStream()) {
      return new Scanner(in, "UTF-8").useDelimiter("\\A").next();
    }
  }
  String ask(String q) {
    try {
      HttpURLConnection u = (HttpURLConnection) new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent").openConnection();
      u.setRequestProperty("x-goog-api-key", getSharedPreferences("j", 0).getString("key", ""));
      u.setRequestProperty("Content-Type", "application/json");
      u.setDoOutput(true);
      JSONObject part = new JSONObject().put("text", "You are Jarvis. Answer in two short sentences, plain text, in the user's language: " + q);
      JSONObject body = new JSONObject().put("contents", new JSONArray().put(new JSONObject().put("parts", new JSONArray().put(part))));
      u.getOutputStream().write(body.toString().getBytes("UTF-8"));
      return new JSONObject(read(u)).getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
        .getJSONArray("parts").getJSONObject(0).getString("text");
    } catch (Exception e) { return "AI se jawab nahi mila. Internet aur API key check kijiye."; }
  }
  String laptop(String c) {
    try {
      SharedPreferences p = getSharedPreferences("j", 0);
      HttpURLConnection u = (HttpURLConnection) new URL("http://" + p.getString("pc", "") + ":8765/?pin="
        + Uri.encode(p.getString("pin", "")) + "&c=" + Uri.encode(c)).openConnection();
      u.setConnectTimeout(4000);
      return read(u);
    } catch (Exception e) { return "Laptop connect nahi hua"; }
  }

  void reply(String t) { h.post(() -> say(t)); }
  void say(String t) {
    busy = true;
    h.removeCallbacksAndMessages(null);
    sr.cancel();
    mute(false);
    show();
    tts.setLanguage(new Locale(t.matches("(?s).*[\\u0900-\\u097F].*") ? "hi" : "en", "IN"));
    if (tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "j") != TextToSpeech.SUCCESS) resume();
  }

  void show() {
    if (orb != null) return;
    orb = new Orb(this);
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(360, 360,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    getSystemService(WindowManager.class).addView(orb, p);
  }
  void hide() {
    if (orb == null) return;
    View v = orb; orb = null;
    getSystemService(WindowManager.class).removeView(v);
  }

  public void onDestroy() { h.removeCallbacksAndMessages(null); mute(false); hide(); sr.destroy(); tts.shutdown(); }
      }

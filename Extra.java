package com.jarvis.v2;
import android.content.*;
import android.database.Cursor;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.provider.*;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import java.util.regex.*;

class Extra {
  static boolean has(String c, String... w) { for (String x : w) if (c.contains(x)) return true; return false; }
  static Matcher find(String re, String c) { Matcher m = Pattern.compile(re).matcher(c); return m.find() ? m : null; }

  static boolean handle(Listen s, String c) {
    try {
      Matcher m;
      if (has(c, "torch", "flashlight", "टॉर्च")) {
        boolean on = !has(c, "off", "band", "बंद");
        CameraManager cm = s.getSystemService(CameraManager.class);
        cm.setTorchMode(cm.getCameraIdList()[0], on);
        s.say(on ? "Torch on" : "Torch off");
      } else if (has(c, "timer", "remind", "टाइमर", "याद")) {
        m = find("(\\d+)\\s*(sec|min|hour|सेक|मिनट|घंट)", c);
        if (m == null) { s.say("Kitni der baad? Jaise, remind me in 10 minutes"); return true; }
        int unit = has(m.group(2), "sec", "सेक") ? 1 : has(m.group(2), "min", "मिनट") ? 60 : 3600;
        s.go(new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, Integer.parseInt(m.group(1)) * unit)
          .putExtra(AlarmClock.EXTRA_MESSAGE, c).putExtra(AlarmClock.EXTRA_SKIP_UI, true));
        s.say("Timer laga diya");
      } else if (has(c, "alarm", "अलार्म")) {
        m = find("(\\d{1,2})(?:[:. ](\\d{2}))?", c);
        if (m == null) { s.say("Kitne baje? Jaise, alarm 6 30 am"); return true; }
        int hr = Integer.parseInt(m.group(1)), min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        if (has(c, "p.m", "pm", "शाम", "रात") && hr < 12) hr += 12;
        if (has(c, "a.m", "am", "सुबह") && hr == 12) hr = 0;
        s.go(new Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, hr)
          .putExtra(AlarmClock.EXTRA_MINUTES, min).putExtra(AlarmClock.EXTRA_SKIP_UI, true));
        s.say("Alarm laga diya, " + hr + " baj kar " + min + " minute");
      } else if (has(c, "wifi", "wi-fi", "वाईफाई")) {
        s.go(new Intent(Settings.ACTION_WIFI_SETTINGS)); s.say("Wi-Fi settings");
      } else if (c.startsWith("call ")) {
        String n = number(s, c.substring(5));
        if (n == null) s.say("Contact nahi mila");
        else { s.go(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n)))); s.say("Call button dabaiye"); }
      } else if ((m = find("^(?:message|whatsapp) (.+?) (?:saying|that) (.+)", c)) != null) {
        String n = number(s, m.group(1));
        if (n == null) { s.say("Contact nahi mila"); return true; }
        String d = n.replaceAll("\\D", "").replaceFirst("^0", "");
        if (d.length() == 10) d = "91" + d;
        s.go(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + d + "?text=" + Uri.encode(m.group(2)))));
        s.say("Message taiyaar hai, send dabaiye");
      } else return false;
    } catch (Exception e) { s.say("Yeh kaam nahi ho paya"); }
    return true;
  }

  static String number(Context x, String name) {
    Uri u = Uri.withAppendedPath(Phone.CONTENT_FILTER_URI, Uri.encode(name.trim()));
    try (Cursor r = x.getContentResolver().query(u, new String[]{Phone.NUMBER}, null, null, null)) {
      return r != null && r.moveToFirst() ? r.getString(0) : null;
    }
  }
}

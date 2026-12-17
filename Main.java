package com.jarvis.v2;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class Main extends Activity {
  public void onCreate(Bundle b) {
    super.onCreate(b);
    SharedPreferences p = getSharedPreferences("j", 0);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(40, 120, 40, 40);
    EditText key = field(l, "Gemini API key", p.getString("key", ""));
    EditText pc = field(l, "Laptop IP (jaise 192.168.1.5)", p.getString("pc", ""));
    EditText pin = field(l, "Laptop PIN", p.getString("pin", ""));
    CheckBox hi = new CheckBox(this);
    hi.setText("Hindi mein sunna");
    hi.setChecked(p.getBoolean("hi", false));
    l.addView(hi);
    Button on = new Button(this);
    on.setText("Save + Jarvis ON");
    l.addView(on);
    Button off = new Button(this);
    off.setText("Jarvis OFF");
    l.addView(off);
    setContentView(l);
    requestPermissions(new String[]{"android.permission.RECORD_AUDIO", "android.permission.POST_NOTIFICATIONS", "android.permission.READ_CONTACTS"}, 1);
    on.setOnClickListener(v -> {
      p.edit().putString("key", key.getText().toString().trim()).putString("pc", pc.getText().toString().trim())
        .putString("pin", pin.getText().toString().trim()).putBoolean("hi", hi.isChecked()).apply();
      stopService(new Intent(this, Listen.class));
      if (!Settings.canDrawOverlays(this))
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
      else if (checkSelfPermission("android.permission.RECORD_AUDIO") == 0)
        startForegroundService(new Intent(this, Listen.class));
      else Toast.makeText(this, "Mic permission dijiye", Toast.LENGTH_LONG).show();
    });
    off.setOnClickListener(v -> stopService(new Intent(this, Listen.class)));
  }
  EditText field(LinearLayout l, String hint, String value) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setText(value);
    e.setSingleLine();
    l.addView(e);
    return e;
  }
}

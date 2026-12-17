package com.jarvis.v2;
import android.content.Context;
import android.graphics.*;
import android.view.View;

class Orb extends View {
  Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  Orb(Context c) { super(c); }
  protected void onDraw(Canvas g) {
    float x = getWidth() / 2f, t = System.currentTimeMillis() % 3600 / 10f;
    p.setStyle(Paint.Style.FILL);
    p.setColor(0x9900E5FF);
    g.drawCircle(x, x, x * (0.25f + 0.05f * (float) Math.sin(Math.toRadians(t * 3))), p);
    p.setStyle(Paint.Style.STROKE);
    p.setColor(0xFF00E5FF);
    for (int i = 1; i <= 3; i++) {
      float r = x * (0.3f + 0.2f * i);
      p.setStrokeWidth(10 - 2 * i);
      for (int k = 0; k < 3; k++)
        g.drawArc(x - r, x - r, x + r, x + r, (i % 2 == 0 ? -t : t) * i + 120 * k, 70, false, p);
    }
    postInvalidateOnAnimation();
  }
}

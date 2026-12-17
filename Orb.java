package com.jarvis.v2;
import android.content.Context;
import android.graphics.*;
import android.view.View;

public class Orb extends View {
  Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  RectF r = new RectF();

  public Orb(Context c) { super(c); }

  @Override
  protected void onDraw(Canvas c) {
    float x = getWidth() / 2f, y = getHeight() / 2f;
    float s = Math.min(x, y);
    float t = (System.currentTimeMillis() % 3600000) / 1000f;

    // teen orbit aur ghoomte electrons
    for (int k = 0; k < 3; k++) {
      c.save();
      c.rotate(k * 60, x, y);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(s * 0.018f);
      p.setColor(0xFFB388FF);
      r.set(x - s * 0.86f, y - s * 0.31f, x + s * 0.86f, y + s * 0.31f);
      c.drawOval(r, p);
      double a = t * 3 + k * 2;
      p.setStyle(Paint.Style.FILL);
      p.setColor(0xFFFFFFFF);
      c.drawCircle(x + s * 0.86f * (float) Math.cos(a), y + s * 0.31f * (float) Math.sin(a), s * 0.06f, p);
      c.restore();
    }

    // beech ka nucleus
    p.setStyle(Paint.Style.FILL);
    p.setColor(0xFF7C4DFF);
    c.drawCircle(x, y, s * (0.15f + 0.025f * (float) Math.sin(t * 6)), p);

    postInvalidateDelayed(16);
  }
}

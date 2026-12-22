package com.zorken;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Arrays;

/** Finger drawing on the sticky note. Strokes are kept in prefs. */
class DrawPad extends View {
    private final ArrayList<StringBuilder> strokes = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    DrawPad(Context c) {
        super(c);
        paint.setColor(0xFF333333);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(3 * getResources().getDisplayMetrics().density);
        for (String s : Common.prefs(c).getString("note_draw", "").split(";"))
            if (!s.isEmpty()) strokes.add(new StringBuilder(s));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) strokes.add(new StringBuilder());
        if (!strokes.isEmpty()) strokes.get(strokes.size() - 1).append((int) e.getX()).append(',').append((int) e.getY()).append(' ');
        invalidate();
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        for (StringBuilder s : strokes) {
            float px = -1, py = -1;
            for (String pt : s.toString().trim().split(" ")) {
                String[] xy = pt.split(",");
                if (xy.length != 2) continue;
                float x = Float.parseFloat(xy[0]), y = Float.parseFloat(xy[1]);
                c.drawLine(px < 0 ? x : px, py < 0 ? y : py, x, y, paint);
                px = x; py = y;
            }
        }
    }

    /** Removes the newest n strokes, so the secret pattern is never left on the note. */
    void undo(int n) {
        while (n-- > 0 && !strokes.isEmpty()) strokes.remove(strokes.size() - 1);
        invalidate();
    }

    void clear() { undo(strokes.size()); }

    void save() {
        Common.prefs(getContext()).edit().putString("note_draw", String.join(";", strokes)).apply();
    }
}

package com.zorken;

import android.content.Context;
import android.view.MotionEvent;

/** Quick restore from the notes tile: swipe pattern. */
class Quick {
    static boolean enabled(Context c) { return Common.prefs(c).contains("q_pat"); }
    static void save(Context c, String pattern) { Common.prefs(c).edit().putString("q_pat", pattern).apply(); }
    static void clear(Context c) { Common.prefs(c).edit().remove("q_pat").apply(); }

    private static float x0, y0;
    /** Returns U, D, L or R when a swipe ends, else null. */
    static String swipe(MotionEvent e, int min) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); }
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return null;
        float x = e.getRawX() - x0, y = e.getRawY() - y0;
        if (Math.max(Math.abs(x), Math.abs(y)) < min) return null;
        return Math.abs(x) > Math.abs(y) ? (x > 0 ? "R" : "L") : (y > 0 ? "D" : "U");
    }
}

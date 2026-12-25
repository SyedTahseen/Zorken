package com.zorken;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.text.InputType;
import java.util.function.Consumer;
import java.util.function.Predicate;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public class NoteActivity extends Activity {
    private DrawPad note;
    private String seq = "";
    private long last;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        float dp = getResources().getDisplayMetrics().density;
        note = new DrawPad(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFF59D);
        bg.setCornerRadius(12 * dp);
        note.setBackground(bg);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0x66000000);
        int size = (int) (300 * dp);
        root.addView(note, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        TextView clear = new TextView(this);
        clear.setText("Clear");
        clear.setTextColor(0xFF8A8050);
        int p = (int) (12 * dp);
        clear.setPadding(p, p, p, p);
        clear.setOnClickListener(v -> note.clear());
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        cp.topMargin = size + (int) (48 * dp);
        root.addView(clear, cp);
        final float[] down = new float[2];
        root.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { down[0] = e.getX(); down[1] = e.getY(); }
            if (e.getActionMasked() == MotionEvent.ACTION_UP && Math.hypot(e.getX() - down[0], e.getY() - down[1]) < 16 * dp) finish();
            return true;
        });
        setContentView(root);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        String s = Quick.swipe(e, (int) (48 * getResources().getDisplayMetrics().density));
        boolean handled = super.dispatchTouchEvent(e);
        if (s != null) {
            long now = System.currentTimeMillis();
            if (now - last > 3000) seq = "";
            last = now;
            seq += s;
            String pat = Common.prefs(this).getString("q_pat", null);
            if (pat != null && seq.endsWith(pat)) { seq = ""; note.undo(pat.length()); restore(); }
        }
        return handled;
    }

    /** Asks for a secret; runs next only if check accepts it. */
    private void ask(String title, int type, Predicate<String> check, Consumer<String> next) {
        EditText e = new EditText(this);
        e.setInputType(type);
        new AlertDialog.Builder(this).setTitle(title).setView(e)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("OK", (d, w) -> {
                String v = e.getText().toString();
                new Thread(() -> {
                    boolean good = check.test(v);
                    runOnUiThread(() -> {
                        if (good) next.accept(v);
                        else Toast.makeText(this, "Incorrect", Toast.LENGTH_SHORT).show();
                    });
                }).start();
            }).show();
    }

    private boolean checkPin(String pin) {
        SharedPreferences sp = Common.prefs(this);
        if (System.currentTimeMillis() < sp.getLong("pin_until", 0)) return false;
        if (Common.checkPin(pin, sp.getString("hash", null))) {
            sp.edit().remove("pin_fails").remove("pin_until").apply();
            return true;
        }
        int fails = sp.getInt("pin_fails", 0) + 1;
        sp.edit().putInt("pin_fails", fails)
            .putLong("pin_until", System.currentTimeMillis() + 1000 * Common.backoffSec(fails)).apply();
        return false;
    }

    private void restore() {
        ask("PIN", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD, this::checkPin, pin ->
            new Thread(() -> {
                boolean need = Shell.passwordSet(this) && Shell.anyContainer(this);
                runOnUiThread(() -> {
                    if (!need) { run(pin, ""); return; }
                    ask("Vault password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
                        pw -> Shell.checkSecret(this, pw), pw -> run(pin, pw));
                });
            }).start());
    }

    private void run(String pin, String pass) {
        sendBroadcast(new Intent(Common.ACT_CMD).setPackage("android").putExtra("cmd", "restore").putExtra("pin", pin));
        LockService.quiet = true;
        LockService.restore(this, pass);
        finish();
    }

    @Override protected void onPause() {
        super.onPause();
        note.save();
    }
}

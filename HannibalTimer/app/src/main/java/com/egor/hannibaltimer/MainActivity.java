package com.egor.hannibaltimer;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.os.Vibrator;
import android.os.Build;
import android.os.VibrationEffect;
import android.media.ToneGenerator;
import android.media.AudioManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.widget.ProgressBar;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int ROUNDS = 11, WORK = 45, TRANSITION = 15, FINISH = 60;
    private static final String[] EXERCISES = {"ОТЖИМАНИЯ", "ПОДТЯГИВАНИЯ", "ОТЖИМАНИЯ НА БРУСЬЯХ", "ПОДТЯГИВАНИЯ ОБРАТНЫМ ХВАТОМ"};
    // Segments 0..43 are exercise blocks; segment 44 is the final minute.
    private final Handler handler = new Handler();
    private int round = 1, exercise = 0;
    private boolean transition = false, running = false, finished = false, finalMinute = false;
    private long remainingMs = WORK * 1000L, lastTick;
    private TextView clock, roundText, exerciseText, phaseText, elapsedText;
    private Button startButton;
    private ProgressBar progress;
    private ToneGenerator tone;
    private long totalElapsedMs = 0;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!running) return;
            long now = SystemClock.elapsedRealtime();
            long delta = now - lastTick;
            lastTick = now;
            remainingMs -= delta;
            totalElapsedMs += delta;
            while (remainingMs <= 0 && running) advance();
            render();
            if (running) handler.postDelayed(this, 100);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.rgb(10,10,10));
        getWindow().setNavigationBarColor(Color.rgb(10,10,10));
        tone = new ToneGenerator(AudioManager.STREAM_ALARM, 90);
        buildUi();
        render();
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextColor(color); t.setTextSize(size);
        t.setGravity(Gravity.CENTER); t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL); page.setGravity(Gravity.CENTER);
        page.setPadding(22, 24, 22, 22); page.setBackgroundColor(Color.rgb(10,10,10));
        setContentView(page);
        page.addView(text("HANNIBAL TIMER", 27, Color.WHITE), new LinearLayout.LayoutParams(-1, 62));
        roundText = text("КРУГ 1 / 11", 18, Color.rgb(255,173,0));
        page.addView(roundText, new LinearLayout.LayoutParams(-1, 46));
        exerciseText = text(EXERCISES[0], 24, Color.WHITE);
        page.addView(exerciseText, new LinearLayout.LayoutParams(-1, 92));
        phaseText = text("РАБОТА", 17, Color.rgb(255,173,0));
        page.addView(phaseText, new LinearLayout.LayoutParams(-1, 42));
        clock = text("00:45", 72, Color.WHITE);
        page.addView(clock, new LinearLayout.LayoutParams(-1, 150));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(45 * 60); progress.setProgress(0);
        page.addView(progress, new LinearLayout.LayoutParams(-1, 12));
        elapsedText = text("ПРОШЛО 00:00  •  ОСТАЛОСЬ 45:00", 13, Color.LTGRAY);
        page.addView(elapsedText, new LinearLayout.LayoutParams(-1, 54));

        LinearLayout buttons = new LinearLayout(this); buttons.setGravity(Gravity.CENTER);
        startButton = button("СТАРТ"); Button reset = button("СБРОС");
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, 62, 1);
        bp.setMargins(5, 0, 5, 0); buttons.addView(startButton, bp); buttons.addView(reset, bp);
        page.addView(buttons, new LinearLayout.LayoutParams(-1, 80));
        startButton.setOnClickListener(v -> toggle());
        reset.setOnClickListener(v -> reset());
        page.addView(text("45 сек работа  •  15 сек переход  •  11 кругов", 12, Color.GRAY),
                new LinearLayout.LayoutParams(-1, 45));
    }

    private Button button(String value) {
        Button b = new Button(this); b.setText(value); b.setTextColor(Color.WHITE);
        b.setTextSize(15); b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(42,42,42)));
        return b;
    }

    private void toggle() {
        if (finished) return;
        if (running) {
            running = false; handler.removeCallbacks(ticker); startButton.setText("ПРОДОЛЖИТЬ");
        } else {
            running = true; lastTick = SystemClock.elapsedRealtime();
            startButton.setText("ПАУЗА"); handler.post(ticker);
        }
    }

    private void buzz() {
        try {
            Vibrator v = (Vibrator)getSystemService(VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE));
                else v.vibrate(120);
            }
        } catch (Exception ignored) {}
    }

    private void signal(boolean longSignal) {
        tone.startTone(longSignal ? ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD : ToneGenerator.TONE_PROP_BEEP, longSignal ? 500 : 160);
        buzz();
    }

    private void advance() {
        if (finalMinute) {
            finished = true;
            running = false;
            remainingMs = 0;
            handler.removeCallbacks(ticker);
            startButton.setText("ЗАВЕРШЕНО");
            signal(true);
            return;
        }
        if (!transition) {
            transition = true;
            remainingMs += TRANSITION * 1000L;
            signal(false);
            return;
        }
        transition = false;
        exercise++;
        if (exercise >= 4) {
            exercise = 0;
            round++;
            if (round > ROUNDS) {
                finalMinute = true;
                remainingMs += FINISH * 1000L;
                signal(true);
                return;
            }
        }
        remainingMs += WORK * 1000L;
        signal(true);
    }

    private void reset() {
        running = false; finished = false; finalMinute = false; handler.removeCallbacks(ticker);
        round = 1; exercise = 0; transition = false;
        remainingMs = WORK * 1000L; totalElapsedMs = 0;
        startButton.setText("СТАРТ"); render();
    }

    private void render() {
        if (clock == null) return;
        long sec = Math.max(0, (remainingMs + 999) / 1000);
        clock.setText(String.format(Locale.getDefault(), "%02d:%02d", sec/60, sec%60));
        long elapsed = totalElapsedMs / 1000;
        long elapsedWhole = Math.min(45*60, elapsed);
        long totalRemaining = Math.max(0, 45*60 - elapsedWhole);
        elapsedText.setText(String.format(Locale.getDefault(), "ПРОШЛО %02d:%02d  •  ОСТАЛОСЬ %02d:%02d",
                elapsedWhole/60, elapsedWhole%60, totalRemaining/60, totalRemaining%60));
        progress.setProgress((int)elapsedWhole);
        if (finished) {
            roundText.setText("ТРЕНИРОВКА ЗАВЕРШЕНА"); exerciseText.setText("ОТЛИЧНАЯ РАБОТА!");
            phaseText.setText("45:00"); return;
        }
        if (finalMinute) {
            roundText.setText("КРУГ 11 / 11");
            exerciseText.setText("ЗАВЕРШЕНИЕ");
            phaseText.setText("ФИНИШНАЯ МИНУТА");
        } else {
            roundText.setText("КРУГ " + round + " / " + ROUNDS);
            exerciseText.setText(EXERCISES[exercise]);
            phaseText.setText(transition ? "ПЕРЕХОД / ОТДЫХ" : "РАБОТА");
        }
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(ticker); if (tone != null) tone.release(); super.onDestroy();
    }
}

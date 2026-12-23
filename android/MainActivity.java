// SPDX-License-Identifier: GPL-3.0-only
package com.miklushov.crystalraze;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.util.Calendar;

/** Shows index.html from the assets on the whole screen. The page needs no network. */
public final class MainActivity extends Activity {
    private WebView page;

    @SuppressLint("SetJavaScriptEnabled")
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        page = new WebView(this);
        // The page has its own day and night by the clock. Until it draws, show the colour it will have.
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int room = getColor(hour < 6 || hour >= 20 ? R.color.room_night : R.color.room);
        getWindow().getDecorView().setBackgroundColor(room);
        page.setBackgroundColor(room);
        page.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings settings = page.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setTextZoom(100);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        page.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }
        });
        page.addJavascriptInterface(new Phone(getSystemService(Vibrator.class)), "Phone");
        setContentView(page);
        page.loadUrl("file:///android_asset/index.html");
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) hideBars();
    }

    @SuppressWarnings("deprecation")
    private void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController bars = getWindow().getInsetsController();
            if (bars == null) return;
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            bars.hide(WindowInsets.Type.systemBars());
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override protected void onPause() {
        page.onPause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        page.onResume();
    }

    @Override protected void onDestroy() {
        setContentView(new View(this));
        page.destroy();
        super.onDestroy();
    }

    /** What the page may ask of the phone: to be felt. Only the page from the assets is ever loaded. */
    static final class Phone {
        private static final AudioAttributes GAME =
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build();
        private final Vibrator motor;
        private final boolean fine; // the motor knows short, crisp strokes
        private final boolean deep; // and low and heavy ones

        Phone(Vibrator motor) {
            this.motor = motor;
            boolean any = motor != null && motor.hasVibrator();
            fine = any && Build.VERSION.SDK_INT >= 30 && motor.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK);
            deep = fine && Build.VERSION.SDK_INT >= 31 && motor.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK, VibrationEffect.Composition.PRIMITIVE_THUD);
        }

        /** Plays "kind:strength:pause,...": kind is low, tick, click or thud, strength 0 to 1, pause in ms before it. */
        @SuppressWarnings("deprecation")
        @JavascriptInterface public void feel(String notes) {
            if (motor == null || !motor.hasVibrator()) return;
            try {
                VibrationEffect effect = fine ? strokes(notes.split(",")) : pulses(notes.split(","));
                if (effect != null) motor.vibrate(effect, GAME);
            } catch (RuntimeException e) {
                android.util.Log.w("Crystalraze", "Cannot play " + notes, e);
            }
        }

        @SuppressLint("NewApi") // only when `fine`, so from 30 on, and low and thud only when `deep`, from 31 on
        private VibrationEffect strokes(String[] notes) {
            VibrationEffect.Composition all = VibrationEffect.startComposition();
            for (String note : notes) {
                String[] n = note.split(":");
                float strength = Math.min(1, Math.max(0, Float.parseFloat(n[1])));
                int stroke;
                switch (n[0]) {
                    case "low":
                        stroke = deep ? VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                            : VibrationEffect.Composition.PRIMITIVE_TICK;
                        break;
                    case "tick": stroke = VibrationEffect.Composition.PRIMITIVE_TICK; break;
                    case "thud":
                        stroke = deep ? VibrationEffect.Composition.PRIMITIVE_THUD
                            : VibrationEffect.Composition.PRIMITIVE_CLICK;
                        break;
                    default: stroke = VibrationEffect.Composition.PRIMITIVE_CLICK;
                }
                all.addPrimitive(stroke, strength, Math.max(0, Integer.parseInt(n[2])));
            }
            return all.compose();
        }

        /** For simpler motors: pulses of different length and, where the motor can, strength. */
        private VibrationEffect pulses(String[] notes) {
            boolean levels = motor.hasAmplitudeControl();
            long[] times = new long[notes.length * 2];
            int[] power = new int[notes.length * 2];
            boolean any = false;
            for (int i = 0; i < notes.length; i++) {
                String[] n = notes[i].split(":");
                float strength = Math.min(1, Math.max(0, Float.parseFloat(n[1])));
                boolean heavy = n[0].equals("click") || n[0].equals("thud");
                times[2 * i] = Math.max(0, Integer.parseInt(n[2]));
                // Without levels, light strokes would all feel like a buzz: leave them out.
                if (!levels && !heavy) { times[2 * i] += 8; continue; }
                times[2 * i + 1] = n[0].equals("thud") ? 28 : n[0].equals("click") ? 14 : 9;
                power[2 * i + 1] = Math.max(1, Math.round(strength * (heavy ? 255 : 130)));
                any = true;
            }
            if (!any) return null;
            return levels ? VibrationEffect.createWaveform(times, power, -1)
                : VibrationEffect.createWaveform(times, -1);
        }
    }
}

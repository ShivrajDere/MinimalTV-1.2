package com.minimal.tvlauncher;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * 1) Makes the remote's Home button open Minimal TV (and opens it after the TV boots).
 * 2) Shows our volume bar (black bar at the bottom + animated pill) on top of ANY app.
 * It only looks at the Home and volume keys; it reads no screen content and uses no network.
 */
public class HomeKeyService extends AccessibilityService {
    /** True while the overlay bar is ready, so the launcher screens do not draw a second pill. */
    static volatile boolean overlayReady;

    private final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private VolumeBar bar;
    private AudioManager am;
    private boolean receiverOn;

    private final Runnable showVolume = this::showVolume;

    private final BroadcastReceiver volReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int type = i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", AudioManager.STREAM_MUSIC);
            if (type != AudioManager.STREAM_MUSIC) return;
            showVolume();
        }
    };

    private void openLauncher() {
        Intent i = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try { startActivity(i); } catch (Exception ignored) { }
    }

    private void showVolume() {
        if (bar == null || am == null) return;
        bar.show(am.getStreamVolume(AudioManager.STREAM_MUSIC),
                am.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                am.isStreamMute(AudioManager.STREAM_MUSIC));
    }

    private void setupBar() {
        try {
            am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            bar = new VolumeBar(this);
            int height = Math.round(120 * getResources().getDisplayMetrics().density);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, height,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.BOTTOM;
            wm.addView(bar, lp);

            IntentFilter f = new IntentFilter("android.media.VOLUME_CHANGED_ACTION");
            f.addAction("android.media.STREAM_MUTE_CHANGED_ACTION");
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(volReceiver, f, Context.RECEIVER_EXPORTED);
            else registerReceiver(volReceiver, f);
            receiverOn = true;
            overlayReady = true;
        } catch (Exception e) {
            overlayReady = false;
            bar = null;
        }
    }

    private void teardownBar() {
        overlayReady = false;
        h.removeCallbacks(showVolume);
        if (receiverOn) {
            try { unregisterReceiver(volReceiver); } catch (Exception ignored) { }
            receiverOn = false;
        }
        if (bar != null && wm != null) {
            try { wm.removeView(bar); } catch (Exception ignored) { }
        }
        bar = null;
    }

    /**
     * The system starts this service on boot. Android opens the stock home first, so we bring
     * Minimal TV up (twice, in case the stock home loads late), and set up the volume bar.
     */
    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        teardownBar();
        setupBar();
        if (SystemClock.elapsedRealtime() < 3 * 60 * 1000L) {
            openLauncher();
            h.postDelayed(this::openLauncher, 6000);
        }
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN
                || k == KeyEvent.KEYCODE_VOLUME_MUTE) {
            // only watch: the system still changes the volume. We read the new level a moment later.
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                h.removeCallbacks(showVolume);
                h.postDelayed(showVolume, 80);
            }
            return false;
        }
        if (k != KeyEvent.KEYCODE_HOME) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) {
            openLauncher();
        }
        return true; // swallow Home so the stock launcher does not open too
    }

    @Override
    public boolean onUnbind(Intent intent) {
        teardownBar();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        teardownBar();
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }
}

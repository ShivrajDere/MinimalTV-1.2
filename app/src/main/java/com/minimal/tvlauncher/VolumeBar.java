package com.minimal.tvlauncher;

import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;

/**
 * Full-width black bar at the bottom of the screen with our volume pill inside it.
 * The solid black bar hides the TV's own (Sony) volume panel underneath, and because it is
 * added by the accessibility service it also shows on top of other apps (YouTube, Netflix ...).
 */
public class VolumeBar extends FrameLayout {
    private final VolumeOverlay pill;
    private final float d;
    private boolean shown;

    private final Runnable hideBar = () -> {
        shown = false;
        animate().alpha(0f).translationY(getHeight() * 0.4f).setDuration(220)
                .withEndAction(() -> { if (!shown) setVisibility(GONE); }).start();
    };

    public VolumeBar(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setBackgroundColor(0xFF000000);
        setVisibility(GONE);
        pill = new VolumeOverlay(c);
        addView(pill, new LayoutParams(Math.round(380 * d), Math.round(64 * d), Gravity.CENTER));
    }

    public void show(int level, int max, boolean muted) {
        removeCallbacks(hideBar);
        animate().cancel(); // before touching visibility: a fade-out may still be running
        if (!shown) {
            shown = true;
            setVisibility(VISIBLE);
            setAlpha(0f);
            setTranslationY(40 * d);
            animate().alpha(1f).translationY(0f).setDuration(180).start();
        } else {
            setAlpha(1f);
            setTranslationY(0f);
        }
        pill.show(level, max, muted);
        postDelayed(hideBar, 2100);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(hideBar);
        super.onDetachedFromWindow();
    }
}

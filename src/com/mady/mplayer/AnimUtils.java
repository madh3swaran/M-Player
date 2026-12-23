package com.mady.mplayer;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

public final class AnimUtils {

    private AnimUtils() {}

    /** Adds a subtle springy press-and-release bounce to any clickable view. */
    public static void attachTouchBounce(View... views) {
        if (views == null) return;
        for (View v : views) {
            if (v == null) continue;
            v.setOnTouchListener((view, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        view.animate()
                                .scaleX(0.92f)
                                .scaleY(0.92f)
                                .setDuration(55)
                                .setInterpolator(new DecelerateInterpolator())
                                .start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        view.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(100)
                                .setInterpolator(new OvershootInterpolator(1.8f))
                                .start();
                        break;
                }
                return false;
            });
        }
    }

    /** Smoothly fades and slides a view in or out. */
    public static void animateVisibility(View v, boolean show, float slideY) {
        if (v == null) return;
        v.animate().cancel();
        if (show) {
            if (v.getVisibility() != View.VISIBLE) {
                v.setAlpha(0f);
                v.setTranslationY(slideY);
                v.setVisibility(View.VISIBLE);
            }
            v.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(200)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(null)
                    .start();
        } else if (v.getVisibility() == View.VISIBLE) {
            v.animate()
                    .alpha(0f)
                    .translationY(slideY)
                    .setDuration(170)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        v.setVisibility(View.GONE);
                        v.setAlpha(1f);
                        v.setTranslationY(0f);
                    })
                    .start();
        }
    }

    /** Staggered slide-up + fade-in entrance for settings cards. */
    public static void animateStaggeredEntrance(View... views) {
        if (views == null) return;
        for (int i = 0; i < views.length; i++) {
            View v = views[i];
            if (v == null) continue;
            v.setAlpha(0f);
            v.setTranslationY(36f);
            v.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(i * 45L)
                    .setDuration(260)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }
}

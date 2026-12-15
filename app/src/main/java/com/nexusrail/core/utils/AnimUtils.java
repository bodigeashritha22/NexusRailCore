package com.nexusrail.core.utils;

import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.ScaleAnimation;

public class AnimUtils {

    public static void fadeIn(View view) {
        AlphaAnimation anim = new AlphaAnimation(0f, 1f);
        anim.setDuration(300);
        view.startAnimation(anim);
        view.setVisibility(View.VISIBLE);
    }

    public static void fadeOut(View view) {
        AlphaAnimation anim = new AlphaAnimation(1f, 0f);
        anim.setDuration(300);
        view.startAnimation(anim);
        view.setVisibility(View.GONE);
    }

    public static void scaleClick(View view) {
        ScaleAnimation scale = new ScaleAnimation(
                0.95f, 1f,
                0.95f, 1f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f
        );
        scale.setDuration(150);
        view.startAnimation(scale);
    }
}
package io.github.bnt001.driveplayermobile;

import android.animation.*;
import android.view.*;
import android.view.animation.AccelerateDecelerateInterpolator;

final class Transition {
  View owner;
  int generation;
  ValueAnimator slide;

  // Keep the window and its backdrop opaque. Only the incoming controls move.
  void slide(ViewGroup group, int distance) {
    cancel();
    if (!Motion.on()) return;
    owner = group;
    int id = generation;
    ValueAnimator a = ValueAnimator.ofFloat(distance, 0);
    slide = a;
    a.setDuration(Motion.speed() == 1 ? 300 : Motion.speed() == 2 ? 360 : 450);
    a.setInterpolator(new android.view.animation.DecelerateInterpolator());
    offset(group, distance);
    a.addUpdateListener(
        frame -> {
          if (id == generation) offset(group, (Float) frame.getAnimatedValue());
        });
    a.addListener(
        new AnimatorListenerAdapter() {
          public void onAnimationEnd(Animator animation) {
            if (id != generation) return;
            offset(group, 0);
            slide = null;
            owner = null;
          }
        });
    a.start();
  }

  private static void offset(ViewGroup group, float dy) {
    for (int i = 0; i < group.getChildCount(); i++) group.getChildAt(i).setTranslationY(dy);
  }

  void cancel() {
    generation++;
    if (owner == null) return;
    if (slide != null) {
      slide.cancel();
      slide = null;
      offset((ViewGroup) owner, 0);
      owner = null;
      return;
    }
    owner.animate().cancel();
    owner.setTranslationX(0);
    owner.setTranslationY(0);
    owner.setAlpha(1);
    owner.setScaleX(1);
    owner.setScaleY(1);
    owner = null;
  }

  void release(View v) {
    if (owner == v) cancel();
  }

  void enter(View v, float x, float y, float scale, int duration) {
    cancel();
    if (!Motion.on()) return;
    owner = v;
    int id = generation;
    v.setTranslationX(x);
    v.setTranslationY(y);
    v.setScaleX(scale);
    v.setScaleY(scale);
    v.setAlpha(.28f);
    v.animate()
        .translationX(0)
        .translationY(0)
        .scaleX(1)
        .scaleY(1)
        .alpha(1)
        .setInterpolator(new AccelerateDecelerateInterpolator())
        .setDuration(Motion.ms(duration))
        .withEndAction(
            () -> {
              if (id == generation) owner = null;
            })
        .start();
  }

  void exit(View v, float y, boolean collapse, int duration, Runnable done) {
    float start = v.getTranslationY(), alpha = v.getAlpha();
    cancel();
    if (!Motion.on()) {
      done.run();
      return;
    }
    owner = v;
    int id = generation;
    v.setTranslationY(start);
    v.setAlpha(alpha);
    v.animate()
        .translationY(y)
        .scaleX(collapse ? .91f : 1)
        .scaleY(collapse ? .22f : 1)
        .alpha(.12f)
        .setDuration(Motion.ms(duration))
        .withEndAction(
            () -> {
              if (id == generation) {
                owner = null;
                done.run();
              }
            })
        .start();
  }
}

package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

final class Motion {
  static int speed() {
    return Math.max(0, Math.min(3, prefs.getInt("speed", 1)));
  }

  static boolean on() {
    return speed() != 0 && android.animation.ValueAnimator.areAnimatorsEnabled();
  }

  static int ms(int fast) {
    return fast * (speed() + 1) / 2;
  }
}

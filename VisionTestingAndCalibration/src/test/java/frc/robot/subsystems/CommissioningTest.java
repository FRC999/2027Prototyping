package frc.robot.subsystems;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CommissioningTest {
  @Test void captureWrapsAndRefusesBadData() {
    WheelZero zero = new WheelZero();
    assertThrows(IllegalStateException.class, zero::errorDegrees);
    assertThrows(IllegalArgumentException.class, () -> zero.add(Double.NaN));
    zero.add(.01);
    assertThrows(IllegalArgumentException.class, () -> zero.add(.02));
    for (int i = 0; i < 25; i++) zero.add(.01);
    assertEquals(3.6, zero.errorDegrees(), 1e-8);
    assertEquals(.492, zero.suggestion(-.498), 1e-8);
    assertTrue(Double.isNaN(zero.suggestion(Double.NaN)));
    var backward = new WheelZero();
    for (int i = 0; i < 20; i++) backward.add(i % 2 == 0 ? .4999 : -.4999);
    assertEquals(180, Math.abs(backward.errorDegrees()), 1e-8);
    assertTrue(Double.isNaN(backward.suggestion(.1)));
  }

  @Test void steeringRequiresFreshHoldAndCannotRestart() {
    var g = new SteerGuard();
    assertFalse(g.update(1, true, true, true, true));
    g.arm(1, true);
    g.expire(g.deadline());
    assertEquals(SteerGuard.State.TIMEOUT, g.state());
    g.arm(1, false);
    assertEquals(SteerGuard.State.FAULT, g.state());
    g.arm(2, true);
    assertFalse(g.update(3, true, true, true, true));
    assertFalse(g.update(4, true, true, true, false));
    assertFalse(g.update(5, true, true, false, false));
    assertTrue(g.update(6, true, true, true, true));
    assertFalse(g.update(6.1, true, true, false, true));
    assertFalse(g.update(7, true, true, true, true));
    g.cancel();
    assertEquals(SteerGuard.State.OFF, g.state());
  }

  @Test void steeringStopsOnFaultDisableAndTimeout() {
    for (int i = 0; i < 3; i++) {
      var g = new SteerGuard();
      g.arm(0, true);
      g.update(1, true, true, false, false);
      g.update(2, true, true, false, false);
      assertTrue(g.update(3, true, true, true, true));
      assertFalse(g.update(i == 2 ? 5 : 4, i != 0, i != 1, true, true));
      assertFalse(g.update(6, true, true, true, true));
      g.arm(8, true);
      assertFalse(g.update(39, true, true, false, false));
      assertEquals(SteerGuard.State.TIMEOUT, g.state());
    }
  }

  @Test void motorPulseRequiresFreshReleaseAndEndsAtFirstStopCondition() {
    for (int stop = 0; stop < 5; stop++) {
      var g = new SteerGuard();
      g.arm(0, false, true);
      assertFalse(g.update(.1, true, true, true, true));
      g.arm(1, true, true);
      assertTrue(g.driveSelected());
      assertFalse(g.update(2, true, true, true, true));
      assertFalse(g.update(3, true, true, false, false));
      assertFalse(g.update(4, true, true, false, true));
      assertTrue(g.update(5, true, true, true, true));
      assertEquals(SteerGuard.State.DRIVING, g.state());
      assertTrue(g.update(6.99, true, true, true, true));
      assertFalse(g.update(stop == 0 ? 7 : 6.999, stop != 1, stop != 2, stop != 3, stop != 4));
      assertEquals(stop == 0 ? SteerGuard.State.TIMEOUT :
          stop < 3 ? SteerGuard.State.FAULT : SteerGuard.State.RELEASED, g.state());
      assertFalse(g.update(7.01, true, true, true, true));
      g.cancel();
      assertFalse(g.driveSelected());
    }
  }

  @Test void spinRequiresForwardAndStationaryThenBoundsSignedSpeed() {
    assertTrue(SteerGuard.wheelOK(-3, .02, false));
    assertFalse(SteerGuard.wheelOK(3.01, 0, false));
    assertFalse(SteerGuard.wheelOK(-.5, -.03, false));
    assertTrue(SteerGuard.wheelOK(.5, .3, true));
    assertFalse(SteerGuard.wheelOK(1, -.06, true));
    assertFalse(SteerGuard.wheelOK(1, .61, true));
    assertFalse(SteerGuard.wheelOK(Double.NaN, .1, true));
    assertFalse(SteerGuard.wheelOK(1, Double.NaN, true));
  }
}

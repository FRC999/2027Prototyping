package frc.robot.trial;

import static org.junit.jupiter.api.Assertions.*;

import frc.robot.trial.DriverControls.Mode;
import frc.robot.trial.DriverControls.Sticks;
import org.junit.jupiter.api.Test;

class DriverControlsTest {
  private static final DriverControls PAD = DriverControls.XBOX;

  @Test void independentDeadbandsAndCubicFullRange() {
    assertThrows(IllegalArgumentException.class, () -> new DriverControls(.1, 1, 0));
    assertThrows(IllegalArgumentException.class, () -> new DriverControls(.1, 0, Double.NaN));
    assertTrue(PAD.centered(new Sticks(-.05, .03, -.03)));
    assertFalse(PAD.centered(new Sticks(0, 0, .031)));
    assertFalse(PAD.centered(new Sticks(0, .031, 0)));
    assertFalse(PAD.centered(new Sticks(.051, 0, 0)));
    for (double d : new double[]{.03, .05}) {
      assertEquals(0, DriverControls.cube(d, d));
      assertEquals(0, DriverControls.cube(-d / 2, d));
      assertEquals(.125, DriverControls.cube(.5, d), .0002);
      assertEquals(-1, DriverControls.cube(-1, d));
      double previous = 0;
      for (int i = 0; i <= 1000; i++) {
        double x = i / 1000.0;
        double y = DriverControls.cube(x, d);
        assertTrue(y >= previous && y <= 1);
        assertEquals(-y, DriverControls.cube(-x, d), 1e-12);
        previous = y;
      }
    }
  }

  @Test void actualControllerRestStaysNeutralForPreflightDriveAndCapture() {
    var controls = DriverControls.REPOSITION_PAD;
    var drift = new Sticks(-.015625, .031496, .03937);
    assertTrue(controls.centered(drift));
    var rest = controls.request(Mode.REPOSITION, drift, 0);
    assertEquals(0, Math.hypot(rest.vxMetersPerSecond, rest.vyMetersPerSecond));
    assertEquals(0, Math.abs(rest.omegaRadiansPerSecond));
    assertFalse(controls.centered(new Sticks(0, .051, 0)));
    assertFalse(controls.centered(new Sticks(0, 0, -.051)));
  }

  @Test void repositionUsesCubicAxesAndIndependentHardLimits() {
    var small = PAD.request(Mode.REPOSITION, new Sticks(-.5, 0, .5), 0);
    assertEquals(.0625, small.vxMetersPerSecond, .0001);
    assertEquals(-Math.toRadians(45) / 8, small.omegaRadiansPerSecond, .0001);
    var full = PAD.request(Mode.REPOSITION, new Sticks(1, -1, -1), 0);
    assertEquals(.50, Math.hypot(full.vxMetersPerSecond, full.vyMetersPerSecond), 1e-9);
    assertTrue(full.vxMetersPerSecond < 0 && full.vyMetersPerSecond > 0);
    assertEquals(Math.toRadians(45), full.omegaRadiansPerSecond);
    assertEquals(0, PAD.request(Mode.REPOSITION, new Sticks(Double.NaN, -1, 1), 1).vyMetersPerSecond);
    assertEquals("", DriverControls.permission(Mode.REPOSITION, false, 0));
    assertEquals("MODE_LOCKED", DriverControls.permission(Mode.PRACTICE, false, 0));
  }

  @Test void fullPracticeAndStraightIsolation() {
    var forward = PAD.request(Mode.PRACTICE, new Sticks(-1, 0, 1), .45);
    assertEquals(5.85, forward.vxMetersPerSecond);
    assertEquals(-Math.toRadians(270), forward.omegaRadiansPerSecond, 1e-9);
    var diagonal = PAD.request(Mode.PRACTICE, new Sticks(1, -1, -1), 0);
    assertTrue(diagonal.vxMetersPerSecond < 0 && diagonal.vyMetersPerSecond > 0);
    assertEquals(5.85, Math.hypot(diagonal.vxMetersPerSecond, diagonal.vyMetersPerSecond), 1e-9);
    var check = PAD.request(Mode.STRAIGHT_CHECK, new Sticks(1, -1, 1), .45);
    assertEquals(-.45, check.vxMetersPerSecond);
    assertEquals(0, check.vyMetersPerSecond);
    assertEquals(0, check.omegaRadiansPerSecond);
  }

  @Test void invalidInputsAndUnapprovedModesAreInert() {
    assertEquals("SELECT_MODE", DriverControls.permission(null, false, 0));
    assertEquals("SELECT_MODE", DriverControls.permission(Mode.NONE, false, 0));
    assertEquals("MODE_LOCKED", DriverControls.permission(Mode.PRACTICE, false, .4));
    assertEquals("MODE_LOCKED", DriverControls.permission(Mode.PRACTICE, false, 0));
    for (double speed : new double[]{0, Double.NaN, 1.01})
      assertEquals("CHECK_SPEED_UNSET",
          DriverControls.permission(Mode.STRAIGHT_CHECK, true, speed));
    assertEquals(0, PAD.request(Mode.NONE, new Sticks(1, 0, 0), .45).vxMetersPerSecond);
    for (var s : new Sticks[]{new Sticks(1.01, 0, 0), new Sticks(1, Double.NaN, 0),
                             new Sticks(1, 0, Double.NEGATIVE_INFINITY)}) {
      assertFalse(s.valid());
      assertEquals(0, PAD.request(Mode.PRACTICE, s, .45).vxMetersPerSecond);
    }
  }

  @Test void onlyManualPracticeCanContinuePastTwentySeconds() {
    for (boolean practice : new boolean[]{false, true}) {
      var guard = new TrialGuard(practice);
      guard.arm(0, true, true, "");
      assertFalse(guard.tick(1, true, true, false, false, ""));
      assertTrue(guard.tick(1.02, true, true, true, true, ""));
      assertEquals(practice, guard.tick(22, true, true, true, true, ""));
      assertFalse(guard.tick(22.02, true, true, false, true, ""));
      assertFalse(guard.tick(22.04, true, true, true, true, ""));
    }
  }
}
